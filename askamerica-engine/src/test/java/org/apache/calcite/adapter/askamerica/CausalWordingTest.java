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
package org.apache.calcite.adapter.askamerica;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** "responsible for" asserts a cause only in the sense of blame, not "in charge of". */
@Tag("unit")
class CausalWordingTest {
  private static boolean causal(String s) {
    return ClaimScoring.CAUSAL_WORDING.matcher(s).find();
  }

  @Test void inChargeOfIsNotCausal() {
    assertFalse(causal("At one point, a single full-time worker was responsible for 363 "
        + "chinchillas."));
    assertFalse(causal("The office is responsible for managing 12 parks."));
    assertFalse(causal("Each clerk was responsible for $4 million in deposits."));
  }

  @Test void blameIsStillCausal() {
    assertTrue(causal("The storm was responsible for the outage."));
    assertTrue(causal("Tariffs were responsible for 40% of the increase."));
    assertTrue(causal("Prices rose because of the storm."));
  }
}
