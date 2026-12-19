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

import com.fasterxml.jackson.databind.JsonNode;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link FsaTitleIvLoanVolumeTransformer} and {@link FsaTitleIvFilePathResolver}. */
@Tag("unit")
public class FsaTitleIvLoanVolumeTest {

  private static void row(Sheet sheet, int r, Object... values) {
    Row row = sheet.createRow(r);
    for (int c = 0; c < values.length; c++) {
      if (values[c] instanceof Number) {
        row.createCell(c).setCellValue(((Number) values[c]).doubleValue());
      } else if (values[c] != null) {
        row.createCell(c).setCellValue((String) values[c]);
      }
    }
  }

  private static void sheet(Workbook wb, String name, String group, Object opeid, String type,
      Object... measures) {
    Sheet s = wb.createSheet(name);
    row(s, 0, "2012-2013 Award Year Direct Loan Volume by School");
    row(s, 4, null, null, null, null, null, group, null, null, null, null, "DL GRAD PLUS");
    row(s, 5, "OPE ID", "School", "State", "Zip Code", "School Type",
        "Recipients", "# of Loans Originated", "$ of Loans Originated",
        "# of Disbursements", "$ of Disbursements",
        "Recipients", "# of Loans Originated", "$ of Loans Originated",
        "# of Disbursements", "$ of Disbursements");
    Object[] values = new Object[15];
    System.arraycopy(new Object[] {opeid, "A School", "MA", 2139, type}, 0, values, 0, 5);
    System.arraycopy(measures, 0, values, 5, 10);
    row(s, 6, values);
  }

  private static byte[] workbook(String group) throws IOException {
    try (Workbook wb = new HSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      sheet(wb, "Quarterly Activity", group, 100200, "PRIVATE",
          1, 2, 3, 4, 5, " -", " -", " -", " -", " -");
      sheet(wb, "Award Year Summary", group, "00100200", "Private-Nonprofit",
          6, 7, 8, 9, 10, "-", "-", "-", "-", "-");
      wb.write(out);
      return out.toByteArray();
    }
  }

  @Test void mergesQuarterAndCumulativeAndDropsInactiveLoanTypes() throws IOException {
    com.fasterxml.jackson.databind.node.ArrayNode rows = new FsaTitleIvLoanVolumeTransformer()
        .parse(workbook("DL SUBSIDIZED- UNDERGRADUATE"), 2012);

    assertEquals(1, rows.size());
    JsonNode r = rows.get(0);
    assertEquals("00100200", r.get("opeid").asText());
    assertEquals("2012-2013", r.get("award_year").asText());
    assertEquals("subsidized_undergraduate", r.get("loan_type").asText());
    assertEquals("Private-Nonprofit", r.get("school_type").asText());
    assertEquals("02139", r.get("zip_code").asText());
    assertEquals(5L, r.get("disbursed_amount").asLong());
    assertEquals(10L, r.get("ytd_disbursed_amount").asLong());
    assertTrue(r.get("recipients").isNumber());
  }

  @Test void unknownLoanTypeGroupFails() {
    assertThrows(IllegalStateException.class,
        () -> new FsaTitleIvLoanVolumeTransformer().parse(workbook("DL NEW PLAN"), 2012));
  }

  @Test void workbookForAnotherAwardYearFails() {
    assertThrows(IllegalStateException.class,
        () -> new FsaTitleIvLoanVolumeTransformer().parse(workbook("DL SUBSIDIZED"), 2013));
  }

  @Test void filePathFollowsThePublishersThreeNamingEras() {
    assertEquals("DL_Dashboard_AY2013_2014_Q4.xls", FsaTitleIvFilePathResolver.path(2013, 4));
    assertEquals("fsawg/datacenter/library/DL_Dashboard_AY2017_2018_Q1.xls",
        FsaTitleIvFilePathResolver.path(2017, 1));
    assertEquals("fsawg/datacenter/library/dl-dashboard-ay2018-2019-q2.xls",
        FsaTitleIvFilePathResolver.path(2018, 2));
  }
}
