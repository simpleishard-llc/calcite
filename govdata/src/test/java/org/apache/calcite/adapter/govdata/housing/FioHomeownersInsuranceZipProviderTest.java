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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the workbook parsing of {@link FioHomeownersInsuranceZipProvider}. */
@Tag("unit")
class FioHomeownersInsuranceZipProviderTest {

  private static final String[] HEADER = {"ZIP Code", "Year", "Policy Decile Grouping",
      "Claim Frequency", "Claim Severity", "Loss Ratio", "Premiums Per Policy",
      "Nonrenewal Rate", "Nonpayment Cancellation Rate",
      "Other than Nonpayment Cancellation Rate"};

  @TempDir File dir;

  @Test void padsZipAndKeepsFullPrecision() throws IOException {
    File file = workbook(HEADER,
        new Double[] {1001d, 2018d, 8d, 0.047928262213976502, 11429.988416, -0.5,
            1319.6444559369199, 0.0092764378478664197, 0.0188, 0.0098},
        new Double[0]);

    List<Map<String, Object>> rows = FioHomeownersInsuranceZipProvider.parse(file);

    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("01001", row.get("zip"));
    assertEquals(2018, row.get("data_year"));
    assertEquals(8, row.get("policy_count_decile"));
    assertEquals(1319.6444559369199, row.get("premium_per_policy_usd"));
    assertEquals(0.047928262213976502, row.get("claim_frequency"));
    assertEquals(-0.5, row.get("paid_loss_ratio"));
  }

  @Test void failsOnPartlyFilledRow() throws IOException {
    File file = workbook(HEADER, new Double[] {1001d, 2018d, 8d, 0.04});

    assertThrows(IllegalStateException.class,
        () -> FioHomeownersInsuranceZipProvider.parse(file));
  }

  @Test void failsWhenAColumnIsRenamed() throws IOException {
    String[] header = HEADER.clone();
    header[6] = "Premium";
    File file = workbook(header, new Double[] {1001d, 2018d, 8d, 1d, 1d, 1d, 1d, 0d, 0d, 0d});

    assertThrows(IllegalStateException.class,
        () -> FioHomeownersInsuranceZipProvider.parse(file));
  }

  @Test void nullsTheRatesTexasDidNotReport() throws IOException {
    File file = workbook(HEADER,
        new Double[] {75001d, 2018d, 8d, 0.04, 100d, 0.5, 2000d, 0d, 0d, 0d});

    Map<String, Object> row = FioHomeownersInsuranceZipProvider.parse(file).get(0);

    assertNull(row.get("nonrenewal_rate"));
    assertNull(row.get("nonpayment_cancellation_rate"));
    assertNull(row.get("other_cancellation_rate"));
    assertEquals(2000d, row.get("premium_per_policy_usd"));
  }

  @Test void keepsGenuineZeroRatesOutsideTexas() throws IOException {
    File file = workbook(HEADER,
        new Double[] {74999d, 2018d, 8d, 0.04, 100d, 0.5, 2000d, 0d, 0d, 0d});

    assertEquals(0d,
        FioHomeownersInsuranceZipProvider.parse(file).get(0).get("nonrenewal_rate"));
  }

  @Test void failsWhenTexasCarriesARate() throws IOException {
    File file = workbook(HEADER,
        new Double[] {88501d, 2018d, 8d, 0.04, 100d, 0.5, 2000d, 0.01, 0d, 0d});

    assertThrows(IllegalStateException.class,
        () -> FioHomeownersInsuranceZipProvider.parse(file));
  }

  private File workbook(String[] header, Double[]... data) throws IOException {
    File file = new File(dir, "fio.xlsx");
    try (XSSFWorkbook wb = new XSSFWorkbook();
         OutputStream out = Files.newOutputStream(file.toPath())) {
      wb.createSheet("Metric Definitions").createRow(0).createCell(0).setCellValue("ignored");
      Sheet sheet = wb.createSheet(FioHomeownersInsuranceZipProvider.SHEET_NAME);
      Row head = sheet.createRow(0);
      for (int c = 0; c < header.length; c++) {
        head.createCell(c).setCellValue(header[c]);
      }
      for (int r = 0; r < data.length; r++) {
        Row row = sheet.createRow(r + 1);
        for (int c = 0; c < data[r].length; c++) {
          row.createCell(c).setCellValue(data[r][c]);
        }
      }
      wb.write(out);
    }
    return file;
  }
}
