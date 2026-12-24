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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link VeraJailPopulationTransformer}. */
@Tag("unit")
class VeraJailPopulationTransformerTest {

  private static String csv(String... rows) {
    List<String> cols = new ArrayList<>();
    cols.add("year");
    cols.add("county_fips");
    cols.add("county_name");
    cols.add("state_abbr");
    cols.add("urbanicity");
    cols.add("is_regional_jail");
    for (String c : VeraJailPopulationTransformer.MEASURE_COLUMNS) {
      cols.add(c);
    }
    StringBuilder sb = new StringBuilder(String.join(",", cols)).append("\r\n");
    for (String r : rows) {
      sb.append(r).append("\n");
    }
    return sb.toString();
  }

  /** Builds one record: fixed leading fields, then total_jail_pop and capacity set, rest empty. */
  private static String rec(String lead, String pop, String cap) {
    String[] m = VeraJailPopulationTransformer.MEASURE_COLUMNS;
    StringBuilder sb = new StringBuilder(lead);
    for (String c : m) {
      sb.append(',');
      if (c.equals("total_jail_pop")) {
        sb.append(pop);
      } else if (c.equals("jail_rated_capacity")) {
        sb.append(cap);
      }
    }
    return sb.toString();
  }

  @Test void keepsJailRowsAndDropsRowsWithoutJailMeasures() throws Exception {
    String data = csv(
        rec("2023,37183,\"Wake County\",NC,urban,FALSE", "1411.75", "1568.75"),
        rec("2023,37001,Alamance County,NC,suburban,TRUE", "", ""),
        rec("1999,37003,\"Alexander, County\",NC,rural,FALSE", "20", ""));
    String json = new VeraJailPopulationTransformer().transform(data, null);
    JsonNode rows = new ObjectMapper().readTree(json);
    assertEquals(2, rows.size());
    JsonNode wake = rows.get(0);
    assertEquals(2023, wake.get("year").asInt());
    assertEquals("37183", wake.get("county_fips").asText());
    assertEquals("Wake County", wake.get("county_name").asText());
    assertEquals(1411.75, wake.get("total_jail_pop").asDouble(), 0.0001);
    assertEquals(1568.75, wake.get("jail_rated_capacity").asDouble(), 0.0001);
    assertEquals(false, wake.get("is_regional_jail").asBoolean());
    assertTrue(wake.get("male_jail_pop").isNull());
    assertEquals("Alexander, County", rows.get(1).get("county_name").asText());
    assertTrue(rows.get(1).get("jail_rated_capacity").isNull());
  }
}
