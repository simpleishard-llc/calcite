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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Business Dynamics Statistics firm-age and firm-size tables, read from the Census Bureau bulk
 * files {@code bds{vintage}_{file}.csv} where {@code file} is {@code fa}, {@code fz},
 * {@code fa_fz}, {@code st_fa} or {@code st_fz} (dimension {@code bds_file}).
 *
 * <p>The bulk files are used instead of the {@code timeseries/bds} API because the files mark
 * withheld cells ({@code D} disclosure, {@code S} data quality, {@code X} structurally missing,
 * {@code N} rate not computable) while the API returns {@code 0} for the same cells. Those four
 * flags become NULL; any other non-numeric cell fails the load.
 */
public class BdsFirmCharacteristicsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Class label used for the characteristic a file is not broken down by. */
  static final String ALL = "all";

  private static final String LEFT_CENSORED = "Left Censored";

  /** Ordering prefix the bulk files put on every class label, e.g. {@code "d) 20 to 99"}. */
  private static final Pattern LABEL_PREFIX = Pattern.compile("^[a-z]\\) (.+)$");
  private static final Pattern RANGE = Pattern.compile("^(\\d+) to (\\d+)$");
  private static final Pattern OPEN_ENDED = Pattern.compile("^(\\d+)\\+$");
  private static final Pattern SINGLE = Pattern.compile("^(\\d+)$");

  /** Source header to output column, for the integer measures. */
  private static final String[][] COUNTS = {
      {"firms", "firms"},
      {"estabs", "establishments"},
      {"emp", "employees"},
      {"denom", "dhs_denominator"},
      {"estabs_entry", "establishments_entry"},
      {"estabs_exit", "establishments_exit"},
      {"job_creation", "job_creation"},
      {"job_creation_births", "job_creation_births"},
      {"job_creation_continuers", "job_creation_continuers"},
      {"job_destruction", "job_destruction"},
      {"job_destruction_deaths", "job_destruction_deaths"},
      {"job_destruction_continuers", "job_destruction_continuers"},
      {"net_job_creation", "net_job_creation"},
      {"firmdeath_firms", "firm_deaths"},
      {"firmdeath_estabs", "firm_death_establishments"},
      {"firmdeath_emp", "firm_death_employees"}
  };

  /** Source header to output column, for the rates (percent). */
  private static final String[][] RATES = {
      {"estabs_entry_rate", "establishments_entry_rate"},
      {"estabs_exit_rate", "establishments_exit_rate"},
      {"job_creation_rate", "job_creation_rate"},
      {"job_creation_rate_births", "job_creation_rate_births"},
      {"job_destruction_rate", "job_destruction_rate"},
      {"job_destruction_rate_deaths", "job_destruction_rate_deaths"},
      {"net_job_creation_rate", "net_job_creation_rate"},
      {"reallocation_rate", "reallocation_rate"}
  };

  @Override public String transform(String response, RequestContext context) {
    String file = required(context, "bds_file");
    String vintage = required(context, "bds_vintage");
    boolean byState = file.startsWith("st_");
    String cut = byState ? file.substring(3) : file;
    boolean byAge = "fa".equals(cut) || "fa_fz".equals(cut);
    boolean bySize = "fz".equals(cut) || "fa_fz".equals(cut);
    if (!byAge && !bySize) {
      throw new IllegalStateException("bds_firm_characteristics: unknown bds_file '" + file + "'");
    }
    String breakdown = byAge && bySize ? "firm_age_by_size" : byAge ? "firm_age" : "firm_size";
    String url = context.getUrl();

    try (BufferedReader reader = new BufferedReader(new StringReader(response))) {
      String headerRecord = CsvRecordReader.readRecord(reader);
      if (headerRecord == null) {
        throw new IllegalStateException("bds_firm_characteristics: empty file " + url);
      }
      List<String> header = CsvRecordReader.splitFields(headerRecord, ',');
      Map<String, Integer> index = new HashMap<String, Integer>();
      for (int i = 0; i < header.size(); i++) {
        index.put(header.get(i).trim(), Integer.valueOf(i));
      }
      int year = column(index, "year", url);
      int state = byState ? column(index, "st", url) : -1;
      int age = byAge ? column(index, "fage", url) : -1;
      int size = bySize ? column(index, "fsize", url) : -1;

      ArrayNode rows = MAPPER.createArrayNode();
      String record;
      while ((record = CsvRecordReader.readRecord(reader)) != null) {
        if (record.trim().isEmpty()) {
          continue;
        }
        List<String> cells = CsvRecordReader.splitFields(record, ',');
        if (cells.size() != header.size()) {
          throw new IllegalStateException("bds_firm_characteristics: " + cells.size()
              + " cells where the header has " + header.size() + " in " + url + ": " + record);
        }
        ObjectNode row = rows.addObject();
        row.put("year", Integer.parseInt(cells.get(year).trim()));
        row.put("geography", byState ? "state" : "national");
        if (byState) {
          row.put("state", cells.get(state).trim());
        } else {
          row.putNull("state");
        }
        row.put("breakdown", breakdown);
        putClass(row, "firm_age", byAge ? label(cells.get(age), url) : ALL, url);
        putClass(row, "firm_size", bySize ? label(cells.get(size), url) : ALL, url);
        for (String[] measure : COUNTS) {
          String value = value(cells, column(index, measure[0], url));
          if (value == null) {
            row.putNull(measure[1]);
          } else {
            row.put(measure[1], Long.parseLong(value));
          }
        }
        for (String[] measure : RATES) {
          String value = value(cells, column(index, measure[0], url));
          if (value == null) {
            row.putNull(measure[1]);
          } else {
            row.put(measure[1], Double.parseDouble(value));
          }
        }
        row.put("vintage", vintage);
      }
      if (rows.size() == 0) {
        throw new IllegalStateException("bds_firm_characteristics: no data rows in " + url);
      }
      return rows.toString();
    } catch (IOException e) {
      throw new IllegalStateException("bds_firm_characteristics: cannot read " + url, e);
    }
  }

  private static String required(RequestContext context, String name) {
    String v = context.getDimensionValues().get(name);
    if (v == null || v.isEmpty()) {
      throw new IllegalStateException("bds_firm_characteristics: dimension '" + name
          + "' missing from " + context.getDimensionValues());
    }
    return v;
  }

  private static int column(Map<String, Integer> index, String name, String url) {
    Integer i = index.get(name);
    if (i == null) {
      throw new IllegalStateException("bds_firm_characteristics: no column '" + name
          + "' in " + url + "; header is " + index.keySet());
    }
    return i.intValue();
  }

  private static String label(String raw, String url) {
    Matcher m = LABEL_PREFIX.matcher(raw.trim());
    if (!m.matches()) {
      throw new IllegalStateException("bds_firm_characteristics: unrecognised class label '"
          + raw + "' in " + url);
    }
    return m.group(1);
  }

  /** Writes a class label and its inclusive numeric bounds (NULL where the class has none). */
  private static void putClass(ObjectNode row, String column, String label, String url) {
    Integer min = null;
    Integer max = null;
    Matcher range = RANGE.matcher(label);
    Matcher open = OPEN_ENDED.matcher(label);
    Matcher single = SINGLE.matcher(label);
    if (range.matches()) {
      min = Integer.valueOf(range.group(1));
      max = Integer.valueOf(range.group(2));
    } else if (open.matches()) {
      min = Integer.valueOf(open.group(1));
    } else if (single.matches()) {
      min = Integer.valueOf(single.group(1));
      max = min;
    } else if (!ALL.equals(label) && !LEFT_CENSORED.equals(label)) {
      throw new IllegalStateException("bds_firm_characteristics: unrecognised " + column
          + " class '" + label + "' in " + url);
    }
    row.put(column, label);
    row.put(column + "_min", min);
    row.put(column + "_max", max);
  }

  /** The numeric text of a measure cell, or null when the source withholds it. */
  private static String value(List<String> cells, int i) {
    String v = cells.get(i).trim();
    if ("D".equals(v) || "S".equals(v) || "X".equals(v) || "N".equals(v)) {
      return null;
    }
    return v;
  }
}
