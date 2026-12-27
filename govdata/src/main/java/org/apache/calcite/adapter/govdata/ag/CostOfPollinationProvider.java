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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code ag.cost_of_pollination}: the NASS Cost of Pollination report, one row
 * per estimation region, crop and year.
 *
 * <p>NASS publishes the report once a year as a PDF, a text file and a ZIP of CSV tables at the
 * agricultural library archive (ESMIS). Each release holds two data years (the new year and the
 * one before it), and a later release can re-estimate a year an earlier one already carried, so
 * the release with the latest date that holds the requested year supplies its rows. The report
 * was suspended after the 2017 data year and resumed with the 2022 data year (the January 2023
 * release holds 2017 and 2022), so 2018 to 2021 have no data and return no rows. A year after
 * the suspension that no release holds fails the load, except the current year before its
 * December release.
 */
public class CostOfPollinationProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CostOfPollinationProvider.class);

  /** First data year NASS did not publish. */
  static final int SUSPENDED_FROM = 2018;

  /** First data year published again. */
  static final int RESUMED = 2022;

  /** Estimation regions as defined in the report's "Estimation Regions" section. */
  private static final Map<String, String> REGION_STATES = new LinkedHashMap<String, String>();

  static {
    REGION_STATES.put("1", "Connecticut, Illinois, Indiana, Iowa, Kansas, Massachusetts, Maine, "
        + "Michigan, Nebraska, New Hampshire, New Jersey, New York, Ohio, Pennsylvania, "
        + "Rhode Island, Vermont, Wisconsin");
    REGION_STATES.put("2", "Alabama, Delaware, Georgia, Kentucky, Maryland, North Carolina, "
        + "South Carolina, Tennessee, Virginia, West Virginia");
    REGION_STATES.put("3", "Arkansas, Florida, Louisiana, Missouri, Mississippi, New Mexico, "
        + "Oklahoma, Texas");
    REGION_STATES.put("4", "Colorado, Minnesota, Montana, Nevada, North Dakota, South Dakota, "
        + "Utah, Wyoming");
    REGION_STATES.put("5", "Alaska, Idaho, Oregon, Washington");
    REGION_STATES.put("6 & 7", "Arizona, California, Hawaii");
  }

  private static final String LISTING_URL = "https://esmis.nal.usda.gov/publication/cost-pollination";

  /** Releases the archive lists per page. */
  private static final int PAGE_SIZE = 10;

  private static final Pattern ROW_DATE = Pattern.compile(
      "views-field-release-date\"><time datetime=\"([0-9]{4}-[0-9]{2}-[0-9]{2})T");
  private static final Pattern ZIP_LINK = Pattern.compile("href=\"(/[^\"]+\\.zip)\"");
  private static final Pattern TABLE_TITLE =
      Pattern.compile("Total Value of Pollination .{1,4} Region ([0-9]( & [0-9])?): ([0-9]{4})");
  private static final Pattern RELEASED =
      Pattern.compile("Released ([A-Za-z]+) ([0-9]{1,2}), ([0-9]{4}),");
  private static final Pattern FOOTNOTE = Pattern.compile("\\s+[0-9]/$");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException("Cost of Pollination: no year dimension value");
    }
    final int year = Integer.parseInt(yearValue);
    if (year >= SUSPENDED_FROM && year < RESUMED) {
      LOGGER.info("Cost of Pollination: NASS published no report for data year {}", year);
      return new ArrayList<Map<String, Object>>().iterator();
    }
    List<Release> releases = releases(config.getSource().getUrl());
    for (final Release release : releases) {
      List<Map<String, Object>> rows;
      try (InputStream in = rawCache.openStream(release.zipUrl,
          () -> CompleteBody.of(WasdeReleaseIndex.open(release.zipUrl)))) {
        rows = parse(in, year, release.zipUrl);
      }
      if (!rows.isEmpty()) {
        LOGGER.info("Cost of Pollination: {} rows for {} from the {} release", rows.size(), year,
            release.date);
        return rows.iterator();
      }
    }
    if (year == LocalDate.now().getYear()) {
      LOGGER.info("Cost of Pollination: no release holds {} yet", year);
      return new ArrayList<Map<String, Object>>().iterator();
    }
    throw new IOException("Cost of Pollination: no release holds data year " + year);
  }

  /** One archive release with a ZIP of CSV tables. */
  static final class Release {
    final LocalDate date;
    final String zipUrl;

    Release(LocalDate date, String zipUrl) {
      this.date = date;
      this.zipUrl = zipUrl;
    }
  }

  /**
   * Releases that have a ZIP, newest first. Page 0 is requested without a page parameter. A page
   * past the last one is not empty: the archive serves a one-row "latest release" table there, so
   * paging stops at the first page shorter than a full page.
   */
  private static List<Release> releases(String listingUrl) throws IOException {
    List<Release> all = new ArrayList<Release>();
    for (int page = 0;; page++) {
      String url = page == 0 ? listingUrl : listingUrl + "?page=" + page;
      String html = read(url);
      List<Release> onPage = parseListing(html);
      if (onPage == null) {
        break;
      }
      all.addAll(onPage);
      if (rowCount(html) < PAGE_SIZE) {
        break;
      }
    }
    if (all.isEmpty()) {
      throw new IOException("Cost of Pollination: no releases listed at " + listingUrl);
    }
    return all;
  }

  /** Release rows in the first table of a listing page. */
  static int rowCount(String html) throws IOException {
    String[] rows = firstTableRows(html);
    return rows == null ? 0 : rows.length - 1;
  }

  private static String[] firstTableRows(String html) throws IOException {
    int start = html.indexOf("<tbody");
    if (start < 0) {
      return null;
    }
    int end = html.indexOf("</tbody>", start);
    if (end < 0) {
      throw new IOException("Cost of Pollination: unterminated release table");
    }
    String[] rows = html.substring(start, end).split("<tr");
    return rows.length < 2 ? null : rows;
  }

  /** Releases of one listing page that have a ZIP; null when the page has no release rows. */
  static List<Release> parseListing(String html) throws IOException {
    String[] rows = firstTableRows(html);
    if (rows == null) {
      return null;
    }
    List<Release> releases = new ArrayList<Release>();
    for (int i = 1; i < rows.length; i++) {
      Matcher date = ROW_DATE.matcher(rows[i]);
      if (!date.find()) {
        throw new IOException("Cost of Pollination: release row without a release date");
      }
      Matcher zip = ZIP_LINK.matcher(rows[i]);
      if (zip.find()) {
        releases.add(new Release(LocalDate.parse(date.group(1)),
            WasdeReleaseIndex.HOST + zip.group(1)));
      }
    }
    return releases;
  }

  private static String read(String url) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    try (InputStream in = CompleteBody.of(WasdeReleaseIndex.open(url))) {
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
    }
    return new String(buf.toByteArray(), StandardCharsets.UTF_8);
  }

  /** Rows of {@code year} in one release's ZIP; empty when the release does not hold the year. */
  static List<Map<String, Object>> parse(InputStream zip, int year, String source)
      throws IOException {
    String csv = null;
    try (ZipInputStream zis = new ZipInputStream(zip)) {
      for (ZipEntry entry = zis.getNextEntry(); entry != null; entry = zis.getNextEntry()) {
        if (entry.getName().endsWith("_all_tables.csv")) {
          ByteArrayOutputStream buf = new ByteArrayOutputStream();
          byte[] chunk = new byte[8192];
          int n;
          while ((n = zis.read(chunk)) != -1) {
            buf.write(chunk, 0, n);
          }
          // The export is Windows-1252 (an en dash in the table titles).
          csv = new String(buf.toByteArray(), "windows-1252");
          break;
        }
      }
    }
    if (csv == null) {
      throw new IOException("Cost of Pollination: no *_all_tables.csv in " + source);
    }
    return parseCsv(csv, year, source);
  }

  static List<Map<String, Object>> parseCsv(String csv, int year, String source)
      throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String releaseDate = null;
    String region = null;
    boolean wanted = false;
    String group = null;
    for (String line : csv.split("\r?\n")) {
      if (line.isEmpty()) {
        continue;
      }
      List<String> f = fields(line);
      if (f.size() < 3) {
        continue;
      }
      String kind = f.get(1);
      if ("t".equals(kind)) {
        Matcher released = RELEASED.matcher(f.get(2));
        if (releaseDate == null && released.find()) {
          releaseDate = LocalDate.of(Integer.parseInt(released.group(3)),
              month(released.group(1)), Integer.parseInt(released.group(2))).toString();
        }
        Matcher title = TABLE_TITLE.matcher(f.get(2));
        if (title.find()) {
          region = title.group(1);
          wanted = Integer.parseInt(title.group(3)) == year;
          group = null;
          if (!REGION_STATES.containsKey(region)) {
            throw new IOException("Cost of Pollination: unknown region '" + region + "' in "
                + source);
          }
        }
      } else if ("d".equals(kind) && wanted) {
        if (f.size() != 8) {
          throw new IOException("Cost of Pollination: data row with " + f.size() + " fields in "
              + source + ": " + line);
        }
        String raw = f.get(2);
        String name = FOOTNOTE.matcher(raw.trim()).replaceFirst("").trim();
        if (name.isEmpty()) {
          group = null;
          continue;
        }
        boolean indented = raw.startsWith(" ");
        boolean blank = true;
        for (int i = 3; i < 8; i++) {
          blank &= f.get(i).isEmpty();
        }
        if (!indented && blank) {
          group = normalize(name);
          continue;
        }
        if (releaseDate == null) {
          throw new IOException("Cost of Pollination: no release date before data in " + source);
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("year", year);
        row.put("release_date", releaseDate);
        row.put("region", region);
        row.put("region_states", REGION_STATES.get(region));
        row.put("crop_group", indented ? group : null);
        row.put("crop", normalize(name));
        row.put("paid_pollinated_acres", number(f.get(3), source));
        row.put("price_per_acre", number(f.get(4), source));
        row.put("colonies_used", number(f.get(5), source));
        row.put("price_per_colony", number(f.get(6), source));
        row.put("total_value_1000_usd", number(f.get(7), source));
        rows.add(row);
      }
    }
    return rows;
  }

  /** Spellings that changed between releases, folded to one label per series. */
  private static String normalize(String name) {
    String n = name.trim();
    if ("Apples".equals(n)) {
      return "Apple";
    }
    if ("Honey dew".equals(n)) {
      return "Honeydew";
    }
    if ("Tree Fruit".equals(n)) {
      return "Tree fruit";
    }
    if ("Other crops".equals(n)) {
      return "Other Crops";
    }
    return n;
  }

  private static Double number(String value, String source) throws IOException {
    if (value.isEmpty()) {
      return null;
    }
    try {
      return Double.valueOf(value);
    } catch (NumberFormatException e) {
      throw new IOException("Cost of Pollination: unrecognised value '" + value + "' in "
          + source, e);
    }
  }

  private static int month(String name) throws IOException {
    for (Month m : Month.values()) {
      if (m.getDisplayName(TextStyle.FULL, Locale.US).equalsIgnoreCase(name)) {
        return m.getValue();
      }
    }
    throw new IOException("Cost of Pollination: unrecognised month '" + name + "'");
  }

  /** Splits one export line: comma separated, double-quoted text with "" as an escaped quote. */
  static List<String> fields(String line) {
    List<String> out = new ArrayList<String>();
    StringBuilder cur = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (quoted) {
        if (c == '"') {
          if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
            cur.append('"');
            i++;
          } else {
            quoted = false;
          }
        } else {
          cur.append(c);
        }
      } else if (c == '"') {
        quoted = true;
      } else if (c == ',') {
        out.add(cur.toString());
        cur.setLength(0);
      } else {
        cur.append(c);
      }
    }
    out.add(cur.toString());
    return out;
  }
}
