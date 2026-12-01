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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.apache.poi.openxml4j.exceptions.OpenXML4JException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.usermodel.XSSFComment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.ParserConfigurationException;

/**
 * Reads the U.S. Treasury Federal Insurance Office "Supporting Underlying Metrics" workbook
 * (homeowners insurance metrics by ZIP Code and year, 2018-2022) into
 * {@code homeowners_insurance_zip} rows.
 *
 * <p>The data sheet has one header row and one row per (ZIP Code, year). Columns are bound by
 * header text, so a changed layout fails the fetch. ZIP Codes are stored as numbers and are
 * left-padded to five digits. Fully blank trailing rows are formatting only and yield nothing;
 * a row that is partly filled fails the fetch.
 *
 * <p>Texas insurers did not report renewals or cancellations to the data call (Treasury report,
 * January 2025), and the workbook carries zeros in those three columns for every Texas ZIP Code.
 * They are emitted as null. A non-zero value there means the source changed and fails the fetch.
 */
public class FioHomeownersInsuranceZipProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FioHomeownersInsuranceZipProvider.class);

  static final String SHEET_NAME = "Supporting Underlying Metrics";

  private static final String ZIP_HEADER = "ZIP Code";

  /** Workbook header text to output column, for the whole-number columns. */
  private static final String[][] INTEGER_COLUMNS = {
      {"Year", "data_year"},
      {"Policy Decile Grouping", "policy_count_decile"},
  };

  /** Workbook header text to output column, for the metric columns. */
  private static final String[][] METRIC_COLUMNS = {
      {"Claim Frequency", "claim_frequency"},
      {"Claim Severity", "claim_severity_usd"},
      {"Loss Ratio", "paid_loss_ratio"},
      {"Premiums Per Policy", "premium_per_policy_usd"},
      {"Nonrenewal Rate", "nonrenewal_rate"},
      {"Nonpayment Cancellation Rate", "nonpayment_cancellation_rate"},
      {"Other than Nonpayment Cancellation Rate", "other_cancellation_rate"},
  };

  /** Columns the Texas insurers did not report; the workbook holds zeros for them. */
  private static final String[] TEXAS_UNREPORTED_COLUMNS = {
      "nonrenewal_rate", "nonpayment_cancellation_rate", "other_cancellation_rate",
  };

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource() == null ? null : config.getSource().getUrl();
    if (url == null || url.isEmpty()) {
      throw new IOException("fio homeowners insurance: source.url is required");
    }
    File tmp = StagingDirectory.newTempFile("fio-hoi-", ".xlsx");
    try {
      // justification: local temp artifact; the POI SAX reader needs a seekable File
      try (InputStream in = rawCache.openStream(url, () -> download(url));
           // justification: local temp artifact, deleted in the finally below
           FileOutputStream out = new FileOutputStream(tmp)) {
        byte[] chunk = new byte[1 << 16];
        int n;
        while ((n = in.read(chunk)) != -1) {
          out.write(chunk, 0, n);
        }
      }
      List<Map<String, Object>> rows = parse(tmp);
      LOGGER.info("FioHomeownersInsuranceZipProvider: {} rows from {}", rows.size(), url);
      return rows.iterator();
    } finally {
      if (!tmp.delete()) {
        tmp.deleteOnExit();
      }
    }
  }

  /** Downloads to a staging file so only a complete workbook is ever committed to the cache. */
  private static InputStream download(String url) throws IOException {
    final File staging = StagingDirectory.newTempFile("fio-hoi-dl-", ".xlsx");
    boolean ok = false;
    try {
      ZipDownloadUtils.downloadToFile(url, Collections.<String, String>emptyMap(), staging);
      // justification: local staging download handed to the raw cache, deleted on close
      InputStream in = new FileInputStream(staging) {
        @Override public void close() throws IOException {
          super.close();
          if (staging.exists() && !staging.delete()) {
            staging.deleteOnExit();
          }
        }
      };
      ok = true;
      return in;
    } finally {
      if (!ok && staging.exists() && !staging.delete()) {
        staging.deleteOnExit();
      }
    }
  }

  /** Streams the data sheet (SAX; the sheet is about 65 MB uncompressed). */
  static List<Map<String, Object>> parse(File xlsx) throws IOException {
    // Sheet XML compresses below POI's default zip-bomb inflate ratio; trusted Treasury file.
    ZipSecureFile.setMinInflateRatio(0.0);
    RowHandler handler = new RowHandler();
    try (OPCPackage pkg = OPCPackage.open(xlsx, PackageAccess.READ)) {
      XSSFReader reader = new XSSFReader(pkg);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
      boolean found = false;
      while (sheets.hasNext()) {
        try (InputStream sheet = sheets.next()) {
          if (!SHEET_NAME.equals(sheets.getSheetName())) {
            continue;
          }
          found = true;
          XMLReader parser = XMLHelper.newXMLReader();
          parser.setContentHandler(
              new XSSFSheetXMLHandler(reader.getStylesTable(), null, strings, handler,
                  new RawNumberFormatter(), false));
          parser.parse(new InputSource(sheet));
        }
      }
      if (!found) {
        throw new IOException("fio homeowners insurance: sheet '" + SHEET_NAME + "' not found");
      }
    } catch (OpenXML4JException | SAXException | ParserConfigurationException e) {
      throw new IOException("fio homeowners insurance: failed to read workbook", e);
    }
    if (handler.rows.isEmpty()) {
      throw new IOException("fio homeowners insurance: workbook parsed to zero rows");
    }
    return handler.rows;
  }

  /** USPS ZIP Code ranges assigned to Texas: 733xx, 750xx-799xx and 885xx. */
  static boolean isTexasZip(int zip) {
    int prefix = zip / 100;
    return prefix == 733 || prefix == 885 || prefix >= 750 && prefix <= 799;
  }

  /** Returns numeric cells at full precision instead of the workbook's display format. */
  private static final class RawNumberFormatter extends DataFormatter {
    @Override public String formatRawCellContents(double value, int formatIndex,
        String formatString) {
      return String.valueOf(value);
    }

    @Override public String formatRawCellContents(double value, int formatIndex,
        String formatString, boolean use1904Windowing) {
      return String.valueOf(value);
    }
  }

  /** Binds columns from the header row, then maps each data row. */
  private static final class RowHandler implements XSSFSheetXMLHandler.SheetContentsHandler {
    final List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    private final Map<Integer, String> current = new HashMap<Integer, String>();
    private final Map<String, Integer> header = new HashMap<String, Integer>();

    @Override public void startRow(int rowNum) {
      current.clear();
    }

    @Override public void cell(String cellReference, String formattedValue, XSSFComment comment) {
      if (formattedValue != null && !formattedValue.trim().isEmpty()) {
        current.put((int) new CellReference(cellReference).getCol(), formattedValue.trim());
      }
    }

    @Override public void endRow(int rowNum) {
      if (current.isEmpty()) {
        return;
      }
      if (header.isEmpty()) {
        bindHeader();
        return;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("type", "homeowners_insurance_zip");
      int zip = whole(ZIP_HEADER, rowNum);
      if (zip <= 0 || zip > 99999) {
        throw new IllegalStateException("fio homeowners insurance: row " + (rowNum + 1)
            + " ZIP Code out of range: " + zip);
      }
      row.put("zip", String.format(java.util.Locale.ROOT, "%05d", zip));
      for (String[] c : INTEGER_COLUMNS) {
        row.put(c[1], whole(c[0], rowNum));
      }
      for (String[] c : METRIC_COLUMNS) {
        row.put(c[1], number(c[0], rowNum));
      }
      if (isTexasZip(zip)) {
        for (String column : TEXAS_UNREPORTED_COLUMNS) {
          if ((Double) row.get(column) != 0d) {
            throw new IllegalStateException("fio homeowners insurance: row " + (rowNum + 1)
                + " Texas ZIP Code " + zip + " carries a value for " + column
                + ", which the source documents as not reported for Texas");
          }
          row.put(column, null);
        }
      }
      rows.add(row);
    }

    private void bindHeader() {
      for (Map.Entry<Integer, String> e : current.entrySet()) {
        header.put(e.getValue(), e.getKey());
      }
      List<String> expected = new ArrayList<String>();
      expected.add(ZIP_HEADER);
      for (String[] c : INTEGER_COLUMNS) {
        expected.add(c[0]);
      }
      for (String[] c : METRIC_COLUMNS) {
        expected.add(c[0]);
      }
      for (String name : expected) {
        if (!header.containsKey(name)) {
          throw new IllegalStateException("fio homeowners insurance: header lacks column '"
              + name + "' (found " + header.keySet() + ")");
        }
      }
    }

    private double number(String name, int rowNum) {
      String v = current.get(header.get(name));
      if (v == null) {
        throw new IllegalStateException("fio homeowners insurance: row " + (rowNum + 1)
            + " has no value for '" + name + "'");
      }
      return Double.parseDouble(v);
    }

    private int whole(String name, int rowNum) {
      double d = number(name, rowNum);
      if (d != Math.rint(d)) {
        throw new IllegalStateException("fio homeowners insurance: row " + (rowNum + 1)
            + " column '" + name + "' is not a whole number: " + d);
      }
      return (int) d;
    }
  }
}
