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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves the {@code idb_file} dimension of {@code law.federal_civil_filings}: the name of the
 * cumulative civil text file the Federal Judicial Center currently posts. The name changes when the
 * file is re-uploaded ({@code cv88on.zip}, {@code cv88on_0.zip}), so it is read from the civil
 * data page.
 */
public class FjcCivilFileDimensionResolver implements DimensionResolver {

  static final String PAGE = "https://www.fjc.gov/research/idb/"
      + "civil-cases-filed-terminated-and-pending-sy-1988-present";

  private static final Pattern FILE_LINK =
      Pattern.compile("/sites/default/files/idb/textfiles/(cv88on(?:_\\d+)?\\.zip)\"");
  private static final int TIMEOUT_MS = 60_000;

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"idb_file".equals(dimensionName)) {
      throw new IllegalArgumentException(
          "FjcCivilFileDimensionResolver resolves only idb_file, not " + dimensionName);
    }
    try {
      return Collections.singletonList(fileName(page()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** The one cumulative civil text file the page links. */
  static String fileName(String html) throws IOException {
    Set<String> names = new LinkedHashSet<String>();
    Matcher m = FILE_LINK.matcher(html);
    while (m.find()) {
      names.add(m.group(1));
    }
    if (names.size() != 1) {
      throw new IOException("FJC IDB: expected one civil text file link on " + PAGE
          + ", found " + names);
    }
    return names.iterator().next();
  }

  private static String page() throws IOException {
    HttpURLConnection conn = (HttpURLConnection) new URL(PAGE).openConnection();
    conn.setConnectTimeout(TIMEOUT_MS);
    conn.setReadTimeout(TIMEOUT_MS);
    conn.setRequestProperty("User-Agent", FjcCivilFilingsProvider.USER_AGENT);
    int status = conn.getResponseCode();
    if (status != HttpURLConnection.HTTP_OK) {
      throw new IOException("FJC IDB: HTTP " + status + " from " + PAGE);
    }
    try (InputStream in = conn.getInputStream()) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[1 << 16];
      int n;
      while ((n = in.read(buf)) != -1) {
        out.write(buf, 0, n);
      }
      return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
  }
}
