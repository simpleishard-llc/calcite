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
package org.apache.calcite.adapter.govdata.fisheries;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the major-port table parser and provider. */
@Tag("unit")
class FisheriesPortLandingsTest {

  /** Lays out one table line; each side is words at fixed column positions. */
  private static List<FisheriesPortTable.Word> line(String left, String leftPrior,
      String leftCurrent, String right, String rightPrior, String rightCurrent) {
    List<FisheriesPortTable.Word> words = new ArrayList<FisheriesPortTable.Word>();
    side(words, 50, left, leftPrior, leftCurrent);
    side(words, 320, right, rightPrior, rightCurrent);
    return words;
  }

  private static void side(List<FisheriesPortTable.Word> words, float x, String name,
      String prior, String current) {
    if (name == null) {
      return;
    }
    float at = x;
    for (String w : name.split(" ")) {
      words.add(new FisheriesPortTable.Word(w, at, at + 5 * w.length()));
      at += 5 * w.length() + 3;
    }
    if (prior != null) {
      words.add(new FisheriesPortTable.Word(prior, x + 150, x + 170));
    }
    if (current != null) {
      words.add(new FisheriesPortTable.Word(current, x + 190, x + 210));
    }
  }

  private static List<List<FisheriesPortTable.Word>> table(int edition) {
    List<List<FisheriesPortTable.Word>> lines = new ArrayList<List<FisheriesPortTable.Word>>();
    String years = (edition - 1) + " " + edition;
    lines.add(line("Port " + years, null, null, "Port " + years, null, null));
    for (int i = 0; i < 20; i++) {
      String port = "Port " + (char) ('A' + i) + "ville, ME";
      lines.add(line(port, "10.5", "11.5", port, "$20.5", "$1,021.5"));
    }
    return lines;
  }

  @Test void readsBothListsAndPlacesLoneEntriesByPosition() throws IOException {
    List<List<FisheriesPortTable.Word>> lines = table(2017);
    lines.add(line("Grand Isle, LA", null, "18", "Seattle, WA", "26", "29"));
    lines.add(line("Valdez, AK", "—", "73.1", null, null, null));
    lines.add(line(null, null, null, "Naknek-King Salmon, AK", "N/A", "28"));
    lines.add(line("Notes: record Dutch Harbor, AK 777.2", null, null, null, null, null));
    FisheriesPortTable.Table t = FisheriesPortTable.parse(lines, 2017);

    assertEquals(22, t.pounds.size());
    assertEquals(22, t.dollars.size());
    assertNull(t.pounds.get("Grand Isle, LA").prior);
    assertEquals(new BigDecimal("18"), t.pounds.get("Grand Isle, LA").current);
    assertNull(t.pounds.get("Valdez, AK").prior);
    assertEquals("Naknek-King Salmon", t.dollars.get("Naknek, AK").publishedName);
    assertEquals(new BigDecimal("1021.5"), t.dollars.get("Port Aville, ME").current);
  }

  @Test void shortTableFails() {
    List<List<FisheriesPortTable.Word>> lines = table(2024).subList(0, 10);
    assertThrows(IOException.class, () -> FisheriesPortTable.parse(lines, 2024));
  }

  @Test void laterEditionRevisesAndImpossibleValueIsWithheld() {
    FisheriesPortTable.Table first = new FisheriesPortTable.Table();
    FisheriesPortTable.Table second = new FisheriesPortTable.Table();
    put(first.pounds, "Reedville", "VA", "301.5", "301.3");
    put(first.dollars, "Reedville", "VA", "63.9", "466.5");
    put(first.pounds, "Kodiak", "AK", "363.7", "299.1");
    put(second.pounds, "Kodiak", "AK", "299.2", "285.4");
    Map<Integer, FisheriesPortTable.Table> tables =
        new TreeMap<Integer, FisheriesPortTable.Table>();
    tables.put(2021, first);
    tables.put(2022, second);

    List<Map<String, Object>> rows = FisheriesPortLandingsProvider.rows(2021, tables);

    assertEquals(2, rows.size());
    assertNull(rows.get(0).get("dollars"));
    assertNotNull(rows.get(0).get("source_note"));
    assertEquals(301300000d, rows.get(0).get("pounds"));
    assertEquals(299200000d, rows.get(1).get("pounds"));
    assertEquals(2022, rows.get(1).get("pounds_report_year"));
  }

  private static void put(Map<String, FisheriesPortTable.Entry> list, String name, String state,
      String prior, String current) {
    FisheriesPortTable.Entry e = new FisheriesPortTable.Entry(name, state, new BigDecimal(prior),
        new BigDecimal(current));
    list.put(e.key(), e);
  }

  @Test void editionYearsComeFromEveryFileNameStyle() throws IOException {
    String[][] cases = {
        {"https://www.st.nmfs.noaa.gov/Assets/commercial/fus/fus99/1999-fus.pdf", "1999"},
        {"https://www.st.nmfs.noaa.gov/Assets/commercial/fus/fus14/documents/FUS2014.pdf", "2014"},
        {"/s3/dam-migration/fus2017-final5.pdf", "2017"},
        {"/s3/dam-migration/fus_2018_report.pdf", "2018"},
        {"/s3//2021-05/FUS2019-FINAL-webready-2.3.pdf?VersionId=null", "2019"},
        {"/s3/2022-05/Fisheries-of-the-United-States-2020-Report-FINAL.pdf", "2020"},
        {"/s3/2026-11/508edv2_fus-2024-final.pdf", "2024"}
    };
    for (String[] c : cases) {
      assertEquals(Integer.valueOf(c[1]), FisheriesPortLandingsProvider.editionYear(c[0]), c[0]);
    }
    assertEquals(1, FisheriesPortLandingsProvider.editions(
        "<a href=\"/s3/2026-11/508edv2_fus-2024-final.pdf\">x</a><a href=\"/s3/other.pdf\">y</a>")
        .size());
  }
}
