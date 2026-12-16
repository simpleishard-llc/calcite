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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link UsitcTariffsTransformer} against Census-shaped answers. */
@Tag("unit")
class UsitcTariffsTransformerTest {

  private static final String LINES_HEADER =
      "[\"I_COMMODITY\",\"CON_VAL_YR\",\"CAL_DUT_YR\",\"time\",\"I_COMMODITY\"]";

  private static String totals(String... rows) {
    return "[[\"CTY_CODE\",\"CTY_NAME\",\"CON_VAL_YR\",\"CAL_DUT_YR\"]," + String.join(",", rows)
        + "]";
  }

  private static String total(String code, String name, long value, long duty) {
    return "[\"" + code + "\",\"" + name + "\",\"" + value + "\",\"" + duty + "\"]";
  }

  private static String line(String hts10, long value, long duty) {
    return "[\"" + hts10 + "\",\"" + value + "\",\"" + duty + "\",\"2025-12\",\"" + hts10 + "\"]";
  }

  private static String lines(String... rows) {
    return "[" + LINES_HEADER + "," + String.join(",", rows) + "]";
  }

  /** Answers the totals request and each country's request from strings; null is HTTP 204. */
  private static final class Canned extends UsitcTariffsTransformer {
    private final String totals;
    private final Map<String, String> byCountry;
    private final List<String> requested = new ArrayList<String>();

    Canned(String totals, Map<String, String> byCountry) {
      this.totals = totals;
      this.byCountry = byCountry;
    }

    @Override InputStream open(String url) {
      requested.add(url);
      int at = url.indexOf("&CTY_CODE=");
      String body = at < 0 ? totals : byCountry.get(url.substring(at + "&CTY_CODE=".length()));
      return body == null ? null
          : new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
    }
  }

  private static Iterator<Map<String, Object>> run(UsitcTariffsTransformer transformer)
      throws IOException {
    return transformer.fetchAndTransform(RequestContext.builder()
        .url("https://example.invalid/hs?time=2025-12&key=secret")
        .dimensionValues(Collections.singletonMap("effective_year", "2025"))
        .build());
  }

  @Test void sumsHs10LinesToHts8UnderTheDataWebCountryName() throws IOException {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 300, 30),
            total("5800", "KOREA, SOUTH", 300, 30),
            total("1610", "ST PIERRE AND MIQUELON", 0, 0)),
        Collections.singletonMap("5800",
            lines(line("0101210010", 100, 10), line("0101210020", 200, 20),
                line("0101290090", 0, 0))));

    Iterator<Map<String, Object>> rows = run(transformer);

    Map<String, Object> row = rows.next();
    assertEquals("01012100", row.get("hts8"));
    assertEquals("010121", row.get("hs6"));
    assertEquals("South Korea", row.get("country_name"));
    assertEquals(300d, row.get("customs_value_usd"));
    assertEquals(30d, row.get("calculated_duties_usd"));
    assertEquals(0.1d, row.get("ave_duty_rate"));
    assertTrue(!rows.hasNext(), "a line with neither value nor duty is omitted");
    assertEquals(2, transformer.requested.size(), "a country without trade is not requested");
  }

  @Test void dutyWithoutValueHasNoRate() throws IOException {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 0, 5), total("5700", "CHINA", 0, 5)),
        Collections.singletonMap("5700", lines(line("0101210010", 0, 5))));

    assertNull(run(transformer).next().get("ave_duty_rate"));
  }

  @Test void failsWhenACountrysLinesDoNotAddUpToItsTotal() {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 300, 30), total("5700", "CHINA", 300, 30)),
        Collections.singletonMap("5700", lines(line("0101210010", 100, 10))));

    IOException e = assertThrows(IOException.class, () -> run(transformer));
    assertTrue(e.getMessage().contains("China adds up to value 100"), e.getMessage());
  }

  @Test void failsWhenACountrysLinesAreNotAnswered() {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 300, 30), total("5700", "CHINA", 300, 30)),
        Collections.<String, String>emptyMap());

    assertThrows(IOException.class, () -> run(transformer));
  }

  @Test void failsWhenCountryTotalsDoNotAddUpToTheAllCountryTotal() {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 301, 30), total("5700", "CHINA", 300, 30)),
        Collections.<String, String>emptyMap());

    IOException e = assertThrows(IOException.class, () -> run(transformer));
    assertTrue(e.getMessage().contains("all countries"), e.getMessage());
  }

  @Test void failsOnACountryCodeWithoutAName() {
    Canned transformer = new Canned(
        totals(total("-", "TOTAL FOR ALL COUNTRIES", 1, 0), total("0000", "NOWHERE", 1, 0)),
        Collections.<String, String>emptyMap());

    IOException e = assertThrows(IOException.class, () -> run(transformer));
    assertTrue(e.getMessage().contains("NOWHERE"), e.getMessage());
  }

  @Test void failsWhenTheYearIsNotPublished() {
    Canned transformer = new Canned(null, Collections.<String, String>emptyMap());

    IOException e = assertThrows(IOException.class, () -> run(transformer));
    assertTrue(e.getMessage().contains("publishes no import data"), e.getMessage());
  }

  @Test void namesEveryCountryTheTableAlreadyHolds() throws IOException {
    Map<String, String> names = UsitcTariffsTransformer.countryNames();
    assertEquals("Netherlands Antilles", names.get("2771"));
    assertEquals("Montserrat", names.get("2485"));
  }
}
