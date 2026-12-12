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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the per-document to per-state-year aggregation of {@link StateRegDataProvider}. */
@Tag("unit")
class StateRegDataProviderTest {

  private static final String HEADER = "jurisdiction_name,date_collected,document_reference,"
      + "document_name,agency_name,parent_agency_name,cluster_name,document_id,restrictions,words,"
      + "shall,must,may_not,prohibited,required\n";

  @TempDir File dir;

  private File zip(String... namesAndContents) throws IOException {
    File f = new File(dir, "t.zip");
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
      for (int i = 0; i < namesAndContents.length; i += 2) {
        z.putNextEntry(new ZipEntry(namesAndContents[i]));
        z.write(namesAndContents[i + 1].getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
      }
    }
    return f;
  }

  @Test void sumsDocumentsPerStateAndYearAndKeepsLatestDate() throws IOException {
    String csv = HEADER
        + "Alaska,2026-08-18,\"Title 1, Chapter 1\",Title 1,a,,c,1,10,100,6,2,1,1,0\n"
        + "Alaska,2026-08-21,\"Title 2\",Title 2,a,,c,2,2,20,1,1,0,0,0\n"
        + "\"District of Columbia\",2026-08-18,x,y,a,,c,3,5,50,5,0,0,0,0\n";
    File z = zip("R-8-0/data_by_year/2026_regulation_restrictions.csv", csv,
        "R-8-0/data/alaska/alaska_restrictions.csv", csv);
    Map<String, StateRegDataProvider.Totals> m =
        StateRegDataProvider.aggregateZip(z, "regulation", "t");
    assertEquals(2, m.size());
    Map<String, Object> ak = m.get("Alaska|2026").toRow();
    assertEquals("AK", ak.get("state_abbr"));
    assertEquals("2026-08-21", ak.get("snapshot_date"));
    assertEquals(2L, ak.get("document_count"));
    assertEquals(12L, ak.get("restrictions"));
    assertEquals(120L, ak.get("words"));
    assertEquals("DC", m.get("District of Columbia|2026").toRow().get("state_abbr"));
  }

  @Test void readsPerStateFilesWhenThereIsNoByYearDirectory() throws IOException {
    String csv = HEADER + "Ohio,2019-03-06,x,y,a,,c,1,7,70,7,0,0,0,0\n";
    File z = zip("D/data/ohio/ohio_restrictions.csv", csv,
        "D/data/ohio/ohio_industry.csv", "document_id,label,probability\n1,5,1.0\n");
    assertEquals(7L, StateRegDataProvider.aggregateZip(z, "regulation", "t")
        .get("Ohio|2019").toRow().get("restrictions"));
  }

  @Test void statutesAreSeparatedFromRegulations() throws IOException {
    String csv = HEADER + "Ohio,2023-03-06,x,y,a,,c,1,7,70,7,0,0,0,0\n";
    File z = zip("D/data_by_year/2023_statute_restrictions.csv", csv);
    assertThrows(IOException.class,
        () -> StateRegDataProvider.aggregateZip(z, "regulation", "t"));
    assertEquals(1, StateRegDataProvider.aggregateZip(z, "statute", "t").size());
  }

  @Test void unknownJurisdictionFails() throws IOException {
    File z = zip("D/data_by_year/2023_statute_restrictions.csv",
        HEADER + "Atlantis,2023-03-06,x,y,a,,c,1,7,70,7,0,0,0,0\n");
    assertThrows(IOException.class, () -> StateRegDataProvider.aggregateZip(z, "statute", "t"));
  }

  private static final String RELEASE_HEADER = "state,corpus,observation_year,document_id,"
      + "date_collected,restrictions,words,shall,must,may_not,prohibited,required\n";

  @Test void readsReleaseFormatAndSkipsUndatedStateYears() throws IOException {
    String csv = RELEASE_HEADER
        + "new_york,regulation,2026,1,2026-05-07,10.5,100,6,2,1,1,0\n"
        + "new_york,regulation,2026,2,2026-05-09,2,20,1,1,0,0,0\n"
        + "district_of_columbia,regulation,2025,3,2025-05-07,5,50,5,0,0,0,0\n"
        + "arkansas,regulation,2024,4,,7,70,7,0,0,0,0\n";
    File z = zip("R/regulations.csv", csv, "R/build/documents/2026/regulation/new_york.csv.gz", "x");
    Map<String, StateRegDataProvider.Totals> m =
        StateRegDataProvider.aggregateZip(z, "regulation", "t");
    assertEquals(2, m.size());
    Map<String, Object> ny = m.get("New York|2026").toRow();
    assertEquals("NY", ny.get("state_abbr"));
    assertEquals("2026-05-09", ny.get("snapshot_date"));
    assertEquals(2L, ny.get("document_count"));
    assertEquals(13L, ny.get("restrictions"));
    assertEquals("DC", m.get("District of Columbia|2025").toRow().get("state_abbr"));
    assertThrows(IOException.class, () -> StateRegDataProvider.aggregateZip(z, "statute", "t"));
  }
}
