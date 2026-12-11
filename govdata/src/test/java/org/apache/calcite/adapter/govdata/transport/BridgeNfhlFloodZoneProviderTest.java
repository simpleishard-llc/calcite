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
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link BridgeNfhlFloodZoneProvider}. */
@Tag("unit")
class BridgeNfhlFloodZoneProviderTest {

  private final Map<String, byte[]> cache = new ConcurrentHashMap<String, byte[]>();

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

  private static final String BRIDGES = "{\"features\":["
      + "{\"attributes\":{\"STRUCTURE_NUMBER_008\":\"A\",\"LATDD\":30.0,\"LONGDD\":-90.0}},"
      + "{\"attributes\":{\"STRUCTURE_NUMBER_008\":\"B\",\"LATDD\":31.0,\"LONGDD\":-91.0}},"
      + "{\"attributes\":{\"STRUCTURE_NUMBER_008\":\"C\",\"LATDD\":null,\"LONGDD\":null}}]}";

  private static String zone(String zone, String sfha, double bfe) {
    return "{\"features\":[{\"attributes\":{\"FLD_ZONE\":\"" + zone + "\",\"ZONE_SUBTY\":null,"
        + "\"SFHA_TF\":\"" + sfha + "\",\"STATIC_BFE\":" + bfe + ",\"DFIRM_ID\":\"22071C\"}}]}";
  }

  private Map<String, Map<String, Object>> run(BridgeNfhlFloodZoneProvider.Fetcher fetcher)
      throws IOException {
    Map<String, Object> source = new HashMap<String, Object>();
    source.put("type", "http");
    source.put("url", "http://fema.test/query");
    Map<String, Object> materialize = new HashMap<String, Object>();
    materialize.put("format", "iceberg");
    Map<String, Object> output = new HashMap<String, Object>();
    output.put("pattern", "type=bridge_flood_zones/state_code=*/");
    materialize.put("output", output);
    Map<String, Object> table = new HashMap<String, Object>();
    table.put("name", "bridge_flood_zones");
    table.put("source", source);
    table.put("materialize", materialize);
    Map<String, String> variables = new HashMap<String, String>();
    variables.put("state_code", "22");
    Iterator<Map<String, Object>> rows = new BridgeNfhlFloodZoneProvider(fetcher, 0L)
        .fetch(EtlPipelineConfig.fromMap(table), variables, rawCache);
    Map<String, Map<String, Object>> out = new HashMap<String, Map<String, Object>>();
    while (rows.hasNext()) {
      Map<String, Object> r = rows.next();
      out.put((String) r.get("structure_number"), r);
    }
    return out;
  }

  @Test void classifiesSfhaMappedAndUnmappedBridges() throws IOException {
    Map<String, Map<String, Object>> rows = run(url -> {
      if (url.contains("FeatureServer")) {
        return BRIDGES;
      }
      if (url.contains("geometry=-90.000000,30.000000")) {
        return zone("AE", "T", 12.0);
      }
      return "{\"features\":[]}";
    });
    assertEquals(3, rows.size());
    assertEquals("AE", rows.get("A").get("flood_zone"));
    assertEquals(Boolean.TRUE, rows.get("A").get("in_sfha"));
    assertEquals(Double.valueOf(12.0), rows.get("A").get("static_bfe_ft"));
    assertNull(rows.get("B").get("flood_zone"));
    assertNull(rows.get("B").get("in_sfha"));
    assertNull(rows.get("C").get("in_sfha"));
  }

  @Test void noBaseFloodElevationMarkerIsNull() throws IOException {
    Map<String, Map<String, Object>> rows = run(url ->
        url.contains("FeatureServer") ? BRIDGES : zone("X", "F", -9999.0));
    assertEquals(Boolean.FALSE, rows.get("A").get("in_sfha"));
    assertNull(rows.get("A").get("static_bfe_ft"));
  }

  @Test void arcgisErrorFailsTheBatch() {
    IOException e = assertThrows(IOException.class, () -> run(url ->
        url.contains("FeatureServer") ? BRIDGES : "{\"error\":{\"code\":400}}"));
    assertTrue(e.getMessage().contains("ArcGIS error"));
  }

  @Test void overlappingPolygonsPreferSfha() throws Exception {
    com.fasterxml.jackson.databind.JsonNode f = new com.fasterxml.jackson.databind.ObjectMapper()
        .readTree("{\"features\":[{\"attributes\":{\"SFHA_TF\":\"F\",\"FLD_ZONE\":\"X\"}},"
            + "{\"attributes\":{\"SFHA_TF\":\"T\",\"FLD_ZONE\":\"AE\"}}]}").get("features");
    assertEquals("AE", BridgeNfhlFloodZoneProvider.pick(f).get("attributes").get("FLD_ZONE")
        .asText());
  }
}
