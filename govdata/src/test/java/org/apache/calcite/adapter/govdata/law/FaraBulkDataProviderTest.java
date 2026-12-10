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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.govdata.GovDataException;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link FaraBulkDataProvider}'s parsing of the FARA bulk XML. */
@Tag("unit")
public class FaraBulkDataProviderTest {

  @TempDir File dir;

  private List<Map<String, Object>> rows(String table, String body) throws IOException {
    File file = new File(dir, "fara.xml");
    // Windows-1252 bytes under a declaration that names no encoding, as the source publishes.
    Files.write(file.toPath(),
        ("<?xml version=\"1.0\"?>\n<ROOT>" + body + "</ROOT>")
            .getBytes(Charset.forName("windows-1252")));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Iterator<Map<String, Object>> it = FaraBulkDataProvider.stream(table, file, null);
    while (it.hasNext()) {
      rows.add(it.next());
    }
    return rows;
  }

  private static String principal(String number, String name, String extra) {
    return "<ROW><Foreign_principal>" + name + "</Foreign_principal>"
        + "<FP_registration_date>03/25/2024</FP_registration_date>"
        + "<Country_location_represented>QATAR</Country_location_represented>"
        + "<Registration_number>" + number + "</Registration_number>" + extra + "</ROW>";
  }

  @Test void mapsElementsAndNumbersRepeatedRegistrations() throws IOException {
    List<Map<String, Object>> rows = rows("fara_foreign_principals",
        principal("7383", "NGO “Free &amp; Faithful\"", "<Zip> 23294</Zip>")
            + principal("7383", "Embassy of Qatar", "")
            + principal("6399", "Mr. Hikmat Kareem", ""));
    assertEquals(3, rows.size());
    assertEquals("NGO “Free & Faithful\"", rows.get(0).get("foreign_principal"));
    assertEquals(7383, rows.get(0).get("registration_number"));
    assertEquals("2024-03-25", rows.get(0).get("principal_registration_date"));
    assertEquals("QATAR", rows.get(0).get("country"));
    assertEquals("23294", rows.get(0).get("zip"));
    assertNull(rows.get(0).get("principal_termination_date"));
    assertEquals(1, rows.get(0).get("record_seq"));
    assertEquals(2, rows.get(1).get("record_seq"));
    assertEquals(1, rows.get(2).get("record_seq"));
  }

  @Test void documentWithoutOnlineCopyHasNoUrl() throws IOException {
    String row = "<ROW><CDATE_STAMPED>01/31/2008</CDATE_STAMPED>"
        + "<REGISTRATION_NUMBER>2469</REGISTRATION_NUMBER>"
        + "<DOCUMENT_TYPE>Short-Form</DOCUMENT_TYPE>";
    List<Map<String, Object>> rows = rows("fara_registrant_documents",
        row + "<URL>" + FaraBulkDataProvider.OFFLINE_DOCUMENT + "</URL></ROW>"
            + row + "<URL>https://efile.fara.gov/docs/2469-Short-Form-1.pdf</URL></ROW>");
    assertNull(rows.get(0).get("document_url"));
    assertEquals("https://efile.fara.gov/docs/2469-Short-Form-1.pdf",
        rows.get(1).get("document_url"));
  }

  @Test void unmappedElementFails() {
    assertThrows(GovDataException.class,
        () -> rows("fara_foreign_principals", principal("1", "x", "<New_field>y</New_field>")));
  }

  @Test void badDateFails() {
    assertThrows(GovDataException.class,
        () -> rows("fara_foreign_principals",
            principal("1", "x", "<FP_termination_date>02/30/2024</FP_termination_date>")));
  }

  @Test void emptyFileFails() {
    assertThrows(GovDataException.class, () -> rows("fara_foreign_principals", ""));
  }
}
