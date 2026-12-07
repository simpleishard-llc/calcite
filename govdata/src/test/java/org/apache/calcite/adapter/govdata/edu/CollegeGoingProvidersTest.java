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

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the college-going and immediate college enrollment providers. */
@Tag("unit")
class CollegeGoingProvidersTest {

  @TempDir File dir;

  private File zip(String name, String... entries) throws IOException {
    File file = new File(dir, name);
    try (OutputStream out = Files.newOutputStream(file.toPath());
         ZipOutputStream zip = new ZipOutputStream(out)) {
      for (int i = 0; i < entries.length; i += 2) {
        zip.putNextEntry(new ZipEntry(entries[i]));
        zip.write(entries[i + 1].getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
      }
    }
    return file;
  }

  @Test void institutionUniverseIsDegreeGrantingTitleIv() throws IOException {
    File hd = zip("hd.zip", "HD2022.csv", "﻿UNITID,FIPS,DEGGRANT,PSET4FLG,OPEFLAG\n"
        + "1,8,1,1,3\n"
        + "2,8,1,3,1\n"
        + "3,8,1,2,5\n"
        + "4,8,2,1,1\n");

    Map<Integer, Integer> institutions = StateCollegeGoingRatesProvider.readInstitutions(hd, 2022);

    assertEquals(2, institutions.size());
    assertEquals(Integer.valueOf(8), institutions.get(1));
    assertEquals(Integer.valueOf(8), institutions.get(2));
  }

  @Test void residenceSumsRevisedFileByHomeState() throws IOException {
    File ef = zip("ef.zip",
        "ef2022c.csv", "UNITID,EFCSTATE,EFRES02\n1,8,999\n",
        "ef2022c_rv.csv", "UNITID,EFCSTATE,EFRES02 \n"
            + "1, 8,100\n2, 8,40\n9, 8,7\n1,48,\n1,98,.\n");
    Map<Integer, Integer> institutions = new HashMap<Integer, Integer>();
    institutions.put(1, 8);
    institutions.put(2, 56);

    Map<Integer, StateCollegeGoingRatesProvider.Enrolled> enrolled =
        StateCollegeGoingRatesProvider.readResidence(ef, 2022, institutions);

    // unitid 9 is outside the universe; blank and "." counts add no state
    assertEquals(1, enrolled.size());
    assertEquals(140, enrolled.get(8).anyState);
    assertEquals(100, enrolled.get(8).inState);
  }

  @Test void graduatesComeFromTheRequestedClass() throws IOException {
    File workbook = new File(dir, "wiche.xlsx");
    try (XSSFWorkbook book = new XSSFWorkbook();
         OutputStream out = Files.newOutputStream(workbook.toPath())) {
      book.createSheet("Overview");
      Sheet data = book.createSheet("Data");
      write(data, 0, "Stabbr", "StateRegionUS", "ClassOf", "Grade", "RaceEthnicity",
          "SchoolSector", "Students", "ActualProjected");
      write(data, 1, "CO", "Colorado", "Class of 2022", "High school graduates", "Total/any",
          "Public (total, any)", "59862", "Reported/Actual");
      write(data, 2, "CO", "Colorado", "Class of 2022", "High school graduates", "Total/any",
          "Private (total, any)", "3415", "Projection");
      write(data, 3, "CO", "Colorado", "Class of 2022", "High school graduates", "Total/any",
          "Grand Total (public+private)", "63277",
          "Includes Reported/Actual and Projected Values");
      write(data, 4, "CO", "Colorado", "Class of 2012", "High school graduates", "Total/any",
          "Public (total, any)", "50087", "Reported/Actual");
      write(data, 5, "CO", "Colorado", "Class of 2022", "12th", "Total/any",
          "Public (total, any)", "1", "Reported/Actual");
      book.write(out);
    }

    Map<String, StateCollegeGoingRatesProvider.Graduates> graduates =
        StateCollegeGoingRatesProvider.readGraduates(workbook, 2022);

    assertEquals(Integer.valueOf(59862), graduates.get("CO").publicCount);
    assertEquals(Integer.valueOf(3415), graduates.get("CO").privateCount);
    assertEquals(Integer.valueOf(63277), graduates.get("CO").totalCount);
    assertEquals("partly_projected", graduates.get("CO").status);
  }

  @Test void aMissingStateFailsTheYear() {
    assertThrows(IOException.class, () ->
        StateCollegeGoingRatesProvider.toRows(2022,
            new HashMap<Integer, StateCollegeGoingRatesProvider.Enrolled>(),
            new HashMap<String, StateCollegeGoingRatesProvider.Graduates>()));
  }

  @Test void nationalTableReadsSexBlockOrderFromTheHeader() throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (XSSFWorkbook book = new XSSFWorkbook()) {
      Sheet sheet = book.createSheet("Digest 2025 Table 302.10");
      Row header = sheet.createRow(3);
      header.createCell(7).setCellValue("Total");
      header.createCell(13).setCellValue("Female");
      header.createCell(19).setCellValue("Male");
      write(sheet, 6, "1960", "1,679", "(44.5)", "756", "(32.3)", "923", "(30.1)",
          "45.1", "(2.16)", "---", "(†)", "---", "(†)",
          "37.9", "(2.85)", "---", "(†)", "---", "(†)",
          "54.0", "(3.23)", "---", "(†)", "---", "(†)");
      book.write(bytes);
    }

    List<Map<String, Object>> rows = ImmediateCollegeEnrollmentProvider.parse(
        new ByteArrayInputStream(bytes.toByteArray()), 2025);

    assertEquals(3, rows.size());
    assertEquals("female", rows.get(1).get("sex"));
    assertEquals(756.0, rows.get(1).get("recent_completers_thousands"));
    assertEquals(37.9, rows.get(1).get("college_enrollment_rate"));
    assertEquals("male", rows.get(2).get("sex"));
    assertEquals(54.0, rows.get(2).get("college_enrollment_rate"));
    assertNull(rows.get(2).get("two_year_rate"));
  }

  private static void write(Sheet sheet, int index, String... values) {
    Row row = sheet.createRow(index);
    for (int i = 0; i < values.length; i++) {
      row.createCell(i).setCellValue(values[i]);
    }
  }
}
