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

import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link BridgeNfhlFloodZoneProvider}. */
@Tag("unit")
class BridgeNfhlFloodZoneProviderTest {

  private final Map<String, byte[]> cache = new ConcurrentHashMap<String, byte[]>();
  private final List<String> asked = new CopyOnWriteArrayList<String>();
  private LocalDate today = LocalDate.of(2026, 3, 1);

  private final RawCache rawCache = new RawCache() {
    @Override public InputStream openStream(String url) {
      throw new UnsupportedOperationException();
    }

    @Override public InputStream openStream(String key, ContentSupplier onMiss) {
      throw new UnsupportedOperationException();
    }

    @Override public InputStream openStored(String key) {
      byte[] hit = cache.get(key);
      return hit == null ? null : new ByteArrayInputStream(hit);
    }

    @Override public void store(String key, byte[] content) {
      cache.put(key, content);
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
    BridgeNfhlFloodZoneProvider.Fetcher recording = url -> {
      asked.add(url);
      return fetcher.fetch(url);
    };
    Iterator<Map<String, Object>> rows =
        new BridgeNfhlFloodZoneProvider(recording, 0L, () -> today)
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

  /** A 0.01-degree square LOMR around bridge A. */
  private static final String REVISED_AROUND_A = "{\"features\":[{\"geometry\":{\"rings\":"
      + "[[[-90.005,29.995],[-89.995,29.995],[-89.995,30.005],[-90.005,29.995]]]}}]}";
  private static final String NO_FEATURES = "{\"features\":[]}";

  /** A source with the given bridge list, point answer and LOMR layer; no FIRM panels. */
  private static BridgeNfhlFloodZoneProvider.Fetcher source(String bridges, String point,
      String lomrs) {
    return url -> {
      if (url.contains("FeatureServer")) {
        return bridges;
      }
      if (url.contains("MapServer/28/")) {
        return point;
      }
      return url.contains("MapServer/1/") ? lomrs : NO_FEATURES;
    };
  }

  private long pointLookups() {
    return asked.stream().filter(u -> u.contains("MapServer/28/")).count();
  }

  @Test void storedAnswersServeARunWithNoRevisions() throws IOException {
    run(source(BRIDGES, zone("AE", "T", 12.0), NO_FEATURES));
    asked.clear();
    today = LocalDate.of(2026, 3, 2);
    Map<String, Map<String, Object>> rows =
        run(source(BRIDGES, zone("X", "F", -9999.0), NO_FEATURES));
    assertEquals(0L, pointLookups());
    assertEquals("AE", rows.get("A").get("flood_zone"));
    // Revisions are asked for from the lookback before the previous run, over the state's bridges.
    assertTrue(asked.stream().anyMatch(u -> u.contains("MapServer/1/")
        && u.contains("DATE%272026-01-30%27")
        && u.contains("geometry=-91.000000,30.000000,-90.000000,31.000000")), asked.toString());
    assertTrue(asked.stream().anyMatch(u -> u.contains("MapServer/3/")), asked.toString());
  }

  @Test void onlyBridgesInARevisedAreaAreAskedAgain() throws IOException {
    run(source(BRIDGES, zone("AE", "T", 12.0), NO_FEATURES));
    asked.clear();
    Map<String, Map<String, Object>> rows =
        run(source(BRIDGES, zone("X", "F", -9999.0), REVISED_AROUND_A));
    assertEquals(1L, pointLookups());
    assertEquals("X", rows.get("A").get("flood_zone"));
    assertEquals("AE", rows.get("B").get("flood_zone"));
  }

  @Test void movedBridgeIsAskedAgain() throws IOException {
    run(source(BRIDGES, zone("AE", "T", 12.0), NO_FEATURES));
    asked.clear();
    String moved = BRIDGES.replace("31.0", "31.5");
    Map<String, Map<String, Object>> rows =
        run(source(moved, zone("X", "F", -9999.0), NO_FEATURES));
    assertEquals(1L, pointLookups());
    assertEquals("X", rows.get("B").get("flood_zone"));
  }

  @Test void failedBatchKeepsTheRevisionDateItHadApplied() throws IOException {
    run(source(BRIDGES, zone("AE", "T", 12.0), NO_FEATURES));
    today = LocalDate.of(2026, 6, 1);
    assertThrows(IOException.class,
        () -> run(source(BRIDGES, "{\"error\":{\"code\":400}}", REVISED_AROUND_A)));
    asked.clear();
    Map<String, Map<String, Object>> rows =
        run(source(BRIDGES, zone("X", "F", -9999.0), REVISED_AROUND_A));
    assertEquals("X", rows.get("A").get("flood_zone"));
    assertTrue(asked.stream().anyMatch(u -> u.contains("DATE%272026-01-30%27")),
        asked.toString());
  }

  @Test void revisionLayerIsReadToItsLastPage() throws IOException {
    run(source(BRIDGES, zone("AE", "T", 12.0), NO_FEATURES));
    asked.clear();
    String firstPage = "{\"exceededTransferLimit\":true,\"features\":[{\"geometry\":{}}]}";
    Map<String, Map<String, Object>> rows = run(url -> {
      if (url.contains("MapServer/1/")) {
        return url.contains("resultOffset=0&") ? firstPage : REVISED_AROUND_A;
      }
      return source(BRIDGES, zone("X", "F", -9999.0), NO_FEATURES).fetch(url);
    });
    assertEquals("X", rows.get("A").get("flood_zone"));
  }

  @Test void largeStateLogsProgressAtEachSave() throws IOException {
    StringBuilder bridges = new StringBuilder("{\"features\":[");
    for (int i = 0; i < 1001; i++) {
      bridges.append(i == 0 ? "" : ",")
          .append("{\"attributes\":{\"STRUCTURE_NUMBER_008\":\"S").append(i)
          .append("\",\"LATDD\":30.0,\"LONGDD\":-90.0}}");
    }
    bridges.append("]}");
    final List<String> messages = new CopyOnWriteArrayList<String>();
    AbstractAppender appender =
        new AbstractAppender("bridge-progress", null, null, false, Property.EMPTY_ARRAY) {
          @Override public void append(LogEvent event) {
            messages.add(event.getMessage().getFormattedMessage());
          }
        };
    Logger logger = (Logger) LoggerContext.getContext(false)
        .getLogger(BridgeNfhlFloodZoneProvider.class.getName());
    org.apache.logging.log4j.Level level = logger.getLevel();
    appender.start();
    logger.addAppender(appender);
    logger.setLevel(org.apache.logging.log4j.Level.INFO);
    try {
      run(source(bridges.toString(), zone("X", "F", -9999.0), NO_FEATURES));
    } finally {
      logger.setLevel(level);
      logger.removeAppender(appender);
      appender.stop();
    }
    List<String> progress = new ArrayList<String>();
    for (String m : messages) {
      if (m.contains("answers saved")) {
        progress.add(m);
      }
    }
    assertEquals(2, progress.size(), messages.toString());
    assertEquals("bridge_flood_zones: state 22 looked up 500 of 1001, answers saved",
        progress.get(0));
    assertEquals("bridge_flood_zones: state 22 looked up 1000 of 1001, answers saved",
        progress.get(1));
  }

  @Test void overlappingPolygonsPreferSfha() throws Exception {
    com.fasterxml.jackson.databind.JsonNode f = new com.fasterxml.jackson.databind.ObjectMapper()
        .readTree("{\"features\":[{\"attributes\":{\"SFHA_TF\":\"F\",\"FLD_ZONE\":\"X\"}},"
            + "{\"attributes\":{\"SFHA_TF\":\"T\",\"FLD_ZONE\":\"AE\"}}]}").get("features");
    assertEquals("AE", BridgeNfhlFloodZoneProvider.pick(f).get("attributes").get("FLD_ZONE")
        .asText());
  }
}
