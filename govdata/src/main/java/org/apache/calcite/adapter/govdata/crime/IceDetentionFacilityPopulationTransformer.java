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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds {@code crime.ice_detention_facility_population} from the facility sheet of ICE's fiscal
 * year detention statistics workbooks, all linked from the Detention Management page (the
 * configured source URL). Where a year has more than one workbook, the one with the latest data
 * date is used.
 */
public class IceDetentionFacilityPopulationTransformer implements ResponseTransformer {
  private static final Logger LOGGER =
      LoggerFactory.getLogger(IceDetentionFacilityPopulationTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern WORKBOOK = Pattern.compile(
      "/doclib/detention/FY\\d{2}[-_]detentionstats\\d*\\.xlsx$", Pattern.CASE_INSENSITIVE);
  private static final Pattern SHEET_YEAR = Pattern.compile("FY\\s*(\\d{2})");
  private static final Pattern AS_OF =
      Pattern.compile("(?:IIDS|Source)[^\\n]*?(\\d{1,2}/\\d{1,2}/\\d{4})");
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M/d/yyyy");

  @Override public String transform(String response, RequestContext context) {
    String pageUrl = context.getUrl();
    try {
      Set<String> urls = new LinkedHashSet<>();
      for (Element link : Jsoup.parse(response, pageUrl).select("a[href]")) {
        String url = link.absUrl("href");
        if (WORKBOOK.matcher(url).find()) {
          urls.add(url);
        }
      }
      if (urls.isEmpty()) {
        throw new IOException("no detention statistics workbook linked from " + pageUrl);
      }
      Map<Integer, YearSheet> byYear = new TreeMap<>();
      for (String url : urls) {
        try (XSSFWorkbook workbook =
            new XSSFWorkbook(new ByteArrayInputStream(IceSources.download(url)))) {
          YearSheet sheet = parseWorkbook(workbook, url);
          YearSheet held = byYear.get(sheet.fiscalYear);
          if (held == null || sheet.asOf.isAfter(held.asOf)) {
            byYear.put(sheet.fiscalYear, sheet);
          }
        }
      }
      ArrayNode rows = MAPPER.createArrayNode();
      for (YearSheet sheet : byYear.values()) {
        LOGGER.info("ICE facilities FY{}: {} rows as of {} from {}",
            sheet.fiscalYear, sheet.rows.size(), sheet.asOf, sheet.url);
        rows.addAll(sheet.rows);
      }
      return MAPPER.writeValueAsString(rows);
    } catch (Exception e) {
      throw new RuntimeException("ICE facility population: failed via " + pageUrl, e);
    }
  }

  /** One workbook's facility rows. */
  static final class YearSheet {
    int fiscalYear;
    LocalDate asOf;
    String url;
    final ArrayNode rows = MAPPER.createArrayNode();
  }

  static YearSheet parseWorkbook(XSSFWorkbook workbook, String url) throws IOException {
    Sheet sheet = null;
    for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
      if (workbook.getSheetName(i).trim().startsWith("Facilities")) {
        sheet = workbook.getSheetAt(i);
      }
    }
    if (sheet == null) {
      throw new IOException("no Facilities sheet in " + url);
    }
    Matcher year = SHEET_YEAR.matcher(sheet.getSheetName());
    if (!year.find()) {
      throw new IOException("no fiscal year in sheet name '" + sheet.getSheetName() + "'");
    }
    YearSheet result = new YearSheet();
    result.fiscalYear = 2000 + Integer.parseInt(year.group(1));
    result.url = url;

    Map<String, Integer> columns = null;
    for (Row row : sheet) {
      String first = text(row.getCell(0));
      if (columns == null) {
        if ("Name".equals(first)) {
          columns = new HashMap<>();
          for (Cell cell : row) {
            String header = text(cell);
            if (header != null) {
              columns.put(header.replaceFirst("^FY\\d{2} ", ""), cell.getColumnIndex());
            }
          }
        } else if (first != null && result.asOf == null) {
          Matcher asOf = AS_OF.matcher(first);
          if (asOf.find()) {
            result.asOf = LocalDate.parse(asOf.group(1), DATE);
          }
        }
        continue;
      }
      String state = cell(row, columns, "State");
      if (first == null || state == null) {
        continue; // blank lines and the footnotes below the table
      }
      String address = required(cell(row, columns, "Address"), "Address", first);
      String zip = zip(required(cell(row, columns, "Zip"), "Zip", first));
      ObjectNode out = result.rows.addObject();
      out.put("fiscal_year", result.fiscalYear);
      out.put("facility_key", IceSources.facilityKey(state, zip, address));
      out.put("facility_name", first);
      out.put("address", address);
      out.put("city", cell(row, columns, "City"));
      out.put("state", state);
      out.put("zip", zip);
      out.put("area_of_responsibility", cell(row, columns, "AOR"));
      out.put("facility_type", cell(row, columns, "Type Detailed"));
      out.put("population_gender", cell(row, columns, "Male/Female"));
      putNumber(out, "average_length_of_stay_days", number(row, columns, "ALOS"));
      double total = 0;
      boolean complete = true;
      for (String level : new String[] {"A", "B", "C", "D"}) {
        Double adp = number(row, columns, "Level " + level);
        putNumber(out, "adp_level_" + level.toLowerCase(java.util.Locale.ROOT), adp);
        if (adp == null) {
          complete = false;
        } else {
          total += adp;
        }
      }
      putNumber(out, "average_daily_population", complete ? total : null);
      out.put("source_url", url);
    }
    if (columns == null || result.rows.size() == 0 || result.asOf == null) {
      throw new IOException("unreadable facility sheet in " + url + ": rows="
          + result.rows.size() + " asOf=" + result.asOf);
    }
    for (int i = 0; i < result.rows.size(); i++) {
      ((ObjectNode) result.rows.get(i)).put("data_as_of", result.asOf.toString());
    }
    return result;
  }

  private static String required(String value, String column, String facility)
      throws IOException {
    if (value == null) {
      throw new IOException("facility '" + facility + "' has no " + column);
    }
    return value;
  }

  /** ZIP codes are stored as numbers in some years, which drops leading zeros. */
  private static String zip(String raw) {
    String five = raw.split("-")[0].trim();
    StringBuilder s = new StringBuilder(five);
    while (s.length() < 5) {
      s.insert(0, '0');
    }
    return s.toString();
  }

  private static String cell(Row row, Map<String, Integer> columns, String name)
      throws IOException {
    return text(row.getCell(index(columns, name)));
  }

  private static Double number(Row row, Map<String, Integer> columns, String name)
      throws IOException {
    Cell cell = row.getCell(index(columns, name));
    return cell != null && cell.getCellType() == CellType.NUMERIC
        ? cell.getNumericCellValue() : null;
  }

  private static int index(Map<String, Integer> columns, String name) throws IOException {
    Integer i = columns.get(name);
    if (i == null) {
      throw new IOException("facility sheet has no column '" + name + "': " + columns.keySet());
    }
    return i;
  }

  private static String text(Cell cell) {
    if (cell == null) {
      return null;
    }
    String s;
    if (cell.getCellType() == CellType.STRING) {
      s = cell.getStringCellValue();
    } else if (cell.getCellType() == CellType.NUMERIC) {
      s = String.valueOf((long) cell.getNumericCellValue());
    } else {
      return null;
    }
    s = IceDetentionDeathsTransformer.clean(s);
    return s.isEmpty() ? null : s;
  }

  private static void putNumber(ObjectNode node, String field, Double value) {
    if (value == null) {
      node.putNull(field);
    } else {
      node.put(field, value.doubleValue());
    }
  }
}
