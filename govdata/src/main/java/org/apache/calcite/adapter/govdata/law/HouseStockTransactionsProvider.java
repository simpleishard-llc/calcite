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
// file or the local temp directory ZipDownloadUtils.downloadZipToTempDir returns, never an
// object-store URI.

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;

import javax.xml.stream.XMLStreamException;

/**
 * DataProvider for {@code member_stock_transactions} and {@code member_ptr_filings}: House
 * members' Periodic Transaction Reports (PTRs) — the STOCK Act disclosures of a member's,
 * spouse's or dependent child's stock trades — from the Clerk of the House's own bulk
 * financial-disclosure system.
 *
 * <p>Coverage is House only. The Senate's parallel eFD filings (efdsearch.senate.gov) are read by
 * {@link SenateFinancialDisclosureProvider} into {@code fd_transactions} and the other {@code fd_*}
 * tables.
 *
 * <p>The {@code year} dimension selects one annual index,
 * {@code disclosures-clerk.house.gov/public_disc/financial-pdfs/{year}FD.zip}, which lists every
 * filing of every kind (annual reports, amendments, terminations, PTRs, ...) by every House
 * member and candidate that year. Only {@link HouseFinancialDisclosureIndex.Entry#filingType}
 * {@code "P"} entries are PTRs; each is one PDF at
 * {@code public_disc/ptr-pdfs/{year}/{docId}.pdf}, fetched and parsed lazily so only one is held
 * in memory at a time.
 *
 * <p>Two kinds of filing yield no transaction rows and are logged, so
 * {@code member_stock_transactions} does not hold their transactions: a paper PTR, which the Clerk
 * publishes as scanned page images with no text layer, and a PTR whose text
 * {@link HousePtrTextParser} finds no transaction row in. {@code member_ptr_filings} lists every
 * PTR in the index with which of those cases it is.
 *
 * <p>Both tables read the same PDFs. A completed {@code member_stock_transactions} pass over a
 * year keeps one outcome per filing, which {@code member_ptr_filings} for that year is built from
 * when it runs afterwards in the same JVM, so the two agree and each PDF is fetched once. Run on
 * its own, {@code member_ptr_filings} reads the PDFs itself.
 */
public class HouseStockTransactionsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(HouseStockTransactionsProvider.class);

  static final String TABLE = "member_stock_transactions";

  static final String FILINGS_TABLE = "member_ptr_filings";

  /** {@code parse_status}: the filing's transactions were read from its text. */
  static final String PARSED = "parsed";
  /** {@code parse_status}: page images with no text layer (a paper filing). */
  static final String IMAGE_ONLY = "image_only";
  /** {@code parse_status}: the PDF has text, but no transaction row was found in it. */
  static final String NO_TRANSACTIONS_READ = "no_transactions_read";

  private static final String SITE = "https://disclosures-clerk.house.gov/public_disc";

  private static final String PTR_FILING_TYPE = "P";

  /** Outcomes of each year whose transactions pass has completed, keyed by year. */
  private static final Map<String, List<Filing>> COMPLETED_YEARS =
      new ConcurrentHashMap<String, List<Filing>>();

  /** One PTR of the index with what reading its PDF gave. */
  static final class Filing {
    final HouseFinancialDisclosureIndex.Entry entry;
    final String parseStatus;
    final int transactionRowCount;

    Filing(HouseFinancialDisclosureIndex.Entry entry, String parseStatus,
        int transactionRowCount) {
      this.entry = entry;
      this.parseStatus = parseStatus;
      this.transactionRowCount = transactionRowCount;
    }
  }

  /** What the text of one PTR PDF holds. */
  static final class Reading {
    final String parseStatus;
    final List<HousePtrTextParser.Row> transactions;

    Reading(String parseStatus, List<HousePtrTextParser.Row> transactions) {
      this.parseStatus = parseStatus;
      this.transactions = transactions;
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    if (!TABLE.equals(table) && !FILINGS_TABLE.equals(table)) {
      throw new GovDataException("HouseStockTransactionsProvider does not serve table '"
          + table + "'");
    }
    String year = variables.get("year");
    if (year == null || year.isEmpty()) {
      throw new IOException(table + ": the 'year' dimension is required");
    }

    if (FILINGS_TABLE.equals(table)) {
      return filingRows(year).iterator();
    }
    return new RowIterator(year, new ArrayDeque<HouseFinancialDisclosureIndex.Entry>(
        listPtrs(table, year)));
  }

  private static List<HouseFinancialDisclosureIndex.Entry> listPtrs(String table, String year)
      throws IOException {
    List<HouseFinancialDisclosureIndex.Entry> ptrs = fetchPtrEntries(year);
    LOGGER.info("{}: {} index lists {} periodic transaction reports", table, year, ptrs.size());
    return ptrs;
  }

  private static List<Map<String, Object>> filingRows(String year) throws IOException {
    List<Filing> filings = COMPLETED_YEARS.get(year);
    if (filings == null) {
      filings = new ArrayList<Filing>();
      for (HouseFinancialDisclosureIndex.Entry entry : listPtrs(FILINGS_TABLE, year)) {
        Reading reading = readFiling(year, entry);
        filings.add(new Filing(entry, reading.parseStatus, reading.transactions.size()));
      }
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(filings.size());
    for (Filing filing : filings) {
      rows.add(filingRow(year, filing));
    }
    return rows;
  }

  private static List<HouseFinancialDisclosureIndex.Entry> fetchPtrEntries(String year)
      throws IOException {
    String indexUrl = SITE + "/financial-pdfs/" + year + "FD.zip";
    File dir = ZipDownloadUtils.downloadZipToTempDir(indexUrl, null, "house-fd-" + year);
    try {
      File xml = new File(dir, year + "FD.xml");
      List<HouseFinancialDisclosureIndex.Entry> all;
      try (InputStream in = new FileInputStream(xml)) {
        all = HouseFinancialDisclosureIndex.parse(in);
      } catch (XMLStreamException e) {
        throw new IOException(indexUrl + ": failed to parse " + xml.getName(), e);
      }
      List<HouseFinancialDisclosureIndex.Entry> ptrs =
          new ArrayList<HouseFinancialDisclosureIndex.Entry>();
      for (HouseFinancialDisclosureIndex.Entry entry : all) {
        if (PTR_FILING_TYPE.equals(entry.filingType)) {
          ptrs.add(entry);
        }
      }
      return ptrs;
    } finally {
      deleteRecursively(dir);
    }
  }

  private static void deleteRecursively(File dir) {
    File[] children = dir.listFiles();
    if (children != null) {
      for (File child : children) {
        deleteRecursively(child);
      }
    }
    dir.delete();
  }

  /** Works through the PTR PDFs lazily, holding only the rows of the filing being read. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final String year;
    private final Deque<HouseFinancialDisclosureIndex.Entry> tasks;
    private final Deque<Map<String, Object>> rows = new ArrayDeque<Map<String, Object>>();
    private final List<Filing> filings = new ArrayList<Filing>();
    private final int listed;

    RowIterator(String year, Deque<HouseFinancialDisclosureIndex.Entry> tasks) {
      this.year = year;
      this.tasks = tasks;
      this.listed = tasks.size();
    }

    @Override public boolean hasNext() {
      while (rows.isEmpty() && !tasks.isEmpty()) {
        HouseFinancialDisclosureIndex.Entry entry = tasks.removeFirst();
        try {
          Reading reading = readFiling(year, entry);
          filings.add(new Filing(entry, reading.parseStatus, reading.transactions.size()));
          int rowSeq = 1;
          for (HousePtrTextParser.Row t : reading.transactions) {
            rows.addLast(row(entry, pdfUrl(year, entry), rowSeq++, t));
          }
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      }
      // Only a pass that read every listed filing is kept: one that failed part-way is not.
      if (rows.isEmpty() && filings.size() == listed) {
        COMPLETED_YEARS.put(year, filings);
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

  private static String pdfUrl(String year, HouseFinancialDisclosureIndex.Entry entry) {
    return SITE + "/ptr-pdfs/" + year + "/" + entry.docId + ".pdf";
  }

  private static Reading readFiling(String year, HouseFinancialDisclosureIndex.Entry entry)
      throws IOException {
    String url = pdfUrl(year, entry);
    File pdf = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("house-ptr-", ".pdf");
    try {
      ZipDownloadUtils.downloadToFile(url, null, pdf);
      final List<String> pages = new ArrayList<String>();
      PdfPageTexts.forEachPage(pdf, new PdfPageTexts.PageSink() {
        @Override public void page(int pageNumber, String text) {
          pages.add(text);
        }
      });
      Reading reading = read(pages);
      if (IMAGE_ONLY.equals(reading.parseStatus)) {
        // A paper PTR is published as page images with no text layer; reading it needs OCR,
        // which this provider does not do.
        LOGGER.warn("{}: filing {} ({}) has no extractable text (a scanned image?); no "
            + "transactions read", url, entry.docId, entry.lastName);
      } else if (NO_TRANSACTIONS_READ.equals(reading.parseStatus)) {
        // Recorded rather than failed, so one unrecognized layout does not discard the rows of
        // every other filing in the year.
        LOGGER.warn("{}: no transaction rows found in a periodic transaction report with "
            + "extractable text (filing {}, {})", url, entry.docId, entry.lastName);
      }
      return reading;
    } finally {
      Files.deleteIfExists(pdf.toPath());
    }
  }

  /** Classifies the page texts of one PTR PDF and parses its transactions. */
  static Reading read(List<String> pages) {
    if (!hasExtractableText(pages)) {
      return new Reading(IMAGE_ONLY, Collections.<HousePtrTextParser.Row>emptyList());
    }
    List<HousePtrTextParser.Row> transactions = HousePtrTextParser.parse(pages);
    return new Reading(transactions.isEmpty() ? NO_TRANSACTIONS_READ : PARSED, transactions);
  }

  static Map<String, Object> filingRow(String year, Filing filing) {
    Map<String, Object> row = filerColumns(filing.entry);
    row.put("parse_status", filing.parseStatus);
    row.put("has_transactions", Boolean.valueOf(PARSED.equals(filing.parseStatus)));
    row.put("transaction_row_count", Integer.valueOf(filing.transactionRowCount));
    row.put("pdf_url", pdfUrl(year, filing.entry));
    return row;
  }

  private static Map<String, Object> filerColumns(HouseFinancialDisclosureIndex.Entry entry) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("chamber", "house");
    row.put("filer_last_name", entry.lastName);
    row.put("filer_first_name", entry.firstName);
    row.put("state", stateOf(entry.stateDistrict));
    row.put("district", districtOf(entry.stateDistrict));
    row.put("filing_id", entry.docId);
    row.put("filing_date", isoFilingDate(entry.filingDate));
    return row;
  }

  private static Map<String, Object> row(HouseFinancialDisclosureIndex.Entry entry,
      String pdfUrl, int rowSeq, HousePtrTextParser.Row t) {
    Map<String, Object> row = filerColumns(entry);
    row.put("row_seq", Integer.valueOf(rowSeq));
    if (t.ownerCode != null) {
      row.put("owner_code", t.ownerCode);
    }
    row.put("asset_name", t.assetName);
    if (t.ticker != null) {
      row.put("ticker", t.ticker);
    }
    row.put("asset_type_code", t.assetTypeCode);
    row.put("transaction_type", t.transactionType);
    row.put("transaction_date", t.transactionDate);
    row.put("notification_date", t.notificationDate);
    row.put("amount_range", t.amountRange);
    if (t.amountMin != null) {
      row.put("amount_min", t.amountMin);
    }
    if (t.amountMax != null) {
      row.put("amount_max", t.amountMax);
    }
    if (t.filingStatus != null) {
      row.put("filing_status", t.filingStatus);
    }
    row.put("pdf_url", pdfUrl);
    return row;
  }

  private static final int MIN_EXTRACTABLE_TEXT_CHARS = 50;

  private static boolean hasExtractableText(List<String> pages) {
    int total = 0;
    for (String page : pages) {
      total += page.trim().length();
    }
    return total >= MIN_EXTRACTABLE_TEXT_CHARS;
  }

  /** {@code "CA11"} to {@code "CA"}; blank when the index gives no state/district. */
  private static String stateOf(String stateDistrict) {
    return stateDistrict.length() >= 2 ? stateDistrict.substring(0, 2) : null;
  }

  /** {@code "CA11"} to {@code "11"}; null when the index gives no state/district. */
  private static String districtOf(String stateDistrict) {
    return stateDistrict.length() > 2 ? stateDistrict.substring(2) : null;
  }

  /** {@code "9/10/2025"} to {@code "2025-09-10"}. */
  private static String isoFilingDate(String date) {
    String[] parts = date.split("/");
    return String.format("%s-%02d-%02d", parts[2], Integer.parseInt(parts[0]),
        Integer.parseInt(parts[1]));
  }
}
