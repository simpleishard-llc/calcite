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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.file.etl.CrossProcessRateLimiter;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Map;

/**
 * Change detector for {@code oira_reviews_archive}. reginfo.gov gives its yearly report no
 * modification date, so each check reads the file and compares a hash of its reviews.
 *
 * <p>reginfo.gov generates a year's report some time after the year ends, and until then answers
 * its name with the site's web page and HTTP 200. That page is reported as unpublished for the
 * current and previous year. For an older year, and for any other body that is not a report, the
 * check fails.
 */
public class OiraArchiveChangeDetector implements PartitionChangeDetector {

  private static final String TOKEN = "reviews";
  private static final String REPORT_ROOT = "<OIRA_DATA";
  private static final String SITE_PAGE_TITLE = "<title>Regulatory Review Disclosure</title>";
  private static final int CONNECT_TIMEOUT_MS = 30_000;
  private static final int READ_TIMEOUT_MS = 120_000;

  /** A GET returning the response body. */
  interface Fetcher {
    String get(String url, HttpSourceConfig.RateLimitConfig rateLimit) throws IOException;
  }

  private final Fetcher fetcher;

  public OiraArchiveChangeDetector() {
    this(new Fetcher() {
      @Override public String get(String url, HttpSourceConfig.RateLimitConfig rateLimit)
          throws IOException {
        return NetworkOutageWait.call("GET " + url, () -> httpGet(url, rateLimit));
      }
    });
  }

  OiraArchiveChangeDetector(Fetcher fetcher) {
    this.fetcher = fetcher;
  }

  @Override public Result check(Request request) throws IOException {
    HttpSourceConfig source = request.config().getSource();
    String url = source.getUrl().replace("{year}", String.valueOf(request.year()));
    String body = fetcher.get(url, source.getRateLimit());
    int root = body.indexOf(REPORT_ROOT);
    if (root < 0) {
      if (body.contains(SITE_PAGE_TITLE) && request.year() >= PipelineClock.currentYear() - 1) {
        return Result.unpublished("reginfo.gov has no report for " + request.year() + " yet");
      }
      throw new IOException("OIRA: no report for " + request.year() + " in the response of " + url);
    }
    // The root element carries the report's run date; hash from the first review on.
    int first = body.indexOf("<REGACT>", root);
    String hash = sha256(first < 0 ? "" : body.substring(first));
    Map<String, String> tokens = Collections.singletonMap(TOKEN, hash);
    if (hash.equals(request.token(TOKEN))) {
      return Result.unchanged("the " + request.year() + " reviews are as last loaded", tokens);
    }
    return Result.changed("the " + request.year() + " reviews differ from the last load", tokens);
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

  private static String httpGet(String url, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    CrossProcessRateLimiter.acquire(URI.create(url).getHost(), rateLimit.getMinIntervalMs());
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
    conn.setReadTimeout(READ_TIMEOUT_MS);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    try {
      int status = conn.getResponseCode();
      if (status != HttpURLConnection.HTTP_OK) {
        throw new IOException("HTTP " + status + " from " + url);
      }
      ByteArrayOutputStream body = new ByteArrayOutputStream();
      try (InputStream in = conn.getInputStream()) {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) {
          body.write(buffer, 0, n);
        }
      }
      return new String(body.toByteArray(), StandardCharsets.UTF_8);
    } finally {
      conn.disconnect();
    }
  }
}
