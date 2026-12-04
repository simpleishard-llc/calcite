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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link BdsFirmCharacteristicsTransformer}. Rows are copied from the Census
 * 2023 vintage files bds2023_fa_fz.csv and bds2023_st_fz.csv.
 */
@Tag("unit")
class BdsFirmCharacteristicsTransformerTest {

  private static final String MEASURES =
      "firms,estabs,emp,denom,estabs_entry,estabs_entry_rate,estabs_exit,estabs_exit_rate,"
          + "job_creation,job_creation_births,job_creation_continuers,job_creation_rate_births,"
          + "job_creation_rate,job_destruction,job_destruction_deaths,job_destruction_continuers,"
          + "job_destruction_rate_deaths,job_destruction_rate,net_job_creation,"
          + "net_job_creation_rate,reallocation_rate,firmdeath_firms,firmdeath_estabs,"
          + "firmdeath_emp";

  private static final String US_AGE_BY_SIZE =
      "year,fage,fsize," + MEASURES + "\n"
          + "1978,a) 0,a) 1 to 4,433940,436161,1143620,571822,436161,199.998,X,X,1143621,"
          + "1143620,X,199.996,199.996,X,X,X,X,X,1143598,199.992,X,X,X,X\n"
          + "2023,l) Left Censored,j) 10000+,771,569615,28817870,28503454,30440,5.345,30235,"
          + "5.309,2821295,647296,2173999,2.271,9.898,2209083,553218,1655865,1.941,7.750,"
          + "612212,2.148,15.500,0,0,0\n";

  private static final String STATE_SIZE =
      "year,st,fsize," + MEASURES + "\n"
          + "2023,01,h) 2500 to 4999,505,2534,125181,122983,134,5.329,95,3.778,12253,1891,"
          + "10362,1.538,9.963,7987,2338,5649,1.901,6.494,4266,3.469,12.989,D,D,D\n";

  private static JsonNode transform(String csv, String file) throws IOException {
    Map<String, String> dims = new HashMap<String, String>();
    dims.put("bds_file", file);
    dims.put("bds_vintage", "2023");
    RequestContext context = RequestContext.builder()
        .url("https://www2.census.gov/bds2023_" + file + ".csv")
        .dimensionValues(dims)
        .build();
    return new ObjectMapper().readTree(
        new BdsFirmCharacteristicsTransformer().transform(csv, context));
  }

  @Test void nationalAgeBySizeRows() throws IOException {
    JsonNode rows = transform(US_AGE_BY_SIZE, "fa_fz");
    assertEquals(2, rows.size());
    JsonNode startup = rows.get(0);
    assertEquals(1978, startup.get("year").asInt());
    assertEquals("national", startup.get("geography").asText());
    assertTrue(startup.get("state").isNull());
    assertEquals("firm_age_by_size", startup.get("breakdown").asText());
    assertEquals("0", startup.get("firm_age").asText());
    assertEquals(0, startup.get("firm_age_max").asInt());
    assertEquals("1 to 4", startup.get("firm_size").asText());
    assertEquals(4, startup.get("firm_size_max").asInt());
    assertEquals(1143621L, startup.get("job_creation").asLong());
    // X (structurally missing) is NULL, not zero.
    assertTrue(startup.get("job_destruction").isNull());
    assertTrue(startup.get("reallocation_rate").isNull());

    JsonNode old = rows.get(1);
    assertEquals("Left Censored", old.get("firm_age").asText());
    assertTrue(old.get("firm_age_min").isNull());
    assertEquals(10000, old.get("firm_size_min").asInt());
    assertTrue(old.get("firm_size_max").isNull());
    // A published zero stays zero.
    assertEquals(0L, old.get("firm_deaths").asLong());
  }

  @Test void stateSizeRows() throws IOException {
    JsonNode row = transform(STATE_SIZE, "st_fz").get(0);
    assertEquals("state", row.get("geography").asText());
    assertEquals("01", row.get("state").asText());
    assertEquals("firm_size", row.get("breakdown").asText());
    assertEquals("all", row.get("firm_age").asText());
    assertEquals("2500 to 4999", row.get("firm_size").asText());
    assertEquals(12253L, row.get("job_creation").asLong());
    assertEquals(9.963, row.get("job_creation_rate").asDouble(), 1e-9);
    // D (disclosure suppression) is NULL, not zero.
    assertTrue(row.get("firm_deaths").isNull());
    assertEquals("2023", row.get("vintage").asText());
  }

  @Test void unknownCellValueFails() {
    String bad = STATE_SIZE.replace("12253", "(Z)");
    assertThrows(NumberFormatException.class, () -> transform(bad, "st_fz"));
  }

  @Test void missingColumnFails() {
    assertThrows(IllegalStateException.class, () -> transform(STATE_SIZE, "st_fa"));
  }

  @Test void unknownClassLabelFails() {
    String bad = STATE_SIZE.replace("h) 2500 to 4999", "h) large");
    assertThrows(IllegalStateException.class, () -> transform(bad, "st_fz"));
  }
}
