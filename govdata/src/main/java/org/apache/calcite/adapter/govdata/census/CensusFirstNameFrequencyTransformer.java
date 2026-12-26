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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * First names of the 2020 Census: the race / Hispanic-origin file
 * ({@code Names2020_FirstNames_RaceHispanic.xlsx}) joined by name to the sex file
 * ({@code Names2020_FirstNames_Sex.xlsx}). Census publishes the two with independent
 * disclosure-avoidance noise, so their totals differ slightly; both are kept.
 */
public class CensusFirstNameFrequencyTransformer extends CensusNamesXlsxTransformer {

  private static final Pattern RACE_LINK = link("Names2020_FirstNames_RaceHispanic\\.xlsx");
  private static final Pattern SEX_LINK = link("Names2020_FirstNames_Sex\\.xlsx");

  @Override protected ArrayNode build(String pageUrl, String page) throws IOException {
    List<NameRow> race = readWorkbook(page, RACE_LINK, 11, "FIRST NAME");
    List<NameRow> sex = readWorkbook(page, SEX_LINK, 7, "FIRST NAME");
    Map<String, NameRow> sexByName = new HashMap<>();
    for (NameRow s : sex) {
      if (sexByName.put(s.name, s) != null) {
        throw new IllegalStateException("duplicate name " + s.name + " in the sex workbook");
      }
    }
    if (sexByName.size() != race.size()) {
      throw new IllegalStateException("the race workbook has " + race.size()
          + " rows and the sex workbook " + sexByName.size() + ": the files no longer match");
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (NameRow r : race) {
      NameRow s = sexByName.get(r.name);
      if (s == null) {
        throw new IllegalStateException("name " + r.name + " is in the race workbook but not "
            + "the sex workbook");
      }
      ObjectNode n = entry("first_name", r);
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
      putWhole(n, "sex_file_count", s.whole(2));
      putWhole(n, "count_male", s.whole(5));
      putWhole(n, "count_female", s.whole(6));
      out.add(n);
    }
    return out;
  }
}
