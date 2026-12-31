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
package org.apache.calcite.adapter.govdata.econ;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.Map;

/**
 * DTS Table III-C, Debt Subject to Limit. Treasury renamed the adjustment lines on 2022-09-12
 * ("Less Debt Not Subject to Limit / Other Debt" became "Debt Not Subject to Limit / Other
 * Debt (-)"); {@code line_code} is the same across both spellings. A label that is not listed
 * here fails the fetch.
 */
public class DtsDebtSubjectToLimitTransformer extends AbstractDtsTransformer {

  private static final Map<String, String> LINE_CODES = new HashMap<String, String>();

  static {
    put("DEBT_HELD_BY_PUBLIC", "Debt Held by the Public", null);
    put("INTRAGOVERNMENTAL_HOLDINGS", "Intragovernmental Holdings", null);
    put("STATUTORY_DEBT_LIMIT", "Statutory Debt Limit", null);
    put("OTHER_SUBJECT_GUARANTEED_AGENCY_DEBT", "Plus Other Debt Subject to Limit",
        "Guaranteed Debt of Government Agencies");
    put("OTHER_SUBJECT_GUARANTEED_AGENCY_DEBT", "Other Debt Subject to Limit",
        "Guaranteed Debt of Government Agencies");
    put("NOT_SUBJECT_OTHER_DEBT", "Less Debt Not Subject to Limit", "Other Debt");
    put("NOT_SUBJECT_OTHER_DEBT", "Debt Not Subject to Limit", "Other Debt (-)");
    put("NOT_SUBJECT_UNAMORTIZED_DISCOUNT", "Less Debt Not Subject to Limit",
        "Unamortized Discount");
    put("NOT_SUBJECT_UNAMORTIZED_DISCOUNT", "Debt Not Subject to Limit",
        "Unamortized Discount (-)");
    put("NOT_SUBJECT_FEDERAL_FINANCING_BANK", "Less Debt Not Subject to Limit",
        "Federal Financing Bank");
    put("NOT_SUBJECT_FEDERAL_FINANCING_BANK", "Debt Not Subject to Limit",
        "Federal Financing Bank (-)");
    put("NOT_SUBJECT_REPURCHASE_AGREEMENTS", "Less Debt Not Subject to Limit",
        "Repurchase Agreements");
    put("NOT_SUBJECT_HOPE_BONDS", "Less Debt Not Subject to Limit", "Hope Bonds");
  }

  private static void put(String code, String category, String description) {
    LINE_CODES.put(category + '|' + description, code);
  }

  @Override protected void addLabels(JsonNode row, ObjectNode flat) {
    String category = required(row, "debt_catg");
    String description = text(row, "debt_catg_desc");
    String code = LINE_CODES.get(category + '|' + description);
    if (code == null) {
      throw new IllegalStateException("DTS debt subject to limit: unmapped line '" + category
          + "' / '" + description + "' on " + required(row, "record_date"));
    }
    flat.put("line_code", code);
    flat.put("debt_catg", category);
    flat.put("debt_catg_desc", description);
  }
}
