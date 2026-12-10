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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code earmark_projects_public_law}: the per-bill tables of Community Project
 * Funding / Congressionally Directed Spending in the enacted fiscal year 2026 appropriations acts,
 * one row per printed table row, both chambers. Seven bills are read from the Senate Committee on
 * Appropriations' ruled PDFs; the Financial Services and General Government and Homeland Security
 * PDFs are scanned images, so those two are read from the Congressional Record text
 * ({@link CongressionalRecordEarmarkTable}).
 */
public class SenateEarmarkPublicLawProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(SenateEarmarkPublicLawProvider.class);

  static final int FISCAL_YEAR = 2026;

  private static final Pattern ORIGINATION = Pattern.compile("H|S|H/S|S/H");
  private static final Pattern DOLLARS = Pattern.compile("\\$?(\\d{1,3}(,\\d{3})*)");
  private static final Pattern LOCATION_STATE = Pattern.compile("(?:.*, )?([A-Z]{2})");
  /** Labor-HHS-Education rows read "Recipient, ST, for purpose". */
  private static final Pattern PROJECT_STATE = Pattern.compile(", ([A-Z]{2}), (?:[Ff]or|to|funding) ");

  /** The meaning of one column of a bill's table. */
  enum Field {
    AGENCY, ACCOUNT, RECIPIENT, PROJECT, LOCATION, STATE, AMOUNT, BUDGET_REQUEST, TOTAL,
    HOUSE, SENATE, ORIGINATION
  }

  /** One enacted bill's table. */
  static final class Bill {
    final String code;
    final String name;
    final String publicLaw;
    final long dollarsPerUnit;
    final String header;
    final List<Field> columns;

    Bill(String code, String name, String publicLaw, long dollarsPerUnit, String header,
        Field... columns) {
      this.code = code;
      this.name = name;
      this.publicLaw = publicLaw;
      this.dollarsPerUnit = dollarsPerUnit;
      this.header = header;
      this.columns = Arrays.asList(columns);
    }
  }

  static final List<Bill> BILLS =
      Arrays.asList(
          new Bill("ag", "Agriculture, Rural Development, Food and Drug Administration",
              "119-37", 1,
              "Requestor(s)AgencyAccountProjectRecipientLocationAmount($)OriginationHouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.PROJECT, Field.RECIPIENT, Field.STATE,
              Field.AMOUNT, Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          new Bill("mcva", "Military Construction and Veterans Affairs", "119-37", 1000,
              "Requestor(s)AgencyStateLocationProjectAmount($)OriginationHouseSenate",
              Field.AGENCY, Field.STATE, Field.LOCATION, Field.PROJECT, Field.AMOUNT,
              Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          new Bill("cjs", "Commerce, Justice, Science", "119-74", 1,
              "Requestor(s)ConferenceAgencyAccountRecipientProjectLocationOriginationAmount($)"
                  + "HouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.RECIPIENT, Field.PROJECT, Field.LOCATION,
              Field.AMOUNT, Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          new Bill("ewd", "Energy and Water Development", "119-74", 1,
              "Requestor(s)AdditionalTotalAmountAgencyAccountProjectName;RecipientBudgetRequest"
                  + "OriginationAmountProvidedHouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.PROJECT, Field.BUDGET_REQUEST, Field.AMOUNT,
              Field.TOTAL, Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          new Bill("interior", "Interior, Environment", "119-74", 1,
              "Requestor(s)AgencyAccountStateProjectRecipientandNameAmountOriginationHouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.STATE, Field.PROJECT, Field.AMOUNT,
              Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          new Bill("lhhs", "Labor, Health and Human Services, Education", "119-75", 1,
              "Requestor(s)AmountAgencyAccountProjectOrigination($)HouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.PROJECT, Field.AMOUNT, Field.HOUSE,
              Field.SENATE, Field.ORIGINATION),
          new Bill("thud", "Transportation, Housing and Urban Development", "119-75", 1,
              "RequestersAmountAgencyAccountRecipientProjectStateOrigination($)HouseSenate",
              Field.AGENCY, Field.ACCOUNT, Field.RECIPIENT, Field.PROJECT, Field.STATE,
              Field.AMOUNT, Field.HOUSE, Field.SENATE, Field.ORIGINATION));

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String template = config.getSource().getUrl();
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Bill bill : BILLS) {
      String url = template.replace("{bill}", bill.code);
      byte[] bytes;
      try (InputStream in = FiscalHttp.openGetWithRetry(url).getInputStream()) {
        bytes = FiscalHttp.readBytes(in);
      }
      List<Map<String, Object>> billRows = parse(bytes, bill, url);
      LOGGER.info("earmark_projects_public_law: {} rows from {}", billRows.size(), url);
      rows.addAll(billRows);
    }
    for (CongressionalRecordEarmarkTable.Layout layout
        : CongressionalRecordEarmarkTable.layouts()) {
      byte[] bytes;
      try (InputStream in = FiscalHttp.openGetWithRetry(layout.url).getInputStream()) {
        bytes = FiscalHttp.readBytes(in);
      }
      List<Map<String, Object>> billRows =
          CongressionalRecordEarmarkTable.parse(
              new String(bytes, StandardCharsets.UTF_8), layout);
      LOGGER.info("earmark_projects_public_law: {} rows from {}", billRows.size(), layout.url);
      rows.addAll(billRows);
    }
    return rows.iterator();
  }

  static List<Map<String, Object>> parse(byte[] pdf, Bill bill, String url) throws IOException {
    String source = "earmark_projects_public_law " + bill.code;
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (EarmarkPdfGrid.GridRow r
        : EarmarkPdfGrid.read(pdf, bill.columns.size(), bill.header, source)) {
      rows.add(toRow(r, bill, url, source + " page " + r.page + " row " + r.rowOnPage));
    }
    return rows;
  }

  static Map<String, Object> toRow(EarmarkPdfGrid.GridRow r, Bill bill, String url, String where)
      throws IOException {
    String origination = require(cell(r, bill, Field.ORIGINATION), where + ": origination");
    if (!ORIGINATION.matcher(origination).matches()) {
      throw new IOException(where + ": unexpected origination '" + origination + "'");
    }
    String stateText = cell(r, bill, Field.STATE);
    String location = cell(r, bill, Field.LOCATION);
    String project = require(cell(r, bill, Field.PROJECT), where + ": project");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("type", "earmark_projects_public_law");
    row.put("fiscal_year", FISCAL_YEAR);
    row.put("bill_code", bill.code);
    row.put("source_page", r.page);
    row.put("source_row_on_page", r.rowOnPage);
    row.put("appropriations_bill", bill.name);
    row.put("public_law", bill.publicLaw);
    row.put("agency", require(cell(r, bill, Field.AGENCY), where + ": agency"));
    row.put("account", cell(r, bill, Field.ACCOUNT));
    row.put("recipient", cell(r, bill, Field.RECIPIENT));
    row.put("project", project);
    row.put("state_or_territory", stateText);
    row.put("location", location);
    row.put("state_abbr", stateAbbr(bill, stateText, location, project));
    row.put("amount_usd",
        dollars(require(cell(r, bill, Field.AMOUNT), where + ": amount"), bill, where));
    String request = cell(r, bill, Field.BUDGET_REQUEST);
    row.put("budget_request_usd", request == null ? null : dollars(request, bill, where));
    String total = cell(r, bill, Field.TOTAL);
    row.put("total_provided_usd", total == null ? null : dollars(total, bill, where));
    row.put("house_requestors", cell(r, bill, Field.HOUSE));
    row.put("senate_requestors", cell(r, bill, Field.SENATE));
    row.put("origination", origination);
    row.put("source_url", url);
    return row;
  }

  private static String cell(EarmarkPdfGrid.GridRow r, Bill bill, Field field) {
    int i = bill.columns.indexOf(field);
    return i < 0 ? null : r.cells[i];
  }

  private static String require(String value, String what) throws IOException {
    if (value == null) {
      throw new IOException(what + " is blank");
    }
    return value;
  }

  private static double dollars(String value, Bill bill, String where) throws IOException {
    // The Interior table prints a stray opening quote after one amount ("1,092,000‘").
    String printed = value.endsWith("‘") ? value.substring(0, value.length() - 1) : value;
    Matcher m = DOLLARS.matcher(printed);
    if (!m.matches()) {
      throw new IOException(where + ": unparseable amount '" + value + "'");
    }
    return (double) (Long.parseLong(m.group(1).replace(",", "")) * bill.dollarsPerUnit);
  }

  /** The postal code the row states, or null where it names several places or none. */
  static String stateAbbr(Bill bill, String stateText, String location, String project) {
    if (stateText != null) {
      if (EarmarkSheets.stateCode(stateText) != null) {
        // The committee prints American Samoa as AQ; its postal code is AS.
        return "AQ".equals(stateText) ? "AS" : stateText;
      }
      if ("Guam".equals(stateText)) {
        return "GU";
      }
      return FhwaApportionmentsTransformer.stateAbbr(stateText);
    }
    if (location != null) {
      Matcher m = LOCATION_STATE.matcher(location);
      return m.matches() ? m.group(1) : null;
    }
    if ("lhhs".equals(bill.code)) {
      Matcher m = PROJECT_STATE.matcher(project);
      return m.find() ? m.group(1) : null;
    }
    return null;
  }
}
