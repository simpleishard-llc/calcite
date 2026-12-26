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
package org.apache.calcite.adapter.govdata.energy;
// storage-provider-guard:ignore-file - audited: all filesystem operations here target genuinely-local paths (temp / local cache / spill / local config), not object-store URIs.

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Transforms MSHA {@code MinesProdQuarterly.zip} into one row per coal mine, subunit, calendar
 * year and quarter, enriched with the current mine attributes (controller, operator, primary SIC)
 * from {@code Mines.zip}.
 *
 * <p>The quarterly file holds every coal and metal/non-metal mine since 2000 (about 4 million
 * rows), so it is streamed line by line and only the requested coal year is materialized.
 */
public class MshaCoalMinesQuarterlyTransformer extends MshaCoalMinesTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String ENTRY_NAME = "MinesProdQuarterly.txt";

  @Override
  public String transform(String response, RequestContext context) {
    Map<String, String> dims = context.getDimensionValues();
    String yearStr = dims != null ? dims.get("year") : null;
    if (yearStr == null || yearStr.trim().isEmpty()) {
      throw new IllegalStateException("MSHA Coal Mines Quarterly: year dimension is required");
    }
    yearStr = yearStr.trim();
    String url = context.getUrl();
    try {
      byte[] zipBytes = downloadBytes(url);
      Map<String, Map<String, String>> mineRef = loadMinesReference();
      ArrayNode result = MAPPER.createArrayNode();
      ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes));
      try {
        ZipEntry entry;
        boolean found = false;
        while ((entry = zis.getNextEntry()) != null) {
          if (entry.getName().toLowerCase().endsWith(ENTRY_NAME.toLowerCase())) {
            found = true;
            readEntry(new BufferedReader(
                new InputStreamReader(zis, StandardCharsets.UTF_8), 1 << 16),
                yearStr, mineRef, result);
            break;
          }
          zis.closeEntry();
        }
        if (!found) {
          throw new IllegalStateException(
              "MSHA Coal Mines Quarterly: " + ENTRY_NAME + " not found in " + url);
        }
      } finally {
        zis.close();
      }
      return result.toString();
    } catch (IOException e) {
      throw new RuntimeException(
          "MSHA Coal Mines Quarterly: failed to download/parse " + url, e);
    }
  }

  private void readEntry(BufferedReader reader, String yearStr,
      Map<String, Map<String, String>> mineRef, ArrayNode result) throws IOException {
    String headerLine = reader.readLine();
    if (headerLine == null) {
      throw new IllegalStateException("MSHA Coal Mines Quarterly: empty " + ENTRY_NAME);
    }
    String[] headers = headerLine.split("\\|", -1);
    Map<String, Integer> idx = new HashMap<>();
    for (int i = 0; i < headers.length; i++) {
      idx.put(headers[i].trim().replace("\"", ""), i);
    }
    for (String required : new String[] {"MINE_ID", "SUBUNIT_CD", "CAL_YR", "CAL_QTR",
        "AVG_EMPLOYEE_CNT", "HOURS_WORKED", "COAL_PRODUCTION", "COAL_METAL_IND"}) {
      if (!idx.containsKey(required)) {
        throw new IllegalStateException(
            "MSHA Coal Mines Quarterly: column " + required + " missing from " + ENTRY_NAME);
      }
    }
    int iMine = idx.get("MINE_ID");
    int iCoal = idx.get("COAL_METAL_IND");
    int iYear = idx.get("CAL_YR");
    String line;
    while ((line = reader.readLine()) != null) {
      if (line.isEmpty()) {
        continue;
      }
      String[] p = line.split("\\|", -1);
      if (p.length < headers.length
          || !"C".equals(clean(p[iCoal])) || !yearStr.equals(clean(p[iYear]))) {
        continue;
      }
      ObjectNode out = MAPPER.createObjectNode();
      String mineId = clean(p[iMine]);
      putStringVal(out, "mine_id", mineId);
      putIntVal(out, "report_year", clean(p[iYear]));
      putIntVal(out, "report_quarter", clean(p[idx.get("CAL_QTR")]));
      putStringVal(out, "subunit_code", clean(p[idx.get("SUBUNIT_CD")]));
      putStringVal(out, "subunit", clean(p[idx.get("SUBUNIT")]));
      putStringVal(out, "mine_name", clean(p[idx.get("CURR_MINE_NM")]));
      putStringVal(out, "state_abbr", clean(p[idx.get("STATE")]));
      putDoubleVal(out, "production_short_tons", clean(p[idx.get("COAL_PRODUCTION")]));
      putDoubleVal(out, "hours_worked", clean(p[idx.get("HOURS_WORKED")]));
      putDoubleVal(out, "avg_employee_count", clean(p[idx.get("AVG_EMPLOYEE_CNT")]));
      Map<String, String> ref = mineRef.get(mineId);
      if (ref != null) {
        putStringVal(out, "controller_name", ref.get("CURRENT_CONTROLLER_NAME"));
        putStringVal(out, "operator_name", ref.get("CURRENT_OPERATOR_NAME"));
        putStringVal(out, "county_fips", ref.get("FIPS_CNTY_CD"));
        putStringVal(out, "county_name", ref.get("FIPS_CNTY_NM"));
        putStringVal(out, "primary_sic", ref.get("PRIMARY_SIC"));
        putStringVal(out, "primary_sic_code", ref.get("PRIMARY_SIC_CD"));
      } else {
        out.putNull("controller_name");
        out.putNull("operator_name");
        out.putNull("county_fips");
        out.putNull("county_name");
        out.putNull("primary_sic");
        out.putNull("primary_sic_code");
      }
      result.add(out);
    }
  }

  private static String clean(String v) {
    return v.trim().replace("\"", "");
  }
}
