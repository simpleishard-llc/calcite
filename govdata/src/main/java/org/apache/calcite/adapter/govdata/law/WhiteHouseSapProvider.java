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

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * DataProvider for {@code sap_statements}: the Statements of Administration Policy (SAPs) the
 * Office of Management and Budget issues on pending legislation, from 2021 onward.
 *
 * <p>The {@code year} dimension is the calendar year the statement was issued. Two index pages
 * list the statements: the current administration's page on whitehouse.gov and the previous
 * administration's archived copy; each entry links a PDF. The statements of a year are those the
 * listing dates in that year, plus the few entries the listing gives no date for, whose date is
 * read from the statement. Every PDF's own header (date and stage) is the date of record; a
 * statement whose listing date and header date fall in different years fails the run.
 */
public class WhiteHouseSapProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(WhiteHouseSapProvider.class);

  static final String TABLE = "sap_statements";

  static final String CURRENT_PAGE =
      "https://www.whitehouse.gov/omb/statements-of-administration-policy/";
  static final String CURRENT_PRESIDENT = "Donald J. Trump";
  static final String ARCHIVE_PAGE =
      "https://bidenwhitehouse.archives.gov/omb/statements-of-administration-policy/";
  static final String ARCHIVE_PRESIDENT = "Joseph R. Biden Jr.";

  private static final SupremeCourtSite SITE =
      new SupremeCourtSite(1000L, new long[] {5000L, 15000L, 45000L, 90000L});

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("WhiteHouseSapProvider does not serve table '"
          + config.getName() + "'");
    }
    String yearValue = variables.get("year");
    if (yearValue == null || yearValue.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' dimension is required");
    }
    int year = Integer.parseInt(yearValue);

    Deque<Task> tasks = new ArrayDeque<Task>();
    Set<String> seen = new HashSet<String>();
    addPage(CURRENT_PAGE, CURRENT_PRESIDENT, year, tasks, seen);
    addPage(ARCHIVE_PAGE, ARCHIVE_PRESIDENT, year, tasks, seen);
    LOGGER.info("{}: year {} has {} candidate statements", TABLE, year, tasks.size());
    return new RowIterator(year, tasks);
  }

  private static void addPage(String pageUrl, String president, int year, Deque<Task> tasks,
      Set<String> seen) throws IOException {
    List<WhiteHouseSapListing.Entry> entries =
        WhiteHouseSapListing.parse(SITE.getHtml(pageUrl), pageUrl);
    for (WhiteHouseSapListing.Entry entry : entries) {
      if (!seen.add(entry.pdfUrl)) {
        continue;
      }
      if (entry.listedDate == null || entry.listedDate.getYear() == year) {
        tasks.addLast(new Task(entry, pageUrl, president));
      }
    }
  }

  private static final class Task {
    final WhiteHouseSapListing.Entry entry;
    final String pageUrl;
    final String president;

    Task(WhiteHouseSapListing.Entry entry, String pageUrl, String president) {
      this.entry = entry;
      this.pageUrl = pageUrl;
      this.president = president;
    }
  }

  /** Reads one PDF at a time, so only the row being built is held. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final int year;
    private final Deque<Task> tasks;
    private Map<String, Object> next;

    RowIterator(int year, Deque<Task> tasks) {
      this.year = year;
      this.tasks = tasks;
    }

    @Override public boolean hasNext() {
      while (next == null && !tasks.isEmpty()) {
        try {
          next = read(year, tasks.removeFirst());
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      }
      return next != null;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = next;
      next = null;
      return row;
    }
  }

  /** The row for one statement, or null when an undated listing entry falls in another year. */
  private static Map<String, Object> read(int year, Task task) throws IOException {
    final WhiteHouseSapListing.Entry entry = task.entry;
    File pdf = StagingDirectory.newTempFile("sap-", ".pdf");
    try {
      try {
        SITE.download(entry.pdfUrl, pdf);
      } catch (SupremeCourtSite.NotFoundException gone) {
        throw SupremeCourtSite.brokenLink("the listing " + task.pageUrl + " links "
            + entry.pdfUrl, gone);
      }
      final List<String> pages = new ArrayList<String>();
      PdfPageTexts.forEachPage(pdf, new PdfPageTexts.PageSink() {
        @Override public void page(int pageNumber, String text) {
          pages.add(text);
        }
      });
      if (pages.isEmpty()) {
        throw new IOException(entry.pdfUrl + " has no pages");
      }
      WhiteHouseSapHeader header = WhiteHouseSapHeader.parse(pages.get(0), entry.pdfUrl);
      LocalDate issued = header.date;
      if (entry.listedDate != null && entry.listedDate.getYear() != issued.getYear()) {
        throw new IOException(entry.pdfUrl + ": the listing dates it " + entry.listedDate
            + " but the statement is dated " + issued);
      }
      if (issued.getYear() != year) {
        return null;
      }
      StringBuilder text = new StringBuilder();
      for (String page : pages) {
        text.append(page);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("pdf_url", entry.pdfUrl);
      row.put("issued_date", issued.toString());
      if (entry.designation != null) {
        row.put("designation", entry.designation);
      }
      row.put("title", entry.title);
      if (header.stage != null) {
        row.put("stage", header.stage);
      }
      row.put("president", task.president);
      row.put("source_page", task.pageUrl);
      row.put("page_count", Integer.valueOf(pages.size()));
      row.put("statement_text", text.toString());
      return row;
    } finally {
      Files.deleteIfExists(pdf.toPath());
    }
  }
}
