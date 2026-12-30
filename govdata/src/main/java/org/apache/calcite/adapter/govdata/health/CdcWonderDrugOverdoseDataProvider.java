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
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * DataProvider for {@code cdc_wonder_drug_overdose_deaths_by_drug_class}: national drug
 * overdose deaths and death rates by year and drug class, 1999 onward.
 *
 * <p>This is the NCHS definition of a drug overdose death by drug: the underlying cause is drug
 * poisoning (ICD-10 X40-X44, X60-X64, X85, Y10-Y14) and the drug class is a T code listed
 * anywhere among the death's multiple causes. A death naming several drugs counts in each of
 * their classes, so classes overlap.
 *
 * <p>Years through 2017 come from D77 (bridged race) and 2018 onward from D157 (single race).
 * Each class is its own request with one T code. WONDER combines several multiple-cause codes
 * with AND, never OR (T40.0 through T40.6 together return only deaths naming all of them), and
 * counts a death naming two codes of a union twice if summed, so a class spanning several T
 * codes, such as any opioid, cannot be asked for and is not offered.
 *
 * <p>Request pacing, block handling and raw caching are those of
 * {@link CdcWonderIcd10DataProvider}.
 */
public class CdcWonderDrugOverdoseDataProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CdcWonderDrugOverdoseDataProvider.class);

  static final String ALL_OVERDOSES = "All drug overdose deaths";

  /** Underlying causes that make a death a drug overdose death. */
  private static final String[] OVERDOSE_UNDERLYING_CAUSES = {
      "X40", "X41", "X42", "X43", "X44", "X60", "X61", "X62", "X63", "X64", "X85",
      "Y10", "Y11", "Y12", "Y13", "Y14"};

  /** Drug class to the multiple-cause T codes that define it; the total has none. */
  static final Map<String, List<String>> DRUG_CLASSES;

  static {
    Map<String, List<String>> m = new LinkedHashMap<>();
    // First, so that every class can be checked against it.
    m.put(ALL_OVERDOSES, Collections.<String>emptyList());
    m.put("Synthetic opioids other than methadone", Arrays.asList("T40.4"));
    m.put("Heroin", Arrays.asList("T40.1"));
    m.put("Natural and semisynthetic opioids", Arrays.asList("T40.2"));
    m.put("Methadone", Arrays.asList("T40.3"));
    m.put("Other and unspecified narcotics", Arrays.asList("T40.6"));
    m.put("Cocaine", Arrays.asList("T40.5"));
    m.put("Psychostimulants with abuse potential", Arrays.asList("T43.6"));
    m.put("Benzodiazepines", Arrays.asList("T42.4"));
    DRUG_CLASSES = Collections.unmodifiableMap(m);
  }

  private static final String[] MEASURES =
      {"deaths", "population", "crude_rate", "age_adjusted_rate"};
  /** Above any year's overdose deaths, far below the all-cause total of millions. */
  private static final long MAX_OVERDOSE_DEATHS = 500_000L;

  private final CdcWonderIcd10DataProvider.Transport transport;

  public CdcWonderDrugOverdoseDataProvider() {
    this.transport = null;
  }

  CdcWonderDrugOverdoseDataProvider(CdcWonderIcd10DataProvider.Transport transport) {
    this.transport = transport;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    CdcWonderIcd10DataProvider.Transport t = transport;
    if (t == null) {
      String baseUrl = config.getSource() != null ? config.getSource().getUrl() : null;
      if (baseUrl == null || baseUrl.isEmpty()) {
        throw new IOException(
            "CDC WONDER drug overdose: source.url (datarequest base) is required");
      }
      t = new CdcWonderIcd10DataProvider.WonderTransport(baseUrl);
    }
    List<Map<String, Object>> rows =
        fetchRows(new CdcWonderIcd10DataProvider.Source(t, rawCache));
    for (Map<String, Object> row : rows) {
      row.put("type", variables.get("type"));
    }
    LOGGER.info("CDC WONDER drug overdose: {} rows for {}", rows.size(), config.getName());
    return rows.iterator();
  }

  static List<Map<String, Object>> fetchRows(CdcWonderIcd10DataProvider.Source source)
      throws IOException {
    TreeSet<Integer> bridged = new TreeSet<>();
    for (int year = CdcWonderIcd10DataProvider.FIRST_YEAR;
        year < CdcWonderIcd10DataProvider.FIRST_SINGLE_RACE_YEAR; year++) {
      bridged.add(year);
    }
    TreeSet<Integer> single = CdcWonderIcd10DataProvider.singleRaceYears(source, "D157");

    List<Map<String, Object>> rows = new ArrayList<>();
    Map<Integer, Long> totals = new LinkedHashMap<>();
    for (Map.Entry<String, List<String>> drugClass : DRUG_CLASSES.entrySet()) {
      request(source, "D77", CdcWonderIcd10DataProvider.CLOSED_DATABASE, bridged, drugClass,
          totals, rows);
      request(source, "D157", CdcWonderIcd10DataProvider.vintage(single), single, drugClass,
          totals, rows);
    }
    return rows;
  }

  private static void request(CdcWonderIcd10DataProvider.Source source, String db,
      String version, TreeSet<Integer> years, Map.Entry<String, List<String>> drugClass,
      Map<Integer, Long> totals, List<Map<String, Object>> rows) throws IOException {
    String name = drugClass.getKey();
    List<String> codes = drugClass.getValue();

    String xml = CdcWonderIcd10DataProvider.template(db);
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "B_2", "*None*");
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "F_" + db + ".V2",
        OVERDOSE_UNDERLYING_CAUSES);
    if (!codes.isEmpty()) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "V_" + db + ".V13",
          codes.toArray(new String[0]));
    }
    // D77 runs to 2020 and must be cut off at 2017; D157 answers every published year.
    if ("D77".equals(db)) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "F_D77.V1",
          CdcWonderIcd10DataProvider.years(years.first(), years.last()));
    }
    for (int m = 1; m <= MEASURES.length; m++) {
      xml = CdcWonderIcd10DataProvider.setParameter(xml, "M_" + m, db + ".M" + m);
    }
    // Age-adjusted by the direct method to the 2000 U.S. standard population (O_aar_pop 0000).
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_aar", "aar_std");
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_show_suppressed", "true");
    xml = CdcWonderIcd10DataProvider.setParameter(xml, "O_show_totals", "false");

    List<JsonNode> result = CdcWonderIcd10DataProvider.query(source, db, version, xml,
        new CdcWonderIcd10DataProvider.Levels(new String[] {"year"}, Arrays.asList(MEASURES)));
    TreeSet<Integer> returned = new TreeSet<>();
    for (JsonNode r : result) {
      int year = CdcWonderIcd10DataProvider.parseYear(r);
      returned.add(year);
      // Every class has well over 9 deaths nationally in every year, so none is suppressed.
      long deaths = CdcWonderIcd10DataProvider.parseCount(
          CdcWonderIcd10DataProvider.requireText(r, "deaths"));
      // WONDER ignores a filter it does not recognize and answers with unfiltered counts.
      if (codes.isEmpty()) {
        if (deaths > MAX_OVERDOSE_DEATHS) {
          throw new IOException("CDC WONDER " + db + ": " + year + " returned " + deaths
              + " drug overdose deaths; the underlying-cause filter was not applied");
        }
        totals.put(year, deaths);
      } else {
        Long total = totals.get(year);
        if (total == null || deaths >= total) {
          throw new IOException("CDC WONDER " + db + ": " + name + " " + year + " returned "
              + deaths + " of " + total + " drug overdose deaths; the drug filter was not"
              + " applied");
        }
      }
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("year", year);
      row.put("drug_class", name);
      row.put("icd_codes", codes.isEmpty() ? null : String.join(", ", codes));
      row.put("deaths", deaths);
      row.put("population", CdcWonderIcd10DataProvider.parseCount(
          CdcWonderIcd10DataProvider.requireText(r, "population")));
      row.put("crude_rate", CdcWonderIcd10DataProvider.parseRate(
          CdcWonderIcd10DataProvider.requireText(r, "crude_rate")));
      row.put("age_adjusted_rate", CdcWonderIcd10DataProvider.parseRate(
          CdcWonderIcd10DataProvider.requireText(r, "age_adjusted_rate")));
      row.put("wonder_database", db);
      rows.add(row);
    }
    if (!returned.equals(years)) {
      throw new IOException("CDC WONDER " + db + ": " + name + ": asked for years " + years
          + " but received " + returned);
    }
  }
}
