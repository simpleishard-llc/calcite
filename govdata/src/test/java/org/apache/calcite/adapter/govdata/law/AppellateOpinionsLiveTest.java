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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.govdata.TestEnvironmentLoader;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Reads a docket from GovInfo that has an opinion with a PDF and an errata the source lists
 * without one.
 */
@Tag("integration")
class AppellateOpinionsLiveTest {

  private static final String PACKAGE = "USCOURTS-ca13-24-01538";

  private static AppellateOpinionsProvider.Listed listed(String granule, String date)
      throws IOException {
    return new AppellateOpinionsProvider.Listed(new ObjectMapper().readTree("{\"packageId\":\""
        + PACKAGE + "\",\"granuleId\":\"" + granule + "\",\"dateIssued\":\"" + date + "\"}"));
  }

  @Test void testDocumentWithoutPdfKeepsItsRow() throws IOException {
    String apiKey = TestEnvironmentLoader.getEnv("API_DATA_GOV");
    assertNotNull(apiKey, "API_DATA_GOV required for appellate_opinions");
    List<AppellateOpinionsProvider.Listed> documents =
        new ArrayList<AppellateOpinionsProvider.Listed>();
    documents.add(listed(PACKAGE + "-0", "2026-08-14"));
    documents.add(listed(PACKAGE + "-1", "2026-08-17"));

    List<Map<String, Object>> rows = AppellateOpinionsProvider.readPackage(YearMonth.of(2026, 8),
        Collections.singletonMap("X-Api-Key", apiKey), documents);

    assertEquals(2, rows.size());
    assertNotNull(rows.get(0).get("opinion_text"));
    assertNotNull(rows.get(1).get("docket_text"));
    assertNull(rows.get(1).get("pdf_url"));
    assertNull(rows.get(1).get("page_count"));
    assertNull(rows.get(1).get("opinion_text"));
  }
}
