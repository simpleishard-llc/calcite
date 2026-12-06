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
 * DataProvider for {@code house_earmark_requests}: the House Committee on Appropriations'
 * consolidated tables of Community Project Funding requests, one workbook per fiscal year. The
 * committee names each year's file and header cells differently, so every year is listed here with
 * both; a new fiscal year needs a new entry.
 */
public class HouseEarmarkRequestsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HouseEarmarkRequestsProvider.class);

  private static final String BASE = "https://appropriations.house.gov/sites/evo-subsites/"
      + "republicans-appropriations.house.gov/files/evo-media-document/";

  /** One fiscal year's workbook. */
  static final class Workbook {
    final int fiscalYear;
    final String url;
    final List<String> header;

    Workbook(int fiscalYear, String url, List<String> header) {
      this.fiscalYear = fiscalYear;
      this.url = url;
      this.header = header;
    }
  }

  static final List<Workbook> WORKBOOKS =
      Arrays.asList(
          new Workbook(2026, BASE + "fy26-house-cpf-consolidated.xlsx",
              Arrays.asList("Member Last Name", "Member First Name", "District", "Party",
                  "Subcommittee", "Recipient", "Project Description", "Recipient Address",
                  "Amount Requested", "Member Website")),
          new Workbook(2027, BASE + "consolidated-table-of-fy27-cpf-requests.xlsx",
              Arrays.asList("Member Lastname", "Member Firstname", "District", "Party",
                  "Subcommittee", "Recipient", "Project Description", "Recipient Address",
                  "Amount Requested", "Member URL")));

  private static final Pattern DISTRICT = Pattern.compile("([A-Z]{2})(\\d{2})");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Workbook wb : WORKBOOKS) {
      byte[] bytes;
      try (InputStream in = FiscalHttp.openGetWithRetry(wb.url).getInputStream()) {
        bytes = FiscalHttp.readBytes(in);
      }
      List<Map<String, Object>> year = parse(bytes, wb);
      LOGGER.info("house_earmark_requests: FY{} {} requests from {}",
          wb.fiscalYear, year.size(), wb.url);
      rows.addAll(year);
    }
    return rows.iterator();
  }

  static List<Map<String, Object>> parse(byte[] xlsx, Workbook wb) throws IOException {
    String source = "house_earmark_requests FY" + wb.fiscalYear;
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (EarmarkSheets.SheetRow r : EarmarkSheets.read(xlsx, wb.header, source)) {
      String where = source + " row " + r.rowNumber;
      String district = r.cells[2];
      Matcher m = district == null ? null : DISTRICT.matcher(district);
      if (m == null || !m.matches()) {
        throw new IOException(where + ": unparseable district '" + district + "'");
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("type", "house_earmark_requests");
      row.put("fiscal_year", wb.fiscalYear);
      row.put("source_row_number", r.rowNumber);
      row.put("member_last_name", r.cells[0]);
      row.put("member_first_name", r.cells[1]);
      row.put("district", district);
      // The committee prints American Samoa as AQ; its postal code is AS.
      row.put("state_abbr", "AQ".equals(m.group(1)) ? "AS" : m.group(1));
      row.put("district_number", Integer.valueOf(m.group(2)));
      row.put("party", r.cells[3]);
      row.put("subcommittee", r.cells[4]);
      row.put("recipient", r.cells[5]);
      row.put("project_description", r.cells[6]);
      row.put("recipient_address", r.cells[7]);
      row.put("amount_requested_usd", EarmarkSheets.amount(r.cells[8], where));
      row.put("member_url", r.cells[9]);
      rows.add(row);
    }
    return rows;
  }
}
