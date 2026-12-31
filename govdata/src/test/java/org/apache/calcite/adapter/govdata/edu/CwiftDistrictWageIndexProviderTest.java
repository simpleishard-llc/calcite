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
package org.apache.calcite.adapter.govdata.edu;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parsing of the NCES CWIFT district file. */
@Tag("unit")
class CwiftDistrictWageIndexProviderTest {

  private static final String HEADER = "LEAID\tLEA_NAME\tST_NAME\tLEA_CWIFTEST\tLEA_CWIFTSE\r\n";

  private static byte[] zip(String entry, String body) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes)) {
      out.putNextEntry(new ZipEntry("dir/EDGE_ACS_CWIFT2015_County.txt"));
      out.write("CNTY_FIPS\r\n".getBytes(StandardCharsets.ISO_8859_1));
      out.putNextEntry(new ZipEntry(entry));
      out.write(body.getBytes(StandardCharsets.ISO_8859_1));
    }
    return bytes.toByteArray();
  }

  @Test void readsTheDistrictFileAndItsBoundaryYear() throws IOException {
    byte[] data = zip("dir/CWIFT2015_LEA1314.txt",
        HEADER + "3500001\tEspa\u00f1ola Public Schools\tNew Mexico\t0.832\t0.026\r\n");
    List<Map<String, Object>> rows =
        CwiftDistrictWageIndexProvider.parseZip(new ByteArrayInputStream(data), 2015);
    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("3500001", row.get("leaid"));
    assertEquals(2015, row.get("year"));
    assertEquals(2013, row.get("lea_boundary_year"));
    assertEquals("Espa\u00f1ola Public Schools", row.get("lea_name"));
    assertEquals(0.832, row.get("cwift"));
    assertEquals(0.026, row.get("cwift_se"));
  }

  @Test void rejectsAChangedLayout() throws IOException {
    byte[] data = zip("EDGE_ACS_CWIFT2022_LEA2223.txt", "LEAID\tCWIFT\r\n0100001\t0.8\r\n");
    assertThrows(IOException.class, () ->
        CwiftDistrictWageIndexProvider.parseZip(new ByteArrayInputStream(data), 2022));
  }

  @Test void rejectsAZipWithoutADistrictFile() throws IOException {
    byte[] data = zip("readme.txt", "x");
    assertThrows(IOException.class, () ->
        CwiftDistrictWageIndexProvider.parseZip(new ByteArrayInputStream(data), 2022));
  }
}
