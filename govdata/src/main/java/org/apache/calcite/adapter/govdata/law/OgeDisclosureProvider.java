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
// storage-provider-guard:ignore-file - audited: every filesystem op here targets a local temp
// file, never an object-store URI.

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * DataProvider for the executive branch's public financial disclosures, from the Office of
 * Government Ethics' public collection (www.oge.gov): the President, the Vice President,
 * Senate-confirmed officials and other OGE filers.
 *
 * <p>{@code exec_fd_filings} is the collection's index, one row per document.
 * {@code exec_fd_assets} and {@code exec_fd_transactions} are read from the PDFs the index links
 * to directly; a document released only on request has no rows in them. The {@code year} dimension
 * is the year OGE added the document. PDFs are fetched and parsed one at a time.
 */
public class OgeDisclosureProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(OgeDisclosureProvider.class);

  static final String FILINGS = "exec_fd_filings";
  static final String ASSETS = "exec_fd_assets";
  static final String TRANSACTIONS = "exec_fd_transactions";

  private static final String INDEX_URL =
      "https://extapps2.oge.gov/201/Presiden.nsf/API.xsp/v3/rest";
  /** The service returns at most this many entries per request, whatever length is asked for. */
  private static final int PAGE_SIZE = 100;
  private static final String[] INDEX_COLUMNS =
      {"docDate", "title", "type", "name", "agency", "level"};

  private static final Set<String> ASSET_KINDS = new HashSet<String>(
      Arrays.asList("annual", "annual_termination", "termination", "nominee", "new_entrant",
          "candidate"));
  private static final Set<String> TRANSACTION_KINDS = new HashSet<String>(
      Arrays.asList("ptr", "annual", "annual_termination", "termination"));

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    if (!FILINGS.equals(table) && !ASSETS.equals(table) && !TRANSACTIONS.equals(table)) {
      throw new GovDataException("OgeDisclosureProvider does not serve table '" + table + "'");
    }
    String year = variables.get("year");
    if (year == null || year.isEmpty()) {
      throw new IOException(table + ": the 'year' dimension is required");
    }
    List<OgeDisclosureIndex.Entry> entries = fetchIndex(year);
    LOGGER.info("{}: OGE index lists {} documents added in {}", table, entries.size(), year);

    if (FILINGS.equals(table)) {
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      for (OgeDisclosureIndex.Entry entry : entries) {
        rows.add(filingRow(entry));
      }
      return rows.iterator();
    }
    Set<String> kinds = ASSETS.equals(table) ? ASSET_KINDS : TRANSACTION_KINDS;
    Deque<OgeDisclosureIndex.Entry> documents = new ArrayDeque<OgeDisclosureIndex.Entry>();
    Set<String> seen = new HashSet<String>();
    for (OgeDisclosureIndex.Entry entry : entries) {
      if (OgeDisclosureIndex.DOWNLOAD.equals(entry.availability)
          && kinds.contains(entry.reportKind) && seen.add(entry.documentId)) {
        documents.add(entry);
      }
    }
    LOGGER.info("{}: {} of them are reports to read for {}", table, documents.size(), year);
    return new RowIterator(table, documents);
  }

  /** Every entry added in {@code year}, read page by page from the search service. */
  private static List<OgeDisclosureIndex.Entry> fetchIndex(String year) throws IOException {
    List<OgeDisclosureIndex.Entry> entries = new ArrayList<OgeDisclosureIndex.Entry>();
    int matching;
    do {
      String url = indexUrl(year, entries.size());
      File json = StagingDirectory.newTempFile("oge-index-", ".json");
      OgeDisclosureIndex.Page page;
      try {
        ZipDownloadUtils.downloadToFile(url, null, json);
        page = OgeDisclosureIndex.parsePage(Files.readAllBytes(json.toPath()));
      } finally {
        Files.deleteIfExists(json.toPath());
      }
      matching = page.matching;
      if (page.entries.isEmpty() && entries.size() < matching) {
        throw new IOException("OGE disclosure index: " + matching + " entries match " + year
            + " but the page at offset " + entries.size() + " is empty");
      }
      for (OgeDisclosureIndex.Entry entry : page.entries) {
        if (!entry.dateAdded.startsWith(year + "-")) {
          throw new IOException("OGE disclosure index: asked for " + year + " and got an entry "
              + "added " + entry.dateAdded);
        }
        entries.add(entry);
      }
    } while (entries.size() < matching);
    return entries;
  }

  /** A page of the index filtered to one year, in the request form the search page itself sends. */
  static String indexUrl(String year, int start) {
    StringBuilder url = new StringBuilder(INDEX_URL)
        .append("?draw=1&start=").append(start).append("&length=").append(PAGE_SIZE);
    for (int i = 0; i < INDEX_COLUMNS.length; i++) {
      String column = "columns[" + i + "]";
      param(url, column + "[data]", INDEX_COLUMNS[i]);
      param(url, column + "[searchable]", "true");
      param(url, column + "[search][value]", i == 0 ? year + "-" : "");
    }
    return url.toString();
  }

  private static void param(StringBuilder url, String name, String value) {
    try {
      url.append('&').append(URLEncoder.encode(name, "UTF-8"))
          .append('=').append(URLEncoder.encode(value, "UTF-8"));
    } catch (UnsupportedEncodingException e) {
      throw new IllegalStateException("UTF-8 is always supported", e);
    }
  }

  static Map<String, Object> filingRow(OgeDisclosureIndex.Entry entry) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    putFiler(row, entry);
    row.put("pay_level", entry.payLevel);
    row.put("amended_date", entry.amendedDate);
    row.put("availability", entry.availability);
    row.put("request_url", entry.requestUrl);
    return row;
  }

  private static void putFiler(Map<String, Object> row, OgeDisclosureIndex.Entry entry) {
    row.put("document_id", entry.documentId);
    row.put("filer_name", entry.filerName);
    row.put("agency", entry.agency);
    row.put("position_title", entry.positionTitle);
    row.put("report_type", entry.reportType);
    row.put("report_kind", entry.reportKind);
    row.put("report_year", entry.reportYear);
    row.put("date_added", entry.dateAdded);
    row.put("pdf_url", entry.pdfUrl);
  }

  /** Works through the PDFs lazily, holding only the rows of the report being read. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final String table;
    private final Deque<OgeDisclosureIndex.Entry> documents;
    private final Deque<Map<String, Object>> rows = new ArrayDeque<Map<String, Object>>();

    RowIterator(String table, Deque<OgeDisclosureIndex.Entry> documents) {
      this.table = table;
      this.documents = documents;
    }

    @Override public boolean hasNext() {
      while (rows.isEmpty() && !documents.isEmpty()) {
        try {
          readReport(table, documents.removeFirst(), rows);
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      }
      return !rows.isEmpty();
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return rows.removeFirst();
    }
  }

  private static void readReport(String table, OgeDisclosureIndex.Entry entry,
      Deque<Map<String, Object>> out) throws IOException {
    File pdf = StagingDirectory.newTempFile("oge-278-", ".pdf");
    try {
      try {
        ZipDownloadUtils.downloadToFile(entry.pdfUrl, null, pdf);
      } catch (java.io.FileNotFoundException e) {
        // The index can still list a report OGE has since removed (it keeps them six years).
        LOGGER.warn("{}: the index lists {} but it is not published ({}); no rows", table,
            entry.pdfUrl, e.getMessage());
        return;
      }
      parseReport(table, entry, pdf, out);
    } finally {
      Files.deleteIfExists(pdf.toPath());
    }
  }

  /** Reads one downloaded report into rows of {@code table}. */
  static void parseReport(final String table, final OgeDisclosureIndex.Entry entry, File pdf,
      final Deque<Map<String, Object>> out) throws IOException {
    final ReportReader reader = new ReportReader(table, entry, out);
    OgePdfLines.forEachPage(pdf, reader);
    reader.finish();
  }

  /**
   * Holds the first pages until the report is known to be electronically filed or not (the
   * signature that tells is on the first or second page), then parses every page.
   */
  private static final class ReportReader implements OgePdfLines.PageSink {
    private static final int SIGNATURE_PAGES = 3;

    private final String table;
    private final OgeDisclosureIndex.Entry entry;
    private final Deque<Map<String, Object>> out;
    private final List<List<OgePdfLines.Line>> held = new ArrayList<List<OgePdfLines.Line>>();
    private OgeReportParser parser;
    private boolean efiled;
    private int rowSeq;
    private int textLines;

    ReportReader(String table, OgeDisclosureIndex.Entry entry, Deque<Map<String, Object>> out) {
      this.table = table;
      this.entry = entry;
      this.out = out;
    }

    @Override public void page(List<OgePdfLines.Line> lines) {
      textLines += lines.size();
      if (parser != null) {
        parser.page(lines);
        return;
      }
      held.add(lines);
      efiled |= OgeReportParser.isEfiled(lines);
      if (efiled || held.size() == SIGNATURE_PAGES) {
        start();
      }
    }

    private void start() {
      parser = new OgeReportParser(efiled, "ptr".equals(entry.reportKind),
          LocalDate.parse(entry.dateAdded), new OgeReportParser.Sink() {
            @Override public void asset(OgeReportParser.Asset asset) {
              if (ASSETS.equals(table)) {
                out.addLast(assetRow(entry, efiled, ++rowSeq, asset));
              }
            }

            @Override public void transaction(OgeReportParser.Transaction transaction) {
              if (TRANSACTIONS.equals(table)) {
                out.addLast(transactionRow(entry, efiled, ++rowSeq, transaction));
              }
            }
          });
      for (List<OgePdfLines.Line> page : held) {
        parser.page(page);
      }
      held.clear();
    }

    void finish() {
      if (parser == null) {
        start();
      }
      if (rowSeq == 0) {
        // A scan published without a text layer, or a report with nothing in these parts.
        LOGGER.warn("{}: no rows read from {} ({}, {}; {} lines of text)", table, entry.pdfUrl,
            entry.filerName, entry.reportType, textLines);
      }
      if (parser.unreadableRows() > 0 || parser.skippedSchedulePages() > 0) {
        LOGGER.warn("{}: {}: {} table rows could not be read in full, {} schedule pages skipped",
            table, entry.pdfUrl, parser.unreadableRows(), parser.skippedSchedulePages());
      }
    }
  }

  private static Map<String, Object> assetRow(OgeDisclosureIndex.Entry entry, boolean efiled,
      int rowSeq, OgeReportParser.Asset a) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    putFiler(row, entry);
    row.put("text_source", textSource(efiled));
    row.put("row_seq", rowSeq);
    row.put("part_number", a.part);
    row.put("line_number", a.lineNumber);
    row.put("asset_description", a.description);
    row.put("has_endnote", a.hasEndnote);
    row.put("excepted_investment_fund", a.eif);
    row.put("value_range", a.valueText);
    row.put("value_min", a.value == null ? null : a.value.min);
    row.put("value_max", a.value == null ? null : a.value.max);
    row.put("income_type", a.incomeType);
    row.put("income_range", a.incomeText);
    row.put("income_min", a.income == null ? null : a.income.min);
    row.put("income_max", a.income == null ? null : a.income.max);
    return row;
  }

  private static Map<String, Object> transactionRow(OgeDisclosureIndex.Entry entry,
      boolean efiled, int rowSeq, OgeReportParser.Transaction t) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    putFiler(row, entry);
    row.put("text_source", textSource(efiled));
    row.put("row_seq", rowSeq);
    row.put("row_number", t.rowNumber);
    row.put("asset_description", t.description);
    row.put("has_endnote", t.hasEndnote);
    row.put("transaction_type", t.type);
    row.put("transaction_type_text", t.typeText);
    row.put("transaction_date", t.date);
    row.put("transaction_date_text", t.dateText);
    row.put("notified_over_30_days_ago", t.notifiedOver30Days);
    row.put("amount_range", t.amountText);
    row.put("amount_min", t.amount == null ? null : t.amount.min);
    row.put("amount_max", t.amount == null ? null : t.amount.max);
    row.put("source_text", t.sourceText);
    return row;
  }

  private static String textSource(boolean efiled) {
    return efiled ? "efiled" : "scanned_or_other";
  }
}
