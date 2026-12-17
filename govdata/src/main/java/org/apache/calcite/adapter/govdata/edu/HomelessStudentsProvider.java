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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code homeless_students} — McKinney-Vento homeless students enrolled in public
 * schools, EDFacts file specification FS118 (data group DG655), as published by ED Data Express.
 *
 * <p>Each school year is one zip for districts (LEA) and, from 2019-20, one for states (SEA, which
 * also carries the national row). The file addresses are fixed per year: the data library page
 * that lists them answers a browser challenge, so it is not read at run time, while each file is a
 * plain download. No state file is listed for 2018-19, so that year has district rows only; state
 * figures are not summed from district rows because district small cells are suppressed.
 *
 * <p>The source is long format with one of {@code Subgroup}, {@code Characteristics} (primary
 * nighttime residence) or a grade in {@code Age/Grade} set per row; each becomes a
 * {@code category_type} / {@code category} pair. On the other rows {@code Age/Grade} states the
 * grade span the count covers and is kept as {@code grade_span}. The suppression marker
 * {@code S} becomes a null count. A label not listed here is an error.
 *
 * <p>The {@code year} dimension is the school year's starting calendar year (2023-24 is 2023).
 */
public class HomelessStudentsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(HomelessStudentsProvider.class);

  private static final String BASE = "https://eddataexpress.ed.gov/sites/default/files/data_download/";

  private static final String USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) GovData/1.0";

  /** School year (starting calendar year) to the state file's library entry id. */
  private static final Map<Integer, Integer> SEA_IDS = new HashMap<Integer, Integer>();

  /** School year (starting calendar year) to the district file's library entry id. */
  private static final Map<Integer, Integer> LEA_IDS = new HashMap<Integer, Integer>();

  /** Source label to {category_type, category}. */
  private static final Map<String, String[]> SUBGROUPS = new HashMap<String, String[]>();

  /** Source nighttime-residence label to category. */
  private static final Map<String, String> RESIDENCES = new HashMap<String, String>();

  /** Source grade label to category. */
  private static final Map<String, String> GRADES = new HashMap<String, String>();

  /** Source grade-span label to grade_span. */
  private static final Map<String, String> SPANS = new HashMap<String, String>();

  static {
    LEA_IDS.put(2018, 2111);
    LEA_IDS.put(2019, 6526);
    LEA_IDS.put(2020, 8321);
    LEA_IDS.put(2021, 11718);
    LEA_IDS.put(2022, 14287);
    LEA_IDS.put(2023, 15929);
    SEA_IDS.put(2019, 6525);
    SEA_IDS.put(2020, 8320);
    SEA_IDS.put(2021, 11716);
    SEA_IDS.put(2022, 14792);
    SEA_IDS.put(2023, 15621);

    subgroup("All Students", "total", "all");
    subgroup("All Students in SEA", "total", "all");
    subgroup("All Students in LEA", "total", "all");
    subgroup("Children with disabilities", "student_group", "children_with_disabilities");
    subgroup("Children with one or more disabilities (IDEA)", "student_group",
        "children_with_disabilities");
    subgroup("English Learner", "student_group", "english_learner");
    subgroup("Migratory students", "student_group", "migratory");
    subgroup("Unaccompanied Youth", "student_group", "unaccompanied_youth");
    subgroup("American Indian or Alaska Native", "race_ethnicity",
        "american_indian_or_alaska_native");
    subgroup("Asian", "race_ethnicity", "asian");
    subgroup("Black or African American", "race_ethnicity", "black");
    subgroup("Hispanic/Latino", "race_ethnicity", "hispanic");
    subgroup("Native Hawaiian or Other Pacific Islander", "race_ethnicity",
        "native_hawaiian_or_pacific_islander");
    subgroup("Two or more races", "race_ethnicity", "two_or_more_races");
    subgroup("White", "race_ethnicity", "white");

    RESIDENCES.put("Doubled-up", "doubled_up");
    RESIDENCES.put("Unsheltered", "unsheltered");
    RESIDENCES.put("Hotels/motels", "hotels_motels");
    RESIDENCES.put("Shelters transitional housing", "sheltered");
    RESIDENCES.put("Shelters, transitional housing, or awaiting foster care", "sheltered");

    GRADES.put("Age 3 through 5 (Not Kindergarten)", "age_3_to_5_not_kindergarten");
    GRADES.put("Kindergarten", "kindergarten");
    for (int g = 1; g <= 13; g++) {
      GRADES.put("Grade " + g, "grade_" + g);
    }
    GRADES.put("Ungraded", "ungraded");

    SPANS.put("Pre-K through 12th grade", "pk_12");
    SPANS.put("Kindergarten through 12th grade", "k_12");
  }

  private static void subgroup(String label, String type, String category) {
    SUBGROUPS.put(label, new String[] {type, category});
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      year = variables.get("year");
    }
    if (year == null || year.trim().isEmpty()) {
      throw new IOException("homeless_students: no year in dimension variables " + variables);
    }
    int yearInt = Integer.parseInt(year.trim());
    if (!LEA_IDS.containsKey(yearInt)) {
      throw new IOException("homeless_students: no FS118 file is configured for school year "
          + yearInt);
    }
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    if (SEA_IDS.containsKey(yearInt)) {
      readFile(yearInt, SEA_IDS.get(yearInt), "SEA", rows);
    }
    readFile(yearInt, LEA_IDS.get(yearInt), "LEA", rows);
    LOGGER.info("homeless_students: {} rows for school year {}", rows.size(), yearInt);
    return new ArrayList<Map<String, Object>>(rows.values()).iterator();
  }

  private static void readFile(int year, int id, String level,
      Map<String, Map<String, Object>> rows) throws IOException {
    String name = String.format(Locale.ROOT, "SY%02d%02d_FS118_DG655_%s", year % 100,
        (year + 1) % 100, level);
    String url = BASE + "EID_" + id + "/" + name + "_data_files.zip";
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(180000);
    conn.setRequestProperty("User-Agent", USER_AGENT);
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != HttpURLConnection.HTTP_OK) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = CompleteBody.of(conn); ZipInputStream zin = new ZipInputStream(is)) {
      ZipEntry entry;
      while ((entry = zin.getNextEntry()) != null) {
        if (entry.getName().equalsIgnoreCase(name + ".csv")) {
          int before = rows.size();
          readCsv(zin, year, level, rows);
          if (rows.size() == before) {
            throw new IOException("homeless_students: no rows in " + name + " from " + url);
          }
          // Drain the rest so CompleteBody sees the whole response.
          byte[] buf = new byte[65536];
          while (is.read(buf) >= 0) {
            continue;
          }
          return;
        }
      }
    }
    throw new IOException("homeless_students: " + name + ".csv is not in " + url);
  }

  static void readCsv(InputStream in, int year, String level,
      Map<String, Map<String, Object>> rows) throws IOException {
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    List<String> headers = null;
    String line;
    while ((line = CsvRecordReader.readRecord(reader)) != null) {
      if (line.startsWith("\uFEFF")) {
        line = line.substring(1);
      }
      if (headers == null) {
        headers = new ArrayList<String>();
        for (String h : CsvRecordReader.splitFields(line, ',')) {
          headers.add(h.trim().toLowerCase(Locale.ROOT));
        }
        continue;
      }
      if (line.trim().isEmpty()) {
        continue;
      }
      addRow(headers, CsvRecordReader.splitFields(line, ','), year, level, rows);
    }
    if (headers == null) {
      throw new IOException("homeless_students: empty " + level + " file for " + year);
    }
  }

  private static void addRow(List<String> h, List<String> v, int year, String level,
      Map<String, Map<String, Object>> rows) throws IOException {
    String schoolYear = require(h, v, "school year");
    if (!schoolYear.equals(year + "-" + (year + 1))) {
      throw new IOException("homeless_students: school year " + schoolYear + " in the "
          + year + " file");
    }
    String state = require(h, v, "state");
    String leaid = null;
    String geo;
    if ("LEA".equals(level)) {
      geo = "district";
      leaid = require(h, v, "nces lea id");
      // The 2018-19 file drops the leading zero.
      while (leaid.length() < 7) {
        leaid = "0" + leaid;
      }
    } else {
      geo = "UNITED STATES".equals(state) ? "national" : "state";
    }

    String subgroup = col(h, v, "subgroup");
    String residence = col(h, v, "characteristics");
    String ageGrade = col(h, v, "age/grade");
    String type;
    String category;
    String span = null;
    if (subgroup != null && residence == null) {
      String[] mapped = SUBGROUPS.get(subgroup);
      if (mapped == null) {
        throw new IOException("homeless_students: unknown Subgroup " + subgroup);
      }
      type = mapped[0];
      category = mapped[1];
      span = span(ageGrade);
    } else if (residence != null && subgroup == null) {
      type = "nighttime_residence";
      category = RESIDENCES.get(residence);
      if (category == null) {
        throw new IOException("homeless_students: unknown Characteristics " + residence);
      }
      span = span(ageGrade);
    } else if (subgroup == null && ageGrade != null) {
      type = "grade";
      category = GRADES.get(ageGrade);
      if (category == null) {
        throw new IOException("homeless_students: unknown Age/Grade " + ageGrade);
      }
    } else {
      throw new IOException("homeless_students: row without exactly one category: " + v);
    }

    String value = require(h, v, "value");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", Integer.valueOf(year));
    row.put("geo_level", geo);
    row.put("state_name", state);
    row.put("leaid", leaid);
    row.put("lea_name", col(h, v, "lea"));
    row.put("category_type", type);
    row.put("category", category);
    row.put("grade_span", span);
    row.put("student_count", "S".equals(value) ? null : Long.valueOf(value));
    String key = geo + "|" + state + "|" + leaid + "|" + type + "|" + category;
    if (rows.put(key, row) != null) {
      throw new IOException("homeless_students: two rows for " + key + " in " + year);
    }
  }

  private static String span(String label) throws IOException {
    if (label == null) {
      return null;
    }
    String span = SPANS.get(label);
    if (span == null) {
      throw new IOException("homeless_students: unknown grade span " + label);
    }
    return span;
  }

  private static String require(List<String> h, List<String> v, String name) throws IOException {
    String s = col(h, v, name);
    if (s == null) {
      throw new IOException("homeless_students: row without " + name + ": " + v);
    }
    return s;
  }

  private static String col(List<String> headers, List<String> values, String name) {
    int i = headers.indexOf(name);
    if (i < 0 || i >= values.size()) {
      return null;
    }
    String v = values.get(i).trim();
    return v.isEmpty() ? null : v;
  }
}
