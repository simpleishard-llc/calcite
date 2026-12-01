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
package org.apache.calcite.adapter.govdata.banking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Maps FDIC BankFind Suite {@code /banks/financials} call-report records into
 * {@code financials} rows — one row per (cert, report date). Windowed by a {@code REPDTE} date
 * range (calendar year); VERY LARGE nationwide (millions of rows all-history).
 */
public class FdicFinancialsTransformer extends AbstractFdicTransformer {

  @Override protected void mapRow(JsonNode rec, ObjectNode row) {
    putLong(row, "cert", rec, "CERT");
    putFdicDate(row, "repdte", rec, "REPDTE");
    putLong(row, "total_assets_thousands", rec, "ASSET");
    putLong(row, "domestic_deposits_thousands", rec, "DEPDOM");
    putLong(row, "net_income_thousands", rec, "NETINC");
    putLong(row, "total_liabilities_thousands", rec, "LIAB");
    putInt(row, "num_employees", rec, "NUMEMP");
    putDouble(row, "equity_to_assets_pct", rec, "EQV");
    putDouble(row, "net_interest_margin_pct", rec, "NIMY");
    putLong(row, "interest_expense_thousands", rec, "EINTEXP");
    putLong(row, "cre_nonfarm_nonresidential_thousands", rec, "LNRENRES");
    putLong(row, "cre_construction_land_dev_thousands", rec, "LNRECONS");
    putLong(row, "cre_multifamily_thousands", rec, "LNREMULT");
    putLong(row, "total_risk_based_capital_thousands", rec, "RBC");
    putLong(row, "total_tier1_capital_thousands", rec, "RBCT1");
    putLong(row, "total_deposits_thousands", rec, "DEP");
    putLong(row, "net_loans_and_leases_thousands", rec, "LNLSNET");
    putLong(row, "total_loans_and_leases_thousands", rec, "LNLSGR");
    putLong(row, "real_estate_loans_thousands", rec, "LNRE");
    putLong(row, "commercial_industrial_loans_thousands", rec, "LNCI");
    putLong(row, "consumer_loans_thousands", rec, "LNCON");
    putLong(row, "agricultural_loans_thousands", rec, "LNAG");
    putLong(row, "auto_loans_thousands", rec, "LNAUTO");
    putLong(row, "auto_past_due_30_89_thousands", rec, "P3AUTO");
    putLong(row, "auto_past_due_90_plus_thousands", rec, "P9AUTO");
    putLong(row, "auto_nonaccrual_thousands", rec, "NAAUTO");
    putLong(row, "auto_charge_offs_ytd_thousands", rec, "DRAUTO");
    putLong(row, "auto_recoveries_ytd_thousands", rec, "CRAUTO");
    putLong(row, "auto_net_charge_offs_ytd_thousands", rec, "NTAUTO");
    putLong(row, "noninterest_bearing_deposits_thousands", rec, "DEPNIDOM");
    putLong(row, "interest_bearing_deposits_thousands", rec, "DEPIDOM");
    putLong(row, "insured_deposits_thousands", rec, "DEPINS");
    putLong(row, "uninsured_deposits_thousands", rec, "DEPUNINS");
    putLong(row, "reported_uninsured_deposits_thousands", rec, "DEPUNA");
    putLong(row, "brokered_deposits_thousands", rec, "BRO");
    putLong(row, "deposit_accounts_within_limit_thousands", rec, "DEPSMAMT");
    putLong(row, "deposit_accounts_over_limit_thousands", rec, "DEPLGAMT");
    putLong(row, "retirement_accounts_within_limit_thousands", rec, "DEPSMRA");
    putLong(row, "retirement_accounts_over_limit_thousands", rec, "DEPLGRA");
  }
}
