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
package org.apache.calcite.adapter.govdata.fec;

import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link InauguralDonationsProvider}. */
@Tag("unit")
class InauguralDonationsProviderTest {

  private static JsonNode filing(String committee, String reportType, long fileNumber,
      String coverageStart, String received, boolean file) throws Exception {
    return new ObjectMapper().readTree("{\"committee_id\":\"" + committee + "\","
        + "\"committee_name\":\"INAUGURAL\",\"report_type\":\"" + reportType + "\","
        + "\"file_number\":" + fileNumber + ","
        + "\"fec_url\":" + (file ? "\"https://x/" + fileNumber + ".fec\"" : "null") + ","
        + "\"coverage_start_date\":\"" + coverageStart + "T00:00:00\","
        + "\"coverage_end_date\":\"" + coverageStart + "T00:00:00\","
        + "\"receipt_date\":\"" + received + "T00:00:00\"}");
  }

  /** Joins the fields of one record with the file's separator, writing '~' for it here. */
  private static String record(String fields) {
    return fields.replace('~', '\u001c') + "\n";
  }

  private static InauguralDonationsProvider.Report report() throws Exception {
    List<JsonNode> listed = new ArrayList<JsonNode>();
    listed.add(filing("C1", "90D", 10, "2024-11-15", "2025-04-20", true));
    return InauguralDonationsProvider.reportsToRead(listed).get(0);
  }

  @Test void readsTheNewestFileOfEachReport() throws Exception {
    List<JsonNode> listed = new ArrayList<JsonNode>();
    listed.add(filing("C1", "90D", 30, "2024-11-15", "2025-08-07", true));
    listed.add(filing("C1", "90D", 20, "2024-11-15", "2025-04-20", true));
    listed.add(filing("C1", "90S", 25, "2025-04-21", "2025-07-18", true));
    listed.add(filing("C2", "90D", 11, "2016-11-29", "2017-04-18", true));
    listed.add(filing("C2", "90D", -99, "2016-11-29", "2019-09-16", false));
    listed.add(filing("C3", "90D", -5, "2005-01-01", "2005-04-20", false));

    List<InauguralDonationsProvider.Report> reports =
        InauguralDonationsProvider.reportsToRead(listed);

    assertEquals(3, reports.size());
    assertEquals(11, reports.get(0).fileNumber);
    assertEquals(2017, reports.get(0).inaugurationYear);
    assertTrue(reports.get(0).laterAmendmentNotItemized);
    assertEquals(25, reports.get(1).fileNumber);
    assertEquals(2025, reports.get(1).inaugurationYear);
    assertEquals(30, reports.get(2).fileNumber);
    assertFalse(reports.get(2).laterAmendmentNotItemized);
  }

  @Test void parsesElectronicDonationsAndRefunds() throws Exception {
    String content = record("HDR~FEC~8.4~filer")
        + record("F13A~C1~INAUGURAL")
        + record("TEXT~C1~X1~~F13A~note")
        + record("F132~C1~T1~~~ORG~NVIDIA CORPORATION~~~~~~1 Way~~Santa Clara~CA~95051~"
            + "20250103~1000000.00~1000000.00~~")
        + record("F132~C1~T2~~~IND~~DOE~JANE~Q~~~1 Way~~Austin~TX~78701~"
            + "20250104~500.00~500.00~X~Earmarked")
        + record("F132~C1~T3~~~ORG~Unitemized total~~~~~~N/A~~~~~20250105~146.95~146.95~~")
        + record("F133~C1~R1~~~ORG~ACME~~~~~~1 Way~~Austin~TX~78701~20250201~2500.00~~Chargeback");

    List<Map<String, Object>> rows = InauguralDonationsProvider.parse(content, report());

    assertEquals(4, rows.size());
    assertEquals("NVIDIA CORPORATION", rows.get(0).get("donor_name"));
    assertEquals("organization", rows.get(0).get("donor_type"));
    assertEquals(1000000.0, rows.get(0).get("amount"));
    assertEquals("2025-01-03", rows.get(0).get("transaction_date"));
    assertEquals(4, rows.get(0).get("line_number"));
    assertEquals("DOE, JANE Q", rows.get(1).get("donor_name"));
    assertEquals(Boolean.TRUE, rows.get(1).get("is_memo"));
    assertEquals("unitemized_total", rows.get(2).get("donor_type"));
    assertEquals("refund", rows.get(3).get("transaction_type"));
    assertEquals(-2500.0, rows.get(3).get("amount"));
    assertNull(rows.get(3).get("aggregate_amount"));
    assertEquals("Chargeback", rows.get(3).get("memo_text"));
  }

  @Test void parsesThePaperTranscription() throws Exception {
    String content = record("HDR~P3.3~vendor~1~20170429")
        + record("F13N~C1~INAUGURAL")
        + record("F132~C1~\"ANTHEM,INC.\"~~~~~~PO BOX 1~~CINCINNATI~OH~45206~20170104~"
            + "100000.00 ~~~~2017")
        + record("F132~C1~~SYMS~MARIA~~~~1 DR~~PHOENIX~AZ~85032~20170114~100.00 ~~~~2017");

    List<Map<String, Object>> rows = InauguralDonationsProvider.parse(content, report());

    assertEquals("ANTHEM,INC.", rows.get(0).get("donor_name"));
    assertEquals("organization", rows.get(0).get("donor_type"));
    assertEquals(100000.0, rows.get(0).get("amount"));
    assertEquals("SYMS, MARIA", rows.get(1).get("donor_name"));
    assertEquals("individual", rows.get(1).get("donor_type"));
    assertNull(rows.get(1).get("entity_type_code"));
  }

  @Test void refusesAnUnknownLayout() throws Exception {
    InauguralDonationsProvider.Report report = report();
    assertThrows(GovDataException.class,
        () -> InauguralDonationsProvider.parse(record("HDR~FEC~9.0~filer"), report));
    assertThrows(GovDataException.class,
        () -> InauguralDonationsProvider.parse(
            record("HDR~FEC~8.4~filer") + record("F13A~C1") + record("SA11~C1"), report));
    assertThrows(GovDataException.class,
        () -> InauguralDonationsProvider.parse("<html>not found</html>", report));
  }
}
