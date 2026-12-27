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

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parsing of the NASS Cost of Pollination CSV export and of the ESMIS release listing. */
@Tag("unit")
public class CostOfPollinationProviderTest {

  private static final String CSV =
      "2,\"t\",\"Cost of Pollination: Released December 11, 2026, by the National Agricultural "
      + "Statistics Service (NASS).\"\n"
      + "2,\"t\",\"Total Value of Pollination \u2013 Region 1: 2025\"\n"
      + "2,\"h\",\"Crop\",\"Paid\",\"Price per\",\"Colonies\",\"Price per\",\"Total value\"\n"
      + "2,\"d\",\"Tree fruit\",,,,,\n"
      + "2,\"d\",\"  Apple\",78600,41.8,48000,85.6,4109\n"
      + "2,\"d\",\"\",,,,,\n"
      + "2,\"d\",\"All other 1/\",5300,53.9,17500,86.6,1516\n"
      + "2,\"d\",\"Total\",191000,75.4,213700,84.1,17976\n"
      + "2,\"c\",\"\"\n"
      + "7,\"t\",\"Total Value of Pollination \u2013 Region 6 & 7: 2026\"\n"
      + "7,\"d\",\"Tree nuts\",,,,,\n"
      + "7,\"d\",\"  Almond\",1000000,200.5,2500000,81.2,203000\n"
      + "7,\"d\",\"  Pecan\",,,,,\n";

  @Test void rowsOfOneYear() throws IOException {
    List<Map<String, Object>> rows = CostOfPollinationProvider.parseCsv(CSV, 2025, "fixture");
    assertEquals(3, rows.size());
    Map<String, Object> apple = rows.get(0);
    assertEquals("2026-12-11", apple.get("release_date"));
    assertEquals("1", apple.get("region"));
    assertEquals("Tree fruit", apple.get("crop_group"));
    assertEquals("Apple", apple.get("crop"));
    assertEquals(78600.0, apple.get("paid_pollinated_acres"));
    assertEquals(4109.0, apple.get("total_value_1000_usd"));
    Map<String, Object> other = rows.get(1);
    assertEquals("All other", other.get("crop"));
    assertNull(other.get("crop_group"));
    assertEquals("Total", rows.get(2).get("crop"));
  }

  @Test void combinedRegionAndSuppressedCrop() throws IOException {
    List<Map<String, Object>> rows = CostOfPollinationProvider.parseCsv(CSV, 2026, "fixture");
    assertEquals(2, rows.size());
    assertEquals("6 & 7", rows.get(0).get("region"));
    assertEquals("Tree nuts", rows.get(0).get("crop_group"));
    assertNull(rows.get(1).get("price_per_acre"));
  }

  @Test void yearNotInReleaseGivesNoRows() throws IOException {
    assertTrue(CostOfPollinationProvider.parseCsv(CSV, 2020, "fixture").isEmpty());
  }

  @Test void unrecognisedValueFails() {
    String bad = "2,\"t\",\"Total Value of Pollination \u2013 Region 1: 2025\"\n"
        + "2,\"d\",\"  Apple\",(D),41.8,48000,85.6,4109\n";
    assertThrows(IOException.class,
        () -> CostOfPollinationProvider.parseCsv(
            "2,\"t\",\"Released May 1, 2026, by\"\n" + bad, 2025, "fixture"));
  }

  @Test void listingKeepsOnlyReleasesWithZip() throws IOException {
    String html = "<tbody><tr><td class=\"views-field views-field-release-date\">"
        + "<time datetime=\"2026-12-11T12:00:00Z\">x</time></td><td>"
        + "<a href=\"/sites/default/release-files/1/a.pdf\">pdf</a>"
        + "<a href=\"/sites/default/release-files/1/a.zip\">zip</a></td></tr>"
        + "<tr><td class=\"views-field views-field-release-date\">"
        + "<time datetime=\"2018-12-06T12:00:00Z\">x</time></td><td>"
        + "<a href=\"/sites/default/release-files/2/b.pdf\">pdf</a></td></tr></tbody>";
    List<CostOfPollinationProvider.Release> releases = CostOfPollinationProvider.parseListing(html);
    assertEquals(1, releases.size());
    assertEquals("https://esmis.nal.usda.gov/sites/default/release-files/1/a.zip",
        releases.get(0).zipUrl);
    assertEquals(2, CostOfPollinationProvider.rowCount(html));
    assertNull(CostOfPollinationProvider.parseListing("<html></html>"));
  }
}
