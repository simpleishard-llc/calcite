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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link CrsFederalLandAcreageTransformer} against markup shaped like the congress.gov
 * HTML of CRS R42346, and (integration) against the live report.
 */
class CrsFederalLandAcreageTransformerTest {

  private static final String URL =
      "https://www.congress.gov/crs_external_products/R/HTML/R42346.html";

  private static final String[] LABELS = {
      "Alabama", "Alaska", "Arizona", "Arkansas", "California", "Colorado", "Connecticut",
      "Delaware", "DC", "Florida", "Georgia", "Hawaii", "Idaho", "Illinois", "Indiana", "Iowa",
      "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland", "Massachusetts", "Michigan",
      "Minnesota", "Mississippi", "Missouri", "Montana", "Nebraska", "Nevada", "New Hampshire",
      "New Jersey", "New Mexico", "New York", "North Carolina", "North Dakota", "Ohio",
      "Oklahoma", "Oregon", "Pennsylvania", "Rhode Island", "South Carolina", "South Dakota",
      "Tennessee", "Texas", "Utah", "Vermont", "Virginia", "Washington", "West Virginia",
      "Wisconsin", "Wyoming"};

  private static String cells(String... values) {
    StringBuilder b = new StringBuilder("<tr>");
    for (String v : values) {
      b.append("<td><p class=\"TableText\">").append(v).append("</p></td>");
    }
    return b.append("</tr>").toString();
  }

  private static String captioned(String caption, String rows) {
    return "<div><p class=\"TableTitle\"><a name=\"x\"></a>" + caption + "</p></div>"
        + "<table class=\"ReportTable\">" + rows + "</table>";
  }

  /**
   * Builds a report where every state has agency values 1,000 / 2 / 3 / 4 / 5 (federal 1,014)
   * and total area 10,000; {@code usBlm} overrides the published national BLM total.
   */
  private static String report(long usBlm) {
    StringBuilder totals = new StringBuilder(
        cells("", "Total Federal<br/>Acreage", "Total Acreage<br/>in State",
            "Federal Acreage's<br/>% of State"));
    StringBuilder agencies = new StringBuilder(
        cells("State", "Bureau of Land Management", "U.S. Forest Service",
            "U.S. Fish and Wildlife Service", "National Park Service",
            "Department of Defense"));
    for (String label : LABELS) {
      String shown = "Hawaii".equals(label) ? "Hawaii<a><sup><span>a</span></sup></a>" : label;
      totals.append(cells(shown, "1,014", "10,000", "10.1%"));
      agencies.append(cells(shown, "1,000", "2", "3", "4", "5"));
    }
    int n = LABELS.length;
    totals.append(cells("U.S. Total", String.valueOf(1014 * n), String.valueOf(10000 * n), "10%"));
    // One acre of publisher rounding on the NPS total, as in the 2024 edition.
    agencies.append(
        cells("U.S. Total", String.valueOf(usBlm), String.valueOf(2 * n),
            String.valueOf(3 * n), String.valueOf(4 * n + 1), String.valueOf(5 * n)));
    agencies.append(cells("Territories<sup>b</sup>", "0", "1", "1", "1", "1"));
    return "<div class=\"CoverDate\">Updated September 14, 2026 (R42346)</div>"
        + "<ul><li>Table 2. Federal Acreage in Each State, by Agency, 2024</li></ul>"
        + captioned("Table 1. Total Federal Land in the United States<br/>Administered by Five "
            + "Agencies, by State, 2024", totals.toString())
        + captioned("Table 2. Federal Acreage in Each State, by Agency, 2024",
            agencies.toString());
  }

  private static JsonNode transform(String html) throws Exception {
    String json = new CrsFederalLandAcreageTransformer()
        .transform(html, RequestContext.builder().url(URL).build());
    return new ObjectMapper().readTree(json);
  }

  @Tag("unit")
  @Test void oneRowPerStateAndDcWithBothTablesJoined() throws Exception {
    JsonNode rows = transform(report(1000L * LABELS.length));

    assertEquals(51, rows.size());
    JsonNode hawaii = rows.get(11);
    assertEquals("Hawaii", hawaii.get("state_name").asText());
    assertEquals("15", hawaii.get("state_fips").asText());
    assertEquals(2024, hawaii.get("fiscal_year").asInt());
    assertEquals(1000L, hawaii.get("blm_acres").asLong());
    assertEquals(5L, hawaii.get("dod_acres").asLong());
    assertEquals(1014L, hawaii.get("federal_acres").asLong());
    assertEquals(10000L, hawaii.get("state_total_acres").asLong());
    assertEquals("2026-09-14", hawaii.get("report_date").asText());
    assertEquals("District of Columbia", rows.get(8).get("state_name").asText());
  }

  @Tag("unit")
  @Test void publishedTotalThatDoesNotReconcileFails() {
    IllegalStateException e =
        assertThrows(IllegalStateException.class,
            () -> transform(report(1000L * LABELS.length + 100)));
    assertTrue(e.getMessage().contains("blm_acres"), e.getMessage());
  }

  @Tag("unit")
  @Test void nonReportPageFails() {
    assertThrows(IllegalStateException.class,
        () -> transform("<html><body>Just a moment...</body></html>"));
  }

  @Tag("integration")
  @Test void liveReportMatchesPublishedNationalTotal() throws Exception {
    HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    HttpRequest request = HttpRequest.newBuilder().uri(URI.create(URL))
        .timeout(Duration.ofSeconds(60)).GET().build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    assertEquals(200, response.statusCode());

    JsonNode rows = transform(response.body());

    assertEquals(51, rows.size());
    long federal = 0;
    for (JsonNode row : rows) {
      federal += row.get("federal_acres").asLong();
    }
    assertTrue(federal > 580_000_000L && federal < 660_000_000L, "federal acres " + federal);
  }
}
