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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms the University of Minnesota Rural Health Research Center workbook
 * "County-Level Hospital-Based Obstetric Care Status" into one row per county and year for
 * {@code health.hospital_obstetric_status_county}.
 *
 * <p>The workbook has a documentation sheet and the data sheet ({@code county_OBstat_...}).
 * Columns are FIPS, County_Name, state, then one {@code AnyOB_YYYY} column per year holding 1 or
 * 0. The header row is read to find the year columns, and the load fails if a header, a FIPS code
 * or a flag value is not what the workbook documents.
 */
public class RhrcObstetricStatusTransformer extends EiaBulkXlsxTransformer {

  private static final Pattern DATA_SHEET = Pattern.compile("^county_OBstat_\\d{4}_\\d{4}$");
  private static final Pattern YEAR_HEADER = Pattern.compile("^AnyOB_(\\d{4})$");
  private static final Pattern FIPS = Pattern.compile("^\\d{5}$");
  private static final String[] LEADING_HEADERS = {"FIPS", "County_Name", "state"};
  private static final int MIN_COUNTIES = 3000;

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    String source = context.getUrl();
    Sheet sheet = null;
    for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
      if (DATA_SHEET.matcher(workbook.getSheetName(i)).matches()) {
        sheet = workbook.getSheetAt(i);
        break;
      }
    }
    if (sheet == null) {
      throw new IllegalStateException("no county_OBstat_YYYY_YYYY sheet in " + source);
    }
    Row header = sheet.getRow(0);
    if (header == null) {
      throw new IllegalStateException("data sheet has no header row in " + source);
    }
    for (int c = 0; c < LEADING_HEADERS.length; c++) {
      String h = cellString(header.getCell(c));
      if (h == null || !LEADING_HEADERS[c].equals(h.trim())) {
        throw new IllegalStateException("column " + c + " header is '" + h + "', expected '"
            + LEADING_HEADERS[c] + "' in " + source);
      }
    }
    int lastCol = header.getLastCellNum();
    int[] years = new int[lastCol];
    int yearCols = 0;
    for (int c = LEADING_HEADERS.length; c < lastCol; c++) {
      String h = cellString(header.getCell(c));
      Matcher m = h == null ? null : YEAR_HEADER.matcher(h.trim());
      if (m == null || !m.matches()) {
        throw new IllegalStateException("column " + c + " header is '" + h
            + "', expected AnyOB_YYYY in " + source);
      }
      years[c] = Integer.parseInt(m.group(1));
      yearCols++;
    }
    if (yearCols == 0) {
      throw new IllegalStateException("no AnyOB_YYYY columns in " + source);
    }

    ArrayNode out = MAPPER.createArrayNode();
    int counties = 0;
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String fips = row == null ? null : cellString(row.getCell(0));
      if (fips == null || fips.trim().isEmpty()) {
        continue;
      }
      fips = fips.trim();
      if (!FIPS.matcher(fips).matches()) {
        throw new IllegalStateException("FIPS '" + fips + "' is not 5 digits in row " + (r + 1)
            + " of " + source);
      }
      counties++;
      for (int c = LEADING_HEADERS.length; c < lastCol; c++) {
        Double flag = cellDouble(row.getCell(c));
        if (flag == null || (flag != 0.0 && flag != 1.0)) {
          throw new IllegalStateException("AnyOB flag '" + cellString(row.getCell(c))
              + "' is not 0 or 1 in row " + (r + 1) + " column " + c + " of " + source);
        }
        ObjectNode o = MAPPER.createObjectNode();
        o.put("county_fips", fips);
        o.put("state_fips", fips.substring(0, 2));
        o.put("county_name", cellString(row.getCell(1)).trim());
        o.put("state_name", cellString(row.getCell(2)).trim());
        o.put("year", years[c]);
        o.put("has_obstetric_services", flag == 1.0);
        out.add(o);
      }
    }
    if (counties < MIN_COUNTIES) {
      throw new IllegalStateException("expected at least " + MIN_COUNTIES + " counties, read "
          + counties + " in " + source);
    }
    LOGGER.debug("RHRC obstetric status: counties={} years={} rows={}", counties, yearCols,
        out.size());
    return out.toString();
  }
}
