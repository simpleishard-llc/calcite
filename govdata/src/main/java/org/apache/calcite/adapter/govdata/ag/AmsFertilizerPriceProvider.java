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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code ag.ams_il_fertilizer_prices}: USDA AMS "Illinois Production Cost
 * Report (Bi-weekly)", report 3195, formerly GX_GR210.
 *
 * <p>Releases come from two publications at USDA's agricultural library archive (ESMIS) — the
 * GX_GR210 text files and the AMS_3195 PDFs that followed them in March 2022 — and, for the
 * newest release, from AMS's fixed "current report" address. The archive's last release is
 * 2025-09-19; releases after it are reachable without an API key only while they are the
 * current one, so the table accumulates them run by run (it is partitioned by report date).
 */
public class AmsFertilizerPriceProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(AmsFertilizerPriceProvider.class);

  private static final String HOST = "https://esmis.nal.usda.gov";

  private static final String[] ARCHIVES = {
      HOST + "/publication/illinois-production-cost-report-bi-weekly",
      HOST + "/publication/illinois-production-cost-report-bi-weekly-gxgr210"
  };

  /** Files the archive lists but answers with its "Page not found" page. */
  private static final Set<String> DEAD_LINKS = new HashSet<String>(Arrays.asList(
      "/sites/default/release-files/rb68zg40v/0g356f248/b2775v227/AMS_3195.PDF",
      "/sites/default/release-files/rb68zg40v/xp68ng316/4j03fw70z/AMS_3195.PDF"));

  private static final Pattern FILE_LINK = Pattern.compile(
      "href=\"(/sites/default/release-files/[^\"]+/(?:GX_GR210\\.(?:TXT|txt)|AMS_3195\\.PDF))\"");

  private static final Pattern NUMERIC_DATE = Pattern.compile(
      "Report for\\s+(?:week ending\\s+)?([0-9]{1,2})/([0-9]{1,2})/([0-9]{4})");
  private static final Pattern NAMED_DATE = Pattern.compile(
      "Springfield.*?(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\.? "
          + "([0-9]{1,2}), ?([0-9]{4})");
  private static final String MONTH_NAMES = "JanFebMarAprMayJunJulAugSepOctNovDec";

  /** The column headings that open the fertilizer rows, one per report layout. */
  private static final Pattern HEADING = Pattern.compile(
      "^(?:Product\\b.*|.*Price Range Average.*)$");

  /** Price range (or single offer) followed by the average. */
  private static final Pattern PRICES = Pattern.compile(
      "([0-9][0-9,]*\\.[0-9]{2})(?:\\s*-\\s*([0-9][0-9,]*\\.[0-9]{2}))?"
          + "\\s+([0-9][0-9,]*\\.[0-9]{2})(?=\\s|$)");

  /**
   * The low end of a range that the September 2022 style of report prints on its own line, above
   * the line holding the product, the high end and the average.
   */
  private static final Pattern SPLIT_LOW = Pattern.compile(
      "^([0-9][0-9,]*\\.[0-9]{2})-(?:\\s*(?:UP|DN))?$");

  private static final Map<Pattern, String> PRODUCTS = new LinkedHashMap<Pattern, String>();

  static {
    product("Anhydrous", "Anhydrous ammonia");
    product("Urea", "Urea (46-0-0)");
    // The 2021-08-12 report prints the grade without the word.
    product("46-0-0", "Urea (46-0-0)");
    product("Liquid Nitrogen \\(?28", "Liquid nitrogen (28% N)");
    product("Liquid Nitrogen \\(?32", "Liquid nitrogen (32% N)");
    product("DAP", "DAP (18-46-0)");
    product("MAP", "MAP (monoammonium phosphate)");
    product("Potash", "Potash");
    product("ATS", "Ammonium thiosulfate");
  }

  private static void product(String prefix, String name) {
    PRODUCTS.put(Pattern.compile("^" + prefix, Pattern.CASE_INSENSITIVE), name);
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    Set<String> urls = new LinkedHashSet<String>();
    for (String archive : ARCHIVES) {
      urls.addAll(listing(archive));
    }
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    // The current report first: it is AMS's own copy, so it wins over an archived one.
    final String currentUrl = config.getSource().getUrl();
    add(rows, parse(text(read(CompleteBody.of(WasdeReleaseIndex.open(currentUrl))), currentUrl),
        currentUrl));
    for (final String url : urls) {
      byte[] body;
      try (InputStream in = rawCache.openStream(url,
          () -> CompleteBody.of(WasdeReleaseIndex.open(url)))) {
        body = read(in);
      }
      add(rows, parse(text(body, url), url));
    }
    LOGGER.info("AMS fertilizer: {} rows from {} archived releases and the current one",
        rows.size(), urls.size());
    return rows.values().iterator();
  }

  /** Every release file of one archive publication, newest first. */
  private static List<String> listing(String archive) throws IOException {
    List<String> urls = new ArrayList<String>();
    for (int page = 0;; page++) {
      String url = archive + "?page=" + page;
      String html = new String(read(CompleteBody.of(WasdeReleaseIndex.open(url))),
          StandardCharsets.UTF_8);
      int before = urls.size();
      Matcher link = FILE_LINK.matcher(html);
      while (link.find()) {
        if (!DEAD_LINKS.contains(link.group(1)) && !urls.contains(HOST + link.group(1))) {
          urls.add(HOST + link.group(1));
        }
      }
      if (urls.size() == before) {
        break;
      }
    }
    if (urls.isEmpty()) {
      throw new IOException("AMS fertilizer: no release files listed at " + archive);
    }
    return urls;
  }

  private static byte[] read(InputStream stream) throws IOException {
    try (InputStream in = stream) {
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
      return buf.toByteArray();
    }
  }

  private static String text(byte[] body, String url) throws IOException {
    if (!url.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
      return new String(body, StandardCharsets.UTF_8);
    }
    try (PDDocument document = PDDocument.load(body)) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      return stripper.getText(document);
    }
  }

  /** Keeps the first row seen for a report date and product. */
  private static void add(Map<String, Map<String, Object>> rows,
      List<Map<String, Object>> release) {
    for (Map<String, Object> row : release) {
      String key = row.get("report_date") + "|" + row.get("product");
      Map<String, Object> kept = rows.get(key);
      if (kept == null) {
        rows.put(key, row);
      } else if (!kept.equals(row)) {
        LOGGER.warn("AMS fertilizer: two archived releases disagree for {}: keeping {}, not {}",
            key, kept, row);
      }
    }
  }

  static List<Map<String, Object>> parse(String text, String source) throws IOException {
    // Some PDFs space their words with no-break spaces.
    String plain = text.replace('\u00a0', ' ');
    LocalDate date = reportDate(plain, source);
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    List<String> pending = new ArrayList<String>();
    boolean inTable = false;
    for (String raw : plain.split("\n")) {
      String line = raw.replace('\r', ' ').replaceAll("[\\u2010-\\u2015]", "-").trim();
      if (!inTable) {
        inTable = HEADING.matcher(line).matches();
        continue;
      }
      if (line.startsWith("Fuel") || line.startsWith("Farm Diesel")
          || line.startsWith("Source:") || line.startsWith("Explanatory")) {
        break;
      }
      Matcher prices = PRICES.matcher(line);
      if (!prices.find()) {
        pending.add(line);
        continue;
      }
      pending.add(line.substring(0, prices.start()));
      String product = productOf(pending);
      if (product == null) {
        throw new IOException("AMS fertilizer: no known product for '" + line + "' in " + source);
      }
      boolean delivered = false;
      for (String part : pending) {
        delivered |= part.contains("DELV");
      }
      double low = number(prices.group(1));
      double high = prices.group(2) == null ? low : number(prices.group(2));
      for (String part : pending) {
        Matcher split = SPLIT_LOW.matcher(part);
        if (split.find()) {
          low = number(split.group(1));
        }
      }
      double average = number(prices.group(3));
      if (low > high || average < low || average > high) {
        throw new IOException("AMS fertilizer: average outside its range: '" + line + "' in "
            + source);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", date.getYear());
      row.put("report_date", date.toString());
      row.put("product", product);
      row.put("price_low_usd_per_short_ton", low);
      row.put("price_high_usd_per_short_ton", high);
      row.put("price_avg_usd_per_short_ton", average);
      row.put("freight_basis", delivered ? "delivered" : "FOB");
      out.add(row);
      pending.clear();
    }
    if (out.isEmpty()) {
      throw new IOException("AMS fertilizer: no price rows in " + source);
    }
    return out;
  }

  /** The product named by the latest of these lines that starts with a product name. */
  private static String productOf(List<String> lines) {
    for (int i = lines.size() - 1; i >= 0; i--) {
      for (Map.Entry<Pattern, String> product : PRODUCTS.entrySet()) {
        if (product.getKey().matcher(lines.get(i)).find()) {
          return product.getValue();
        }
      }
    }
    return null;
  }

  private static double number(String value) {
    return Double.parseDouble(value.replace(",", ""));
  }

  private static LocalDate reportDate(String text, String source) throws IOException {
    Matcher numeric = NUMERIC_DATE.matcher(text);
    if (numeric.find()) {
      return LocalDate.of(Integer.parseInt(numeric.group(3)),
          Integer.parseInt(numeric.group(1)), Integer.parseInt(numeric.group(2)));
    }
    Matcher named = NAMED_DATE.matcher(text);
    if (named.find()) {
      return LocalDate.of(Integer.parseInt(named.group(3)),
          MONTH_NAMES.indexOf(named.group(1)) / 3 + 1, Integer.parseInt(named.group(2)));
    }
    throw new IOException("AMS fertilizer: no report date in " + source);
  }
}
