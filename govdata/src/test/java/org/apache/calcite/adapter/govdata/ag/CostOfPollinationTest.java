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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the Cost of Pollination report parser and listing reader. */
@Tag("unit")
public class CostOfPollinationTest {

  private static final String[] REGIONS = {"1", "2", "3", "4", "5", "6 & 7"};

  private static String table(String region, int year, String body) {
    return "Paid Pollinated Acres, Price per Acre, Colonies Used, Price per Colony, and\r\n"
        + "Total Value of Pollination - Region " + region + ": " + year + "\r\n"
        + "[See regional listing on page 10]\r\n"
        + "-----------------------------------------------\r\n"
        + "          Crop         :      Paid      :   Price per    :\r\n"
        + "                       :     acres           dollars          colonies         dollars"
        + "       1,000 dollars  \r\n"
        + "                       :                              \r\n"
        + body
        + "-----------------------------------------------\r\n"
        + "1/ Includes crops not categorized above.\r\n\r\n";
  }

  private static final String BODY =
      "Tree fruit             :                                  \r\n"
      + "  Apple ...............:     67,100            35.6            33,000            80.6"
      + "             2,660     \r\n"
      + "  Other tree fruit 1/ .:      1,000            10.0             2,000            50.0"
      + "               100     \r\n"
      + "                       :                                  \r\n"
      + "All other 1/ .......   :      4,900            59.7             9,000            80.8"
      + "               727     \r\n"
      + "Total ..............   :    169,700            81.2           182,200            85.1"
      + "            15,506     \r\n";

  private static String report() {
    StringBuilder text = new StringBuilder("Cost of Pollination\r\n\r\n");
    for (String region : REGIONS) {
      for (int year = 2025; year <= 2026; year++) {
        text.append(table(region, year, BODY));
      }
    }
    text.append("Region 1:\tMaine, Michigan, \r\nOhio.\r\n\r\n");
    for (int i = 2; i <= 5; i++) {
      text.append("Region ").append(i).append(":\tState").append(i).append(".\r\n\r\n");
    }
    text.append("Region 6 & 7:\t\t\tArizona, California.\r\n\r\n");
    return text.toString();
  }

  @Test void parsesEveryRowTypeOfEveryTable() throws IOException {
    List<Map<String, Object>> rows =
        CostOfPollinationProvider.parse(report(), LocalDate.parse("2026-12-11"), "test");
    assertEquals(12 * 4, rows.size());
    Map<String, Object> apple = rows.get(0);
    assertEquals(2025, apple.get("year"));
    assertEquals("2026-12-11", apple.get("release_date"));
    assertEquals("1", apple.get("region"));
    assertEquals("Maine, Michigan, Ohio.", apple.get("region_states"));
    assertEquals("Tree fruit", apple.get("crop_group"));
    assertEquals("Apple", apple.get("crop"));
    assertEquals("crop", apple.get("row_type"));
    assertEquals(67100L, apple.get("paid_pollinated_acres"));
    assertEquals(35.6, apple.get("price_per_acre"));
    assertEquals(33000L, apple.get("colonies_used"));
    assertEquals(80.6, apple.get("price_per_colony"));
    assertEquals(2660L, apple.get("total_value_thousand_usd"));
    assertEquals("Other tree fruit", rows.get(1).get("crop"));
    Map<String, Object> other = rows.get(2);
    assertEquals("All other", other.get("crop"));
    assertEquals("all_other", other.get("row_type"));
    assertNull(other.get("crop_group"));
    Map<String, Object> total = rows.get(3);
    assertEquals("Total", total.get("crop"));
    assertEquals("total", total.get("row_type"));
    assertEquals(15506L, total.get("total_value_thousand_usd"));
    assertEquals("6 & 7", rows.get(rows.size() - 1).get("region"));
    assertEquals("Arizona, California.", rows.get(rows.size() - 1).get("region_states"));
  }

  @Test void unrecognisedLineFailsTheLoad() {
    String bad = report().replace("  Apple ...............:     67,100            35.6",
        "  Apple ...............:     (D)               35.6");
    IOException e = assertThrows(IOException.class,
        () -> CostOfPollinationProvider.parse(bad, LocalDate.parse("2026-12-11"), "test"));
    assertTrue(e.getMessage().contains("unrecognised line"), e.getMessage());
  }

  @Test void missingTableFailsTheLoad() {
    String bad = report().replaceFirst("Region 1: 2025", "Region 1 of 2025");
    assertThrows(IOException.class,
        () -> CostOfPollinationProvider.parse(bad, LocalDate.parse("2026-12-11"), "test"));
  }

  @Test void listingSkipsOnlyTheSuspensionNotice() throws IOException {
    String html = "<table><tbody>"
        + row("2026-12-11", "/sites/default/release-files/796187/cospol26.txt")
        + row("2018-12-06", "/sites/default/release-files/d/e/f/"
            + "USDA_suspends_Cost_of_Pollination_report.txt")
        + row("2017-12-21", "/sites/default/release-files/d/e/g/CostPoll-12-21-2017.txt")
        + "</tbody></table>";
    List<CostOfPollinationReleaseIndex.Release> releases =
        CostOfPollinationReleaseIndex.parse(html);
    assertEquals(2, releases.size());
    assertEquals(LocalDate.parse("2026-12-11"), releases.get(0).date);
    assertEquals("https://esmis.nal.usda.gov/sites/default/release-files/796187/cospol26.txt",
        releases.get(0).txtUrl);
    assertEquals(LocalDate.parse("2017-12-21"), releases.get(1).date);
  }

  private static String row(String date, String txt) {
    return "<tr><td class=\"views-field-release-date\"><time datetime=\"" + date
        + "T12:00:00Z\">x</time></td><td><a href=\"" + txt + "\">txt</a>"
        + "<a href=\"" + txt.replace(".txt", ".pdf") + "\">pdf</a></td></tr>";
  }
}
