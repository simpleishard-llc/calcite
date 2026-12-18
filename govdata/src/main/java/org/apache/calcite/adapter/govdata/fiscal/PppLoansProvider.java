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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code ppp_loans} — SBA Paycheck Protection Program FOIA loan-level data
 * from data.sba.gov.
 *
 * <p>The dataset is published as thirteen CSVs of roughly 400 MB each: one for loans of
 * $150,000 and over and twelve numbered files for loans up to $150,000. The {@code slice}
 * dimension names one file (for example {@code 150k_plus} or {@code up_to_150k_7}), so each
 * batch streams one file and memory stays bounded. The landing page is fetched fresh each run
 * and the file for the slice is found by its {@code public_<slice>_<asof>.csv} name, because the
 * as-of date in the filename changes on each reissue.
 */
public class PppLoansProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(PppLoansProvider.class);

  private static final String DATASET_PAGE = "https://data.sba.gov/dataset/ppp-foia";

  /** Any distribution CSV href on the landing page. */
  private static final Pattern CSV_HREF =
      Pattern.compile("href=\"([^\"]*/distribution/[^\"]*\\.csv)\"", Pattern.CASE_INSENSITIVE);

  /** {output column, source header, kind}: s string, d double, i integer. */
  private static final String[][] COLUMNS = {
      {"loan_number", "LoanNumber", "s"},
      {"date_approved", "DateApproved", "s"},
      {"processing_method", "ProcessingMethod", "s"},
      {"borrower_name", "BorrowerName", "s"},
      {"borrower_address", "BorrowerAddress", "s"},
      {"borrower_city", "BorrowerCity", "s"},
      {"borrower_state", "BorrowerState", "s"},
      {"borrower_zip", "BorrowerZip", "s"},
      {"loan_status", "LoanStatus", "s"},
      {"loan_status_date", "LoanStatusDate", "s"},
      {"term_months", "Term", "i"},
      {"initial_approval_amount", "InitialApprovalAmount", "d"},
      {"current_approval_amount", "CurrentApprovalAmount", "d"},
      {"undisbursed_amount", "UndisbursedAmount", "d"},
      {"franchise_name", "FranchiseName", "s"},
      {"servicing_lender_name", "ServicingLenderName", "s"},
      {"servicing_lender_state", "ServicingLenderState", "s"},
      {"originating_lender", "OriginatingLender", "s"},
      {"originating_lender_city", "OriginatingLenderCity", "s"},
      {"originating_lender_state", "OriginatingLenderState", "s"},
      {"rural_urban_indicator", "RuralUrbanIndicator", "s"},
      {"hubzone_indicator", "HubzoneIndicator", "s"},
      {"lmi_indicator", "LMIIndicator", "s"},
      {"business_age", "BusinessAgeDescription", "s"},
      {"project_city", "ProjectCity", "s"},
      {"project_county", "ProjectCountyName", "s"},
      {"project_state", "ProjectState", "s"},
      {"project_zip", "ProjectZip", "s"},
      {"congressional_district", "CD", "s"},
      {"jobs_reported", "JobsReported", "i"},
      {"naics_code", "NAICSCode", "s"},
      {"race", "Race", "s"},
      {"ethnicity", "Ethnicity", "s"},
      {"gender", "Gender", "s"},
      {"veteran", "Veteran", "s"},
      {"non_profit", "NonProfit", "s"},
      {"business_type", "BusinessType", "s"},
      {"utilities_proceed", "UTILITIES_PROCEED", "d"},
      {"payroll_proceed", "PAYROLL_PROCEED", "d"},
      {"mortgage_interest_proceed", "MORTGAGE_INTEREST_PROCEED", "d"},
      {"rent_proceed", "RENT_PROCEED", "d"},
      {"refinance_eidl_proceed", "REFINANCE_EIDL_PROCEED", "d"},
      {"health_care_proceed", "HEALTH_CARE_PROCEED", "d"},
      {"debt_interest_proceed", "DEBT_INTEREST_PROCEED", "d"},
      {"forgiveness_amount", "ForgivenessAmount", "d"},
      {"forgiveness_date", "ForgivenessDate", "s"},
  };

  private static final String[] REQUIRED = {"LoanNumber", "DateApproved", "InitialApprovalAmount"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String slice = variables.get("slice");
    if (slice == null || slice.isEmpty()) {
      throw new IOException("ppp_loans: no slice in dimension variables " + variables);
    }
    String url = resolveCsvUrl(slice);
    LOGGER.info("ppp_loans: slice {} resolved to {}", slice, url);
    return new CsvIterator(url, rawCache);
  }

  private static String resolveCsvUrl(String slice) throws IOException {
    HttpURLConnection conn = FiscalHttp.openGetWithRetry(DATASET_PAGE);
    String html;
    InputStream in = conn.getInputStream();
    try {
      html = FiscalHttp.readAll(in);
    } finally {
      in.close();
    }
    String prefix = "public_" + slice + "_";
    Matcher m = CSV_HREF.matcher(html);
    String found = null;
    while (m.find()) {
      String href = m.group(1);
      String fileName = href.substring(href.lastIndexOf('/') + 1);
      if (fileName.regionMatches(true, 0, prefix, 0, prefix.length())) {
        if (found != null) {
          throw new IOException("ppp_loans: more than one CSV matches '" + prefix + "*.csv' on "
              + DATASET_PAGE + ": " + found + " and " + href);
        }
        found = href.startsWith("http") ? href
            : href.startsWith("/") ? "https://data.sba.gov" + href : "https://data.sba.gov/" + href;
      }
    }
    if (found == null) {
      throw new IOException("ppp_loans: no CSV matching '" + prefix + "*.csv' found on "
          + DATASET_PAGE);
    }
    return found;
  }

  static Map<String, Object> toRow(List<String> cols, Map<String, Integer> idx) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    for (String[] c : COLUMNS) {
      String raw = FiscalHttp.cell(cols, FiscalHttp.col(idx, c[1]));
      if ("d".equals(c[2])) {
        row.put(c[0], FiscalHttp.toDouble(raw));
      } else if ("i".equals(c[2])) {
        row.put(c[0], FiscalHttp.toInt(raw));
      } else {
        row.put(c[0], FiscalHttp.str(raw));
      }
    }
    row.put("year", approvalYear(FiscalHttp.cell(cols, FiscalHttp.col(idx, "DateApproved"))));
    return row;
  }

  /** Year of an {@code MM/DD/YYYY} approval date; null when the cell is blank. */
  static Integer approvalYear(String dateApproved) {
    String d = FiscalHttp.str(dateApproved);
    if (d == null) {
      return null;
    }
    int slash = d.lastIndexOf('/');
    return FiscalHttp.toInt(slash < 0 ? d : d.substring(slash + 1));
  }

  /** Streams the rows of one CSV. */
  private static final class CsvIterator implements Iterator<Map<String, Object>> {
    private final String url;
    private final BufferedReader reader;
    private final Map<String, Integer> idx;
    private Map<String, Object> nextRow;
    private boolean done;

    CsvIterator(String url, RawCache rawCache) throws IOException {
      this.url = url;
      this.reader = new BufferedReader(
          new InputStreamReader(rawCache.openStream(url), StandardCharsets.UTF_8));
      String headerRecord = CsvRecordReader.readRecord(reader);
      if (headerRecord == null) {
        reader.close();
        throw new IOException("ppp_loans: empty CSV at " + url);
      }
      this.idx = FiscalHttp.headerIndex(CsvRecordReader.splitFields(headerRecord, ','));
      for (String req : REQUIRED) {
        FiscalHttp.required(idx, req, url);
      }
    }

    private void advance() {
      if (nextRow != null || done) {
        return;
      }
      try {
        while (true) {
          String record = CsvRecordReader.readRecord(reader);
          if (record == null) {
            reader.close();
            done = true;
            return;
          }
          List<String> cols = CsvRecordReader.splitFields(record, ',');
          if (cols.isEmpty()) {
            continue;
          }
          nextRow = toRow(cols, idx);
          return;
        }
      } catch (IOException e) {
        throw new RuntimeException("ppp_loans: streaming failed at " + url, e);
      }
    }

    @Override public boolean hasNext() {
      advance();
      return nextRow != null;
    }

    @Override public Map<String, Object> next() {
      advance();
      if (nextRow == null) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = nextRow;
      nextRow = null;
      return row;
    }
  }
}
