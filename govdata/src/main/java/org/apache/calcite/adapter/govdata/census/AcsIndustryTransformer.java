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
 * Response transformer for {@code census.acs_industry}.
 *
 * <p>ACS table C24030 is "Sex by Industry": each sector has one male cell and one female cell, the
 * female line sitting a fixed distance after the male line in every vintage from 2009 on.
 */
public class AcsIndustryTransformer extends AcsSexTotalTransformer {

  static final String[] CATEGORIES = {
      "agriculture_forestry_mining",
      "construction",
      "manufacturing",
      "wholesale_trade",
      "retail_trade",
      "transportation_utilities",
      "information",
      "finance_insurance_real_estate",
      "professional_scientific_management",
      "educational_healthcare_social",
      "arts_entertainment_recreation_food",
      "other_services",
      "public_administration"};

  /** Male C24030 line number of each entry of {@link #CATEGORIES}. */
  private static final int[] MALE_LINES = {3, 6, 7, 8, 9, 10, 13, 14, 17, 21, 24, 27, 28};

  /** Distance from a sector's male line to its female line. */
  private static final int FEMALE_OFFSET = 27;

  private static final int FIRST_VINTAGE = 2009;

  public AcsIndustryTransformer() {
    super("acs_industry", "C24030", CATEGORIES);
  }

  @Override int[][] cellsOf(int year) {
    if (year < FIRST_VINTAGE) {
      throw new IllegalStateException(
          "acs_industry: no C24030 cell mapping for the " + year + " vintage");
    }
    int[][] cells = new int[MALE_LINES.length][];
    for (int i = 0; i < MALE_LINES.length; i++) {
      cells[i] = new int[] {MALE_LINES[i], MALE_LINES[i] + FEMALE_OFFSET};
    }
    return cells;
  }
}
