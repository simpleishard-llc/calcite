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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code law.federal_district_court_profiles}: the U.S. Courts' Federal Court
 * Management Statistics district profiles — caseload, authorized judgeships, actions per
 * judgeship, median disposition times and civil cases more than three years old, for each of the
 * 94 district courts.
 *
 * <p>A fetch returns one calendar year: the quarter ends in it that have a profile spreadsheet.
 * Each spreadsheet covers six 12-month periods; only the latest, the one ending on the quarter end
 * it is published for, is read. The table page's address varies between quarters, so the candidate
 * addresses are tried until one links the district profile.
 *
 * <p>Parsing is strict: every district block must carry the expected rows in the expected order,
 * and all 94 districts must be present, else the fetch fails.
 */
public class FederalDistrictCourtProfileProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FederalDistrictCourtProfileProvider.class);

  private static final String SITE = "https://www.uscourts.gov";
  private static final String PAGE =
      SITE + "/data-news/data-tables/%d/%s/federal-court-management-statistics/%s";
  private static final String[] SLUGS = {"n-a", "n-a-0", "n-a-1", "n-a-2", "n-a-3", "n-a-4"};
  private static final String[] QUARTER_ENDS = {"03/31", "06/30", "09/30", "12/31"};

  /** The first quarter end whose profile is published as a spreadsheet. */
  static final LocalDate FIRST_PERIOD = LocalDate.of(2016, 3, 31);
  /**
   * Quarter ends with no usable district profile: the March 2017 download holds only the
   * explanation page, the December 2022 download is not a readable workbook, and no district
   * profile is posted for March, September or December 2023.
   */
  static final Set<LocalDate> UNAVAILABLE = new HashSet<LocalDate>(Arrays.asList(
      LocalDate.of(2017, 3, 31), LocalDate.of(2022, 12, 31), LocalDate.of(2023, 3, 31),
      LocalDate.of(2023, 9, 30), LocalDate.of(2023, 12, 31)));
  /** Days after a quarter end within which a missing profile means it is not published yet. */
  static final int PUBLICATION_LAG_DAYS = 150;

  private static final int DISTRICT_COUNT = 94;

  private static final Pattern FILE_LINK =
      Pattern.compile("href=\"(/sites/default/files/[^\"]*distprofile[^\"]*\\.xlsx?)\"",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern PERIOD_HEADER =
      Pattern.compile("(Mar 31|Jun 30|Sep 30|Dec 31) (\\d{4})");

  /**
   * The rows of a district block, in order: the text of the last label cell, lower case. The same
   * text recurs between sections ("Terminations", "Civil"), so rows are matched in sequence.
   */
  private static final String[][] ROWS = {
      {"filings", "filings"},
      {"terminations", "terminations"},
      {"pending", "pending_cases"},
      {"number of judgeships", "authorized_judgeships"},
      {"vacant judgeship months", "vacant_judgeship_months"},
      {"total", "filings_per_judgeship"},
      {"civil", "civil_filings_per_judgeship"},
      {"criminal felony", "criminal_felony_filings_per_judgeship"},
      {"supervised release hearings", "supervised_release_hearings_per_judgeship"},
      {"pending cases", "pending_cases_per_judgeship"},
      {"weighted filings", "weighted_filings_per_judgeship"},
      {"terminations", "terminations_per_judgeship"},
      {"trials completed", "trials_completed_per_judgeship"},
      {"criminal felony", "median_months_criminal_felony"},
      {"civil", "median_months_civil"},
      {"from filing to trial (civil only)", "median_months_civil_to_trial"},
      {"number (and %) of civil cases over 3 years old", "civil_cases_over_3_years"},
  };
  private static final Set<String> COUNTS = new HashSet<String>(Arrays.asList("filings",
      "terminations", "pending_cases", "filings_per_judgeship",
      "civil_filings_per_judgeship", "criminal_felony_filings_per_judgeship",
      "supervised_release_hearings_per_judgeship", "pending_cases_per_judgeship",
      "terminations_per_judgeship",
      "trials_completed_per_judgeship"));

  private static final Set<String> TERRITORIAL = new HashSet<String>(
      Arrays.asList("GUAM", "NORTHERN MARIANAS", "VIRGIN ISLANDS"));
  private static final Set<String> BLANKABLE = new HashSet<String>(
      Arrays.asList("weighted_filings_per_judgeship", "trials_completed_per_judgeship"));

  /**
   * The December 2024 file's Northern Marianas block is a copy of the September 2024 one, column
   * headers included, so that court has no figures for the period.
   */
  private static final LocalDate STALE_PERIOD = LocalDate.of(2024, 12, 31);
  private static final String STALE_DISTRICT = "NORTHERN MARIANAS";

  private static final Map<String, String> STATES = new HashMap<String, String>();

  static {
    String[] pairs = ("ALABAMA=AL,ALASKA=AK,ARIZONA=AZ,ARKANSAS=AR,CALIFORNIA=CA,COLORADO=CO,"
        + "CONNECTICUT=CT,DELAWARE=DE,DISTRICT OF COLUMBIA=DC,FLORIDA=FL,GEORGIA=GA,GUAM=GU,"
        + "HAWAII=HI,IDAHO=ID,ILLINOIS=IL,INDIANA=IN,IOWA=IA,KANSAS=KS,KENTUCKY=KY,LOUISIANA=LA,"
        + "MAINE=ME,MARYLAND=MD,MASSACHUSETTS=MA,MICHIGAN=MI,MINNESOTA=MN,MISSISSIPPI=MS,"
        + "MISSOURI=MO,MONTANA=MT,NEBRASKA=NE,NEVADA=NV,NEW HAMPSHIRE=NH,NEW JERSEY=NJ,"
        + "NEW MEXICO=NM,NEW YORK=NY,NORTH CAROLINA=NC,NORTH DAKOTA=ND,NORTHERN MARIANAS=MP,"
        + "OHIO=OH,OKLAHOMA=OK,OREGON=OR,PENNSYLVANIA=PA,PUERTO RICO=PR,RHODE ISLAND=RI,"
        + "SOUTH CAROLINA=SC,SOUTH DAKOTA=SD,TENNESSEE=TN,TEXAS=TX,UTAH=UT,VERMONT=VT,"
        + "VIRGIN ISLANDS=VI,VIRGINIA=VA,WASHINGTON=WA,WEST VIRGINIA=WV,WISCONSIN=WI,WYOMING=WY")
        .split(",");
    for (String pair : pairs) {
      int eq = pair.indexOf('=');
      STATES.put(pair.substring(0, eq), pair.substring(eq + 1));
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    int year = Integer.parseInt(variables.get("year"));
    LocalDate today = LocalDate.now(ZoneOffset.UTC);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String quarterEnd : QUARTER_ENDS) {
      LocalDate period = LocalDate.of(year, Integer.parseInt(quarterEnd.substring(0, 2)),
          Integer.parseInt(quarterEnd.substring(3)));
      if (period.isBefore(FIRST_PERIOD) || UNAVAILABLE.contains(period)
          || !period.isBefore(today)) {
        continue;
      }
      String fileUrl = fileUrl(year, quarterEnd);
      if (fileUrl == null) {
        if (today.isAfter(period.plusDays(PUBLICATION_LAG_DAYS))) {
          throw new IOException("District profiles: no spreadsheet linked for the period ending "
              + period);
        }
        LOGGER.info("District profiles: period ending {} is not published yet", period);
        continue;
      }
      byte[] bytes = FederalBankruptcyFilingsProvider.readThroughCache(rawCache, fileUrl);
      List<Map<String, Object>> quarter = parse(new ByteArrayInputStream(bytes), period);
      LOGGER.info("District profiles {}: {} districts from {}", period,
          Integer.valueOf(quarter.size()), fileUrl);
      rows.addAll(quarter);
    }
    return rows.iterator();
  }

  /** The district profile spreadsheet of a quarter, or null when no table page links one. */
  private static String fileUrl(int year, String quarterEnd) throws IOException {
    for (String slug : SLUGS) {
      String html = FederalBankruptcyFilingsProvider.page(
          String.format(Locale.ROOT, PAGE, Integer.valueOf(year), quarterEnd, slug));
      if (html != null) {
        Matcher m = FILE_LINK.matcher(html);
        if (m.find()) {
          return SITE + m.group(1);
        }
      }
    }
    return null;
  }

  /** Parses one profile workbook into one row per district for the period it is published for. */
  static List<Map<String, Object>> parse(InputStream in, LocalDate period) throws IOException {
    DataFormatter fmt = new DataFormatter();
    try (Workbook wb = WorkbookFactory.create(in)) {
      Sheet sheet = wb.getSheet("District");
      if (sheet == null) {
        sheet = wb.getSheet("District Caseload");
      }
      if (sheet == null) {
        throw new IOException("District profiles " + period + ": no district sheet");
      }
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      Set<String> seen = new HashSet<String>();
      for (Row row : sheet) {
        if (!isBlockTitle(fmt, row)) {
          continue;
        }
        if (STALE_PERIOD.equals(period)
            && STALE_DISTRICT.equals(text(fmt, sheet.getRow(row.getRowNum() + 1), 0))) {
          seen.add("NMI");
          continue;
        }
        Map<String, Object> district = block(fmt, sheet, row.getRowNum(), period);
        if (!seen.add((String) district.get("district_code"))) {
          throw new IOException("District profiles " + period + ": district "
              + district.get("district_name") + " twice");
        }
        rows.add(district);
      }
      if (seen.size() != DISTRICT_COUNT) {
        throw new IOException("District profiles " + period + ": " + seen.size()
            + " district blocks, expected " + DISTRICT_COUNT);
      }
      return rows;
    }
  }

  private static boolean isBlockTitle(DataFormatter fmt, Row row) {
    for (Cell cell : row) {
      if (cell.getCellType() == CellType.STRING
          && cell.getStringCellValue().contains("Judicial Caseload Profile")) {
        return true;
      }
    }
    return false;
  }

  /** One district's block, which starts at the title row. */
  private static Map<String, Object> block(DataFormatter fmt, Sheet sheet, int titleRow,
      LocalDate period) throws IOException {
    String name = text(fmt, sheet.getRow(titleRow + 1), 0);
    // The latest period is the rightmost "Mon DD YYYY" header below the title.
    int column = -1;
    String header = null;
    int r = titleRow + 1;
    for (; r <= titleRow + 5 && column < 0; r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      for (Cell cell : row) {
        String value = clean(fmt.formatCellValue(cell));
        if (PERIOD_HEADER.matcher(value).matches() && cell.getColumnIndex() > column) {
          column = cell.getColumnIndex();
          header = value;
        }
      }
    }
    String expected = String.format(Locale.ROOT, "%s %d %d",
        period.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ROOT),
        Integer.valueOf(period.getDayOfMonth()), Integer.valueOf(period.getYear()));
    if (!expected.equals(header)) {
      throw new IOException("District profiles " + period + ": latest column of " + name
          + " is headed '" + header + "', expected '" + expected + "'");
    }
    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("year", Integer.valueOf(period.getYear()));
    out.put("period_end", period.toString());
    out.put("district_code", districtCode(name, period));
    out.put("district_name", name);
    out.put("state_abbr", stateAbbr(name, period));
    int next = 0;
    for (; r <= sheet.getLastRowNum() && next < ROWS.length; r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      if (isBlockTitle(fmt, row)) {
        break;
      }
      if (!ROWS[next][0].equals(label(fmt, row))) {
        continue;
      }
      put(out, ROWS[next][1], fmt, row.getCell(column), period, name);
      next++;
    }
    if (next != ROWS.length) {
      throw new IOException("District profiles " + period + ": " + name + " has no '"
          + ROWS[next][0] + "' row where expected");
    }
    return out;
  }

  /** The rightmost non-empty label cell (columns A-D), without footnote marks. */
  private static String label(DataFormatter fmt, Row row) {
    for (int col = 3; col >= 0; col--) {
      String value = clean(text(fmt, row, col).replaceAll("[¹²³*]", ""));
      if (!value.isEmpty()) {
        return value.toLowerCase(Locale.ROOT);
      }
    }
    return "";
  }

  private static void put(Map<String, Object> out, String column, DataFormatter fmt, Cell cell,
      LocalDate period, String district) throws IOException {
    String where = "District profiles " + period + ": " + district + " " + column;
    String value;
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      value = Double.toString(cell.getNumericCellValue());
    } else {
      value = cell == null ? "" : clean(fmt.formatCellValue(cell));
    }
    boolean overThreeYears = "civil_cases_over_3_years".equals(column);
    // Some files leave these cells blank for a territorial court: the figure is not published.
    if (value.isEmpty() && TERRITORIAL.contains(district) && BLANKABLE.contains(column)) {
      out.put(column, null);
      return;
    }
    if (value.isEmpty()) {
      throw new IOException(where + ": empty cell");
    }
    if ("-".equals(value)) { // not computed or not applicable
      out.put(column, null);
      if (overThreeYears) {
        out.put("civil_cases_over_3_years_pct", null);
      }
      return;
    }
    try {
      if (overThreeYears) { // count and percentage share the cell
        String[] parts = value.split(" ");
        if (parts.length != 2) {
          throw new IOException(where + ": '" + value + "' is not a count and a percentage");
        }
        out.put(column, Long.valueOf(parts[0].replace(",", "")));
        out.put("civil_cases_over_3_years_pct", Double.valueOf(parts[1]));
        return;
      }
      double number = Double.parseDouble(value.replace(",", ""));
      if (COUNTS.contains(column)) {
        if (number != Math.rint(number)) {
          throw new IOException(where + ": '" + value + "' is not a whole number");
        }
        out.put(column, Long.valueOf((long) number));
      } else {
        out.put(column, Double.valueOf(number));
      }
    } catch (NumberFormatException e) {
      throw new IOException(where + ": '" + value + "' is not a number", e);
    }
  }

  /** The district's code as Table F-2 writes it, e.g. "NEW YORK EASTERN" to "NY,E". */
  static String districtCode(String name, LocalDate period) throws IOException {
    if ("NORTHERN MARIANAS".equals(name)) {
      return "NMI";
    }
    String state = stateAbbr(name, period);
    return STATES.containsKey(name)
        ? state
        : state + "," + name.charAt(name.lastIndexOf(' ') + 1);
  }

  private static String stateAbbr(String name, LocalDate period) throws IOException {
    String state = STATES.get(name);
    if (state == null && name.matches(".* (NORTHERN|SOUTHERN|EASTERN|WESTERN|MIDDLE|CENTRAL)")) {
      state = STATES.get(name.substring(0, name.lastIndexOf(' ')));
    }
    if (state == null) {
      throw new IOException("District profiles " + period + ": unknown district '" + name + "'");
    }
    return state;
  }

  private static String clean(String value) {
    return value.replaceAll("\\s+", " ").trim();
  }

  private static String text(DataFormatter fmt, Row row, int col) {
    if (row == null) {
      return "";
    }
    Cell cell = row.getCell(col);
    return cell == null ? "" : clean(fmt.formatCellValue(cell));
  }
}
