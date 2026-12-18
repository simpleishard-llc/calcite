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
package org.apache.calcite.adapter.govdata.fiscal;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Expiration read from a Congress.gov summaries response. */
@Tag("unit")
class ContinuingResolutionsSupplementTest {

  private static final LocalDate ENACTED = LocalDate.of(2026, 12, 12);

  private static ContinuingResolutionsSupplement.Expiration read(String json) throws IOException {
    return ContinuingResolutionsSupplement.expiration(new ObjectMapper().readTree(json),
        "119/hr/1520", ENACTED);
  }

  @Test void readsDateFromPublicLawSummary() throws IOException {
    ContinuingResolutionsSupplement.Expiration e = read("{\"summaries\":[{\"actionDesc\":"
        + "\"Public Law\",\"text\":\"<p>provides continuing FY2027 appropriations to federal "
        + "agencies through March 19, 2027.</p>\"}]}");
    assertEquals(LocalDate.of(2027, 3, 19), e.date);
    assertNull(e.note);
  }

  @Test void unpublishedPublicLawSummaryLeavesDateNull() throws IOException {
    ContinuingResolutionsSupplement.Expiration e = read("{\"summaries\":[{\"actionDesc\":"
        + "\"Passed Senate\",\"text\":\"provides continuing appropriations through "
        + "March 19, 2027\"}]}");
    assertNull(e.date);
    assertEquals("Congress.gov has not yet published the Public Law summary", e.note);
  }

  @Test void publicLawSummaryWithoutDateSaysSo() throws IOException {
    ContinuingResolutionsSupplement.Expiration e = read("{\"summaries\":[{\"actionDesc\":"
        + "\"Public Law\",\"text\":\"This act provides appropriations.\"}]}");
    assertNull(e.date);
    assertEquals("expiration not stated in the Congress.gov summary", e.note);
  }

  @Test void responseWithoutSummariesListFails() {
    assertThrows(IOException.class, () -> read("{\"error\":\"nope\"}"));
  }
}
