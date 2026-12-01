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
package org.apache.calcite.adapter.govdata.transport;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the OPSNET report parsing and public-availability rule of {@link FaaOpsnetDataProvider}. */
@Tag("unit")
class FaaOpsnetDataProviderTest {

  private static final YearMonth FEBRUARY = YearMonth.of(2026, 2);

  @Test void monthIsPublicFromTheTwentiethOfTheNextMonth() {
    assertEquals(LocalDate.of(2026, 11, 20),
        FaaOpsnetDataProvider.publicFrom(YearMonth.of(2026, 10)));
    assertEquals(LocalDate.of(2027, 1, 20),
        FaaOpsnetDataProvider.publicFrom(YearMonth.of(2026, 12)));
  }

  @Test void formRequestsOneWholeMonth() {
    Map<String, String> ops =
        FaaOpsnetDataProvider.formFields(FaaOpsnetDataProvider.OPERATIONS_TABLE, FEBRUARY);
    assertEquals("air_bas", ops.get("cmd"));
    assertTrue(ops.get("line").contains(
        "FROM TOWER_DAY WHERE YYYYMMDD>=20260201 AND YYYYMMDD<=20260228 GROUP BY"));
    assertEquals("y", ops.get("addvfr"));
    Map<String, String> delays =
        FaaOpsnetDataProvider.formFields(FaaOpsnetDataProvider.DELAYS_TABLE, FEBRUARY);
    assertEquals("del_dbc", delays.get("cmd"));
    assertTrue(delays.get("line").startsWith("SELECT YYYYMMDD,LOCID,STATE,REGION,CLASS_ID ,?"));
    assertFalse(delays.containsKey("addvfr"));
  }

  @Test void parsesDelayReportAndMapsRegionCodes() throws IOException {
    List<Map<String, Object>> rows = FaaOpsnetDataProvider.parse(
        delayReport(28, 28 * 2), FaaOpsnetDataProvider.DELAYS_TABLE, FEBRUARY);
    assertEquals(56, rows.size());
    Map<String, Object> first = rows.get(0);
    assertEquals("2026-02-01", first.get("operation_date"));
    assertEquals("ZTL", first.get("facility_id"));
    assertEquals("ASO", first.get("faa_region"));
    assertEquals(3L, first.get("total_delays"));
    assertEquals(42L, first.get("total_delay_minutes"));
    assertEquals(3L, first.get("weather_delays"));
    assertNull(rows.get(1).get("faa_region"));
    assertNull(rows.get(1).get("state_abbr"));
  }

  @Test void rejectsRowsThatDoNotSumToTheReportTotal() {
    IOException e = assertThrows(IOException.class, () -> FaaOpsnetDataProvider.parse(
        delayReport(28, 28 * 2 - 1), FaaOpsnetDataProvider.DELAYS_TABLE, FEBRUARY));
    assertTrue(e.getMessage().contains("report total"), e.getMessage());
  }

  @Test void rejectsAMonthWithMissingDays() {
    IOException e = assertThrows(IOException.class, () -> FaaOpsnetDataProvider.parse(
        delayReport(27, 27 * 2), FaaOpsnetDataProvider.DELAYS_TABLE, FEBRUARY));
    assertTrue(e.getMessage().contains("27 of 28 days"), e.getMessage());
  }

  @Test void rejectsAPageThatIsNotTheReport() {
    assertThrows(IOException.class, () -> FaaOpsnetDataProvider.parse(
        "<html><body>The requested resource does not exist!</body></html>",
        FaaOpsnetDataProvider.OPERATIONS_TABLE, FEBRUARY));
  }

  /**
   * A February 2026 delay report in the page's own markup: per day one centre with three weather
   * delays and one facility OPSNET has no record of with none.
   *
   * @param days number of days to include
   * @param minuteFactor total minutes in the report's total row, in units of 21 minutes
   */
  private static String delayReport(int days, int minuteFactor) {
    StringBuilder sb = new StringBuilder("<html><body><table>\n<thead>\n<tr><td colspan=23>"
        + "<h1>ATADS : Delays : Delay By Cause Report</h1>"
        + "<span class=\"info\">From 02/01/2026 To 02/28/2026</span></td></tr>\n<tr>\n");
    for (String key : new String[] {"Date", "Facility", "State", "Region", "Class"}) {
      sb.append("<td nowrap rowspan=2 class=\"table_header\">").append(key).append("</td>\n");
    }
    for (String group : new String[] {"Total", "Weather", "Volume", "Equipment", "Runway",
        "Other"}) {
      sb.append("<td class=\"table_header\" colspan=3><b>").append(group).append("</b><hr></td>\n");
    }
    sb.append("</tr>\n<tr>\n");
    for (int i = 0; i < 6; i++) {
      sb.append("<td><b>Delays</b></td><td><b>Avg<br>Min</b></td><td><b>Tot<br>Min</b></td>\n");
    }
    sb.append("</tr>\n</thead>\n");
    for (int day = 1; day <= days; day++) {
      String date = String.format(java.util.Locale.ROOT, "02/%02d/2026", day);
      row(sb, date, "ZTL ", "GA", "7", "Air Route Traffic Control Center",
          "3", "14", "42", "3", "14", "42", "0", "0", "0", "0", "0", "0", "0", "0", "0",
          "0", "0", "0");
      row(sb, date, "XXX ", "No Data", "No Data", "Unknown",
          "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0",
          "0", "0", "0");
    }
    String delays = String.valueOf(days * 3);
    String minutes = String.valueOf(minuteFactor * 21);
    sb.append("<tr>\n<td class=\"table_footer_lead\" colspan=5>Total :</td>\n");
    for (String cell : new String[] {delays, "14", minutes, delays, "14", minutes, "0", "0", "0",
        "0", "0", "0", "0", "0", "0", "0", "0", "0"}) {
      sb.append("<td class=\"table_footer\">").append(cell).append("</td>\n");
    }
    return sb.append("</tr>\n</table>\n<p class=\"info\">Report created</p></body></html>")
        .toString();
  }

  private static void row(StringBuilder sb, String... cells) {
    sb.append("<tr>\n");
    for (String cell : cells) {
      sb.append("<td nowrap align=right>").append(cell).append("</td>\n");
    }
    sb.append("</tr>\n");
  }
}
