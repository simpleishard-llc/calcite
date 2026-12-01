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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link NcuaFinancialsTransformer}. */
@Tag("unit")
class NcuaFinancialsTransformerTest {

  private static final String FOICU = "\"CU_NUMBER\",\"CYCLE_DATE\",\"JOIN_NUMBER\",\"CU_TYPE\",\"CU_NAME\","
      + "\"CITY\",\"STATE\",\"ZIP_CODE\",\"YEAR_OPENED\",\"Peer_Group\"\n"
      + "68628,6/30/2026 0:00:00,15949,\"2\",\"FAMILY, SAVINGS\",\"GADSDEN\",\"AL\",\"35901\",1950,6\n";

  private static final String FS220 = "\"CU_NUMBER\",\"CYCLE_DATE\",\"JOIN_NUMBER\",\"Acct_010\",\"ACCT_013\","
      + "\"ACCT_018\",\"ACCT_025A\",\"ACCT_025B\",\"ACCT_083\",\"ACCT_550\"\n"
      + "68628,6/30/2026 0:00:00,15949,1176397278.00,999000000,999633401,50000,968414217,78572,32634.55\n";

  private static final String FS220A = "\"CU_NUMBER\",\"CYCLE_DATE\",\"JOIN_NUMBER\",\"Acct_997\",\"Acct_998\"\n"
      + "68628,6/30/2026 0:00:00,15949,104232642,886\n";

  private static byte[] zip(String... namesAndContents) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes)) {
      for (int i = 0; i < namesAndContents.length; i += 2) {
        out.putNextEntry(new ZipEntry(namesAndContents[i]));
        out.write(namesAndContents[i + 1].getBytes(StandardCharsets.ISO_8859_1));
        out.closeEntry();
      }
    }
    return bytes.toByteArray();
  }

  private static List<Map<String, Object>> parse(byte[] zip, int year, int quarter)
      throws IOException {
    return NcuaFinancialsTransformer.parseZip(new ByteArrayInputStream(zip), year, quarter);
  }

  @Test void joinsTheThreeMembersWhateverTheirCaseAndDirectory() throws IOException {
    List<Map<String, Object>> rows =
        parse(zip("a/b/foicu.txt", FOICU, "Readme.txt", "x", "a/b/FS220A.txt", FS220A,
            "a/b/fs220.txt", FS220), 2026, 2);

    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("2026-06", row.get("cycle"));
    assertEquals(68628L, row.get("cu_number"));
    assertEquals("FAMILY, SAVINGS", row.get("cu_name"));
    assertEquals("AL", row.get("state_abbr"));
    assertEquals(2, row.get("charter_type_code"));
    assertEquals(6, row.get("peer_group"));
    assertEquals(1176397278.0, row.get("total_assets"));
    assertEquals(78572L, row.get("members"));
    assertEquals(104232642.0, row.get("net_worth"));
    assertEquals(32634.55, row.get("charge_offs_ytd"));
    assertEquals(8.86, (Double) row.get("net_worth_ratio_pct"), 1e-9);
    assertNull(row.get("rssd_id"));
    assertNull(row.get("net_income_ytd"));
  }

  @Test void joinsOnJoinNumberWhenTheProfileHasTheFormerCharterNumber() throws IOException {
    List<Map<String, Object>> rows =
        parse(zip("FOICU.txt", FOICU.replace("\n68628,", "\n61627,"), "FS220.txt", FS220,
            "FS220A.txt", FS220A), 2026, 2);

    assertEquals(68628L, rows.get(0).get("cu_number"));
    assertEquals(15949L, rows.get(0).get("join_number"));
    assertEquals("FAMILY, SAVINGS", rows.get(0).get("cu_name"));
  }

  @Test void rejectsAFileForAnotherQuarter() throws IOException {
    byte[] zip = zip("FOICU.txt", FOICU, "FS220.txt", FS220, "FS220A.txt", FS220A);
    assertThrows(IOException.class, () -> parse(zip, 2026, 1));
    assertThrows(IOException.class, () -> parse(zip, 2025, 2));
  }

  @Test void rejectsAMissingMemberAccountOrJoinRow() throws IOException {
    assertThrows(IOException.class,
        () -> parse(zip("FOICU.txt", FOICU, "FS220.txt", FS220), 2026, 2));
    assertThrows(IOException.class,
        () -> parse(zip("FOICU.txt", FOICU, "FS220.txt", FS220.replace("ACCT_083", "ACCT_X"),
            "FS220A.txt", FS220A), 2026, 2));
    assertThrows(IOException.class,
        () -> parse(zip("FOICU.txt", FOICU, "FS220.txt", FS220, "FS220A.txt",
            FS220A.replace(",15949,", ",1,")), 2026, 2));
  }

  @Test void rejectsAFractionalCount() throws IOException {
    byte[] zip = zip("FOICU.txt", FOICU, "FS220.txt", FS220.replace(",78572,", ",78572.5,"),
        "FS220A.txt", FS220A);
    assertThrows(ArithmeticException.class, () -> parse(zip, 2026, 2));
  }

  @Test void derivesEachPublishedFileName() {
    assertEquals("data-apps/QCR199403.zip", NcuaFinancialsTransformer.zipPath(1994, 1));
    assertEquals("data-apps/QCR201006.Zip", NcuaFinancialsTransformer.zipPath(2010, 2));
    assertEquals("data-apps/QCR201009.zip", NcuaFinancialsTransformer.zipPath(2010, 3));
    assertEquals("data-apps/QCR201012.Zip", NcuaFinancialsTransformer.zipPath(2010, 4));
    assertEquals("data-apps/5300Data0613Final.zip",
        NcuaFinancialsTransformer.zipPath(2013, 2));
    assertEquals("data-apps/QCR201503.zip", NcuaFinancialsTransformer.zipPath(2015, 1));
    assertEquals("analysis/Call-Report-Data-2015-06.zip",
        NcuaFinancialsTransformer.zipPath(2015, 2));
    assertEquals("analysis/call-report-data-2026-06.zip",
        NcuaFinancialsTransformer.zipPath(2026, 2));
  }

  @Test void toleratesAMissingZipOnlyInsideThePublicationWindow() {
    assertTrue(NcuaFinancialsTransformer.awaitingPublication(2026, 3,
        LocalDate.of(2026, 12, 1)));
    assertTrue(NcuaFinancialsTransformer.awaitingPublication(2026, 4,
        LocalDate.of(2026, 12, 1)));
    assertFalse(NcuaFinancialsTransformer.awaitingPublication(2026, 2,
        LocalDate.of(2026, 12, 1)));
  }
}
