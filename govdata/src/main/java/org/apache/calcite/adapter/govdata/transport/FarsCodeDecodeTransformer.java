/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Brings FARS accident files of 1975-2015 to the shape of the later files.
 *
 * <p>The files for data years 1975-2014 carry codes only, and the 2015 file carries every
 * decoded column except county and city. A {@code *NAME} column absent from a row is derived
 * from its code using {@code transport/fars-codebook.tsv}, which is built by
 * {@code govdata/scripts/build-fars-codebook.py} from NHTSA's code lists (conditions, road
 * class) and the later FARS files (state, county and city names). A column the file publishes
 * is never overwritten.
 *
 * <p>Files before 2008 also differ in their columns, and those are normalized: the year is
 * written with two digits or not at all before 1998, the vehicle count is {@code VE_FORMS}
 * before 2005, pedestrians are counted from 1991, coordinates are published as usable values
 * from 2001, and Dade County, Florida keeps its old code.
 *
 * <p>A condition or road-class code missing from its year's list is an error. A county or city
 * code that no later FARS file publishes has no name and stays null.
 */
public class FarsCodeDecodeTransformer implements RowTransformer {

  static final int FIRST_DECODED_YEAR = 1975;
  static final int LAST_DECODED_YEAR = 2015;

  /** Last year whose file needs column normalization. */
  private static final int LAST_NORMALIZED_YEAR = 2007;
  /** The road function element is in the earlier files but was never filled in. */
  private static final int FIRST_ROAD_FUNCTION_YEAR = 1981;
  private static final int FIRST_PEDESTRIAN_COUNT_YEAR = 1991;
  /** 1999-2000 files carry coordinate columns holding only the not-available code. */
  private static final int FIRST_COORDINATE_YEAR = 2001;
  private static final int FIRST_VEHICLE_TOTAL_YEAR = 2005;

  private static final String CODEBOOK = "/transport/fars-codebook.tsv";
  private static final String ANY_YEAR = "*";

  /** Decoded column, code column, codebook variable. */
  private static final String[][] CODED_COLUMNS = {
      {"DAY_WEEKNAME", "DAY_WEEK", "DAY_WEEK"},
      {"WEATHERNAME", "WEATHER", "WEATHER"},
      {"LGT_CONDNAME", "LGT_COND", "LGT_COND"},
      {"HARM_EVNAME", "HARM_EV", "HARM_EV"},
      {"MAN_COLLNAME", "MAN_COLL", "MAN_COLL"},
      {"FUNC_SYSNAME", "ROAD_FNC", "ROAD_FNC"},
  };

  private static final Map<String, String> LABELS = loadCodebook();

  @Override public List<Map<String, Object>> transform(Map<String, Object> row, RowContext context) {
    String dimension = context.getDimensionValues().get("effective_year");
    if (dimension == null) {
      throw new IllegalStateException("FARS rows need the effective_year dimension value");
    }
    int year = Integer.parseInt(dimension);
    if (year < FIRST_DECODED_YEAR || year > LAST_DECODED_YEAR) {
      return Collections.singletonList(row);
    }
    if (!row.containsKey("STATENAME")) {
      row.put("STATENAME", required(ANY_YEAR, "STATE", String.valueOf(code(row, "STATE"))));
    }
    if (year <= LAST_NORMALIZED_YEAR) {
      normalize(row, year);
    }
    for (String[] column : CODED_COLUMNS) {
      if (year < FIRST_ROAD_FUNCTION_YEAR && "ROAD_FNC".equals(column[1])) {
        row.put(column[0], null);
      } else if (!row.containsKey(column[0])) {
        row.put(column[0], required(dimension, column[2], String.valueOf(code(row, column[1]))));
      }
    }
    decodePlace(row, "COUNTY");
    decodePlace(row, "CITY");
    return Collections.singletonList(row);
  }

  private static void normalize(Map<String, Object> row, int year) {
    row.put("YEAR", String.valueOf(year));
    if (year < FIRST_VEHICLE_TOTAL_YEAR) {
      row.put("VE_TOTAL", String.valueOf(code(row, "VE_FORMS")));
    }
    if (year < FIRST_PEDESTRIAN_COUNT_YEAR) {
      row.put("PEDS", null);
    }
    if (year < FIRST_COORDINATE_YEAR) {
      row.put("LATITUDE", null);
      row.put("LONGITUD", null);
    }
    // Dade County (025) was renamed Miami-Dade (086) in 1997; later FARS files use 086.
    if (code(row, "STATE") == 12 && code(row, "COUNTY") == 25) {
      row.put("COUNTY", "86");
    }
  }

  private static void decodePlace(Map<String, Object> row, String variable) {
    String nameColumn = variable + "NAME";
    if (row.containsKey(nameColumn)) {
      return;
    }
    int code = code(row, variable);
    String label = LABELS.get(key(ANY_YEAR, variable, String.valueOf(code)));
    if (label == null) {
      label = LABELS.get(key(ANY_YEAR, variable, code(row, "STATE") + "-" + code));
    }
    row.put(nameColumn, label);
  }

  private static int code(Map<String, Object> row, String column) {
    Object value = row.get(column);
    if (value == null) {
      throw new IllegalStateException("FARS row has no " + column + " value: " + row);
    }
    return Integer.parseInt(value.toString().trim());
  }

  private static String required(String year, String variable, String code) {
    String label = LABELS.get(key(year, variable, code));
    if (label == null) {
      throw new IllegalStateException(
          "FARS codebook has no " + variable + " code " + code + " for year " + year);
    }
    return label;
  }

  private static String key(String year, String variable, String code) {
    return year + '\t' + variable + '\t' + code;
  }

  private static Map<String, String> loadCodebook() {
    InputStream stream = FarsCodeDecodeTransformer.class.getResourceAsStream(CODEBOOK);
    if (stream == null) {
      throw new IllegalStateException("Missing resource " + CODEBOOK);
    }
    Map<String, String> labels = new HashMap<String, String>();
    try (BufferedReader reader =
        new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
      String line = reader.readLine();
      while (line != null) {
        int split = line.lastIndexOf('\t');
        labels.put(line.substring(0, split), line.substring(split + 1));
        line = reader.readLine();
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return Collections.unmodifiableMap(labels);
  }
}
