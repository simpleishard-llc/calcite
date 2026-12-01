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
package org.apache.calcite.adapter.govdata.banking;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves the {@code cycle} dimension ({@code YYYY-MM} of a quarter end) of
 * {@code ncua_branch_locations} from the quarters NCUA's quarterly data page links.
 *
 * <p>Reading the page picks up each new quarter once it is published and never requests an
 * unpublished one. Cycles start at {@link #FIRST_CYCLE}, the first zip that carries the branch
 * file. Every zip the page links must be a recognised quarterly file name, and a quarter from
 * 2016 on must use the name the table's source URL is built from; otherwise resolution fails,
 * so a renamed file cannot leave a quarter silently unfetched.
 */
public class NcuaBranchCycleDimensionResolver implements DimensionResolver {

  private static final String INDEX_URL =
      "https://ncua.gov/analysis/credit-union-corporate-call-report-data/quarterly-data";

  /** First quarter whose zip holds {@code Credit Union Branch Information.txt}. */
  static final String FIRST_CYCLE = "2010-09";

  private static final Pattern ZIP_LINK =
      Pattern.compile("href=\"(/files/publications/[^\"]+\\.zip)\"", Pattern.CASE_INSENSITIVE);

  /** The two quarterly file name forms; each captures the year and the quarter-end month. */
  private static final Pattern[] FILE_NAMES = {
      Pattern.compile("/analysis/call-report-data-(\\d{4})-(03|06|09|12)\\.zip$",
          Pattern.CASE_INSENSITIVE),
      Pattern.compile("/data-apps/QCR(\\d{4})(03|06|09|12)\\.zip$", Pattern.CASE_INSENSITIVE),
  };

  /** The one quarter published under a name of neither form. */
  private static final String JUNE_2013 = "/files/publications/data-apps/5300Data0613Final.zip";

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"cycle".equals(dimensionName)) {
      throw new IllegalStateException("NCUA: unexpected custom dimension " + dimensionName);
    }
    try {
      return cycles(fetch(INDEX_URL));
    } catch (IOException e) {
      throw new IllegalStateException("NCUA: cannot read " + INDEX_URL + ": " + e.getMessage(), e);
    }
  }

  /** Cycles from {@link #FIRST_CYCLE} on that the page links, oldest first. */
  static List<String> cycles(String html) {
    SortedSet<String> cycles = new TreeSet<String>();
    Matcher link = ZIP_LINK.matcher(html);
    while (link.find()) {
      String path = link.group(1);
      String cycle = cycleOf(path);
      if (cycle.compareTo("2016-01") > 0
          && !path.equals("/files/publications/analysis/call-report-data-" + cycle + ".zip")) {
        throw new IllegalStateException("NCUA: quarter " + cycle + " is published as " + path
            + ", which the source URL does not produce");
      }
      if (cycle.compareTo(FIRST_CYCLE) >= 0) {
        cycles.add(cycle);
      }
    }
    if (cycles.isEmpty()) {
      throw new IllegalStateException("NCUA: no quarterly zip links in " + INDEX_URL);
    }
    return new ArrayList<String>(cycles);
  }

  private static String cycleOf(String path) {
    if (JUNE_2013.equals(path)) {
      return "2013-06";
    }
    for (Pattern form : FILE_NAMES) {
      Matcher name = form.matcher(path);
      if (name.find()) {
        return name.group(1) + "-" + name.group(2);
      }
    }
    throw new IllegalStateException("NCUA: unrecognised quarterly file name " + path);
  }

  private static String fetch(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestProperty("User-Agent", "calcite-govdata");
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(60000);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code != 200) {
      throw new IOException("HTTP " + code);
    }
    try (InputStream in = CompleteBody.of(conn)) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buffer = new byte[8192];
      int n;
      while ((n = in.read(buffer)) > 0) {
        out.write(buffer, 0, n);
      }
      return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
  }
}
