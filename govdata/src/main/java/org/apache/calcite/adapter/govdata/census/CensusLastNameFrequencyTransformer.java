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
package org.apache.calcite.adapter.govdata.census;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Surnames of the 2020 Census by race and Hispanic origin
 * ({@code Names2020_LastNames_RaceHispanic.xlsx}).
 */
public class CensusLastNameFrequencyTransformer extends CensusNamesXlsxTransformer {

  private static final Pattern LINK = link("Names2020_LastNames_RaceHispanic\\.xlsx");

  @Override protected ArrayNode build(String pageUrl, String page) throws IOException {
    List<NameRow> rows = readWorkbook(page, LINK, 11, "LAST NAME");
    ArrayNode out = MAPPER.createArrayNode();
    for (NameRow r : rows) {
      ObjectNode n = entry("last_name", r);
      putWhole(n, "name_rank", r.whole(1));
      putWhole(n, "name_count", r.whole(2));
      putReal(n, "per_100k", r.real(3));
      putReal(n, "cumulative_per_100k", r.real(4));
      putWhole(n, "count_white_non_hispanic", r.whole(5));
      putWhole(n, "count_black_non_hispanic", r.whole(6));
      putWhole(n, "count_aian_non_hispanic", r.whole(7));
      putWhole(n, "count_asian_nhpi_non_hispanic", r.whole(8));
      putWhole(n, "count_two_or_more_non_hispanic", r.whole(9));
      putWhole(n, "count_hispanic", r.whole(10));
      out.add(n);
    }
    return out;
  }
}
