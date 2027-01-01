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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Jurisdiction naming shared by the Bureau of Justice Statistics prisoner tables. */
final class BjsPrisonerSources {
  static final String[] SEXES = {"Total", "Male", "Female"};

  private static final Map<String, String> STATE_ABBR = new HashMap<>();
  private static final Map<String, String> STATE_NAME = new HashMap<>();

  static {
    String states = "AL:Alabama,AK:Alaska,AZ:Arizona,AR:Arkansas,CA:California,CO:Colorado,"
        + "CT:Connecticut,DE:Delaware,DC:District of Columbia,FL:Florida,GA:Georgia,HI:Hawaii,"
        + "ID:Idaho,IL:Illinois,IN:Indiana,IA:Iowa,KS:Kansas,KY:Kentucky,LA:Louisiana,ME:Maine,"
        + "MD:Maryland,MA:Massachusetts,MI:Michigan,MN:Minnesota,MS:Mississippi,MO:Missouri,"
        + "MT:Montana,NE:Nebraska,NV:Nevada,NH:New Hampshire,NJ:New Jersey,NM:New Mexico,"
        + "NY:New York,NC:North Carolina,ND:North Dakota,OH:Ohio,OK:Oklahoma,OR:Oregon,"
        + "PA:Pennsylvania,RI:Rhode Island,SC:South Carolina,SD:South Dakota,TN:Tennessee,"
        + "TX:Texas,UT:Utah,VT:Vermont,VA:Virginia,WA:Washington,WV:West Virginia,"
        + "WI:Wisconsin,WY:Wyoming";
    for (String pair : states.split(",")) {
      String[] parts = pair.split(":");
      STATE_ABBR.put(parts[1].toLowerCase(Locale.ROOT), parts[0]);
      STATE_NAME.put(parts[0], parts[1]);
    }
  }

  private BjsPrisonerSources() {
  }

  static String stateName(String abbr) {
    String name = STATE_NAME.get(abbr);
    if (name == null) {
      throw new IllegalStateException("BJS prisoners: unknown state abbreviation " + abbr);
    }
    return name;
  }

  /**
   * The abbreviation of a state name as a release table prints it. BJS sometimes sets a footnote
   * letter without its slash ("Virginial", "Rhode Islande"), so one trailing lower-case letter is
   * dropped when what remains is a state name.
   */
  static String stateAbbr(String name) {
    String abbr = STATE_ABBR.get(name.toLowerCase(Locale.ROOT));
    if (abbr == null && name.length() > 1
        && Character.isLowerCase(name.charAt(name.length() - 1))) {
      abbr = STATE_ABBR.get(name.substring(0, name.length() - 1).toLowerCase(Locale.ROOT));
    }
    if (abbr == null) {
      throw new IllegalStateException("BJS prisoners: unknown jurisdiction '" + name + "'");
    }
    return abbr;
  }

  /**
   * Writes the jurisdiction columns. {@code level} is 'state', 'federal', 'all_states' or
   * 'us_total'; the abbreviation is null for the last two.
   */
  static void putJurisdiction(ObjectNode row, String level, String abbr) {
    row.put("jurisdiction_level", level);
    if ("state".equals(level)) {
      row.put("state_abbr", abbr);
      row.put("jurisdiction_name", stateName(abbr));
      return;
    }
    row.putNull("state_abbr");
    row.put("jurisdiction_name", "federal".equals(level)
        ? "Federal Bureau of Prisons"
        : "all_states".equals(level) ? "All states" : "United States");
  }
}
