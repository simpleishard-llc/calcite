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
// storage-provider-guard:ignore-file — the export is a transient local temp artifact
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Streaming transformer for {@code econ.usitc_tariff_schedule} (USITC statutory Harmonized
 * Tariff Schedule rate lines).
 *
 * <p>The public HTS export ({@code hts.usitc.gov/reststop/exportList?format=JSON}) returns a
 * top-level JSON <em>array</em> of tariff-line objects for the current HTS revision — verified
 * live 2026-07-16, e.g.
 * <pre>{@code
 * {"htsno":"0101.30.00.00","indent":"1","description":"Asses","superior":null,
 *  "units":["No."],"general":"6.8%","special":"Free (A+,AU,...)","other":"15%","footnotes":[...]}
 * }</pre>
 * The full export is ~19k lines, so this class implements {@link StreamingResponseTransformer}:
 * {@code HttpSource} calls {@link #fetchAndTransform} directly, which downloads the export to a temp
 * file ({@link UsitcHtsDownload}) and streams one array element at a time — heap stays O(1) per row.
 *
 * <p>The export carries no {@code year} or {@code hs6} field. Each row is stamped with the edition
 * year of the release the export serves, read from the sibling {@code reststop/currentRelease}
 * document (title such as {@code "(2027)"} or {@code "Revision 24 (2026)"}), so the writer can
 * partition on {@code [type, year]}. The release is read before and after the download and the read
 * fails if it changed in between. {@code hs6} is derived as the first 6 digits of the HTS number.
 * {@code general_ave} (ad-valorem equivalent) and {@code effective_date} are not
 * present in the export and are left {@code null} rather than fabricated.
 *
 * <p>One row is emitted per HTS-8 code, from its rate line: the 8-digit line, or the single
 * 10-digit line (such as {@code 0101.30.00.00}) when the export lists no 8-digit line for the code.
 * The 10-digit statistical lines that follow an 8-digit line subdivide it for reporting; they
 * contribute only their units of quantity to the row. Shorter heading/chapter rows carry no tariff
 * line. An export that breaks this layout (a statistical line with a rate differing from its rate
 * line, a second line under a 10-digit rate line, or a code whose lines are not contiguous) fails
 * the read.
 */
public class UsitcHtsScheduleTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(UsitcHtsScheduleTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final JsonFactory JSON_FACTORY = MAPPER.getFactory();

  private static final Pattern EDITION_YEAR = Pattern.compile("\\((\\d{4})\\)");

  private static final String[] RATE_FIELDS = {"general", "special", "other"};

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String url = context.getUrl();
    if (url == null || url.isEmpty()) {
      throw new IllegalStateException("UsitcHtsScheduleTransformer: no URL in context");
    }
    String releaseUrl = URI.create(url).resolve("currentRelease").toString();
    String release = currentReleaseTitle(releaseUrl, context.getHeaders());
    Matcher edition = EDITION_YEAR.matcher(release);
    if (!edition.find()) {
      throw new IOException("usitc_tariff_schedule: no edition year in release title '" + release
          + "' from " + releaseUrl);
    }
    int revisionYear = Integer.parseInt(edition.group(1));
    LOGGER.info("usitc_tariff_schedule: streaming HTS release '{}' from {}", release, url);

    Path export = Files.createTempFile("hts-export-", ".json");
    boolean opened = false;
    try {
      UsitcHtsDownload.download(url, context.getHeaders(), export);
      String releaseAfter = currentReleaseTitle(releaseUrl, context.getHeaders());
      if (!release.equals(releaseAfter)) {
        throw new IOException("usitc_tariff_schedule: release changed from '" + release + "' to '"
            + releaseAfter + "' during the download");
      }
      JsonParser parser = JSON_FACTORY.createParser(Files.newInputStream(export));
      try {
        JsonToken first = parser.nextToken();
        if (first != JsonToken.START_ARRAY) {
          throw new IOException("usitc_tariff_schedule: expected top-level JSON array for " + url
              + " but got " + first);
        }
        HtsRowIterator rows = new HtsRowIterator(parser, export, url, revisionYear);
        opened = true;
        return rows;
      } finally {
        if (!opened) {
          parser.close();
        }
      }
    } finally {
      if (!opened) {
        // The row iterator may already have released it while reading its first row.
        Files.deleteIfExists(export);
      }
    }
  }

  private static String currentReleaseTitle(String releaseUrl, Map<String, String> headers)
      throws IOException {
    Path body = Files.createTempFile("hts-release-", ".json");
    try {
      UsitcHtsDownload.download(releaseUrl, headers, body);
      String title;
      try (InputStream in = Files.newInputStream(body)) {
        title = MAPPER.readTree(in).path("title").asText("");
      }
      if (title.isEmpty()) {
        throw new IOException("usitc_tariff_schedule: no release title from " + releaseUrl);
      }
      return title;
    } finally {
      Files.deleteIfExists(body);
    }
  }

  private static String toStr(Object v) {
    if (v == null) {
      return null;
    }
    String s = v.toString().trim();
    return s.isEmpty() ? null : s;
  }

  /** Digits-only form of an HTS number (e.g. {@code "0101.30.00.00" -> "0101300000"}). */
  private static String digits(String htsno) {
    if (htsno == null) {
      return null;
    }
    StringBuilder sb = new StringBuilder(htsno.length());
    for (int i = 0; i < htsno.length(); i++) {
      char c = htsno.charAt(i);
      if (c >= '0' && c <= '9') {
        sb.append(c);
      }
    }
    return sb.toString();
  }

  /** One HTS-8 tariff line being assembled from its rate line and statistical lines. */
  private static final class TariffLine {
    private final String hts8;
    private final int rateLineDigits;
    private final Map<String, Object> rateLine;
    private final Set<String> units = new LinkedHashSet<String>();

    TariffLine(String hts8, int rateLineDigits, Map<String, Object> rateLine) {
      this.hts8 = hts8;
      this.rateLineDigits = rateLineDigits;
      this.rateLine = rateLine;
      addUnits(rateLine.get("units"));
    }

    void addStatisticalLine(Map<String, Object> rec, int lineDigits) {
      if (rateLineDigits != 8 || lineDigits != 10) {
        throw new IllegalStateException("usitc_tariff_schedule: HTS " + rec.get("htsno")
            + " repeats code " + hts8 + " without being a statistical line of an 8-digit line");
      }
      for (String field : RATE_FIELDS) {
        String rate = toStr(rec.get(field));
        if (rate != null && !rate.equals(toStr(rateLine.get(field)))) {
          throw new IllegalStateException("usitc_tariff_schedule: statistical line "
              + rec.get("htsno") + " carries its own " + field + " rate '" + rate + "'");
        }
      }
      addUnits(rec.get("units"));
    }

    private void addUnits(Object v) {
      if (v == null) {
        return;
      }
      for (Object o : (List<?>) v) {
        String s = toStr(o);
        if (s != null) {
          units.add(s);
        }
      }
    }

    Map<String, Object> toRow(int revisionYear) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("hts8", hts8);
      row.put("hs6", hts8.substring(0, 6));
      row.put("description", toStr(rateLine.get("description")));
      row.put("unit_of_quantity", units.isEmpty() ? null : String.join(", ", units));
      row.put("general_rate", toStr(rateLine.get("general")));
      // AVE is not published in the export; leave null rather than fabricate (rule #6).
      row.put("general_ave", null);
      row.put("special_rate", toStr(rateLine.get("special")));
      row.put("column2_rate", toStr(rateLine.get("other")));
      // effective_date is not carried by the export — null, not fabricated.
      row.put("effective_date", null);
      row.put("year", revisionYear);
      return row;
    }
  }

  /** Lazy iterator over the HTS export array; yields one row per HTS-8 tariff line. */
  private static final class HtsRowIterator implements Iterator<Map<String, Object>> {
    private final JsonParser parser;
    private final Path export;
    private final String url;
    private final int revisionYear;
    private final Set<String> seenCodes = new HashSet<String>();
    private TariffLine open;
    private Map<String, Object> pending;
    private boolean closed;

    HtsRowIterator(JsonParser parser, Path export, String url, int revisionYear) {
      this.parser = parser;
      this.export = export;
      this.url = url;
      this.revisionYear = revisionYear;
      advance();
    }

    @SuppressWarnings("unchecked")
    private void advance() {
      if (closed) {
        pending = null;
        return;
      }
      try {
        JsonToken t;
        while ((t = parser.nextToken()) != null && t != JsonToken.END_ARRAY) {
          if (t != JsonToken.START_OBJECT) {
            continue;
          }
          TariffLine completed = accept(MAPPER.readValue(parser, Map.class));
          if (completed != null) {
            pending = completed.toRow(revisionYear);
            return;
          }
        }
        if (t == null) {
          throw new IOException("export ended before the closing bracket of the array");
        }
        // End of the array: the line still open is the last row.
        pending = open == null ? null : open.toRow(revisionYear);
        open = null;
        finish();
      } catch (IOException e) {
        finish();
        throw new RuntimeException("usitc_tariff_schedule: read failed for " + url, e);
      } catch (IllegalStateException e) {
        finish();
        throw e;
      }
    }

    /** Folds one export line in; returns the previous tariff line when this line starts a new one. */
    private TariffLine accept(Map<String, Object> rec) {
      String d = digits(toStr(rec.get("htsno")));
      if (d == null || d.length() < 8) {
        // Chapter/heading/subheading structural rows carry no 8-digit tariff line — skip.
        return null;
      }
      String hts8 = d.substring(0, 8);
      if (open != null && open.hts8.equals(hts8)) {
        open.addStatisticalLine(rec, d.length());
        return null;
      }
      if (!seenCodes.add(hts8)) {
        throw new IllegalStateException("usitc_tariff_schedule: lines of code " + hts8
            + " are not contiguous in the export");
      }
      TariffLine completed = open;
      open = new TariffLine(hts8, d.length(), rec);
      return completed;
    }

    private void finish() {
      if (closed) {
        return;
      }
      closed = true;
      try {
        parser.close();
        Files.deleteIfExists(export);
      } catch (IOException e) {
        throw new IllegalStateException("usitc_tariff_schedule: cannot release " + export, e);
      }
      LOGGER.debug("usitc_tariff_schedule: read {} tariff lines from {}", seenCodes.size(), url);
    }

    @Override public boolean hasNext() {
      return pending != null;
    }

    @Override public Map<String, Object> next() {
      if (pending == null) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = pending;
      advance();
      return row;
    }
  }
}
