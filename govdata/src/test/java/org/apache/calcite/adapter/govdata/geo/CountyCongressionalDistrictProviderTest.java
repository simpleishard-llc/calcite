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
package org.apache.calcite.adapter.govdata.geo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the file parsing of {@link CountyCongressionalDistrictProvider}. */
@Tag("unit")
class CountyCongressionalDistrictProviderTest {

  private static final String OLD = "CONGRESSIONAL DISTRICTS BY COUNTY (NATIONAL)\n"
      + "State,County,Congressional District\n01,001,02\n01,003,01\n01,003,02\n";

  private static final String NEW_HEADER = "OID_CD118_20|GEOID_CD118_20|NAMELSAD_CD118_20|"
      + "AREALAND_CD118_20|AREAWATER_CD118_20|MTFCC_CD118_20|FUNCSTAT_CD118_20|OID_COUNTY_20|"
      + "GEOID_COUNTY_20|NAMELSAD_COUNTY_20|AREALAND_COUNTY_20|AREAWATER_COUNTY_20|"
      + "MTFCC_COUNTY_20|CLASSFP_COUNTY_20|FUNCSTAT_COUNTY_20|AREALAND_PART|AREAWATER_PART\n";

  private static String newRow(String cd, String county, String land, String water) {
    return "1|" + cd + "|CD|0|0|G5200|N|2|" + county + "|County|0|0|G4020|H1|A|" + land + "|"
        + water + "\n";
  }

  @Test void oldFileOneRowPerCountyAndDistrict() throws IOException {
    List<Map<String, Object>> rows = CountyCongressionalDistrictProvider.parseOld(OLD, 116);
    assertEquals(3, rows.size());
    Map<String, Object> r = rows.get(2);
    assertEquals(116, r.get("congress"));
    assertEquals("01003", r.get("county_fips"));
    assertEquals("01", r.get("state_fips"));
    assertEquals("0102", r.get("cd_fips"));
    assertEquals("02", r.get("district"));
    assertNull(r.get("county_land_area_in_cd_sqm"));
  }

  @Test void oldFileRejectsWrongTitleAndBadCodes() {
    assertThrows(IOException.class,
        () -> CountyCongressionalDistrictProvider.parseOld("OTHER\nx\n", 113));
    assertThrows(IOException.class, () -> CountyCongressionalDistrictProvider.parseOld(
        OLD.replace("01,001,02", "01,01,02"), 113));
  }

  @Test void newFileKeepsAreasAndSkipsPlaceholder() throws IOException {
    String text = "\uFEFF" + NEW_HEADER + newRow("0101", "01003", "4117656199", "1132956041")
        + newRow("0200", "02013", "5", "6") + newRow("09ZZ", "09001", "0", "302385073");
    List<Map<String, Object>> rows = CountyCongressionalDistrictProvider.parseNew(text, 118);
    assertEquals(2, rows.size());
    assertEquals("0101", rows.get(0).get("cd_fips"));
    assertEquals("01003", rows.get(0).get("county_fips"));
    assertEquals(Long.valueOf(4117656199L), rows.get(0).get("county_land_area_in_cd_sqm"));
    assertEquals(Long.valueOf(1132956041L), rows.get(0).get("county_water_area_in_cd_sqm"));
    assertEquals("00", rows.get(1).get("district"));
  }

  @Test void newFileRejectsStateMismatchAndMissingColumn() {
    assertThrows(IOException.class, () -> CountyCongressionalDistrictProvider.parseNew(
        NEW_HEADER + newRow("0201", "01003", "1", "1"), 118));
    assertThrows(IOException.class, () -> CountyCongressionalDistrictProvider.parseNew(
        "A|B\n1|2\n", 118));
  }
}
