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

import java.util.HashMap;
import java.util.Map;

/** State name to USPS abbreviation (50 states) and to FIPS code (50 states, DC, Puerto Rico). */
final class HealthStateCodes {
  private static final Map<String, String> ABBR = new HashMap<String, String>();
  private static final Map<String, String> FIPS = new HashMap<String, String>();

  static {
    String[] p = {
        "Alabama", "AL", "Alaska", "AK", "Arizona", "AZ", "Arkansas", "AR", "California", "CA",
        "Colorado", "CO", "Connecticut", "CT", "Delaware", "DE", "Florida", "FL",
        "Georgia", "GA", "Hawaii", "HI", "Idaho", "ID", "Illinois", "IL",
        "Indiana", "IN", "Iowa", "IA", "Kansas", "KS", "Kentucky", "KY", "Louisiana", "LA",
        "Maine", "ME", "Maryland", "MD", "Massachusetts", "MA", "Michigan", "MI",
        "Minnesota", "MN", "Mississippi", "MS", "Missouri", "MO", "Montana", "MT",
        "Nebraska", "NE", "Nevada", "NV", "New Hampshire", "NH", "New Jersey", "NJ",
        "New Mexico", "NM", "New York", "NY", "North Carolina", "NC", "North Dakota", "ND",
        "Ohio", "OH", "Oklahoma", "OK", "Oregon", "OR", "Pennsylvania", "PA",
        "Rhode Island", "RI", "South Carolina", "SC", "South Dakota", "SD", "Tennessee", "TN",
        "Texas", "TX", "Utah", "UT", "Vermont", "VT", "Virginia", "VA", "Washington", "WA",
        "West Virginia", "WV", "Wisconsin", "WI", "Wyoming", "WY"};
    for (int i = 0; i < p.length; i += 2) {
      ABBR.put(p[i], p[i + 1]);
    }
  }

  static {
    String[] p = {
        "Alabama", "01", "Alaska", "02", "Arizona", "04", "Arkansas", "05", "California", "06",
        "Colorado", "08", "Connecticut", "09", "Delaware", "10", "Florida", "12",
        "Georgia", "13", "Hawaii", "15", "Idaho", "16", "Illinois", "17", "Indiana", "18",
        "Iowa", "19", "Kansas", "20", "Kentucky", "21", "Louisiana", "22", "Maine", "23",
        "Maryland", "24", "Massachusetts", "25", "Michigan", "26", "Minnesota", "27",
        "Mississippi", "28", "Missouri", "29", "Montana", "30", "Nebraska", "31",
        "Nevada", "32", "New Hampshire", "33", "New Jersey", "34", "New Mexico", "35",
        "New York", "36", "North Carolina", "37", "North Dakota", "38", "Ohio", "39",
        "Oklahoma", "40", "Oregon", "41", "Pennsylvania", "42", "Rhode Island", "44",
        "South Carolina", "45", "South Dakota", "46", "Tennessee", "47", "Texas", "48",
        "Utah", "49", "Vermont", "50", "Virginia", "51", "Washington", "53",
        "West Virginia", "54", "Wisconsin", "55", "Wyoming", "56", "District of Columbia", "11",
        "Puerto Rico", "72"};
    for (int i = 0; i < p.length; i += 2) {
      FIPS.put(p[i], p[i + 1]);
    }
  }

  private HealthStateCodes() {
  }

  /** Two-digit FIPS code for a USPS abbreviation (50 states and DC); null for any other code. */
  static String fipsForAbbr(String abbr) {
    if ("DC".equals(abbr)) {
      return FIPS.get("District of Columbia");
    }
    for (Map.Entry<String, String> e : ABBR.entrySet()) {
      if (e.getValue().equals(abbr)) {
        return FIPS.get(e.getKey());
      }
    }
    return null;
  }

  static String abbr(String name) {
    return ABBR.get(name);
  }

  /** Two-digit FIPS code for a state, DC or Puerto Rico name; null for any other name. */
  static String fips(String name) {
    return FIPS.get(name);
  }
}
