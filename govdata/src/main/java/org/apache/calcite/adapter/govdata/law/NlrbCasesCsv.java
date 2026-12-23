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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.govdata.GovDataException;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the CSV that the NLRB "Recent Charges and Petitions Filings" page produces into rows of
 * {@code nlrb_cases}.
 *
 * <p>The header is {@code Name, Case Number, City, States & Territories, Date Filed, Region
 * Assigned, Status, Date Closed, Reason Closed, No. of Eligible Voters, No. of Employees,
 * Certified Representative, Unit Sought}. Every column is required to be present; a changed
 * header fails the parse rather than yielding shifted columns.
 */
final class NlrbCasesCsv {

  private static final String[] HEADER = {
      "Name", "Case Number", "City", "States & Territories", "Date Filed", "Region Assigned",
      "Status", "Date Closed", "Reason Closed", "No. of Eligible Voters", "No. of Employees",
      "Certified Representative", "Unit Sought"};

  /** 04-CA-401984: region number, case type, serial. */
  private static final Pattern CASE_NUMBER = Pattern.compile("(\\d{2})-([A-Z]{2,3})-(\\d+)");
  private static final Pattern US_DATE = Pattern.compile("(\\d{2})/(\\d{2})/(\\d{4})");

  private NlrbCasesCsv() {
  }

  /** Reads RFC 4180 records (quoted fields, doubled quotes, embedded newlines). */
  static List<List<String>> readRecords(Reader in) throws IOException {
    List<List<String>> records = new ArrayList<List<String>>();
    List<String> record = new ArrayList<String>();
    StringBuilder field = new StringBuilder();
    boolean quoted = false;
    boolean fieldStarted = false;
    int c;
    int prev = -1;
    while ((c = in.read()) != -1) {
      if (quoted) {
        if (c == '"') {
          int next = in.read();
          if (next == '"') {
            field.append('"');
          } else {
            quoted = false;
            c = next;
            if (next == -1) {
              break;
            }
            prev = next;
            if (next == ',') {
              record.add(field.toString());
              field.setLength(0);
              fieldStarted = false;
            } else if (next == '\n' || next == '\r') {
              record.add(field.toString());
              field.setLength(0);
              fieldStarted = false;
              records.add(record);
              record = new ArrayList<String>();
            } else {
              throw new IOException("NLRB CSV: text after a closing quote");
            }
            continue;
          }
        } else {
          field.append((char) c);
        }
      } else if (c == '"' && !fieldStarted) {
        quoted = true;
        fieldStarted = true;
      } else if (c == ',') {
        record.add(field.toString());
        field.setLength(0);
        fieldStarted = false;
      } else if (c == '\n' || c == '\r') {
        if (c == '\n' && prev == '\r') {
          prev = c;
          continue;
        }
        if (fieldStarted || field.length() > 0 || !record.isEmpty()) {
          record.add(field.toString());
          records.add(record);
        }
        field.setLength(0);
        fieldStarted = false;
        record = new ArrayList<String>();
      } else {
        field.append((char) c);
        fieldStarted = true;
      }
      prev = c;
    }
    if (quoted) {
      throw new IOException("NLRB CSV: unterminated quoted field (truncated download?)");
    }
    if (fieldStarted || field.length() > 0 || !record.isEmpty()) {
      record.add(field.toString());
      records.add(record);
    }
    return records;
  }

  /** Converts parsed records (header first) into table rows. */
  static List<Map<String, Object>> toRows(List<List<String>> records) {
    if (records.isEmpty()) {
      throw new GovDataException("NLRB CSV: empty download, no header row");
    }
    List<String> header = records.get(0);
    if (header.size() != HEADER.length) {
      throw new GovDataException("NLRB CSV: expected " + HEADER.length + " columns, got "
          + header.size() + ": " + header);
    }
    for (int i = 0; i < HEADER.length; i++) {
      if (!HEADER[i].equals(header.get(i).trim())) {
        throw new GovDataException("NLRB CSV: column " + (i + 1) + " is '" + header.get(i)
            + "', expected '" + HEADER[i] + "'");
      }
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(records.size() - 1);
    for (int r = 1; r < records.size(); r++) {
      rows.add(toRow(records.get(r), r + 1));
    }
    return rows;
  }

  private static Map<String, Object> toRow(List<String> f, int line) {
    if (f.size() != HEADER.length) {
      throw new GovDataException("NLRB CSV record " + line + " has " + f.size()
          + " fields, expected " + HEADER.length);
    }
    String caseNumber = f.get(1).trim();
    Matcher m = CASE_NUMBER.matcher(caseNumber);
    if (!m.matches()) {
      throw new GovDataException("NLRB CSV record " + line + ": unrecognised case number '"
          + caseNumber + "'");
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("case_number", caseNumber);
    row.put("case_type", m.group(2));
    row.put("region_number", Integer.valueOf(m.group(1)));
    put(row, "case_name", f.get(0));
    put(row, "city", f.get(2));
    put(row, "state", f.get(3));
    row.put("date_filed", date(f.get(4), caseNumber, "Date Filed", true));
    put(row, "region_assigned", f.get(5));
    put(row, "status", f.get(6));
    row.put("date_closed", date(f.get(7), caseNumber, "Date Closed", false));
    put(row, "reason_closed", f.get(8));
    row.put("eligible_voters", integer(f.get(9), caseNumber, "No. of Eligible Voters"));
    row.put("employees", integer(f.get(10), caseNumber, "No. of Employees"));
    put(row, "certified_representative", f.get(11));
    put(row, "unit_sought", f.get(12));
    return row;
  }

  private static void put(Map<String, Object> row, String key, String value) {
    String v = value.trim();
    row.put(key, v.isEmpty() ? null : v);
  }

  private static String date(String value, String caseNumber, String column, boolean required) {
    String v = value.trim();
    if (v.isEmpty()) {
      if (required) {
        throw new GovDataException("NLRB case " + caseNumber + " has no " + column);
      }
      return null;
    }
    Matcher m = US_DATE.matcher(v);
    if (!m.matches()) {
      throw new GovDataException("NLRB case " + caseNumber + ": " + column + " '" + v
          + "' is not MM/DD/YYYY");
    }
    return m.group(3) + "-" + m.group(1) + "-" + m.group(2);
  }

  private static Integer integer(String value, String caseNumber, String column) {
    String v = value.trim().replace(",", "");
    if (v.isEmpty()) {
      return null;
    }
    try {
      return Integer.valueOf(v);
    } catch (NumberFormatException e) {
      throw new GovDataException("NLRB case " + caseNumber + ": " + column + " '" + value
          + "' is not a number", e);
    }
  }
}
