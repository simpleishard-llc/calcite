/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 */
package org.apache.calcite.adapter.askamerica;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The diagnostics envelope is only worth shipping if it fires on the defects that actually
 * corrupt an answer and stays quiet on the queries that are fine. A warning that never fires
 * teaches nothing; one that fires on everything is ignored within two calls, which is worse
 * than silence because it also costs the host context on every result.
 *
 * <p>These exercise the detection logic directly rather than through a live catalog, so they
 * assert on behaviour rather than on whichever tables happen to be ingested.
 */
class QuestionDiagnosticsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static ArrayNode rows(String json) {
    try {
      return (ArrayNode) MAPPER.readTree(json);
    } catch (Exception e) {
      throw new AssertionError(e);
    }
  }

  private static ArrayNode warningsOf(ObjectNode envelope) {
    return (ArrayNode) envelope.get("diagnostics").get("warnings");
  }

  private static JsonNode firstOfType(ObjectNode envelope, String type) {
    for (JsonNode w : warningsOf(envelope)) {
      if (type.equals(w.path("type").asText())) {
        return w;
      }
    }
    return null;
  }

  private static boolean hasType(ObjectNode envelope, String type) {
    return firstOfType(envelope, type) != null;
  }

  /** Fifty-one one-row-per-state records, the shape every state-grain analysis produces. */
  private static ArrayNode fiftyOneStates() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 1; i <= 51; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("state_fips", String.format("%02d", i));
      row.put("spending", 1000.0 + i);
      row.put("score", 200.0 + i);
      arr.add(row);
    }
    return arr;
  }

  // ── AC1: an uncontrolled state-level correlation says so, in one response ──

  @Test void uncontrolledStateCorrelationNamesSmallNAndTheMissingCovariate() {
    String sql = "SELECT corr(score, spending) AS r, COUNT(*) AS n "
        + "FROM edu.naep_state JOIN edu.finance_state USING (state_fips)";
    ObjectNode env = QuestionDiagnostics.forQuery(null, sql,
        rows("[{\"r\": 0.42, \"n\": 51}]"), 500);

    JsonNode smallN = firstOfType(env, "small_n");
    assertNotNull(smallN, "a 51-unit correlation must be flagged: " + env);
    assertEquals(51, smallN.get("n").asInt());

    JsonNode uncontrolled = firstOfType(env, "uncontrolled_confound");
    assertNotNull(uncontrolled, "corr() conditions on nothing and must say so: " + env);
    assertEquals("caution", uncontrolled.get("severity").asText());

    // The count came from the aggregate row, not from counting the one row returned.
    assertEquals(51, env.get("diagnostics").get("n").asInt());
  }

  @Test void aStatisticWithNoCountReportsTheCountAsUnknownRatherThanAsOne() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT corr(a, b) AS r FROM econ.series", rows("[{\"r\": 0.9}]"), 500);
    assertTrue(env.get("diagnostics").get("n").isNull(),
        "one returned row is not one observation: " + env);
    assertTrue(env.get("diagnostics").get("n_basis").asText().contains("COUNT(*)"),
        "the envelope should say how to supply the missing count");
    // Absent n is not evidence of a small sample, so small_n must not be invented.
    assertFalse(hasType(env, "small_n"));
  }

  @Test void aParkUnitRankingIsNeitherStateGrainNorSmallNNorMixedUnits() {
    String sql = "SELECT v.unit_code, u.unit_name, u.state_abbr, "
        + "SUM(v.recreation_visits) AS rec_visits_2025 "
        + "FROM lands.nps_visitation v LEFT JOIN lands.nps_units u ON u.unit_code = v.unit_code "
        + "WHERE v.visit_year = 2025 GROUP BY v.unit_code, u.unit_name, u.state_abbr "
        + "ORDER BY rec_visits_2025 DESC FETCH FIRST 10 ROWS ONLY";
    String[] states = {"NC-VA", "TN-MS-AL", "NJ-NY", "DC", "AZ", "CA", "WY-MT-ID", "CO",
        "ME TO GA 4/", "UT"};
    ArrayNode ranking = MAPPER.createArrayNode();
    for (int i = 0; i < states.length; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("unit_code", "U" + i);
      row.put("unit_name", "Unit " + i);
      row.put("state_abbr", states[i]);
      row.put("rec_visits_2025", 1000 - i);
      ranking.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null, sql, ranking, 500);
    assertFalse(hasType(env, "small_n"), env.toString());
    assertFalse(hasType(env, "mixed_unit_kinds"), env.toString());
    assertFalse(env.get("diagnostics").has("grain"), env.toString());
  }

  @Test void aStateGroupedRankingStillHasStateGrain() {
    assertEquals("state", QuestionDiagnostics.grainOf(Arrays.asList("state_abbr", "v"),
        "SELECT state_abbr, SUM(x) AS v FROM t GROUP BY state_abbr, year"));
  }

  @Test void aPlainGroupedResultCountsItsOwnRows() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips, AVG(score) AS score FROM edu.naep_state GROUP BY state_fips",
        fiftyOneStates(), 500);
    assertEquals(51, env.get("diagnostics").get("n").asInt());
    assertEquals("state", env.get("diagnostics").get("grain").asText());
    assertTrue(hasType(env, "small_n"));
  }

  @Test void aResultThatFilledItsLimitIsAFloorNotACountSoSmallNStaysQuiet() {
    ArrayNode capped = MAPPER.createArrayNode();
    for (int i = 0; i < 25; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("state_fips", String.format("%02d", i));
      capped.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips FROM econ.series", capped, 25);
    assertFalse(hasType(env, "small_n"),
        "25 rows under a limit of 25 means at least 25, not exactly 25: " + env);
    assertTrue(env.get("diagnostics").get("n_basis").asText().contains("floor"));
  }

  @Test void aGroupByThatFillsTheConnectorsCapWithNoCallerLimitIsFlaggedAsTruncated() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 500; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("transaction_date", String.format("2024-01-%03d", i));
      row.put("total", 5.0);
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT transaction_date, SUM(amount) AS total FROM fec.individual_contributions "
        + "GROUP BY transaction_date", arr, 500);

    JsonNode capWarning = firstOfType(env, "row_limit_reached");
    assertNotNull(capWarning,
        "500 of an unknown true count of dates must be flagged as truncated, not a complete "
        + "series: " + env);
    assertEquals("high", capWarning.get("severity").asText());
  }

  @Test void aCallerWrittenLimitThatHappensToMatchTheCapIsNotMisreadAsTruncation() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 500; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("transaction_date", String.format("2024-01-%03d", i));
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT transaction_date FROM fec.individual_contributions "
        + "GROUP BY transaction_date LIMIT 500", arr, 500);

    assertFalse(hasType(env, "row_limit_reached"),
        "the caller explicitly asked for exactly 500 rows, so this is not silent truncation: "
        + env);
  }

  @Test void aFullOffsetPageIsReportedAsAContinuationNotAsTruncation() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 200; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("state_fips", String.format("%03d", i));
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips FROM edu.naep_state ORDER BY state_fips", arr, 200, 400, null);

    assertFalse(hasType(env, "row_limit_reached"), "a page is not a truncated result: " + env);
    JsonNode more = firstOfType(env, "more_rows_may_follow");
    assertNotNull(more, "a full page must tell the caller how to continue: " + env);
    assertTrue(more.toString().contains("offset = 600"), more.toString());
  }

  @Test void aShortOffsetPageIsTheLastAndReportsNoContinuation() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 30; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("state_fips", String.format("%03d", i));
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips FROM edu.naep_state ORDER BY state_fips", arr, 200, 400, null);

    assertFalse(hasType(env, "more_rows_may_follow"), env.toString());
  }

  @Test void aResultUnderTheCapIsNotFlaggedAsTruncated() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 40; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("state_fips", String.format("%02d", i));
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips FROM edu.naep_state GROUP BY state_fips", arr, 500);

    assertFalse(hasType(env, "row_limit_reached"),
        "40 rows under a 500-row cap is a complete result, not a truncated one: " + env);
  }

  @Test void countyGrainWithManyUnitsDrawsNoSmallNOrGrainWarning() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 3000; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("county_fips", String.format("%05d", i));
      row.put("rate", 5.0);
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT county_fips, AVG(rate) AS rate FROM health.x GROUP BY county_fips", arr, 5000);
    assertEquals("county", env.get("diagnostics").get("grain").asText());
    assertFalse(hasType(env, "small_n"));
    assertFalse(hasType(env, "grain_mismatch"));
  }

  @Test void grainReadsTheFinestIdentifierPresentNotTheFirst() {
    assertEquals("county",
        QuestionDiagnostics.grainOf(Arrays.asList("state_fips", "county_fips", "value")));
    assertEquals("state", QuestionDiagnostics.grainOf(Arrays.asList("state_fips", "value")));
    assertNull(QuestionDiagnostics.grainOf(Arrays.asList("year", "value")));
  }

  // ── AC2: a fan-out join names the key it duplicated on ────────────────────

  @Test void partialKeyJoinIsReportedWithTheKeyAndTheDuplicationFactor() {
    // geo.counties keys on (county_fips, year) and holds one copy per TIGER vintage, so a
    // join on county_fips alone silently multiplies every downstream aggregate.
    ArrayNode joined = rows(
        "[{\"county_fips\":\"06037\",\"permits\":10},"
        + "{\"county_fips\":\"06037\",\"permits\":10},"
        + "{\"county_fips\":\"06037\",\"permits\":10},"
        + "{\"county_fips\":\"48201\",\"permits\":7},"
        + "{\"county_fips\":\"48201\",\"permits\":7}]");
    ObjectNode w = QuestionDiagnostics.detectFanout("geo.counties",
        Arrays.asList("county_fips", "year"), joined,
        Arrays.asList("county_fips", "permits"));

    assertNotNull(w, "three rows for one county is a fan-out");
    assertEquals("row_fanout", w.get("type").asText());
    assertEquals("high", w.get("severity").asText());
    assertEquals("county_fips", w.get("key").get(0).asText());
    assertEquals("year", w.get("missing_key_columns").get(0).asText());
    assertEquals(3, w.get("max_rows_per_key").asInt());
    assertEquals(2, w.get("distinct_keys").asInt());
  }

  @Test void aJoinCarryingTheWholeKeyIsNotFanout() {
    ArrayNode joined = rows(
        "[{\"county_fips\":\"06037\",\"year\":2022},"
        + "{\"county_fips\":\"06037\",\"year\":2023}]");
    assertNull(QuestionDiagnostics.detectFanout("geo.counties",
        Arrays.asList("county_fips", "year"), joined,
        Arrays.asList("county_fips", "year")),
        "one row per (county, year) is the table's own grain, not duplication");
  }

  @Test void aSingleColumnKeyCannotProduceThisDefect() {
    assertNull(QuestionDiagnostics.detectFanout("geo.state_ref",
        Collections.singletonList("state_fips"),
        rows("[{\"state_fips\":\"06\"},{\"state_fips\":\"06\"}]"),
        Collections.singletonList("state_fips")));
  }

  @Test void fanoutDetectionIsCaseInsensitiveAboutColumnNames() {
    ArrayNode joined = rows(
        "[{\"COUNTY_FIPS\":\"06037\"},{\"COUNTY_FIPS\":\"06037\"}]");
    ObjectNode w = QuestionDiagnostics.detectFanout("geo.counties",
        Arrays.asList("county_fips", "year"), joined,
        Collections.singletonList("COUNTY_FIPS"));
    assertNotNull(w, "a declared key is lowercase; the result label may not be");
    assertEquals("COUNTY_FIPS", w.get("key").get(0).asText());
  }

  @Test void distinctKeysAreCountedOnPartsNotOnConcatenation() {
    // "ab"+"c" and "a"+"bc" must stay two keys; a naive concatenation collapses them and
    // reports a fan-out where there is none.
    ArrayNode joined = rows(
        "[{\"a\":\"ab\",\"b\":\"c\"},{\"a\":\"a\",\"b\":\"bc\"}]");
    assertNull(QuestionDiagnostics.detectFanout("s.t",
        Arrays.asList("a", "b", "year"), joined, Arrays.asList("a", "b")));
  }

  // ── Pre-execution partial-key detection (critique_query) ──────────────────

  @Test void sqlNamingOnlyPartOfAMultiColumnKeyIsFlaggedBeforeItRuns() {
    ObjectNode w = QuestionDiagnostics.detectPartialKeyJoin("geo.counties",
        Arrays.asList("county_fips", "year"),
        "SELECT h.permits FROM housing.permits h "
        + "JOIN geo.counties c ON c.county_fips = h.county_fips");
    assertNotNull(w);
    assertEquals("row_fanout", w.get("type").asText());
    assertEquals("year", w.get("key_columns_not_named").get(0).asText());
  }

  @Test void sqlNamingTheWholeKeyIsNotFlagged() {
    assertNull(QuestionDiagnostics.detectPartialKeyJoin("geo.counties",
        Arrays.asList("county_fips", "year"),
        "SELECT h.permits FROM housing.permits h JOIN geo.counties c "
        + "ON c.county_fips = h.county_fips AND c.\"year\" = h.\"year\""));
  }

  @Test void aTableTheSqlNeverTouchesIsNotFlagged() {
    assertNull(QuestionDiagnostics.detectPartialKeyJoin("geo.counties",
        Arrays.asList("county_fips", "year"),
        "SELECT * FROM econ.employment WHERE state_fips = '06'"));
  }

  // ── Empty results and coverage ────────────────────────────────────────────

  @Test void anEmptyResultIsFlaggedAsCoverageNotAsZero() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM census.acs_population WHERE \"year\" = '2026'",
        MAPPER.createArrayNode(), 500);
    JsonNode w = firstOfType(env, "low_coverage");
    assertNotNull(w);
    assertEquals("high", w.get("severity").asText());
    assertTrue(w.get("note").asText().contains("not the same as a zero"));
  }

  @Test void aYearInsideTheRecordedObservedWindowIsNotFlaggedBeforeTheScanLands() {
    ArrayNode arr = rows("[{\"area_fips\":\"21177\",\"annual_avg_emplvl\":1200}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT area_fips, annual_avg_emplvl FROM econ.county_wages WHERE \"year\" = '2012'",
        arr, 500);
    for (JsonNode w : env.path("warnings")) {
      assertFalse("low_coverage".equals(w.path("type").asText()) && w.has("year"),
          "2012 is loaded for county_wages: " + w);
    }
  }

  @Test void aPartialUniverseIsReportedFromItsOwnCoverageColumn() {
    ArrayNode arr = rows(
        "[{\"state_fips\":\"06\",\"population_coverage_pct\":55.0,\"crimes\":10},"
        + "{\"state_fips\":\"48\",\"population_coverage_pct\":61.0,\"crimes\":12}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT state_fips, population_coverage_pct, crimes FROM crime.state_totals", arr, 500);
    JsonNode w = firstOfType(env, "low_coverage");
    assertNotNull(w, "a 58%-covered universe cannot support a total: " + env);
    assertEquals("population_coverage_pct", w.get("column").asText());
    assertEquals(58.0, w.get("mean_coverage").asDouble(), 0.01);
  }

  @Test void fullCoverageDrawsNoWarning() {
    ArrayNode arr = rows("[{\"population_coverage_pct\":99.0},{\"population_coverage_pct\":97.0}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT population_coverage_pct FROM crime.state_totals", arr, 500);
    assertFalse(hasType(env, "low_coverage"));
  }

  // ── History floor ─────────────────────────────────────────────────────────

  @Test void aSeriesStartingAtTheTablesFirstYearCarriesTheHistoryFloor() {
    ArrayNode arr = rows("[{\"data_year\":2010,\"e65\":19.1},{\"data_year\":2024,\"e65\":19.7}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT data_year, life_expectancy_years AS e65 FROM health.life_table_national "
        + "WHERE age = 65 ORDER BY data_year", arr, 500);
    JsonNode w = firstOfType(env, "history_floor");
    assertNotNull(w, "a series cut off by the table must say so: " + env);
    assertEquals(2010, w.get("first_year").asInt());
    assertEquals("caution", w.get("severity").asText());
    assertTrue(w.get("note").asText().contains("web_fetch the missing years"));
  }

  @Test void aSeriesTheQueryItselfStartsLaterDrawsNoHistoryFloor() {
    ArrayNode arr = rows("[{\"data_year\":2015},{\"data_year\":2024}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT data_year FROM health.life_table_national WHERE data_year >= 2015", arr, 500);
    assertFalse(hasType(env, "history_floor"), env.toString());
  }

  @Test void aSingleYearReadDrawsNoHistoryFloor() {
    ArrayNode arr = rows("[{\"data_year\":2010}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT data_year FROM health.life_table_national WHERE data_year = 2010", arr, 500);
    assertFalse(hasType(env, "history_floor"), env.toString());
  }

  @Test void aYearBeforeTheTablesFirstYearCarriesTheHistoryFloor() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM health.life_table_national WHERE data_year = 2004",
        MAPPER.createArrayNode(), 500);
    JsonNode w = firstOfType(env, "history_floor");
    assertNotNull(w, env.toString());
    assertEquals(2010, w.get("first_year").asInt());
  }

  @Test void theCoverageToolsReportTheTablesFirstYear() {
    ObjectNode describe = Catalog.coverage("health", "life_table_state");
    ObjectNode env = McpServer.tableFloorDiagnostics("health", "life_table_state", describe);
    assertEquals(2018, firstOfType(env, "history_floor").get("first_year").asInt());
    ObjectNode scanned = MAPPER.createObjectNode();
    scanned.set("declared", describe);
    scanned.set("observed", MAPPER.createObjectNode().put("status", "measured")
        .put("first_year", 2001));
    env = McpServer.tableFloorDiagnostics("health", "life_table_state", scanned);
    assertEquals(2001, firstOfType(env, "history_floor").get("first_year").asInt());
  }

  // ── Broken fields ─────────────────────────────────────────────────────────

  @Test void aShareCountColumnIsNotTreatedAsAProportion() {
    ArrayNode arr = rows("[{\"shares_transacted\":25000,\"shares_owned_after\":496787,"
        + "\"total_shares\":496787}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT shares_transacted, shares_owned_after, total_shares FROM sec.insider_transactions",
        arr, 500);
    assertEquals(null, firstOfType(env, "broken_field"), env.toString());
  }

  @Test void aComputedPercentVersusBaseIsSignedNotAProportion() {
    ArrayNode arr = rows("[{\"pct_vs_2024\":-12.5},{\"pct_vs_2024\":140.0}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT 100*(a/b-1) AS pct_vs_2024 FROM x.y", arr, 500);
    assertEquals(null, firstOfType(env, "broken_field"), env.toString());
  }

  @Test void aMarketShareOutsideZeroToOneHundredIsStillFlagged() {
    ArrayNode arr = rows("[{\"market_share\":140.0}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT market_share FROM x.y", arr, 500);
    assertNotNull(firstOfType(env, "broken_field"));
  }

  @Test void aProportionOutsideZeroToOneHundredIsFlagged() {
    ArrayNode arr = rows("[{\"poverty_pct\":14.2},{\"poverty_pct\":-3.0},{\"poverty_pct\":9.1}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT poverty_pct FROM census.acs", arr, 500);
    JsonNode w = firstOfType(env, "broken_field");
    assertNotNull(w);
    assertEquals("out_of_domain", w.get("issue").asText());
    assertEquals("poverty_pct", w.get("column").asText());
    assertEquals(1, w.get("rows_affected").asInt());
  }

  @Test void aYearOverYearChangeNamedPctMayBeNegative() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT yr, ROUND(100*(v/LAG(v) OVER (ORDER BY yr)-1),2) AS pct FROM econ.fr"
        + "ed_indicators",
        rows("[{\"pct\":-3.1},{\"pct\":140.0}]"), 500);
    assertFalse(hasType(env, "broken_field"), env.toString());
  }

  @Test void aDifferenceCarriedThroughAWithItemIsNotFlagged() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "WITH a AS (SELECT yr, AVG(value) AS v FROM econ.fred_indicators GROUP BY yr"
        + "), b AS (SELECT yr, 100*(v/LAG(v) OVER (ORDER BY yr)-1) AS p FROM a) SELECT"
        + " yr, ROUND(p,2) AS pct FROM b ORDER BY yr",
        rows("[{\"pct\":-3.1}]"), 500);
    assertFalse(hasType(env, "broken_field"), env.toString());
  }

  @Test void aDifferenceSelectedThroughAStarIsNotFlagged() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM (SELECT a - b AS pct FROM x.y) t",
        rows("[{\"pct\":-3.1}]"), 500);
    assertFalse(hasType(env, "broken_field"), env.toString());
  }

  @Test void aSubtractedCountMayBeNegative() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT t.n - u.n AS job_count FROM x.y t JOIN x.z u ON t.id = u.id",
        rows("[{\"job_count\":-40}]"), 500);
    assertFalse(hasType(env, "broken_field"), env.toString());
  }

  @Test void aLevelReadThroughASubqueryIsStillFlagged() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT ROUND(s.poverty_pct, 1) AS pct FROM (SELECT poverty_pct FROM census."
        + "acs) s",
        rows("[{\"pct\":-3.0}]"), 500);
    assertNotNull(firstOfType(env, "broken_field"), env.toString());
  }

  @Test void aDifferenceInAWindowOrderDoesNotExemptALevel() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT MAX(poverty_pct) OVER (ORDER BY year_a - year_b) AS pct FROM census."
        + "acs",
        rows("[{\"pct\":-3.0}]"), 500);
    assertNotNull(firstOfType(env, "broken_field"), env.toString());
  }

  @Test void aDifferenceInACaseConditionDoesNotExemptALevel() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT CASE WHEN a - b > 0 THEN poverty_pct ELSE 0 END AS pct FROM census.a"
        + "cs",
        rows("[{\"pct\":-3.0}]"), 500);
    assertNotNull(firstOfType(env, "broken_field"), env.toString());
  }

  @Test void anUnrelatedDifferenceDoesNotExemptALevel() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT poverty_pct, a - b AS gap FROM census.acs",
        rows("[{\"poverty_pct\":-3.0}]"), 500);
    assertNotNull(firstOfType(env, "broken_field"), env.toString());
  }

  @Test void aUnionWithALevelBranchIsStillFlagged() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT a - b AS pct FROM x.y UNION ALL SELECT poverty_pct FROM census.acs",
        rows("[{\"pct\":-3.0}]"), 500);
    assertNotNull(firstOfType(env, "broken_field"), env.toString());
  }

  @Test void engineSyntaxIsParsedAsTheServerParsesIt() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT (rate - LAG(rate) OVER (ORDER BY year))::double AS pct FROM x.y",
        rows("[{\"pct\":-3.0}]"), 500);
    assertFalse(hasType(env, "broken_field"), env.toString());
  }

  @Test void anUnparsableStatementKeepsTheWarningAndSaysWhy() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT a - b AS pct FROM x.y NOT A CLAUSE", rows("[{\"pct\":-3.0}]"), 500);
    JsonNode w = firstOfType(env, "broken_field");
    assertNotNull(w, env.toString());
    assertNotNull(w.get("computation_unchecked"), env.toString());
  }

  @Test void aPercentChangeIsLegitimatelyNegativeAndOverOneHundred() {
    ArrayNode arr = rows("[{\"pct_change\":-12.0},{\"pct_change\":340.0}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT pct_change FROM econ.series", arr, 500);
    assertFalse(hasType(env, "broken_field"),
        "flagging every percent change would make the warning noise");
  }

  @Test void aTrendPercentIsLegitimatelyNegative() {
    ArrayNode arr = rows("[{\"trend_pct\":-21.7},{\"trend_pct\":-6.2}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT trend_pct FROM crime.cde_trends", arr, 500);
    assertFalse(hasType(env, "broken_field"),
        "a year-over-year trend percentage is signed by definition");
  }

  @Test void aYearOverYearPercentIsLegitimatelyNegative() {
    ArrayNode arr = rows("[{\"yoy_pct\":-0.4},{\"yoy_pct\":-1.2}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT yoy_pct FROM econ.series", arr, 500);
    assertFalse(hasType(env, "broken_field"),
        "a signed year-over-year percentage is not a bounded proportion");
  }

  @Test void aTrusteesRatioOverOneHundredAndSignedBalanceAreNotBroken() {
    ArrayNode arr = rows("[{\"max_trust_fund_ratio_pct\":153,\"actuarial_balance_pct_payroll\":-4.55},"
        + "{\"max_trust_fund_ratio_pct\":857,\"actuarial_balance_pct_payroll\":0.13},"
        + "{\"max_trust_fund_ratio_pct\":151,\"actuarial_balance_pct_payroll\":-4.42}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM econ.social_security_trustees_projections WHERE report_year>=2025",
        arr, 500);
    assertFalse(hasType(env, "broken_field"),
        "a ratio can exceed 100 and a balance is signed; neither is a bounded proportion");
  }

  @Test void anAnnualGrowthPercentIsLegitimatelyNegative() {
    // Live 2026-12-16: World Bank "GDP growth (annual %)" columns were flagged out of domain.
    ArrayNode arr = rows("[{\"gdp_annual_pct\":-2.1,\"gdp_pc_annual_pct\":-1.4,"
        + "\"real_gdp_per_lf_annual_pct\":-0.8,\"pop_cagr\":-0.3},"
        + "{\"gdp_annual_pct\":3.0,\"gdp_pc_annual_pct\":2.2,"
        + "\"real_gdp_per_lf_annual_pct\":1.1,\"pop_cagr\":0.5}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM econ.world_indicators", arr, 500);
    assertFalse(hasType(env, "broken_field"), "an annual growth rate or CAGR is signed");
  }

  @Test void usaInAListOfCountriesIsNotARollup() {
    // Live 2026-12-16: countryiso3code AS c holding USA beside JPN, ITA... was flagged.
    ArrayNode arr = rows("[{\"c\":\"USA\",\"pop\":340},{\"c\":\"JPN\",\"pop\":124},"
        + "{\"c\":\"ITA\",\"pop\":59},{\"c\":\"DEU\",\"pop\":84}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT countryiso3code AS c, SUM(value) AS pop FROM econ.world_indicators GROUP BY 1",
        arr, 500);
    assertFalse(hasType(env, "rollup_contamination"), "USA is one country among others");
  }

  @Test void usInATwoLetterCountryListIsNotARollup() {
    ArrayNode arr = rows("[{\"cc\":\"US\"},{\"cc\":\"CA\"},{\"cc\":\"DE\"},"
        + "{\"cc\":\"FR\"},{\"cc\":\"JP\"}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null, "SELECT cc FROM t", arr, 500);
    assertFalse(hasType(env, "rollup_contamination"),
        "CA and DE are also state codes, but FR and JP make this a country list");
  }

  @Test void allOtherCropsIsAResidualLeafNotARollup() {
    ArrayNode arr = rows("[{\"commodity_name\":\"CORN\",\"p\":5},"
        + "{\"commodity_name\":\"SOYBEANS\",\"p\":4},"
        + "{\"commodity_name\":\"All Other Crops\",\"p\":2}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT commodity_name, SUM(total_premium_amount) AS p FROM ag.rma_crop_insurance GROUP BY 1",
        arr, 500);
    assertFalse(hasType(env, "rollup_contamination"), "All Other Crops is a leaf bucket");
  }

  @Test void unitedStatesBesideItsStatesIsStillARollup() {
    ArrayNode arr = rows("[{\"geo\":\"United States\",\"n\":100},"
        + "{\"geo\":\"Ohio\",\"n\":4},{\"geo\":\"Texas\",\"n\":9}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null, "SELECT geo, SUM(n) FROM t GROUP BY 1",
        arr, 500);
    assertTrue(hasType(env, "rollup_contamination"), "a national row beside states is their sum");
  }

  @Test void usBesideStatePostalCodesIsStillARollup() {
    ArrayNode arr = rows("[{\"st\":\"US\"},{\"st\":\"OH\"},{\"st\":\"TX\"},"
        + "{\"st\":\"CA\"}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null, "SELECT st FROM t", arr, 500);
    assertTrue(hasType(env, "rollup_contamination"));
  }

  @Test void anAlmostEntirelyNullColumnIsFlaggedAsUnusable() {
    ArrayNode arr = MAPPER.createArrayNode();
    for (int i = 0; i < 30; i++) {
      ObjectNode row = MAPPER.createObjectNode();
      if (i == 0) {
        row.put("income", 50000);
      } else {
        row.putNull("income");
      }
      arr.add(row);
    }
    ObjectNode env = QuestionDiagnostics.forQuery(null, "SELECT income FROM census.acs", arr, 500);
    JsonNode w = firstOfType(env, "broken_field");
    assertNotNull(w);
    assertEquals("null_dominant", w.get("issue").asText());
    assertEquals(29, w.get("null_rows").asInt());
  }

  // ── Stats-tool envelope ───────────────────────────────────────────────────

  @Test void twoNearDuplicateControlsAreReportedWithTheirCorrelation() {
    // poverty_pct and median_income as near-mirror images: each explains the other, so
    // neither gets credit and the model looks like nothing matters.
    int n = 80;
    double[][] cols = new double[n][2];
    for (int i = 0; i < n; i++) {
      cols[i][0] = i;
      cols[i][1] = -2.0 * i + 3;
    }
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM census.acs",
        Arrays.asList("poverty_pct", "median_income"), cols, n, n, 0);
    JsonNode w = firstOfType(env, "collinear_controls");
    assertNotNull(w, "r = -1.0 between two controls must be reported: " + env);
    assertEquals("poverty_pct", w.get("covariates").get(0).asText());
    assertEquals(-1.0, w.get("r").asDouble(), 1e-9);
  }

  @Test void orthogonalControlsDrawNoCollinearityWarning() {
    double[][] cols = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM census.acs",
        Arrays.asList("a", "b"), cols, 4, 4, 0);
    assertFalse(hasType(env, "collinear_controls"));
  }

  @Test void aSinglePredictorModelIsReportedAsUnconditioned() {
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM edu.naep",
        Collections.singletonList("spending"), new double[][]{{1}, {2}, {3}}, 3, 3, 0);
    assertTrue(hasType(env, "uncontrolled_confound"));
    assertTrue(hasType(env, "small_n"));
  }

  @Test void aPassedControlIsNotReportedAsUnconditioned() {
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM edu.naep",
        McpServer.withFocal("spending", Collections.singletonList("pop_growth")),
        new double[][]{{1, 5}, {2, 3}, {3, 9}}, 3, 3, 0);
    assertFalse(hasType(env, "uncontrolled_confound"));
  }

  @Test void noControlsLeavesTheFocalVariableReportedAsUnconditioned() {
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM edu.naep",
        McpServer.withFocal("spending", Collections.<String>emptyList()),
        new double[][]{{1}, {2}, {3}}, 3, 3, 0);
    assertTrue(hasType(env, "uncontrolled_confound"));
  }

  @Test void heavyNullDroppingIsReportedBecauseTheSurvivorsAreNotTheSelection() {
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM health.x",
        Arrays.asList("a", "b"), null, 400, 1000, 600);
    JsonNode w = firstOfType(env, "broken_field");
    assertNotNull(w);
    assertEquals("high", w.get("severity").asText());
    assertEquals(0.6, w.get("dropped_share").asDouble(), 1e-9);
  }

  @Test void aModestNullDropIsNotWorthAWarning() {
    ObjectNode env = QuestionDiagnostics.forExtraction("SELECT * FROM health.x",
        Arrays.asList("a", "b"), null, 990, 1000, 10);
    assertFalse(hasType(env, "broken_field"));
  }

  // ── Envelope invariants ───────────────────────────────────────────────────

  @Test void everyEnvelopeStatesThatSilenceIsNotValidity() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT 1 AS x FROM geo.state_ref", rows("[{\"x\":1}]"), 500);
    assertEquals(QuestionDiagnostics.BASIS_NOTE,
        env.get("diagnostics").get("basis").asText());
  }

  @Test void everyWarningCarriesATypeAndASeverityAHostCanRouteOn() {
    ArrayNode arr = rows("[{\"poverty_pct\":-3.0}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT corr(a, b) AS r, poverty_pct FROM census.acs", arr, 500);
    assertTrue(warningsOf(env).size() > 0);
    for (JsonNode w : warningsOf(env)) {
      String severity = w.path("severity").asText();
      assertTrue(Arrays.asList("info", "caution", "high").contains(severity),
          "unroutable severity '" + severity + "' in " + w);
      assertFalse(w.path("type").asText().isEmpty());
      assertFalse(w.path("note").asText().isEmpty());
    }
  }

  @Test void aFailedCheckSaysSoRatherThanReturningAnEmptyWarningList() {
    ObjectNode env = QuestionDiagnostics.incomplete("connection refused");
    JsonNode w = firstOfType(env, "diagnostics_incomplete");
    assertNotNull(w);
    assertEquals("connection refused", w.get("reason").asText());
    assertTrue(w.get("note").asText().contains("not a clean result"));
  }

  @Test void aRefusalNamesTheRunnableAlternative() {
    ObjectNode env = QuestionDiagnostics.forRefusal("no_pushdown", "cannot execute",
        "use fetch_aligned_series");
    assertTrue(env.get("diagnostics").get("refused").asBoolean());
    JsonNode w = firstOfType(env, "no_pushdown");
    assertNotNull(w);
    assertEquals("use fetch_aligned_series", w.get("runnable_alternative").asText());
  }

  @Test void bothStatsFailureShapesAreRecognisedAsUnevaluable() {
    // The compile shape is the live one. The stub shape can only come from an older engine
    // jar, since these aggregates now have Java implementations; both must still be typed as
    // un-runnable so a host can route on them rather than parse prose.
    String compileShape = McpServer.compactErrorMessage(new RuntimeException(
        "No applicable constructor/method found for class "
        + "DuckDBStatsFunctions$CorrUdaf.result()"));
    String stubShape = McpServer.compactErrorMessage(new UnsupportedOperationException(
        "corr is a DuckDB-only aggregate and must be pushed down to the DuckDB engine; "
        + "it has no Calcite enumerable implementation."));
    assertTrue(QuestionDiagnostics.isPushdownFailure(compileShape));
    assertTrue(QuestionDiagnostics.isPushdownFailure(stubShape));
    // Each carries its OWN underlying cause now, rather than being flattened into one
    // generic sentence that named a cause neither of them had.
    assertTrue(compileShape.contains("No applicable constructor/method"),
        "the real cause must survive, got: " + compileShape);
    assertFalse(compileShape.contains("fetch_aligned_series"),
        "that tool needs warehouse tables and is no remedy for inline data");
    assertFalse(QuestionDiagnostics.isPushdownFailure("Table 'sec.nope' not found"));
  }

  // ── Coverage and vintage, against the real catalog ────────────────────────
  //
  // The two checks below read Catalog.coverage, so a made-up table name silently turns them
  // into no-ops — the check runs, finds no declared window, and returns without a warning,
  // which looks exactly like a passing test. These use tables the catalog actually declares.
  // Discovered rather than hardcoded, because ASKAMERICA_SCHEMAS is routinely narrowed and a
  // pinned table name would make this fail for a reason unrelated to what it tests.

  /** A real schema.table with both bounds declared, plus its window. */
  private static String[] boundedTable(int skip) {
    int seen = 0;
    for (String schema : McpServer.DEFAULT_SCHEMAS.split(",")) {
      String s = schema.trim();
      for (String table : Catalog.tableNames(s)) {
        ObjectNode cov = Catalog.coverage(s, table);
        if (cov != null && cov.has("first_year") && cov.has("last_year")) {
          if (seen++ < skip) {
            continue;
          }
          return new String[]{s + "." + table,
              cov.get("first_year").asText(), cov.get("last_year").asText()};
        }
      }
    }
    return null;
  }

  @Test void aYearPastATablesDeclaredWindowIsReportedAsUnpublished() {
    String[] t = boundedTable(0);
    assertNotNull(t, "the catalog must declare at least one bounded window");
    int beyond = Integer.parseInt(t[2]) + 5;
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM " + t[0] + " WHERE \"year\" = '" + beyond + "'",
        MAPPER.createArrayNode(), 500);

    JsonNode w = null;
    for (JsonNode candidate : warningsOf(env)) {
      if ("low_coverage".equals(candidate.path("type").asText()) && candidate.has("year")) {
        w = candidate;
      }
    }
    assertNotNull(w, "a year " + beyond + " past " + t[0] + "'s window " + t[1] + "-" + t[2]
        + " must be named, not returned as an empty result: " + env);
    assertEquals(t[0], w.get("table").asText());
    assertEquals(beyond, w.get("year").asInt());
    assertEquals(Integer.parseInt(t[2]), w.get("declared_last_year").asInt());
    assertEquals("high", w.get("severity").asText(),
        "an empty result outside coverage is the case most likely to be read as a zero");
  }

  @Test void aYearInsideTheWindowDrawsNoCoverageWarningOfItsOwn() {
    // The loaded window, not the declared one: the declared end follows the calendar, so it can
    // name a year that has no rows yet.
    String[] t = loadedTable(0, true);
    assertNotNull(t);
    ArrayNode arr = rows("[{\"x\":1}]");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT x FROM " + t[0] + " WHERE \"year\" = '" + t[2] + "'", arr, 500);
    for (JsonNode w : warningsOf(env)) {
      assertFalse("low_coverage".equals(w.path("type").asText()) && w.has("year"),
          "the last loaded year is inside the window and must not be flagged: " + w);
    }
  }

  /** Like boundedTable, but the window is the loaded one (observed, else declared). */
  private static String[] loadedTable(int skip, boolean observedOnly) {
    int seen = 0;
    for (String schema : McpServer.DEFAULT_SCHEMAS.split(",")) {
      String s = schema.trim();
      for (String table : Catalog.tableNames(s)) {
        ObjectNode cov = Catalog.coverage(s, table);
        int[] w = QuestionDiagnostics.loadedWindow(cov);
        if (w != null && (!observedOnly || cov.has("observed_first_year"))) {
          if (seen++ < skip) {
            continue;
          }
          return new String[]{s + "." + table, String.valueOf(w[0]), String.valueOf(w[1])};
        }
      }
    }
    return null;
  }

  @Test void aTableWithRecordedCoverageReportsItsLoadedYearsNotItsDeclaredOnes() {
    String[] t = null;
    for (int skip = 0; skip < 2000; skip++) {
      String[] c = loadedTable(skip, true);
      if (c == null) {
        break;
      }
      ObjectNode cov = Catalog.coverage(c[0].split("\\.")[0], c[0].split("\\.")[1]);
      if (cov.has("last_year")
          && cov.get("last_year").asInt() != cov.get("observed_last_year").asInt()) {
        t = c;
        break;
      }
    }
    assertNotNull(t, "the catalog must hold a table whose observed window differs from declared");
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT x FROM " + t[0], rows("[{\"x\":1}]"), 500);
    assertEquals(t[1] + "-" + t[2],
        env.get("diagnostics").path("vintage").path("tables").path(t[0]).asText(), "" + env);
  }

  @Test void theVintageBlockCarriesTheDeclaredWindowOfEveryTableNamed() {
    String[] t = loadedTable(0, false);
    assertNotNull(t);
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT x FROM " + t[0], rows("[{\"x\":1}]"), 500);
    JsonNode tables = env.get("diagnostics").path("vintage").path("tables");
    assertEquals(t[1] + "-" + t[2], tables.path(t[0]).asText(),
        "a caller cannot tell an empty result from an unpublished period without this: " + env);
  }

  @Test void joiningTwoTablesWithDifferentWindowsReportsTheMisalignment() {
    String[] a = loadedTable(0, false);
    assertNotNull(a);
    String[] b = null;
    for (int skip = 1; skip < 400 && b == null; skip++) {
      String[] candidate = loadedTable(skip, false);
      if (candidate == null) {
        break;
      }
      if (!candidate[1].equals(a[1]) || !candidate[2].equals(a[2])) {
        b = candidate;
      }
    }
    assertNotNull(b, "the catalog must declare two tables with differing windows");

    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM " + a[0] + " x JOIN " + b[0] + " y ON x.state_fips = y.state_fips",
        rows("[{\"x\":1}]"), 500);
    JsonNode w = firstOfType(env, "vintage_misalignment");
    assertNotNull(w, "joining " + a[0] + " (" + a[1] + "-" + a[2] + ") to " + b[0]
        + " (" + b[1] + "-" + b[2] + ") spans different periods: " + env);
    JsonNode windows = w.get("windows");
    assertEquals(a[1] + "-" + a[2], windows.path(a[0]).asText());
    assertEquals(b[1] + "-" + b[2], windows.path(b[0]).asText());
  }

  @Test void aSingleTableQueryIsNeverMisalignedWithItself() {
    String[] t = boundedTable(0);
    assertNotNull(t);
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT x FROM " + t[0], rows("[{\"x\":1}]"), 500);
    assertFalse(hasType(env, "vintage_misalignment"),
        "misalignment needs two windows to disagree");
  }

  // ── SQL surface reading ───────────────────────────────────────────────────

  @Test void referencedTablesSkipsMetaSchemas() {
    java.util.Set<String> refs = QuestionDiagnostics.referencedTables(
        "SELECT * FROM information_schema.columns c JOIN sec.filing_metadata f ON true");
    assertEquals(Collections.singleton("sec.filing_metadata"), refs);
  }

  @Test void yearLiteralsAreReadOutOfTheSql() {
    assertEquals(new java.util.LinkedHashSet<>(Arrays.asList(2019, 2023)),
        QuestionDiagnostics.yearLiterals(
            "SELECT * FROM econ.x WHERE \"year\" BETWEEN '2019' AND '2023'"));
  }

  @Test void yearListAndComparisonPredicatesAreRead() {
    assertEquals(new java.util.LinkedHashSet<>(Arrays.asList(2001, 2005, 2010)),
        QuestionDiagnostics.yearLiterals(
            "SELECT * FROM econ.x WHERE fiscal_year IN (2001, 2005) AND data_year >= 2010"));
  }

  @Test void aFourDigitCodeOnANonYearColumnIsNotReadAsAYear() {
    assertTrue(QuestionDiagnostics.yearLiterals(
        "SELECT * FROM bea.sainc WHERE line_code = '2000' AND geo_fips = '2005'").isEmpty());
  }

  @Test void aBareNumberThatIsNotAYearIsNotReadAsOne() {
    List<Integer> years = new java.util.ArrayList<>(
        QuestionDiagnostics.yearLiterals("SELECT * FROM econ.x WHERE amount > 150000"));
    assertTrue(years.isEmpty(), "found " + years);
  }

  @Test void bivariateAggregatesAreRecognisedRegardlessOfSpacing() {
    assertTrue(QuestionDiagnostics.bivariateAssociation("SELECT CORR (a,b) FROM t"));
    assertTrue(QuestionDiagnostics.bivariateAssociation("select regr_slope(y,x) from t"));
    assertFalse(QuestionDiagnostics.bivariateAssociation("SELECT AVG(a) FROM t"));
    // A column merely named like an aggregate is not a call to one.
    assertFalse(QuestionDiagnostics.bivariateAssociation("SELECT corr_id FROM t"));
  }

  // ── A year pinned well behind a table's latest loaded year ──

  private static com.fasterxml.jackson.databind.node.ArrayNode stalePins(String sql,
      Map<String, Integer> latest) {
    com.fasterxml.jackson.databind.node.ArrayNode w =
        new com.fasterxml.jackson.databind.ObjectMapper().createArrayNode();
    QuestionDiagnostics.staleYearPin(sql, latest, w);
    return w;
  }

  @Test void q163ShapePinnedTo2022WarnsPerTableWithItsLatestYear() {
    Map<String, Integer> latest = new java.util.LinkedHashMap<>();
    latest.put("housing.cfpb_mortgage_performance", 2026);
    latest.put("housing.hmda_lar", 2025);
    latest.put("census.acs_veterans_employment", 2024);
    String sql = "SELECT 1 FROM housing.hmda_lar h "
        + "JOIN housing.cfpb_mortgage_performance c ON c.fips = h.fips AND c.year = 2022 "
        + "JOIN census.acs_veterans_employment v ON v.fips = h.fips AND v.year = 2022 "
        + "WHERE h.activity_year = 2022";
    com.fasterxml.jackson.databind.node.ArrayNode w = stalePins(sql, latest);
    assertEquals(3, w.size());
    assertEquals("stale_year_pin", w.get(0).path("type").asText());
    assertEquals(2026, w.get(0).path("latest_year").asInt());
    assertEquals(2025, w.get(1).path("latest_year").asInt());
    assertEquals(2024, w.get(2).path("latest_year").asInt());
    assertEquals(2022, w.get(2).path("pinned_year").asInt());
    assertTrue(w.get(0).path("note").asText().contains("MUST state why"));
  }

  @Test void yearOneBehindOrLowerBoundOnlyDoesNotWarn() {
    Map<String, Integer> latest = new java.util.LinkedHashMap<>();
    latest.put("housing.hmda_lar", 2025);
    assertEquals(0, stalePins("SELECT 1 FROM housing.hmda_lar WHERE activity_year = 2024",
        latest).size());
    assertEquals(0, stalePins("SELECT 1 FROM housing.hmda_lar WHERE activity_year >= 2018",
        latest).size());
    assertEquals(1, stalePins("SELECT 1 FROM housing.hmda_lar WHERE activity_year <= 2022",
        latest).size());
    assertEquals(0, stalePins("SELECT 1 FROM housing.hmda_lar WHERE activity_year "
        + "BETWEEN 2020 AND 2025", latest).size());
  }

  // ── Bare tickers on sec.stock_prices ──────────────────────────────────────

  @Test void bareTickerNamesTheSuffixedFormInsteadOfReadingAsAGap() {
    String sql = "SELECT * FROM sec.stock_prices WHERE ticker = 'NVDA' "
        + "AND \"date\" >= '2026-09-10'";
    ObjectNode env = QuestionDiagnostics.forQuery(null, sql, rows("[]"), 500);

    JsonNode w = firstOfType(env, "literal_format");
    assertNotNull(w, env.toString());
    assertEquals("NVDA.US", w.path("use_instead").path("NVDA").asText());
    assertFalse(hasType(env, "low_coverage"), env.toString());
  }

  @Test void everyBareTickerInAListIsMappedThroughAliasAndFunction() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT p.ticker, p.close FROM sec.stock_prices AS p "
        + "WHERE p.ticker IN ('NVDA', 'brk.b') OR UPPER(p.ticker) = 'AAPL'",
        rows("[]"), 500);

    JsonNode use = firstOfType(env, "literal_format").path("use_instead");
    assertEquals("NVDA.US", use.path("NVDA").asText());
    assertEquals("BRK-B.US", use.path("brk.b").asText());
    assertEquals("AAPL.US", use.path("AAPL").asText());
  }

  @Test void partlyBareListKeepsTheEmptyResultWarning() {
    ObjectNode env = QuestionDiagnostics.forQuery(null,
        "SELECT * FROM sec.stock_prices WHERE ticker IN ('NVDA', 'AAPL.US')", rows("[]"), 500);

    assertTrue(hasType(env, "literal_format"), env.toString());
    assertTrue(hasType(env, "low_coverage"), env.toString());
  }

  @Test void suffixedPatternsAndNegationsAreNotFlagged() {
    String[] fine = {
        "SELECT * FROM sec.stock_prices WHERE ticker = 'NVDA.US'",
        "SELECT * FROM sec.stock_prices WHERE ticker IN ('NVDA.US', 'AAPL.US')",
        "SELECT * FROM sec.stock_prices WHERE ticker LIKE 'NVDA%'",
        "SELECT * FROM sec.stock_prices WHERE ticker <> 'NVDA'",
        "SELECT * FROM sec.stock_prices WHERE ticker NOT IN ('NVDA')",
        "SELECT * FROM sec.stock_prices WHERE REPLACE(ticker, '.US', '') = 'NVDA'",
        "SELECT * FROM sec.filing_metadata WHERE ticker = 'NVDA'",
    };
    for (String sql : fine) {
      assertFalse(hasType(QuestionDiagnostics.forQuery(null, sql, rows("[]"), 500),
          "literal_format"), sql);
    }
  }

  @Test void bareTickerOnAnotherJoinedTableIsNotAttributedToPrices() {
    String[] otherTable = {
        "SELECT p.close FROM sec.stock_prices p JOIN ref.figi_instruments f "
            + "ON REPLACE(p.ticker, '.US', '') = f.ticker WHERE f.ticker = 'NVDA'",
        "SELECT close FROM sec.stock_prices WHERE cik IN "
            + "(SELECT cik FROM sec.filing_metadata WHERE ticker = 'NVDA')",
    };
    for (String sql : otherTable) {
      assertFalse(hasType(QuestionDiagnostics.forQuery(null, sql, rows("[]"), 500),
          "literal_format"), sql);
    }
  }
}
