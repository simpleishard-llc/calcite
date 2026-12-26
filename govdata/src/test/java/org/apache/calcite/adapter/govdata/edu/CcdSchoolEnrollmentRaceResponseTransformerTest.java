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

import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests {@link CcdSchoolEnrollmentRaceResponseTransformer}. */
@Tag("unit")
class CcdSchoolEnrollmentRaceResponseTransformerTest {

  private static ObjectNode augment(String json) throws Exception {
    ObjectNode row = (ObjectNode) AbstractUrbanInstituteResponseTransformer.MAPPER.readTree(json);
    new CcdSchoolEnrollmentRaceResponseTransformer().augmentRecord(row, null);
    return row;
  }

  @Test void integerLeaidIsLeftPaddedToSevenDigits() throws Exception {
    ObjectNode row = augment("{\"ncessch\":\"010000500870\",\"leaid\":100005,\"race\":7}");
    assertEquals("0100005", row.get("leaid").asText());
    assertEquals("Two or more races", row.get("race_label").asText());
  }

  @Test void sevenDigitLeaidIsUnchanged() throws Exception {
    ObjectNode row = augment("{\"ncessch\":\"060000100001\",\"leaid\":\"0600001\",\"race\":99}");
    assertEquals("0600001", row.get("leaid").asText());
  }
}
