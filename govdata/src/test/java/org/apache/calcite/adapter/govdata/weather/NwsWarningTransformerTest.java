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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link NwsWarningTransformer}, on lines taken from the archive's CSV export. */
@Tag("unit")
class NwsWarningTransformerTest {

  private static final String HEADER = "wfo,utc_issue,utc_expire,utc_prodissue,utc_init_expire,"
      + "phenomena,gtype,significance,eventid,status,ugc,area2d,utc_updated,hvtec_nwsli,"
      + "hvtec_severity,hvtec_cause,hvtec_record,is_emergency,utc_polygon_begin,utc_polygon_end,"
      + "windtag,hailtag,tornadotag,damagetag,product_id,fcster,vtec_year\n";

  private static String line(String wfo, String issue, String expire, String phenomena,
      String gtype, int eventId, String ugc, String area, String tags, String forecaster) {
    return wfo + ',' + issue + ',' + expire + ',' + issue + ",202112110330," + phenomena + ','
        + gtype + ",W," + eventId + ",NEW," + ugc + ',' + area + ',' + issue
        + ",,,,,False,,," + tags + ",P-" + wfo + ',' + forecaster + ",2021\n";
  }

  private static JsonNode transform(String csv) throws Exception {
    RequestContext context = RequestContext.builder()
        .url("https://mesonet.agron.iastate.edu/cgi-bin/request/gis/watchwarn.py")
        .dimensionValues(Collections.singletonMap("year", "2021"))
        .build();
    return new ObjectMapper().readTree(new NwsWarningTransformer().transform(csv, context));
  }

  @Test void collapsesCountyAndPolygonRowsIntoOneWarning() throws Exception {
    JsonNode rows =
        transform(HEADER
        + line("PAH", "2021-12-11 02:29", "2021-12-11 03:30", "TO", "C", 34, "KYC105", "500.0",
            ",,,", "PS")
        + line("PAH", "2021-12-11 02:29", "2021-12-11 03:01", "TO", "C", 34, "MOC133", "700.0",
            ",,,", "PS")
        + line("PAH", "2021-12-11 02:29", "2021-12-11 03:30", "TO", "P", 34, "", "906.9",
            ",1.0,OBSERVED,CONSIDERABLE", "\"REMEMBER, FLOODING\""));

    assertEquals(1, rows.size());
    JsonNode row = rows.get(0);
    assertEquals(34, row.get("event_id").asInt());
    assertEquals("2021-12-11 02:29", row.get("issue_utc").asText());
    assertEquals("2021-12-11 03:30", row.get("expire_utc").asText());
    assertEquals("2021-12-11", row.get("issue_date_utc").asText());
    assertEquals("2021-12-10", row.get("convective_date").asText());
    assertEquals("2021-12-10", row.get("issue_date_central").asText());
    assertEquals("KY,MO", row.get("states").asText());
    assertEquals("KYC105,MOC133", row.get("ugc_codes").asText());
    assertEquals(2, row.get("ugc_count").asInt());
    assertTrue(row.get("is_storm_based").asBoolean());
    assertEquals(906.9, row.get("polygon_area_sqkm").asDouble(), 0.001);
    assertEquals("OBSERVED", row.get("tornado_tag").asText());
    assertEquals("CONSIDERABLE", row.get("damage_tag").asText());
    assertTrue(row.get("wind_tag_mph").isNull());
  }

  @Test void reusedEventNumberIsTwoWarnings() throws Exception {
    JsonNode rows =
        transform(HEADER
        + line("LIX", "2021-03-29 21:01", "2021-03-30 01:00", "FF", "C", 1, "LAC033", "1.0",
            ",,,", "")
        + line("LIX", "2021-02-19 07:15", "2021-02-19 08:34", "FF", "C", 1, "LAC089", "1.0",
            ",,,", ""));

    assertEquals(2, rows.size());
    assertEquals("2021-02-19 07:15", rows.get(0).get("issue_utc").asText());
    assertEquals("LAC033", rows.get(1).get("ugc_codes").asText());
  }

  @Test void countyAddedWhileActiveStaysOneWarning() throws Exception {
    JsonNode rows =
        transform(HEADER
        + line("EWX", "2021-05-01 23:16", "2021-05-02 02:15", "FF", "C", 1, "TXC053", "1.0",
            ",,,", "")
        + line("EWX", "2021-05-02 01:50", "2021-05-02 04:15", "FF", "C", 1, "TXC299", "1.0",
            ",,,", ""));

    assertEquals(1, rows.size());
    assertEquals("2021-05-02 04:15", rows.get(0).get("expire_utc").asText());
    assertEquals(2, rows.get(0).get("ugc_count").asInt());
  }

  @Test void carriageReturnsInsideAFieldDoNotSplitTheRecord() throws Exception {
    JsonNode rows =
        transform(HEADER
        + line("ILX", "2021-06-14 22:35", "2021-06-14 23:15", "SV", "C", 90, "ILC101", "1.0",
            ",,,", "\"000\rWUUS53 KILX 142235\rS\"")
        + line("ILX", "2021-06-14 22:40", "2021-06-14 23:15", "SV", "C", 91, "ILC033", "1.0",
            ",,,", "AB").replace("\n", "\r\n"));

    assertEquals(2, rows.size());
    // 22:35 UTC in June is 17:35 Central daylight time.
    assertEquals("2021-06-14", rows.get(0).get("issue_date_central").asText());
    assertEquals("ILC101", rows.get(0).get("ugc_codes").asText());
  }

  @Test void truncatedCharlestonOfficeCodeJoinsItsWarning() throws Exception {
    String county =
        line("HS ", "2021-08-23 19:50", "2021-08-23 20:15", "TO", "C", 18, "SCC019", "1.0",
            ",,,", "").replace("P-HS ", "202108231950-KCHS-WFUS52-TORCHS");
    JsonNode rows =
        transform(HEADER + county
        + line("CHS", "2021-08-23 19:50", "2021-08-23 20:15", "TO", "P", 18, "", "176.2",
            ",,,", ""));

    assertEquals(1, rows.size());
    assertEquals("CHS", rows.get(0).get("wfo").asText());
    assertEquals("SCC019", rows.get(0).get("ugc_codes").asText());
  }

  @Test void headerOnlyResponseHasNoRows() throws Exception {
    assertEquals(0, transform(HEADER).size());
  }

  @Test void errorPageAndShortLineFail() {
    assertThrows(RuntimeException.class, () -> transform("<html>Service unavailable</html>"));
    assertThrows(RuntimeException.class, () -> transform(HEADER + "PAH,2021-12-11 02:29\n"));
  }
}
