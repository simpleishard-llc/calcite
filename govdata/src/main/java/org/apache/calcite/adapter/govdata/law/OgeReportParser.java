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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the asset rows (Parts 2, 5 and 6 of OGE Form 278e) and the transaction rows (Form 278-T,
 * and Part 7 of the 278e) from the lines of one report, a page at a time.
 *
 * <p>An electronically filed report (signed in Integrity.gov) has a clean text layer whose cells
 * wrap over several lines, so its rows are read by column position, taken from the table header
 * repeated on each page. Other reports are mostly scans with a text layer from character
 * recognition, whose headers are often unreadable but whose transaction rows are single lines, so
 * their transactions are read line by line. Asset rows are read by column position in both.
 */
final class OgeReportParser {

  /** Receives the rows as they are completed. */
  interface Sink {
    void asset(Asset asset);

    void transaction(Transaction transaction);
  }

  /** One line of Part 2, 5 or 6. */
  static final class Asset {
    int part;
    String lineNumber;
    String description;
    boolean hasEndnote;
    String eif;
    String valueText;
    OgeAmounts.Range value;
    String incomeType;
    String incomeText;
    OgeAmounts.Range income;
  }

  /** One transaction of a 278-T or of Part 7. */
  static final class Transaction {
    String rowNumber;
    String description;
    boolean hasEndnote;
    String typeText;
    String type;
    String dateText;
    String date;
    Boolean notifiedOver30Days;
    String amountText;
    OgeAmounts.Range amount;
    /** The line as read; set only for a report whose rows are read line by line. */
    String sourceText;
  }

  /** Words starting this many points left of a header word still belong to its column. */
  private static final float COLUMN_SLACK = 6f;
  /** A wrapped cell continues within this many points of the line above it. */
  private static final float MAX_LINE_GAP = 15f;
  /**
   * Electronically filed reports set wrapped lines 10 points apart and rows 20 apart, so a number
   * this close under a row is the rest of that row's line number ("5.10.1." then "2.1").
   */
  private static final float WRAPPED_NUMBER_GAP = 12f;

  private static final Pattern PART_HEADING = Pattern.compile(
      "^(?:Part\\s+)?([1-9])\\s*[.:]\\s*(?:Filer.{0,2}s|Spouse.{0,2}s|Other Assets|Transactions"
          + "|Liabilities|Gifts)\\b.*");
  private static final Pattern SCHEDULE_PAGE = Pattern.compile("^Schedule \\d+ for Part \\d.*");
  private static final Pattern BOILERPLATE = Pattern.compile(
      "^(?:OGE Fo(?:rm|nn)\\b|Instructions for\\b|Note:|If you need\\b|Filer.{0,2}s Name\\b"
          + "|(?:INVESTMENT|BROKERAGE|TRUST) ACCOUNT\\b|Summary of Contents).*"
          + "|.* - Page \\d+$|.*\\bPage \\d+ of \\d+$");
  private static final Pattern ROW_NUMBER = Pattern.compile("\\d+(?:\\.\\d+)*\\.?");
  private static final Pattern SCANNED_ROW_NUMBER =
      Pattern.compile("[\\dIl]+(?:\\.[\\dIl]+)*\\.?");

  private static final Pattern TRANSACTION_LINE = Pattern.compile(
      "^(.+?)\\s+(\\S{3,12})\\s+(\\d[\\d/.,lI|]{5,10})\\s+(?:([A-Za-z.,]{1,4})\\s+)?"
          + "((?:Over\\s+)?[$S]\\s?\\d.*)$");
  private static final Pattern LEADING_NUMBER = Pattern.compile("^(\\d{1,5})\\.?\\s+(.*)$");
  /** A line with a year-bearing date and a dollar figure is a transaction row that did not parse. */
  private static final Pattern UNPARSED_TRANSACTION =
      Pattern.compile("(?=.*/\\s?20\\d\\d)(?=.*[$S]\\s?\\d).*");

  private static final Pattern HAS_CONTENT = Pattern.compile("[\\p{L}\\p{N}]");
  private static final String ENDNOTE_MARK = "See Endnote";

  private final boolean efiled;
  private final boolean ptr;
  private final LocalDate latestDate;
  private final Sink sink;

  private int part;
  private boolean ended;
  private int unreadableRows;
  private int skippedSchedulePages;

  /**
   * @param efiled whether the report was filed electronically (see {@link #isEfiled})
   * @param ptr whether it is a 278-T, which is all transactions and has no part headings
   * @param latestDate no transaction date can be later than this (the date OGE added the report)
   */
  OgeReportParser(boolean efiled, boolean ptr, LocalDate latestDate, Sink sink) {
    this.efiled = efiled;
    this.ptr = ptr;
    this.latestDate = latestDate;
    this.sink = sink;
  }

  /** Whether a page carries an Integrity.gov electronic signature. */
  static boolean isEfiled(List<OgePdfLines.Line> page) {
    for (OgePdfLines.Line line : page) {
      if (line.text().contains("Integrity.gov")) {
        return true;
      }
    }
    return false;
  }

  /** Lines in a table that began like a row but could not be read as one. */
  int unreadableRows() {
    return unreadableRows;
  }

  /** Pages of an attached "Schedule N for Part M", whose multi-line cells are not read. */
  int skippedSchedulePages() {
    return skippedSchedulePages;
  }

  /** Columns of the table header in force on a page; null positions mean no such column. */
  private static final class Columns {
    final boolean assets;
    final float[] starts;

    Columns(boolean assets, float[] starts) {
      this.assets = assets;
      this.starts = starts;
    }
  }

  /** The row being assembled from its first line and any wrapped lines. */
  private static final class Pending {
    String number;
    final StringBuilder[] cells;
    float lastY;

    Pending(String number, int columns, float y) {
      this.number = number;
      this.cells = new StringBuilder[columns];
      for (int i = 0; i < columns; i++) {
        cells[i] = new StringBuilder();
      }
      this.lastY = y;
    }

    String cell(int i) {
      String text = cells[i].toString().trim();
      return text.isEmpty() ? null : text;
    }
  }

  /** Reads one page. Rows never continue across pages. */
  void page(List<OgePdfLines.Line> lines) {
    for (OgePdfLines.Line line : lines) {
      if (SCHEDULE_PAGE.matcher(line.text()).matches()) {
        skippedSchedulePages++;
        return;
      }
    }
    Columns columns = null;
    Pending pending = null;
    for (OgePdfLines.Line line : lines) {
      String text = line.text();
      Matcher heading = PART_HEADING.matcher(text);
      if (heading.matches()) {
        pending = finish(columns, pending);
        columns = null;
        part = Integer.parseInt(heading.group(1));
        ended = false;
        continue;
      }
      if ("Endnotes".equals(text) || text.startsWith("Summary of Contents")) {
        pending = finish(columns, pending);
        columns = null;
        ended = true;
        continue;
      }
      if (ended) {
        continue;
      }
      Columns header = header(line);
      if (header != null) {
        pending = finish(columns, pending);
        columns = header;
        continue;
      }
      if (BOILERPLATE.matcher(text).matches()) {
        pending = finish(columns, pending);
        continue;
      }
      if (!efiled && (ptr || part == 7)) {
        scannedTransaction(text);
        continue;
      }
      if (columns == null) {
        continue;
      }
      OgePdfLines.Word first = line.words.get(0);
      boolean numberColumn = first.x < columns.starts[0] - COLUMN_SLACK;
      if (numberColumn && efiled && pending != null
          && line.y - pending.lastY <= WRAPPED_NUMBER_GAP && ROW_NUMBER.matcher(first.text).matches()) {
        pending.number += first.text;
        append(pending, columns, line.words.subList(1, line.words.size()));
        pending.lastY = line.y;
      } else if (numberColumn) {
        pending = finish(columns, pending);
        String number = rowNumber(first.text);
        if (number == null) {
          unreadableRows++;
          continue;
        }
        pending = new Pending(number, columns.starts.length, line.y);
        append(pending, columns, line.words.subList(1, line.words.size()));
      } else if (pending != null) {
        if (line.y - pending.lastY > MAX_LINE_GAP) {
          pending = finish(columns, pending);
        } else {
          append(pending, columns, line.words);
          pending.lastY = line.y;
        }
      }
    }
    finish(columns, pending);
  }

  private String rowNumber(String word) {
    String candidate = word;
    if (!efiled && SCANNED_ROW_NUMBER.matcher(word).matches() && word.matches(".*[\\d.].*")) {
      candidate = word.replace('I', '1').replace('l', '1');
    }
    if (!ROW_NUMBER.matcher(candidate).matches()) {
      return null;
    }
    return candidate;
  }

  private static void append(Pending pending, Columns columns, List<OgePdfLines.Word> words) {
    for (OgePdfLines.Word word : words) {
      int column = 0;
      for (int i = 1; i < columns.starts.length; i++) {
        if (word.x >= columns.starts[i] - COLUMN_SLACK) {
          column = i;
        }
      }
      StringBuilder cell = pending.cells[column];
      if (cell.length() > 0) {
        cell.append(' ');
      }
      cell.append(word.text);
    }
  }

  /**
   * The column positions if this line is a table header: for assets, description, EIF, value,
   * income type, income amount (and ownership, when printed); for transactions, description, type,
   * date, notification (when printed) and amount.
   */
  private Columns header(OgePdfLines.Line line) {
    Float description = null;
    Float eif = null;
    Float value = null;
    Float type = null;
    Float date = null;
    Float notification = null;
    Float amount = null;
    Float ownership = null;
    List<Float> income = new ArrayList<Float>();
    for (OgePdfLines.Word word : line.words) {
      String w = word.text.toLowerCase(java.util.Locale.ROOT);
      if ("description".equals(w)) {
        description = word.x;
      } else if ("eif".equals(w)) {
        eif = word.x;
      } else if ("value".equals(w)) {
        value = word.x;
      } else if ("income".equals(w)) {
        income.add(word.x);
      } else if ("type".equals(w)) {
        type = word.x;
      } else if ("date".equals(w)) {
        date = word.x;
      } else if ("notification".equals(w)) {
        notification = word.x;
      } else if ("amount".equals(w)) {
        amount = word.x;
      } else if ("ownership".equals(w)) {
        ownership = word.x;
      }
    }
    if (description == null) {
      return null;
    }
    if (eif != null && value != null && income.size() == 2) {
      float[] starts = {description, eif, value, income.get(0), income.get(1),
          ownership == null ? Float.MAX_VALUE : ownership};
      return new Columns(true, starts);
    }
    if (type != null && date != null && amount != null && value == null) {
      float[] starts = {description, type, date,
          notification == null ? amount : notification, amount};
      return new Columns(false, starts);
    }
    return null;
  }

  private Pending finish(Columns columns, Pending pending) {
    if (pending == null) {
      return null;
    }
    String description = pending.cell(0);
    boolean endnote = false;
    if (description != null && description.contains(ENDNOTE_MARK)) {
      endnote = true;
      description = description.replace(ENDNOTE_MARK, " ").replaceAll("\\s+", " ").trim();
    }
    if (description == null || !HAS_CONTENT.matcher(description).find()) {
      // A numbered line with nothing but a dash or a speck in it is a blank row of the form.
      return null;
    }
    String number = pending.number.endsWith(".")
        ? pending.number.substring(0, pending.number.length() - 1) : pending.number;
    if (columns.assets) {
      if (part == 2 || part == 5 || part == 6) {
        Asset asset = new Asset();
        asset.part = part;
        asset.lineNumber = number;
        asset.description = description;
        asset.hasEndnote = endnote;
        String eif = pending.cell(1);
        asset.eif = "NIA".equals(eif) ? "N/A" : eif;
        asset.valueText = pending.cell(2);
        asset.value = OgeAmounts.value(asset.valueText, efiled);
        asset.incomeType = pending.cell(3);
        asset.incomeText = pending.cell(4);
        asset.income = OgeAmounts.income(asset.incomeText, efiled);
        sink.asset(asset);
      }
    } else if (ptr || part == 7) {
      Transaction t = new Transaction();
      t.rowNumber = number;
      t.description = description;
      t.hasEndnote = endnote;
      t.typeText = pending.cell(1);
      t.type = OgeAmounts.transactionType(t.typeText, false);
      t.dateText = pending.cell(2);
      t.date = OgeAmounts.date(t.dateText, false, latestDate);
      // A 278e Part 7 has no notification column, so its position is the amount's.
      boolean notified = columns.starts[3] < columns.starts[4];
      t.notifiedOver30Days = notified ? yesNo(pending.cell(3)) : null;
      t.amountText = pending.cell(4);
      t.amount = OgeAmounts.value(t.amountText, true);
      sink.transaction(t);
    }
    return null;
  }

  private void scannedTransaction(String text) {
    Matcher m = TRANSACTION_LINE.matcher(text);
    boolean matched = m.matches();
    if (!matched && !UNPARSED_TRANSACTION.matcher(text).matches()) {
      return;
    }
    Transaction t = new Transaction();
    t.sourceText = text;
    String head = matched ? m.group(1) : text;
    Matcher number = LEADING_NUMBER.matcher(head);
    if (number.matches()) {
      t.rowNumber = number.group(1);
      head = number.group(2);
    }
    t.description = head;
    if (head.contains(ENDNOTE_MARK)) {
      t.hasEndnote = true;
    }
    if (matched) {
      t.typeText = m.group(2);
      t.type = OgeAmounts.transactionType(t.typeText, true);
      t.dateText = m.group(3);
      t.date = OgeAmounts.date(t.dateText, true, latestDate);
      t.notifiedOver30Days = yesNo(m.group(4));
      t.amountText = m.group(5);
      t.amount = OgeAmounts.value(t.amountText, false);
    } else {
      unreadableRows++;
    }
    sink.transaction(t);
  }

  /** "Yes" or "No" as a scan may misread them ("Vos", "Yoa", "no"); null for anything else. */
  private static Boolean yesNo(String text) {
    if (text == null) {
      return null;
    }
    if (text.matches("(?i)[yv][a-z]{1,2}[.,]?")) {
      return Boolean.TRUE;
    }
    return text.replaceAll("[.,]", "").equalsIgnoreCase("no") ? Boolean.FALSE : null;
  }
}
