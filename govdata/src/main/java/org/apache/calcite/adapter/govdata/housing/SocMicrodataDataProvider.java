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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.usermodel.XSSFComment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads one annual Census Survey of Construction (SOC) public use microdata file into
 * {@code soc_new_single_family_houses}: one row per sampled single-family house.
 *
 * <p>Columns are located by header name; their order differs between files. Numeric codes are
 * decoded to labels and the not-reported / not-applicable codes become null. A code outside the
 * documented set, or a missing column, fails the year.
 */
public class SocMicrodataDataProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(SocMicrodataDataProvider.class);

  private static final String BASE_URL = "https://www.census.gov/construction/chars/xls/";
  private static final String REFERER =
      "https://www.census.gov/construction/chars/microdata.html";

  /** Columns present in every annual file. */
  private static final List<String> ALL_YEARS = Arrays.asList("ACS", "AREA", "AUTH", "BASE",
      "BEDR", "CAT", "COMP", "CON", "CONPR", "DECK", "DET", "DIV", "FINC", "FNBS", "FNSQ", "FPLS",
      "FUEL", "FULB", "GAR", "HAFB", "HEAT", "LOTV", "MFGS", "PATI", "PRCH", "SALE", "SLPR",
      "SLPR_F", "SQFS", "SQFS_F", "STOR", "STRT", "WAL1", "WAL2", "WALS", "WEIGHT");
  /** Columns added with the 2009 file. */
  private static final List<String> FROM_2009 = Arrays.asList("AGER", "ASSOC", "FCONPR", "FFNSQ",
      "FOYER", "FRAME", "FSLPR", "FSQFS", "FUEL2", "HEAT2", "LNDR", "PVALU", "SEWER", "WATER");
  /** The metropolitan-area flag was dropped with the 2017 file. */
  private static final int LAST_METRO_YEAR = 2016;

  private static final String[] DIVISIONS = {"New England", "Middle Atlantic",
      "East North Central", "West North Central", "South Atlantic", "East South Central",
      "West South Central", "Mountain", "Pacific"};
  private static final String[] CATEGORIES =
      {"built_for_sale", "contractor_built", "owner_built", "built_for_rent"};
  private static final String[] DESIGNS = {"detached", "attached"};
  private static final String[] METHODS = {"modular", "panelized_or_precut", "site_built"};
  private static final String[] HEATING =
      {"heat_pump", "forced_air_furnace", "hot_water_or_steam", "other_or_none"};
  private static final String[] SECOND_HEATING =
      {"heat_pump", "forced_air_furnace", "hot_water_or_steam", "other"};
  private static final String[] FUELS =
      {"electricity", "natural_gas", "propane", "oil", "other_or_none"};
  private static final String[] SECOND_FUELS =
      {"electricity", "natural_gas", "propane", "oil", "other"};
  private static final String[] FOUNDATIONS = {"basement", "crawl_space", "slab", "other"};
  private static final String[] PARKING =
      {"one_car_garage", "two_car_garage", "three_or_more_car_garage", "other"};
  private static final String[] FRAMING =
      {"wood", "steel", "concrete_or_masonry", "insulated_concrete_forms_or_sip"};
  private static final String[] WALLS = {"wood", "brick", "aluminum_siding", "stucco",
      "vinyl_siding", "concrete_block", "stone", "fiber_cement", "other"};
  /** WAL2 code used before 2009 for houses with no secondary wall material. */
  private static final int NO_SECOND_WALL = 10;
  private static final String[] LAUNDRY = {"basement", "first_floor", "second_floor_or_higher",
      "garage_or_carport", "none_planned", "multiple"};
  private static final String[] WATER = {"public", "individual_well", "other"};
  private static final String[] SEWER = {"public", "septic", "other"};
  private static final String[] FINANCING = {"conventional", "fha", "va", "cash", "other"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String yearVar = variables.get("effective_year");
    String file = variables.get("soc_file");
    if (yearVar == null || file == null) {
      throw new IOException("soc microdata needs the year and soc_file dimensions: " + variables);
    }
    int year = Integer.parseInt(yearVar);
    String url = BASE_URL + file;
    LOGGER.info("SocMicrodataDataProvider: fetching data year {} from {}", year, url);
    boolean zipped = file.endsWith(".zip");
    File tmp = FhfaDownload.toTempFile(url, zipped ? ".zip" : ".xlsx", REFERER);
    Records records = new Records(year);
    try {
      if (zipped) {
        readZippedXls(tmp, records);
      } else {
        readXlsx(tmp, records);
      }
    } finally {
      Files.deleteIfExists(tmp.toPath());
    }
    if (records.rows.isEmpty()) {
      throw new IOException("soc microdata " + year + ": file parsed to zero rows");
    }
    LOGGER.info("SocMicrodataDataProvider: {} rows for {}", records.rows.size(), year);
    return records.rows.iterator();
  }

  /** The .xls inside the yearly zip (the 2007 zip also carries a SAS copy). */
  static void readZippedXls(File zip, Records records) throws IOException {
    try (ZipFile zf = new ZipFile(zip)) {
      Enumeration<? extends ZipEntry> entries = zf.entries();
      while (entries.hasMoreElements()) {
        ZipEntry entry = entries.nextElement();
        if (!entry.getName().toLowerCase(Locale.ROOT).endsWith(".xls")) {
          continue;
        }
        try (InputStream in = zf.getInputStream(entry);
             HSSFWorkbook wb = new HSSFWorkbook(in)) {
          Sheet sheet = wb.getSheetAt(0);
          for (Row row : sheet) {
            Map<Integer, String> cells = new HashMap<Integer, String>();
            for (Cell cell : row) {
              cells.put(cell.getColumnIndex(), text(cell, row.getRowNum()));
            }
            records.add(cells);
          }
        }
        return;
      }
      throw new IOException("soc microdata " + records.year + ": no .xls entry in zip");
    }
  }

  private static String text(Cell cell, int rowIdx) throws IOException {
    CellType type = cell.getCellType();
    if (type == CellType.STRING) {
      return cell.getStringCellValue();
    }
    if (type == CellType.NUMERIC) {
      return String.valueOf(cell.getNumericCellValue());
    }
    if (type == CellType.BLANK) {
      return "";
    }
    throw new IOException("soc microdata: unexpected " + type + " cell on row " + (rowIdx + 1));
  }

  /** Streams the sheet with POI's event model; the sheet XML is about 60 MB. */
  static void readXlsx(File xlsx, final Records records) throws IOException {
    ZipSecureFile.setMinInflateRatio(0.0);
    try (OPCPackage pkg = OPCPackage.open(xlsx, PackageAccess.READ)) {
      XSSFReader reader = new XSSFReader(pkg);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      Iterator<InputStream> sheets = reader.getSheetsData();
      if (!sheets.hasNext()) {
        throw new IOException("soc microdata: workbook has no sheets");
      }
      try (InputStream sheet = sheets.next()) {
        XMLReader parser = XMLHelper.newXMLReader();
        parser.setContentHandler(
            new XSSFSheetXMLHandler(reader.getStylesTable(), null, strings,
                new XSSFSheetXMLHandler.SheetContentsHandler() {
                  private Map<Integer, String> cells;

                  @Override public void startRow(int rowNum) {
                    cells = new HashMap<Integer, String>();
                  }

                  @Override public void cell(String ref, String value, XSSFComment comment) {
                    cells.put((int) new CellReference(ref).getCol(), value);
                  }

                  @Override public void endRow(int rowNum) {
                    try {
                      records.add(cells);
                    } catch (IOException e) {
                      throw new IllegalStateException(e.getMessage(), e);
                    }
                  }
                }, new DataFormatter(), false));
        parser.parse(new InputSource(sheet));
      }
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException("soc microdata " + records.year + ": " + e.getMessage(), e);
    }
  }

  /** Accumulates decoded rows; the first row fed in is the header. */
  static final class Records {
    final int year;
    final List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    private Map<String, Integer> header;
    private Map<Integer, String> cells;

    Records(int year) {
      this.year = year;
    }

    void add(Map<Integer, String> row) throws IOException {
      if (header == null) {
        readHeader(row);
        return;
      }
      if (isEmpty(row)) {
        return;
      }
      cells = row;
      rows.add(decode(rows.size() + 1));
    }

    private static boolean isEmpty(Map<Integer, String> row) {
      for (String v : row.values()) {
        if (!v.trim().isEmpty()) {
          return false;
        }
      }
      return true;
    }

    private void readHeader(Map<Integer, String> row) throws IOException {
      header = new HashMap<String, Integer>();
      for (Map.Entry<Integer, String> e : row.entrySet()) {
        header.put(e.getValue().trim().toUpperCase(Locale.ROOT), e.getKey());
      }
      List<String> required = new ArrayList<String>(ALL_YEARS);
      if (year >= 2009) {
        required.addAll(FROM_2009);
      }
      if (year <= LAST_METRO_YEAR) {
        required.add("METRO");
      }
      required.removeAll(header.keySet());
      if (!required.isEmpty()) {
        throw new IOException("soc microdata " + year + ": header lacks " + required);
      }
    }

    private Map<String, Object> decode(int recordNumber) throws IOException {
      Map<String, Object> r = new LinkedHashMap<String, Object>();
      r.put("type", "soc_new_single_family_houses");
      r.put("year", year);
      r.put("record_number", recordNumber);
      Integer division = integer("DIV");
      r.put("census_division_code", division);
      r.put("census_division", required("DIV", label("DIV", division, DIVISIONS)));
      r.put("house_category", required("CAT", label("CAT", CATEGORIES)));
      r.put("weight", required("WEIGHT", integer("WEIGHT")));
      r.put("permit_yyyymm", positive("AUTH"));
      putDate(r, "start", "STRT");
      putDate(r, "completion", "COMP");
      putDate(r, "sale", "SALE");
      r.put("heating_system", label("HEAT", HEATING));
      r.put("secondary_heating_system", label("HEAT2", SECOND_HEATING));
      r.put("heating_fuel", label("FUEL", FUELS));
      r.put("secondary_heating_fuel", label("FUEL2", SECOND_FUELS));
      r.put("central_air_conditioning", yesNo("ACS"));
      r.put("design", label("DET", DESIGNS));
      r.put("construction_method", label("MFGS", METHODS));
      r.put("framing_material", label("FRAME", FRAMING));
      r.put("exterior_wall_material", label("WAL1", WALLS));
      Integer wall2 = integer("WAL2");
      r.put("secondary_exterior_wall_material",
          wall2 != null && wall2 == NO_SECOND_WALL ? null : label("WAL2", wall2, WALLS));
      r.put("has_secondary_exterior_wall", yesNo("WALS"));
      r.put("floor_area_sqft", positive("SQFS"));
      r.put("floor_area_sqft_at_completion", positive("FSQFS"));
      r.put("floor_area_disclosure_modified", flag("SQFS_F"));
      r.put("lot_area_sqft", positive("AREA"));
      r.put("bedrooms", positive("BEDR"));
      r.put("full_bathrooms", count("FULB"));
      r.put("half_bathrooms", count("HAFB"));
      r.put("fireplaces", count("FPLS"));
      r.put("stories", stories());
      r.put("foundation", label("BASE", FOUNDATIONS));
      r.put("finished_basement", yesNo("FNBS"));
      r.put("finished_basement_sqft", positive("FNSQ"));
      r.put("finished_basement_sqft_at_completion", positive("FFNSQ"));
      r.put("parking", label("GAR", PARKING));
      r.put("deck", yesNo("DECK"));
      r.put("patio", yesNo("PATI"));
      r.put("porch", yesNo("PRCH"));
      r.put("two_story_foyer", yesNo("FOYER"));
      r.put("laundry_location", label("LNDR", LAUNDRY));
      r.put("water_supply", label("WATER", WATER));
      r.put("sewage_disposal", label("SEWER", SEWER));
      r.put("condominium", yesNo("CON"));
      r.put("community_association", yesNo("ASSOC"));
      r.put("age_restricted", yesNo("AGER"));
      r.put("in_metro_area", yesNo("METRO"));
      r.put("financing_type", label("FINC", FINANCING));
      r.put("sales_price_usd", positive("SLPR"));
      r.put("sales_price_usd_at_completion", positive("FSLPR"));
      r.put("sales_price_disclosure_modified", flag("SLPR_F"));
      r.put("contract_price_usd", positive("CONPR"));
      r.put("contract_price_usd_at_completion", positive("FCONPR"));
      r.put("lot_value_usd", positive("LOTV"));
      r.put("permit_value_usd", positive("PVALU"));
      return r;
    }

    /** The cell as an integer; null when the column is not in this file or the cell is blank. */
    private Integer integer(String column) throws IOException {
      Integer index = header.get(column);
      if (index == null) {
        return null;
      }
      String v = cells.get(index);
      if (v == null || v.trim().isEmpty()) {
        return null;
      }
      double d;
      try {
        d = Double.parseDouble(v.trim());
      } catch (NumberFormatException e) {
        throw bad(column, v);
      }
      if (d != Math.rint(d) || d < 0 || d > Integer.MAX_VALUE) {
        throw bad(column, v);
      }
      return (int) d;
    }

    private <T> T required(String column, T value) throws IOException {
      if (value == null) {
        throw bad(column, "");
      }
      return value;
    }

    /** Amounts, areas and dates: zero is the not-reported / not-applicable code. */
    private Integer positive(String column) throws IOException {
      Integer v = integer(column);
      return v == null || v == 0 ? null : v;
    }

    /** Counts where zero is a real answer and 9 is not reported. */
    private Integer count(String column) throws IOException {
      Integer v = integer(column);
      if (v == null || v == 9) {
        return null;
      }
      if (v > 4) {
        throw bad(column, String.valueOf(v));
      }
      return v;
    }

    private String label(String column, String[] labels) throws IOException {
      return label(column, integer(column), labels);
    }

    /** Code n is {@code labels[n - 1]}; zero is not reported. */
    private String label(String column, Integer code, String[] labels) throws IOException {
      if (code == null || code == 0) {
        return null;
      }
      if (code > labels.length) {
        throw bad(column, String.valueOf(code));
      }
      return labels[code - 1];
    }

    private Boolean yesNo(String column) throws IOException {
      Integer v = integer(column);
      if (v == null || v == 0) {
        return null;
      }
      if (v > 2) {
        throw bad(column, String.valueOf(v));
      }
      return v == 1;
    }

    private Boolean flag(String column) throws IOException {
      Integer v = required(column, integer(column));
      if (v > 1) {
        throw bad(column, String.valueOf(v));
      }
      return v == 1;
    }

    /** STOR categories were redefined with the 2014 and 2016 files. */
    private String stories() throws IOException {
      Integer v = integer("STOR");
      if (v == null || v == 0) {
        return null;
      }
      if (v == 1) {
        return "1";
      }
      if (v == 2) {
        return year >= 2016 ? "2" : "2_or_more";
      }
      if (v == 3 && year >= 2016) {
        return "3_or_more";
      }
      if (v == 3 && year < 2014) {
        return "split_level";
      }
      throw bad("STOR", String.valueOf(v));
    }

    private void putDate(Map<String, Object> r, String name, String column) throws IOException {
      Integer yyyymm = positive(column);
      if (yyyymm != null && (yyyymm % 100 < 1 || yyyymm % 100 > 12)) {
        throw bad(column, String.valueOf(yyyymm));
      }
      r.put(name + "_yyyymm", yyyymm);
      r.put(name + "_year", yyyymm == null ? null : yyyymm / 100);
    }

    private IOException bad(String column, String value) {
      return new IOException("soc microdata " + year + ": data row " + (rows.size() + 1)
          + " column " + column + " has unexpected value '" + value + "'");
    }
  }
}
