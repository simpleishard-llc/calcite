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

/** Unit tests for {@link BhcFinancialsTransformer}. */
@Tag("unit")
class BhcFinancialsTransformerTest {

  private static final String HEADER = "RSSD9001^RSSD9999^RSSD9017^RSSD9130^RSSD9200^RSSD9220"
      + "^BHCK4150^BHCK2170^BHCK2948^BHCK3210^BHCK2122^BHCK3123^BHCK4107^BHCK4073^BHCK4074"
      + "^BHCK4230^BHCK4079^BHCK4093^BHCK4135^BHCK4217^BHCK4340";

  private static byte[] zip(String body) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ZipOutputStream zip = new ZipOutputStream(out);
    zip.putNextEntry(new ZipEntry("BHCF20250930.txt"));
    zip.write(body.getBytes(StandardCharsets.ISO_8859_1));
    zip.closeEntry();
    zip.close();
    return out.toByteArray();
  }

  private static List<Map<String, Object>> parse(String body) throws IOException {
    return BhcFinancialsTransformer.parseZip(new ByteArrayInputStream(zip(body)),
        "BHCF20250930.ZIP", 2025, 3);
  }

  @Test void fileNameIsTheQuarterEnd() {
    assertEquals("BHCF20250331.ZIP", BhcFinancialsTransformer.fileName(2025, 1));
    assertEquals("BHCF20250630.ZIP", BhcFinancialsTransformer.fileName(2025, 2));
    assertEquals("BHCF20250930.ZIP", BhcFinancialsTransformer.fileName(2025, 3));
    assertEquals("BHCF20251231.ZIP", BhcFinancialsTransformer.fileName(2025, 4));
  }

  @Test void missingFileIsPendingOnlyInsideThePublicationWindow() {
    assertTrue(BhcFinancialsTransformer.awaitingPublication(2025, 4, LocalDate.of(2026, 2, 1)));
    assertFalse(BhcFinancialsTransformer.awaitingPublication(2025, 4, LocalDate.of(2026, 6, 1)));
  }

  @Test void parsesRowsWithNullsForEmptyItems() throws IOException {
    String body = HEADER + "\n"
        + "1120754^20250930^WELLS FARGO & COMPANY^SAN FRANCISCO^CA^94105^205634^2062977000"
        + "^1879965000^181154000^948261000^13744000^64983000^29559000^35424000^2506000"
        + "^27192000^41237000^27215000^5171000^15976000\n"
        + "99^20250930^SMALL CO^TOWN^IA^50001^^100^90^10^50^1^5^2^3^0^1^2^1^1^1\n";
    List<Map<String, Object>> rows = parse(body);
    assertEquals(2, rows.size());
    Map<String, Object> wells = rows.get(0);
    assertEquals(1120754L, wells.get("rssd_id"));
    assertEquals("2025-09-30", wells.get("report_date"));
    assertEquals("WELLS FARGO & COMPANY", wells.get("legal_name"));
    assertEquals(205634L, wells.get("full_time_equivalent_employees"));
    assertEquals(41237000L, wells.get("noninterest_expense_ytd_thousands"));
    assertNull(rows.get(1).get("full_time_equivalent_employees"));
  }

  @Test void skipsCompaniesThatDoNotFileTheFrY9c() throws IOException {
    String body = HEADER + "\n"
        + "1^20250930^FILER^A^IA^1^10^100^90^10^50^1^5^2^3^0^1^2^1^1^1\n"
        + "2^20250930^SHORT FORM^B^IA^2^^^^^^^^^^^^^^^\n";
    List<Map<String, Object>> rows = parse(body);
    assertEquals(1, rows.size());
    assertEquals(1L, rows.get(0).get("rssd_id"));
  }

  @Test void rejectsAFileForAnotherQuarter() throws IOException {
    String body = HEADER + "\n1^20250630^A^B^IA^1^1^1^1^1^1^1^1^1^1^1^1^1^1^1^1\n";
    assertThrows(IOException.class, () -> parse(body));
  }

  @Test void rejectsAFileMissingAnItem() throws IOException {
    String body = "RSSD9001^RSSD9999\n1^20250930\n";
    assertThrows(IOException.class, () -> parse(body));
  }
}
