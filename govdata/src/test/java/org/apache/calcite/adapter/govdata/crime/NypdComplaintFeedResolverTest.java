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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link NypdComplaintFeedResolver}. */
@Tag("unit")
class NypdComplaintFeedResolverTest {

  private final ObjectMapper mapper = new ObjectMapper();

  @Test void yearInHistoricDatasetReadsHistoric() throws IOException {
    assertEquals("hist",
        NypdComplaintFeedResolver.feedFor(
            mapper.readTree("[{\"cmplnt_num\":\"1\"}]"), "hist", "ytd"));
  }

  @Test void yearAbsentFromHistoricDatasetReadsYearToDate() throws IOException {
    assertEquals("ytd",
        NypdComplaintFeedResolver.feedFor(mapper.readTree("[]"), "hist", "ytd"));
  }

  @Test void errorObjectIsNotTreatedAsAnEmptyYear() throws IOException {
    assertThrows(IllegalStateException.class, () ->
        NypdComplaintFeedResolver.feedFor(
            mapper.readTree("{\"error\":true}"), "hist", "ytd"));
  }

  @Test void probeUrlSelectsOneRowOfTheReportYear() {
    assertEquals("https://x/resource/hist.json?$select=cmplnt_num&$limit=1&$where="
        + "rpt_dt%20between%20%272025-01-01T00%3A00%3A00%27%20and%20"
        + "%272025-12-31T23%3A59%3A59%27",
        NypdComplaintFeedResolver.historicProbeUrl("https://x/resource", "hist", 2025));
  }
}
