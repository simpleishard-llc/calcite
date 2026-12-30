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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code geo.county_cd_crosswalk}: the Census Bureau's county to congressional
 * district relationship files, one file per Congress, all stacked into one table.
 *
 * <p>Two published layouts are read. The 113th, 115th and 116th Congress files
 * ({@code geo/relfiles/cdsld13|16|18/natl/natl_cocd_delim.txt}) are comma delimited with a title
 * line, a {@code State,County,Congressional District} header and one row per county and district.
 * The 118th Congress file ({@code geo/docs/maps-data/data/rel2020/cd-sld/
 * tab20_cd11820_county20_natl.txt}) is pipe delimited with a header row naming each column and
 * adds the land and water area of the county that falls in the district. Every file is parsed
 * strictly: the title and header must match and every data row must carry 2-digit state, 3-digit
 * county and 2-digit district codes, else the fetch fails.
 *
 * <p>The 118th file also lists rows for the placeholder district {@code ZZ} ("Congressional
 * Districts not defined"): water areas with no land. They are not districts and are skipped.
 */
public class CountyCongressionalDistrictProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CountyCongressionalDistrictProvider.class);

  private static final String OLD_BASE = "https://www2.census.gov/geo/relfiles/";
  private static final String NEW_BASE =
      "https://www2.census.gov/geo/docs/maps-data/data/rel2020/cd-sld/";
  private static final int MAX_ATTEMPTS = 3;
  private static final long RESUME_BACKOFF_MS = 5_000L;

  /** Congress number and the file that carries its county to district relationship. */
  static final String[][] FILES = {
      {"113", OLD_BASE + "cdsld13/natl/natl_cocd_delim.txt"},
      {"115", OLD_BASE + "cdsld16/natl/natl_cocd_delim.txt"},
      {"116", OLD_BASE + "cdsld18/natl/natl_cocd_delim.txt"},
      {"118", NEW_BASE + "tab20_cd11820_county20_natl.txt"},
  };

  private static final String OLD_TITLE = "CONGRESSIONAL DISTRICTS BY COUNTY (NATIONAL)";
  private static final String OLD_HEADER = "State,County,Congressional District";
  private static final String[] NEW_HEADERS = {"GEOID_CD118_20", "GEOID_COUNTY_20",
      "AREALAND_PART", "AREAWATER_PART"};
  private static final Pattern DIGITS2 = Pattern.compile("\\d{2}");
  private static final Pattern DIGITS3 = Pattern.compile("\\d{3}");
  private static final Pattern DIGITS5 = Pattern.compile("\\d{5}");
  private static final Pattern DIGITS4 = Pattern.compile("\\d{4}");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String[] file : FILES) {
      String text = readThroughCache(rawCache, file[1]);
      int congress = Integer.parseInt(file[0]);
      List<Map<String, Object>> part = congress >= 118
          ? parseNew(text, congress) : parseOld(text, congress);
      LOGGER.info("County to congressional district, {}th Congress: {} rows from {}", file[0],
          Integer.valueOf(part.size()), file[1]);
      rows.addAll(part);
    }
    return rows.iterator();
  }

  private static String readThroughCache(RawCache rawCache, String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try (InputStream in = rawCache.openStream(url,
          () -> ResumableHttpStream.open("Census county to CD", null, url, RESUME_BACKOFF_MS));
           ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buf = new byte[1 << 16];
        int n;
        while ((n = in.read(buf)) != -1) {
          out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
      } catch (IOException e) {
        last = e;
        LOGGER.warn("County to CD: attempt {}/{} failed for {}: {}", Integer.valueOf(attempt),
            Integer.valueOf(MAX_ATTEMPTS), url, e.getMessage());
      }
    }
    throw last;
  }

  /** Parses a 113th/115th/116th Congress comma-delimited file. */
  static List<Map<String, Object>> parseOld(String text, int congress) throws IOException {
    BufferedReader r = new BufferedReader(new StringReader(stripBom(text)));
    String title = r.readLine();
    if (title == null || !title.trim().equals(OLD_TITLE)) {
      throw new IOException("County to CD " + congress + ": title is '" + title
          + "', expected '" + OLD_TITLE + "'");
    }
    String header = r.readLine();
    if (header == null || !header.trim().equals(OLD_HEADER)) {
      throw new IOException("County to CD " + congress + ": header is '" + header
          + "', expected '" + OLD_HEADER + "'");
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    int n = 2;
    while ((line = r.readLine()) != null) {
      n++;
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] f = line.trim().split(",", -1);
      if (f.length != 3) {
        throw new IOException("County to CD " + congress + " line " + n + ": expected 3 fields: "
            + line);
      }
      rows.add(row(congress, f[0], f[1], f[2], null, null, n));
    }
    if (rows.isEmpty()) {
      throw new IOException("County to CD " + congress + ": no data rows");
    }
    return rows;
  }

  /** Parses the 118th Congress pipe-delimited file. */
  static List<Map<String, Object>> parseNew(String text, int congress) throws IOException {
    BufferedReader r = new BufferedReader(new StringReader(stripBom(text)));
    String header = r.readLine();
    if (header == null) {
      throw new IOException("County to CD " + congress + ": empty file");
    }
    String[] names = header.trim().split("\\|", -1);
    int[] idx = new int[NEW_HEADERS.length];
    for (int i = 0; i < NEW_HEADERS.length; i++) {
      idx[i] = -1;
      for (int j = 0; j < names.length; j++) {
        if (names[j].equals(NEW_HEADERS[i])) {
          idx[i] = j;
        }
      }
      if (idx[i] < 0) {
        throw new IOException("County to CD " + congress + ": header lacks column "
            + NEW_HEADERS[i] + ": " + header);
      }
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    int n = 1;
    while ((line = r.readLine()) != null) {
      n++;
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] f = line.split("\\|", -1);
      if (f.length != names.length) {
        throw new IOException("County to CD " + congress + " line " + n + ": expected "
            + names.length + " fields, got " + f.length);
      }
      String cd = f[idx[0]];
      if (!DIGITS4.matcher(cd).matches()) {
        if (cd.endsWith("ZZ") && cd.length() == 4) {
          continue; // water-only placeholder, not a district
        }
        throw new IOException("County to CD " + congress + " line " + n + ": district '" + cd
            + "' is not 4 digits");
      }
      String county = f[idx[1]];
      if (!DIGITS5.matcher(county).matches()) {
        throw new IOException("County to CD " + congress + " line " + n + ": county '" + county
            + "' is not 5 digits");
      }
      rows.add(row(congress, county.substring(0, 2), county.substring(2), cd.substring(2),
          area(f[idx[2]], congress, n), area(f[idx[3]], congress, n), n));
      if (!cd.substring(0, 2).equals(county.substring(0, 2))) {
        throw new IOException("County to CD " + congress + " line " + n + ": district " + cd
            + " is in a different state than county " + county);
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("County to CD " + congress + ": no data rows");
    }
    return rows;
  }

  private static Map<String, Object> row(int congress, String state, String county,
      String district, Long land, Long water, int line) throws IOException {
    if (!DIGITS2.matcher(state).matches() || !DIGITS3.matcher(county).matches()
        || !DIGITS2.matcher(district).matches()) {
      throw new IOException("County to CD " + congress + " line " + line + ": codes '" + state
          + "," + county + "," + district + "' are not 2/3/2 digits");
    }
    Map<String, Object> m = new LinkedHashMap<String, Object>();
    m.put("congress", Integer.valueOf(congress));
    m.put("county_fips", state + county);
    m.put("state_fips", state);
    m.put("cd_fips", state + district);
    m.put("district", district);
    m.put("county_land_area_in_cd_sqm", land);
    m.put("county_water_area_in_cd_sqm", water);
    return m;
  }

  private static Long area(String v, int congress, int line) throws IOException {
    try {
      return Long.valueOf(v.trim());
    } catch (NumberFormatException e) {
      throw new IOException("County to CD " + congress + " line " + line + ": area '" + v
          + "' is not an integer");
    }
  }

  private static String stripBom(String s) {
    return s.startsWith("\uFEFF") ? s.substring(1) : s;
  }
}
