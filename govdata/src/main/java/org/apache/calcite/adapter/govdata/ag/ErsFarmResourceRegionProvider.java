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
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code ag.ers_farm_resource_regions}: the USDA Economic Research Service
 * county-to-Farm-Resource-Region crosswalk ({@code reglink.xls}, "Aggregating counties to ERS
 * resource regions"), one row per county with its region code and name.
 *
 * <p>The workbook is Excel, read through the pipeline's {@link RawCache}; HttpSource cannot carry
 * binary content, hence a provider. Parsing is strict: the header row and the region key (column
 * H, rows 4 to 12, "1=Heartland") must have the published shape, every county row a numeric FIPS
 * code and a region code present in the key, and no FIPS code may repeat, else the fetch fails.
 */
public class ErsFarmResourceRegionProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(ErsFarmResourceRegionProvider.class);

  static final String URL = "https://www.ers.usda.gov/sites/default/files/images/reglink.xls";
  private static final int MAX_ATTEMPTS = 3;
  private static final long RESUME_BACKOFF_MS = 5_000L;
  private static final int REGION_COUNT = 9;
  private static final int FIRST_ROW = 3;
  private static final int KEY_COL = 6;
  private static final Pattern KEY = Pattern.compile("(\\d)=(.+)");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    byte[] bytes = read(rawCache, URL);
    List<Map<String, Object>> rows = parse(new ByteArrayInputStream(bytes));
    LOGGER.info("ERS farm resource regions: {} county rows from {}", Integer.valueOf(rows.size()),
        URL);
    return rows.iterator();
  }

  private static byte[] read(RawCache rawCache, String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try (InputStream in = rawCache.openStream(url,
          () -> ResumableHttpStream.open("ERS farm resource regions", null, url,
              RESUME_BACKOFF_MS));
           ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buf = new byte[1 << 16];
        int n;
        while ((n = in.read(buf)) != -1) {
          out.write(buf, 0, n);
        }
        return out.toByteArray();
      } catch (IOException e) {
        last = e;
        LOGGER.warn("ERS farm resource regions: attempt {}/{} failed for {}: {}",
            Integer.valueOf(attempt), Integer.valueOf(MAX_ATTEMPTS), url, e.getMessage());
      }
    }
    throw last;
  }

  /** Parses the reglink workbook into one row per county. */
  static List<Map<String, Object>> parse(InputStream in) throws IOException {
    DataFormatter fmt = new DataFormatter();
    try (Workbook wb = WorkbookFactory.create(in)) {
      Sheet sheet = wb.getSheetAt(0);
      Row header = sheet.getRow(2);
      if (!text(fmt, header, 0).equalsIgnoreCase("fips")
          || !text(fmt, header, 1).equalsIgnoreCase("ERS resource region")) {
        throw new IOException("ERS farm resource regions: header row is '" + text(fmt, header, 0)
            + "' / '" + text(fmt, header, 1) + "', expected 'Fips' / 'ERS resource region'");
      }
      Map<String, String> names = new LinkedHashMap<String, String>();
      for (int r = FIRST_ROW; r < FIRST_ROW + REGION_COUNT; r++) {
        String cell = text(fmt, sheet.getRow(r), KEY_COL);
        Matcher m = KEY.matcher(cell);
        if (!m.matches()) {
          throw new IOException("ERS farm resource regions: region key row " + (r + 1) + " is '"
              + cell + "', expected '<digit>=<name>'");
        }
        names.put(m.group(1), m.group(2).trim());
      }
      if (names.size() != REGION_COUNT || names.containsKey("0")) {
        throw new IOException("ERS farm resource regions: region key has " + names.size()
            + " distinct codes, expected 1 to 9");
      }
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      Set<String> seen = new HashSet<String>();
      for (int r = FIRST_ROW; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        String fips = text(fmt, row, 0);
        if (fips.isEmpty()) {
          throw new IOException("ERS farm resource regions row " + (r + 1) + ": empty FIPS");
        }
        if (fips.length() > 5 || !fips.chars().allMatch(Character::isDigit)) {
          throw new IOException("ERS farm resource regions row " + (r + 1) + ": FIPS '" + fips
              + "' is not up to 5 digits");
        }
        StringBuilder sb = new StringBuilder(fips);
        while (sb.length() < 5) {
          sb.insert(0, '0');
        }
        String county = sb.toString();
        String code = text(fmt, row, 1);
        String name = names.get(code);
        if (name == null) {
          throw new IOException("ERS farm resource regions row " + (r + 1) + ": region code '"
              + code + "' is not in the region key");
        }
        if (!seen.add(county)) {
          throw new IOException("ERS farm resource regions row " + (r + 1) + ": county " + county
              + " appears twice");
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("county_fips", county);
        m.put("state_fips", county.substring(0, 2));
        m.put("region_code", Integer.valueOf(code));
        m.put("region_name", name);
        rows.add(m);
      }
      if (rows.isEmpty()) {
        throw new IOException("ERS farm resource regions: no data rows");
      }
      return rows;
    }
  }

  private static String text(DataFormatter fmt, Row row, int col) {
    if (row == null) {
      return "";
    }
    Cell cell = row.getCell(col);
    return cell == null ? "" : fmt.formatCellValue(cell).trim();
  }
}
