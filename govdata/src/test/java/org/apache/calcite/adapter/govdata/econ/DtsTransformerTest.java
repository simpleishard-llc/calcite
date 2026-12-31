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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the Daily Treasury Statement transformers. */
@Tag("unit")
public class DtsTransformerTest {

  private static final RequestContext CONTEXT =
      RequestContext.builder().url("https://api.fiscaldata.treasury.gov/dts").build();

  private static String response(String labels, String close, int pages) {
    return "{\"data\":[{\"record_date\":\"2026-12-29\"," + labels
        + ",\"close_today_bal\":\"" + close + "\",\"open_today_bal\":\"913945\","
        + "\"open_month_bal\":\"1\",\"open_fiscal_year_bal\":\"2\",\"src_line_nbr\":\"4\","
        + "\"record_fiscal_year\":\"2027\",\"record_fiscal_quarter\":\"1\"}],"
        + "\"meta\":{\"total-pages\":" + pages + "}}";
  }

  private static JsonNode firstRow(String json) throws IOException {
    return new ObjectMapper().readTree(json).get(0);
  }

  @Test public void cashRowKeepsAnEmptyCloseAsNull() throws IOException {
    JsonNode row = firstRow(new DtsOperatingCashBalanceTransformer().transform(
        response("\"account_type\":\"Treasury General Account (TGA) Closing Balance\"", "null", 1),
        CONTEXT));
    assertEquals("TGA_CLOSING_BALANCE", row.get("account_code").asText());
    assertTrue(row.get("close_today_bal_usd_million").isNull());
    assertEquals(913945d, row.get("open_today_bal_usd_million").asDouble());
    assertEquals(2027, row.get("record_fiscal_year").asInt());
  }

  @Test public void debtLineCodeIsStableAcrossTheRenamedLabels() throws IOException {
    DtsDebtSubjectToLimitTransformer transformer = new DtsDebtSubjectToLimitTransformer();
    String before = transformer.transform(
        response("\"debt_catg\":\"Less Debt Not Subject to Limit\","
            + "\"debt_catg_desc\":\"Unamortized Discount\"", "47029", 1), CONTEXT);
    String after = transformer.transform(
        response("\"debt_catg\":\"Debt Not Subject to Limit\","
            + "\"debt_catg_desc\":\"Unamortized Discount (-)\"", "200207", 1), CONTEXT);
    assertEquals("NOT_SUBJECT_UNAMORTIZED_DISCOUNT", firstRow(before).get("line_code").asText());
    assertEquals("NOT_SUBJECT_UNAMORTIZED_DISCOUNT", firstRow(after).get("line_code").asText());

    JsonNode limit = firstRow(transformer.transform(
        response("\"debt_catg\":\"Statutory Debt Limit\",\"debt_catg_desc\":\"null\"",
            "41103996", 1), CONTEXT));
    assertEquals("STATUTORY_DEBT_LIMIT", limit.get("line_code").asText());
    assertTrue(limit.get("debt_catg_desc").isNull());
  }

  @Test public void unknownLabelAndSplitResponseFail() {
    DtsOperatingCashBalanceTransformer transformer = new DtsOperatingCashBalanceTransformer();
    assertThrows(IllegalStateException.class, () -> transformer.transform(
        response("\"account_type\":\"New Account\"", "1", 1), CONTEXT));
    assertThrows(IllegalStateException.class, () -> transformer.transform(
        response("\"account_type\":\"Federal Reserve Account\"", "1", 2), CONTEXT));
  }

  @Test public void yearWithoutStatementsYieldsNoRows() {
    assertEquals("[]", new DtsOperatingCashBalanceTransformer()
        .transform("{\"data\":[],\"meta\":{\"total-pages\":0}}", CONTEXT));
  }
}
