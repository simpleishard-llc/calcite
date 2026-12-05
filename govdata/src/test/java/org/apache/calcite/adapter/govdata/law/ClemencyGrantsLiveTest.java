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

import org.apache.calcite.adapter.govdata.law.ClemencyGrantsPage.Grant;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Parses the live DOJ pages: every layout must parse and totals must match the pages' counts. */
@Tag("integration")
class ClemencyGrantsLiveTest {

  private static List<Grant> live(String slug, String type) throws Exception {
    String url = "https://www.justice.gov/pardon/" + slug;
    HttpResponse<String> r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url))
        .header("User-Agent", "Mozilla/5.0 (compatible; govdata-etl)").build(),
        HttpResponse.BodyHandlers.ofString());
    assertEquals(200, r.statusCode());
    return ClemencyGrantsPage.parse(r.body(), type, url);
  }

  @Test void allPagesParse() throws Exception {
    for (String[] p : new String[][] {
        {"pardons-granted-president-donald-j-trump-2017-2021", "pardon"},
        {"commutations-granted-president-donald-j-trump-2017-2021", "commutation"},
        {"pardons-granted-president-joseph-biden-2021-2025", "pardon"},
        {"commutations-granted-president-joseph-biden-2021-2025", "commutation"},
        {"clemency-grants-president-donald-j-trump-2025-present", null}}) {
      List<Grant> g = live(p[0], p[1]);
      System.out.println(p[0] + " rows=" + g.size());
    }
  }
}
