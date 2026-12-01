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
package org.apache.calcite.adapter.govdata.cyber.threat;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;

import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared access to the FBI Internet Crime Complaint Center (IC3) annual reports: downloads,
 * PDF page text, and the crime-type names the reports have spelled differently over the years.
 */
final class Ic3Reports {

  static final String REPORTS_BASE = "https://www.ic3.gov/AnnualReport/Reports/";

  /**
   * Pure spelling changes, published name to common name. Each pair carries the same figures in
   * the reports' own prior-year columns. Categories whose definition changed (for example
   * "Phishing" and "Phishing/Spoofing") are deliberately not mapped.
   */
  private static final Map<String, String> RENAMES = renames();

  private static final Logger LOGGER = LoggerFactory.getLogger(Ic3Reports.class);

  private static final int MAX_REFUSAL_RETRIES = 4;
  private static final long REFUSAL_PAUSE_MILLIS = 60000L;

  private Ic3Reports() {
  }

  /** Returns the data year of the request. */
  static int dataYear(RequestContext context) {
    String year = context.getDimensionValues().get("effective_year");
    if (year == null) {
      throw new IllegalStateException("IC3: the request has no effective_year dimension");
    }
    return Integer.parseInt(year);
  }

  /** The common name of a published crime type. */
  static String crimeType(String published) {
    String renamed = RENAMES.get(published);
    return renamed != null ? renamed : published;
  }

  /**
   * Fetches a page or report. ic3.gov refuses requests with 403 or 429 for a short while after
   * a long run of them (the state pages are several hundred), so those two are retried after
   * a pause; every other status, and a refusal that outlasts the retries, fails the fetch.
   */
  static byte[] download(String url) throws IOException {
    HttpURLConnection conn = open(url);
    int status = conn.getResponseCode();
    for (int retry = 1; (status == 403 || status == 429) && retry <= MAX_REFUSAL_RETRIES; retry++) {
      LOGGER.warn("HTTP {} from {}: retry {} of {} in {} s", status, url, retry,
          MAX_REFUSAL_RETRIES, retry * REFUSAL_PAUSE_MILLIS / 1000);
      try {
        Thread.sleep(retry * REFUSAL_PAUSE_MILLIS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted waiting to retry " + url, e);
      }
      conn = open(url);
      status = conn.getResponseCode();
    }
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (InputStream in = conn.getInputStream()) {
      byte[] buffer = new byte[65536];
      int length;
      while ((length = in.read(buffer)) > 0) {
        bytes.write(buffer, 0, length);
      }
    }
    return bytes.toByteArray();
  }

  private static HttpURLConnection open(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    return conn;
  }

  /** Downloads a report PDF; the site answers some unknown paths with an HTML page and 200. */
  static byte[] downloadPdf(String url) throws IOException {
    byte[] bytes = download(url);
    if (bytes.length < 5
        || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
      throw new IOException("Not a PDF: " + url);
    }
    return bytes;
  }

  /** The text of each page, in page order, laid out by position. */
  static List<String> pageTexts(byte[] pdf) throws IOException {
    try (PDDocument document = PDDocument.load(pdf, "", null, null,
        MemoryUsageSetting.setupMainMemoryOnly())) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      List<String> pages = new ArrayList<String>();
      for (int page = 1; page <= document.getNumberOfPages(); page++) {
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        pages.add(stripper.getText(document));
      }
      return pages;
    }
  }

  private static Map<String, String> renames() {
    Map<String, String> m = new HashMap<String, String>();
    m.put("BEC", "Business Email Compromise");
    m.put("BEC/EAC", "Business Email Compromise");
    m.put("Confidence Fraud/Romance", "Confidence/Romance");
    m.put("Corporate Data Breach", "Data Breach");
    m.put("Credit Card Fraud", "Credit Card/Check Fraud");
    m.put("Malware/Scareware/Virus", "Malware");
    m.put("Non-payment/Non-Delivery", "Non-Payment/Non-Delivery");
    m.put("Phishing/Vishing/Smishing/Pharming", "Phishing");
    m.put("Real Estate/Rental", "Real Estate");
    m.put("Re-shipping", "Re-Shipping");
    m.put("Tech/Customer Support", "Tech Support");
    return Collections.unmodifiableMap(m);
  }
}
