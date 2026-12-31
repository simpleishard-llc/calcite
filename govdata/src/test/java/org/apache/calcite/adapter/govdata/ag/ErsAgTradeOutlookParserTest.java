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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link ErsAgTradeOutlookParser} on excerpts of the November 2026 report (AES-138). */
@Tag("unit")
class ErsAgTradeOutlookParserTest {

  private static String excerpt() throws IOException {
    try (InputStream in = ErsAgTradeOutlookParserTest.class.getResourceAsStream(
        "/ag/aes-138-excerpt.txt")) {
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      byte[] chunk = new byte[4096];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
      return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }
  }

  private static Map<String, Object> find(List<Map<String, Object>> rows, int table, String item,
      String measure, int fiscalYear, String forecastMonth) {
    for (Map<String, Object> r : rows) {
      if (r.get("table_no").equals(table) && r.get("line_item").equals(item)
          && r.get("measure").equals(measure) && r.get("fiscal_year").equals(fiscalYear)
          && (forecastMonth == null ? r.get("forecast_month") == null
              : forecastMonth.equals(r.get("forecast_month")))) {
        return r;
      }
    }
    throw new AssertionError("no row " + table + "/" + item + "/" + measure + "/" + fiscalYear
        + "/" + forecastMonth);
  }

  @Test void readsTableOneTotalsWithBothForecasts() throws IOException {
    List<Map<String, Object>> rows =
        ErsAgTradeOutlookParser.parse(excerpt(), "2026-11-24", "AES-138");
    Map<String, Object> exports = find(rows, 1, "Exports", "value", 2027, "November");
    assertEquals(188.5, exports.get("value"));
    assertEquals(true, exports.get("is_forecast"));
    assertEquals("export", exports.get("flow"));
    assertEquals("billion_usd", exports.get("unit"));
    assertEquals(186.5, find(rows, 1, "Exports", "value", 2027, "August").get("value"));
    assertEquals(181.2, find(rows, 1, "Exports", "value", 2026, null).get("value"));
    assertEquals(false, find(rows, 1, "Exports", "value", 2026, null).get("is_forecast"));
  }

  @Test void readsCommodityValueAndVolumeAndStripsFootnotes() throws IOException {
    List<Map<String, Object>> rows =
        ErsAgTradeOutlookParser.parse(excerpt(), "2026-11-24", "AES-138");
    assertEquals(42.0, find(rows, 3, "Grains and feeds", "value", 2027, "November").get("value"));
    Map<String, Object> corn = find(rows, 3, "Corn", "volume", 2027, "November");
    assertEquals(82.0, corn.get("value"));
    assertEquals("million_metric_tons", corn.get("unit"));
    assertEquals(87.056, find(rows, 3, "Corn", "volume", 2026, null).get("value"));
  }

  @Test void readsRegionShareColumn() throws IOException {
    List<Map<String, Object>> rows =
        ErsAgTradeOutlookParser.parse(excerpt(), "2026-11-24", "AES-138");
    Map<String, Object> share = find(rows, 4, "Asia", "share_pct", 2026, null);
    assertEquals(34.6, share.get("value"));
    assertEquals("percent", share.get("unit"));
    assertEquals(70.1, find(rows, 4, "Asia", "value", 2027, "November").get("value"));
    assertEquals("import", find(rows, 5, "Livestock, dairy, and poultry", "value", 2027, "August")
        .get("flow"));
  }

  @Test void printedNaIsNull() throws IOException {
    String text = excerpt().replace("Grains and feeds 3/ 38.110 38.499 40.553 42.949 43.3         42.0",
        "Grains and feeds 3/ 38.110 38.499 40.553 42.949 NA         42.0");
    List<Map<String, Object>> rows = ErsAgTradeOutlookParser.parse(text, "2026-11-24", "AES-138");
    assertNull(find(rows, 3, "Grains and feeds", "value", 2027, "August").get("value"));
  }

  @Test void rowWithWrongValueCountFails() throws IOException {
    String text = excerpt().replace("Wheat 4/ 6.449 5.812 6.132 5.526 6.3         6.1",
        "Wheat 4/ 6.449 5.812 6.132 5.526 6.3");
    IOException e = assertThrows(IOException.class,
        () -> ErsAgTradeOutlookParser.parse(text, "2026-11-24", "AES-138"));
    assertTrue(e.getMessage().contains("Wheat"), e.getMessage());
  }

  @Test void missingTableFails() throws IOException {
    String text = excerpt().replace("Table 6–", "Tabell 6–");
    assertThrows(IOException.class,
        () -> ErsAgTradeOutlookParser.parse(text, "2026-11-24", "AES-138"));
  }

  @Test void findsPdfLinkWithVersionQuery() throws IOException {
    String html = "<a href=\"/media/1/other.pdf\">x</a>"
        + "<a class=\"usa-link\" href=\"/media/30437/aes-138.pdf?v=37991\" target=\"_blank\">d</a>";
    assertEquals("https://www.ers.usda.gov/media/30437/aes-138.pdf",
        ErsAgTradeOutlookIndex.pdfUrl(new ErsAgTradeOutlookIndex.Report("115690", "AES-138"),
            html));
  }

  @Test void missingPdfLinkFails() {
    assertThrows(IOException.class, () -> ErsAgTradeOutlookIndex.pdfUrl(
        new ErsAgTradeOutlookIndex.Report("1", "AES-138"), "<a href=\"/media/1/x.pdf\">x</a>"));
  }
}
