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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;

/**
 * Maps a Census Building Permits Survey county monthly file ({@code coYYMMc.txt}, the single
 * month) or year-to-date file ({@code coYYMMy.txt}) into {@code building_permits_monthly} rows.
 *
 * <p>The layout is the annual file's, except column 0 is {@code YYYYMM} (6 digits) rather than a
 * 4-digit year. Which file a row came from is the {@code basis} dimension ({@code c} is the single
 * month, {@code y} is year-to-date) and is carried into the row so the two series are separable.
 */
public class CensusBuildingPermitsMonthlyTransformer
    extends CensusBuildingPermitsStreamingTransformer {

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      return "[]";
    }
    String basisCode = context.getDimensionValues().get("basis_code");
    final String basis;
    if ("c".equals(basisCode)) {
      basis = "month";
    } else if ("y".equals(basisCode)) {
      basis = "ytd";
    } else {
      throw new IllegalStateException(
          "building_permits_monthly: basis_code dimension must be 'c' or 'y', got: " + basisCode);
    }
    try {
      ArrayNode out = MAPPER.createArrayNode();
      try (BufferedReader reader = new BufferedReader(new StringReader(response))) {
        String record;
        while ((record = CsvRecordReader.readRecord(reader)) != null) {
          List<String> cols = CsvRecordReader.splitFields(record, ',');
          if (cols.size() < 18) {
            continue;
          }
          String date = get(cols, 0) == null ? "" : get(cols, 0).trim();
          if (date.length() != 6 || intg(date) == null) {
            // header rows / blank separator have no 6-digit YYYYMM in column 0
            continue;
          }
          String stateFips = pad(get(cols, 1), 2);
          String countyPart = pad(get(cols, 2), 3);
          ObjectNode row = MAPPER.createObjectNode();
          row.put("survey_year", Integer.parseInt(date.substring(0, 4)));
          row.put("survey_month", Integer.parseInt(date.substring(4)));
          row.put("basis", basis);
          row.put("state_fips", stateFips);
          row.put("county_fips",
              stateFips != null && countyPart != null ? stateFips + countyPart : null);
          putText(row, "county_name", get(cols, 5));
          putInt(row, "region_code", get(cols, 3));
          putInt(row, "division_code", get(cols, 4));
          putInt(row, "units_1unit_bldgs", get(cols, 6));
          putInt(row, "units_1unit_units", get(cols, 7));
          putLong(row, "units_1unit_value", get(cols, 8));
          putInt(row, "units_2unit_bldgs", get(cols, 9));
          putInt(row, "units_2unit_units", get(cols, 10));
          putLong(row, "units_2unit_value", get(cols, 11));
          putInt(row, "units_34unit_bldgs", get(cols, 12));
          putInt(row, "units_34unit_units", get(cols, 13));
          putLong(row, "units_34unit_value", get(cols, 14));
          putInt(row, "units_5plus_bldgs", get(cols, 15));
          putInt(row, "units_5plus_units", get(cols, 16));
          putLong(row, "units_5plus_value", get(cols, 17));
          out.add(row);
        }
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new RuntimeException("building_permits_monthly transform failed: " + e.getMessage(), e);
    }
  }
}
