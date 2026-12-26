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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFComment;

import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GSA Federal Real Property Profile (FRPP) public data set — civilian-agency, asset-level
 * extract of the federal real property inventory (one row per building, structure or land
 * parcel). The ~155 MB workbook has about 307,000 rows, so it is streamed with POI's event model
 * into a JSON array and only the output string is held in memory.
 */
public class FrppRealPropertyTransformer extends EiaBulkXlsxTransformer
    implements ResponseTransformer {

  private static final JsonFactory JSON = new JsonFactory();
  private static final DateTimeFormatter US_DATE = DateTimeFormatter.ofPattern("M/d/yyyy");

  /** Source header to output column, with the output type. */
  private static final String[][] COLUMNS = {
      {"FiscalYear", "fiscal_year", "int"},
      {"Reporting Agency", "reporting_agency", "str"},
      {"Reporting Agency Code", "reporting_agency_code", "str"},
      {"Reporting Bureau", "reporting_bureau", "str"},
      {"Reporting Bureau Code", "reporting_bureau_code", "str"},
      {"Real Property Unique Identifier", "real_property_id", "str"},
      {"Using Agency", "using_agency", "str"},
      {"Using Agency Code", "using_agency_code", "str"},
      {"Using Bureau", "using_bureau", "str"},
      {"Using Bureau Code", "using_bureau_code", "str"},
      {"US/Foreign", "us_foreign", "str"},
      {"Country Name", "country_name", "str"},
      {"State Code", "state_fips", "str"},
      {"State Name", "state_name", "str"},
      {"County Code", "county_code", "str"},
      {"County Name", "county_name", "str"},
      {"City Name", "city_name", "str"},
      {"Zip Code", "zip_code", "str"},
      {"Core-based Statistical Area", "cbsa_name", "str"},
      {"Core-based Statistical Area Code", "cbsa_code", "str"},
      {"Street Address", "street_address", "str"},
      {"Installation Id", "installation_id", "str"},
      {"Installation Name", "installation_name", "str"},
      {"Latitude", "latitude", "dbl"},
      {"Longitude", "longitude", "dbl"},
      {"Legal Interest Indicator", "legal_interest", "str"},
      {"Real Property Type", "real_property_type", "str"},
      {"Real Property Use", "real_property_use", "str"},
      {"Utilization", "utilization", "str"},
      {"Asset Status", "asset_status", "str"},
      {"Historical Status", "historical_status", "str"},
      {"Acres", "acres", "dbl"},
      {"Year of Construction", "year_of_construction", "int"},
      {"Square Feet (Buildings)", "square_feet", "dbl"},
      {"Usable Office Square Feet", "usable_office_square_feet", "dbl"},
      {"Replacement Value", "replacement_value_usd", "dbl"},
      {"Repair Needs", "repair_needs_usd", "dbl"},
      {"Condition Index", "condition_index", "dbl"},
      {"Lease Annual Rent to Lessor", "lease_annual_rent_usd", "dbl"},
      {"Leased Annual Maintenance Costs", "lease_annual_maintenance_usd", "dbl"},
      {"Leased Annual Operations Costs", "lease_annual_operations_usd", "dbl"},
      {"Lease Authority", "lease_authority", "str"},
      {"Lease Start Date", "lease_start_date", "date"},
      {"Lease Occupancy Date", "lease_occupancy_date", "date"},
      {"Lease Expiration Date", "lease_expiration_date", "date"},
      {"Owned and Otherwise Managed Annual Operations Cost", "owned_annual_operations_usd",
          "dbl"},
      {"Owned and Otherwise Managed Annual Maintenance Cost", "owned_annual_maintenance_usd",
          "dbl"},
      {"Estimated Future Capital Expenditures", "estimated_future_capital_usd", "dbl"},
      {"Historical Capital Expenditures", "historical_capital_usd", "dbl"},
      {"Number of Federal Employees", "federal_employees", "int"},
      {"Number of Federal Contractors", "federal_contractors", "int"},
      {"Congressional District", "congressional_district", "str"},
      {"Outgrant Indicator", "outgrant_indicator", "str"},
      {"Is this a Public Building", "is_public_building", "str"},
      {"Excess Date", "excess_date", "date"},
      {"Disposition Date", "disposition_date", "date"},
      {"Disposition Method", "disposition_method", "str"},
      {"FOIA Exemption", "foia_exemption", "str"},
  };

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    File tmp = null;
    try {
      // justification: local scratch file for the streaming XLSX reader, deleted below
      tmp = File.createTempFile("frpp-", ".xlsx");
      download(url, tmp);
      return readSheet(tmp);
    } catch (Exception e) {
      throw new RuntimeException("FRPP public data set: failed to parse " + url, e);
    } finally {
      if (tmp != null) {
        try {
          // justification: local scratch file
          Files.deleteIfExists(tmp.toPath());
        } catch (IOException e) {
          LOGGER.warn("FRPP: could not delete scratch file {}: {}", tmp, e.getMessage());
        }
      }
    }
  }

  private void download(String url, File target) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    org.apache.calcite.adapter.file.etl.NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream()) {
      // justification: local scratch file for the streaming XLSX reader
      Files.copy(is, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  static String readSheet(File xlsx) throws Exception {
    ZipSecureFile.setMinInflateRatio(0.0);
    StringWriter sw = new StringWriter(1 << 20);
    try (OPCPackage pkg = OPCPackage.open(xlsx, PackageAccess.READ);
         JsonGenerator gen = JSON.createGenerator(sw)) {
      XSSFReader reader = new XSSFReader(pkg);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      StylesTable styles = reader.getStylesTable();
      XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
      if (!sheets.hasNext()) {
        throw new IOException("FRPP workbook has no sheets");
      }
      gen.writeStartArray();
      RowHandler handler = new RowHandler(gen);
      try (InputStream sheet = sheets.next()) {
        XMLReader parser = XMLHelper.newXMLReader();
        parser.setContentHandler(new XSSFSheetXMLHandler(styles, null, strings, handler,
            new DataFormatter(), false));
        parser.parse(new InputSource(sheet));
      }
      gen.writeEndArray();
      gen.flush();
      if (handler.rows == 0) {
        throw new IOException("FRPP workbook parsed to zero data rows");
      }
      LOGGER.debug("FRPP: emitted {} asset rows", handler.rows);
    }
    return sw.toString();
  }

  /** Parses a currency/number cell such as {@code $343,375.00} or {@code 16,750}. */
  static double parseNumber(String v) {
    return Double.parseDouble(v.replace("$", "").replace(",", "").trim());
  }

  private static final class RowHandler implements XSSFSheetXMLHandler.SheetContentsHandler {
    private final JsonGenerator gen;
    private List<String> current;
    private int[] srcIndex;
    private boolean headerSeen;
    private Integer fiscalYear;
    int rows;

    RowHandler(JsonGenerator gen) {
      this.gen = gen;
    }

    @Override public void startRow(int rowNum) {
      current = new ArrayList<String>();
    }

    @Override public void cell(String ref, String value, XSSFComment comment) {
      int c = new CellReference(ref).getCol();
      while (current.size() <= c) {
        current.add(null);
      }
      current.set(c, value);
    }

    @Override public void endRow(int rowNum) {
      if (current.isEmpty()) {
        return;
      }
      if (!headerSeen) {
        bind();
        headerSeen = true;
        return;
      }
      try {
        gen.writeStartObject();
        for (int i = 0; i < COLUMNS.length; i++) {
          writeField(i, rowNum);
        }
        gen.writeEndObject();
        rows++;
      } catch (IOException e) {
        throw new IllegalStateException("FRPP row " + rowNum + ": " + e.getMessage(), e);
      }
    }

    private void bind() {
      Map<String, Integer> col = new HashMap<String, Integer>();
      for (int i = 0; i < current.size(); i++) {
        String h = current.get(i);
        if (h != null) {
          col.put(h.replaceAll("\\s+", " ").trim(), i);
        }
      }
      srcIndex = new int[COLUMNS.length];
      for (int i = 0; i < COLUMNS.length; i++) {
        Integer idx = col.get(COLUMNS[i][0]);
        if (idx == null) {
          throw new IllegalStateException("FRPP header missing column '" + COLUMNS[i][0] + "'");
        }
        srcIndex[i] = idx;
      }
    }

    private String get(int i) {
      int idx = srcIndex[i];
      if (idx >= current.size()) {
        return null;
      }
      String v = current.get(idx);
      if (v == null) {
        return null;
      }
      v = v.trim();
      return v.isEmpty() ? null : v;
    }

    private void writeField(int i, int rowNum) throws IOException {
      String name = COLUMNS[i][1];
      String type = COLUMNS[i][2];
      String v = get(i);
      if ("fiscal_year".equals(name)) {
        // The 612 FOIA-withheld rows carry no FiscalYear; the file is one vintage, so they take
        // the vintage's value and any disagreement between rows is a contract violation.
        if (v != null) {
          int fy = (int) parseNumber(v);
          if (fiscalYear != null && fiscalYear != fy) {
            throw new IllegalStateException("FRPP row " + rowNum + " carries FiscalYear " + fy
                + " in a file for " + fiscalYear);
          }
          fiscalYear = fy;
        }
        if (fiscalYear == null) {
          throw new IllegalStateException("FRPP row " + rowNum
              + " precedes the first FiscalYear value");
        }
        gen.writeNumberField(name, fiscalYear);
        return;
      }
      if (v == null) {
        gen.writeNullField(name);
        return;
      }
      if ("int".equals(type)) {
        gen.writeNumberField(name, (int) parseNumber(v));
      } else if ("dbl".equals(type)) {
        gen.writeNumberField(name, parseNumber(v));
      } else if ("date".equals(type)) {
        gen.writeStringField(name, LocalDate.parse(v, US_DATE).toString());
      } else {
        gen.writeStringField(name, v);
      }
    }
  }

  @Override protected String parseWorkbook(org.apache.poi.xssf.usermodel.XSSFWorkbook workbook,
      RequestContext context) {
    throw new UnsupportedOperationException("transform() is overridden to stream the file");
  }
}
