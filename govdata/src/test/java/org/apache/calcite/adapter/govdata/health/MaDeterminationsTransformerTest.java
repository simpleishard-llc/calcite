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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Layout handling for the CMS Part C organization determinations public use file. */
@Tag("unit")
class MaDeterminationsTransformerTest {

  private static List<Map<String, Object>> parse(int year, String header, String line)
      throws IOException {
    String body = header.replace(' ', '\t') + "\r\n" + "H0001\tACME, INC.\t" + year + "\tQ2\t"
        + line.replace(' ', '\t') + "\r\n";
    return MaDeterminationsTransformer.parse(
        new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)), year);
  }

  private static final String KEYS = "CONTRACT_ID CONTRACT_NAME YEAR QUARTER ";

  @Test void layout2013HasNoSplitOrTotal() throws IOException {
    Map<String, Object> r = parse(2013, KEYS
        + "DET_FULLY_FAVORABLE DET_PARTIALLY_FAVORABLE DET_ADVERSE "
        + "RECON_FULLY_FAVORABLE RECON_PARTIALLY_FAVORABLE RECON_ADVERSE",
        "100 5 7 3 0 1").get(0);
    assertEquals("ACME, INC.", r.get("contract_name"));
    assertEquals(2, r.get("report_quarter"));
    assertEquals(100L, r.get("determinations_fully_favorable"));
    assertEquals(1L, r.get("reconsiderations_adverse"));
    assertNull(r.get("determinations_total"));
    assertNull(r.get("service_determinations_adverse"));
    assertNull(r.get("determinations_withdrawn"));
  }

  @Test void layout2014SumsServiceAndClaimAndKeepsSuppressedNull() throws IOException {
    String sections = "";
    for (String p : new String[] {"DET", "REC"}) {
      for (String o : new String[] {"FULLY_FAVORABLE", "PARTIALLY_FAVORABLE", "ADVERSE"}) {
        sections += p + "_" + o + "_SERV " + p + "_" + o + "_CLAIM ";
      }
      sections += p + "_WITHDRAWN ";
    }
    Map<String, Object> r = parse(2014, KEYS + sections
        + "DET_ISSUED DET_ISSUED_TIME TOTAL_REC_MADE TOTAL_REC_MADE_TIME",
        "10 20 1 2 X 4 9 5 6 0 0 1 1 8 37 36 14 13").get(0);
    assertEquals(30L, r.get("determinations_fully_favorable"));
    assertEquals(3L, r.get("determinations_partially_favorable"));
    assertNull(r.get("determinations_adverse"));
    assertNull(r.get("service_determinations_adverse"));
    assertEquals(4L, r.get("claim_determinations_adverse"));
    assertEquals(37L, r.get("determinations_total"));
    assertEquals(9L, r.get("determinations_withdrawn"));
    assertNull(r.get("determinations_dismissed"));
    assertEquals(13L, r.get("reconsiderations_timely"));
    assertEquals(2L, r.get("reconsiderations_adverse"));
  }

  @Test void layout2019SumsRequesterGroups() throws IOException {
    StringBuilder h = new StringBuilder();
    StringBuilder v = new StringBuilder();
    int n = 1;
    for (String p : new String[] {"DET", "REC"}) {
      for (String o : new String[] {"FULLFAV", "PARTFAV", "ADV"}) {
        for (String k : new String[] {"REP_SERV", "NCP_SERV", "REP_CLAIM", "NCP_CLAIM"}) {
          h.append(p).append('_').append(k).append('_').append(o).append(' ');
          v.append(n++).append(' ');
        }
      }
      h.append(p).append("_WITHDRAWN ").append(p).append("_DISMISSED ");
      v.append("1 2 ");
    }
    h.append("DET_ISSUED TOTAL_REC_MADE");
    v.append("78 222");
    Map<String, Object> r = parse(2019, KEYS + h, v.toString()).get(0);
    assertEquals(3L, r.get("service_determinations_fully_favorable"));
    assertEquals(7L, r.get("claim_determinations_fully_favorable"));
    assertEquals(10L, r.get("determinations_fully_favorable"));
    assertEquals(2L, r.get("determinations_dismissed"));
    assertNull(r.get("determinations_timely"));
    assertEquals(78L, r.get("determinations_total"));
  }

  @Test void missingHeaderWrongYearAndStrayTextFail() {
    assertThrows(IllegalStateException.class,
        () -> parse(2013, KEYS + "DET_FULLY_FAVORABLE", "1"));
    String h = KEYS + "DET_FULLY_FAVORABLE DET_PARTIALLY_FAVORABLE DET_ADVERSE "
        + "RECON_FULLY_FAVORABLE RECON_PARTIALLY_FAVORABLE RECON_ADVERSE";
    assertThrows(NumberFormatException.class, () -> parse(2013, h, "1 2 N/A 3 4 5"));
    assertThrows(IllegalStateException.class, () -> MaDeterminationsTransformer.parse(
        new ByteArrayInputStream((h.replace(' ', '\t') + "\nH1\tA\t2012\tQ1\t1\t2\t3\t4\t5\t6\n")
            .getBytes(StandardCharsets.UTF_8)), 2013));
  }

  @Test void picksTheDeterminationsEntryAcrossNamingStyles() {
    assertTrue(MaDeterminationsTransformer.isDeterminations(
        "Part C Organization Determinations and Reconsiderations_PUF_2013.txt"));
    assertTrue(MaDeterminationsTransformer.isDeterminations("DET_RECON_PUF_2021.txt"));
    assertFalse(MaDeterminationsTransformer.isDeterminations("DR_Reopen_PUF_2021.txt"));
    assertFalse(MaDeterminationsTransformer.isDeterminations(
        "Part D Coverage Determinations and Redeterminations_PUF_2016.txt"));
  }
}
