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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.apache.calcite.adapter.file.etl.ResponseText;

/**
 * Change detector for the tables built from a year of HMDA filings. The signal is the FFIEC
 * {@code filers} list (every lender with its record count) and the nationwide count and dollar sum
 * per action taken: two small requests in place of the loan-level downloads. A resubmission that
 * leaves all of those equal is not seen here; the table's {@code fullReloadDays} covers it.
 *
 * <p>Both endpoints answer HTTP 400 "must provide years in the range of ..." for a year whose
 * filings are not published, and such a year is reported unpublished. Any other refusal fails.
 */
public class HmdaFilingChangeDetector implements PartitionChangeDetector {

  private static final String API = "https://ffiec.cfpb.gov/v2/data-browser-api/view/";
  private static final String ALL_ACTIONS = "1,2,3,4,5,6,7,8";
  private static final String TOKEN = "filings";
  private static final int CONNECT_TIMEOUT_MS = 30_000;
  private static final int READ_TIMEOUT_MS = 120_000;
  private static final int ATTEMPTS = 4;
  private static final long BACKOFF_MS = 5_000L;
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** A GET returning the response body, or null when FFIEC refuses the year as unpublished. */
  interface Fetcher {
    String get(String url) throws IOException;
  }

  private final Fetcher fetcher;

  public HmdaFilingChangeDetector() {
    this(new Fetcher() {
      @Override public String get(String url) throws IOException {
        return NetworkOutageWait.call("GET " + url, () -> httpGet(url));
      }
    });
  }

  HmdaFilingChangeDetector(Fetcher fetcher) {
    this.fetcher = fetcher;
  }

  @Override public Result check(Request request) throws IOException {
    String dataYear = request.units().get(0).get("effective_year");
    if (dataYear == null) {
      throw new IllegalStateException("HMDA change detection needs the effective_year variable");
    }
    String signal = signal(dataYear);
    if (signal == null) {
      return Result.unpublished("FFIEC has not published " + dataYear);
    }
    Map<String, String> tokens = Collections.singletonMap(TOKEN, signal);
    if (signal.equals(request.token(TOKEN))) {
      return Result.unchanged("filers and action totals of " + dataYear + " are as last loaded",
          tokens);
    }
    return Result.changed("filers or action totals of " + dataYear + " differ from the last load",
        tokens);
  }

  private String signal(String year) throws IOException {
    String filersUrl = API + "filers?years=" + year;
    String filers = fetcher.get(filersUrl);
    if (filers == null) {
      return null;
    }
    String totalsUrl =
        API + "nationwide/aggregations?years=" + year + "&actions_taken=" + ALL_ACTIONS;
    String totals = fetcher.get(totalsUrl);
    if (totals == null) {
      return null;
    }
    List<String> lines = new ArrayList<String>();
    lines.addAll(lines(filersUrl, filers, "institutions", "lei", "count"));
    lines.addAll(lines(totalsUrl, totals, "aggregations", "actions_taken", "count", "sum"));
    return sha256(String.join("\n", lines));
  }

  /** The named fields of each element of {@code array}, sorted so the source's order is moot. */
  private static List<String> lines(String url, String body, String array, String... fields)
      throws IOException {
    JsonNode elements = MAPPER.readTree(body).path(array);
    if (!elements.isArray() || elements.size() == 0) {
      throw new IOException("HMDA: no '" + array + "' in the response of " + url);
    }
    List<String> lines = new ArrayList<String>();
    for (JsonNode element : elements) {
      StringBuilder line = new StringBuilder(array);
      for (String field : fields) {
        JsonNode value = element.get(field);
        if (value == null || value.isNull()) {
          throw new IOException("HMDA: element without '" + field + "' in the response of " + url);
        }
        line.append('|').append(value.asText());
      }
      lines.add(line.toString());
    }
    Collections.sort(lines);
    return lines;
  }

  private static String sha256(String text) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      StringBuilder hex = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        hex.append(Character.forDigit((b >> 4) & 0xf, 16)).append(Character.forDigit(b & 0xf, 16));
      }
      return hex.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is unavailable", e);
    }
  }

  static boolean isUnpublishedYear(String refusal) {
    return refusal.contains("must provide years in the range");
  }

  /** The body as text; FFIEC compresses its refusals whether or not the request asks it to. */
  private static String read(HttpURLConnection conn, InputStream stream) throws IOException {
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    try (InputStream in = "gzip".equalsIgnoreCase(conn.getContentEncoding())
        ? new GZIPInputStream(stream) : stream) {
      byte[] buffer = new byte[8192];
      int n;
      while ((n = in.read(buffer)) != -1) {
        body.write(buffer, 0, n);
      }
    }
    return new String(body.toByteArray(), StandardCharsets.UTF_8);
  }

  private static String httpGet(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      try {
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
          return read(conn, conn.getInputStream());
        }
        if (status == HttpURLConnection.HTTP_BAD_REQUEST) {
          String refusal = ResponseText.read(conn.getErrorStream(), conn.getContentEncoding());
          if (isUnpublishedYear(refusal)) {
            return null;
          }
          throw new IOException("HTTP 400 from " + url + ": " + refusal);
        }
        if (status != 429 && status < 500) {
          throw new IOException("HTTP " + status + " from " + url);
        }
        last = new IOException("HTTP " + status + " from " + url);
      } finally {
        conn.disconnect();
      }
      try {
        Thread.sleep(BACKOFF_MS * attempt);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("interrupted during HMDA retry backoff", e);
      }
    }
    throw last;
  }
}
