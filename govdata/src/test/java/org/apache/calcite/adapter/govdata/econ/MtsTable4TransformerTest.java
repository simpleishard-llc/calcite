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

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link MtsTable4Transformer}. */
@Tag("unit")
class MtsTable4TransformerTest {

  private static String row(String id, String parent, String desc, String gross) {
    StringBuilder b = new StringBuilder("{\"record_date\":\"2026-09-30\",")
        .append("\"classification_id\":\"").append(id).append("\",")
        .append("\"parent_id\":\"").append(parent).append("\",")
        .append("\"classification_desc\":\"").append(desc).append("\",")
        .append("\"line_code_nbr\":\"405\",\"sequence_number_cd\":\"6\",")
        .append("\"data_type_cd\":\"D\",\"record_type_cd\":\"RSG\",")
        .append("\"src_line_nbr\":\"44\",\"sequence_level_nbr\":\"1\",")
        .append("\"record_fiscal_year\":\"2026\",\"record_fiscal_quarter\":\"4\"");
    for (String p : new String[] {"current_month", "current_fytd", "prior_fytd"}) {
      b.append(",\"").append(p).append("_gross_rcpt_amt\":\"").append(gross).append('"');
      b.append(",\"").append(p).append("_refund_amt\":\"null\"");
      b.append(",\"").append(p).append("_net_rcpt_amt\":\"").append(gross).append('"');
    }
    return b.append('}').toString();
  }

  private static String transform(String response) {
    return new MtsTable4Transformer().transform(response,
        RequestContext.builder()
            .url("https://api.fiscaldata.treasury.gov/mts_table_4")
            .dimensionValues(Collections.<String, String>emptyMap())
            .build());
  }

  @Test void derivesSourceCategoryAndKeepsAbsentRefundsNull() throws Exception {
    JsonNode out = new ObjectMapper().readTree(
        transform("{\"data\":["
            + row("1", "null", "Excise Taxes:", "null") + ","
            + row("2", "1", "Highway Trust Fund", "4650816759.83")
            + "],\"meta\":{\"total-pages\":1}}"));

    JsonNode highway = out.get(1);
    assertEquals("Excise Taxes", highway.get("source_category").asText());
    assertEquals("Excise Taxes", highway.get("parent_desc").asText());
    assertEquals(4650816759.83, highway.get("current_month_gross_rcpt_amt").asDouble(), 0.001);
    assertTrue(highway.get("current_month_refund_amt").isNull());
  }

  @Test void rejectsASplitResponse() {
    IllegalStateException e = assertThrows(IllegalStateException.class,
        () -> transform("{\"data\":[],\"meta\":{\"total-pages\":2}}"));
    assertTrue(e.getMessage().startsWith("MTS Table 4:"));
  }
}
