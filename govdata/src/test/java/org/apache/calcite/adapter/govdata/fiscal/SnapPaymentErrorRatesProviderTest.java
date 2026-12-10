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
package org.apache.calcite.adapter.govdata.fiscal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link SnapPaymentErrorRatesProvider}. */
@Tag("unit")
class SnapPaymentErrorRatesProviderTest {

  private static final String URL = "https://www.fna.usda.gov/chart.pdf";

  /** Areas printed besides the ones a test spells out. */
  private static final String[] OTHER_AREAS = {
      "ALABAMA", "ALASKA", "ARIZONA", "ARKANSAS", "CALIFORNIA", "COLORADO", "CONNECTICUT",
      "DELAWARE", "FLORIDA", "GEORGIA", "GUAM", "HAWAII", "IDAHO", "ILLINOIS", "INDIANA",
      "IOWA", "KANSAS", "KENTUCKY", "MAINE", "MARYLAND", "MASSACHUSETTS", "MICHIGAN",
      "MINNESOTA", "MISSISSIPPI", "MISSOURI", "MONTANA", "NEBRASKA", "NEVADA", "NEW HAMPSHIRE",
      "NEW JERSEY", "NEW MEXICO", "NEW YORK", "NORTH CAROLINA", "NORTH DAKOTA", "OHIO",
      "OKLAHOMA", "OREGON", "PENNSYLVANIA", "RHODE ISLAND", "SOUTH CAROLINA", "SOUTH DAKOTA",
      "TENNESSEE", "TEXAS", "UTAH", "VERMONT", "VIRGIN ISLANDS", "VIRGINIA", "WASHINGTON",
      "WISCONSIN", "WYOMING"};

  private static String chart(String heading, String... lines) {
    StringBuilder text = new StringBuilder(heading).append('\n')
        .append("State/Territory Over Payments Under Payments Payment Error Rates 2 \n");
    for (String area : OTHER_AREAS) {
      text.append(area).append(" 4.00 1.00 5.00 \n");
    }
    for (String line : lines) {
      text.append(line).append('\n');
    }
    return text.toString();
  }

  private static Map<String, Object> row(List<Map<String, Object>> rows, String stateName) {
    for (Map<String, Object> row : rows) {
      if (stateName.equals(row.get("state_name"))) {
        return row;
      }
    }
    throw new AssertionError("no row for " + stateName);
  }

  @Test void parsesStateAndNationalLines() throws IOException {
    List<Map<String, Object>> rows = SnapPaymentErrorRatesProvider.parse(
        chart("FISCAL YEAR 20251 ", "DISTRICT OF COLUMBIA 15.33 3.33 18.66 ",
            "LOUISIANA 6.84 1.30 8.14 ", "WEST VIRGINIA 6.22 0.46 6.69 ",
            "UNITED STATES  9.28  1.33 10.62 "), 2025, URL);

    assertEquals(54, rows.size());
    Map<String, Object> wv = row(rows, "West Virginia");
    assertEquals("54", wv.get("state_fips"));
    assertEquals("state", wv.get("geo_level"));
    assertEquals(6.22, wv.get("overpayment_rate"));
    assertEquals(0.46, wv.get("underpayment_rate"));
    assertEquals(6.69, wv.get("payment_error_rate"));
    assertEquals(Boolean.FALSE, wv.get("rate_assigned"));
    Map<String, Object> us = row(rows, "United States");
    assertEquals("national", us.get("geo_level"));
    assertNull(us.get("state_fips"));
    assertEquals(10.62, us.get("payment_error_rate"));
  }

  @Test void readsAssignedRatesAndOldAreaSpellings() throws IOException {
    List<Map<String, Object>> rows = SnapPaymentErrorRatesProvider.parse(
        chart("FY 2005", "DIST. OF COL. 7.08 1.89 8.97", "Louisiana 4.95 2/ 0.88 2/ 5.83",
            "West Virginia 5.49   1.10   6.58", "TOTAL 4.53 1.31 5.84",
            "2/  Error rates were assigned as a result of Hurricane Katrina."), 2005, URL);

    assertEquals(Boolean.TRUE, row(rows, "Louisiana").get("rate_assigned"));
    assertEquals(5.83, row(rows, "Louisiana").get("payment_error_rate"));
    assertEquals("11", row(rows, "District of Columbia").get("state_fips"));
  }

  @Test void allowsThePartialYearToOmitStatesAndTheNationalRate() throws IOException {
    List<Map<String, Object>> rows = SnapPaymentErrorRatesProvider.parse(
        "FY 20151/\nWEST VIRGINIA 4.75 0.66 5.41\n", 2015, URL);

    assertEquals(1, rows.size());
  }

  @Test void failsWhenAStateIsMissing() {
    assertThrows(IOException.class, () -> SnapPaymentErrorRatesProvider.parse(
        chart("FY 2019", "TOTAL 6.18 1.18 7.36"), 2019, URL));
  }

  @Test void failsOnAnUnreadableStateLine() {
    assertThrows(IOException.class, () -> SnapPaymentErrorRatesProvider.parse(
        "FY 2015\nWEST VIRGINIA 4.75 0.66\n", 2015, URL));
  }

  @Test void failsWhenTheChartIsForAnotherYear() {
    assertThrows(IOException.class, () -> SnapPaymentErrorRatesProvider.parse(
        "FY 2014\nWEST VIRGINIA 4.75 0.66 5.41\n", 2015, URL));
  }

  @Test void linksChartsByYearAndRejectsAMissingOne() throws IOException {
    StringBuilder html = new StringBuilder("<a href=\"/f/fy25.pdf\">FY 25 Payment Error "
        + "Rates </a><a href=\"/snap/fy16\">2016</a>");
    for (int year = 2003; year <= 2024; year++) {
      if (year != 2016 && year != 2020 && year != 2021) {
        html.append("<a href=\"/f/").append(year).append(".pdf\">").append(year).append("</a>");
      }
    }
    Map<Integer, String> charts = SnapPaymentErrorRatesProvider.charts(html.toString(),
        "https://www.fna.usda.gov/snap/qc/per");

    assertEquals(20, charts.size());
    assertEquals("https://www.fna.usda.gov/f/fy25.pdf", charts.get(2025));
    assertThrows(IOException.class, () -> SnapPaymentErrorRatesProvider.charts(
        html.toString().replace("/f/2010.pdf", "/snap/2010"),
        "https://www.fna.usda.gov/snap/qc/per"));
  }
}
