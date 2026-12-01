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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.SkippedBatchException;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses DOE's annual summary workbooks of Form OE-417 (DOE-417) electric emergency incident and
 * disturbance reports into one row per reported event.
 *
 * <p>{@code source.url} is the file URL up to the extension, templated on {@code effective_year};
 * DOE serves {@code .xls} through 2023 and {@code .xlsx} from 2024. The site answers a year it
 * has no file for with its HTML application page and status 200.
 *
 * <p>Three layouts exist. 2002-2010 have one combined restoration column, no alert criteria, and
 * wrap long cells onto continuation rows that carry no date. 2011-2014 split restoration into date
 * and time. 2015 on add alert criteria, and 2024 on drop the NERC region. Columns are located by
 * header name, and header rows repeat at page breaks.
 *
 * <p>Loss and customer counts are free text in the source ("Unknown", "Approx. 100,000",
 * "500-600"). The text is always kept; the numeric column is set only when the text is a single
 * plain number.
 */
public class Doe417DisturbanceProvider implements CachingDataProvider {

  /** First year DOE publishes as a spreadsheet; 2000 and 2001 exist only as PDF. */
  private static final int FIRST_YEAR = 2002;
  private static final int FIRST_XLSX_YEAR = 2024;

  /** A leading m/d/y date; a doubled slash occurs in the source ({@code 7/01//05}). */
  private static final Pattern DATE_TEXT = Pattern.compile(
      "^\\s*(\\d{1,2})/+(\\d{1,2})/+(\\d{4}|\\d{2})(?!\\d)(.*)$", Pattern.DOTALL);
  private static final Pattern CLOCK_TEXT =
      Pattern.compile("(\\d{1,2}):(\\d{2})\\s*(?:([AaPp])\\.?\\s*[Mm]\\.?)?");
  private static final Pattern PLAIN_NUMBER =
      Pattern.compile("^(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d+)?$");

  private static final Pattern MONTH_DAY = Pattern.compile(
      "\\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|June?|July?|Aug(?:ust)?"
          + "|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\\.?\\s*"
          + "(\\d{1,2})(?!\\d|:)", Pattern.CASE_INSENSITIVE);

  private enum Field {
    DATE, TIME, RESTORE_DATE, RESTORE_TIME, RESTORE_COMBINED, AREA, NERC, ALERT, TYPE, LOSS,
    CUSTOMERS
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String effectiveYear = variables.get("effective_year");
    if (effectiveYear == null || effectiveYear.isEmpty()) {
      throw new IOException("OE-417: effective_year dimension missing for " + config.getName());
    }
    int year = Integer.parseInt(effectiveYear);
    if (year < FIRST_YEAR) {
      throw new SkippedBatchException("OE-417: no spreadsheet is published before " + FIRST_YEAR);
    }
    String url = config.getSource().getUrl().replace("{effective_year}", effectiveYear)
        + (year >= FIRST_XLSX_YEAR ? ".xlsx" : ".xls");

    String key = url + "?version=" + version(url, year);
    try (InputStream in =
             rawCache.openStream(key, () -> OutageDownloads.request(url, "GET").getInputStream());
         Workbook workbook = WorkbookFactory.create(in)) {
      return parse(workbook, year).iterator();
    }
  }

  /** Identifies the posted revision of a file, and tells an unpublished year from a failure. */
  private static String version(String url, int year) throws IOException {
    HttpURLConnection conn = OutageDownloads.request(url, "HEAD");
    try {
      String type = conn.getContentType();
      if (type == null || type.startsWith("text/html")) {
        if (year >= Year.now(ZoneOffset.UTC).getValue() - 1) {
          throw new SkippedBatchException("OE-417: the " + year + " summary is not published yet");
        }
        throw new IOException("OE-417: " + url + " returned " + type + ", not a spreadsheet");
      }
      String etag = conn.getHeaderField("ETag");
      long length = conn.getContentLengthLong();
      if (etag == null || length < 0) {
        throw new IOException("OE-417: no ETag or Content-Length from " + url);
      }
      return etag + "/" + length;
    } finally {
      conn.disconnect();
    }
  }

  static List<Map<String, Object>> parse(Workbook workbook, int year) throws IOException {
    DataFormatter formatter = new DataFormatter(Locale.US);
    List<Map<String, Object>> events = new ArrayList<Map<String, Object>>();
    for (Sheet sheet : workbook) {
      Map<Field, Integer> columns = null;
      Map<String, Object> previous = null;
      for (Row row : sheet) {
        Map<Field, Integer> header = header(row, formatter);
        if (header != null) {
          columns = header;
          previous = null;
          continue;
        }
        if (columns == null) {
          continue;
        }
        Cell dateCell = cell(row, columns, Field.DATE);
        LocalDate date = date(dateCell, formatter);
        if (date != null) {
          previous = event(row, columns, formatter, year, events.size() + 1, date);
          events.add(previous);
        } else if (text(dateCell, formatter) != null) {
          // a month heading, a footnote or a page title ends the event above it
          if (filledCells(row, formatter) >= 5) {
            throw new IOException("OE-417 " + year + ": row " + (row.getRowNum() + 1)
                + " has event fields but its date '" + text(dateCell, formatter) + "' is unreadable");
          }
          previous = null;
        } else if (columns.containsKey(Field.RESTORE_COMBINED)) {
          if (previous != null) {
            appendContinuation(previous, row, columns, formatter);
          }
        } else if (text(cell(row, columns, Field.AREA), formatter) != null
            && text(cell(row, columns, Field.TYPE), formatter) != null) {
          // DOE lists a few events with the date cell left empty
          events.add(event(row, columns, formatter, year, events.size() + 1, null));
        } else if (filledCells(row, formatter) >= 5) {
          throw new IOException("OE-417 " + year + ": row " + (row.getRowNum() + 1)
              + " has event fields but no date, area or type");
        }
      }
    }
    if (events.isEmpty()) {
      throw new IOException("OE-417 " + year + ": no events found — workbook layout changed");
    }
    for (Map<String, Object> e : events) {
      finish(e);
    }
    return events;
  }

  /** Returns the column of each field if {@code row} is a header row, otherwise null. */
  private static Map<Field, Integer> header(Row row, DataFormatter formatter) throws IOException {
    Map<Field, Integer> columns = new HashMap<Field, Integer>();
    for (Cell c : row) {
      String name = text(c, formatter);
      if (name == null) {
        continue;
      }
      String n = name.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
      Field field = null;
      if (n.equals("date") || n.equals("date event began") || n.equals("date began")) {
        field = Field.DATE;
      } else if (n.equals("time") || n.equals("time event began") || n.equals("time began")) {
        field = Field.TIME;
      } else if (n.equals("date of restoration") || n.equals("date restored")) {
        field = Field.RESTORE_DATE;
      } else if (n.equals("time of restoration") || n.equals("time restored")) {
        field = Field.RESTORE_TIME;
      } else if (n.equals("restoration") || n.equals("restoration time")) {
        field = Field.RESTORE_COMBINED;
      } else if (n.equals("area") || n.equals("area affected")) {
        field = Field.AREA;
      } else if (n.equals("nerc region")) {
        field = Field.NERC;
      } else if (n.equals("alert criteria")) {
        field = Field.ALERT;
      } else if (n.equals("event type") || n.equals("type of disturbance")) {
        field = Field.TYPE;
      } else if (n.startsWith("loss (megawatts)") || n.startsWith("demand loss (mw)")) {
        field = Field.LOSS;
      } else if (n.startsWith("number of customers affected")
          || n.startsWith("customers affected")) {
        field = Field.CUSTOMERS;
      }
      if (field != null) {
        columns.put(field, c.getColumnIndex());
      }
    }
    if (!columns.containsKey(Field.DATE) || !columns.containsKey(Field.AREA)) {
      return null;
    }
    for (Field required : new Field[] {Field.TIME, Field.TYPE, Field.LOSS, Field.CUSTOMERS}) {
      if (!columns.containsKey(required)) {
        throw new IOException("OE-417: header row " + (row.getRowNum() + 1) + " of sheet "
            + row.getSheet().getSheetName() + " has no " + required + " column");
      }
    }
    return columns;
  }

  private static Map<String, Object> event(Row row, Map<Field, Integer> columns,
      DataFormatter formatter, int year, int sequence, LocalDate date) {
    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("report_year", year);
    out.put("event_seq", sequence);
    out.put("event_date", date == null ? null : date.toString());
    out.put("event_time", time(cell(row, columns, Field.TIME), formatter));

    String restorationDate = null;
    String restorationTime = null;
    String restorationText;
    if (columns.containsKey(Field.RESTORE_COMBINED)) {
      Cell c = cell(row, columns, Field.RESTORE_COMBINED);
      if (isNumeric(c)) {
        LocalDateTime at = DateUtil.getLocalDateTime(c.getNumericCellValue());
        restorationDate = at.toLocalDate().toString();
        restorationTime = clock(at.getHour(), at.getMinute());
        restorationText = restorationDate + " " + restorationTime;
      } else {
        restorationText = text(c, formatter);
        if (restorationText != null) {
          Matcher m = DATE_TEXT.matcher(restorationText);
          LocalDate named = monthDayIn(restorationText, date);
          if (m.matches()) {
            restorationDate = toDate(m).toString();
            restorationTime = clockIn(m.group(4));
          } else if (named != null) {
            restorationDate = named.toString();
            restorationTime = clockIn(restorationText);
          }
        }
      }
    } else {
      Cell dateCell = cell(row, columns, Field.RESTORE_DATE);
      Cell timeCell = cell(row, columns, Field.RESTORE_TIME);
      LocalDate restored = date(dateCell, formatter);
      restorationDate = restored == null ? null : restored.toString();
      restorationTime = time(timeCell, formatter);
      String d = restorationDate;
      if (d == null && text(dateCell, formatter) != null) {
        d = unbullet(text(dateCell, formatter));
      }
      if (d == null) {
        restorationText = restorationTime;
      } else {
        restorationText = restorationTime == null ? d : d + " " + restorationTime;
      }
    }
    out.put("restoration_date", restorationDate);
    out.put("restoration_time", restorationTime);
    out.put("restoration_text", restorationText);
    out.put("area_affected", text(cell(row, columns, Field.AREA), formatter));
    out.put("nerc_region", text(cell(row, columns, Field.NERC), formatter));
    out.put("alert_criteria", text(cell(row, columns, Field.ALERT), formatter));
    String type = text(cell(row, columns, Field.TYPE), formatter);
    out.put("event_type", type == null ? null : unbullet(type));
    out.put("demand_loss_text", text(cell(row, columns, Field.LOSS), formatter));
    out.put("customers_affected_text", text(cell(row, columns, Field.CUSTOMERS), formatter));
    return out;
  }

  private static void appendContinuation(Map<String, Object> event, Row row,
      Map<Field, Integer> columns, DataFormatter formatter) {
    append(event, "area_affected", text(cell(row, columns, Field.AREA), formatter));
    append(event, "event_type", text(cell(row, columns, Field.TYPE), formatter));
    append(event, "demand_loss_text", text(cell(row, columns, Field.LOSS), formatter));
    append(event, "customers_affected_text",
        text(cell(row, columns, Field.CUSTOMERS), formatter));
  }

  private static void append(Map<String, Object> event, String key, String more) {
    if (more == null) {
      return;
    }
    Object value = event.get(key);
    event.put(key, value == null ? more : value + " " + more);
  }

  /** Derives the columns that depend on the complete text of an event. */
  private static void finish(Map<String, Object> event) {
    event.put("state_abbrs", OutageStates.statesIn((String) event.get("area_affected")));
    event.put("demand_loss_mw", number((String) event.get("demand_loss_text")));
    Double customers = number((String) event.get("customers_affected_text"));
    event.put("customers_affected",
        customers == null || customers != Math.rint(customers)
            ? null : Long.valueOf(customers.longValue()));
  }

  static Double number(String text) {
    if (text == null || !PLAIN_NUMBER.matcher(text).matches()) {
      return null;
    }
    return Double.valueOf(text.replace(",", ""));
  }

  private static Cell cell(Row row, Map<Field, Integer> columns, Field field) {
    Integer column = columns.get(field);
    return column == null ? null : row.getCell(column);
  }

  private static boolean isNumeric(Cell cell) {
    return cell != null && cell.getCellType() == CellType.NUMERIC;
  }

  private static String text(Cell cell, DataFormatter formatter) {
    if (cell == null) {
      return null;
    }
    String s = formatter.formatCellValue(cell).trim();
    return s.isEmpty() ? null : s;
  }

  private static int filledCells(Row row, DataFormatter formatter) {
    int n = 0;
    for (Cell c : row) {
      if (text(c, formatter) != null) {
        n++;
      }
    }
    return n;
  }

  private static LocalDate date(Cell cell, DataFormatter formatter) {
    if (isNumeric(cell)) {
      return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate();
    }
    String s = text(cell, formatter);
    if (s == null) {
      return null;
    }
    Matcher m = DATE_TEXT.matcher(s);
    return m.matches() && m.group(4).trim().isEmpty() ? toDate(m) : null;
  }

  private static LocalDate toDate(Matcher m) {
    int y = Integer.parseInt(m.group(3));
    return LocalDate.of(m.group(3).length() == 2 ? 2000 + y : y,
        Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
  }

  /**
   * Returns the date of a "6:30 p.m. April 17" restoration, which names no year: the first such
   * month and day on or after the event date. Null if {@code text} names no month and day.
   */
  static LocalDate monthDayIn(String text, LocalDate eventDate) {
    Matcher m = MONTH_DAY.matcher(text);
    if (!m.find()) {
      return null;
    }
    int month = Month.valueOf(fullMonth(m.group(1))).getValue();
    MonthDay monthDay = MonthDay.of(month, Integer.parseInt(m.group(2)));
    LocalDate sameYear = monthDay.atYear(eventDate.getYear());
    return sameYear.isBefore(eventDate) ? monthDay.atYear(eventDate.getYear() + 1) : sameYear;
  }

  private static String fullMonth(String prefix) {
    String start = prefix.substring(0, 3).toUpperCase(Locale.ROOT);
    for (Month month : Month.values()) {
      if (month.name().startsWith(start)) {
        return month.name();
      }
    }
    throw new IllegalStateException("not a month name: " + prefix);
  }

  /** Returns {@code HH:mm} where the cell states a clock time, otherwise the cell's text. */
  private static String time(Cell cell, DataFormatter formatter) {
    if (isNumeric(cell)) {
      LocalDateTime at = DateUtil.getLocalDateTime(cell.getNumericCellValue());
      return clock(at.getHour(), at.getMinute());
    }
    String s = text(cell, formatter);
    if (s == null) {
      return null;
    }
    s = unbullet(s);
    if (s.equalsIgnoreCase("Unknown") || s.equalsIgnoreCase("N/A") || s.equalsIgnoreCase("NA")) {
      return null;
    }
    String clock = clockIn(s);
    return clock != null ? clock : s;
  }

  /** Removes the "- " bullet some summaries put before a value ("- Unknown"). */
  private static String unbullet(String s) {
    return s.startsWith("- ") ? s.substring(2).trim() : s;
  }

  /** Returns the first clock time written in {@code s} as {@code HH:mm}, or null. */
  static String clockIn(String s) {
    Matcher m = CLOCK_TEXT.matcher(s);
    if (!m.find()) {
      return null;
    }
    int hour = Integer.parseInt(m.group(1));
    int minute = Integer.parseInt(m.group(2));
    if (m.group(3) != null) {
      // "12:00 noon" carries no am/pm marker and stays 12:00
      hour = hour % 12 + (m.group(3).equalsIgnoreCase("p") ? 12 : 0);
    }
    return hour > 23 || minute > 59 ? null : clock(hour, minute);
  }

  private static String clock(int hour, int minute) {
    return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
  }
}
