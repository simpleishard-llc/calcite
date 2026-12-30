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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.SharedStrings;
import org.apache.poi.xssf.usermodel.XSSFComment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.ContentHandler;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base for the Census Bureau 2020 surname and first-name frequency workbooks
 * ({@code Names2020_*.xlsx}). The configured source URL is the Census page that links the
 * workbooks; the transformer reads each link from the page and downloads the workbook itself,
 * because the response body is delivered as text.
 *
 * <p>Workbook layout: a title row, a blank row, the header on row 3, then one row per name
 * (name, rank, count, per-100,000, cumulative per-100,000, then the breakdown columns), and a
 * last {@code ALL OTHER NAMES} row that has no rank cell. The sheets are tens of megabytes of
 * XML, so they are read as a stream rather than loaded as a workbook. Cells are matched by their
 * cell reference, not by position in the row, so the missing rank cell does not shift the
 * remaining columns.
 */
public abstract class CensusNamesXlsxTransformer implements ResponseTransformer {

  protected static final Logger LOGGER = LoggerFactory.getLogger(CensusNamesXlsxTransformer.class);
  protected static final ObjectMapper MAPPER = new ObjectMapper();

  /** Census data year of these files. */
  protected static final int CENSUS_YEAR = 2020;

  /** The source's label for the aggregate of every name below the publication threshold. */
  protected static final String ALL_OTHER = "ALL OTHER NAMES";

  private static final int HEADER_ROW = 3;

  /** Regex over the page HTML for one workbook; the file name must end the href exactly. */
  protected static Pattern link(String fileName) {
    return Pattern.compile("href=\"((?:https:)?//www2\\.census\\.gov/[^\"]*/" + fileName + ")\"");
  }

  /** Builds the output rows from the workbooks fetched from the page. */
  protected abstract ArrayNode build(String pageUrl, String page) throws IOException;

  @Override public String transform(String response, RequestContext context) {
    String pageUrl = context.getUrl();
    try {
      ArrayNode rows = build(pageUrl, response);
      if (rows.size() == 0) {
        throw new IllegalStateException("no name rows parsed via " + pageUrl);
      }
      return rows.toString();
    } catch (IOException e) {
      throw new RuntimeException("Census names: failed to read workbook via " + pageUrl, e);
    }
  }

  /** One data row: the name and the numeric cells of its row, keyed by 0-based column. */
  protected static final class NameRow {
    final String name;
    final Double[] values;

    NameRow(String name, Double[] values) {
      this.name = name;
      this.values = values;
    }

    /** Whole-number cell; null when the cell is absent from the row. */
    Long whole(int col) {
      Double v = col < values.length ? values[col] : null;
      return v == null ? null : Math.round(v);
    }

    Double real(int col) {
      return col < values.length ? values[col] : null;
    }
  }

  /** Downloads the workbook linked on the page and returns its data rows in file order. */
  protected List<NameRow> readWorkbook(String page, Pattern linkPattern, int columns,
      String expectedHeaderStart) throws IOException {
    Matcher m = linkPattern.matcher(page);
    if (!m.find()) {
      throw new IOException("no workbook link matching " + linkPattern);
    }
    String url = m.group(1);
    if (url.startsWith("//")) {
      url = "https:" + url;
    }
    LOGGER.info("Census names workbook: {}", url);
    try (OPCPackage pkg = OPCPackage.open(new ByteArrayInputStream(download(url)))) {
      XSSFReader reader = new XSSFReader(pkg);
      SharedStrings strings = new ReadOnlySharedStringsTable(pkg);
      RowCollector collector = new RowCollector(columns, expectedHeaderStart, url);
      XMLReader parser = XMLHelper.newXMLReader();
      ContentHandler handler = new XSSFSheetXMLHandler(reader.getStylesTable(), null, strings,
          collector, new RawNumberFormatter(), false);
      parser.setContentHandler(handler);
      try (InputStream sheet = reader.getSheetsData().next()) {
        parser.parse(new InputSource(sheet));
      }
      return collector.rows;
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException("cannot read " + url, e);
    }
  }

  /** Hands numeric cells to the collector at full precision instead of the sheet's display format. */
  private static final class RawNumberFormatter extends DataFormatter {
    @Override public String formatRawCellContents(double value, int formatIndex,
        String formatString) {
      return java.math.BigDecimal.valueOf(value).toPlainString();
    }
  }

  /** Collects data rows from the sheet stream. */
  private static final class RowCollector implements XSSFSheetXMLHandler.SheetContentsHandler {
    final List<NameRow> rows = new ArrayList<>();
    private final int columns;
    private final String expectedHeaderStart;
    private final String url;
    private String name;
    private Double[] values;
    private int rowNum;
    private boolean headerSeen;

    RowCollector(int columns, String expectedHeaderStart, String url) {
      this.columns = columns;
      this.expectedHeaderStart = expectedHeaderStart;
      this.url = url;
    }

    @Override public void startRow(int rowNum) {
      this.rowNum = rowNum + 1;
      this.name = null;
      this.values = new Double[columns];
    }

    @Override public void cell(String cellReference, String formattedValue, XSSFComment comment) {
      if (cellReference == null || formattedValue == null || formattedValue.isEmpty()) {
        return;
      }
      int col = new CellReference(cellReference).getCol();
      if (rowNum == HEADER_ROW) {
        if (col == 0) {
          headerSeen = formattedValue.trim().toUpperCase().startsWith(expectedHeaderStart);
        }
        return;
      }
      if (rowNum < HEADER_ROW) {
        return;
      }
      if (col == 0) {
        name = formattedValue.trim();
      } else if (col < columns) {
        try {
          values[col] = Double.valueOf(formattedValue.trim().replace(",", ""));
        } catch (NumberFormatException e) {
          throw new IllegalStateException("unexpected cell " + cellReference + " = '"
              + formattedValue + "' in " + url, e);
        }
      } else {
        throw new IllegalStateException("unexpected column in cell " + cellReference + " of "
            + url + ": the workbook layout changed");
      }
    }

    @Override public void endRow(int rowNum) {
      if (this.rowNum < HEADER_ROW) {
        return;
      }
      if (this.rowNum == HEADER_ROW) {
        if (!headerSeen) {
          throw new IllegalStateException("row 3 of " + url + " does not start with '"
              + expectedHeaderStart + "': the workbook layout changed");
        }
        return;
      }
      if (name == null) {
        throw new IllegalStateException("row " + this.rowNum + " of " + url + " has no name");
      }
      rows.add(new NameRow(name, values));
    }
  }

  /**
   * Adds the shared columns of one entry. The {@code ALL OTHER NAMES} row has no rank and is not
   * a name: it is stored with {@code entry_type = all_other} and a NULL name.
   */
  protected static ObjectNode entry(String nameField, NameRow row) {
    ObjectNode node = MAPPER.createObjectNode();
    node.put("census_year", CENSUS_YEAR);
    boolean other = ALL_OTHER.equals(row.name);
    node.put("entry_type", other ? "all_other" : "name");
    if (other) {
      node.putNull(nameField);
    } else {
      node.put(nameField, row.name);
    }
    return node;
  }

  /** Writes a whole-number column; the source rank cell is absent only on the all-other row. */
  protected static void putWhole(ObjectNode node, String field, Long v) {
    if (v == null) {
      node.putNull(field);
    } else {
      node.put(field, v.longValue());
    }
  }

  protected static void putReal(ObjectNode node, String field, Double v) {
    if (v == null) {
      node.putNull(field);
    } else {
      node.put(field, v.doubleValue());
    }
  }

  private static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (InputStream in = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = in.read(buf)) > 0) {
        out.write(buf, 0, len);
      }
    }
    return out.toByteArray();
  }
}
