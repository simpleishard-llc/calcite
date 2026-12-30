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
package org.apache.calcite.adapter.govdata.research;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Parses the NIH Office of Budget "History of Congressional Appropriations" PDFs (one wide table
 * per decade: fiscal year by institute/center) into tall {@code nih_appropriations_by_institute}
 * rows. officeofbudget.od.nih.gov serves the PDFs only to a browser (Cloudflare challenge), so
 * they are fetched through a headed browser session.
 *
 * <p>Each PDF's first page holds two blocks, each introduced by a {@code YEAR} header line of
 * institute codes (a trailing footnote marker such as {@code NCIi} or {@code NCATS2} is stripped);
 * the data lines that follow start with the fiscal year and carry one value per header code.
 * Values are dollars in thousands; {@code ..} marks a centre that did not exist that year and
 * yields no row. Footnote references ({@code 10/}) are dropped. Anything else that does not fit
 * fails the run; there is no partial result.
 */
public class NihAppropriationsByInstituteTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(NihAppropriationsByInstituteTransformer.class);

  /** The PDFs read, newest layout last. Each covers ten fiscal years. */
  static final List<String> PDF_PATHS = Arrays.asList(
      "/pdfs/FY21/Approp%20History%20by%20IC%20FY%202000%20-%20FY%202009%20(V).pdf",
      "/pdfs/FY21/Approp%20History%20by%20IC%20FY%202010%20-%20FY%202019%20(V).pdf");

  private static final String ORIGIN = "https://officeofbudget.od.nih.gov";

  /** Institute codes as printed in the PDFs, longest first so a prefix match is unambiguous. */
  static final List<String> CODES = Arrays.asList(
      "NCCAM", "NCCIH", "NCATS", "NIAAA", "NIAID", "NIAMS", "NICHD", "NIDCD", "NIDCR", "NIDDK",
      "NIEHS", "NIGMS", "NIMHD", "NINDS", "NHGRI", "NHLBI", "NIBIB", "NIDA", "NINR", "NCRR",
      "NIMH", "TOTAL", "B&F", "NCI", "NEI", "NIA", "FIC", "NLM", "OD");

  private static final Pattern YEAR_LINE = Pattern.compile("^(19|20)\\d\\d\\s.*");
  private static final Pattern AMOUNT = Pattern.compile("^\\$?\\d{1,3}(,\\d{3})*$");
  private static final Pattern FOOTNOTE_SUFFIX = Pattern.compile("^[ivx0-9]*$");

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "nih_appropriations_by_institute is a StreamingResponseTransformer; "
            + "call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String path : PDF_PATHS) {
      String url = ORIGIN + path;
      // The Office of Budget site refuses a second PDF download within one browser session
      // (HTTP 403 observed 2026-12-28), so each PDF gets its own headed browser session.
      HeadedPageSession.closeCurrent();
      HeadedPageSession session = HeadedPageSession.get(context);
      try {
        byte[] bytes = session.fetchBytes(url);
        if (bytes == null) {
          throw new IllegalStateException(
              "NIH appropriations: " + url + " is listed on the Office of Budget page but missing");
        }
        rows.addAll(parseText(pdfText(bytes), url));
      } catch (IOException e) {
        throw new RuntimeException("NIH appropriations: cannot read " + url + ": "
            + e.getMessage(), e);
      }
    }
    LOGGER.debug("nih_appropriations_by_institute: {} rows from {} PDFs", rows.size(),
        PDF_PATHS.size());
    return rows.iterator();
  }

  static String pdfText(byte[] bytes) throws IOException {
    try (PDDocument doc = PDDocument.load(bytes)) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      return stripper.getText(doc);
    }
  }

  /** The institute code at the start of a header token, or null if the token is not one. */
  static String code(String token) {
    for (String c : CODES) {
      if (token.startsWith(c) && FOOTNOTE_SUFFIX.matcher(token.substring(c.length())).matches()) {
        return c;
      }
    }
    return null;
  }

  static List<Map<String, Object>> parseText(String text, String source) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    List<String> header = null;
    for (String raw : text.split("\\r?\\n")) {
      String line = raw.trim();
      if (line.startsWith("YEAR ")) {
        header = headerCodes(line);
        continue;
      }
      if (header == null || !YEAR_LINE.matcher(line).matches()) {
        header = null;
        continue;
      }
      String[] tokens = line.split("\\s+");
      int year = Integer.parseInt(tokens[0]);
      List<String> values = new ArrayList<String>();
      for (int i = 1; i < tokens.length; i++) {
        if (!tokens[i].contains("/")) {
          values.add(tokens[i]);
        }
      }
      if (values.size() != header.size()) {
        throw new IllegalStateException("NIH appropriations: " + source + " FY" + year + " has "
            + values.size() + " values for " + header.size() + " columns: " + line);
      }
      for (int i = 0; i < values.size(); i++) {
        String v = values.get(i);
        if ("..".equals(v)) {
          continue;
        }
        if (!AMOUNT.matcher(v).matches()) {
          throw new IllegalStateException("NIH appropriations: " + source + " FY" + year
              + " column " + header.get(i) + " holds unparseable value '" + v + "'");
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("fiscal_year", year);
        row.put("institute", header.get(i));
        row.put("appropriation_thousands_usd", Long.parseLong(v.replace("$", "").replace(",", "")));
        rows.add(row);
      }
    }
    if (rows.isEmpty()) {
      throw new IllegalStateException("NIH appropriations: no appropriation rows found in "
          + source + "; the PDF layout changed");
    }
    return rows;
  }

  /** The codes of a {@code YEAR ...} header line, or null when it is some other table's header. */
  private static List<String> headerCodes(String line) {
    List<String> codes = new ArrayList<String>();
    String[] tokens = line.substring("YEAR ".length()).trim().split("\\s+");
    for (String t : tokens) {
      String c = code(t);
      if (c == null) {
        return null;
      }
      codes.add(c);
    }
    return codes;
  }
}
