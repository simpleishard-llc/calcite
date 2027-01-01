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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link HudIncomeLimitsChangeDetector}. */
@Tag("unit")
class HudIncomeLimitsChangeDetectorTest {

  private static final String BODY = "{\"data\":{\"stateID\":1,\"statecode\":\"al\","
      + "\"median_income\":80000,\"extremely_low\":{\"il30_p4\":24000},"
      + "\"very_low\":{\"il50_p4\":40000},\"low\":{\"il80_p4\":64000}}}";

  private static final HudIncomeLimitsChangeDetector DETECTOR =
      new HudIncomeLimitsChangeDetector();

  private static final HudIncomeLimitsChangeDetector.Source PUBLISHED =
      new HudIncomeLimitsChangeDetector.Source() {
        @Override public String state(String state) {
          return BODY;
        }
      };

  private static final HudIncomeLimitsChangeDetector.Source UNPUBLISHED =
      new HudIncomeLimitsChangeDetector.Source() {
        @Override public String state(String state) throws IOException {
          throw new HudCountyIncomeLimitsStreamingTransformer.YearNotPublishedException("url");
        }
      };

  private static PartitionChangeDetector.Request request(final boolean reloading,
      final Integer storedMedian) {
    return new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return null;
      }

      @Override public int year() {
        return 2026;
      }

      @Override public List<Map<String, String>> units() {
        return Collections.singletonList(Collections.singletonMap("state", "AL"));
      }

      @Override public boolean reloading() {
        return reloading;
      }

      @Override public String token(String name) {
        return null;
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        if (storedMedian != null) {
          Map<String, Object> row = new LinkedHashMap<String, Object>();
          row.put("state_abbr", "AL");
          row.put("state_fips", "01");
          row.put("median_income", storedMedian);
          row.put("il30_4person", 24000);
          row.put("il50_4person", 40000);
          row.put("il80_4person", 64000);
          rows.add(row);
        }
        return rows;
      }
    };
  }

  @Test void yearHudDoesNotKnowIsUnpublished() throws IOException {
    assertTrue(DETECTOR.check(request(true, null), UNPUBLISHED).isUnpublished());
  }

  @Test void heldYearHudRefusesIsReportedUnpublishedSoTheGateFails() throws IOException {
    assertTrue(DETECTOR.check(request(false, 80000), UNPUBLISHED).isUnpublished());
  }

  @Test void matchingRowsAreUnchanged() throws IOException {
    assertTrue(DETECTOR.check(request(false, 80000), PUBLISHED).isUnchanged());
  }

  @Test void aDifferingValueReloads() throws IOException {
    PartitionChangeDetector.Result result = DETECTOR.check(request(false, 79000), PUBLISHED);
    assertEquals("state AL median_income stored=79000 source=80000", result.getReason());
  }

  @Test void otherHudFailuresPropagate() {
    assertThrows(IOException.class,
        () -> DETECTOR.check(request(true, null),
            new HudIncomeLimitsChangeDetector.Source() {
              @Override public String state(String state) throws IOException {
                throw new IOException("HTTP 400 from url");
              }
            }));
  }
}
