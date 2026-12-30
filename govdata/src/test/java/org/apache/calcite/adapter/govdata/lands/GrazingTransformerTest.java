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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the federal grazing allotment transformers. */
@Tag("unit")
class GrazingTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String SHAPE =
      ",\"geometry\":{\"rings\":[[[-110,43],[-110,44],[-109,44],[-110,43]]]}";

  private static String allotment(String cn, String status, String acres, String geometry) {
    return "{\"attributes\":{\"allot_cn\":\"" + cn + "\",\"allot_status\":\"" + status
        + "\",\"admin_org_id\":\"040307\",\"cattle\":\"YES\",\"sheep\":\"NO\","
        + "\"nepa_dec_approved_fy\":0,\"amp_approved_fy\":2007,\"allot_total_acres\":100,"
        + "\"gis_acres\":" + acres + "}" + geometry + "}";
  }

  private static List<Map<String, Object>> run(AbstractGrazingTransformer transformer,
      String... features) throws IOException {
    List<Map<String, Object>> mapped = new ArrayList<Map<String, Object>>();
    for (String feature : features) {
      mapped.add(transformer.mapFeature(MAPPER.readTree(feature)));
    }
    Iterator<Map<String, Object>> it =
        transformer.collapseRepeats(mapped.iterator(), "2026-12-03");
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      out.add(it.next());
    }
    return out;
  }

  @Test void mapsAllotmentAttributes() throws IOException {
    Map<String, Object> row = run(new FsGrazingAllotmentTransformer(),
        allotment("1.1", "VACANT", "99.5", SHAPE)).get(0);
    assertEquals("04", row.get("region_code"));
    assertEquals("03", row.get("forest_code"));
    assertEquals(Boolean.TRUE, row.get("cattle"));
    assertEquals(Boolean.FALSE, row.get("sheep"));
    assertNull(row.get("nepa_decision_fy"));
    assertEquals(Integer.valueOf(2007), row.get("amp_approved_fy"));
    assertNotNull(row.get("geometry_wkt"));
    assertEquals("2026-12-03", row.get("as_of_date"));
  }

  @Test void collapsesRepeatedRecordKeepingTheShape() throws IOException {
    List<Map<String, Object>> rows = run(new FsGrazingAllotmentTransformer(),
        allotment("1.1", "ACTIVE", "null", ""),
        allotment("1.1", "ACTIVE", "99.5", SHAPE),
        allotment("2.2", "ACTIVE", "null", ""));
    assertEquals(2, rows.size());
    assertEquals(Double.valueOf(99.5), rows.get(0).get("gis_acres"));
    assertNotNull(rows.get(0).get("geometry_wkt"));
  }

  @Test void rejectsRepeatsThatDisagree() {
    assertThrows(IllegalStateException.class, () -> run(new FsGrazingAllotmentTransformer(),
        allotment("1.1", "ACTIVE", "null", ""),
        allotment("1.1", "VACANT", "99.5", SHAPE)));
    assertThrows(IllegalStateException.class, () -> run(new FsGrazingAllotmentTransformer(),
        allotment("1.1", "ACTIVE", "1.0", SHAPE),
        allotment("1.1", "ACTIVE", "2.0", SHAPE)));
  }

  @Test void collapsesRepeatedPermitLine() throws IOException {
    String line = "{\"attributes\":{\"allot_cn\":\"1.1\",\"permit_cn\":\"7\",\"line_nbr\":1,"
        + "\"aum\":772.0,\"issue_date\":1702425600000}}";
    List<Map<String, Object>> rows = run(new FsGrazingPermitLineTransformer(), line, line,
        line.replace("\"line_nbr\":1", "\"line_nbr\":2"));
    assertEquals(2, rows.size());
    assertEquals("2023-12-13", rows.get(0).get("issue_date"));
  }

  @Test void keepsPermitLineOfEachManagingUnit() throws IOException {
    String line = "{\"attributes\":{\"allot_cn\":\"1.1\",\"permit_cn\":\"7\",\"line_nbr\":1,"
        + "\"forest_name\":\"BIGHORN NATIONAL FOREST\",\"managing_org_id\":\"020201\"}}";
    String other = line.replace("BIGHORN NATIONAL FOREST", "R10, ALASKA REGION")
        .replace("020201", "10");
    List<Map<String, Object>> rows = run(new FsGrazingPermitLineTransformer(), line, line, other);
    assertEquals(2, rows.size());
    assertEquals("020201", rows.get(0).get("managing_org_id"));
    assertEquals("10", rows.get(1).get("managing_org_id"));
  }

  @Test void keepsEveryBlmPolygon() throws IOException {
    String polygon = "{\"attributes\":{\"GlobalID\":\"{A}\",\"ST_ALLOT\":\"AZ00000\","
        + "\"LAST_EDITED_EPOCH_TIME\":1790008897762}" + SHAPE + "}";
    List<Map<String, Object>> rows =
        run(new BlmGrazingAllotmentTransformer(), polygon, polygon.replace("{A}", "{B}"));
    assertEquals(2, rows.size());
    assertNotNull(rows.get(1).get("last_edited_date"));
  }
}
