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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Header shapes accepted by {@link NeissInjuriesTransformer}. */
@Tag("unit")
class NeissInjuriesTransformerTest {
  private static final String PREFIX = "CPSC_Case_Number\tTreatment_Date\tAge\tSex\tRace\t"
      + "Other_Race\t%s\tBody_Part\tDiagnosis\tOther_Diagnosis\tBody_Part_2\tDiagnosis_2\t"
      + "Other_Diagnosis_2\tDisposition\tLocation\tFire_Involvement\tProduct_1\tProduct_2\t"
      + "Product_3\t%s\t%s\t%s\tStratum\tPSU\tWeight";

  @Test void laterHeader() {
    assertDoesNotThrow(() -> NeissInjuriesTransformer.checkHeader(
        String.format(PREFIX, "Hispanic", "Alcohol", "Drug", "Narrative_1")));
  }

  @Test void firstYearHeaderWithQuotedSpelledOutColumns() {
    String line = String.format(PREFIX, "Hispanic Origin", "Alcohol involved", "Drug involved",
        "Narrative").replace("\t", "\"\t\"");
    assertDoesNotThrow(() -> NeissInjuriesTransformer.checkHeader("\"" + line + "\""));
  }

  @Test void unknownColumnStillFails() {
    assertThrows(IllegalStateException.class, () -> NeissInjuriesTransformer.checkHeader(
        String.format(PREFIX, "Latino", "Alcohol", "Drug", "Narrative")));
  }
}
