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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackagePart;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.SAXParserFactory;

/**
 * EPA Inventory of U.S. Greenhouse Gas Emissions and Sinks by State: the "All State GHG
 * Inventory Data" zip linked from {@code epa.gov/ghgemissions/state-ghg-emissions-and-removals}.
 * The zip holds one workbook whose sheet "Data by Economic Sectors" has one row per
 * economic sector, source detail, state and gas, with one {@code Y<year>} column per year
 * (Tg CO2e, AR5 100-year GWPs). The sheet is about 44 MB of XML, so it is read with the SAX
 * event reader rather than loaded as a workbook, and wide year columns are unpivoted into
 * one JSON row per source line and year.
 *
 * <p>Zero cells are not emitted: EPA's README says a zero is an activity that is zero, not
 * occurring or not estimated, so a missing row means zero. Source lines that repeat the
 * same classification (the workbook has a few, e.g. a zero line plus a value line for one
 * PFC use) are summed, since each line is an additive component of that classification.
 * A missing zip link, workbook, sheet or column throws; there is no fallback.
 */
public class EpaStateGhgInventoryTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(EpaStateGhgInventoryTransformer.class);
  private static final String EPA_BASE = "https://www.epa.gov";
  private static final String ZIP_STEM = "allstateghgdata";
  private static final String SHEET_NAME = "Data by Economic Sectors";
  private static final Pattern RELEASE = Pattern.compile("allstateghgdata\\d+-(\\d{2})_(v\\d+)",
      Pattern.CASE_INSENSITIVE);
  private static final Pattern YEAR_COL = Pattern.compile("y(\\d{4})");

  /** Classification columns in the order they appear in the key. */
  private static final String[] DIMS = {
      "econ_sector", "econ_subsector", "sector", "subsector", "category",
      "sub_category_1", "sub_category_2", "sub_category_3", "sub_category_4", "sub_category_5",
      "carbon_pool", "fuel1", "fuel2", "geo_ref", "ghg", "ghg_category", "gwp"};

  @Override public String transform(String response, RequestContext context) {
    try {
      String url = findZipUrl(response);
      if (url == null) {
        throw new IllegalStateException("EPA state GHG inventory: no .zip link containing '"
            + ZIP_STEM + "' on " + context.getUrl());
      }
      Matcher rel = RELEASE.matcher(url);
      if (!rel.find()) {
        throw new IllegalStateException(
            "EPA state GHG inventory: cannot read the release version from " + url);
      }
      String version = rel.group(2).toLowerCase(Locale.ROOT);
      byte[] workbook = unzipWorkbook(downloadBytes(url));
      String json = parseSheet(workbook, version);
      LOGGER.info("EPA state GHG inventory: {} chars of rows from {}", json.length(), url);
      return json;
    } catch (IOException e) {
      throw new RuntimeException("EPA state GHG inventory: failed for " + context.getUrl(), e);
    }
  }

  private static String findZipUrl(String html) {
    if (html == null || html.isEmpty()) {
      return null;
    }
    Document doc = Jsoup.parse(html);
    for (Element link : doc.select("a[href]")) {
      String href = link.attr("href");
      String lower = href.toLowerCase(Locale.ROOT);
      if (lower.endsWith(".zip") && lower.contains(ZIP_STEM)) {
        return href.startsWith("http") ? href : EPA_BASE + href;
      }
    }
    return null;
  }

  private static byte[] downloadBytes(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(180000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream()) {
      return readAll(is);
    }
  }

  private static byte[] readAll(InputStream is) throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    int len;
    while ((len = is.read(buf)) > 0) {
      baos.write(buf, 0, len);
    }
    return baos.toByteArray();
  }

  private static byte[] unzipWorkbook(byte[] zip) throws IOException {
    try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry e;
      while ((e = zis.getNextEntry()) != null) {
        if (e.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
          return readAll(zis);
        }
      }
    }
    throw new IllegalStateException("EPA state GHG inventory: no .xlsx inside the zip");
  }

  private static String parseSheet(byte[] workbook, String version) throws IOException {
    try (OPCPackage pkg = OPCPackage.open(new ByteArrayInputStream(workbook))) {
      XSSFReader reader = new XSSFReader(pkg);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
      while (sheets.hasNext()) {
        try (InputStream sheet = sheets.next()) {
          if (!SHEET_NAME.equals(sheets.getSheetName())) {
            continue;
          }
          SheetHandler handler = new SheetHandler(strings);
          SAXParserFactory spf = SAXParserFactory.newInstance();
          spf.setNamespaceAware(true);
          XMLReader xml = spf.newSAXParser().getXMLReader();
          xml.setContentHandler(handler);
          xml.parse(new InputSource(sheet));
          return handler.toJson(version);
        }
      }
    } catch (org.apache.poi.openxml4j.exceptions.OpenXML4JException
        | javax.xml.parsers.ParserConfigurationException | SAXException e) {
      throw new IOException("EPA state GHG inventory: cannot read workbook", e);
    }
    throw new IllegalStateException(
        "EPA state GHG inventory: worksheet '" + SHEET_NAME + "' not found (renamed upstream?)");
  }

  /** SAX reader for one sheet: header row, then one classification line per row. */
  private static final class SheetHandler extends DefaultHandler {
    private final ReadOnlySharedStringsTable strings;
    private final Map<String, double[]> sums = new LinkedHashMap<>();
    private final Map<String, String[]> keys = new HashMap<>();
    private final Map<Integer, String> headers = new HashMap<>();
    private final Map<Integer, Integer> yearCols = new HashMap<>();
    private final Map<String, Integer> dimCols = new HashMap<>();
    private Map<Integer, String> rowCells = new HashMap<>();
    private int rowNum;
    private int col;
    private String cellType;
    private final StringBuilder text = new StringBuilder();
    private boolean inValue;
    private boolean inInline;

    SheetHandler(ReadOnlySharedStringsTable strings) {
      this.strings = strings;
    }

    @Override public void startElement(String uri, String local, String qName, Attributes a) {
      if ("row".equals(local)) {
        rowCells = new HashMap<>();
        rowNum = Integer.parseInt(a.getValue("r"));
      } else if ("c".equals(local)) {
        col = new CellReference(a.getValue("r")).getCol();
        cellType = a.getValue("t");
        text.setLength(0);
      } else if ("v".equals(local)) {
        inValue = true;
        text.setLength(0);
      } else if ("t".equals(local) && "inlineStr".equals(cellType)) {
        inInline = true;
      }
    }

    @Override public void characters(char[] ch, int start, int length) {
      if (inValue || inInline) {
        text.append(ch, start, length);
      }
    }

    @Override public void endElement(String uri, String local, String qName) {
      if ("v".equals(local) || ("t".equals(local) && inInline)) {
        String raw = text.toString();
        String value = "s".equals(cellType)
            ? strings.getItemAt(Integer.parseInt(raw)).getString() : raw;
        rowCells.put(col, value);
        inValue = false;
        inInline = false;
      } else if ("row".equals(local)) {
        if (rowNum == 1) {
          readHeader();
        } else {
          readRow();
        }
      }
    }

    private void readHeader() {
      for (Map.Entry<Integer, String> h : rowCells.entrySet()) {
        String name = h.getValue().trim().toLowerCase(Locale.ROOT);
        Matcher m = YEAR_COL.matcher(name);
        if (m.matches()) {
          yearCols.put(h.getKey(), Integer.parseInt(m.group(1)));
        } else {
          dimCols.put(name, h.getKey());
        }
      }
      for (String d : DIMS) {
        if (!dimCols.containsKey(d)) {
          throw new IllegalStateException("EPA state GHG inventory: column '" + d + "' not found");
        }
      }
      if (yearCols.isEmpty()) {
        throw new IllegalStateException("EPA state GHG inventory: no Y<year> columns");
      }
    }

    private void readRow() {
      if (rowCells.isEmpty()) {
        return;
      }
      String[] dims = new String[DIMS.length];
      StringBuilder key = new StringBuilder();
      for (int i = 0; i < DIMS.length; i++) {
        String v = rowCells.get(dimCols.get(DIMS[i]));
        dims[i] = v == null || v.trim().isEmpty() || "NULL".equals(v) ? null : v.trim();
        key.append(dims[i]).append('\u0001');
      }
      if (dims[13] == null || dims[14] == null || dims[16] == null) {
        throw new IllegalStateException("EPA state GHG inventory: row " + rowNum
            + " lacks geo_ref, ghg or gwp");
      }
      double[] acc = sums.get(key.toString());
      if (acc == null) {
        acc = new double[yearCols.size()];
        sums.put(key.toString(), acc);
        keys.put(key.toString(), dims);
      }
      int i = 0;
      for (Integer c : sortedYearCols()) {
        String raw = rowCells.get(c);
        if (raw != null && !raw.isEmpty()) {
          acc[i] += Double.parseDouble(raw);
        }
        i++;
      }
    }

    private List<Integer> sortedYearCols() {
      List<Integer> cols = new ArrayList<>(yearCols.keySet());
      cols.sort(null);
      return cols;
    }

    String toJson(String version) throws IOException {
      List<Integer> cols = sortedYearCols();
      int endYear = 0;
      for (Integer y : yearCols.values()) {
        endYear = Math.max(endYear, y);
      }
      StringWriter sw = new StringWriter(1 << 20);
      try (JsonGenerator g = new JsonFactory().createGenerator(sw)) {
        g.writeStartArray();
        for (Iterator<Map.Entry<String, double[]>> it = sums.entrySet().iterator();
            it.hasNext();) {
          Map.Entry<String, double[]> e = it.next();
          String[] d = keys.get(e.getKey());
          double[] vals = e.getValue();
          for (int i = 0; i < cols.size(); i++) {
            if (vals[i] == 0.0d) {
              continue;
            }
            g.writeStartObject();
            g.writeNumberField("year", yearCols.get(cols.get(i)));
            g.writeStringField("state", d[13]);
            writeOpt(g, "econ_sector", d[0]);
            writeOpt(g, "econ_subsector", d[1]);
            writeOpt(g, "sector", d[2]);
            writeOpt(g, "subsector", d[3]);
            writeOpt(g, "category", d[4]);
            StringBuilder sub = new StringBuilder();
            for (int s = 5; s <= 9; s++) {
              if (d[s] != null) {
                sub.append(sub.length() == 0 ? "" : " > ").append(d[s]);
              }
            }
            writeOpt(g, "sub_category", sub.length() == 0 ? null : sub.toString());
            writeOpt(g, "carbon_pool", d[10]);
            writeOpt(g, "fuel1", d[11]);
            writeOpt(g, "fuel2", d[12]);
            g.writeStringField("ghg", d[14]);
            writeOpt(g, "ghg_category", d[15]);
            g.writeNumberField("gwp", Double.parseDouble(d[16]));
            g.writeNumberField("emissions_mmt_co2e", vals[i]);
            g.writeNumberField("inventory_end_year", endYear);
            g.writeStringField("release_version", version);
            g.writeEndObject();
          }
          it.remove();
        }
        g.writeEndArray();
      }
      return sw.toString();
    }

    private static void writeOpt(JsonGenerator g, String name, String v) throws IOException {
      if (v != null) {
        g.writeStringField(name, v);
      }
    }
  }
}
