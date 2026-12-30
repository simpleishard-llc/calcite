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
package org.apache.calcite.adapter.govdata.environment;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Parses the eGRID state ({@code ST<yy>}) worksheet: one row per state (with DC and Puerto Rico
 * where the workbook lists them) per data year.
 *
 * <p>Every column is present in the 2018-2023 workbooks under the same code, with two exceptions:
 * the 2018 workbook names the nameplate capacity column {@code NAMEPCAP}, and only the 2023
 * workbook carries total nonbaseload generation ({@code STNGENNB}), which is otherwise the sum
 * of non-baseload generation by fuel.
 */
public class EgridStateTransformer extends EgridTransformer {

  private static final Map<String, String> FIELDS = buildFields();
  private static final Set<String> TEXT_CODES =
      Collections.unmodifiableSet(new HashSet<>(Arrays.asList("FIPSST", "PSTATABB")));
  private static final Set<String> REQUIRED_CODES = buildRequiredCodes();

  @Override String sheetPrefix() {
    return "ST";
  }

  @Override String keyCode() {
    return "PSTATABB";
  }

  @Override Map<String, String> fieldMap() {
    return FIELDS;
  }

  @Override Set<String> textCodes() {
    return TEXT_CODES;
  }

  @Override Set<String> requiredCodes() {
    return REQUIRED_CODES;
  }

  @Override String measurePrefix() {
    return "ST";
  }

  @Override Map<String, String> codeAliases() {
    return Collections.singletonMap("NAMEPCAP", "STNAMEPCAP");
  }

  private static Set<String> buildRequiredCodes() {
    Set<String> codes = new HashSet<>(buildFields().keySet());
    codes.remove("STNGENNB");
    codes.addAll(nonbaseloadFuelCodes("ST"));
    return Collections.unmodifiableSet(codes);
  }

  private static Map<String, String> buildFields() {
    Map<String, String> m = new HashMap<>();
    m.put("FIPSST", "state_fips");
    m.put("PSTATABB", "state_abbr");
    m.put("STNAMEPCAP", "nameplate_capacity_mw");
    m.put("STNGENAN", "annual_net_generation_mwh");
    m.put("STNGENNB", "annual_nonbaseload_generation_mwh");
    m.put("STNOXAN", "annual_nox_emissions_tons");
    m.put("STSO2AN", "annual_so2_emissions_tons");
    m.put("STCO2AN", "annual_co2_emissions_tons");
    m.put("STCO2EQA", "annual_co2e_emissions_tons");
    m.put("STNOXRTA", "nox_output_rate_lb_per_mwh");
    m.put("STSO2RTA", "so2_output_rate_lb_per_mwh");
    m.put("STCO2RTA", "co2_output_rate_lb_per_mwh");
    m.put("STC2ERTA", "co2e_output_rate_lb_per_mwh");
    m.put("STCNOXRT", "coal_nox_rate_lb_per_mwh");
    m.put("STONOXRT", "oil_nox_rate_lb_per_mwh");
    m.put("STGNOXRT", "gas_nox_rate_lb_per_mwh");
    m.put("STFSNXRT", "fossil_nox_rate_lb_per_mwh");
    m.put("STCSO2RT", "coal_so2_rate_lb_per_mwh");
    m.put("STOSO2RT", "oil_so2_rate_lb_per_mwh");
    m.put("STGSO2RT", "gas_so2_rate_lb_per_mwh");
    m.put("STFSS2RT", "fossil_so2_rate_lb_per_mwh");
    m.put("STCCO2RT", "coal_co2_rate_lb_per_mwh");
    m.put("STOCO2RT", "oil_co2_rate_lb_per_mwh");
    m.put("STGCO2RT", "gas_co2_rate_lb_per_mwh");
    m.put("STFSC2RT", "fossil_co2_rate_lb_per_mwh");
    m.put("STNBNOX", "nonbaseload_nox_rate_lb_per_mwh");
    m.put("STNBSO2", "nonbaseload_so2_rate_lb_per_mwh");
    m.put("STNBCO2", "nonbaseload_co2_rate_lb_per_mwh");
    m.put("STNBC2E", "nonbaseload_co2e_rate_lb_per_mwh");
    m.put("STCLPR", "coal_generation_pct");
    m.put("STOLPR", "oil_generation_pct");
    m.put("STGSPR", "gas_generation_pct");
    m.put("STNCPR", "nuclear_generation_pct");
    m.put("STHYPR", "hydro_generation_pct");
    m.put("STTRPR", "renewables_generation_pct");
    return m;
  }
}
