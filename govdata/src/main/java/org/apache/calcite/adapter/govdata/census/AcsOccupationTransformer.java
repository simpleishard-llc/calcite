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
 * Response transformer for {@code census.acs_occupation}.
 *
 * <p>ACS table C24010 is "Sex by Occupation". The cell numbering of the 2009 vintage differs from
 * 2010 on, and 2009 publishes farming, fishing and forestry as its own category, which later
 * vintages include in natural resources, construction and maintenance.
 */
public class AcsOccupationTransformer extends AcsSexTotalTransformer {

  static final String[] CATEGORIES = {
      "management_business_science_arts",
      "service_occupations",
      "sales_office",
      "natural_resources_construction_maintenance",
      "production_transportation_moving"};

  /** C24010 line numbers for each entry of {@link #CATEGORIES}, 2009 vintage. */
  private static final int[][] CELLS_2009 = {
      {3, 40}, {18, 55}, {26, 63}, {29, 30, 66, 67}, {33, 70}};

  /** C24010 line numbers for each entry of {@link #CATEGORIES}, 2010 vintage onward. */
  private static final int[][] CELLS_2010_ON = {
      {3, 39}, {19, 55}, {27, 63}, {30, 66}, {34, 70}};

  private static final int FIRST_VINTAGE = 2009;

  public AcsOccupationTransformer() {
    super("acs_occupation", "C24010", CATEGORIES);
  }

  @Override int[][] cellsOf(int year) {
    if (year < FIRST_VINTAGE) {
      throw new IllegalStateException(
          "acs_occupation: no C24010 cell mapping for the " + year + " vintage");
    }
    return year == FIRST_VINTAGE ? CELLS_2009 : CELLS_2010_ON;
  }
}
