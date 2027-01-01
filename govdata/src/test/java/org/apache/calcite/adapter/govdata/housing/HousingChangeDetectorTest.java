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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the HMDA and HUD county income limit change detectors. */
@Tag("unit")
class HousingChangeDetectorTest {

  /** A request over fixed stored rows and recorded tokens. */
  private static final class FixedRequest implements PartitionChangeDetector.Request {
    private final Map<String, String> tokens = new HashMap<String, String>();
    private final List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    private boolean reloading;

    @Override public EtlPipelineConfig config() {
      return null;
    }

    @Override public int year() {
      return 2026;
    }

    @Override public List<Map<String, String>> units() {
      Map<String, String> unit = new LinkedHashMap<String, String>();
      unit.put("state", "RI");
      unit.put("effective_year", "2025");
      return Collections.singletonList(unit);
    }

    @Override public boolean reloading() {
      return reloading;
    }

    @Override public String token(String name) {
      return tokens.get(name);
    }

    @Override public List<Map<String, Object>> storedRows(List<String> columns) {
      return rows;
    }
  }

  private static Map<String, Object> row(String fips, int median) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("hud_area_code", fips);
    row.put("median_income", median);
    return row;
  }

  /** HUD serving the given rows, with any other listed area having no record. */
  private static final class FakeHud implements HudCountyIncomeLimitsChangeDetector.Source {
    private final List<String> listed = new ArrayList<String>();
    private final Map<String, Map<String, Object>> served =
        new HashMap<String, Map<String, Object>>();
    private final List<String> read = new ArrayList<String>();

    @Override public List<String> areaCodes(String state) {
      return listed;
    }

    @Override public Map<String, Object> area(String fips) {
      read.add(fips);
      return served.get(fips);
    }
  }

  /** 160 areas, stored and served alike. */
  private static FakeHud hud(FixedRequest request) {
    FakeHud hud = new FakeHud();
    for (int i = 0; i < 160; i++) {
      String fips = String.valueOf(4400100000L + i * 97);
      hud.listed.add(fips);
      hud.served.put(fips, row(fips, 90000));
      request.rows.add(row(fips, 90000));
    }
    return hud;
  }

  @Test void hudComparesEverySliceInTurn() throws IOException {
    FixedRequest request = new FixedRequest();
    FakeHud hud = hud(request);
    HudCountyIncomeLimitsChangeDetector detector = new HudCountyIncomeLimitsChangeDetector();
    for (int run = 0; run < HudCountyIncomeLimitsChangeDetector.SLICES; run++) {
      PartitionChangeDetector.Result result = detector.check(request, hud);
      assertTrue(result.isUnchanged(), result.getReason());
      assertEquals(Collections.singleton("slice" + run + ".turn"), result.getTokens().keySet());
      request.tokens.putAll(result.getTokens());
    }
    assertEquals(160, hud.read.size(), "each area is read once over a full rotation");
    assertEquals(160, new java.util.HashSet<String>(hud.read).size());
    assertEquals(Collections.singleton("slice0.turn"),
        detector.check(request, hud).getTokens().keySet(), "the oldest slice goes next");
  }

  @Test void hudSeesARevisionInTheSliceItReads() throws IOException {
    FixedRequest request = new FixedRequest();
    FakeHud hud = hud(request);
    for (String fips : hud.listed) {
      if (HudCountyIncomeLimitsChangeDetector.sliceOf(fips) == 0) {
        hud.served.put(fips, row(fips, 91000));
      }
    }
    assertFalse(new HudCountyIncomeLimitsChangeDetector().check(request, hud).isUnchanged());
  }

  @Test void hudSeesAChangedAreaList() throws IOException {
    FixedRequest request = new FixedRequest();
    FakeHud hud = hud(request);
    hud.listed.add("4499999999");
    HudCountyIncomeLimitsChangeDetector detector = new HudCountyIncomeLimitsChangeDetector();
    assertTrue(detector.check(request, hud).isUnchanged(),
        "a listed area HUD has no record for is not a change");
    hud.served.put("4499999999", row("4499999999", 1));
    assertFalse(detector.check(request, hud).isUnchanged());
    hud.listed.remove("4499999999");
    hud.listed.remove(0);
    assertFalse(detector.check(request, hud).isUnchanged());
  }

  @Test void hudReloadRecordsEverySliceFromOneRead() throws IOException {
    FixedRequest request = new FixedRequest();
    request.reloading = true;
    FakeHud hud = hud(request);
    PartitionChangeDetector.Result result =
        new HudCountyIncomeLimitsChangeDetector().check(request, hud);
    assertEquals(HudCountyIncomeLimitsChangeDetector.SLICES, result.getTokens().size());
    assertEquals(1, hud.read.size());
  }

  @Test void hudReportsAYearItDoesNotServeAsUnpublished() throws IOException {
    FixedRequest request = new FixedRequest();
    request.reloading = true;
    PartitionChangeDetector.Result result = new HudCountyIncomeLimitsChangeDetector()
        .check(request, new HudCountyIncomeLimitsChangeDetector.Source() {
          @Override public List<String> areaCodes(String state) {
            return Collections.singletonList("4400100000");
          }

          @Override public Map<String, Object> area(String fips) throws IOException {
            throw new HudCountyIncomeLimitsStreamingTransformer.YearNotPublishedException(fips);
          }
        });
    assertTrue(result.isUnpublished());
  }

  private static HmdaFilingChangeDetector hmda(final String filers, final String totals) {
    return new HmdaFilingChangeDetector(url -> url.contains("filers") ? filers : totals);
  }

  private static final String FILERS =
      "{\"institutions\":[{\"lei\":\"A\",\"count\":5},{\"lei\":\"B\",\"count\":7}]}";
  private static final String TOTALS =
      "{\"aggregations\":[{\"actions_taken\":\"1\",\"count\":12,\"sum\":1.5E6}]}";

  @Test void hmdaSignalFollowsCountsNotOrder() throws IOException {
    FixedRequest request = new FixedRequest();
    request.tokens.putAll(hmda(FILERS, TOTALS).check(request).getTokens());

    String reordered = "{\"institutions\":[{\"lei\":\"B\",\"count\":7},{\"lei\":\"A\",\"count\":5}]}";
    assertTrue(hmda(reordered, TOTALS).check(request).isUnchanged());
    assertFalse(hmda(FILERS.replace("7}", "8}"), TOTALS).check(request).isUnchanged());
    assertFalse(hmda(FILERS, TOTALS.replace("1.5E6", "1.6E6")).check(request).isUnchanged());
    assertEquals(Arrays.asList("filings"),
        new ArrayList<String>(request.tokens.keySet()));
  }

  @Test void hmdaReportsAnUnpublishedYear() throws IOException {
    assertTrue(hmda(null, null).check(new FixedRequest()).isUnpublished());
    assertTrue(HmdaFilingChangeDetector.isUnpublishedYear(
        "\"must provide years in the range of 2018-2023, you have provided (2026)\""));
    assertFalse(HmdaFilingChangeDetector.isUnpublishedYear("\"invalid actions_taken\""));
  }

  @Test void hmdaRejectsAnEmptyResponse() {
    assertThrows(IOException.class,
        () -> hmda("{\"institutions\":[]}", TOTALS).check(new FixedRequest()));
  }
}
