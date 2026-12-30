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

  @Test void lastReportYearComesFromTheReportDateStatistics() throws IOException {
    assertEquals(2025,
        NypdComplaintFeedResolver.lastReportYear(
            mapper.readTree("{\"columns\":["
                + "{\"fieldName\":\"cmplnt_fr_dt\",\"cachedContents\":"
                + "{\"largest\":\"2031-01-01T00:00:00.000\"}},"
                + "{\"fieldName\":\"rpt_dt\",\"cachedContents\":"
                + "{\"largest\":\"2025-12-31T00:00:00.000\"}}]}")));
  }

  @Test void metadataWithoutReportDateStatisticsFails() throws IOException {
    assertThrows(IllegalStateException.class, () ->
        NypdComplaintFeedResolver.lastReportYear(
            mapper.readTree("{\"columns\":[{\"fieldName\":\"rpt_dt\"}]}")));
  }

  @Test void errorDocumentFails() throws IOException {
    assertThrows(IllegalStateException.class, () ->
        NypdComplaintFeedResolver.lastReportYear(mapper.readTree("{\"error\":true}")));
  }
}
