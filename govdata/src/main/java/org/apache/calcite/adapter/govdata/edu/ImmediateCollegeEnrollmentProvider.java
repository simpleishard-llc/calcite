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
import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code immediate_college_enrollment}: the national share of recent high school
 * completers enrolled in college the following October (Current Population Survey), by sex, from
 * NCES Digest of Education Statistics table 302.10.
 *
 * <p>Each Digest edition republishes the whole series, so the newest edition that exists is read.
 * {@code source.url} carries an {@code {edition}} placeholder for the two-digit edition year.
 * The order of the female and male column blocks differs between editions, so it is read from the
 * sheet's header.
 */
public class ImmediateCollegeEnrollmentProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(ImmediateCollegeEnrollmentProvider.class);

  /** Editions older than the current calendar year that are tried before giving up. */
  private static final int EDITIONS_BACK = 3;

  private static final Pattern YEAR = Pattern.compile("^(19|20)\\d{2}");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String template = config.getSource() != null ? config.getSource().getUrl() : null;
    if (template == null || !template.contains("{edition}")) {
      throw new IOException("college-enrollment: source.url needs an {edition} placeholder");
    }
    int current = PipelineClock.currentYear();
    for (int year = current; year >= current - EDITIONS_BACK; year--) {
      final String url = template.replace("{edition}",
          String.format(Locale.ROOT, "%02d", year % 100));
      try (InputStream workbook = rawCache.openStream(url, () -> {
            File download = StagingDirectory.newTempFile("digest-302-10-", ".xlsx");
            ZipDownloadUtils.downloadToFile(url, null, download);
            // storage-provider-guard: local staging file for the download, not warehouse storage
            return Files.newInputStream(download.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
          })) {
        List<Map<String, Object>> rows = parse(workbook, year);
        LOGGER.info("college-enrollment: {} rows from Digest {}", rows.size(), year);
        return rows.iterator();
      } catch (FileNotFoundException e) {
        LOGGER.info("college-enrollment: Digest {} has no table 302.10 yet", year);
      }
    }
    throw new IOException("college-enrollment: no Digest table 302.10 from "
        + (current - EDITIONS_BACK) + " to " + current + " at " + template);
  }

  static List<Map<String, Object>> parse(InputStream xlsx, int edition) throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook(xlsx)) {
      Sheet sheet = workbook.getSheetAt(0);
      DataFormatter formatter = new DataFormatter(Locale.ROOT);
      // Percent columns start at H: three blocks of six columns (total, 2-year, 4-year, each an
      // estimate and a standard error). The block's group is named in the header row above them,
      // and completer counts (B, D, F) are in the same group order.
      String[] groups = groupsOf(sheet, formatter);
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      for (Row row : sheet) {
        Matcher year = YEAR.matcher(text(row, 0, formatter));
        if (!year.find()) {
          continue;
        }
        for (int g = 0; g < groups.length; g++) {
          int first = 7 + 6 * g;
          Map<String, Object> out = new LinkedHashMap<String, Object>();
          out.put("year", Integer.valueOf(year.group()));
          out.put("sex", groups[g]);
          out.put("recent_completers_thousands", number(row, 1 + 2 * g, formatter));
          out.put("college_enrollment_rate", number(row, first, formatter));
          out.put("college_enrollment_rate_se", number(row, first + 1, formatter));
          out.put("two_year_rate", number(row, first + 2, formatter));
          out.put("two_year_rate_se", number(row, first + 3, formatter));
          out.put("four_year_rate", number(row, first + 4, formatter));
          out.put("four_year_rate_se", number(row, first + 5, formatter));
          out.put("digest_edition", Integer.valueOf(edition));
          rows.add(out);
        }
      }
      if (rows.isEmpty()) {
        throw new IOException("college-enrollment: no year rows in table 302.10");
      }
      return rows;
    }
  }

  /** Finds the header row naming the three percent blocks and returns their sexes in order. */
  private static String[] groupsOf(Sheet sheet, DataFormatter formatter) throws IOException {
    for (Row row : sheet) {
      String first = group(text(row, 7, formatter));
      String second = group(text(row, 13, formatter));
      String third = group(text(row, 19, formatter));
      if ("total".equals(first) && second != null && third != null && !second.equals(third)
          && !"total".equals(second) && !"total".equals(third)) {
        return new String[] {first, second, third};
      }
    }
    throw new IOException("college-enrollment: table 302.10 header has no Total/Female/Male blocks");
  }

  private static String group(String label) {
    String name = label.toLowerCase(Locale.ROOT);
    if (name.startsWith("total")) {
      return "total";
    }
    if (name.startsWith("female")) {
      return "female";
    }
    return name.startsWith("male") ? "male" : null;
  }

  private static String text(Row row, int column, DataFormatter formatter) {
    Cell cell = row.getCell(column);
    return cell == null ? "" : formatter.formatCellValue(cell).trim();
  }

  /** A cell's value; null for the Digest's not-available and not-applicable marks. */
  private static Double number(Row row, int column, DataFormatter formatter) throws IOException {
    Cell cell = row.getCell(column);
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return Double.valueOf(cell.getNumericCellValue());
    }
    String raw = text(row, column, formatter);
    String value = raw.replaceAll("[(),!]", "").trim();
    if (value.isEmpty() || value.startsWith("---") || value.startsWith("†")
        || value.startsWith("‡") || value.startsWith("—")) {
      return null;
    }
    try {
      return Double.valueOf(value);
    } catch (NumberFormatException e) {
      throw new IOException("college-enrollment: unreadable cell '" + raw + "' in row "
          + (row.getRowNum() + 1), e);
    }
  }
}
