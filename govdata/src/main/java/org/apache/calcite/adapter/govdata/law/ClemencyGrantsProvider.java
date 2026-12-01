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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code clemency_grants}: presidential pardons and commutations published by the
 * Department of Justice Office of the Pardon Attorney, from the first Trump administration (2017)
 * on. The {@code year} dimension is the calendar year of the grant.
 *
 * <p>Pages are the Office's per-president lists ({@link ClemencyGrantsPage}). The Trump
 * 2025-present page lists pardons and commutations together, so a grant's type is known only on a
 * day whose heading names a single type; on a mixed day it is null.
 */
public class ClemencyGrantsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ClemencyGrantsProvider.class);

  static final String TABLE = "clemency_grants";
  private static final String BASE = "https://www.justice.gov/pardon/";

  /** A page, who granted, and the page-wide type (null when the page mixes both). */
  private static final class PageSpec {
    final String slug;
    final String president;
    final String type;

    PageSpec(String slug, String president, String type) {
      this.slug = slug;
      this.president = president;
      this.type = type;
    }
  }

  private static final PageSpec[] PAGES = {
    new PageSpec("pardons-granted-president-donald-j-trump-2017-2021", "Donald J. Trump",
        "pardon"),
    new PageSpec("commutations-granted-president-donald-j-trump-2017-2021", "Donald J. Trump",
        "commutation"),
    new PageSpec("pardons-granted-president-joseph-biden-2021-2025", "Joseph R. Biden Jr.",
        "pardon"),
    new PageSpec("commutations-granted-president-joseph-biden-2021-2025", "Joseph R. Biden Jr.",
        "commutation"),
    new PageSpec("clemency-grants-president-donald-j-trump-2025-present", "Donald J. Trump",
        null),
  };

  private final HttpClient http = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30)).followRedirects(HttpClient.Redirect.NORMAL).build();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("ClemencyGrantsProvider does not serve table '"
          + config.getName() + "'");
    }
    String yearValue = variables.get("year");
    if (yearValue == null || yearValue.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' dimension is required");
    }
    String prefix = String.valueOf(Integer.parseInt(yearValue)) + "-";

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (PageSpec page : PAGES) {
      String url = BASE + page.slug;
      for (ClemencyGrantsPage.Grant g : ClemencyGrantsPage.parse(get(url), page.type, url)) {
        if (g.grantDate.startsWith(prefix)) {
          rows.add(g.toRow(page.president, url));
        }
      }
    }
    LOGGER.info("{}: {} grants dated {}", TABLE, rows.size(), yearValue);
    return rows.iterator();
  }

  private String get(String url) throws IOException {
    HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
        .header("User-Agent", "Mozilla/5.0 (compatible; govdata-etl)").GET().build();
    try {
      HttpResponse<byte[]> resp = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
      if (resp.statusCode() != 200) {
        throw new IOException(TABLE + ": " + url + " returned HTTP " + resp.statusCode());
      }
      return new String(resp.body(), StandardCharsets.UTF_8);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException(TABLE + ": interrupted reading " + url, e);
    }
  }
}
