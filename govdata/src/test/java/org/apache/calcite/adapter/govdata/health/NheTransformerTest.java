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
package org.apache.calcite.adapter.govdata.health;

import com.fasterxml.jackson.databind.node.ArrayNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the cell and header conventions of the CMS NHE CSVs. */
@Tag("unit")
class NheTransformerTest {

  @Test void emDashAndHyphenAreNullInNationalTable() {
    List<List<String>> rows =
        Arrays.asList(
            Arrays.asList("Expenditure Amount (Millions)", "1960", "1961"),
            Arrays.asList("Total National Health Expenditures", "27,122", "\u2014"),
            Arrays.asList("     Out of pocket", "-", "13,193"));

    ArrayNode out = new NheNationalTransformer().parse(rows);

    assertEquals(4, out.size());
    assertEquals(27122d, out.get(0).get("amount_millions").asDouble());
    assertTrue(out.get(1).get("amount_millions").isNull());
    assertTrue(out.get(2).get("amount_millions").isNull());
  }

  @Test void departmentRowsStayUnderHealthInsuranceWhateverTheIndent() {
    List<List<String>> rows =
        Arrays.asList(
            Arrays.asList("Expenditure Amount (Millions)", "2025"),
            Arrays.asList("Total National Health Expenditures", "100"),
            Arrays.asList("     Health Insurance", "60"),
            Arrays.asList("         Medicare", "30"),
            Arrays.asList("     Department of Defense", "10"),
            Arrays.asList("     Department of Veterans Affairs", "20"),
            Arrays.asList("     Other Third Party Payers and Programs", "40"));

    ArrayNode out = new NheNationalTransformer().parse(rows);

    assertEquals("Health Insurance > Department of Defense", out.get(3).get("payer_path").asText());
    assertEquals(2, out.get(3).get("depth").asInt());
    assertEquals("Health Insurance > Department of Veterans Affairs",
        out.get(4).get("payer_path").asText());
    assertEquals("Other Third Party Payers and Programs", out.get(5).get("payer_path").asText());
  }

  @Test void trailingEmptyColumnsAreIgnoredInSummaryTable() {
    List<List<String>> rows =
        Arrays.asList(
            Arrays.asList("Expenditure Amount", "1960 ", "1961 ", "", ""),
            Arrays.asList("National Health Expenditures (Amount in Billions)",
                " 27.1 ", " 29.1 ", "", ""));

    ArrayNode out = new NheSummaryTransformer().parse(rows);

    assertEquals(2, out.size());
    assertEquals(1961, out.get(1).get("year").asInt());
    assertEquals(29.1d, out.get(1).get("value").asDouble());
  }

  @Test void blankHeaderCellBetweenYearsFails() {
    assertThrows(NumberFormatException.class,
        () -> AbstractNheTransformer.yearColumns(Arrays.asList("x", "1960", "", "1962")));
  }
}
