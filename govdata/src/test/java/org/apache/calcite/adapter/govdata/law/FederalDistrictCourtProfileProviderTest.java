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

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parses the published June 2026 district profile workbook. */
@Tag("unit")
class FederalDistrictCourtProfileProviderTest {

  private static List<Map<String, Object>> parse(LocalDate period) throws IOException {
    try (InputStream in = FederalDistrictCourtProfileProviderTest.class
        .getResourceAsStream("/law/district-profile-2026-06-30.xlsx")) {
      assertNotNull(in);
      return FederalDistrictCourtProfileProvider.parse(in, period);
    }
  }

  @Test void latestPeriodOfEveryDistrict() throws IOException {
    List<Map<String, Object>> rows = parse(LocalDate.of(2026, 6, 30));
    assertEquals(94, rows.size());
    long filings = 0;
    long over = 0;
    double judgeships = 0;
    Map<String, Object> maine = null;
    for (Map<String, Object> row : rows) {
      filings += (Long) row.get("filings");
      over += (Long) row.get("civil_cases_over_3_years");
      judgeships += (Double) row.get("authorized_judgeships");
      if ("ME".equals(row.get("district_code"))) {
        maine = row;
      }
    }
    // The workbook's own National sheet.
    assertEquals(458756L, filings);
    assertEquals(125478L, over);
    assertEquals(677.0, judgeships, 0.001);
    assertNotNull(maine);
    assertEquals(878L, maine.get("filings"));
    assertEquals(293L, maine.get("filings_per_judgeship"));
    assertEquals(24L, maine.get("civil_cases_over_3_years"));
    assertEquals(4.3, maine.get("civil_cases_over_3_years_pct"));
    assertEquals(6.4, maine.get("median_months_civil"));
    assertNull(maine.get("median_months_civil_to_trial"));
  }

  @Test void periodMustMatchTheLatestColumn() {
    assertThrows(IOException.class, () -> parse(LocalDate.of(2026, 9, 30)));
  }

  @Test void districtCodesMatchTableF2() throws IOException {
    LocalDate period = LocalDate.of(2026, 6, 30);
    assertEquals("NY,E", FederalDistrictCourtProfileProvider.districtCode("NEW YORK EASTERN",
        period));
    assertEquals("WV,N", FederalDistrictCourtProfileProvider.districtCode(
        "WEST VIRGINIA NORTHERN", period));
    assertEquals("DC", FederalDistrictCourtProfileProvider.districtCode("DISTRICT OF COLUMBIA",
        period));
    assertEquals("NMI", FederalDistrictCourtProfileProvider.districtCode("NORTHERN MARIANAS",
        period));
    assertThrows(IOException.class,
        () -> FederalDistrictCourtProfileProvider.districtCode("ATLANTIS EASTERN", period));
  }
}
