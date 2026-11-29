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

/**
 * Response transformer for {@code census.acs_disability}.
 *
 * <p>ACS subject table S1810 publishes the "With a disability" column (C02) for both sexes. From
 * the 2015 vintage on, each disability type has one all-ages line. The 2012-2014 vintages publish
 * a type only by age group (under 5, 5 to 17, 18 to 64, 65 and over), with cognitive and
 * ambulatory difficulty starting at age 5, so their totals are the sum of those lines.
 */
public class AcsDisabilityTransformer extends AcsSexTotalTransformer {

  static final String[] CATEGORIES = {
      "hearing_difficulty",
      "vision_difficulty",
      "cognitive_difficulty",
      "ambulatory_difficulty"};

  private static final int FIRST_VINTAGE = 2012;
  private static final int FIRST_ALL_AGES_VINTAGE = 2015;

  public AcsDisabilityTransformer() {
    super("acs_disability", "S1810_C02", CATEGORIES);
  }

  @Override int[][] cellsOf(int year) {
    if (year < FIRST_VINTAGE) {
      throw new IllegalStateException(
          "acs_disability: no S1810 line mapping for the " + year + " vintage");
    }
    if (year < FIRST_ALL_AGES_VINTAGE) {
      return new int[][] {{3, 6, 12, 19}, {4, 7, 13, 20}, {8, 14, 21}, {9, 15, 22}};
    }
    return new int[][] {{19}, {29}, {39}, {47}};
  }
}
