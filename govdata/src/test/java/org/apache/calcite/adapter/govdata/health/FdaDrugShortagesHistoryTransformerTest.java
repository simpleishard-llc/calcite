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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link FdaDrugShortagesHistoryResponseTransformer}. */
@Tag("unit")
class FdaDrugShortagesHistoryTransformerTest {

  private static final String HEADER = "\r\nGeneric Name,Company Name, Contact Info,"
      + " Presentation, Initial Posting Date, Status\r\n";

  private static JsonNode transform(String body) throws IOException {
    RequestContext context = RequestContext.builder()
        .url("https://web.archive.org/")
        .dimensionValues(Collections.singletonMap("snapshot_ts", "20201030172525"))
        .build();
    return new ObjectMapper().readTree(
        new FdaDrugShortagesHistoryResponseTransformer().transform(HEADER + body, context));
  }

  @Test void unescapedQuotesStayInTheirFieldAndDoNotMergeRecords() throws IOException {
    JsonNode rows = transform(
        "\"Atropine\",\"Hospira, Inc.\",\"1\",\"Syringe (20 G x 1 1/2\") (NDC 1)\","
            + "\"01/15/2014\",\"Current\"\r\n"
            + "\"Saline\",\"ICU\",\"2\",\"from the \"0409\" to a \"0990\" code, see label\","
            + "\"01/15/2014\",\"To be Discontinued\"\r\n"
            + "\"Water\",\"B\",\"3\",\"Bag\r\n(NDC 2)\",\"\",\"Resolved\"\r\n");
    assertEquals(3, rows.size());
    assertEquals("Syringe (20 G x 1 1/2\") (NDC 1)", rows.get(0).get("presentation").asText());
    assertEquals("from the \"0409\" to a \"0990\" code, see label",
        rows.get(1).get("presentation").asText());
    assertEquals("To Be Discontinued", rows.get(1).get("status").asText());
    assertEquals("Bag\n(NDC 2)", rows.get(2).get("presentation").asText());
    assertEquals("2020-10-30", rows.get(2).get("snapshot_date").asText());
  }

  @Test void identicalRowsAreEmittedOnceAndDifferingRowsAreKept() throws IOException {
    String line = "\"A\",\"B\",\"1\",\"Vial\",\"01/15/2014\",\"Current\"\n";
    JsonNode rows = transform(line + line + line.replace("Current", "Resolved"));
    assertEquals(2, rows.size());
  }

  @Test void aRecordWithTheWrongFieldCountFails() {
    assertThrows(IllegalStateException.class, () -> transform("\"A\",\"B\"\n"));
  }
}
