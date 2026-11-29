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

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Streaming transformer for {@code econ.usitc_tariff_schedule} (USITC statutory Harmonized
 * Tariff Schedule rate lines).
 *
 * <p>The public HTS export ({@code hts.usitc.gov/reststop/exportList?format=JSON}) returns a
 * top-level JSON <em>array</em> of tariff-line objects for the current HTS revision — verified
 * live 2026-07-16, e.g.
 * <pre>{@code
 * {"htsno":"0101.30.00.00","indent":"1","description":"Asses","superior":null,
 *  "units":["No."],"general":"6.8%","special":"Free (A+,AU,...)","other":"15%","footnotes":[...]}
 * }</pre>
 * The full export is ~19k lines, so this class implements {@link StreamingResponseTransformer}:
 * {@code HttpSource} calls {@link #fetchAndTransform} directly, which opens the URL and streams
 * one array element at a time — heap stays O(1) per row.
 *
 * <p>The export carries no {@code year} or {@code hs6} field. Each row is stamped with the current
 * HTS revision year (UTC calendar year — the export always serves the current revision) so the
 * writer can partition on {@code [type, year]}, and {@code hs6} is derived as the first 6 digits of
 * the HTS number. {@code general_ave} (ad-valorem equivalent) and {@code effective_date} are not
 * present in the export and are left {@code null} rather than fabricated.
 *
 * <p>One row is emitted per HTS-8 code, from its rate line: the 8-digit line, or the single
 * 10-digit line (such as {@code 0101.30.00.00}) when the export lists no 8-digit line for the code.
 * The 10-digit statistical lines that follow an 8-digit line subdivide it for reporting; they
 * contribute only their units of quantity to the row. Shorter heading/chapter rows carry no tariff
 * line. An export that breaks this layout (a statistical line with a rate differing from its rate
 * line, a second line under a 10-digit rate line, or a code whose lines are not contiguous) fails
 * the read.
 */
public class UsitcHtsScheduleTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(UsitcHtsScheduleTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final JsonFactory JSON_FACTORY = MAPPER.getFactory();

  private static final int CONNECT_TIMEOUT_MS = 60_000;
  private static final int READ_TIMEOUT_MS = 900_000;
  private static final int MAX_RETRIES = 4;
  private static final String[] RATE_FIELDS = {"general", "special", "other"};

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String url = context.getUrl();
    if (url == null || url.isEmpty()) {
      throw new IllegalStateException("UsitcHtsScheduleTransformer: no URL in context");
    }
    // The export serves the current revision; stamp rows with the current UTC year.
    int revisionYear = Year.now(ZoneOffset.UTC).getValue();
    LOGGER.info("usitc_tariff_schedule: streaming HTS revision {} from {}", revisionYear, url);

    HttpURLConnection conn = openWithRetry(url, context.getHeaders());
    InputStream in = conn.getInputStream();
    JsonParser parser = JSON_FACTORY.createParser(in);

    JsonToken first = parser.nextToken();
    if (first != JsonToken.START_ARRAY) {
      close(parser, conn);
      throw new IOException("usitc_tariff_schedule: expected top-level JSON array for " + url
          + " but got " + first);
    }
    return new HtsRowIterator(parser, conn, url, revisionYear);
  }

  private static HttpURLConnection openWithRetry(String url, Map<String, String> headers)
      throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      conn.setRequestProperty("Accept", "application/json");
      if (headers != null) {
        for (Map.Entry<String, String> h : headers.entrySet()) {
          conn.setRequestProperty(h.getKey(), h.getValue());
        }
      }
      int status;
      try {
        NetworkOutageWait.connect(conn);
        status = conn.getResponseCode();
      } catch (IOException e) {
        conn.disconnect();
        last = e;
        sleep(attempt);
        continue;
      }
      if (status == HttpURLConnection.HTTP_OK) {
        return conn;
      }
      conn.disconnect();
      if (status == 429 || status == 500 || status == 503) {
        LOGGER.warn("usitc_tariff_schedule: HTTP {} (attempt {}/{}) for {}",
            status, attempt, MAX_RETRIES, url);
        sleep(attempt);
        continue;
      }
      throw new IOException("HTTP " + status + " from " + url);
    }
    throw last != null ? last : new IOException(
        "usitc_tariff_schedule: retries exhausted for " + url);
  }

  private static void sleep(int attempt) {
    try {
      Thread.sleep(1000L * attempt);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private static void close(JsonParser parser, HttpURLConnection conn) {
    try {
      parser.close();
    } catch (IOException ignored) {
      // best-effort
    }
    conn.disconnect();
  }

  private static String toStr(Object v) {
    if (v == null) {
      return null;
    }
    String s = v.toString().trim();
    return s.isEmpty() ? null : s;
  }

  /** Digits-only form of an HTS number (e.g. {@code "0101.30.00.00" -> "0101300000"}). */
  private static String digits(String htsno) {
    if (htsno == null) {
      return null;
    }
    StringBuilder sb = new StringBuilder(htsno.length());
    for (int i = 0; i < htsno.length(); i++) {
      char c = htsno.charAt(i);
      if (c >= '0' && c <= '9') {
        sb.append(c);
      }
    }
    return sb.toString();
  }

  /** One HTS-8 tariff line being assembled from its rate line and statistical lines. */
  private static final class TariffLine {
    private final String hts8;
    private final int rateLineDigits;
    private final Map<String, Object> rateLine;
    private final Set<String> units = new LinkedHashSet<String>();

    TariffLine(String hts8, int rateLineDigits, Map<String, Object> rateLine) {
      this.hts8 = hts8;
      this.rateLineDigits = rateLineDigits;
      this.rateLine = rateLine;
      addUnits(rateLine.get("units"));
    }

    void addStatisticalLine(Map<String, Object> rec, int lineDigits) {
      if (rateLineDigits != 8 || lineDigits != 10) {
        throw new IllegalStateException("usitc_tariff_schedule: HTS " + rec.get("htsno")
            + " repeats code " + hts8 + " without being a statistical line of an 8-digit line");
      }
      for (String field : RATE_FIELDS) {
        String rate = toStr(rec.get(field));
        if (rate != null && !rate.equals(toStr(rateLine.get(field)))) {
          throw new IllegalStateException("usitc_tariff_schedule: statistical line "
              + rec.get("htsno") + " carries its own " + field + " rate '" + rate + "'");
        }
      }
      addUnits(rec.get("units"));
    }

    private void addUnits(Object v) {
      if (v == null) {
        return;
      }
      for (Object o : (List<?>) v) {
        String s = toStr(o);
        if (s != null) {
          units.add(s);
        }
      }
    }

    Map<String, Object> toRow(int revisionYear) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("hts8", hts8);
      row.put("hs6", hts8.substring(0, 6));
      row.put("description", toStr(rateLine.get("description")));
      row.put("unit_of_quantity", units.isEmpty() ? null : String.join(", ", units));
      row.put("general_rate", toStr(rateLine.get("general")));
      // AVE is not published in the export; leave null rather than fabricate (rule #6).
      row.put("general_ave", null);
      row.put("special_rate", toStr(rateLine.get("special")));
      row.put("column2_rate", toStr(rateLine.get("other")));
      // effective_date is not carried by the export — null, not fabricated.
      row.put("effective_date", null);
      row.put("year", revisionYear);
      return row;
    }
  }

  /** Lazy iterator over the HTS export array; yields one row per HTS-8 tariff line. */
  private static final class HtsRowIterator implements Iterator<Map<String, Object>> {
    private final JsonParser parser;
    private final HttpURLConnection conn;
    private final String url;
    private final int revisionYear;
    private final Set<String> seenCodes = new HashSet<String>();
    private TariffLine open;
    private Map<String, Object> pending;
    private boolean closed;

    HtsRowIterator(JsonParser parser, HttpURLConnection conn, String url, int revisionYear) {
      this.parser = parser;
      this.conn = conn;
      this.url = url;
      this.revisionYear = revisionYear;
      advance();
    }

    @SuppressWarnings("unchecked")
    private void advance() {
      if (closed) {
        pending = null;
        return;
      }
      try {
        JsonToken t;
        while ((t = parser.nextToken()) != null && t != JsonToken.END_ARRAY) {
          if (t != JsonToken.START_OBJECT) {
            continue;
          }
          TariffLine completed = accept(MAPPER.readValue(parser, Map.class));
          if (completed != null) {
            pending = completed.toRow(revisionYear);
            return;
          }
        }
        if (t == null) {
          throw new IOException("export ended before the closing bracket of the array");
        }
        // End of the array: the line still open is the last row.
        pending = open == null ? null : open.toRow(revisionYear);
        open = null;
        finish();
      } catch (IOException e) {
        finish();
        throw new RuntimeException("usitc_tariff_schedule: read failed for " + url, e);
      } catch (IllegalStateException e) {
        finish();
        throw e;
      }
    }

    /** Folds one export line in; returns the previous tariff line when this line starts a new one. */
    private TariffLine accept(Map<String, Object> rec) {
      String d = digits(toStr(rec.get("htsno")));
      if (d == null || d.length() < 8) {
        // Chapter/heading/subheading structural rows carry no 8-digit tariff line — skip.
        return null;
      }
      String hts8 = d.substring(0, 8);
      if (open != null && open.hts8.equals(hts8)) {
        open.addStatisticalLine(rec, d.length());
        return null;
      }
      if (!seenCodes.add(hts8)) {
        throw new IllegalStateException("usitc_tariff_schedule: lines of code " + hts8
            + " are not contiguous in the export");
      }
      TariffLine completed = open;
      open = new TariffLine(hts8, d.length(), rec);
      return completed;
    }

    private void finish() {
      if (closed) {
        return;
      }
      closed = true;
      close(parser, conn);
      LOGGER.debug("usitc_tariff_schedule: read {} tariff lines from {}", seenCodes.size(), url);
    }

    @Override public boolean hasNext() {
      return pending != null;
    }

    @Override public Map<String, Object> next() {
      if (pending == null) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = pending;
      advance();
      return row;
    }
  }
}
