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
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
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

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * DataProvider for {@code state_college_going_rates}: one row per state (50 states and DC) and
 * even fall year.
 *
 * <p>Numerator: IPEDS Fall Enrollment part C ({@code EF{year}C}), first-time
 * degree/certificate-seeking undergraduates who finished high school in the past 12 months
 * ({@code EFRES02}), by state of residence, at degree-granting Title IV institutions (the
 * universe taken from {@code HD{year}}). Denominator: public plus private high school graduates
 * of the same calendar year from WICHE's Knocking at the College Door dataset
 * ({@code source.url}). This is the computation NCES published as Digest table 302.50.
 *
 * <p>Residence reporting is mandatory only in even years, so the table's year dimension asks
 * for even years only.
 */
public class StateCollegeGoingRatesProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(StateCollegeGoingRatesProvider.class);

  private static final String IPEDS_BASE = "https://nces.ed.gov/ipeds/";

  /** Rows expected per year: the 50 states and the District of Columbia. */
  static final int STATE_COUNT = 51;

  /** USPS abbreviation to state FIPS for the 50 states and DC. */
  private static final Map<String, Integer> STATE_FIPS = new TreeMap<String, Integer>();

  static {
    String[] pairs = ("AL:1 AK:2 AZ:4 AR:5 CA:6 CO:8 CT:9 DE:10 DC:11 FL:12 GA:13 HI:15 ID:16 "
        + "IL:17 IN:18 IA:19 KS:20 KY:21 LA:22 ME:23 MD:24 MA:25 MI:26 MN:27 MS:28 MO:29 MT:30 "
        + "NE:31 NV:32 NH:33 NJ:34 NM:35 NY:36 NC:37 ND:38 OH:39 OK:40 OR:41 PA:42 RI:44 SC:45 "
        + "SD:46 TN:47 TX:48 UT:49 VT:50 VA:51 WA:53 WV:54 WI:55 WY:56").split(" ");
    for (String pair : pairs) {
      String[] parts = pair.split(":");
      STATE_FIPS.put(parts[0], Integer.valueOf(parts[1]));
    }
  }

  /** High school graduates of one state and class year. */
  static final class Graduates {
    String stateName;
    Integer publicCount;
    Integer privateCount;
    Integer totalCount;
    String status;
  }

  /** Recent high school graduates from one state enrolled as first-time freshmen. */
  static final class Enrolled {
    int anyState;
    int inState;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearStr = variables.get("effective_year");
    if (yearStr == null || yearStr.isEmpty()) {
      throw new IOException("college-going: no effective_year in " + variables);
    }
    int year = Integer.parseInt(yearStr);
    String wicheUrl = config.getSource() != null ? config.getSource().getUrl() : null;
    if (wicheUrl == null || wicheUrl.isEmpty()) {
      throw new IOException("college-going: source.url (the WICHE xlsx) is required");
    }
    String dir = IPEDS_BASE
        + (year >= IpedsDataFilesDimensionResolver.FIRST_COMPLETE_DATA_FILES_VINTAGE
            ? "complete-data-files" : "datacenter/data");

    File residence;
    try {
      residence = download(dir + "/EF" + year + "C.zip", rawCache, ".zip");
    } catch (FileNotFoundException e) {
      LOGGER.info("college-going: NCES has not published EF{}C yet", year);
      return Collections.<Map<String, Object>>emptyList().iterator();
    }
    File directory = null;
    File workbook = null;
    try {
      directory = download(dir + "/HD" + year + ".zip", rawCache, ".zip");
      workbook = download(wicheUrl, rawCache, ".xlsx");
      Map<Integer, Integer> institutions = readInstitutions(directory, year);
      Map<Integer, Enrolled> enrolled = readResidence(residence, year, institutions);
      Map<String, Graduates> graduates = readGraduates(workbook, year);
      return toRows(year, enrolled, graduates).iterator();
    } finally {
      delete(residence);
      delete(directory);
      delete(workbook);
    }
  }

  private static File download(final String url, RawCache rawCache, final String suffix)
      throws IOException {
    File local = StagingDirectory.newTempFile("college-going-", suffix);
    local.deleteOnExit();
    boolean complete = false;
    try (InputStream cached = rawCache.openStream(url, () -> {
          File download = StagingDirectory.newTempFile("college-going-dl-", suffix);
          ZipDownloadUtils.downloadToFile(url, null, download);
          // storage-provider-guard: local staging file for the download, not warehouse storage
          return Files.newInputStream(download.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
        })) {
      // storage-provider-guard: zip readers need a local file for random access
      Files.copy(cached, local.toPath(), StandardCopyOption.REPLACE_EXISTING);
      complete = true;
    } finally {
      if (!complete) {
        delete(local);
      }
    }
    return local;
  }

  private static void delete(File file) throws IOException {
    if (file != null) {
      // storage-provider-guard: removes a local temp copy
      Files.deleteIfExists(file.toPath());
    }
  }

  /**
   * Degree-granting Title IV institutions of {@code HD{year}}: unitid to the state FIPS the
   * institution is in.
   */
  static Map<Integer, Integer> readInstitutions(File zip, int year) throws IOException {
    Map<Integer, Integer> result = new HashMap<Integer, Integer>();
    for (Map<String, String> row : readCsv(zip, "hd" + year,
        "UNITID", "FIPS", "DEGGRANT", "PSET4FLG", "OPEFLAG")) {
      if ("1".equals(row.get("DEGGRANT"))
          && ("1".equals(row.get("PSET4FLG")) || "1".equals(row.get("OPEFLAG")))) {
        result.put(Integer.valueOf(row.get("UNITID")), Integer.valueOf(row.get("FIPS")));
      }
    }
    return result;
  }

  /** Sums {@code EFRES02} of {@code EF{year}C} by state of residence. */
  static Map<Integer, Enrolled> readResidence(File zip, int year,
      Map<Integer, Integer> institutions) throws IOException {
    Map<Integer, Enrolled> result = new HashMap<Integer, Enrolled>();
    for (Map<String, String> row : readCsv(zip, "ef" + year + "c",
        "UNITID", "EFCSTATE", "EFRES02")) {
      Integer institutionState = institutions.get(Integer.valueOf(row.get("UNITID")));
      String count = row.get("EFRES02");
      // Blank, or "." in older files (flag A, not applicable): no recent-graduate count
      if (institutionState == null || count.isEmpty() || ".".equals(count)) {
        continue;
      }
      Integer residence = Integer.valueOf(row.get("EFCSTATE"));
      Enrolled enrolled = result.get(residence);
      if (enrolled == null) {
        enrolled = new Enrolled();
        result.put(residence, enrolled);
      }
      int n = Integer.parseInt(count);
      enrolled.anyState += n;
      if (residence.equals(institutionState)) {
        enrolled.inState += n;
      }
    }
    return result;
  }

  /** Reads the named columns of a CSV in {@code zip}, preferring the revised ({@code _rv}) one. */
  private static List<Map<String, String>> readCsv(File zip, String base, String... columns)
      throws IOException {
    try (ZipFile zipFile = new ZipFile(zip)) {
      ZipEntry plain = null;
      ZipEntry revised = null;
      Enumeration<? extends ZipEntry> entries = zipFile.entries();
      while (entries.hasMoreElements()) {
        ZipEntry entry = entries.nextElement();
        String name = entry.getName().toLowerCase(Locale.ROOT);
        if (name.equals(base + "_rv.csv")) {
          revised = entry;
        } else if (name.equals(base + ".csv")) {
          plain = entry;
        }
      }
      ZipEntry chosen = revised != null ? revised : plain;
      if (chosen == null) {
        throw new IOException("college-going: no " + base + ".csv in the ZIP");
      }
      List<Map<String, String>> rows = new ArrayList<Map<String, String>>();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(
          zipFile.getInputStream(chosen), StandardCharsets.ISO_8859_1))) {
        String headerLine = CsvRecordReader.readRecord(reader);
        if (headerLine == null) {
          throw new IOException("college-going: empty " + base + ".csv");
        }
        List<String> header = CsvRecordReader.splitFields(headerLine, ',');
        int[] positions = new int[columns.length];
        for (int c = 0; c < columns.length; c++) {
          positions[c] = -1;
          for (int i = 0; i < header.size(); i++) {
            // endsWith: the first header may carry a byte-order mark read as ISO-8859-1
            String name = header.get(i).trim().toUpperCase(Locale.ROOT);
            if (name.equals(columns[c]) || i == 0 && name.endsWith(columns[c])) {
              positions[c] = i;
            }
          }
          if (positions[c] < 0) {
            throw new IOException("college-going: " + base + ".csv has no column " + columns[c]);
          }
        }
        String line;
        while ((line = CsvRecordReader.readRecord(reader)) != null) {
          if (line.trim().isEmpty()) {
            continue;
          }
          List<String> values = CsvRecordReader.splitFields(line, ',');
          Map<String, String> row = new HashMap<String, String>();
          for (int c = 0; c < columns.length; c++) {
            row.put(columns[c], values.get(positions[c]).trim());
          }
          rows.add(row);
        }
      }
      return rows;
    }
  }

  /** Reads the class-of-{@code year} graduate counts from the WICHE workbook's Data sheet. */
  static Map<String, Graduates> readGraduates(File workbook, int year) throws IOException {
    try (OPCPackage pkg = OPCPackage.open(workbook, PackageAccess.READ)) {
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      XSSFReader.SheetIterator sheets =
          (XSSFReader.SheetIterator) new XSSFReader(pkg).getSheetsData();
      while (sheets.hasNext()) {
        try (InputStream sheet = sheets.next()) {
          if ("Data".equals(sheets.getSheetName())) {
            return readDataSheet(sheet, strings, year);
          }
        }
      }
      throw new IOException("college-going: WICHE workbook has no 'Data' sheet");
    } catch (OpenXML4JException | SAXException | XMLStreamException e) {
      throw new IOException("college-going: cannot read the WICHE workbook", e);
    }
  }

  private static Map<String, Graduates> readDataSheet(InputStream sheet,
      ReadOnlySharedStringsTable strings, int year) throws XMLStreamException, IOException {
    XMLInputFactory factory = XMLInputFactory.newInstance();
    factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
    factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
    XMLStreamReader xml = factory.createXMLStreamReader(sheet);

    Map<String, Graduates> result = new HashMap<String, Graduates>();
    Map<Integer, String> header = null;
    Map<Integer, String> cells = null;
    int column = -1;
    boolean shared = false;
    String classOf = "Class of " + year;
    while (xml.hasNext()) {
      int event = xml.next();
      if (event == XMLStreamConstants.START_ELEMENT) {
        String name = xml.getLocalName();
        if ("row".equals(name)) {
          cells = new HashMap<Integer, String>();
        } else if ("c".equals(name)) {
          column = columnIndex(xml.getAttributeValue(null, "r"));
          shared = "s".equals(xml.getAttributeValue(null, "t"));
        } else if ("v".equals(name) && cells != null) {
          String value = xml.getElementText();
          if (shared) {
            value = strings.getItemAt(Integer.parseInt(value)).getString();
          }
          cells.put(Integer.valueOf(column), value.trim());
        }
      } else if (event == XMLStreamConstants.END_ELEMENT && "row".equals(xml.getLocalName())) {
        if (header == null) {
          header = cells;
          continue;
        }
        Map<String, String> row = new HashMap<String, String>();
        for (Map.Entry<Integer, String> cell : cells.entrySet()) {
          row.put(header.get(cell.getKey()), cell.getValue());
        }
        addGraduates(result, row, classOf);
      }
    }
    xml.close();
    return result;
  }

  private static void addGraduates(Map<String, Graduates> result, Map<String, String> row,
      String classOf) throws IOException {
    String abbr = row.get("Stabbr");
    if (!classOf.equals(row.get("ClassOf"))
        || !"High school graduates".equals(row.get("Grade"))
        || !"Total/any".equals(row.get("RaceEthnicity"))
        || !STATE_FIPS.containsKey(abbr)) {
      return;
    }
    Graduates graduates = result.get(abbr);
    if (graduates == null) {
      graduates = new Graduates();
      result.put(abbr, graduates);
    }
    graduates.stateName = row.get("StateRegionUS");
    Integer count = Integer.valueOf((int) Math.round(Double.parseDouble(row.get("Students"))));
    String sector = row.get("SchoolSector");
    if ("Public (total, any)".equals(sector)) {
      graduates.publicCount = count;
    } else if ("Private (total, any)".equals(sector)) {
      graduates.privateCount = count;
    } else if ("Grand Total (public+private)".equals(sector)) {
      graduates.totalCount = count;
      graduates.status = status(row.get("ActualProjected"));
    } else {
      throw new IOException("college-going: unknown WICHE SchoolSector " + sector);
    }
  }

  private static String status(String actualProjected) throws IOException {
    if ("Reported/Actual".equals(actualProjected)) {
      return "reported";
    }
    if ("Includes Reported/Actual and Projected Values".equals(actualProjected)) {
      return "partly_projected";
    }
    if ("Projection".equals(actualProjected)) {
      return "projected";
    }
    throw new IOException("college-going: unknown WICHE ActualProjected " + actualProjected);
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

  /** Joins the two sources; a state missing from either one fails the year. */
  static List<Map<String, Object>> toRows(int year, Map<Integer, Enrolled> enrolled,
      Map<String, Graduates> graduates) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(STATE_COUNT);
    Set<String> missing = new HashSet<String>();
    for (Map.Entry<String, Integer> state : STATE_FIPS.entrySet()) {
      Enrolled students = enrolled.get(state.getValue());
      Graduates grads = graduates.get(state.getKey());
      if (students == null || grads == null || grads.publicCount == null
          || grads.privateCount == null || grads.totalCount == null) {
        missing.add(state.getKey());
        continue;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(year));
      row.put("state_fips", String.format(Locale.ROOT, "%02d", state.getValue()));
      row.put("state_abbr", state.getKey());
      row.put("state_name", grads.stateName);
      row.put("recent_grads_enrolled_any_state", Integer.valueOf(students.anyState));
      row.put("recent_grads_enrolled_in_state", Integer.valueOf(students.inState));
      row.put("hs_graduates_public", grads.publicCount);
      row.put("hs_graduates_private", grads.privateCount);
      row.put("hs_graduates_total", grads.totalCount);
      row.put("hs_graduates_status", grads.status);
      row.put("college_going_rate", percent(students.anyState, grads.totalCount));
      row.put("in_state_college_going_rate", percent(students.inState, grads.totalCount));
      rows.add(row);
    }
    if (!missing.isEmpty()) {
      throw new IOException("college-going: " + year + " has no enrollment or graduate count for "
          + missing);
    }
    LOGGER.info("college-going: {} state rows for fall {}", rows.size(), year);
    return rows;
  }

  private static Double percent(int numerator, int denominator) {
    return Double.valueOf(Math.round(1000.0 * numerator / denominator) / 10.0);
  }
}
