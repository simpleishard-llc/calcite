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

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the ERS meat supply reader and the WASDE animal-product readers. */
@Tag("unit")
public class MeatSupplyAndWasdeTest {

  private static final String ERS_HEADER = "\"commodity_desc\",\"attribute_desc\",\"unit_desc\","
      + "\"year_id\",\"timeperiod_id\",\"timeperiod_desc\",\"amount\"\n";

  private static List<Map<String, Object>> november2026() throws IOException {
    try (InputStream in = MeatSupplyAndWasdeTest.class.getResourceAsStream(
        "/ag/wasde-2026-11-animal-products.xml")) {
      return WasdeLivestockProvider.parse(in, YearMonth.of(2026, 11),
          LocalDate.of(2026, 11, 10), "wasde1126.xml");
    }
  }

  private static Map<String, Object> only(List<Map<String, Object>> rows, String table,
      String commodity, String attribute, int marketYear, Integer quarter) {
    Map<String, Object> found = null;
    for (Map<String, Object> row : rows) {
      if (table.equals(row.get("report_table")) && commodity.equals(row.get("commodity"))
          && attribute.equals(row.get("attribute"))
          && Integer.valueOf(marketYear).equals(row.get("market_year"))
          && (quarter == null ? row.get("quarter") == null : quarter.equals(row.get("quarter")))) {
        assertNull(found, "duplicate row " + row);
        found = row;
      }
    }
    if (found == null) {
      throw new AssertionError("no row for " + table + " " + commodity + " " + attribute + " "
          + marketYear + " " + quarter);
    }
    return found;
  }

  @Test void readsMeatSupplyAndUseForTheReportsOwnMonthOnly() throws IOException {
    List<Map<String, Object>> rows = november2026();
    Map<String, Object> actual = only(rows, "meat_supply_use", "Beef", "Imports", 2025, null);
    assertEquals(5388.0, actual.get("value"));
    assertEquals("actual", actual.get("estimate_type"));
    assertEquals("Million pounds", actual.get("unit"));
    assertEquals("2026-11", actual.get("report_month"));
    assertEquals(2026, actual.get("year"));
    // One row for the projection year: the October column belongs to the October report.
    assertEquals("projection",
        only(rows, "meat_supply_use", "Beef", "Imports", 2026, null).get("estimate_type"));
    assertEquals("Pounds per capita",
        only(rows, "meat_supply_use", "Total red meat and poultry", "Disappearance Per Capita",
            2027, null).get("unit"));
  }

  @Test void readsQuartersAnnualsPricesAndEggs() throws IOException {
    List<Map<String, Object>> rows = november2026();
    assertEquals(6647.0,
        only(rows, "quarterly_production", "Beef", "Production", 2025, 4).get("value"));
    assertEquals("projection",
        only(rows, "quarterly_production", "Beef", "Production", 2026, 4).get("estimate_type"));
    only(rows, "quarterly_production", "Beef", "Production", 2026, null);
    assertEquals("Million dozen",
        only(rows, "quarterly_production", "Eggs", "Production", 2026, 1).get("unit"));
    Map<String, Object> steers = only(rows, "quarterly_prices", "Steers", "Price", 2025, 4);
    assertEquals(227.62, steers.get("value"));
    assertEquals("Dol./cwt", steers.get("unit"));
    only(rows, "egg_supply_use", "Eggs", "Total Disappearance", 2026, null);
    assertEquals("Eggs per capita",
        only(rows, "egg_supply_use", "Eggs", "Disappearance Per Capita", 2026, null).get("unit"));
  }

  @Test void rejectsAReleaseListedUnderAnotherMonth() {
    assertThrows(IOException.class, () -> {
      try (InputStream in = MeatSupplyAndWasdeTest.class.getResourceAsStream(
          "/ag/wasde-2026-11-animal-products.xml")) {
        WasdeLivestockProvider.parse(in, YearMonth.of(2026, 10), LocalDate.of(2026, 10, 9), "x");
      }
    });
  }

  private static String row(String date, String xml) {
    return "<tr><td class=\"views-field views-field-release-date\"><time datetime=\"" + date
        + "T12:00:00Z\">d</time></td><td>"
        + (xml == null ? "" : "<a href=\"/sites/default/release-files/1/" + xml + "\">xml</a>")
        + "</td></tr>";
  }

  @Test void takesTheLatestXmlReleaseOfEachMonth() throws IOException {
    List<WasdeReleaseIndex.Release> listed = WasdeReleaseIndex.parse("<tbody>"
        + row("2010-12-15", null) + row("2010-12-10", "wasde-12-10-2010.xml")
        + row("2010-06-10", null) + "</tbody>");
    Map<YearMonth, WasdeReleaseIndex.Release> months = WasdeReleaseIndex.byMonth(listed, 2010);
    assertEquals("[2010-12]", months.keySet().toString());
    assertEquals(LocalDate.of(2010, 12, 10), months.get(YearMonth.of(2010, 12)).date);
  }

  @Test void takesTheCorrectedFileOverTheOriginal() throws IOException {
    String both = row("2013-08-12", "a/ORIGwasde-08-12-2013.xml")
        .replace("</td></tr>",
            "<a href=\"/sites/default/release-files/1/b/wasde-08-12-2013.xml\">xml</a></td></tr>");
    List<WasdeReleaseIndex.Release> listed =
        WasdeReleaseIndex.parse("<tbody>" + both + "</tbody>");
    assertEquals("https://esmis.nal.usda.gov/sites/default/release-files/1/b/wasde-08-12-2013.xml",
        listed.get(0).xmlUrl);
  }

  @Test void readsAPriceRangeAsBoundsAndMidpoint() throws IOException {
    String xml;
    try (InputStream in = MeatSupplyAndWasdeTest.class.getResourceAsStream(
        "/ag/wasde-2026-11-animal-products.xml")) {
      Scanner scanner = new Scanner(in, "UTF-8").useDelimiter("\\A");
      xml = scanner.next().replace("\"227.62\"", "\"16.95-17.05\"");
    }
    Map<String, Object> row = only(
        WasdeLivestockProvider.parse(
            new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
            YearMonth.of(2026, 11), LocalDate.of(2026, 11, 10), "x"),
        "quarterly_prices", "Steers", "Price", 2025, 4);
    assertEquals(17.0, row.get("value"));
    assertEquals(16.95, row.get("value_low"));
    assertEquals(17.05, row.get("value_high"));
  }

  @Test void failsWhenAMonthHasNoXml() throws IOException {
    List<WasdeReleaseIndex.Release> listed =
        new ArrayList<WasdeReleaseIndex.Release>(
            WasdeReleaseIndex.parse("<tbody>" + row("2026-11-10", null) + "</tbody>"));
    assertThrows(IOException.class, () -> WasdeReleaseIndex.byMonth(listed, 2026));
  }

  @Test void readsErsAnnualAndQuarterRows() throws IOException {
    List<Map<String, Object>> rows = ErsMeatSupplyDisappearanceProvider.rows(
        new BufferedReader(
            new StringReader(ERS_HEADER
                + "\"Beef\",\"Imports\",\"Million pounds\",2025,13,\"Q1 Jan-Mar\",1480.108\n"
                + "\"Beef\",\"Imports\",\"Million pounds\",2025,17,\"Yr Jan-Dec\",5387.954\n")));
    assertEquals("quarter", rows.get(0).get("period_type"));
    assertEquals(1, rows.get(0).get("quarter"));
    assertEquals("annual", rows.get(1).get("period_type"));
    assertNull(rows.get(1).get("quarter"));
    assertEquals(5387.954, rows.get(1).get("value"));
  }

  @Test void readsAnUnpublishedErsValueAsNull() throws IOException {
    List<Map<String, Object>> rows = ErsMeatSupplyDisappearanceProvider.rows(
        new BufferedReader(
            new StringReader(ERS_HEADER
                + "\"Veal\",\"Imports\",\"Million pounds\",1989,13,\"Q1 Jan-Mar\",NA\n")));
    assertNull(rows.get(0).get("value"));
  }

  @Test void rejectsAnUnknownErsTimePeriod() {
    assertThrows(IOException.class, () -> ErsMeatSupplyDisappearanceProvider.rows(
        new BufferedReader(
            new StringReader(ERS_HEADER
                + "\"Beef\",\"Imports\",\"Million pounds\",2025,101,\"YTD\",1\n"))));
  }
}
