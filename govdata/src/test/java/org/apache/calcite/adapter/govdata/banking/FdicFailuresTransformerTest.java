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
package org.apache.calcite.adapter.govdata.banking;

import org.apache.calcite.adapter.file.etl.ModelOperand;
import org.apache.calcite.adapter.govdata.YamlUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Failed Bank List supplies the closings the BankFind failures API has not published. */
@Tag("unit")
class FdicFailuresTransformerTest {

  private static final String HEADER = "Bank Name\u00a0,City\u00a0,State\u00a0,Cert\u00a0,"
      + "Acquiring Institution\u00a0,Closing Date\u00a0,Fund\r\n";

  private static final String LIST = HEADER
      + "\"United Fidelity Bank, fsb\",Evansville,IN,29566,First-Citizens Bank,27-Nov-26,10556\r\n"
      + "Closed Bank,Chicago,IL,57597,No Acquirer,9-Mar-26,10555\r\n"
      + "Small Business Bank,Lenexa,KS,25744,Farmers State Bank,17-Jul-26,10553\r\n"
      + "The Santa Anna National Bank,Santa Anna,TX,5520,Coleman County,27-Jun-25,10549\r\n";

  private static ArrayNode apiRows() {
    ArrayNode rows = new ObjectMapper().createArrayNode();
    ObjectNode row = rows.addObject();
    row.put("id", 4117);
    row.put("cert", 25744L);
    row.put("fail_date", "2026-07-17");
    return rows;
  }

  @Test void appendsOnlyUnpublishedFailuresOfTheYear() {
    ArrayNode rows = apiRows();
    FdicFailuresTransformer.appendListRows(rows, LIST, 2026);

    assertEquals(3, rows.size());
    assertEquals(4117, rows.get(0).get("id").asInt());
    assertEquals("United Fidelity Bank, fsb", rows.get(1).get("institution_name").asText());
    assertEquals("2026-11-27", rows.get(1).get("fail_date").asText());
    assertEquals(29566L, rows.get(1).get("cert").asLong());
    assertEquals("First-Citizens Bank", rows.get(1).get("acquirer_name").asText());
    assertTrue(rows.get(1).get("id").isNull());
    assertTrue(rows.get(1).get("cost_thousands").isNull());
    assertTrue(rows.get(2).get("acquirer_name").isNull());
    assertEquals("FAILURE", rows.get(1).get("transaction_type").asText());
  }

  @Test void mapsTransactionTypeAndNullsTheNoAcquirerValue() throws Exception {
    ObjectNode row = new ObjectMapper().createObjectNode();
    new FdicFailuresTransformer().mapRow(new ObjectMapper().readTree(
        "{\"ID\":\"1\",\"RESTYPE\":\"ASSISTANCE\",\"FAILDATE\":\"1/16/2009\","
            + "\"BIDNAME\":\"0\",\"BIDCITY\":\"0\",\"BIDSTATE\":\"0\"}"), row);

    assertEquals("ASSISTANCE", row.get("transaction_type").asText());
    assertTrue(row.get("acquirer_name").isNull());
    assertTrue(row.get("acquirer_city").isNull());
    assertTrue(row.get("acquirer_state_abbr").isNull());
  }

  @Test void rejectsABodyThatIsNotTheList() {
    assertThrows(IllegalStateException.class,
        () -> FdicFailuresTransformer.appendListRows(apiRows(), "<html></html>", 2026));
  }

  @Test void rejectsAShortRecord() {
    assertThrows(IllegalStateException.class,
        () -> FdicFailuresTransformer.appendListRows(apiRows(), HEADER + "A,B,C\r\n", 2026));
  }

  @Test void theSchemaDeclaresTheBrowserSettings() throws Exception {
    try (InputStream in =
        getClass().getResourceAsStream("/banking/banking-schema.yaml")) {
      Map<String, Object> schema = new ObjectMapper().convertValue(
          YamlUtils.parseYamlOrJson(in, "banking-schema.yaml"),
          new TypeReference<Map<String, Object>>() { });
      ModelOperand.capture("banking", schema);
    }
    Map<String, String> settings = FdicFailuresTransformer.browserSettings();

    assertEquals("https://www.fdic.gov/bank-failures/failed-bank-list",
        settings.get("browserEntryPageUrl"));
    assertTrue(settings.containsKey("browserScript"));
    assertTrue(settings.containsKey("browserNodeCommand"));
    assertTrue(settings.containsKey("browserRequestDelayMs"));
  }
}
