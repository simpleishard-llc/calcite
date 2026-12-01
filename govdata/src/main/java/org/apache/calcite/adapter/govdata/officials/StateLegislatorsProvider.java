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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DataProvider for {@code officials.state_legislators}: the Open States "current legislators" CSV
 * of each of the 50 state legislatures (data.openstates.org/people/current/{state}.csv, CC0).
 *
 * <p>All 50 files are read in one fetch, so the snapshot is replaced as a whole or not at all. The
 * files are not read through the raw cache: their URLs never change, and the cache is validated by
 * existence alone. The parse is strict: the header must carry exactly the published columns, a
 * state file with no rows fails the fetch, and an unrecognised chamber or gender fails it.
 */
public class StateLegislatorsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(StateLegislatorsProvider.class);

  static final String TABLE = "state_legislators";
  static final String URL_PREFIX = "https://data.openstates.org/people/current/";
  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final long BACKOFF_MS = 5_000L;

  static final String[] HEADERS = {"id", "name", "current_party", "current_district",
      "current_chamber", "given_name", "family_name", "gender", "email", "biography", "birth_date",
      "death_date", "image", "links", "sources", "capitol_address", "capitol_voice",
      "capitol_fax", "district_address", "district_voice", "district_fax", "twitter", "youtube",
      "instagram", "facebook", "wikidata"};

  /** Postal code, FIPS code and name of the 50 states. */
  static final String[][] STATES = {
      {"AL", "01", "Alabama"}, {"AK", "02", "Alaska"}, {"AZ", "04", "Arizona"},
      {"AR", "05", "Arkansas"}, {"CA", "06", "California"}, {"CO", "08", "Colorado"},
      {"CT", "09", "Connecticut"}, {"DE", "10", "Delaware"}, {"FL", "12", "Florida"},
      {"GA", "13", "Georgia"}, {"HI", "15", "Hawaii"}, {"ID", "16", "Idaho"},
      {"IL", "17", "Illinois"}, {"IN", "18", "Indiana"}, {"IA", "19", "Iowa"},
      {"KS", "20", "Kansas"}, {"KY", "21", "Kentucky"}, {"LA", "22", "Louisiana"},
      {"ME", "23", "Maine"}, {"MD", "24", "Maryland"}, {"MA", "25", "Massachusetts"},
      {"MI", "26", "Michigan"}, {"MN", "27", "Minnesota"}, {"MS", "28", "Mississippi"},
      {"MO", "29", "Missouri"}, {"MT", "30", "Montana"}, {"NE", "31", "Nebraska"},
      {"NV", "32", "Nevada"}, {"NH", "33", "New Hampshire"}, {"NJ", "34", "New Jersey"},
      {"NM", "35", "New Mexico"}, {"NY", "36", "New York"}, {"NC", "37", "North Carolina"},
      {"ND", "38", "North Dakota"}, {"OH", "39", "Ohio"}, {"OK", "40", "Oklahoma"},
      {"OR", "41", "Oregon"}, {"PA", "42", "Pennsylvania"}, {"RI", "44", "Rhode Island"},
      {"SC", "45", "South Carolina"}, {"SD", "46", "South Dakota"}, {"TN", "47", "Tennessee"},
      {"TX", "48", "Texas"}, {"UT", "49", "Utah"}, {"VT", "50", "Vermont"},
      {"VA", "51", "Virginia"}, {"WA", "53", "Washington"}, {"WV", "54", "West Virginia"},
      {"WI", "55", "Wisconsin"}, {"WY", "56", "Wyoming"}};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String[] state : STATES) {
      String url = URL_PREFIX + state[0].toLowerCase(Locale.ROOT) + ".csv";
      try (InputStream in = ResumableHttpStream.open(TABLE, USER_AGENT, url, BACKOFF_MS);
           BufferedReader reader = new BufferedReader(
               new InputStreamReader(in, StandardCharsets.UTF_8))) {
        rows.addAll(parse(reader, state));
      }
    }
    LOGGER.info("state_legislators: {} rows from {} states", Integer.valueOf(rows.size()),
        Integer.valueOf(STATES.length));
    return rows.iterator();
  }

  /** Parses one state's CSV; {@code state} is a row of {@link #STATES}. */
  static List<Map<String, Object>> parse(BufferedReader reader, String[] state)
      throws IOException {
    String table = TABLE + " " + state[0];
    Map<String, Integer> idx = ElectionResultsSupport.header(reader, table, HEADERS);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int line = 1;
    String record;
    while ((record = CsvRecordReader.readRecord(reader)) != null) {
      line++;
      if (record.trim().isEmpty()) {
        continue;
      }
      List<String> f = ElectionResultsSupport.fields(record, HEADERS.length, table, line);
      String chamber = ElectionResultsSupport.required(f, idx, "current_chamber", table, line);
      if (!chamber.equals("upper") && !chamber.equals("lower")
          && !chamber.equals("legislature")) {
        throw new IOException(table + " line " + line + ": current_chamber '" + chamber
            + "' is not upper, lower or legislature");
      }
      String gender = ElectionResultsSupport.optional(f, idx, "gender", null);
      if (gender != null && !gender.equals("Female") && !gender.equals("Male")
          && !gender.equals("X")) {
        throw new IOException(table + " line " + line + ": gender '" + gender
            + "' is not Female, Male, X or empty");
      }
      String party = ElectionResultsSupport.required(f, idx, "current_party", table, line);

      Map<String, Object> m = new LinkedHashMap<String, Object>();
      m.put("person_id", ElectionResultsSupport.required(f, idx, "id", table, line));
      m.put("state_fips", state[1]);
      m.put("state_postal", state[0]);
      m.put("state_name", state[2]);
      m.put("chamber", chamber);
      m.put("district", ElectionResultsSupport.required(f, idx, "current_district", table, line));
      m.put("full_name", ElectionResultsSupport.required(f, idx, "name", table, line));
      m.put("given_name", ElectionResultsSupport.optional(f, idx, "given_name", null));
      m.put("family_name", ElectionResultsSupport.optional(f, idx, "family_name", null));
      m.put("party_published", party);
      m.put("party_major", majorParty(party));
      m.put("gender", gender);
      m.put("birth_date", ElectionResultsSupport.optional(f, idx, "birth_date", null));
      rows.add(m);
    }
    if (rows.isEmpty()) {
      throw new IOException(table + ": no data rows");
    }
    return rows;
  }

  /**
   * D, R or OTHER from the published party. A fusion label ("Democratic/Working Families",
   * "Republican/Conservative") counts as its first-listed party; Minnesota's
   * Democratic-Farmer-Labor is the Democratic Party.
   */
  static String majorParty(String party) {
    int slash = party.indexOf('/');
    String first = slash < 0 ? party : party.substring(0, slash);
    if (first.equals("Democratic") || first.equals("Democratic-Farmer-Labor")) {
      return "D";
    }
    if (first.equals("Republican")) {
      return "R";
    }
    return "OTHER";
  }
}
