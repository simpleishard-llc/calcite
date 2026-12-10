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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Layout of ACF work participation Tables 1A and 3A, including footnoted pilot states. */
@Tag("unit")
class TanfWorkParticipationParseTest {

  private static final String[] LABELS = ("United States,Alabama,Alaska,Arizona,Arkansas,"
      + "California*,Colorado,Connecticut,Delaware,District of Col.,Florida,Georgia,Guam,Hawaii,"
      + "Idaho,Illinois,Indiana,Iowa,Kansas,Kentucky,Louisiana,Maine,Maryland,Massachusetts,"
      + "Michigan,Minnesota,Mississippi,Missouri,Montana,Nebraska,Nevada,New Hampshire,"
      + "New Jersey,New Mexico,New York,North Carolina,North Dakota,Ohio,Oklahoma,Oregon,"
      + "Pennsylvania,Puerto Rico,Rhode Island,South Carolina,South Dakota,Tennessee,Texas,Utah,"
      + "Vermont,Virgin Islands,Virginia,Washington,West Virginia,Wisconsin,Wyoming").split(",");

  private static void write(Sheet sheet, int rowNum, Object... values) {
    Row row = sheet.createRow(rowNum);
    for (int c = 0; c < values.length; c++) {
      if (values[c] instanceof Number) {
        row.createCell(c).setCellValue(((Number) values[c]).doubleValue());
      } else if (values[c] != null) {
        row.createCell(c).setCellValue((String) values[c]);
      }
    }
  }

  private static byte[] workbook(int jurisdictions) throws IOException {
    Workbook wb = new XSSFWorkbook();
    try {
      Sheet t1a = wb.createSheet("1A");
      Sheet t3a = wb.createSheet("3A");
      for (int i = 0; i < jurisdictions; i++) {
        String s = LABELS[i];
        if (s.endsWith("*")) {
          String nd = "no data";
          write(t1a, i, s, nd, nd, nd, nd, nd, nd, nd, nd);
          write(t3a, i, s, 372721, nd, nd, nd, 7172, s, nd, nd, nd);
        } else {
          write(t1a, i, s, 0.4, 0.1, "Yes", null, s, 0.5, 0.2, "No");
          write(t3a, i, s, 100, 20, 80, 30, 999, s, 5, 2, 1);
        }
      }
      write(t1a, jurisdictions, "*- Pilot state");
      write(t3a, jurisdictions, "*- Pilot state");
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      wb.write(out);
      return out.toByteArray();
    } finally {
      wb.close();
    }
  }

  @Test void keepsEveryRowPastAFootnotedPilotState() throws IOException {
    List<Map<String, Object>> rows =
        TanfWorkParticipationTransformer.parse(workbook(LABELS.length), 2025, "wpr.xlsx");
    assertEquals(55, rows.size());

    Map<String, Object> pilot = rows.get(5);
    assertEquals("CA", pilot.get("state_abbr"));
    assertEquals("California", pilot.get("state_name"));
    assertEquals(372721d, pilot.get("avg_families"));
    assertNull(pilot.get("all_families_rate"));
    assertNull(pilot.get("two_parent_met_target"));
    assertNull(pilot.get("avg_families_in_rate"));
    assertNull(pilot.get("avg_disregarded_sanction"));

    Map<String, Object> last = rows.get(54);
    assertEquals("WY", last.get("state_abbr"));
    assertEquals(0.5d, last.get("two_parent_rate"));
    assertEquals(Boolean.FALSE, last.get("two_parent_met_target"));
    assertEquals(30d, last.get("avg_participating_families"));
    assertEquals(5d, last.get("avg_disregarded_single_parent_under_1"));
    assertEquals(1d, last.get("avg_disregarded_tribal_work_program"));
  }

  @Test void throwsWhenATableStopsShortOfEveryJurisdiction() {
    assertThrows(IllegalStateException.class,
        () -> TanfWorkParticipationTransformer.parse(workbook(5), 2025, "wpr.xlsx"));
  }
}
