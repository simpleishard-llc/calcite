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

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parses Federal Student Aid's Direct Loan volume-by-school workbook (legacy .xls) for one award
 * year quarter into one row per (school, loan type).
 *
 * <p>The workbook has two sheets of identical layout: "Quarterly Activity" (the quarter alone) and
 * "Award Year Summary" (cumulative from the start of the award year). Each has a row of loan-type
 * group labels, then a header row starting "OPE ID", then one row per school: OPE ID, name, state,
 * zip, school type, and five measures per loan type. The loan types present differ by era
 * (graduate subsidized loans ended July 2012), so they are read from the group labels. A dash marks
 * no activity and becomes null. A school and loan type with no activity in either sheet emits no
 * row.
 */
public class FsaTitleIvLoanVolumeTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String QUARTERLY_SHEET = "Quarterly Activity";
  private static final String CUMULATIVE_SHEET = "Award Year Summary";
  private static final int SCHOOL_COLUMNS = 5;
  private static final String[] MEASURE_HEADERS = {
      "Recipients", "# of Loans Originated", "$ of Loans Originated",
      "# of Disbursements", "$ of Disbursements"};
  private static final String[] MEASURES = {
      "recipients", "loans_originated_count", "loans_originated_amount",
      "disbursement_count", "disbursed_amount"};

  @Override public String transform(String response, RequestContext context) {
    // The response body is binary corrupted by text decoding — ignore it and re-download.
    String url = context.getUrl();
    String year = context.getDimensionValues().get("year");
    if (year == null) {
      throw new IllegalStateException("FSA Title IV volume " + url + ": no year dimension value");
    }
    try {
      return parse(download(url), Integer.parseInt(year)).toString();
    } catch (IOException e) {
      throw new RuntimeException("FSA Title IV volume: failed to read " + url, e);
    }
  }

  /** Parses a workbook for the award year starting in calendar year {@code year}. */
  ArrayNode parse(byte[] bytes, int year) throws IOException {
    String awardYear = year + "-" + (year + 1);
    try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
      Map<String, String[]> schools = new LinkedHashMap<String, String[]>();
      Map<String, Long[]> quarterly = readSheet(workbook, QUARTERLY_SHEET, awardYear, schools);
      Map<String, Long[]> cumulative = readSheet(workbook, CUMULATIVE_SHEET, awardYear, schools);

      Map<String, Long[][]> merged = new LinkedHashMap<String, Long[][]>();
      for (Map.Entry<String, Long[]> e : cumulative.entrySet()) {
        merged.put(e.getKey(), new Long[][] {null, e.getValue()});
      }
      for (Map.Entry<String, Long[]> e : quarterly.entrySet()) {
        Long[][] pair = merged.get(e.getKey());
        if (pair == null) {
          pair = new Long[2][];
          merged.put(e.getKey(), pair);
        }
        pair[0] = e.getValue();
      }

      ArrayNode result = MAPPER.createArrayNode();
      for (Map.Entry<String, Long[][]> e : merged.entrySet()) {
        String opeid = e.getKey().substring(0, e.getKey().indexOf('|'));
        String loanType = e.getKey().substring(opeid.length() + 1);
        String[] school = schools.get(opeid);
        ObjectNode out = result.addObject();
        out.put("award_year", awardYear);
        out.put("opeid", opeid);
        out.put("school_name", school[0]);
        out.put("state", school[1]);
        out.put("zip_code", school[2]);
        out.put("school_type", school[3]);
        out.put("loan_type", loanType);
        putMeasures(out, "", e.getValue()[0]);
        putMeasures(out, "ytd_", e.getValue()[1]);
      }
      if (result.size() == 0) {
        throw new IllegalStateException(
            "FSA Title IV volume " + awardYear + ": parsed zero rows — layout may have changed");
      }
      return result;
    }
  }

  private static void putMeasures(ObjectNode out, String prefix, Long[] values) {
    for (int i = 0; i < MEASURES.length; i++) {
      Long value = values == null ? null : values[i];
      if (value == null) {
        out.putNull(prefix + MEASURES[i]);
      } else {
        out.put(prefix + MEASURES[i], value.longValue());
      }
    }
  }

  /** Returns measures keyed "opeid|loan_type" and records each school's attributes. */
  private static Map<String, Long[]> readSheet(Workbook workbook, String name, String awardYear,
      Map<String, String[]> schools) {
    String where = "FSA Title IV volume " + awardYear + " sheet '" + name + "'";
    Sheet sheet = workbook.getSheet(name);
    if (sheet == null) {
      throw new IllegalStateException(where + ": not found — layout may have changed");
    }
    if (!text(sheet.getRow(0), 0).startsWith(awardYear)) {
      throw new IllegalStateException(where + ": title '" + text(sheet.getRow(0), 0)
          + "' is not for award year " + awardYear);
    }
    int headerRow = headerRow(sheet, where);
    List<String> loanTypes = loanTypes(sheet, headerRow, where);
    Map<String, Long[]> measures = new LinkedHashMap<String, Long[]>();
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String opeid = opeid(row);
      if (opeid == null) {
        continue;
      }
      schools.put(opeid, new String[] {text(row, 1), text(row, 2), zip(row), schoolType(row, where)});
      for (int t = 0; t < loanTypes.size(); t++) {
        Long[] values = new Long[MEASURES.length];
        boolean active = false;
        for (int m = 0; m < MEASURES.length; m++) {
          values[m] = measure(row, SCHOOL_COLUMNS + t * MEASURES.length + m, where);
          active |= values[m] != null && values[m].longValue() != 0L;
        }
        if (active && measures.put(opeid + "|" + loanTypes.get(t), values) != null) {
          throw new IllegalStateException(where + ": OPE ID " + opeid + " listed twice");
        }
      }
    }
    return measures;
  }

  private static int headerRow(Sheet sheet, String where) {
    for (int r = 1; r <= sheet.getLastRowNum() && r < 20; r++) {
      if ("OPE ID".equals(text(sheet.getRow(r), 0))) {
        return r;
      }
    }
    throw new IllegalStateException(where + ": no 'OPE ID' header row");
  }

  private static List<String> loanTypes(Sheet sheet, int headerRow, String where) {
    Row header = sheet.getRow(headerRow);
    Row groups = sheet.getRow(headerRow - 1);
    List<String> types = new ArrayList<String>();
    for (int c = SCHOOL_COLUMNS; c < header.getLastCellNum(); c += MEASURE_HEADERS.length) {
      if (text(header, c).isEmpty()) {
        break;
      }
      for (int m = 0; m < MEASURE_HEADERS.length; m++) {
        if (!MEASURE_HEADERS[m].equals(text(header, c + m))) {
          throw new IllegalStateException(where + ": column " + (c + m) + " is '"
              + text(header, c + m) + "', expected '" + MEASURE_HEADERS[m] + "'");
        }
      }
      types.add(loanType(text(groups, c), where));
    }
    if (types.isEmpty()) {
      throw new IllegalStateException(where + ": no loan type columns");
    }
    return types;
  }

  static String loanType(String label, String where) {
    String key = label.toUpperCase(Locale.ROOT).replaceAll("\\s*-\\s*", "-").trim();
    switch (key) {
    case "DL SUBSIDIZED":
      return "subsidized";
    case "DL SUBSIDIZED-UNDERGRADUATE":
      return "subsidized_undergraduate";
    case "DL SUBSIDIZED-GRADUATE":
      return "subsidized_graduate";
    case "DL UNSUBSIDIZED-UNDERGRADUATE":
      return "unsubsidized_undergraduate";
    case "DL UNSUBSIDIZED-GRADUATE":
      return "unsubsidized_graduate";
    case "DL PARENT PLUS":
      return "parent_plus";
    case "DL GRAD PLUS":
      return "grad_plus";
    default:
      throw new IllegalStateException(where + ": unknown loan type column group '" + label + "'");
    }
  }

  private static String schoolType(Row row, String where) {
    String label = text(row, 4);
    switch (label.toUpperCase(Locale.ROOT).replace(' ', '-')) {
    case "PUBLIC":
      return "Public";
    case "PRIVATE":
    case "PRIVATE-NONPROFIT":
      return "Private-Nonprofit";
    case "PROPRIETARY":
      return "Proprietary";
    case "FOREIGN-PUBLIC":
      return "Foreign-Public";
    case "FOREIGN-PRIVATE":
      return "Foreign-Private";
    case "FOREIGN-FOR-PROFIT":
      return "Foreign-For-Profit";
    default:
      throw new IllegalStateException(where + ": unknown school type '" + label + "'");
    }
  }

  /** The 8-digit OPE ID, or null for a blank row. Some vintages store it as a number. */
  private static String opeid(Row row) {
    if (row == null) {
      return null;
    }
    Cell cell = row.getCell(0);
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return String.format(Locale.ROOT, "%08d", (long) cell.getNumericCellValue());
    }
    String id = text(row, 0);
    return id.matches("[0-9A-Z]{8}") ? id : null;
  }

  /** ZIP or ZIP+4 digits; a numeric cell has lost its leading zeros. */
  private static String zip(Row row) {
    Cell cell = row.getCell(3);
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      long zip = (long) cell.getNumericCellValue();
      return String.format(Locale.ROOT, zip > 99999L ? "%09d" : "%05d", zip);
    }
    return text(row, 3);
  }

  private static Long measure(Row row, int column, String where) {
    Cell cell = row.getCell(column);
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return Long.valueOf(Math.round(cell.getNumericCellValue()));
    }
    String value = text(row, column);
    if (value.isEmpty() || "-".equals(value)) {
      return null;
    }
    throw new IllegalStateException(where + ": row " + (row.getRowNum() + 1) + " column " + column
        + " is not a number: '" + value + "'");
  }

  private static String text(Row row, int column) {
    Cell cell = row == null ? null : row.getCell(column);
    if (cell == null || cell.getCellType() != CellType.STRING) {
      return "";
    }
    return cell.getStringCellValue().trim();
  }

  private static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
            + "Chrome/128.0.0.0 Safari/537.36");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try (InputStream is = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    }
    return baos.toByteArray();
  }
}
