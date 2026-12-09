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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class BtosEstimatesTransformerTest {

  private static final List<String> HEADER =
      Arrays.asList("Question ID", "Question", "Answer ID", "Answer", "202624", "202623");

  private static final List<List<String>> DATES = Arrays.asList(
      Arrays.asList("Sample Year", "Cycle", "Panel", "Smpdt", "Collection Start", "Col End",
          "Reference Period Start", "Ref End", "Publication Date"),
      Arrays.asList(null, "4", "6", "202624", "46345", "46358", "46331", "46344", "46362"),
      Arrays.asList(null, "4", "5", "202623", "46331", "46344", "46317", "46330", "46348"));

  @Test void joinsEstimateAndStandardErrorAndSkipsUncollectedAndSuppressed() {
    List<List<String>> est = Arrays.asList(HEADER,
        Arrays.asList("7", "AI use?", "1", "Yes", "24.6%", "."),
        Arrays.asList("7", "AI use?", "2", "No", "S", "60.0%"));
    List<List<String>> err = Arrays.asList(HEADER,
        Arrays.asList("7", "AI use?", "1", "Yes", "0.32%", "."),
        Arrays.asList("7", "AI use?", "2", "No", "0.50%", "0.41%"));
    List<Map<String, Object>> rows = BtosEstimatesTransformer.join("national", est, err, DATES);
    assertEquals(2, rows.size());
    Map<String, Object> yes = rows.get(0);
    assertEquals("US", yes.get("geography"));
    assertEquals(7, yes.get("question_id"));
    assertEquals("202624", yes.get("period"));
    assertEquals(24.6, yes.get("estimate_pct"));
    assertEquals(0.32, yes.get("standard_error_pct"));
    assertEquals(BtosEstimatesTransformer.date("46345"), yes.get("collection_start"));
    Map<String, Object> no = rows.get(1);
    assertEquals("202623", no.get("period"));
    assertEquals(60.0, no.get("estimate_pct"));
  }

  @Test void geographyComesFromLeadingColumn() {
    List<String> header = Arrays.asList("State", "Question ID", "Question", "Answer ID",
        "Answer", "202624");
    List<List<String>> est = Arrays.asList(header,
        Arrays.asList("AK", "7", "q", "1", "Yes", "20.0%"));
    List<List<String>> err = Arrays.asList(header,
        Arrays.asList("AK", "7", "q", "1", "Yes", "S"));
    List<Map<String, Object>> rows = BtosEstimatesTransformer.join("state", est, err, DATES);
    assertEquals("AK", rows.get(0).get("geography"));
    assertNull(rows.get(0).get("standard_error_pct"));
  }

  @Test void unexpectedCellContentFails() {
    List<List<String>> est = Arrays.asList(HEADER,
        Arrays.asList("7", "q", "1", "Yes", "N/A", "."));
    List<List<String>> err = Arrays.asList(HEADER,
        Arrays.asList("7", "q", "1", "Yes", "0.1%", "."));
    assertThrows(IllegalStateException.class,
        () -> BtosEstimatesTransformer.join("national", est, err, DATES));
  }

  @Test void misalignedRowsFail() {
    List<List<String>> est = Arrays.asList(HEADER,
        Arrays.asList("7", "q", "1", "Yes", "20.0%", "."));
    List<List<String>> err = Arrays.asList(HEADER,
        Arrays.asList("8", "q", "1", "Yes", "0.1%", "."));
    assertThrows(IllegalStateException.class,
        () -> BtosEstimatesTransformer.join("national", est, err, DATES));
  }
}
