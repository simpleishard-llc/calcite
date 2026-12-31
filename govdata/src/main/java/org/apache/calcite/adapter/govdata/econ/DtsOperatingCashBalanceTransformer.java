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
 * DTS Table I, Operating Cash Balance. The account labels changed many times since 2005,
 * including spelling variants; {@code account_code} is stable across them. A label that is not
 * listed here fails the fetch.
 */
public class DtsOperatingCashBalanceTransformer extends AbstractDtsTransformer {

  private static final Map<String, String> ACCOUNT_CODES = new HashMap<String, String>();

  static {
    put("FEDERAL_RESERVE_ACCOUNT", "Federal Reserve Account");
    put("TAX_AND_LOAN_NOTE_ACCOUNTS", "Tax and Loan Note Accounts (Table V)",
        "Account Tax and Loan Note Accounts (Table V)");
    put("SUPPLEMENTARY_FINANCING_PROGRAM", "Supplementary Financing Prog",
        "Supplementary Financing Program", "Supplementary Financing Programs",
        "Supplementary Financing Program Account");
    put("FINANCIAL_INSTITUTION_ACCOUNT", "Financial Institution Account",
        "Financial Institution Accoun");
    put("SHORT_TERM_CASH_INVESTMENTS", "Short-Term Cash Investments (Table V)",
        "Account Short-Term Cash Investments (Table V)");
    put("TGA", "Treasury General Account (TGA)");
    put("TGA_OPENING_BALANCE", "Treasury General Account (TGA) Opening Balance");
    put("TGA_DEPOSITS", "Total TGA Deposits (Table II)");
    put("TGA_WITHDRAWALS", "Total TGA Withdrawals (Table II) (-)");
    put("TGA_CLOSING_BALANCE", "Treasury General Account (TGA) Closing Balance");
  }

  private static void put(String code, String... labels) {
    for (String label : labels) {
      ACCOUNT_CODES.put(label, code);
    }
  }

  @Override protected void addLabels(JsonNode row, ObjectNode flat) {
    String accountType = required(row, "account_type");
    String code = ACCOUNT_CODES.get(accountType);
    if (code == null) {
      throw new IllegalStateException("DTS operating cash balance: unmapped account '"
          + accountType + "' on " + required(row, "record_date"));
    }
    flat.put("account_code", code);
    flat.put("account_type", accountType);
  }
}
