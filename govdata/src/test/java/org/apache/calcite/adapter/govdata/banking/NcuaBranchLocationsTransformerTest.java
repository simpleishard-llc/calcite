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

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the NCUA branch file parsing and quarter discovery. */
@Tag("unit")
class NcuaBranchLocationsTransformerTest {

  private static final String HEADER = "\"CU_NUMBER\",\"SiteId\",\"PhysicalAddressLine1\","
      + "\"PhysicalAddressLine2\",\"PhysicalAddressCity\",\"PhysicalAddressStateCode\"\r\n";

  private static List<Map<String, Object>> parse(String body) throws IOException {
    Iterator<Map<String, Object>> rows = new NcuaBranchLocationsTransformer().parseMember(
        new StringReader(HEADER + body), "2013-06", "test");
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    while (rows.hasNext()) {
      out.add(rows.next());
    }
    return out;
  }

  @Test void repeatedRecordYieldsOneRow() throws IOException {
    String record = "12,46806,\"300 Wethersfield Ave\",\"\",\"Hartford\",\"CT\"\r\n";
    String other = "12,46800,\"927 Farmington Ave\",\"\",\"West Hartford\",\"CT\"\r\n";
    assertEquals(2, parse(record + other + record).size());
  }

  @Test void displacedQuoteIsRepaired() throws IOException {
    List<Map<String, Object>> rows = parse(
        "14692,40231,\"2372 Saint Claude Ave,\"\",\"New Orleans\",\"LA\"\r\n"
            + "12,46800,\"927 Farmington Ave\",\"\",\"West Hartford\",\"CT\"\r\n");
    assertEquals(2, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("2372 Saint Claude Ave", row.get("address"));
    assertEquals("New Orleans", row.get("city"));
    assertEquals("LA", row.get("state_abbr"));
  }

  @Test void wrongFieldCountFails() {
    assertThrows(RuntimeException.class, () -> parse("12,46806,\"300 Wethersfield Ave\"\r\n"));
  }

  private static String link(String path) {
    return "<a href=\"/files/publications/" + path + "\">zip</a>";
  }

  @Test void cyclesComeFromEveryFileNameForm() {
    String html = link("analysis/call-report-data-2026-06.zip")
        + link("analysis/Call-Report-Data-2015-06.zip") + link("data-apps/QCR201012.Zip")
        + link("data-apps/5300Data0613Final.zip") + link("data-apps/QCR201006.Zip");
    assertEquals(Arrays.asList("2010-12", "2013-06", "2015-06", "2026-06"),
        NcuaBranchCycleDimensionResolver.cycles(html));
  }

  @Test void renamedRecentQuarterFails() {
    assertThrows(IllegalStateException.class,
        () -> NcuaBranchCycleDimensionResolver.cycles(link("data-apps/QCR202609.zip")));
  }

  @Test void unrecognisedFileNameFails() {
    assertThrows(IllegalStateException.class,
        () -> NcuaBranchCycleDimensionResolver.cycles(
            link("analysis/call-report-2026-09-final.zip")));
  }

  @Test void pageWithoutLinksFails() {
    assertThrows(IllegalStateException.class,
        () -> NcuaBranchCycleDimensionResolver.cycles("<html></html>"));
  }
}
