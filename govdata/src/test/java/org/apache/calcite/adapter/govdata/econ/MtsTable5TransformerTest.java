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

/** Tests for {@link MtsTable5Transformer}. */
@Tag("unit")
class MtsTable5TransformerTest {

  private static String row(String id, String parent, String desc, String level, String amt) {
    StringBuilder b = new StringBuilder("{\"record_date\":\"2026-09-30\",")
        .append("\"classification_id\":\"").append(id).append("\",")
        .append("\"parent_id\":\"").append(parent).append("\",")
        .append("\"classification_desc\":\"").append(desc).append("\",")
        .append("\"line_code_nbr\":\"2788\",\"sequence_number_cd\":\"8.8.1\",")
        .append("\"data_type_cd\":\"D\",\"record_type_cd\":\"P\",\"src_line_nbr\":\"213\",")
        .append("\"sequence_level_nbr\":\"").append(level).append("\",")
        .append("\"record_fiscal_year\":\"2026\",\"record_fiscal_quarter\":\"4\"");
    for (String p : new String[] {"current_month", "current_fytd", "prior_fytd"}) {
      for (String s : new String[] {"gross_outly", "app_rcpt", "net_outly"}) {
        b.append(",\"").append(p).append('_').append(s).append("_amt\":\"")
            .append("app_rcpt".equals(s) ? "null" : amt).append('"');
      }
    }
    return b.append('}').toString();
  }

  private static String response(int pages, String... rows) {
    return "{\"data\":[" + String.join(",", rows) + "],\"meta\":{\"total-pages\":" + pages + "}}";
  }

  private static String transform(String response) {
    return new MtsTable5Transformer().transform(response,
        RequestContext.builder()
            .url("https://api.fiscaldata.treasury.gov/mts_table_5")
            .dimensionValues(Collections.<String, String>emptyMap())
            .build());
  }

  @Test void derivesAgencyAndParentAndNullsTheNullStrings() throws Exception {
    JsonNode out = new ObjectMapper().readTree(
        transform(
            response(1,
                row("1", "null", "Department of Health and Human Services:", "1", "null"),
                row("2", "1", "Centers for Medicare and Medicaid Services:", "2", "null"),
                row("3", "2", "Grants to States for Medicaid", "3", "722976709337.78"))));

    assertTrue(out.get(0).get("parent_desc").isNull());
    assertTrue(out.get(0).get("parent_id").isNull());
    assertEquals("Department of Health and Human Services",
        out.get(0).get("agency_name").asText());
    JsonNode medicaid = out.get(2);
    assertEquals("Department of Health and Human Services", medicaid.get("agency_name").asText());
    assertEquals("Centers for Medicare and Medicaid Services",
        medicaid.get("parent_desc").asText());
    assertEquals(722976709337.78, medicaid.get("current_fytd_net_outly_amt").asDouble(), 0.001);
    assertTrue(medicaid.get("current_fytd_app_rcpt_amt").isNull());
    assertEquals(213, medicaid.get("src_line_nbr").intValue());
  }

  @Test void rejectsAPagedResponse() {
    assertThrows(IllegalStateException.class,
        () -> transform(response(2, row("1", "null", "Judicial Branch:", "1", "null"))));
  }

  @Test void rejectsARowWhoseParentIsMissing() {
    assertThrows(IllegalStateException.class,
        () -> transform(response(1, row("3", "2", "Other", "3", "1.00"))));
  }
}
