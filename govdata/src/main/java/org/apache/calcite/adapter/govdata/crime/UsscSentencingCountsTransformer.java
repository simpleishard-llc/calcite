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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * U.S. Sentencing Commission federal sentencing counts by fiscal year, primary offense type,
 * primary drug type, citizenship and sentencing district, aggregated from the Individual
 * Offender Datafile (one row per sentenced offender, about 1.7 GB of CSV with 27,000 columns per
 * fiscal year). Only the aggregate is kept; no record-level data is stored.
 *
 * <p>The zip is downloaded through the headed browser session (ussc.gov answers a plain HTTP
 * client with an F5 rejection page). Offense type is OFFTYPE2 up to FY2017 and OFFGUIDE from
 * FY2018, the two categorisations the Commission itself switched between; the scheme is a
 * column. A code the codebook does not list, a missing required column or a non-numeric value
 * fails the run; a blank PRISDUM (prison status not recorded, as in FY2012) is counted in
 * unknown_prison_cases. The only row-free outcome is a fiscal year USSC has not posted yet (the
 * zip answers 404): USSC posts a fiscal year during the calendar year after the one it is named
 * for, so a 404 is accepted up to the end of that year and fails the run afterwards.
 */
public class UsscSentencingCountsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(UsscSentencingCountsTransformer.class);
  private static final String TABLE = "ussc_sentencing_counts";
  /** First fiscal year whose offense type is OFFGUIDE rather than OFFTYPE2. */
  static final int OFFGUIDE_FROM = 2018;
  /** First fiscal year the Commission posts as CSV; earlier years are fixed-width only. */
  static final int FIRST_CSV_YEAR = 2012;

  /** Sentence length is capped at this many months (life), as the Commission's SENTTCAP is. */
  static final double LIFE_MONTHS = 470.0;

  private static final String[] NEEDED = {"CITIZEN", "DISTRICT", "DRUGTYP1", "PRISDUM"};

  private final Properties codes = loadCodes();

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        TABLE + " is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    if (year < FIRST_CSV_YEAR) {
      throw new IllegalStateException(TABLE + ": fiscal year " + year + " has no CSV datafile");
    }
    String url = String.format(
        "https://www.ussc.gov/sites/default/files/zip/opafy%02dnid_csv.zip", year % 100);
    long gapMs = downloadGapMs(context.getParameters().get("downloadGapMs"));
    try (InputStream raw = openPaced(context, url, gapMs)) {
      if (raw == null) {
        if (mayBeUnpublished(year)) {
          LOGGER.info("{}: FY{} is not posted yet ({} answered 404)", TABLE, year, url);
          return new ArrayList<Map<String, Object>>().iterator();
        }
        throw new IllegalStateException(TABLE + ": " + url + " answered 404");
      }
      return aggregate(raw, year, url).iterator();
    } catch (IOException e) {
      throw new RuntimeException(TABLE + ": cannot read " + url, e);
    }
  }

  /** Whether USSC may still be due to post the fiscal year's datafile. */
  static boolean mayBeUnpublished(int year) {
    return year >= PipelineClock.currentYear() - 1;
  }

  /** Time of the last download start; ussc.gov drops requests that follow one another closely. */
  private static long lastDownloadMs;

  private static long downloadGapMs(String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException(TABLE + ": source parameter downloadGapMs is missing");
    }
    return Long.parseLong(value.trim());
  }

  /**
   * Downloads the zip in a browser session of its own: ussc.gov answers 404 to every further
   * download in a session after the first, so the session is closed once the file is written.
   */
  private static InputStream openPaced(RequestContext context, String url, long gapMs)
      throws IOException {
    synchronized (UsscSentencingCountsTransformer.class) {
      long wait = lastDownloadMs + gapMs - System.currentTimeMillis();
      if (lastDownloadMs != 0 && wait > 0) {
        LOGGER.info("{}: waiting {} s before the next ussc.gov download", TABLE, wait / 1000);
        try {
          Thread.sleep(wait);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IOException(TABLE + ": interrupted while pacing downloads", e);
        }
      }
      try {
        return HeadedPageSession.get(context).openStream(url);
      } finally {
        HeadedPageSession.closeCurrent();
        lastDownloadMs = System.currentTimeMillis();
      }
    }
  }

  List<Map<String, Object>> aggregate(InputStream zipStream, int year, String url)
      throws IOException {
    ZipInputStream zip = new ZipInputStream(zipStream);
    ZipEntry entry;
    do {
      entry = zip.getNextEntry();
    } while (entry != null && !entry.getName().toLowerCase().endsWith(".csv"));
    if (entry == null) {
      throw new IllegalStateException(TABLE + ": " + url + " holds no .csv entry");
    }
    String offenseColumn = year >= OFFGUIDE_FROM ? "OFFGUIDE" : "OFFTYPE2";
    String scheme = offenseColumn;
    // SENTTCAP exists from FY2018; the earlier files carry SENTTOT, which is not capped
    String sentenceColumn = year >= OFFGUIDE_FROM ? "SENTTCAP" : "SENTTOT";
    Reader reader = new InputStreamReader(zip, StandardCharsets.ISO_8859_1);
    CsvScanner scanner = new CsvScanner(reader);
    List<String> header = scanner.readHeader();
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int i = 0; i < header.size(); i++) {
      index.put(header.get(i), i);
    }
    Map<String, Integer> wanted = new LinkedHashMap<String, Integer>();
    for (String c : NEEDED) {
      wanted.put(c, requireColumn(index, c, url));
    }
    wanted.put(sentenceColumn, requireColumn(index, sentenceColumn, url));
    wanted.put(offenseColumn, requireColumn(index, offenseColumn, url));
    scanner.select(wanted);

    Map<String, long[]> counts = new LinkedHashMap<String, long[]>();
    Map<String, double[]> months = new HashMap<String, double[]>();
    Map<String, long[]> timed = new HashMap<String, long[]>();
    Map<String, String[]> keys = new HashMap<String, String[]>();
    String[] rec;
    long records = 0;
    while ((rec = scanner.next()) != null) {
      records++;
      String offense = rec[5];
      String sent = rec[4];
      String drug = rec[2];
      String cit = rec[0];
      String district = rec[1];
      if (district.isEmpty()) {
        throw new IllegalStateException(TABLE + ": " + url + " record " + records
            + " has no DISTRICT");
      }
      String k = offense + '|' + drug + '|' + cit + '|' + district;
      long[] c = counts.get(k);
      if (c == null) {
        c = new long[3];
        counts.put(k, c);
        months.put(k, new double[1]);
        timed.put(k, new long[1]);
        keys.put(k, new String[] {offense, drug, cit, district});
      }
      c[0]++;
      String prison = rec[3];
      if (prison.equals("1")) {
        c[1]++;
        // the Commission leaves the sentence blank for some prison cases whose term is unknown
        if (!sent.isEmpty()) {
          months.get(k)[0] += Math.min(parseNumber(sent, sentenceColumn, url, records),
              LIFE_MONTHS);
          timed.get(k)[0]++;
        }
      } else if (prison.isEmpty()) {
        c[2]++;
      } else if (!prison.equals("0")) {
        throw new IllegalStateException(TABLE + ": " + url + " record " + records
            + " has PRISDUM '" + prison + "'");
      }
    }
    if (records == 0) {
      throw new IllegalStateException(TABLE + ": " + url + " holds no records");
    }
    LOGGER.info("{}: FY{} {} offenders aggregated to {} rows", TABLE, year, records,
        counts.size());
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>(counts.size());
    for (Map.Entry<String, long[]> e : counts.entrySet()) {
      String[] k = keys.get(e.getKey());
      long[] c = e.getValue();
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("offense_scheme", scheme);
      putCoded(row, "offense", scheme, k[0]);
      putCoded(row, "drug", "DRUGTYP", k[1]);
      putCoded(row, "citizenship", "CITIZEN", k[2]);
      putCoded(row, "district", "DISTRICT", k[3]);
      row.put("cases", c[0]);
      row.put("prison_cases", c[1]);
      row.put("unknown_prison_cases", c[2]);
      long withTerm = timed.get(e.getKey())[0];
      row.put("mean_prison_months",
          withTerm == 0 ? null : (Object) (Math.round(months.get(e.getKey())[0] / withTerm
              * 100.0) / 100.0));
      out.add(row);
    }
    return out;
  }

  private static int requireColumn(Map<String, Integer> index, String name, String url) {
    Integer i = index.get(name);
    if (i == null) {
      throw new IllegalStateException(TABLE + ": " + url + " has no column " + name);
    }
    return i;
  }

  private static double parseNumber(String v, String column, String url, long record) {
    try {
      return Double.parseDouble(v);
    } catch (NumberFormatException e) {
      throw new IllegalStateException(TABLE + ": " + url + " record " + record + " has "
          + column + " '" + v + "'", e);
    }
  }

  /** Puts {@code <prefix>_code} and the codebook label {@code <prefix>}; a blank code is NULL. */
  private void putCoded(Map<String, Object> row, String prefix, String codeSet, String raw) {
    String labelName = prefix.equals("drug") ? "drug_type" : prefix;
    if (raw.isEmpty()) {
      row.put(prefix + "_code", null);
      row.put(labelName, null);
      return;
    }
    int code;
    try {
      code = (int) Double.parseDouble(raw);
    } catch (NumberFormatException e) {
      throw new IllegalStateException(TABLE + ": " + codeSet + " value '" + raw
          + "' is not a number", e);
    }
    String label = codes.getProperty(codeSet + "." + code);
    if (label == null) {
      throw new IllegalStateException(TABLE + ": " + codeSet + " code " + code
          + " is not in the USSC codebook labels (ussc-codes.properties)");
    }
    row.put(prefix + "_code", code);
    row.put(labelName, label);
  }

  private static Properties loadCodes() {
    Properties p = new Properties();
    try (InputStream in =
        UsscSentencingCountsTransformer.class.getResourceAsStream("/crime/ussc-codes.properties")) {
      if (in == null) {
        throw new IllegalStateException(TABLE + ": /crime/ussc-codes.properties is missing");
      }
      p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new IllegalStateException(TABLE + ": cannot read ussc-codes.properties", e);
    }
    return p;
  }

  /**
   * Quote-aware CSV reader that keeps only selected columns of each record. The datafile rows are
   * about 28 KB wide, so records are never materialised in full.
   */
  static final class CsvScanner {
    private final Reader in;
    private final char[] buf = new char[1 << 16];
    private int len;
    private int pos;
    private int[] wantedIdx;
    private int[] slot;

    CsvScanner(Reader in) {
      this.in = in;
    }

    private int read() throws IOException {
      if (pos == len) {
        len = in.read(buf, 0, buf.length);
        pos = 0;
        if (len <= 0) {
          len = 0;
          return -1;
        }
      }
      return buf[pos++];
    }

    List<String> readHeader() throws IOException {
      List<String> out = new ArrayList<String>();
      StringBuilder sb = new StringBuilder();
      boolean quoted = false;
      int ch;
      while ((ch = read()) != -1) {
        if (quoted) {
          if (ch == '"') {
            quoted = false;
          } else {
            sb.append((char) ch);
          }
        } else if (ch == '"') {
          quoted = true;
        } else if (ch == ',') {
          out.add(sb.toString());
          sb.setLength(0);
        } else if (ch == '\n') {
          out.add(sb.toString().trim());
          return out;
        } else if (ch != '\r') {
          sb.append((char) ch);
        }
      }
      throw new IllegalStateException(TABLE + ": the CSV ends inside its header line");
    }

    /** Columns to keep, by header index; {@link #next} returns them in map order. */
    void select(Map<String, Integer> wanted) {
      wantedIdx = new int[wanted.size()];
      int i = 0;
      for (Integer idx : wanted.values()) {
        wantedIdx[i++] = idx;
      }
      int max = 0;
      for (int idx : wantedIdx) {
        max = Math.max(max, idx);
      }
      slot = new int[max + 1];
      java.util.Arrays.fill(slot, -1);
      for (int j = 0; j < wantedIdx.length; j++) {
        slot[wantedIdx[j]] = j;
      }
    }

    /** The selected fields of the next record, or null at the end of the file. */
    String[] next() throws IOException {
      String[] rec = new String[wantedIdx.length];
      StringBuilder sb = new StringBuilder();
      int field = 0;
      boolean quoted = false;
      boolean any = false;
      int ch;
      while ((ch = read()) != -1) {
        if (quoted) {
          if (ch == '"') {
            quoted = false;
          } else if (field < slot.length && slot[field] >= 0) {
            sb.append((char) ch);
          }
          continue;
        }
        if (ch == '"') {
          quoted = true;
          any = true;
        } else if (ch == ',' || ch == '\n') {
          if (field < slot.length && slot[field] >= 0) {
            rec[slot[field]] = sb.toString().trim();
          }
          sb.setLength(0);
          if (ch == '\n') {
            if (!any && field == 0) {
              continue; // blank line
            }
            for (String s : rec) {
              if (s == null) {
                throw new IllegalStateException(TABLE + ": a record has only " + (field + 1)
                    + " fields, fewer than the header's selected columns");
              }
            }
            return rec;
          }
          field++;
          any = true;
        } else if (ch != '\r') {
          any = true;
          if (field < slot.length && slot[field] >= 0) {
            sb.append((char) ch);
          }
        }
      }
      if (any) {
        throw new IllegalStateException(TABLE + ": the CSV ends inside a record");
      }
      return null;
    }
  }
}
