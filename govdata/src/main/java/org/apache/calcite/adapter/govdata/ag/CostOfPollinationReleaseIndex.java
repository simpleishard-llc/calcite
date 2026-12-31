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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Cost of Pollination reports listed on the publication's page at ESMIS, newest first.
 *
 * <p>The page lists every report on one page. Older files sit under hash paths, so the links
 * come from the page. The page also lists the 2018 notice that the report was suspended; it
 * holds no tables and is the only listed text file that is not a report.
 */
final class CostOfPollinationReleaseIndex {

  private static final Pattern ROW_DATE = Pattern.compile(
      "views-field-release-date\"><time datetime=\"([0-9]{4}-[0-9]{2}-[0-9]{2})T");
  private static final Pattern TXT_LINK = Pattern.compile("href=\"(/[^\"]+\\.txt)\"");
  private static final String SUSPENSION_NOTICE = "USDA_suspends_Cost_of_Pollination_report.txt";

  private static List<Release> cached;

  private CostOfPollinationReleaseIndex() {
  }

  /** One listed report. */
  static final class Release {
    final LocalDate date;
    final String txtUrl;

    Release(LocalDate date, String txtUrl) {
      this.date = date;
      this.txtUrl = txtUrl;
    }
  }

  static synchronized List<Release> releases(String listingUrl) throws IOException {
    if (cached == null) {
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      try (InputStream in = CompleteBody.of(WasdeReleaseIndex.open(listingUrl))) {
        byte[] chunk = new byte[8192];
        int n;
        while ((n = in.read(chunk)) != -1) {
          buf.write(chunk, 0, n);
        }
      }
      cached = parse(new String(buf.toByteArray(), StandardCharsets.UTF_8));
    }
    return cached;
  }

  /** The reports of one listing page, in page order. */
  static List<Release> parse(String html) throws IOException {
    int start = html.indexOf("<tbody");
    int end = start < 0 ? -1 : html.indexOf("</tbody>", start);
    if (end < 0) {
      throw new IOException("Cost of Pollination: no release table in the listing page");
    }
    List<Release> releases = new ArrayList<Release>();
    String[] rows = html.substring(start, end).split("<tr");
    for (int i = 1; i < rows.length; i++) {
      Matcher date = ROW_DATE.matcher(rows[i]);
      if (!date.find()) {
        throw new IOException("Cost of Pollination: release row without a release date");
      }
      Set<String> txt = new LinkedHashSet<String>();
      Matcher link = TXT_LINK.matcher(rows[i]);
      while (link.find()) {
        txt.add(link.group(1));
      }
      if (txt.size() != 1) {
        throw new IOException("Cost of Pollination: " + txt.size() + " text files for the "
            + date.group(1) + " release: " + txt);
      }
      String path = txt.iterator().next();
      if (path.endsWith("/" + SUSPENSION_NOTICE)) {
        continue;
      }
      releases.add(
          new Release(LocalDate.parse(date.group(1)), WasdeReleaseIndex.HOST + path));
    }
    if (releases.isEmpty()) {
      throw new IOException("Cost of Pollination: no reports in the listing page");
    }
    return releases;
  }
}
