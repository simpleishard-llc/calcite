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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * CPSC NEISS (National Electronic Injury Surveillance System) case records, one TSV per
 * treatment year ({@code /cgibin/NEISSQuery/Data/Archived Data/<year>/neiss<year>.tsv}). cpsc.gov
 * answers HTTP 403 to non-browser clients, so each file is streamed to disk through a headed
 * browser session ({@link CpscBrowserSession}) and then parsed lazily.
 *
 * <p>The files are tab-separated with no quote character: a narrative may hold a line break (the
 * record then continues on the next line, and the break becomes a space) or a stray tab (the
 * surplus fields are rejoined into the narrative with a space; the same for a quoted
 * free-text field, whose quotes are dropped). A header that is not one of the
 * known shapes (the narrative column is {@code Narrative} in older years and
 * {@code Narrative_1} later; the 1999 file spells three other columns out), a record that
 * cannot be completed, an unparseable value, a missing required value or a repeated case number fails the run.
 */
public class NeissInjuriesTransformer implements StreamingResponseTransformer {

  static final String FILE_URL = "/cgibin/NEISSQuery/Data/Archived%%20Data/%1$s/neiss%1$s.tsv";

  private static final List<String> HEADER_PREFIX = Arrays.asList("CPSC_Case_Number",
      "Treatment_Date", "Age", "Sex", "Race", "Other_Race", "Hispanic", "Body_Part", "Diagnosis",
      "Other_Diagnosis", "Body_Part_2", "Diagnosis_2", "Other_Diagnosis_2", "Disposition",
      "Location", "Fire_Involvement", "Product_1", "Product_2", "Product_3", "Alcohol", "Drug");
  /** Spellings of three columns in the earliest files (1999), mapped to the later ones. */
  private static final Map<String, String> HEADER_ALIASES = new HashMap<String, String>();
  static {
    HEADER_ALIASES.put("Hispanic Origin", "Hispanic");
    HEADER_ALIASES.put("Alcohol involved", "Alcohol");
    HEADER_ALIASES.put("Drug involved", "Drug");
  }
  private static final List<String> HEADER_SUFFIX = Arrays.asList("Stratum", "PSU", "Weight");
  private static final int NARRATIVE = HEADER_PREFIX.size();
  private static final int FIELDS = NARRATIVE + 1 + HEADER_SUFFIX.size();

  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "neiss_injuries is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    String year = context.getDimensionValues().get("effective_year");
    if (year == null || !year.matches("\\d{4}")) {
      throw new IllegalStateException("neiss_injuries: dimension effective_year is '" + year + "'");
    }
    String dir = CpscBrowserSession.require(context.getParameters(), "stagingDir");
    Path file = Paths.get(dir, "neiss" + year + "-" + System.nanoTime() + ".tsv");
    String url = String.format(FILE_URL, year);
    try {
      Files.createDirectories(file.getParent());
      long bytes = CpscBrowserSession.get(context).fetchToFile(url, file.toString());
      if (bytes < 0) {
        Files.deleteIfExists(file);
        throw new IllegalStateException("neiss_injuries: " + url + " answered 404");
      }
      return new Rows(file, Integer.parseInt(year));
    } catch (IOException e) {
      throw new RuntimeException("neiss_injuries: cannot read " + url, e);
    }
  }

  /** Lazy record iterator; deletes the staged file when the file is exhausted or fails. */
  private static final class Rows implements Iterator<Map<String, Object>> {
    private final Path file;
    private final BufferedReader in;
    private final java.util.Set<String> seen = new java.util.HashSet<String>();
    private Map<String, Object> next;
    private int recordNo = 1;
    private boolean done;

    Rows(Path file, int year) throws IOException {
      this.file = file;
      this.in = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1);
      try {
        checkHeader(in.readLine());
      } catch (RuntimeException | IOException e) {
        close();
        throw e;
      }
    }

    @Override public boolean hasNext() {
      if (next == null && !done) {
        try {
          String record = CsvRecordReader.readUnquotedRecord(in, '\t', FIELDS);
          while (record != null && record.trim().isEmpty()) {
            record = CsvRecordReader.readUnquotedRecord(in, '\t', FIELDS);
          }
          if (record == null) {
            done = true;
            close();
          } else {
            recordNo++;
            next = row(record, recordNo, seen);
          }
        } catch (IOException | RuntimeException e) {
          close();
          if (e instanceof RuntimeException) {
            throw (RuntimeException) e;
          }
          throw new RuntimeException("neiss_injuries: cannot read " + file, e);
        }
      }
      return next != null;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> r = next;
      next = null;
      return r;
    }

    private void close() {
      try {
        in.close();
        Files.deleteIfExists(file);
      } catch (IOException e) {
        throw new RuntimeException("neiss_injuries: cannot clean up " + file, e);
      }
    }
  }

  static void checkHeader(String line) {
    if (line == null) {
      throw new IllegalStateException("neiss_injuries: the file is empty");
    }
    List<String> h = new ArrayList<String>();
    for (String f : line.split("\t", -1)) {
      String name = f.trim().replace("\"", "");
      String canonical = HEADER_ALIASES.get(name);
      h.add(canonical != null ? canonical : name);
    }
    if (h.size() != FIELDS || !h.subList(0, NARRATIVE).equals(HEADER_PREFIX)
        || !h.subList(NARRATIVE + 1, FIELDS).equals(HEADER_SUFFIX)
        || !(h.get(NARRATIVE).equals("Narrative") || h.get(NARRATIVE).equals("Narrative_1"))) {
      throw new IllegalStateException("neiss_injuries: header is '" + line + "'");
    }
  }

  static Map<String, Object> row(String record, int recordNo, java.util.Set<String> seen) {
    String[] raw = mergeQuoted(record.split("\t", -1));
    if (raw.length < FIELDS) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo + " has "
          + raw.length + " fields, expected " + FIELDS);
    }
    String[] f = new String[FIELDS];
    System.arraycopy(raw, 0, f, 0, NARRATIVE);
    StringBuilder narrative = new StringBuilder(raw[NARRATIVE]);
    int extra = raw.length - FIELDS;
    for (int i = 1; i <= extra; i++) {
      narrative.append(' ').append(raw[NARRATIVE + i]);
    }
    f[NARRATIVE] = narrative.toString().trim();
    System.arraycopy(raw, NARRATIVE + 1 + extra, f, NARRATIVE + 1, HEADER_SUFFIX.size());
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    String caseNo = required(f[0], "CPSC_Case_Number", recordNo);
    if (!seen.add(caseNo)) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo
          + " repeats case number " + caseNo);
    }
    r.put("cpsc_case_number", caseNo);
    try {
      r.put("treatment_date",
          LocalDate.parse(required(f[1], "Treatment_Date", recordNo), DATE).toString());
    } catch (DateTimeParseException e) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo
          + " has bad Treatment_Date '" + f[1] + "'", e);
    }
    r.put("age", intOf(f[2], "Age", recordNo));
    r.put("sex", intOf(f[3], "Sex", recordNo));
    r.put("race", intOf(f[4], "Race", recordNo));
    r.put("other_race", textOrNull(f[5]));
    r.put("hispanic", intOf(f[6], "Hispanic", recordNo));
    r.put("body_part", intOf(f[7], "Body_Part", recordNo));
    r.put("diagnosis", intOf(f[8], "Diagnosis", recordNo));
    r.put("other_diagnosis", textOrNull(f[9]));
    r.put("body_part_2", intOf(f[10], "Body_Part_2", recordNo));
    r.put("diagnosis_2", intOf(f[11], "Diagnosis_2", recordNo));
    r.put("other_diagnosis_2", textOrNull(f[12]));
    r.put("disposition", intOf(f[13], "Disposition", recordNo));
    r.put("location", intOf(f[14], "Location", recordNo));
    r.put("fire_involvement", intOf(f[15], "Fire_Involvement", recordNo));
    r.put("product_1", intOf(f[16], "Product_1", recordNo));
    r.put("product_2", intOf(f[17], "Product_2", recordNo));
    r.put("product_3", intOf(f[18], "Product_3", recordNo));
    r.put("alcohol", intOf(f[19], "Alcohol", recordNo));
    r.put("drug", intOf(f[20], "Drug", recordNo));
    r.put("narrative", textOrNull(f[NARRATIVE]));
    r.put("stratum", required(f[NARRATIVE + 1], "Stratum", recordNo));
    r.put("psu", intOf(f[NARRATIVE + 2], "PSU", recordNo));
    String w = required(f[NARRATIVE + 3], "Weight", recordNo);
    try {
      r.put("weight", Double.valueOf(w));
    } catch (NumberFormatException e) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo
          + " has non-numeric Weight '" + w + "'", e);
    }
    return r;
  }

  /**
   * A free-text field the source wraps in double quotes may hold a tab, which splits it across
   * fields: the pieces are rejoined with a space until the closing quote, and the quotes are
   * dropped. A field that does not start with a quote is left alone.
   */
  static String[] mergeQuoted(String[] raw) {
    List<String> out = new ArrayList<String>();
    for (int i = 0; i < raw.length; i++) {
      String f = raw[i];
      if (f.startsWith("\"")) {
        StringBuilder sb = new StringBuilder(f);
        while (!(sb.length() > 1 && sb.charAt(sb.length() - 1) == '"') && i + 1 < raw.length) {
          sb.append(' ').append(raw[++i]);
        }
        String m = sb.toString();
        if (m.length() > 1 && m.endsWith("\"")) {
          m = m.substring(1, m.length() - 1);
        }
        out.add(m.trim());
      } else {
        out.add(f);
      }
    }
    return out.toArray(new String[0]);
  }

  private static String required(String v, String name, int recordNo) {
    String t = v.trim();
    if (t.isEmpty()) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo + " has no " + name);
    }
    return t;
  }

  /** A blank in the source is a null here: the coded column was not recorded for that case. */
  private static String textOrNull(String v) {
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }

  private static Integer intOf(String v, String name, int recordNo) {
    String t = v.trim();
    if (t.isEmpty()) {
      return null;
    }
    try {
      return Integer.valueOf(t);
    } catch (NumberFormatException e) {
      throw new IllegalStateException("neiss_injuries: record " + recordNo + " has non-integer "
          + name + " '" + v + "'", e);
    }
  }
}
