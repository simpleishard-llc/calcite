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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class PmsaDwellTimesTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static String post(String title, String published, String bodyText) {
    long ms = LocalDate.parse(published).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    return "{\"title\":\"" + title + "\",\"publishOn\":" + ms
        + ",\"fullUrl\":\"/maritime-insights-blog/x\",\"body\":\"<p>" + bodyText + "</p>\"}";
  }

  private static JsonNode run(String... posts) throws Exception {
    String json = "{\"items\":[" + String.join(",", posts) + "]}";
    return MAPPER.readTree(new PmsaDwellTimesTransformer().transform(json, null));
  }

  // Sentences below are taken from the PMSA posts for the stated months.
  private static final String MARCH_2026 = "April 20, 2026 Download PDF Contact: N V | (562) 241-0433 "
      + "Container dwell times continued to reflect strong operational performance in March 2026, "
      + "with fluid gate operations and improved rail metrics. Cargo throughput was steady at "
      + "1.53 million TEUs in March 2026 compared to 1.59 million TEUs in February 2026. "
      + "Cargo destined for local delivery via truck averaged 2.61 days at marine terminals in "
      + "March 2026, essentially unchanged from February 2026's 2.55 days. "
      + "Rail-destined containers showed meaningful improvement, averaging 4.41 days in March "
      + "2026, down from 5.10 days in February.";

  private static final String SEPT_2026 = "Contact: x "
      + "Local truck dwell in September 2026 at 3.18 days was up from August's 2.95 days while "
      + "rail dwell at 7.<span>19</span> days rose from August's 6.75 days.";

  @Test void readsOwnMonthFiguresNotTheComparisonMonths() throws Exception {
    JsonNode rows = run(post("San Pedro Bay Ports Container Dwell Times for March 2026",
        "2026-04-20", MARCH_2026));
    assertEquals(2, rows.size());
    assertEquals("2026-03-01", rows.get(0).get("report_date").asText());
    assertEquals("truck", rows.get(0).get("mode").asText());
    assertEquals(2.61, rows.get(0).get("dwell_days").asDouble(), 1e-9);
    assertEquals("rail", rows.get(1).get("mode").asText());
    assertEquals(4.41, rows.get(1).get("dwell_days").asDouble(), 1e-9);
    assertEquals("port_container_dwell", rows.get(0).get("type").asText());
  }

  @Test void rejoinsADecimalSplitAcrossElements() throws Exception {
    JsonNode rows = run(post("San Pedro Bay Ports Container Dwell Times for September 2026",
        "2026-10-15", SEPT_2026));
    assertEquals(3.18, rows.get(0).get("dwell_days").asDouble(), 1e-9);
    assertEquals(7.19, rows.get(1).get("dwell_days").asDouble(), 1e-9);
  }

  @Test void titleWithoutAMonthStillUsesPublishMonth() throws Exception {
    JsonNode rows = run(post("San Pedro Bay Ports Steady Truck Dwell &amp; Decreased rail dwell",
        "2023-11-20", "Contact: x Truck dwell averaged 3.21 days. Rail dwell averaged 5.14 days."));
    assertEquals("2023-10-01", rows.get(0).get("report_date").asText());
  }

  @Test void aModeWithNoStatedFigureHasNoRow() throws Exception {
    JsonNode rows = run(post("San Pedro Bay Ports Container Dwell Times for May 2025", "2025-06-12",
        "Contact: x Rail-destined cargo remained on track, dwelling an average of 4.70 days at "
            + "terminal facilities. Truck-bound cargo continued to average just under 3 days."));
    assertEquals(1, rows.size());
    assertEquals("rail", rows.get(0).get("mode").asText());
  }

  @Test void postsBeforeTheComparableRegimeAreNotRead() throws Exception {
    JsonNode rows = run(post("Dwell Time in December", "2022-01-10", "no figures here"));
    assertEquals(0, rows.size());
  }

  @Test void aPostInScopeWithNoFigureFails() {
    RuntimeException e = assertThrows(RuntimeException.class, () -> run(
        post("San Pedro Bay Ports Container Dwell Times for April 2026", "2026-05-19",
            "Contact: x Dwell was stable.")));
    assertTrue(e.getMessage().contains("no truck or rail dwell figure"), e.getMessage());
  }

  @Test void aTitleMonthThatDisagreesWithPublishMonthFails() {
    RuntimeException e = assertThrows(RuntimeException.class, () -> run(
        post("San Pedro Bay Ports Container Dwell Times for June 2026", "2026-05-19",
            "Contact: x Truck dwell averaged 2.89 days.")));
    assertTrue(e.getMessage().contains("report month"), e.getMessage());
  }
}
