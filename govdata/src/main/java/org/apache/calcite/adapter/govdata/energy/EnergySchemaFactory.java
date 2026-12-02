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

import org.apache.calcite.adapter.file.FileSchemaBuilder;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataSubSchemaFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EnergySchemaFactory implements GovDataSubSchemaFactory {

  private static final Logger LOGGER = LoggerFactory.getLogger(EnergySchemaFactory.class);

  private static final Set<String> EIA_API_TABLES = new HashSet<>(Arrays.asList(
      "eia_electricity_generation",
      "eia_electricity_prices",
      "eia_electricity_prices_monthly",
      "eia_crude_oil_production",
      "eia_natural_gas_production",
      "eia_natural_gas_sector_prices",
      "eia_international_petroleum_production",
      "eia_state_energy_consumption",
      "eia_natural_gas_storage",
      "eia_petroleum_stocks",
      "eia_petroleum_exports",
      "eia_retail_gasoline_prices",
      "eia_heating_fuel_prices",
      "eia_refinery_operations",
      "eia_refinery_utilization",
      "eia_refinery_downstream_processing",
      "eia_petroleum_product_supplied_weekly",
      "eia_refinery_inputs_weekly",
      "eia_petroleum_movements_weekly",
      "eia_ethanol_weekly",
      "eia_petroleum_product_supplied_monthly",
      "eia_drilling_activity",
      "eia_biofuel_feedstocks",
      "eia_biofuel_capacity",
      "eia_co2_emissions",
      "eia_steo_co2_forecast",
      "eia_steo_forecast"
  ));

  private static final Set<String> EIA_BULK_TABLES = new HashSet<>(Arrays.asList(
      "eia_utility_annual",
      "eia_utility_reliability",
      "eia_power_plants",
      "eia_plant_generation",
      "eia_capacity_changes",
      "eia_crude_oil_imports",
      "eia_biofuel_supply",
      "eia_small_scale_solar_capacity"
  ));

  private static final Set<String> MSHA_TABLES = new HashSet<>(Arrays.asList(
      "eia_coal_mines",
      "msha_coal_mines_quarterly"
  ));

  private static final Set<String> NREL_TABLES = new HashSet<>(Arrays.asList(
      "ev_charging_stations"
  ));

  private static final Set<String> ANL_TABLES = new HashSet<>(Arrays.asList(
      "ev_sales_monthly"
  ));

  private static final Set<String> PJM_TABLES = new HashSet<>(Arrays.asList(
      "pjm_capacity_auction_prices"
  ));

  private static final Set<String> ERCOT_TABLES = new HashSet<>(Arrays.asList(
      "ercot_wholesale_prices"
  ));

  private static final Set<String> IAEA_TABLES = new HashSet<>(Arrays.asList(
      "nuclear_reactors"
  ));

  private static final Set<String> NRC_TABLES = new HashSet<>(Arrays.asList(
      "nrc_research_reactors"
  ));

  private static final Set<String> OUTAGE_TABLES = new HashSet<>(Arrays.asList(
      "doe_electric_disturbances",
      "eaglei_county_outages"
  ));

  @Override
  public String getSchemaResourceName() {
    return "/energy/energy-schema.yaml";
  }

  @Override
  public List<String> getDependencies() {
    return Collections.emptyList();
  }

  @Override
  public void configureSchemaHooks(FileSchemaBuilder builder, Map<String, Object> operand) {
    LOGGER.debug("Configuring hooks for ENERGY schema");

    Set<String> enabledSources = parseEnabledSources(operand);
    boolean apiDataGovPresent = isApiDataGovPresent();
    if (!apiDataGovPresent) {
      LOGGER.info("ENERGY: API_DATA_GOV absent — ev_charging_stations disabled "
          + "(EIA/MSHA tables unaffected)");
    }

    for (final String tableName : EIA_API_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "eia_api", enabledSources));
    }

    for (final String tableName : EIA_BULK_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "eia_bulk", enabledSources));
    }

    for (final String tableName : MSHA_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "msha", enabledSources));
    }

    for (final String tableName : NREL_TABLES) {
      builder.isEnabled(tableName,
          ctx -> apiDataGovPresent && isTableEnabled(tableName, "nrel", enabledSources));
    }

    for (final String tableName : ANL_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "anl", enabledSources));
    }

    for (final String tableName : PJM_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "pjm", enabledSources));
    }

    for (final String tableName : ERCOT_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "ercot", enabledSources));
    }

    for (final String tableName : IAEA_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "iaea", enabledSources));
    }

    for (final String tableName : NRC_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "nrc", enabledSources));
    }

    for (final String tableName : OUTAGE_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "outages", enabledSources));
    }

    LOGGER.debug("Configured ENERGY schema hooks: enabledSources={}",
        enabledSources != null ? enabledSources : "all");
  }

  private boolean isTableEnabled(String tableName, String source, Set<String> enabledSources) {
    if (enabledSources != null && !enabledSources.contains(source.toLowerCase())) {
      LOGGER.debug("Table '{}' disabled: source '{}' not in enabledSources", tableName, source);
      return false;
    }
    return true;
  }

  /** Resolves {@code ${API_DATA_GOV}} through the sanctioned VariableResolver (env/property). */
  private boolean isApiDataGovPresent() {
    String key = VariableResolver.resolveEnvVars("${API_DATA_GOV:}");
    return key != null && !key.trim().isEmpty();
  }

  private Set<String> parseEnabledSources(Map<String, Object> operand) {
    Object sourcesObj = operand.get("enabledSources");
    if (sourcesObj == null) {
      return null;
    }

    Set<String> sources = new HashSet<>();
    if (sourcesObj instanceof List) {
      for (Object source : (List<?>) sourcesObj) {
        if (source instanceof String) {
          sources.add(((String) source).toLowerCase());
        }
      }
    } else if (sourcesObj instanceof String[]) {
      for (String source : (String[]) sourcesObj) {
        sources.add(source.toLowerCase());
      }
    }

    LOGGER.info("ENERGY enabled data sources: {}", sources);
    return sources;
  }
}
