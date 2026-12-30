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
package org.apache.calcite.adapter.govdata.energy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** State codes for the power-outage sources, which identify states by FIPS code or by name. */
final class OutageStates {

  private static final String[][] STATES = {
      {"01", "AL", "Alabama"}, {"02", "AK", "Alaska"}, {"04", "AZ", "Arizona"},
      {"05", "AR", "Arkansas"}, {"06", "CA", "California"}, {"08", "CO", "Colorado"},
      {"09", "CT", "Connecticut"}, {"10", "DE", "Delaware"},
      {"11", "DC", "District of Columbia"}, {"12", "FL", "Florida"}, {"13", "GA", "Georgia"},
      {"15", "HI", "Hawaii"}, {"16", "ID", "Idaho"}, {"17", "IL", "Illinois"},
      {"18", "IN", "Indiana"}, {"19", "IA", "Iowa"}, {"20", "KS", "Kansas"},
      {"21", "KY", "Kentucky"}, {"22", "LA", "Louisiana"}, {"23", "ME", "Maine"},
      {"24", "MD", "Maryland"}, {"25", "MA", "Massachusetts"}, {"26", "MI", "Michigan"},
      {"27", "MN", "Minnesota"}, {"28", "MS", "Mississippi"}, {"29", "MO", "Missouri"},
      {"30", "MT", "Montana"}, {"31", "NE", "Nebraska"}, {"32", "NV", "Nevada"},
      {"33", "NH", "New Hampshire"}, {"34", "NJ", "New Jersey"}, {"35", "NM", "New Mexico"},
      {"36", "NY", "New York"}, {"37", "NC", "North Carolina"}, {"38", "ND", "North Dakota"},
      {"39", "OH", "Ohio"}, {"40", "OK", "Oklahoma"}, {"41", "OR", "Oregon"},
      {"42", "PA", "Pennsylvania"}, {"44", "RI", "Rhode Island"},
      {"45", "SC", "South Carolina"}, {"46", "SD", "South Dakota"}, {"47", "TN", "Tennessee"},
      {"48", "TX", "Texas"}, {"49", "UT", "Utah"}, {"50", "VT", "Vermont"},
      {"51", "VA", "Virginia"}, {"53", "WA", "Washington"}, {"54", "WV", "West Virginia"},
      {"55", "WI", "Wisconsin"}, {"56", "WY", "Wyoming"}, {"60", "AS", "American Samoa"},
      {"66", "GU", "Guam"}, {"69", "MP", "Northern Mariana Islands"}, {"72", "PR", "Puerto Rico"},
      {"78", "VI", "Virgin Islands"}};

  private static final Map<String, String> BY_FIPS = new HashMap<String, String>();
  /**
   * State-name pattern to code, longest name first. A name must start a word, so "Southwest
   * Virginia" is not West Virginia and "Arkansas" is not Kansas; the spaces inside a name are
   * optional because some DOE files drop them ("PuertoRico").
   */
  private static final Map<Pattern, String> BY_NAME = new LinkedHashMap<Pattern, String>();

  static {
    List<String[]> names = new ArrayList<String[]>();
    for (String[] s : STATES) {
      BY_FIPS.put(s[0], s[1]);
      names.add(new String[] {s[2].replace(" ", "\\s*"), s[1]});
    }
    names.add(new String[] {"Washington,?\\s*D\\.?C\\b\\.?", "DC"});
    Collections.sort(names, new Comparator<String[]>() {
      @Override public int compare(String[] a, String[] b) {
        return Integer.compare(b[0].length(), a[0].length());
      }
    });
    for (String[] n : names) {
      BY_NAME.put(Pattern.compile("(?<![A-Za-z])" + n[0], Pattern.CASE_INSENSITIVE), n[1]);
    }
  }

  private static final Pattern COUNTY_SUFFIX = 
      Pattern.compile("^\\s*(county|counties|parish)", Pattern.CASE_INSENSITIVE);

  private OutageStates() {
  }

  /** Returns the postal code for a 2-digit state FIPS code. */
  static String abbrForFips(String stateFips) {
    String abbr = BY_FIPS.get(stateFips);
    if (abbr == null) {
      throw new IllegalStateException("Unknown state FIPS code: " + stateFips);
    }
    return abbr;
  }

  /**
   * Returns the comma-separated, sorted postal codes of the states an OE-417 "area affected"
   * text names, or null if it names none.
   *
   * <p>The text comes in two shapes. {@code "Utah: Arizona: Kane County, Mohave County;"} puts
   * state names before the last colon of each {@code ;} block and counties after it, so only the
   * part before that colon is searched. Free text ({@code "Washington County, Oregon"}) is
   * searched whole, skipping a name that is directly followed by "County" or "Parish".
   */
  static String statesIn(String area) {
    if (area == null) {
      return null;
    }
    Set<String> found = new TreeSet<String>();
    for (String block : area.split(";")) {
      int colon = block.lastIndexOf(':');
      collect(colon >= 0 ? block.substring(0, colon) : block, found);
    }
    return found.isEmpty() ? null : String.join(",", found);
  }

  private static void collect(String text, Set<String> found) {
    StringBuilder rest = new StringBuilder(text);
    for (Map.Entry<Pattern, String> name : BY_NAME.entrySet()) {
      Matcher m = name.getKey().matcher(rest.toString());
      while (m.find()) {
        if (!COUNTY_SUFFIX.matcher(rest.substring(m.end())).find()) {
          found.add(name.getValue());
        }
        // blank the match so a shorter name inside it ("virginia" in "west virginia") is not seen
        for (int i = m.start(); i < m.end(); i++) {
          rest.setCharAt(i, '|');
        }
      }
    }
  }
}
