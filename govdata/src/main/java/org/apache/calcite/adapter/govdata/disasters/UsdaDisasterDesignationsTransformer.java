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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads USDA Secretarial agricultural disaster designations (one row per county per
 * designation) from the FSA "Disaster Designation Information" page.
 *
 * <p>The request URL is that landing page. It links one {@code METADATA_CY<year>_SEC_YTD*.xlsx}
 * workbook per crop year, either directly (CY2014-CY2022) or through a
 * {@code /documents/metadata-cy<year>-sec-ytd*} page that carries a release-date-stamped file
 * link (CY2023 onwards). The links are read from the page on every run, so a re-issued workbook
 * is picked up without a schema edit.
 */
public class UsdaDisasterDesignationsTransformer extends EiaBulkXlsxTransformer {

  private static final Pattern DIRECT_XLSX =
      Pattern.compile("href=\"([^\"]*METADATA_CY(\\d{4})_SEC_YTD[^\"]*\\.xlsx)\"",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern DOC_PAGE =
      Pattern.compile("href=\"(/documents/metadata-cy(\\d{4})-sec-ytd[^\"]*)\"",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern DOC_PAGE_XLSX =
      Pattern.compile("href=\"([^\"]*\\.xlsx)\"", Pattern.CASE_INSENSITIVE);

  private static final String[] CAUSE_PREFIXES = {
      "DROUGHT", "FLOOD", "Excessive rain", "Severe Storms", "Ground Saturation", "Hail",
      "Wind", "Fire", "Heat", "Winter Storms", "Frost", "Hurricanes", "Tornadoes", "Volcano",
      "Mudslides", "Heavy Surf", "Ice Jams", "Insects", "Storm/Tidal", "Cold, wet",
      "Cool/Cold", "Lightning", "Disease", "Insufficient Chill"
  };

  @Override
  public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      Map<Integer, String> workbooks = discoverWorkbooks(url);
      if (workbooks.isEmpty()) {
        throw new IllegalStateException("no METADATA_CY*_SEC_YTD workbook links found on " + url);
      }
      ArrayNode all = MAPPER.createArrayNode();
      // A designation can appear verbatim in two adjacent crop-year workbooks; keep one row.
      java.util.Set<String> seen = new java.util.HashSet<String>();
      for (Map.Entry<Integer, String> e : workbooks.entrySet()) {
        byte[] bytes = downloadBytes(e.getValue());
        XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes));
        try {
          parseSheet(wb, e.getKey().intValue(), e.getValue(), all, seen);
          if (badDates > 0) {
            LOGGER.warn("USDA disaster designations: {} unparseable date cells set to NULL in {}",
                badDates, e.getValue());
          }
        } finally {
          wb.close();
        }
      }
      LOGGER.info("USDA disaster designations: {} rows from {} workbooks", all.size(),
          workbooks.size());
      return all.toString();
    } catch (Exception e) {
      throw new RuntimeException("Failed to load USDA disaster designations from " + url, e);
    }
  }

  private Map<Integer, String> discoverWorkbooks(String pageUrl) throws Exception {
    String html = new String(downloadBytes(pageUrl), StandardCharsets.UTF_8);
    URI base = URI.create(pageUrl);
    Map<Integer, String> byYear = new LinkedHashMap<Integer, String>();
    Matcher m = DIRECT_XLSX.matcher(html);
    while (m.find()) {
      Integer year = Integer.valueOf(m.group(2));
      if (!byYear.containsKey(year)) {
        byYear.put(year, base.resolve(m.group(1)).toString());
      }
    }
    List<String[]> docPages = new ArrayList<String[]>();
    m = DOC_PAGE.matcher(html);
    while (m.find()) {
      docPages.add(new String[] {m.group(1), m.group(2)});
    }
    for (String[] page : docPages) {
      Integer year = Integer.valueOf(page[1]);
      if (byYear.containsKey(year)) {
        continue;
      }
      String docHtml = new String(downloadBytes(base.resolve(page[0]).toString()),
          StandardCharsets.UTF_8);
      Matcher x = DOC_PAGE_XLSX.matcher(docHtml);
      if (!x.find()) {
        throw new IllegalStateException("no xlsx link on FSA document page " + page[0]);
      }
      byYear.put(year, base.resolve(x.group(1)).toString());
    }
    return byYear;
  }

  private void parseSheet(XSSFWorkbook wb, int fileYear, String url, ArrayNode out,
      java.util.Set<String> seen) {
    badDates = 0;
    Sheet sheet = wb.getSheetAt(0);
    Row header = sheet.getRow(0);
    if (header == null) {
      throw new IllegalStateException("header row missing in " + url);
    }
    Map<String, Integer> col = new LinkedHashMap<String, Integer>();
    List<Integer> causeCols = new ArrayList<Integer>();
    List<String> causeLabels = new ArrayList<String>();
    for (int c = 0; c < header.getLastCellNum(); c++) {
      String h = cellString(header.getCell(c));
      if (h == null) {
        continue;
      }
      h = h.trim();
      col.put(h, Integer.valueOf(c));
      String label = causeLabel(h);
      if (label != null) {
        causeCols.add(Integer.valueOf(c));
        causeLabels.add(label);
      }
    }
    for (String required : new String[] {"FIPS", "County", "State", "Designation Code",
        "Designation Number", "Approval date", "Begin Date", "End Date",
        "Description of disaster"}) {
      if (!col.containsKey(required)) {
        throw new IllegalStateException("column '" + required + "' missing in " + url);
      }
    }
    // FSA titled this column "CALENDAR DISASTER YEAR" in the CY2022 workbook only.
    String yearHeader = col.containsKey("CROP DISASTER YEAR") ? "CROP DISASTER YEAR"
        : "CALENDAR DISASTER YEAR";
    if (!col.containsKey(yearHeader)) {
      throw new IllegalStateException("crop disaster year column missing in " + url);
    }
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String fips = cellString(row.getCell(col.get("FIPS")));
      String number = cellString(row.getCell(col.get("Designation Number")));
      if (fips == null || number == null || number.trim().isEmpty()) {
        continue;
      }
      fips = String.format("%05d", Long.parseLong(fips.trim()));
      ObjectNode o = MAPPER.createObjectNode();
      o.put("state_fips", fips.substring(0, 2));
      o.put("county_fips", fips);
      o.put("county_name", cellString(row.getCell(col.get("County"))));
      o.put("state_name", cellString(row.getCell(col.get("State"))));
      o.put("designation_number", number.trim());
      Integer code = cellInt(row.getCell(col.get("Designation Code")));
      if (code == null) {
        o.putNull("designation_code");
      } else {
        o.put("designation_code", code.intValue());
      }
      Integer cropYear = cellInt(row.getCell(col.get(yearHeader)));
      o.put("crop_year", cropYear == null ? fileYear : cropYear.intValue());
      putDate(o, "approval_date", row.getCell(col.get("Approval date")));
      putDate(o, "begin_date", row.getCell(col.get("Begin Date")));
      putDate(o, "end_date", row.getCell(col.get("End Date")));
      String desc = cellString(row.getCell(col.get("Description of disaster")));
      if (desc == null) {
        o.putNull("description");
      } else {
        o.put("description", desc.trim());
      }
      StringBuilder causes = new StringBuilder();
      boolean drought = false;
      for (int i = 0; i < causeCols.size(); i++) {
        Integer flag = cellInt(row.getCell(causeCols.get(i)));
        if (flag != null && flag.intValue() == 1) {
          if (causes.length() > 0) {
            causes.append("; ");
          }
          causes.append(causeLabels.get(i));
          if ("Drought".equals(causeLabels.get(i))) {
            drought = true;
          }
        }
      }
      if (causes.length() == 0) {
        o.putNull("causes");
      } else {
        o.put("causes", causes.toString());
      }
      o.put("is_drought", drought);
      // FSA's workbooks repeat some county rows verbatim, within and across years; keep one.
      if (seen.add(o.toString())) {
        out.add(o);
      }
    }
  }

  private static String causeLabel(String header) {
    for (String prefix : CAUSE_PREFIXES) {
      if (header.startsWith(prefix)) {
        String first = header.split("[,\\n/]")[0].trim();
        if (header.startsWith("Storm/Tidal")) {
          return "Storm/Tidal Surges";
        }
        if (header.startsWith("Cool/Cold")) {
          return "Cool/Cold, Below-normal Temperatures";
        }
        if (header.startsWith("Cold, wet")) {
          return "Cold, wet weather";
        }
        if (header.startsWith("Insufficient Chill")) {
          return "Insufficient Chill Hours";
        }
        return first.substring(0, 1).toUpperCase() + first.substring(1).toLowerCase();
      }
    }
    return null;
  }

  private int badDates;

  /** Excel serials, real date cells and the literals "N/A" and "continuing" (no end yet) appear in the date columns. */
  private void putDate(ObjectNode o, String field, Cell cell) {
    if (cell == null) {
      o.putNull(field);
      return;
    }
    if (cell.getCellType() == CellType.NUMERIC) {
      LocalDate d = DateUtil.getJavaDate(cell.getNumericCellValue()).toInstant()
          .atZone(java.time.ZoneOffset.UTC).toLocalDate();
      o.put(field, d.toString());
      return;
    }
    String s = cellString(cell);
    if (s == null || s.trim().isEmpty() || "N/A".equalsIgnoreCase(s.trim())
        || "continuing".equalsIgnoreCase(s.trim())) {
      o.putNull(field);
      return;
    }
    // FSA text-typed dates ("0-28-20", "11/19/1024", "#REF!") are source entry errors with no
    // recoverable value: store NULL, counted and logged per workbook.
    try {
      o.put(field, java.time.LocalDate.parse(s.trim()).toString());
    } catch (java.time.format.DateTimeParseException e) {
      badDates++;
      o.putNull(field);
    }
  }

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) { // NOSONAR - required by base class
    // Not used: transform() is overridden because the data spans one workbook per crop year.
    return "[]";
  }
}
