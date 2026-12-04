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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import com.fasterxml.jackson.databind.JsonNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * DataProvider for {@code cdc_wonder_deaths_by_race_sex}: national underlying-cause deaths and
 * age-adjusted death rates by year, Hispanic origin, race and sex, for all causes and for each
 * entry of the ICD-10 113 Cause List.
 *
 * <p>Years through 2017 come from D76 (bridged race) and 2018 onward from D158 (single race).
 * Age-adjusted rates cannot be summed or averaged across groups, so each grouping the table
 * offers is requested from WONDER: with and without Hispanic origin, and, for all causes only,
 * with the sexes combined. A cause-list request covers one year, because WONDER rejects the
 * multi-year result as too large.
 *
 * <p>Request pacing, block handling and raw caching are those of
 * {@link CdcWonderIcd10DataProvider}.
 */
public class CdcWonderRaceSexDataProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CdcWonderRaceSexDataProvider.class);

  static final String ALL_ORIGINS = "All origins";
  static final String ORIGIN_NOT_STATED = "Not Stated";
  static final String BOTH_SEXES = "Both sexes";
  static final String ALL_CAUSES = "All causes";

  private static final String[] MEASURES =
      {"deaths", "population", "crude_rate", "age_adjusted_rate"};
  private static final String NOT_APPLICABLE = "Not Applicable";

  private final CdcWonderIcd10DataProvider.Transport transport;

  public CdcWonderRaceSexDataProvider() {
    this.transport = null;
  }

  CdcWonderRaceSexDataProvider(CdcWonderIcd10DataProvider.Transport transport) {
    this.transport = transport;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    CdcWonderIcd10DataProvider.Transport t = transport;
    if (t == null) {
      String baseUrl = config.getSource() != null ? config.getSource().getUrl() : null;
      if (baseUrl == null || baseUrl.isEmpty()) {
        throw new IOException("CDC WONDER race/sex: source.url (datarequest base) is required");
      }
      t = new CdcWonderIcd10DataProvider.WonderTransport(baseUrl);
    }
    List<Map<String, Object>> rows =
        fetchRows(new CdcWonderIcd10DataProvider.Source(t, rawCache));
    for (Map<String, Object> row : rows) {
      row.put("type", variables.get("type"));
    }
    LOGGER.info("CDC WONDER race/sex: {} rows for {}", rows.size(), config.getName());
    return rows.iterator();
  }

  static List<Map<String, Object>> fetchRows(CdcWonderIcd10DataProvider.Source source)
      throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    int firstSingleRace = CdcWonderIcd10DataProvider.FIRST_SINGLE_RACE_YEAR;

    String[] bridged = CdcWonderIcd10DataProvider.years(
        CdcWonderIcd10DataProvider.FIRST_YEAR, firstSingleRace - 1);
    TreeSet<Integer> published =
        CdcWonderIcd10DataProvider.singleRaceYears(source, "D158");
    String singleVersion = CdcWonderIcd10DataProvider.vintage(published);
    String[] single = new String[published.size()];
    int i = 0;
    for (int year : published) {
      single[i++] = String.valueOf(year);
    }

    for (boolean byOrigin : new boolean[] {false, true}) {
      for (boolean bySex : new boolean[] {true, false}) {
        request(source, "D76", CdcWonderIcd10DataProvider.CLOSED_DATABASE, bridged,
            false, byOrigin, bySex, rows);
        request(source, "D158", singleVersion, single, false, byOrigin, bySex, rows);
      }
      for (String year : bridged) {
        request(source, "D76", CdcWonderIcd10DataProvider.CLOSED_DATABASE,
            new String[] {year}, true, byOrigin, true, rows);
      }
      for (String year : single) {
        request(source, "D158", singleVersion, new String[] {year}, true, byOrigin, true, rows);
      }
    }
    return rows;
  }

  private static void request(CdcWonderIcd10DataProvider.Source source, String db,
      String version, String[] years, boolean byCause, boolean byOrigin, boolean bySex,
      List<Map<String, Object>> rows) throws IOException {
    boolean singleRace = "D158".equals(db);
    List<String> labels = new ArrayList<>();
    List<String> groups = new ArrayList<>();
    labels.add("year");
    groups.add(db + ".V1-level1");
    if (byCause) {
      labels.add("cause");
      groups.add(db + ".V4");
    }
    if (byOrigin) {
      labels.add("hispanic_origin");
      groups.add(db + ".V17");
    }
    labels.add("race");
    groups.add(db + (singleRace ? ".V42" : ".V8"));
    if (bySex) {
      labels.add("sex");
      groups.add(db + ".V7");
    }

    String xml = CdcWonderIcd10DataProvider.template(db);
    for (int level = 1; level <= 5; level++) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "B_" + level,
          level <= groups.size() ? groups.get(level - 1) : "*None*");
    }
    if (byCause) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_ucd", db + ".V4");
    }
    // Unfiltered, D158 answers every published year, which is what is wanted; D76 overlaps it
    // from 2018 and must be cut off.
    if (!singleRace || byCause) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "F_" + db + ".V1", years);
    }
    for (int m = 1; m <= MEASURES.length; m++) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "M_" + m, db + ".M" + m);
    }
    // Age-adjusted by the direct method to the 2000 U.S. standard population (O_aar_pop 0000).
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_aar", "aar_std");
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_show_suppressed", "true");
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_show_totals", "false");

    List<JsonNode> result = CdcWonderIcd10DataProvider.query(source, db, version, xml,
        new CdcWonderIcd10DataProvider.Levels(labels.toArray(new String[0]), Arrays.asList(MEASURES)));
    TreeSet<String> returned = new TreeSet<>();
    for (JsonNode r : result) {
      int year = CdcWonderIcd10DataProvider.parseYear(r);
      returned.add(String.valueOf(year));
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("year", year);
      String origin = byOrigin
          ? CdcWonderIcd10DataProvider.requireText(r, "hispanic_origin") : ALL_ORIGINS;
      row.put("hispanic_origin", origin);
      row.put("race", CdcWonderIcd10DataProvider.requireText(r, "race"));
      row.put("sex", bySex ? CdcWonderIcd10DataProvider.requireText(r, "sex") : BOTH_SEXES);
      if (byCause) {
        CdcWonderIcd10DataProvider.putCause(row, r, db);
      } else {
        row.put("cause_113", ALL_CAUSES);
        row.put("icd_codes", null);
        row.put("hierarchy_level", 0);
        row.put("is_rankable", false);
      }
      putMeasures(row, r, ORIGIN_NOT_STATED.equals(origin));
      row.put("race_classification", singleRace ? "single" : "bridged");
      row.put("wonder_database", db);
      rows.add(row);
    }
    TreeSet<String> asked = new TreeSet<>();
    for (String year : years) {
      asked.add(year);
    }
    if (!returned.equals(asked)) {
      throw new IOException("CDC WONDER " + db + ": asked for years " + asked
          + " but received " + returned);
    }
  }

  /**
   * Deaths of 1-9 are "Suppressed"; rates are also "Unreliable" under 20 deaths. Deaths whose
   * Hispanic origin was not stated have no population, hence "Not Applicable" population and
   * rates.
   */
  private static void putMeasures(Map<String, Object> row, JsonNode r, boolean originNotStated)
      throws IOException {
    String deaths = CdcWonderIcd10DataProvider.requireText(r, "deaths");
    boolean suppressed = "Suppressed".equals(deaths);
    row.put("deaths", suppressed ? null : CdcWonderIcd10DataProvider.parseCount(deaths));
    row.put("is_suppressed", suppressed);
    String population = CdcWonderIcd10DataProvider.requireText(r, "population");
    row.put("population", originNotStated && NOT_APPLICABLE.equals(population)
        ? null : CdcWonderIcd10DataProvider.parseCount(population));
    for (String column : new String[] {"crude_rate", "age_adjusted_rate"}) {
      String rate = CdcWonderIcd10DataProvider.requireText(r, column);
      row.put(column, originNotStated && NOT_APPLICABLE.equals(rate)
          ? null : CdcWonderIcd10DataProvider.parseRate(rate));
    }
  }
}
