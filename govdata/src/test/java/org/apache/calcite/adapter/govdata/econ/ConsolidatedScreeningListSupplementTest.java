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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class ConsolidatedScreeningListSupplementTest {

  private static final String SUPPLEMENT = "<DIV9><TABLE><TBODY>"
      + row("Pt Megaspeed International B0342, Blok B Eko Galleria, Johor, Malaysia.",
          "91 FR 76149, 11/25/26.")
      + row("Abris, 6 Aptekarskiy Prospeckt, St. Petersburg, Russia.", "77 FR 61256, 10/9/12.")
      + row("Abris-Technology, 6 Aptekarskiy Prospeckt, St. Petersburg, Russia.",
          "80 FR 100, 1/2/15.")
      + row("Builders Company (BC), Kolola Pushta, Kabul.", "77 FR 61256, 10/9/12.")
      + row("Twice Co., 1 Main Street, Hong Kong.", "80 FR 100, 1/2/15.")
      + row("Twice Co., 1 Main Street, Russia.", "77 FR 61256, 10/9/12.")
      + "</TBODY></TABLE></DIV9>";

  private final List<String> requested = new ArrayList<String>();

  private static String row(String entity, String citation) {
    return "<TR><TD> </TD><TD>" + entity + "</TD><TD>x</TD><TD>x</TD><TD>" + citation
        + "</TD></TR>";
  }

  private InputStream open(String url) throws IOException {
    requested.add(url);
    String body;
    if (url.equals(EntityListSupplement.VERSIONS_URL)) {
      body = "{\"meta\":{\"latest_issue_date\":\"2026-12-03\"}}";
    } else if (url.contains("title-15.xml")) {
      body = SUPPLEMENT;
    } else if (url.equals(EntityListSupplement.documentsUrl("2026-11-25"))) {
      body = documents("91 FR 76148", 91, 76148, 76153, "2026-11-23");
    } else if (url.equals(EntityListSupplement.documentsUrl("2012-10-09"))) {
      body = documents("77 FR 61249", 77, 61249, 61260, "2012-10-09");
    } else {
      throw new IOException("unexpected " + url);
    }
    return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
  }

  private static String documents(String citation, int volume, int start, int end,
      String effective) {
    return "{\"count\":1,\"results\":[{\"citation\":\"" + citation + "\",\"volume\":" + volume
        + ",\"start_page\":" + start + ",\"end_page\":" + end + ",\"effective_on\":\"" + effective
        + "\"}]}";
  }

  private static String listing(String source, String name, String street, String date,
      String notice) {
    return "{\"id\":\"1\",\"source\":\"" + source + "\",\"name\":\"" + name + "\",\"start_date\":"
        + (date == null ? "null" : "\"" + date + "\"") + ",\"federal_register_notice\":\""
        + notice + "\",\"addresses\":[{\"address\":\"" + street + "\",\"country\":\"XX\"}]}";
  }

  private JsonNode transform(String... listings) throws IOException {
    String response = "{\"results\":[" + String.join(",", listings) + "]}";
    return new ObjectMapper().readTree(
        new ConsolidatedScreeningListTransformer(this::open, 1).transform(response, null));
  }

  private static final String EL = "Entity List (EL) - Bureau of Industry and Security";

  @Test void blanksAreFilledFromTheDocumentHoldingTheCitedPage() throws IOException {
    JsonNode row =
        transform(listing(EL, "Pt Megaspeed International", "B0342, Blok B Eko Galleria", null, ""))
            .get(0);
    assertEquals("2026-11-23", row.get("start_date").asText());
    assertEquals("91 FR 76148", row.get("federal_register_notice").asText());
  }

  @Test void aPublishedValueIsKept() throws IOException {
    JsonNode row =
        transform(listing(EL, "Abris", "6 Aptekarskiy Prospeckt", null, "77 FR 1 No. 1")).get(0);
    assertEquals("2012-10-09", row.get("start_date").asText());
    assertEquals("77 FR 1 No. 1", row.get("federal_register_notice").asText());
  }

  @Test void aNameEndingInAParenthesisMatches() throws IOException {
    JsonNode row = transform(listing(EL, "Builders Company (BC)", "Kolola Pushta", null, "")).get(0);
    assertEquals("2012-10-09", row.get("start_date").asText());
  }

  @Test void noMatchAmbiguityAndAWrongAddressStayBlank() throws IOException {
    JsonNode rows = transform(
        listing(EL, "Megaspeed", "B0342, Blok B Eko Galleria", null, ""),
        listing(EL, "Abris", "99 Elsewhere Road", null, ""),
        listing(EL, "Twice Co.", "1 Main Street", null, ""),
        listing(EL, "Abris", "", null, ""));
    for (JsonNode row : rows) {
      assertTrue(row.get("start_date").isNull(), row.toString());
      assertTrue(row.get("federal_register_notice").isNull(), row.toString());
    }
  }

  @Test void otherListsAndCompleteRowsFetchNothing() throws IOException {
    transform(listing("Unverified List (UVL) - Bureau of Industry and Security", "Abris",
            "6 Aptekarskiy Prospeckt", null, ""),
        listing(EL, "Abris", "6 Aptekarskiy Prospeckt", "2012-10-09", "77 FR 61249"));
    assertTrue(requested.isEmpty(), requested.toString());
  }

  @Test void aFailedFetchFailsTheRun() {
    ConsolidatedScreeningListTransformer transformer =
        new ConsolidatedScreeningListTransformer(url -> {
          throw new IOException("HTTP 503");
        }, 1);
    String response = "{\"results\":[" + listing(EL, "Abris", "x", null, "") + "]}";
    assertThrows(IllegalStateException.class, () -> transformer.transform(response, null));
  }

  @Test void citationCellsAreReadInDateOrderOrNotAtAll() {
    assertEquals(Arrays.asList("88 FR 12158 2023-02-27", "91 FR 54659 2026-08-24").toString(),
        EntityListSupplement.citations("91 FR 54659, 08/24/26. 88 FR FR 12158, 2/27/23.")
            .toString());
    assertTrue(EntityListSupplement.citations("77 FR 231164/18/12.").isEmpty());
  }
}
