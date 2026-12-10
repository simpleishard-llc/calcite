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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code house_earmark_bill_projects}: the House Committee on Appropriations'
 * consolidated table of Community Project Funding included in the fiscal year 2027 House bills,
 * one row per project line.
 */
public class HouseEarmarkBillProjectsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HouseEarmarkBillProjectsProvider.class);

  static final int FISCAL_YEAR = 2027;

  static final List<String> HEADER =
      Arrays.asList("Appropriations Bill", "Agency", "Account", "State/Location", "Project",
          "Location/Recipient", "House Amount", "House Requestor(s)", "Party");

  /** A bare postal code, or one that ends a "City, ST" location. */
  private static final Pattern STATE_SUFFIX = Pattern.compile("(?:.*, )?([A-Z]{2})");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    byte[] bytes;
    try (InputStream in = FiscalHttp.openGetWithRetry(url).getInputStream()) {
      bytes = FiscalHttp.readBytes(in);
    }
    List<Map<String, Object>> rows = parse(bytes);
    LOGGER.info("house_earmark_bill_projects: {} project lines from {}", rows.size(), url);
    return rows.iterator();
  }

  static List<Map<String, Object>> parse(byte[] xlsx) throws IOException {
    String source = "house_earmark_bill_projects";
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (EarmarkSheets.SheetRow r : EarmarkSheets.read(xlsx, HEADER, source)) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("type", "house_earmark_bill_projects");
      row.put("fiscal_year", FISCAL_YEAR);
      row.put("source_row_number", r.rowNumber);
      row.put("appropriations_bill", r.cells[0]);
      row.put("agency", r.cells[1]);
      row.put("account", r.cells[2]);
      row.put("state_or_location", r.cells[3]);
      row.put("state_abbr", stateOf(r.cells[3]));
      row.put("project", r.cells[4]);
      row.put("location_or_recipient", r.cells[5]);
      row.put("house_amount_usd",
          EarmarkSheets.amount(r.cells[6], source + " row " + r.rowNumber));
      row.put("house_requestors", r.cells[7]);
      row.put("party", r.cells[8]);
      rows.add(row);
    }
    return rows;
  }

  static String stateOf(String location) {
    if (location == null) {
      return null;
    }
    Matcher m = STATE_SUFFIX.matcher(location);
    return m.matches() ? m.group(1) : null;
  }
}
