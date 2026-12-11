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

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps one record of the FBI hate crime bulk file ({@code hate_crime.csv}) to the
 * {@code cde_hate_crime_incidents} columns.
 *
 * <p>Renames the source columns whose names differ and replaces the FBI state codes that differ
 * from the postal abbreviation. A record without an incident id, year or state means the file
 * layout changed, and fails the load.
 */
public class HateCrimeIncidentTransformer implements RowTransformer {

  /** Source column name to table column name. */
  private static final Map<String, String> RENAMES = new HashMap<String, String>();

  /** FBI state codes that differ from the postal abbreviation. */
  private static final Map<String, String> STATE_OVERRIDES = new HashMap<String, String>();

  private static final String[] REQUIRED = {"incident_id", "year", "state_abbr"};

  static {
    RENAMES.put("data_year", "year");
    RENAMES.put("pug_agency_name", "agency_name");
    RENAMES.put("pub_agency_unit", "agency_unit");
    RENAMES.put("agency_type_name", "agency_type");
    RENAMES.put("population_group_description", "population_group");

    STATE_OVERRIDES.put("NB", "NE");
    STATE_OVERRIDES.put("GM", "GU");
  }

  /** Default constructor required for reflection-based instantiation. */
  public HateCrimeIncidentTransformer() {
  }

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    Map<String, Object> out = new LinkedHashMap<String, Object>();
    for (Map.Entry<String, Object> field : row.entrySet()) {
      String name = RENAMES.containsKey(field.getKey())
          ? RENAMES.get(field.getKey()) : field.getKey();
      out.put(name, field.getValue());
    }
    for (String column : REQUIRED) {
      if (out.get(column) == null) {
        throw new IllegalStateException("Hate crime record " + (context.getRowNumber() + 1)
            + " has no " + column);
      }
    }
    String state = out.get("state_abbr").toString();
    if (STATE_OVERRIDES.containsKey(state)) {
      out.put("state_abbr", STATE_OVERRIDES.get(state));
    }
    return Collections.singletonList(out);
  }
}
