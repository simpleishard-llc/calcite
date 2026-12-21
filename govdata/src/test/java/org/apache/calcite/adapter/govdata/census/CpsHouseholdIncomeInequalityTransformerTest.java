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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the CPS ASEC H-2 and H-4 transformers, run on the published workbooks. */
@Tag("unit")
class CpsHouseholdIncomeInequalityTransformerTest {

  private static JsonNode find(ArrayNode rows, int year, String vintage) {
    for (JsonNode n : rows) {
      if (n.get("year").asInt() == year && vintage.equals(n.get("vintage").asText())) {
        return n;
      }
    }
    throw new AssertionError("no " + vintage + " row for " + year);
  }

  private static ArrayNode gini() throws Exception {
    try (InputStream in = CpsHouseholdIncomeInequalityTransformerTest.class
            .getResourceAsStream("/census/cps_h04.xlsx");
         XSSFWorkbook wb = new XSSFWorkbook(in)) {
      return new CpsHouseholdIncomeGiniHistoryTransformer().parseWorkbook(wb);
    }
  }

  private static ArrayNode shares() throws Exception {
    try (InputStream in = CpsHouseholdIncomeInequalityTransformerTest.class
            .getResourceAsStream("/census/cps_h02ar.xlsx");
         XSSFWorkbook wb = new XSSFWorkbook(in)) {
      return new CpsHouseholdIncomeSharesHistoryTransformer().parseWorkbook(wb);
    }
  }

  @Test void giniAnchorsAndNotAvailableCells() throws Exception {
    ArrayNode rows = gini();
    assertEquals(0.397, find(rows, 1967, "primary").get("gini_all_races").asDouble(), 0);
    assertEquals(0.485, find(rows, 2023, "primary").get("gini_all_races").asDouble(), 0);
    assertEquals(0.49, find(rows, 2025, "primary").get("gini_all_races").asDouble(), 0);
    // "N" in the source is a not-available cell, loaded as NULL
    assertTrue(find(rows, 1967, "primary").get("gini_white_alone").isNull());
    assertEquals(0.505, find(rows, 2021, "primary").get("gini_black_aoic").asDouble(), 0);
  }

  @Test void giniKeepsBothListingsOfARevisedYear() throws Exception {
    ArrayNode rows = gini();
    assertEquals(0.482, find(rows, 2013, "primary").get("gini_all_races").asDouble(), 0);
    assertEquals(0.476, find(rows, 2013, "alternate").get("gini_all_races").asDouble(), 0);
    assertEquals(0.482, find(rows, 2017, "alternate").get("gini_all_races").asDouble(), 0);
    assertEquals(0.489, find(rows, 2017, "primary").get("gini_all_races").asDouble(), 0);
    assertTrue(rows.size() >= 59);
  }

  @Test void sharesAnchorsAndSums() throws Exception {
    ArrayNode rows = shares();
    JsonNode y67 = find(rows, 1967, "primary");
    assertEquals(43.6, y67.get("share_highest_quintile").asDouble(), 0);
    assertEquals(4.0, y67.get("share_lowest_quintile").asDouble(), 0);
    assertEquals(17.2, y67.get("share_top_5_percent").asDouble(), 0);
    assertEquals(60810, y67.get("households_thousands").asLong());
    for (JsonNode n : rows) {
      double sum = n.get("share_lowest_quintile").asDouble() + n.get("share_second_quintile").asDouble()
          + n.get("share_third_quintile").asDouble() + n.get("share_fourth_quintile").asDouble()
          + n.get("share_highest_quintile").asDouble();
      assertEquals(100.0, sum, 0.5, "year " + n.get("year"));
    }
    assertTrue(rows.size() >= 59);
  }
}
