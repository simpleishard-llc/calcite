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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * California light-duty vehicle sales and zero-emission-vehicle (ZEV) share by county and
 * quarter, from the California Energy Commission's ZEV and Infrastructure Statistics page
 * (keyless; DMV new-vehicle registrations, updated quarterly).
 *
 * <p>The file name carries the update date and the download id changes with each update
 * ({@code LDV_Sales_and_Shares_Last_updated_10-13-2026_ada.xlsx}, fid 10035 on 2026-12-22), so
 * the link is scraped from the file-listing page, which is the response the framework fetched
 * for this request. The workbook holds every year; the {@code effective_year} dimension selects
 * the rows of one data year.
 */
public class CaZevSalesTransformer extends EiaBulkXlsxTransformer {

  private static final String DOWNLOAD_BASE = "https://www.energy.ca.gov";
  private static final String SHEET_NAME = "Data";
  private static final Pattern LDV_LINK = Pattern.compile(
      "href=\"(/filebrowser/download/\\d+)[^\"]*\"[^>]*>\\s*LDV_Sales_and_Shares");

  @Override
  public String transform(String response, RequestContext context) {
    Map<String, String> dims = context.getDimensionValues();
    String yearStr = dims != null ? dims.get("effective_year") : null;
    int year = Integer.parseInt(Objects.requireNonNull(yearStr,
        "effective_year dimension missing — contract violation"));

    Matcher m = LDV_LINK.matcher(response);
    if (!m.find()) {
      throw new IllegalStateException("CEC ZEV: no LDV_Sales_and_Shares download link on "
          + context.getUrl() + " — the page layout changed");
    }
    String url = DOWNLOAD_BASE + m.group(1);
    try {
      byte[] bytes = downloadBytes(url);
      return parse(bytes, year);
    } catch (Exception e) {
      throw new RuntimeException("CEC ZEV: failed to read " + url + ": " + e.getMessage(), e);
    }
  }

  private String parse(byte[] bytes, int year) throws Exception {
    ArrayNode result = MAPPER.createArrayNode();
    Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes));
    try {
      Sheet sheet = wb.getSheet(SHEET_NAME);
      if (sheet == null) {
        throw new IOException("Sheet '" + SHEET_NAME + "' not found");
      }
      Row header = sheet.getRow(0);
      if (header == null || !"Data Year".equals(cellString(header.getCell(0)))
          || !"ZEV Sales Share".equals(cellString(header.getCell(5)))) {
        throw new IOException("Unexpected header row; expected Data Year, Quarter, COUNTY, "
            + "ZEV Sales, Total LDV Sales, ZEV Sales Share");
      }
      for (int r = 1; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        if (row == null) {
          continue;
        }
        Double dataYear = cellDouble(row.getCell(0));
        if (dataYear == null || dataYear.intValue() != year) {
          continue;
        }
        Double quarter = cellDouble(row.getCell(1));
        String county = cellString(row.getCell(2));
        Double zev = cellDouble(row.getCell(3));
        Double total = cellDouble(row.getCell(4));
        Double share = cellDouble(row.getCell(5));
        if (quarter == null || county == null || zev == null || total == null) {
          throw new IOException("Row " + (r + 1) + " is missing quarter, county or sales");
        }
        ObjectNode out = MAPPER.createObjectNode();
        out.put("data_year", year);
        out.put("quarter", quarter.intValue());
        out.put("county", county.trim());
        out.put("zev_sales", zev.longValue());
        out.put("total_ldv_sales", total.longValue());
        if (share != null) {
          out.put("zev_sales_share", share);
        } else {
          out.putNull("zev_sales_share");
        }
        result.add(out);
      }
    } finally {
      wb.close();
    }
    LOGGER.debug("CEC ZEV: {} county-quarter rows for {}", result.size(), year);
    return result.toString();
  }

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    throw new UnsupportedOperationException("transform() is overridden");
  }
}
