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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The WASDE releases of one calendar year, read from the publication's page at USDA's
 * agricultural library archive (ESMIS), newest first, ten releases a page.
 *
 * <p>XML files start with the July 2010 release. A month that was reissued has more than one
 * release; the latest one with an XML file is the month's release.
 */
final class WasdeReleaseIndex {

  static final String HOST = "https://esmis.nal.usda.gov";

  /** First report month published as XML. */
  static final YearMonth FIRST_XML_MONTH = YearMonth.of(2010, 7);

  /** The archive's robots.txt asks for this delay between requests. */
  private static final long REQUEST_SPACING_MILLIS = 10_000L;

  private static final Pattern ROW_DATE = Pattern.compile(
      "views-field-release-date\"><time datetime=\"([0-9]{4}-[0-9]{2}-[0-9]{2})T");
  private static final Pattern XML_LINK = Pattern.compile("href=\"(/[^\"]+\\.xml)\"");

  private static final Map<String, List<Release>> PAGES = new HashMap<String, List<Release>>();
  private static long lastRequestMillis;

  private WasdeReleaseIndex() {
  }

  /** One listed release; {@code xmlUrl} is null where the archive holds no XML for it. */
  static final class Release {
    final LocalDate date;
    final String xmlUrl;

    Release(LocalDate date, String xmlUrl) {
      this.date = date;
      this.xmlUrl = xmlUrl;
    }
  }

  /** Report month to that month's release, for every month of {@code year} the archive lists. */
  static Map<YearMonth, Release> releasesFor(String listingUrl, int year) throws IOException {
    List<Release> listed = new ArrayList<Release>();
    for (int page = 0;; page++) {
      List<Release> releases = page(listingUrl + "?page=" + page);
      if (releases.isEmpty()) {
        break;
      }
      listed.addAll(releases);
      if (releases.get(releases.size() - 1).date.getYear() < year) {
        break;
      }
    }
    if (listed.isEmpty()) {
      throw new IOException("WASDE: no releases listed at " + listingUrl);
    }
    return byMonth(listed, year);
  }

  static Map<YearMonth, Release> byMonth(List<Release> listed, int year) throws IOException {
    Map<YearMonth, Release> chosen = new TreeMap<YearMonth, Release>();
    Set<YearMonth> months = new LinkedHashSet<YearMonth>();
    for (Release release : listed) {
      YearMonth month = YearMonth.from(release.date);
      if (month.getYear() != year || month.isBefore(FIRST_XML_MONTH)) {
        continue;
      }
      months.add(month);
      Release current = chosen.get(month);
      if (release.xmlUrl != null && (current == null || release.date.isAfter(current.date))) {
        chosen.put(month, release);
      }
    }
    for (YearMonth month : months) {
      if (!chosen.containsKey(month)) {
        throw new IOException("WASDE: the archive lists a " + month + " release with no XML file");
      }
    }
    return chosen;
  }

  private static synchronized List<Release> page(String url) throws IOException {
    List<Release> releases = PAGES.get(url);
    if (releases == null) {
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      try (InputStream in = CompleteBody.of(open(url))) {
        byte[] chunk = new byte[8192];
        int n;
        while ((n = in.read(chunk)) != -1) {
          buf.write(chunk, 0, n);
        }
      }
      releases = parse(new String(buf.toByteArray(), StandardCharsets.UTF_8));
      PAGES.put(url, releases);
    }
    return releases;
  }

  /** Release rows of one listing page, in page order; empty past the last page. */
  static List<Release> parse(String html) throws IOException {
    List<Release> releases = new ArrayList<Release>();
    int start = html.indexOf("<tbody");
    if (start < 0) {
      return releases;
    }
    int end = html.indexOf("</tbody>", start);
    if (end < 0) {
      throw new IOException("WASDE: unterminated release table");
    }
    String[] rows = html.substring(start, end).split("<tr");
    for (int i = 1; i < rows.length; i++) {
      Matcher date = ROW_DATE.matcher(rows[i]);
      if (!date.find()) {
        throw new IOException("WASDE: release row without a release date");
      }
      Set<String> xml = new LinkedHashSet<String>();
      Matcher link = XML_LINK.matcher(rows[i]);
      while (link.find()) {
        xml.add(HOST + link.group(1));
      }
      if (xml.size() > 1) {
        // A corrected release keeps the superseded file beside it under an ORIG prefix.
        for (Iterator<String> it = xml.iterator(); it.hasNext();) {
          String url = it.next();
          if (url.substring(url.lastIndexOf('/') + 1).startsWith("ORIG")) {
            it.remove();
          }
        }
      }
      if (xml.size() != 1 && rows[i].contains(".xml\"")) {
        throw new IOException("WASDE: more than one XML file for release " + date.group(1) + ": "
            + xml);
      }
      releases.add(
          new Release(LocalDate.parse(date.group(1)),
              xml.isEmpty() ? null : xml.iterator().next()));
    }
    return releases;
  }

  /** Opens an archive URL, spacing requests as the archive asks. */
  static synchronized HttpURLConnection open(String url) throws IOException {
    long wait = lastRequestMillis + REQUEST_SPACING_MILLIS - System.currentTimeMillis();
    if (wait > 0) {
      try {
        Thread.sleep(wait);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("WASDE: interrupted before requesting " + url, e);
      }
    }
    try {
      return ErsFarmIncomeReleaseIndex.open(url);
    } finally {
      lastRequestMillis = System.currentTimeMillis();
    }
  }
}
