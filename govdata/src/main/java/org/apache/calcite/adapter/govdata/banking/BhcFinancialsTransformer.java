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
package org.apache.calcite.adapter.govdata.banking;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Streaming transformer for the Federal Reserve's FR Y-9C bulk file "BHCF" published by the
 * FFIEC National Information Center: one row per bank holding company per quarter, with the
 * consolidated headcount, balance sheet and income statement items.
 *
 * <p>www.ffiec.gov answers a Cloudflare challenge to every non-browser client, so the file is
 * fetched through a headed browser session ({@link HeadedPageSession}). The site answers HTTP
 * 200 with an HTML page for a file that does not exist: inside the publication window that
 * yields no rows, after it an error.
 *
 * <p>The file is a {@code ^}-delimited text with one column per FR Y-9C item (about 1,100 to
 * 2,200 columns); the table keeps a fixed set of items, every one of which the file must carry.
 * Dollar items are in thousands of dollars; income items accumulate from the start of the
 * calendar year. The file also lists companies that do not file the FR Y-9C (the semiannual
 * FR Y-9SP filers, about 3,200 in each June and December file); they carry none of the table's
 * items and are skipped.
 */
public class BhcFinancialsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(BhcFinancialsTransformer.class);

  private static final Object LOCK = new Object();

  /** Days after a quarter ends within which a missing file means "not published yet". */
  static final int PUBLICATION_WINDOW_DAYS = 150;

  private static final String FILE_PATH = "/npw/FinancialReport/ReturnBHCFZipFiles";
  private static final String BASE_URL = "https://www.ffiec.gov";

  /** Output column, file column; text identification items. */
  private static final String[][] TEXT_ITEMS = {
      {"legal_name", "RSSD9017"},
      {"city", "RSSD9130"},
      {"state_abbr", "RSSD9200"},
      {"zip", "RSSD9220"},
  };

  /** Output column, FR Y-9C item; whole-number items (counts and thousands of dollars). */
  private static final String[][] NUMBER_ITEMS = {
      {"full_time_equivalent_employees", "BHCK4150"},
      {"total_assets_thousands", "BHCK2170"},
      {"total_liabilities_thousands", "BHCK2948"},
      {"total_equity_capital_thousands", "BHCK3210"},
      {"loans_and_leases_thousands", "BHCK2122"},
      {"allowance_for_loan_losses_thousands", "BHCK3123"},
      {"interest_income_ytd_thousands", "BHCK4107"},
      {"interest_expense_ytd_thousands", "BHCK4073"},
      {"net_interest_income_ytd_thousands", "BHCK4074"},
      {"provision_for_credit_losses_ytd_thousands", "BHCK4230"},
      {"noninterest_income_ytd_thousands", "BHCK4079"},
      {"noninterest_expense_ytd_thousands", "BHCK4093"},
      {"salaries_and_benefits_ytd_thousands", "BHCK4135"},
      {"premises_and_equipment_expense_ytd_thousands", "BHCK4217"},
      {"net_income_ytd_thousands", "BHCK4340"},
  };

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "bhc_financials is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    int quarter = Integer.parseInt(context.getDimensionValues().get("quarter"));
    String fileName = fileName(year, quarter);
    List<Map<String, Object>> rows = download(context, fileName, year, quarter);
    LOGGER.info("bhc_financials: {} holding companies for {}-Q{}", rows.size(), year, quarter);
    return rows.iterator();
  }

  /**
   * Downloads one file in a browser session of its own. FFIEC answers HTTP 403 to every request
   * after the first in a browser session (a listing page counts), so the session is closed after
   * each file, and one file is read at a time. A file that does not exist is answered with an
   * HTML page and HTTP 200, so a body that is not a zip means the quarter is not published: no
   * rows inside the publication window, an error after it.
   */
  private static List<Map<String, Object>> download(RequestContext context, String fileName,
      int year, int quarter) throws IOException {
    synchronized (LOCK) {
      try {
        HeadedPageSession session = HeadedPageSession.get(context);
        try (InputStream raw = session.openStream(BASE_URL + FILE_PATH + "?zipfilename="
            + fileName)) {
          if (raw == null) {
            throw new IOException("bhc_financials: " + fileName + " answered 404");
          }
          BufferedInputStream zip = new BufferedInputStream(raw);
          zip.mark(2);
          boolean isZip = zip.read() == 'P' && zip.read() == 'K';
          zip.reset();
          if (!isZip) {
            if (awaitingPublication(year, quarter, LocalDate.now(ZoneOffset.UTC))) {
              LOGGER.info("bhc_financials: {} not published yet", fileName);
              return Collections.<Map<String, Object>>emptyList();
            }
            throw new IOException("bhc_financials: " + fileName
                + " is not a zip file and is past the publication window");
          }
          return parseZip(zip, fileName, year, quarter);
        }
      } finally {
        HeadedPageSession.closeCurrent();
      }
    }
  }

  /** The file name of a quarter, such as {@code BHCF20250930.ZIP}. */
  static String fileName(int year, int quarter) {
    return "BHCF" + quarterEnd(year, quarter).toString().replace("-", "") + ".ZIP";
  }

  static LocalDate quarterEnd(int year, int quarter) {
    return LocalDate.of(year, quarter * 3, 1).plusMonths(1).minusDays(1);
  }

  static boolean awaitingPublication(int year, int quarter, LocalDate today) {
    return today.isBefore(quarterEnd(year, quarter).plusDays(PUBLICATION_WINDOW_DAYS));
  }

  /** Reads the one text member of the zip into rows. */
  static List<Map<String, Object>> parseZip(InputStream zip, String fileName, int year,
      int quarter)
      throws IOException {
    ZipInputStream in = new ZipInputStream(zip);
    ZipEntry entry = in.getNextEntry();
    if (entry == null) {
      throw new IOException("bhc_financials: " + fileName + " is not a zip with a member");
    }
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(in, StandardCharsets.ISO_8859_1));
    String header = reader.readLine();
    if (header == null) {
      throw new IOException("bhc_financials: " + entry.getName() + " is empty");
    }
    String[] names = header.split("\\^", -1);
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int i = 0; i < names.length; i++) {
      index.put(names[i].trim(), i);
    }
    List<String> required = new ArrayList<String>();
    required.add("RSSD9001");
    required.add("RSSD9999");
    for (String[] item : TEXT_ITEMS) {
      required.add(item[1]);
    }
    for (String[] item : NUMBER_ITEMS) {
      required.add(item[1]);
    }
    for (String column : required) {
      if (!index.containsKey(column)) {
        throw new IOException("bhc_financials: " + entry.getName() + " has no column " + column);
      }
    }
    String expectedDate = quarterEnd(year, quarter).toString().replace("-", "");
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    int skipped = 0;
    while ((line = reader.readLine()) != null) {
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] f = line.split("\\^", -1);
      if (f.length != names.length) {
        throw new IOException("bhc_financials: " + entry.getName() + " record has " + f.length
            + " fields, header has " + names.length + ": " + line.substring(0, 60));
      }
      String reported = f[index.get("RSSD9999")].trim();
      if (!expectedDate.equals(reported)) {
        throw new IOException("bhc_financials: " + entry.getName() + " carries report date "
            + reported + ", expected " + expectedDate);
      }
      if (f[index.get("BHCK2170")].trim().isEmpty()) {
        // Not an FR Y-9C filer: the semiannual FR Y-9SP companies in the June and December
        // files report other items (BHCP...), so none of this table's items exist for them.
        skipped++;
        continue;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("quarter", quarter);
      row.put("report_date", quarterEnd(year, quarter).toString());
      row.put("rssd_id", Long.valueOf(f[index.get("RSSD9001")].trim()));
      for (String[] item : TEXT_ITEMS) {
        String v = f[index.get(item[1])].trim();
        row.put(item[0], v.isEmpty() ? null : v);
      }
      for (String[] item : NUMBER_ITEMS) {
        String v = f[index.get(item[1])].trim();
        row.put(item[0], v.isEmpty() ? null : Long.valueOf(v));
      }
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("bhc_financials: " + entry.getName() + " has no FR Y-9C records");
    }
    LOGGER.debug("bhc_financials: {} FR Y-9C rows, {} other filers skipped in {}", rows.size(),
        skipped, entry.getName());
    return rows;
  }
}
