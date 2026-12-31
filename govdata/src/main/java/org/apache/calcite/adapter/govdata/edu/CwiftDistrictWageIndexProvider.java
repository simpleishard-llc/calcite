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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code district_wage_index}: the school-district file of the NCES Comparable
 * Wage Index for Teachers (CWIFT), one zip per index year.
 *
 * <p>Each zip holds a tab-delimited, ISO-8859-1 {@code ..._LEA<yyzz>.txt} file, where
 * {@code yyzz} is the school year of the district boundaries. NCES ended the index with 2022 and
 * calculated none for 2020, so the set of files is fixed. {@code source.url} is the newest zip;
 * the others sit beside it.
 */
public class CwiftDistrictWageIndexProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CwiftDistrictWageIndexProvider.class);

  /** Index years and their zip names; the 2017 file name has an extra underscore. */
  private static final int[] YEARS = {2015, 2016, 2017, 2018, 2019, 2021, 2022};
  private static final String[] ZIPS = {
      "EDGE_ACS_CWIFT2015.zip", "EDGE_ACS_CWIFT2016.zip", "EDGE_ACS_CWIFT_2017.zip",
      "EDGE_ACS_CWIFT2018.zip", "EDGE_ACS_CWIFT2019.zip", "EDGE_ACS_CWIFT2021.zip",
      "EDGE_ACS_CWIFT2022.zip"};

  private static final Pattern LEA_ENTRY = Pattern.compile("CWIFT\\d{4}_LEA(\\d{2})\\d{2}\\.txt$");
  private static final String HEADER = "LEAID\tLEA_NAME\tST_NAME\tLEA_CWIFTEST\tLEA_CWIFTSE";

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String newest = config.getSource() != null ? config.getSource().getUrl() : null;
    if (newest == null || !newest.endsWith("/" + ZIPS[ZIPS.length - 1])) {
      throw new IOException("district-wage-index: source.url must end with "
          + ZIPS[ZIPS.length - 1] + ", got " + newest);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < YEARS.length; i++) {
      final String url = URI.create(newest).resolve(ZIPS[i]).toString();
      try (InputStream zip = rawCache.openStream(url, () -> {
          File download = StagingDirectory.newTempFile("cwift-", ".zip");
          ZipDownloadUtils.downloadToFile(url, null, download);
          // storage-provider-guard: local staging file for the download, not warehouse storage
          return Files.newInputStream(download.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
        })) {
        rows.addAll(parseZip(zip, YEARS[i]));
      }
    }
    LOGGER.info("district-wage-index: {} rows from {} CWIFT files", rows.size(), YEARS.length);
    return rows.iterator();
  }

  static List<Map<String, Object>> parseZip(InputStream zip, int year) throws IOException {
    ZipInputStream entries = new ZipInputStream(zip);
    ZipEntry entry;
    while ((entry = entries.getNextEntry()) != null) {
      Matcher name = LEA_ENTRY.matcher(entry.getName());
      if (name.find()) {
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(entries, StandardCharsets.ISO_8859_1));
        return parse(reader, year, 2000 + Integer.parseInt(name.group(1)));
      }
    }
    throw new IOException("district-wage-index: no LEA file in the " + year + " zip");
  }

  static List<Map<String, Object>> parse(BufferedReader reader, int year, int boundaryYear)
      throws IOException {
    String header = reader.readLine();
    if (header == null || !HEADER.equals(header.trim())) {
      throw new IOException("district-wage-index " + year + ": unexpected header " + header);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    while ((line = reader.readLine()) != null) {
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] cells = line.split("\t", -1);
      if (cells.length != 5 || cells[0].length() != 7) {
        throw new IOException("district-wage-index " + year + ": unreadable row " + line);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("leaid", cells[0]);
      row.put("year", Integer.valueOf(year));
      row.put("lea_name", cells[1].trim());
      row.put("state_name", cells[2].trim());
      row.put("lea_boundary_year", Integer.valueOf(boundaryYear));
      row.put("cwift", Double.valueOf(cells[3].trim()));
      row.put("cwift_se", Double.valueOf(cells[4].trim()));
      row.put("type", "district_wage_index");
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("district-wage-index " + year + ": the LEA file has no rows");
    }
    return rows;
  }
}
