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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The list of ERS Farm Income and Wealth Statistics releases, read from the data-files page.
 *
 * <p>ERS lists the current release and every archived one since August 2014 as
 * {@code /media/<id>/<month>-<day>-<year>-release[-revised-...].zip|csv}. The file name carries
 * the release date; a revised release keeps its date and gets a new file name.
 */
final class ErsFarmIncomeReleaseIndex {

  static final String LANDING_URL = "https://www.ers.usda.gov/data-products/"
      + "farm-income-and-wealth-statistics/data-files-us-and-state-level-farm-income-and-wealth-statistics";
  static final String USER_AGENT = "Mozilla/5.0 (compatible; govdata-etl/1.0)";

  private static final String HOST = "https://www.ers.usda.gov";

  /** Any link that looks like a release file; each one must also match {@link #RELEASE}. */
  private static final Pattern CANDIDATE = Pattern.compile(
      "href=\"(/media/[0-9]+/[^\"]*release[^\"]*\\.(?:zip|csv))\"", Pattern.CASE_INSENSITIVE);

  private static final Pattern RELEASE = Pattern.compile(
      "/media/[0-9]+/([a-z]+)-([0-9]{1,2})-([0-9]{4})-release(?:-revised-[a-z0-9-]+)?\\.(?:zip|csv)");

  private ErsFarmIncomeReleaseIndex() {
  }

  /** Release date (ISO yyyy-MM-dd) to absolute file URL, in page order (newest first). */
  static Map<String, String> fetch() throws IOException {
    HttpURLConnection conn = open(LANDING_URL);
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    try (InputStream in = CompleteBody.of(conn)) {
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
    }
    return parse(new String(buf.toByteArray(), StandardCharsets.UTF_8));
  }

  static Map<String, String> parse(String html) throws IOException {
    Map<String, String> releases = new LinkedHashMap<String, String>();
    Matcher links = CANDIDATE.matcher(html);
    while (links.find()) {
      String href = links.group(1);
      Matcher m = RELEASE.matcher(href);
      if (!m.matches()) {
        throw new IOException("ERS: release link with an unrecognised file name: " + href);
      }
      String date = LocalDate.of(Integer.parseInt(m.group(3)),
          Month.valueOf(m.group(1).toUpperCase(Locale.ROOT)),
          Integer.parseInt(m.group(2))).toString();
      String url = HOST + href;
      String previous = releases.put(date, url);
      if (previous != null && !previous.equals(url)) {
        throw new IOException("ERS: two files listed for release " + date + ": " + previous
            + " and " + url);
      }
    }
    if (releases.isEmpty()) {
      throw new IOException("ERS: no release files listed on " + LANDING_URL);
    }
    return releases;
  }

  static HttpURLConnection open(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestProperty("User-Agent", USER_AGENT);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code < 200 || code >= 300) {
      throw new IOException("ERS: HTTP " + code + " for " + url);
    }
    return conn;
  }
}
