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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.apache.poi.openxml4j.exceptions.OpenXML4JException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * DataProvider for {@code econ.childcare_prices}: the DOL Women's Bureau National Database of
 * Childcare Prices (NDCP), one xlsx with a row per county and study year.
 *
 * <p>Each source row carries full-time weekly prices as one column per (provider type,
 * percentile, child age group). This provider turns them into one output row per (county, year,
 * provider_type, age_group) that has at least one price; the county demographic columns of the
 * workbook are not read.
 *
 * <p>The sheet inflates to several hundred MB of XML, so it is pull-parsed (StAX) and rows are
 * produced as the iterator is consumed.
 */
public class ChildcarePricesProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ChildcarePricesProvider.class);

  /** Age groups DOL aggregates from the age bands: output name, source column suffix. */
  private static final String[][] AGGREGATE_GROUPS = {
      {"infant", "INFANT", "Infant"},
      {"toddler", "TODDLER", "Toddler"},
      {"preschool", "PRESCHOOL", "Preschool"}
  };

  /** Age groups carrying their own imputation flags: output name, level, source suffix. */
  private static final String[][] SOURCE_GROUPS = {
      {"school_age", "summary", "SA"},
      {"months_0_5", "band", "Bto5"},
      {"months_6_11", "band", "6to11"},
      {"months_12_17", "band", "12to17"},
      {"months_18_23", "band", "18to23"},
      {"months_24_29", "band", "24to29"},
      {"months_30_35", "band", "30to35"},
      {"months_36_41", "band", "36to41"},
      {"months_42_47", "band", "42to47"},
      {"months_48_53", "band", "48to53"},
      {"months_54_to_school_age", "band", "54toSA"}
  };

  /** Provider type: output name, median column prefix, 75th percentile column prefix. */
  private static final String[][] PROVIDERS = {
      {"center", "MC", "_75C"},
      {"family", "MFCC", "_75FCC"}
  };

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    final String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null || url.isEmpty()) {
      throw new IOException("NDCP: source.url (the NDCP xlsx) is required");
    }
    final Map<String, String> headers = config.getSource().getHeaders();
    File workbook = StagingDirectory.newTempFile("ndcp-", ".xlsx");
    workbook.deleteOnExit();
    try (InputStream cached = rawCache.openStream(url, () -> {
          File download = StagingDirectory.newTempFile("ndcp-dl-", ".xlsx");
          ZipDownloadUtils.downloadToFile(url, headers, download);
          // storage-provider-guard: local staging file for the download, not warehouse storage
          return Files.newInputStream(download.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
        })) {
      // storage-provider-guard: POI needs a local file for random access to the zip
      Files.copy(cached, workbook.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
    return open(workbook);
  }

  /** Opens {@code workbook} for streaming; the file is deleted once the rows are exhausted. */
  static Iterator<Map<String, Object>> open(File workbook) throws IOException {
    try {
      OPCPackage pkg = OPCPackage.open(workbook, PackageAccess.READ);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      Iterator<InputStream> sheets = new XSSFReader(pkg).getSheetsData();
      if (!sheets.hasNext()) {
        throw new IOException("NDCP: workbook has no sheet: " + workbook);
      }
      InputStream sheet = sheets.next();
      XMLInputFactory factory = XMLInputFactory.newInstance();
      factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
      factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
      return new RowIterator(workbook, pkg, sheet, factory.createXMLStreamReader(sheet), strings);
    } catch (OpenXML4JException | SAXException | XMLStreamException e) {
      throw new IOException("NDCP: cannot read workbook " + workbook, e);
    }
  }

  /** Turns one source row (column name to cell text, empty cells absent) into output rows. */
  static List<Map<String, Object>> toRows(Map<String, String> cells) {
    String fips = cells.get("COUNTY_FIPS_CODE");
    String year = cells.get("STUDYYEAR");
    if (fips == null || year == null) {
      throw new IllegalStateException("NDCP: row without COUNTY_FIPS_CODE/STUDYYEAR: " + cells);
    }
    String countyFips = String.format(Locale.ROOT, "%05d", Integer.parseInt(fips));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String[] provider : PROVIDERS) {
      for (String[] group : AGGREGATE_GROUPS) {
        String median = provider[1] + group[1];
        String p75 = provider[2] + group[1];
        Map<String, Object> row = priceRow(cells, countyFips, year, provider[0], group[0],
            "summary", median, p75);
        if (row != null) {
          row.put("median_aggregation_code",
              integer(cells.get(provider[1] + group[2] + "_flag")));
          row.put("p75_aggregation_code", integer(cells.get(provider[2] + group[2] + "_flag")));
          row.put("median_imputation_code", null);
          row.put("p75_imputation_code", null);
          rows.add(row);
        }
      }
      for (String[] group : SOURCE_GROUPS) {
        String median = provider[1] + group[2];
        String p75 = provider[2] + group[2];
        Map<String, Object> row = priceRow(cells, countyFips, year, provider[0], group[0],
            group[1], median, p75);
        if (row != null) {
          row.put("median_aggregation_code", null);
          row.put("p75_aggregation_code", null);
          row.put("median_imputation_code", cells.get("i" + median));
          row.put("p75_imputation_code", cells.get("i" + p75));
          rows.add(row);
        }
      }
    }
    return rows;
  }

  /** Returns the shared columns of one output row, or null when neither price is published. */
  private static Map<String, Object> priceRow(Map<String, String> cells, String countyFips,
      String year, String providerType, String ageGroup, String level, String medianColumn,
      String p75Column) {
    Double median = decimal(cells.get(medianColumn));
    Double p75 = decimal(cells.get(p75Column));
    if (median == null && p75 == null) {
      return null;
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", Integer.valueOf(year));
    row.put("county_fips", countyFips);
    row.put("state_fips", countyFips.substring(0, 2));
    row.put("state_abbr", cells.get("STATE_ABBREVIATION"));
    row.put("state_name", cells.get("STATE_NAME"));
    row.put("county_name", cells.get("COUNTY_NAME"));
    row.put("provider_type", providerType);
    row.put("age_group", ageGroup);
    row.put("age_group_level", level);
    row.put("median_weekly_price", median);
    row.put("p75_weekly_price", p75);
    return row;
  }

  private static Double decimal(String text) {
    return text == null ? null : Double.valueOf(text);
  }

  private static Integer integer(String text) {
    return text == null ? null : Integer.valueOf(text);
  }

  /** Every source column the output rows are built from. */
  static List<String> requiredColumns() {
    List<String> columns = new ArrayList<String>();
    Collections.addAll(columns, "COUNTY_FIPS_CODE", "STUDYYEAR", "STATE_ABBREVIATION",
        "STATE_NAME", "COUNTY_NAME");
    for (String[] provider : PROVIDERS) {
      for (String[] group : AGGREGATE_GROUPS) {
        Collections.addAll(columns, provider[1] + group[1], provider[2] + group[1],
            provider[1] + group[2] + "_flag", provider[2] + group[2] + "_flag");
      }
      for (String[] group : SOURCE_GROUPS) {
        String median = provider[1] + group[2];
        String p75 = provider[2] + group[2];
        Collections.addAll(columns, median, p75, "i" + median, "i" + p75);
      }
    }
    return columns;
  }

  /** Pull-parses the sheet one source row at a time. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final File workbook;
    private final OPCPackage pkg;
    private final InputStream sheet;
    private final XMLStreamReader xml;
    private final ReadOnlySharedStringsTable strings;
    private final Map<Integer, String> header;
    private final Deque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private int sourceRows;
    private int outputRows;
    private boolean done;

    RowIterator(File workbook, OPCPackage pkg, InputStream sheet, XMLStreamReader xml,
        ReadOnlySharedStringsTable strings) throws XMLStreamException, IOException {
      this.workbook = workbook;
      this.pkg = pkg;
      this.sheet = sheet;
      this.xml = xml;
      this.strings = strings;
      this.header = readRow();
      if (header == null) {
        throw new IOException("NDCP: sheet has no header row: " + workbook);
      }
      List<String> missing = new ArrayList<String>(requiredColumns());
      missing.removeAll(header.values());
      if (!missing.isEmpty()) {
        throw new IOException("NDCP: expected columns not in the workbook header: " + missing);
      }
    }

    /** Next sheet row as (column index to cell text), or null at the end of the sheet. */
    private Map<Integer, String> readRow() throws XMLStreamException {
      Map<Integer, String> row = null;
      int column = -1;
      boolean shared = false;
      while (xml.hasNext()) {
        int event = xml.next();
        if (event == XMLStreamConstants.START_ELEMENT) {
          String name = xml.getLocalName();
          if ("row".equals(name)) {
            row = new HashMap<Integer, String>();
          } else if ("c".equals(name)) {
            column = columnIndex(xml.getAttributeValue(null, "r"));
            shared = "s".equals(xml.getAttributeValue(null, "t"));
          } else if ("v".equals(name) && row != null) {
            String value = xml.getElementText();
            if (shared) {
              value = strings.getItemAt(Integer.parseInt(value)).getString();
            }
            if (!value.isEmpty()) {
              row.put(Integer.valueOf(column), value);
            }
          }
        } else if (event == XMLStreamConstants.END_ELEMENT && "row".equals(xml.getLocalName())) {
          return row;
        }
      }
      return null;
    }

    private static int columnIndex(String cellReference) {
      int index = 0;
      for (int i = 0; i < cellReference.length(); i++) {
        char c = cellReference.charAt(i);
        if (c < 'A' || c > 'Z') {
          break;
        }
        index = index * 26 + (c - 'A' + 1);
      }
      return index - 1;
    }

    private void advance() {
      try {
        while (pending.isEmpty() && !done) {
          Map<Integer, String> row = readRow();
          if (row == null) {
            close();
            return;
          }
          if (row.isEmpty()) {
            continue;
          }
          Map<String, String> cells = new HashMap<String, String>();
          for (Map.Entry<Integer, String> cell : row.entrySet()) {
            cells.put(header.get(cell.getKey()), cell.getValue());
          }
          sourceRows++;
          List<Map<String, Object>> rows = toRows(cells);
          outputRows += rows.size();
          pending.addAll(rows);
        }
      } catch (XMLStreamException e) {
        throw new IllegalStateException("NDCP: sheet parse failed in " + workbook, e);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    private void close() throws XMLStreamException, IOException {
      done = true;
      xml.close();
      sheet.close();
      pkg.revert();
      // storage-provider-guard: removes the local temp copy of the workbook
      Files.delete(workbook.toPath());
      if (outputRows == 0) {
        throw new IOException("NDCP: no price rows in the workbook (" + sourceRows
            + " source rows)");
      }
      LOGGER.info("NDCP: {} county-year rows -> {} price rows", sourceRows, outputRows);
    }

    @Override public boolean hasNext() {
      advance();
      return !pending.isEmpty();
    }

    @Override public Map<String, Object> next() {
      advance();
      if (pending.isEmpty()) {
        throw new NoSuchElementException();
      }
      return pending.poll();
    }
  }
}
