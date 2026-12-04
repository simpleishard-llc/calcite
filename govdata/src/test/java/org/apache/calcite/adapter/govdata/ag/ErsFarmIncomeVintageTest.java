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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the ERS farm income release (vintage) readers. */
@Tag("unit")
public class ErsFarmIncomeVintageTest {

  private static final String HEADER = "Year,artificialKey,VariableDescriptionTotal,"
      + "VariableDescriptionPart1,VariableDescriptionPart2,Amount,unit_desc,PublicationDate\n";

  private static List<Map<String, Object>> read(String csv) throws IOException {
    Iterator<Map<String, Object>> it = ErsFarmIncomeReleasesProvider.rows(
        new BufferedReader(new StringReader(csv)), "2015-11-24", "november-24-2015-release.csv");
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      rows.add(it.next());
    }
    return rows;
  }

  @Test void listsReleasesByDateFromFileNames() throws IOException {
    Map<String, String> releases = ErsFarmIncomeReleaseIndex.parse(
        "<a href=\"/media/30472/december-2-2026-release.zip\">a</a>"
            + "<a href=\"/media/29613/february-7-2018-release-revised-july-17-2018.zip\">b</a>"
            + "<a href=\"/media/29614/november-29-2017-release.csv\">c</a>"
            + "<a href=\"/media/20807/ers-farm-income-and-wealth-statistics-data-archive.zip\">d</a>");
    assertEquals("[2026-12-02, 2018-02-07, 2017-11-29]", releases.keySet().toString());
    assertEquals("https://www.ers.usda.gov/media/29614/november-29-2017-release.csv",
        releases.get("2017-11-29"));
  }

  @Test void rejectsAnUnrecognisedReleaseName() {
    assertThrows(IOException.class, () -> ErsFarmIncomeReleaseIndex.parse(
        "<a href=\"/media/1/latest-release.zip\">a</a>"));
  }

  @Test void readsStateFromKeyAndDropsIdenticalRepeats() throws IOException {
    String row = "2014,FIAAKNTFI--P,Net farm income,Net income,Farm income,-26363,"
        + "\"$1,000  \",";
    List<Map<String, Object>> rows =
        read(HEADER + row + "Data as of A\n" + row + "Data as of B\n");
    assertEquals(1, rows.size());
    assertEquals("AK", rows.get(0).get("state"));
    assertEquals("$1,000", rows.get(0).get("unit_desc"));
    assertEquals(-26363d, rows.get(0).get("amount"));
    assertEquals("Data as of A", rows.get(0).get("publication_date"));
    assertNull(rows.get(0).get("gdp_deflator"));
  }

  @Test void failsOnRepeatsThatDisagree() {
    String start = "2014,FIAAKNTFI--P,Net farm income,Net income,Farm income,";
    assertThrows(RuntimeException.class,
        () -> read(HEADER + start + "1,Ratio,A\n" + start + "2,Ratio,A\n"));
  }

  @Test void readsTheForecastArchive() throws IOException {
    List<Map<String, Object>> rows = ErsFarmIncomeForecastHistoryProvider.parse(new BufferedReader(
        new StringReader("year,release_year,release_month,release_number,item,amount,"
            + "item_description,unit_desc,source\n"
            + "2026,2026,sep,2,nfi,158353790,Net farm income,\"$1,000\",CSV\n"
            + "1974,1977,aug,11,nci,,Net cash income,\"$1,000\",\n")));
    assertEquals(9, rows.get(0).get("release_month"));
    assertEquals(158353790d, rows.get(0).get("amount"));
    assertNull(rows.get(1).get("amount"));
    assertNull(rows.get(1).get("source_publication"));
  }
}
