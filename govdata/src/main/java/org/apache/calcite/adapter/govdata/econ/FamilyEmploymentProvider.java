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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * DataProvider for {@code econ.family_employment_characteristics}: the BLS Marital and Family
 * Labor Force Statistics database (flat files {@code pub/time.series/fm/}), the historical series
 * behind the annual Employment Characteristics of Families release.
 *
 * <p>The data file holds (series, year, value) only. What a series measures is carried by code
 * columns of the series catalog, each decoded here through its own code file, so one output row is
 * one series-year with its dimensions spelled out.
 *
 * <p>download.bls.gov answers HTTP 403 to non-browser clients, so every file is read through the
 * headed browser session configured by the table's source parameters.
 */
public class FamilyEmploymentProvider implements CachingDataProvider {

  /** Data file name; the other files are read from the same directory. */
  private static final String DATA_FILE = "fm.data.1.AllData";
  private static final String SERIES_FILE = "fm.series";

  /** Code files, named by the series column prefix they decode (plus the footnote list). */
  private static final String[] CODE_FILES = {
      "chld", "fchld", "ftyp", "lfst", "mari", "race", "frace", "orig", "forig", "sexs",
      "fhlf", "hhlf", "mwlf", "fnme", "fnmu", "ftpt", "prlf", "misclf", "fdat", "tdat",
      "footnote"
  };

  /** Series columns with no decoded output; they must stay "not applicable" on every series. */
  private static final String[] UNUSED_CODES = {"fnmatwk", "fnmlf", "fnmws", "wkst"};

  /** Reads one file of the FM directory. */
  interface Files {
    byte[] read(String url) throws IOException;
  }

  private final Function<Map<String, String>, Files> clients;

  public FamilyEmploymentProvider() {
    this(parameters -> url -> {
      byte[] body = HeadedPageSession.get(parameters).fetchBytes(url);
      if (body == null) {
        throw new IOException("BLS FM: HTTP 404 for " + url);
      }
      return body;
    });
  }

  FamilyEmploymentProvider(Function<Map<String, String>, Files> clients) {
    this.clients = clients;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String dataUrl = config.getSource() != null ? config.getSource().getUrl() : null;
    if (dataUrl == null || !dataUrl.endsWith("/" + DATA_FILE)) {
      throw new IOException("BLS FM: source.url must be the " + DATA_FILE + " file, got "
          + dataUrl);
    }
    String directory = dataUrl.substring(0, dataUrl.length() - DATA_FILE.length());
    Files files = clients.apply(config.getSource().getParameters());

    Map<String, Map<String, String>> codes = new HashMap<String, Map<String, String>>();
    for (String name : CODE_FILES) {
      codes.put(name, codeMap(read(rawCache, files, directory + "fm." + name), name));
    }
    Map<String, Map<String, Object>> series = seriesDimensions(
        read(rawCache, files, directory + SERIES_FILE), codes);
    return rows(read(rawCache, files, dataUrl), series, codes.get("footnote")).iterator();
  }

  private static List<Map<String, String>> read(RawCache rawCache, Files files, String url)
      throws IOException {
    try (InputStream in =
            rawCache.openStream(url, () -> new ByteArrayInputStream(files.read(url)));
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      return parseTsv(reader, url);
    }
  }

  /** Parses a BLS tab-separated file into rows keyed by the trimmed header names. */
  static List<Map<String, String>> parseTsv(BufferedReader reader, String url) throws IOException {
    String header = reader.readLine();
    if (header == null || header.indexOf('\t') < 0) {
      throw new IOException("BLS FM: not a tab-separated file: " + url);
    }
    String[] names = header.split("\t", -1);
    List<Map<String, String>> rows = new ArrayList<Map<String, String>>();
    for (String line = reader.readLine(); line != null; line = reader.readLine()) {
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] cells = line.split("\t", -1);
      Map<String, String> row = new HashMap<String, String>();
      for (int i = 0; i < names.length; i++) {
        row.put(names[i].trim(), i < cells.length ? cells[i].trim() : "");
      }
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("BLS FM: no rows in " + url);
    }
    return rows;
  }

  private static Map<String, String> codeMap(List<Map<String, String>> rows, String name)
      throws IOException {
    Map<String, String> map = new HashMap<String, String>();
    for (Map<String, String> row : rows) {
      String code = row.get(name + "_code");
      String text = row.get(name + "_text");
      if (code == null || text == null) {
        throw new IOException("BLS FM: fm." + name + " lacks " + name + "_code/" + name + "_text");
      }
      map.put(code, text);
    }
    return map;
  }

  /** The label of the series' code, or null when the code is the file's "N/A". */
  private static String label(Map<String, String> series, String name,
      Map<String, Map<String, String>> codes) throws IOException {
    String code = series.get(name + "_code");
    String text = codes.get(name).get(code);
    if (text == null) {
      throw new IOException("BLS FM: series " + series.get("series_id") + " has unknown " + name
          + "_code '" + code + "'");
    }
    return "N/A".equals(text) ? null : text;
  }

  /** Of two code columns meaning the same thing (person and family series), the one that is set. */
  private static String either(Map<String, String> series, String first, String second,
      Map<String, Map<String, String>> codes) throws IOException {
    String a = label(series, first, codes);
    String b = label(series, second, codes);
    if (a != null && b != null) {
      throw new IOException("BLS FM: series " + series.get("series_id") + " sets both " + first
          + "_code and " + second + "_code");
    }
    return a != null ? a : b;
  }

  /** The decoded, year-independent columns of every series, keyed by series id. */
  static Map<String, Map<String, Object>> seriesDimensions(List<Map<String, String>> catalog,
      Map<String, Map<String, String>> codes) throws IOException {
    Map<String, Map<String, Object>> result = new HashMap<String, Map<String, Object>>();
    for (Map<String, String> s : catalog) {
      String id = s.get("series_id");
      for (String unused : UNUSED_CODES) {
        String code = s.get(unused + "_code");
        if (!"00".equals(code)) {
          throw new IOException("BLS FM: series " + id + " uses " + unused + "_code '" + code
              + "', which has no output column");
        }
      }
      String group;
      if (id.startsWith("FMUF")) {
        group = "family";
      } else if (id.startsWith("FMUP")) {
        group = "person";
      } else {
        throw new IOException("BLS FM: unrecognised series id " + id);
      }
      boolean percent = label(s, "tdat", codes).startsWith("Percent")
          || label(s, "fdat", codes) != null && label(s, "fdat", codes).startsWith("Percent");
      Map<String, Object> d = new LinkedHashMap<String, Object>();
      d.put("series_id", id);
      d.put("series_title", s.get("series_title"));
      d.put("series_group", group);
      d.put("unit", percent ? "percent" : "thousands");
      d.put("family_type", label(s, "ftyp", codes));
      d.put("own_children", either(s, "chld", "fchld", codes));
      d.put("labor_force_measure", label(s, "lfst", codes));
      d.put("sex", label(s, "sexs", codes));
      d.put("marital_status", label(s, "mari", codes));
      d.put("race", either(s, "race", "frace", codes));
      d.put("ethnicity", either(s, "orig", "forig", codes));
      d.put("mother_wife_status", label(s, "mwlf", codes));
      d.put("father_husband_status", label(s, "fhlf", codes));
      d.put("householder_status", label(s, "hhlf", codes));
      d.put("spouse_combination", label(s, "prlf", codes));
      d.put("other_employment_combination", label(s, "misclf", codes));
      d.put("members_employed", label(s, "fnme", codes));
      d.put("members_unemployed", label(s, "fnmu", codes));
      d.put("usual_hours", label(s, "ftpt", codes));
      result.put(id, d);
    }
    return result;
  }

  /** One output row per annual observation in the data file. */
  static List<Map<String, Object>> rows(List<Map<String, String>> data,
      Map<String, Map<String, Object>> series, Map<String, String> footnotes) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(data.size());
    for (Map<String, String> observation : data) {
      String id = observation.get("series_id");
      Map<String, Object> dimensions = series.get(id);
      if (dimensions == null) {
        throw new IOException("BLS FM: series " + id + " is in the data but not the catalog");
      }
      if (!"A01".equals(observation.get("period"))) {
        throw new IOException("BLS FM: series " + id + " has non-annual period "
            + observation.get("period"));
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(observation.get("year")));
      row.putAll(dimensions);
      String value = observation.get("value");
      row.put("value", "-".equals(value) ? null : Double.valueOf(value));
      row.put("footnote", footnoteText(observation.get("footnote_codes"), footnotes, id));
      rows.add(row);
    }
    return rows;
  }

  private static String footnoteText(String codes, Map<String, String> footnotes, String id)
      throws IOException {
    if (codes.isEmpty()) {
      return null;
    }
    StringBuilder text = new StringBuilder();
    for (String code : codes.split(",")) {
      String footnote = footnotes.get(code.trim());
      if (footnote == null) {
        throw new IOException("BLS FM: series " + id + " has unknown footnote code " + code);
      }
      if (text.length() > 0) {
        text.append(' ');
      }
      text.append(footnote);
    }
    return text.toString();
  }
}
