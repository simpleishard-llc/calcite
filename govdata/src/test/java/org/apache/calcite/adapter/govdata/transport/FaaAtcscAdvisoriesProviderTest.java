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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link FaaAtcscAdvisoriesProvider}. */
@Tag("unit")
class FaaAtcscAdvisoriesProviderTest {

  private static final String EMPTY = "<html><head><title>Advisories</title></head><body>"
      + "NO ADVISORIES MATCH YOUR SELECTION</body></html>";

  private final Map<String, byte[]> cache = new HashMap<String, byte[]>();
  private final List<String> requests = new ArrayList<String>();

  private final RawCache rawCache = new RawCache() {
    @Override public InputStream openStream(String url) {
      throw new UnsupportedOperationException();
    }

    @Override public InputStream openStream(String key, ContentSupplier onMiss)
        throws IOException {
      byte[] hit = cache.get(key);
      if (hit == null) {
        try (InputStream in = onMiss.open()) {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          int b;
          while ((b = in.read()) != -1) {
            out.write(b);
          }
          hit = out.toByteArray();
        }
        cache.put(key, hit);
      }
      return new ByteArrayInputStream(hit);
    }

    @Override public boolean isEnabled() {
      return true;
    }
  };

  private static LocalDate dateOf(String url) {
    return LocalDate.parse(url.substring(url.indexOf("date=") + 5));
  }

  private static String page(LocalDate day) {
    String d = day.format(DateTimeFormatter.ofPattern("MM/dd/yy", Locale.US));
    return "<html><head><title>Advisories</title></head><body><table><tr>"
        + "<td><a href=\"adv_otherdis?x=1\">001</a></td><td>DCC</td><td>" + d + "</td>"
        + "<td>NATIONWIDE GROUND STOP</td><td>" + d + " 12:00</td></tr></table></body></html>";
  }

  private Iterator<Map<String, Object>> run(FaaAtcscAdvisoriesProvider.PageFetcher fetcher,
      LocalDate today) throws IOException {
    return run(fetcher, today, 2015);
  }

  private Iterator<Map<String, Object>> run(FaaAtcscAdvisoriesProvider.PageFetcher fetcher,
      LocalDate today, int year) throws IOException {
    Map<String, Object> source = new HashMap<String, Object>();
    source.put("type", "http");
    source.put("url", "http://faa.test/adv_list?date={year}-01-01");
    Map<String, Object> materialize = new HashMap<String, Object>();
    materialize.put("format", "iceberg");
    Map<String, Object> output = new HashMap<String, Object>();
    output.put("pattern", "type=faa_atcscc_advisories/year=*/");
    materialize.put("output", output);
    Map<String, Object> table = new HashMap<String, Object>();
    table.put("name", "faa_atcscc_advisories");
    table.put("source", source);
    table.put("materialize", materialize);
    EtlPipelineConfig config = EtlPipelineConfig.fromMap(table);
    Map<String, String> variables = new HashMap<String, String>();
    variables.put("year", String.valueOf(year));
    return new FaaAtcscAdvisoriesProvider(url -> {
      requests.add(url);
      return fetcher.fetch(url);
    }, today, 0L).fetch(config, variables, rawCache);
  }

  private static int count(Iterator<Map<String, Object>> rows) {
    int n = 0;
    for (; rows.hasNext(); rows.next()) {
      n++;
    }
    return n;
  }

  @Test void emptyAnswerIsRepeatedUntilRowsArrive() throws IOException {
    final Map<String, Integer> seen = new HashMap<String, Integer>();
    int rows = count(
        run(url -> seen.merge(url, 1, Integer::sum) < 3 ? EMPTY : page(dateOf(url)),
            LocalDate.of(2015, 1, 5)));
    assertEquals(5, rows);
    assertEquals(15, requests.size());
    // yesterday and today are still open to change and are not cached
    assertEquals(3, cache.size());
  }

  @Test void unconfirmedDayFailsTheYearAndKeepsTheOtherDays() throws IOException {
    final LocalDate bad = LocalDate.of(2015, 1, 2);
    IOException e = assertThrows(IOException.class,
        () -> run(url -> dateOf(url).equals(bad) ? EMPTY : page(dateOf(url)),
            LocalDate.of(2016, 6, 1)));
    assertTrue(e.getMessage().contains("[2015-01-02]"), e.getMessage());
    assertEquals(364, cache.size());

    requests.clear();
    assertEquals(365, count(run(url -> page(dateOf(url)), LocalDate.of(2016, 6, 1))));
    assertEquals(1, requests.size());
  }

  @Test void daysFaaDoesNotServeDoNotHoldBackTheYear() throws IOException {
    int rows = count(
        run(url -> FaaAtcscAdvisoriesProvider.UNSERVED_DAYS.contains(dateOf(url))
            ? EMPTY : page(dateOf(url)), LocalDate.of(2026, 6, 1), 2025));
    assertEquals(363, rows);
    assertEquals(363, cache.size());
  }

  @Test void stopsWhenTheSourceStopsAnswering() {
    assertThrows(IOException.class, () -> run(url -> EMPTY, LocalDate.of(2016, 6, 1)));
    assertEquals(FaaAtcscAdvisoriesProvider.MAX_ATTEMPTS
        * FaaAtcscAdvisoriesProvider.MAX_UNCONFIRMED_DAYS, requests.size());
    assertTrue(cache.isEmpty());
  }

  @Test void openDayWithoutAdvisoriesContributesNoRows() throws IOException {
    final LocalDate today = LocalDate.of(2015, 1, 3);
    assertEquals(2,
        count(run(url -> dateOf(url).equals(today) ? EMPTY : page(dateOf(url)), today)));
  }

  @Test void newYearWithNothingListedYetHasNoRows() throws IOException {
    assertEquals(0, count(run(url -> EMPTY, LocalDate.of(2015, 1, 1))));
    assertTrue(cache.isEmpty());
  }

  @Test void pageThatIsNotAListIsAnError() {
    assertThrows(IllegalStateException.class,
        () -> run(url -> "<html><body>maintenance</body></html>", LocalDate.of(2015, 1, 3)));
  }
}
