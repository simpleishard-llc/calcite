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

import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parser tests for the FSA nonpayment-rate and repayment-plan workbooks, on in-memory sheets. */
@Tag("unit")
public class FsaNonpaymentRatesTransformerTest {

  private static Sheet nonpaymentSheet(XSSFWorkbook wb, String title) {
    Sheet sheet = wb.createSheet("School-Level Nonpayment Rates");
    sheet.createRow(0).createCell(0).setCellValue(title);
    Row h = sheet.createRow(2);
    String[] heads = {"OPE ID", "School Name", "School Type", "State", "Total Borrowers Evaluated",
        "Nonpayment Rate"};
    for (int i = 0; i < heads.length; i++) {
      h.createCell(i).setCellValue(heads[i]);
    }
    Row a = sheet.createRow(3);
    a.createCell(0).setCellValue("001002");
    a.createCell(1).setCellValue("Alabama A&M");
    a.createCell(2).setCellValue("PUBLIC");
    a.createCell(3).setCellValue("AL");
    a.createCell(4).setCellValue(11500);
    a.createCell(5).setCellValue(0.34);
    Row b = sheet.createRow(4);
    b.createCell(0).setCellValue("043129");
    b.createCell(1).setCellValue("ICR Florida");
    b.createCell(2).setCellValue("PROPRIETARY");
    b.createCell(3).setCellValue("FL");
    b.createCell(4).setCellValue("<100");
    b.createCell(5).setCellValue("Not Calculated");
    return sheet;
  }

  @Test void numericAndRedactedCellsSplitIntoValueAndLabel() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      ArrayNode rows = FsaNonpaymentRatesTransformer.parse(
          nonpaymentSheet(wb, "Nonpayment Rates by Institution (as of November 2026)"));
      assertEquals(2, rows.size());
      assertEquals("2026-11-01", rows.get(0).get("as_of_date").asText());
      assertEquals("001002", rows.get(0).get("ope_id").asText());
      assertEquals(11500, rows.get(0).get("borrowers_evaluated").asLong());
      assertEquals(0.34, rows.get(0).get("nonpayment_rate").asDouble(), 1e-9);
      assertTrue(rows.get(0).get("nonpayment_rate_label").isNull());
      assertTrue(rows.get(1).get("borrowers_evaluated").isNull());
      assertEquals("<100", rows.get(1).get("borrowers_evaluated_label").asText());
      assertTrue(rows.get(1).get("nonpayment_rate").isNull());
      assertEquals("Not Calculated", rows.get(1).get("nonpayment_rate_label").asText());
    }
  }

  @Test void missingAsOfTitleFails() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = nonpaymentSheet(wb, "Nonpayment Rates by Institution");
      assertThrows(IllegalStateException.class, () -> FsaNonpaymentRatesTransformer.parse(sheet));
    }
  }

  @Test void repaymentPlanReadsHeaderOnRowFive() {
    FsaLoanPortfolioTransformer t = new FsaLoanPortfolioTransformer.RepaymentPlan();
    assertEquals(5, t.headerRow());
    assertEquals("save", FsaLoanPortfolioTransformer.statusCode("SAVE"));
    assertEquals("level_10_yrs_or_less",
        FsaLoanPortfolioTransformer.statusCode("Level:  10 Yrs or Less"));
    assertEquals("pay_as_you_earn", FsaLoanPortfolioTransformer.statusCode("Pay As You Earn*"));
  }
}
