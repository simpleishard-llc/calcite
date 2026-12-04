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
package org.apache.calcite.adapter.govdata.edu;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the NCES variable mapping of {@link IpedsFinancialsResponseTransformer}. */
@Tag("unit")
class IpedsFinancialsResponseTransformerTest {

  /** Header holding every variable of the given codes. */
  private static List<String> header(String codes) {
    return Arrays.asList(("UNITID " + codes).split(" "));
  }

  private static final String F2_HEADER = "F2A02 F2A03 F2A06 F2B01 F2C01 F2C05 F2C06 F2C07 F2C08"
      + " F2D01 F2D02 F2D03 F2D04 F2D05 F2D06 F2D07 F2D08 F2D10 F2D12 F2D16 F2E011 F2E021 F2E031"
      + " F2E041 F2E051 F2E061 F2E071 F2E081 F2E131 F2E132 F2H01 F2H02";

  private static final String F3_LEGACY_HEADER = "F3A01 F3A02 F3A03 F3C01 F3C04 F3C05 F3C06"
      + " F3D01 F3D02 F3D03 F3D04 F3D05 F3D07 F3D09 F3E01 F3E04 F3E05 F3E07";

  /** Maps one record whose value in column {@code i} of the header is {@code 100 + i}. */
  private static Map<String, Double> map(String formType, List<String> header, String... blank) {
    String[] values = new String[header.size()];
    for (int i = 0; i < values.length; i++) {
      values[i] = Arrays.asList(blank).contains(header.get(i)) ? "" : String.valueOf(100 + i);
    }
    Map<String, Double> row = new HashMap<String, Double>();
    for (Map.Entry<IpedsFinancialsResponseTransformer.Column, int[]> column
        : IpedsFinancialsResponseTransformer.bind(formType, header).entrySet()) {
      row.put(column.getKey().name,
          IpedsFinancialsResponseTransformer.value(column.getValue(), values));
    }
    return row;
  }

  private static double at(List<String> header, String code) {
    return 100 + header.indexOf(code);
  }

  @Test void fasbColumnsReadTheirOwnVariables() {
    List<String> header = header(F2_HEADER);
    Map<String, Double> row = map("F2", header);
    assertEquals(at(header, "F2D01"), row.get("rev_tuition_fees_net"));
    assertEquals(at(header, "F2D16"), row.get("rev_total_current"));
    assertEquals(at(header, "F2E011"), row.get("exp_instruc_total"));
    assertEquals(at(header, "F2E131"), row.get("exp_total_current"));
    assertEquals(at(header, "F2A02"), row.get("assets"));
    assertEquals(at(header, "F2A06"), row.get("net_position_end"));
    assertEquals(at(header, "F2D01") + at(header, "F2C08"), row.get("rev_tuition_fees_gross"));
    assertFalse(row.containsKey("longterm_debt"));
  }

  @Test void sumIsNullWhenAPartIsNotReported() {
    List<String> header = header(F2_HEADER);
    Map<String, Double> row = map("F2", header, "F2C08");
    assertNull(row.get("rev_tuition_fees_gross"));
    assertNull(row.get("sch_allowances_tuition_fees"));
    assertEquals(at(header, "F2D01"), row.get("rev_tuition_fees_net"));
  }

  @Test void legacyForProfitLayoutIsRecognisedByItsHeader() {
    List<String> header = header(F3_LEGACY_HEADER);
    Map<String, Double> row = map("F3", header);
    assertEquals(at(header, "F3E01"), row.get("exp_instruc_total"));
    assertEquals(at(header, "F3E07"), row.get("exp_total_current"));
    assertEquals(at(header, "F3D09"), row.get("rev_total_current"));
    assertFalse(row.containsKey("exp_total_salaries"));
    assertFalse(row.containsKey("endowment_end"));
  }

  @Test void missingVariableFails() {
    assertThrows(IllegalStateException.class,
        () -> IpedsFinancialsResponseTransformer.bind("F2", header("F2D01")));
  }

  @Test void unknownFormFails() {
    assertThrows(IllegalArgumentException.class,
        () -> IpedsFinancialsResponseTransformer.bind("F9", header(F2_HEADER)));
  }

  @Test void onlyTheBaseFileIsProvisional() {
    assertTrue(IpedsFinancialsResponseTransformer.isProvisional("f2324_f1a.csv"));
    assertFalse(IpedsFinancialsResponseTransformer.isProvisional("f2223_f1a_rv.csv"));
    assertFalse(IpedsFinancialsResponseTransformer.isProvisional("F2223_F1A_RV.CSV"));
  }
}
