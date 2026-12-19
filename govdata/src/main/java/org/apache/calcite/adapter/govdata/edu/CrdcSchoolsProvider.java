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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for {@code crdc_schools}. Collections through 2021-22 come from the Urban
 * Institute API (this provider returns null, so the YAML's HTTP source is used). The Urban API
 * has no 2023-24 data, so that collection is read from the CRDC public-use zip and mapped onto
 * the columns and codes the Urban rows use.
 *
 * <p>Urban's codes: Yes/No become 1/0; the CRDC's {@code -9} (not applicable) becomes
 * {@code -2}; the other reserve codes become {@code -1}. A code outside the known set fails the
 * load. FTE values are rounded to two decimals, as Urban's are.
 *
 * <p>The public-use files carry no NCES school ID apart from the CRDC key, so {@code ncessch}
 * is the key itself, and null for the CRDC's placeholder school IDs (999xx), which are not NCES
 * IDs. The zip has no chronic absenteeism file, so that topic has no rows for 2023-24.
 */
public class CrdcSchoolsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CrdcSchoolsProvider.class);

  /** First school year read from the public-use files. */
  private static final int FIRST_FILE_YEAR = 2023;

  /** Target column and source column, per topic. */
  private static final String[][] DIRECTORY = {
      {"charter_crdc", "SCH_STATUS_CHARTER"},
      {"magnet_crdc", "SCH_STATUS_MAGNET"},
      {"alt_school", "SCH_STATUS_ALT"},
      {"primarily_serve_students_w_dis", "SCH_STATUS_SPED"},
  };
  private static final String[][] OFFENSES = {
      {"firearm_incident_ind", "SCH_FIREARM_IND"},
      {"homicide_ind", "SCH_HOMICIDE_IND"},
      {"rape_incidents", "SCH_OFFENSE_RAPE"},
      {"sexual_battery_incidents", "SCH_OFFENSE_BATT"},
      {"attack_w_weapon_incidents", "SCH_OFFENSE_ATTWW"},
      {"attack_no_weapon_incidents", "SCH_OFFENSE_ATTWOW"},
      {"possession_firearm_incidents", "SCH_OFFENSE_POSSWX"},
  };
  private static final String[][] STAFF = {
      {"teachers_fte_crdc", "SCH_FTETEACH_TOT"},
      {"teachers_certified_fte", "SCH_FTETEACH_CERT"},
      {"teachers_uncertified_fte", "SCH_FTETEACH_NOTCERT"},
      {"counselors_fte", "SCH_FTECOUNSELORS"},
      {"psychologists_fte", "SCH_FTESERVICES_PSY"},
      {"social_workers_fte", "SCH_FTESERVICES_SOC"},
      {"nurses_fte", "SCH_FTESERVICES_NUR"},
      {"security_guard_fte", "SCH_FTESECURITY_GUA"},
      {"law_enforcement_fte", "SCH_FTESECURITY_LEO"},
  };

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      year = variables.get("year");
    }
    String topic = variables.get("crdc_topic");
    if (year == null || topic == null) {
      throw new IOException("crdc_schools: missing year or crdc_topic in " + variables);
    }
    int yearInt = Integer.parseInt(year.trim());
    if (yearInt < FIRST_FILE_YEAR) {
      return null;
    }
    if (yearInt != FIRST_FILE_YEAR) {
      throw new IOException("crdc_schools: no supported CRDC collection for school year "
          + yearInt);
    }
    if ("chronic-absenteeism".equals(topic)) {
      LOGGER.info("crdc_schools: the {} CRDC files have no chronic absenteeism data", yearInt);
      return Collections.<Map<String, Object>>emptyList().iterator();
    }
    CrdcArchive archive = new CrdcArchive(yearInt);
    String file = fileFor(topic);
    List<Map<String, Object>> rows =
        rows(yearInt, topic, archive.readSchoolCsv(file), archive.url());
    LOGGER.info("crdc_schools: {} {} rows for school year {} from {}", rows.size(), topic,
        yearInt, archive.url());
    return rows.iterator();
  }

  static String fileFor(String topic) throws IOException {
    if ("directory".equals(topic)) {
      return "School Characteristics.csv";
    }
    if ("offenses".equals(topic)) {
      return "Offenses.csv";
    }
    if ("teachers-staff".equals(topic)) {
      return "School Support.csv";
    }
    throw new IOException("crdc_schools: unknown crdc_topic " + topic);
  }

  /** Maps one topic's school-level CSV onto {@code crdc_schools} rows. */
  static List<Map<String, Object>> rows(int year, String topic, byte[] csv, String url)
      throws IOException {
    String file = fileFor(topic);
    String[][] columns = "directory".equals(topic) ? DIRECTORY
        : "offenses".equals(topic) ? OFFENSES : STAFF;
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(new ByteArrayInputStream(csv), StandardCharsets.UTF_8))) {
      String line = CsvRecordReader.readRecord(reader);
      if (line == null) {
        throw new IOException("crdc_schools: empty " + file + " in " + url);
      }
      Map<String, Integer> header = new LinkedHashMap<String, Integer>();
      List<String> names = CsvRecordReader.splitFields(line, ',');
      for (int i = 0; i < names.size(); i++) {
        String name = names.get(i).trim().toUpperCase(Locale.ROOT);
        header.put(name.startsWith("\uFEFF") ? name.substring(1) : name, i);
      }
      int iKey = require(header, "COMBOKEY", file, url);
      int iLea = require(header, "LEAID", file, url);
      int[] source = new int[columns.length];
      for (int i = 0; i < columns.length; i++) {
        source[i] = require(header, columns[i][1], file, url);
      }
      Set<String> seen = new HashSet<String>();
      while ((line = CsvRecordReader.readRecord(reader)) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }
        List<String> v = CsvRecordReader.splitFields(line, ',');
        String key = v.get(iKey).trim();
        String leaid = v.get(iLea).trim();
        if (key.length() != 12 || leaid.length() != 7 || !seen.add(key)) {
          throw new IOException("crdc_schools: malformed or repeated COMBOKEY '" + key
              + "' (LEAID '" + leaid + "') in " + file + " of " + url);
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("year", year);
        row.put("crdc_topic", topic);
        row.put("crdc_id", key);
        row.put("ncessch", key.startsWith("999", 7) ? null : key);
        row.put("leaid", leaid);
        row.put("fips", Integer.parseInt(leaid.substring(0, 2)));
        for (int i = 0; i < columns.length; i++) {
          row.put(columns[i][0], value(columns[i], v.get(source[i]).trim()));
        }
        out.add(row);
      }
    }
    return out;
  }

  private static int require(Map<String, Integer> header, String name, String file, String url)
      throws IOException {
    Integer i = header.get(name);
    if (i == null) {
      throw new IOException("crdc_schools: column " + name + " not in " + file + " of " + url);
    }
    return i;
  }

  /** One source cell in Urban's coding; null when the cell is blank. */
  private static Object value(String[] column, String s) throws IOException {
    if (s.isEmpty()) {
      return null;
    }
    boolean isDouble = !column[1].startsWith("SCH_STATUS_")
        && !"SCH_FIREARM_IND".equals(column[1]);
    int code;
    if ("Yes".equals(s)) {
      code = 1;
    } else if ("No".equals(s)) {
      code = 0;
    } else {
      BigDecimal n = new BigDecimal(s);
      if (n.signum() >= 0) {
        return Double.valueOf(n.setScale(2, RoundingMode.HALF_UP).doubleValue());
      }
      code = reserveCode(column[1], n.intValueExact());
    }
    return isDouble ? (Object) Double.valueOf(code) : (Object) Integer.valueOf(code);
  }

  private static int reserveCode(String column, int code) throws IOException {
    switch (code) {
    case -9:
      return -2;
    case -3:
    case -5:
    case -6:
    case -11:
      return -1;
    default:
      throw new IOException("crdc_schools: unknown reserve code " + code + " in " + column);
    }
  }
}
