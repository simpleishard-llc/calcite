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
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * DataProvider for {@code crdc_discipline}: student discipline by school from the Civil Rights
 * Data Collection (CRDC) public-use files, one row per school, level (preschool or K-12) and
 * student group, for the 2017-18, 2020-21, 2021-22 and 2023-24 collections.
 *
 * <p>The source splits K-12 discipline into students without disabilities, students with
 * disabilities served under IDEA and students served only under Section 504. The
 * {@code total}, sex and race groups add the first two, which is what OCR's published national
 * figures count (the CRDC collects no race for Section 504-only students); those students are
 * the separate {@code section_504} group. Preschool columns cover all children, with IDEA and
 * 504 as subsets. Enrollment and days missed are reported for all students.
 *
 * <p>Collections differ: 2020-21 has a single preschool "one or more suspensions" count where
 * the others split one and more than one; nonbinary ({@code _X}) and preschool Section 504
 * columns exist only from the collection that first asked for them; {@code EL} was
 * {@code LEP} before 2021-22; and 2023-24 moved preschool into its own file. The CRDC's
 * negative codes (not applicable, suppressed, not reported) are dropped, so a value is null when
 * nothing was reported.
 */
public class CrdcDisciplineProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CrdcDisciplineProvider.class);

  private static final String[] GROUPS = {
      "total", "male", "female", "nonbinary",
      "hispanic", "american_indian", "asian", "pacific_islander", "black", "white",
      "two_or_more",
      "english_learner", "idea", "section_504", "without_disabilities",
  };
  private static final int TOTAL = 0;
  private static final int MALE = 1;
  private static final int FEMALE = 2;
  private static final int NONBINARY = 3;
  private static final int RACE0 = 4;
  private static final int EL = 11;
  private static final int IDEA = 12;
  private static final int S504 = 13;
  private static final int WITHOUT = 14;

  /** Source race codes, in the order of the race groups starting at {@link #RACE0}. */
  private static final String[] RACES = {"HI", "AM", "AS", "HP", "BL", "WH", "TR"};
  private static final String[] SEXES = {"M", "F", "X"};

  private static final String[] MEASURES = {
      "enrollment", "in_school_suspensions", "oos_suspensions_single",
      "oos_suspensions_multiple", "students_suspended_oos", "expulsions_with_services",
      "expulsions_without_services", "expulsions_zero_tolerance", "students_expelled",
      "referrals_law_enforcement", "school_arrests", "oos_days_missed", "oos_instances",
  };
  private static final int ENROLLMENT = 0;
  private static final int ISS = 1;
  private static final int OOS_SINGLE = 2;
  private static final int OOS_MULTIPLE = 3;
  private static final int OOS_STUDENTS = 4;
  private static final int EXP_WITH = 5;
  private static final int EXP_WITHOUT = 6;
  private static final int EXP_ZERO = 7;
  private static final int EXPELLED = 8;
  private static final int REFERRALS = 9;
  private static final int ARRESTS = 10;
  private static final int DAYS = 11;
  private static final int INSTANCES = 12;

  private static final String[] LEVELS = {"preschool", "k12"};
  private static final int PS = 0;
  private static final int K12 = 1;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      year = variables.get("year");
    }
    if (year == null || year.trim().isEmpty()) {
      throw new IOException("crdc_discipline: no year in dimension variables " + variables);
    }
    int yearInt = Integer.parseInt(year.trim());
    if (yearInt != 2017 && yearInt != 2020 && yearInt != 2021 && yearInt != 2023) {
      throw new IOException("crdc_discipline: no supported CRDC collection for school year "
          + yearInt);
    }

    CrdcArchive archive = new CrdcArchive(yearInt);
    Collection collection = new Collection(yearInt);
    String[] files = yearInt >= 2023
        ? new String[] {"Enrollment.csv", "Suspensions.csv", "Expulsions.csv",
            "Referrals and Arrests.csv", "Preschool.csv"}
        : new String[] {"Enrollment.csv", "Suspensions.csv", "Expulsions.csv",
            "Referrals and Arrests.csv"};
    for (String file : files) {
      collection.load(file, archive.readSchoolCsv(file), archive.url());
    }
    LOGGER.info("crdc_discipline: {} schools for school year {}-{} from {}",
        collection.schools.size(), yearInt, (yearInt + 1) % 100, archive.url());
    return collection.rows();
  }

  /** One measure of one group at one level, as the sum of some source columns. */
  private static final class Cell {
    private final int slot;
    private final int[] columns;

    Cell(int slot, int[] columns) {
      this.slot = slot;
      this.columns = columns;
    }
  }

  private static int slot(int level, int group, int measure) {
    return (level * GROUPS.length + group) * MEASURES.length + measure;
  }

  private static final class School {
    private final String[] identity;
    /** Value per {@link #slot}; -1 means nothing reported. */
    private final int[] values = new int[LEVELS.length * GROUPS.length * MEASURES.length];

    School(String[] identity) {
      this.identity = identity;
      Arrays.fill(values, -1);
    }

    void add(int slot, long v) {
      long sum = v + Math.max(values[slot], 0);
      values[slot] = Math.toIntExact(sum);
    }
  }

  /** The files of one collection, merged by COMBOKEY. */
  static final class Collection {
    private final int year;
    final Map<String, School> schools = new LinkedHashMap<String, School>();

    Collection(int year) {
      this.year = year;
    }

    void load(String file, byte[] csv, String url) throws IOException {
      Charset charset = year == 2017 ? Charset.forName("windows-1252") : StandardCharsets.UTF_8;
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(new ByteArrayInputStream(csv), charset))) {
        String line = CsvRecordReader.readRecord(reader);
        if (line == null) {
          throw new IOException("crdc_discipline: empty " + file + " in " + url);
        }
        Header header = new Header(CsvRecordReader.splitFields(line, ','), file + " of " + url);
        int iKey = header.require("COMBOKEY");
        int[] identity = {
            header.require("LEAID"), header.require("LEA_STATE"), header.require("LEA_STATE_NAME"),
            header.require("LEA_NAME"), header.require("SCH_NAME"),
        };
        List<Cell> cells = cells(file, header);
        Set<String> seen = new HashSet<String>();
        while ((line = CsvRecordReader.readRecord(reader)) != null) {
          if (line.trim().isEmpty()) {
            continue;
          }
          List<String> v = CsvRecordReader.splitFields(line, ',');
          String key = v.get(iKey).trim();
          if (key.isEmpty() || !seen.add(key)) {
            throw new IOException("crdc_discipline: missing or repeated COMBOKEY '" + key
                + "' in " + file + " of " + url);
          }
          School school = schools.get(key);
          if (school == null) {
            String[] id = new String[identity.length];
            for (int i = 0; i < id.length; i++) {
              id[i] = v.get(identity[i]).trim();
            }
            school = new School(id);
            schools.put(key, school);
          }
          for (Cell cell : cells) {
            for (int column : cell.columns) {
              String s = v.get(column).trim();
              if (!s.isEmpty()) {
                long n = Long.parseLong(s);
                if (n >= 0) {
                  school.add(cell.slot, n);
                }
              }
            }
          }
        }
      }
    }

    private List<Cell> cells(String file, Header h) throws IOException {
      List<Cell> out = new ArrayList<Cell>();
      String el = year >= 2021 ? "EL" : "LEP";
      boolean preschoolHere = year >= 2023 ? "Preschool.csv".equals(file) : true;
      if ("Enrollment.csv".equals(file)) {
        allStudents(out, h, K12, ENROLLMENT, "ENR", el);
        if (year < 2023) {
          preschool(out, h, ENROLLMENT, "PSENR", el, year >= 2021);
        }
      } else if ("Preschool.csv".equals(file)) {
        preschool(out, h, ENROLLMENT, "PSENR", el, true);
        preschool(out, h, OOS_SINGLE, "PSDISC_SINGOOS", el, true);
        preschool(out, h, OOS_MULTIPLE, "PSDISC_MULTOOS", el, true);
        preschool(out, h, EXPELLED, "PSDISC_EXP", el, true);
        instances(out, h, PS, "PSOOSINSTANCES", "WODIS", "IDEA", "504");
      } else if ("Suspensions.csv".equals(file)) {
        discipline(out, h, ISS, "ISS", el);
        discipline(out, h, OOS_SINGLE, "SINGOOS", el);
        discipline(out, h, OOS_MULTIPLE, "MULTOOS", el);
        daysMissed(out, h, el);
        instances(out, h, K12, "OOSINSTANCES", "WODIS", "IDEA", "504");
        if (year < 2023 && preschoolHere) {
          if (year == 2020) {
            preschool(out, h, OOS_STUDENTS, "PSDISC_OOMOOS", el, false);
          } else {
            preschool(out, h, OOS_SINGLE, "PSDISC_SINGOOS", el, false);
            preschool(out, h, OOS_MULTIPLE, "PSDISC_MULTOOS", el, false);
          }
          // Before 2023-24 the preschool instance counts are all children and the IDEA subset.
          add(out, h, slot(PS, TOTAL, INSTANCES), "SCH_PSOOSINSTANCES_ALL");
          add(out, h, slot(PS, IDEA, INSTANCES), "SCH_PSOOSINSTANCES_IDEA");
        }
      } else if ("Expulsions.csv".equals(file)) {
        discipline(out, h, EXP_WITH, "EXPWE", el);
        discipline(out, h, EXP_WITHOUT, "EXPWOE", el);
        discipline(out, h, EXP_ZERO, "EXPZT", el);
        if (year < 2023) {
          preschool(out, h, EXPELLED, "PSDISC_EXP", el, false);
        }
      } else if ("Referrals and Arrests.csv".equals(file)) {
        discipline(out, h, REFERRALS, "REF", el);
        discipline(out, h, ARRESTS, "ARR", el);
      } else {
        throw new IOException("crdc_discipline: unexpected file " + file);
      }
      return out;
    }

    /** K-12 discipline, split in the source into without-disability, IDEA and 504-only. */
    private void discipline(List<Cell> out, Header h, int measure, String code, String el)
        throws IOException {
      String wodis = "DISCWODIS_" + code;
      String wdis = "DISCWDIS_" + code;
      String idea = wdis + "_IDEA";
      String s504 = "SCH_" + wdis + "_504";
      add(out, slot(K12, TOTAL, measure), h.bySex("TOT_" + wodis), h.bySex("TOT_" + idea));
      for (int s = 0; s < SEXES.length; s++) {
        int group = s == 0 ? MALE : s == 1 ? FEMALE : NONBINARY;
        add(out, slot(K12, group, measure), h.sex("TOT_" + wodis, s), h.sex("TOT_" + idea, s));
      }
      for (int r = 0; r < RACES.length; r++) {
        add(out, slot(K12, RACE0 + r, measure), h.bySex("SCH_" + wodis + "_" + RACES[r]),
            h.bySex("SCH_" + idea + "_" + RACES[r]));
      }
      add(out, slot(K12, EL, measure), h.bySex("SCH_" + wodis + "_" + el),
          h.bySex("SCH_" + wdis + "_" + el));
      add(out, slot(K12, IDEA, measure), h.bySex("TOT_" + idea));
      add(out, slot(K12, S504, measure), h.bySex(s504));
      add(out, slot(K12, WITHOUT, measure), h.bySex("TOT_" + wodis));
    }

    /** Counts the source reports for all students, with EL, IDEA and 504 as subsets. */
    private void allStudents(List<Cell> out, Header h, int level, int measure, String code,
        String el) throws IOException {
      add(out, slot(level, TOTAL, measure), h.bySex("TOT_" + code));
      for (int s = 0; s < SEXES.length; s++) {
        int group = s == 0 ? MALE : s == 1 ? FEMALE : NONBINARY;
        add(out, slot(level, group, measure), h.sex("TOT_" + code, s));
      }
      for (int r = 0; r < RACES.length; r++) {
        add(out, slot(level, RACE0 + r, measure), h.bySex("SCH_" + code + "_" + RACES[r]));
      }
      add(out, slot(level, EL, measure), h.bySex("SCH_" + code + "_" + el));
      add(out, slot(level, IDEA, measure), h.bySex("SCH_" + code + "_IDEA"));
      add(out, slot(level, S504, measure), h.bySex("SCH_" + code + "_504"));
    }

    private void preschool(List<Cell> out, Header h, int measure, String code, String el,
        boolean has504) throws IOException {
      add(out, slot(PS, TOTAL, measure), h.bySex("TOT_" + code));
      for (int s = 0; s < SEXES.length; s++) {
        int group = s == 0 ? MALE : s == 1 ? FEMALE : NONBINARY;
        add(out, slot(PS, group, measure), h.sex("TOT_" + code, s));
      }
      for (int r = 0; r < RACES.length; r++) {
        add(out, slot(PS, RACE0 + r, measure), h.bySex("SCH_" + code + "_" + RACES[r]));
      }
      add(out, slot(PS, EL, measure), h.bySex("SCH_" + code + "_" + el));
      add(out, slot(PS, IDEA, measure), h.bySex("SCH_" + code + "_IDEA"));
      if (has504) {
        add(out, slot(PS, S504, measure), h.bySex("SCH_" + code + "_504"));
      }
    }

    private void daysMissed(List<Cell> out, Header h, String el) throws IOException {
      allStudents(out, h, K12, DAYS, "DAYSMISSED", el);
    }

    private void instances(List<Cell> out, Header h, int level, String code, String without,
        String idea, String s504) throws IOException {
      String prefix = "SCH_" + code + "_";
      if (level == K12) {
        add(out, h, slot(level, TOTAL, INSTANCES), prefix + without, prefix + idea);
      } else {
        add(out, h, slot(level, TOTAL, INSTANCES), prefix + without, prefix + idea, prefix + s504);
      }
      add(out, h, slot(level, WITHOUT, INSTANCES), prefix + without);
      add(out, h, slot(level, IDEA, INSTANCES), prefix + idea);
      add(out, h, slot(level, S504, INSTANCES), prefix + s504);
    }

    private static void add(List<Cell> out, Header h, int slot, String... names)
        throws IOException {
      int[] columns = new int[names.length];
      for (int i = 0; i < names.length; i++) {
        columns[i] = h.require(names[i]);
      }
      out.add(new Cell(slot, columns));
    }

    private static void add(List<Cell> out, int slot, int[]... parts) {
      int size = 0;
      for (int[] part : parts) {
        size += part.length;
      }
      if (size == 0) {
        return;
      }
      int[] columns = new int[size];
      int n = 0;
      for (int[] part : parts) {
        System.arraycopy(part, 0, columns, n, part.length);
        n += part.length;
      }
      out.add(new Cell(slot, columns));
    }

    /** Rows built one at a time: a collection has over a million of them. */
    Iterator<Map<String, Object>> rows() {
      final Iterator<Map.Entry<String, School>> it = schools.entrySet().iterator();
      return new Iterator<Map<String, Object>>() {
        private Map.Entry<String, School> entry;
        private int cursor = LEVELS.length * GROUPS.length;
        private Map<String, Object> next;

        @Override public boolean hasNext() {
          while (next == null) {
            if (cursor >= LEVELS.length * GROUPS.length) {
              if (!it.hasNext()) {
                return false;
              }
              entry = it.next();
              cursor = 0;
            }
            int level = cursor / GROUPS.length;
            int group = cursor % GROUPS.length;
            cursor++;
            next = row(entry.getKey(), entry.getValue(), level, group);
          }
          return true;
        }

        @Override public Map<String, Object> next() {
          if (!hasNext()) {
            throw new NoSuchElementException();
          }
          Map<String, Object> row = next;
          next = null;
          return row;
        }

        @Override public void remove() {
          throw new UnsupportedOperationException();
        }
      };
    }

    /** The row for one school, level and group, or null when the source reported nothing. */
    private Map<String, Object> row(String combokey, School school, int level, int group) {
      Integer[] m = new Integer[MEASURES.length];
      boolean reported = false;
      for (int i = 0; i < m.length; i++) {
        int v = school.values[slot(level, group, i)];
        if (v >= 0) {
          m[i] = v;
          reported = true;
        }
      }
      if (!reported) {
        return null;
      }
      if (m[OOS_STUDENTS] == null) {
        m[OOS_STUDENTS] = sum(m[OOS_SINGLE], m[OOS_MULTIPLE]);
      }
      if (level == K12) {
        m[EXPELLED] = sum(m[EXP_WITH], m[EXP_WITHOUT]);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("combokey", combokey);
      row.put("leaid", school.identity[0]);
      row.put("state_abbr", school.identity[1]);
      row.put("state_name", school.identity[2].toUpperCase(Locale.ROOT));
      row.put("lea_name", school.identity[3]);
      row.put("school_name", school.identity[4]);
      row.put("level", LEVELS[level]);
      row.put("student_group", GROUPS[group]);
      for (int i = 0; i < m.length; i++) {
        row.put(MEASURES[i], m[i]);
      }
      return row;
    }

    private static Integer sum(Integer a, Integer b) {
      if (a == null) {
        return b;
      }
      return b == null ? a : Integer.valueOf(a + b);
    }
  }

  /** Column lookup by name. M and F columns are required; X exists in only some collections. */
  private static final class Header {
    private final Map<String, Integer> index = new HashMap<String, Integer>();
    private final String where;

    Header(List<String> names, String where) {
      this.where = where;
      for (int i = 0; i < names.size(); i++) {
        String name = names.get(i).trim().toUpperCase(Locale.ROOT);
        if (i == 0 && name.startsWith("\uFEFF")) {
          name = name.substring(1);
        }
        index.put(name, i);
      }
    }

    int require(String name) throws IOException {
      Integer i = index.get(name);
      if (i == null) {
        throw new IOException("crdc_discipline: column " + name + " not in " + where);
      }
      return i;
    }

    /** The column of one sex, empty for a nonbinary column the collection does not have. */
    int[] sex(String prefix, int sex) throws IOException {
      String name = prefix + "_" + SEXES[sex];
      if (sex == 2 && !index.containsKey(name)) {
        return new int[0];
      }
      return new int[] {require(name)};
    }

    int[] bySex(String prefix) throws IOException {
      int[] m = sex(prefix, 0);
      int[] f = sex(prefix, 1);
      int[] x = sex(prefix, 2);
      int[] out = new int[m.length + f.length + x.length];
      out[0] = m[0];
      out[1] = f[0];
      if (x.length > 0) {
        out[2] = x[0];
      }
      return out;
    }
  }
}
