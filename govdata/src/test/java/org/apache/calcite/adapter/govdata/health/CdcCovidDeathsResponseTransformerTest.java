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

import org.apache.calcite.adapter.file.etl.RequestContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link CdcCovidDeathsResponseTransformer}. */
@Tag("unit")
class CdcCovidDeathsResponseTransformerTest {
  private final CdcCovidDeathsResponseTransformer transformer =
      new CdcCovidDeathsResponseTransformer();

  private static RequestContext context(String type) {
    return RequestContext.builder()
        .url("https://data.cdc.gov/resource/x.json")
        .dimensionValues(Collections.singletonMap("type", type))
        .build();
  }

  private static Map<String, Object> rateRecord(String jurisdiction, String group) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("data_as_of", "2026-09-17T00:00:00.000");
    r.put("jurisdiction_residence", jurisdiction);
    r.put("group", group);
    r.put("data_period_start", "2020-01-01T00:00:00.000");
    r.put("data_period_end", "2025-12-27T00:00:00.000");
    return r;
  }

  private Map<String, Object> rates(String jurisdiction, String group) {
    Map<String, Object> row = rateRecord(jurisdiction, group);
    transformer.transformRecord(row, context("cdc_covid_death_rates_state"));
    return row;
  }

  @Test void mapsStateCumulativeRow() {
    Map<String, Object> row = rateRecord("Hawaii", "total");
    row.put("covid_deaths", "2352");
    row.put("crude_covid_rate", "163.2");
    row.put("aa_covid_rate", "116.2");
    transformer.transformRecord(row, context("cdc_covid_death_rates_state"));

    assertEquals("15", row.get("state_fips"));
    assertEquals("state", row.get("geo_level"));
    assertEquals("cumulative", row.get("period_type"));
    assertEquals("2025-12-27", row.get("period_end"));
    assertEquals("2352", row.get("covid_deaths"));
    assertEquals("163.2", row.get("crude_rate"));
    assertEquals("116.2", row.get("age_adjusted_rate"));
  }

  @Test void suppressedValuesStayNull() {
    Map<String, Object> row = rates("Wyoming", "weekly");

    assertNull(row.get("covid_deaths"));
    assertNull(row.get("age_adjusted_rate"));
  }

  @Test void wholeNewYorkCarriesTheStateFips() {
    Map<String, Object> whole = rates("New York and New York City", "total");
    assertEquals("36", whole.get("state_fips"));
    assertEquals("New York", whole.get("state_name"));
    assertEquals("state", whole.get("geo_level"));

    Map<String, Object> upstate = rates("New York", "total");
    assertNull(upstate.get("state_fips"));
    assertEquals("partial_state", upstate.get("geo_level"));

    assertEquals("city", rates("New York City", "total").get("geo_level"));
    assertEquals("hhs_region", rates("Region 4", "total").get("geo_level"));
    assertEquals("national", rates("United States", "total").get("geo_level"));
  }

  @Test void mapsWeeklyOccurrenceRow() {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("data_as_of", "2026-12-03T00:00:00.000");
    row.put("week_ending_date", "2021-01-02T00:00:00.000");
    row.put("state", "District of Columbia");
    row.put("mmwr_week", "53");
    row.put("total_deaths", "180");
    transformer.transformRecord(row, context("cdc_covid_deaths_weekly_state"));

    assertEquals("11", row.get("state_fips"));
    assertEquals("2021-01-02", row.get("week_ending_date"));
    assertEquals("180", row.get("total_deaths"));
    assertNull(row.get("covid_deaths"));
  }

  @Test void rejectsUnknownJurisdictionAndGroup() {
    assertThrows(IllegalStateException.class, () -> rates("Atlantis", "total"));
    assertThrows(IllegalStateException.class, () -> rates("Ohio", "monthly"));
  }
}
