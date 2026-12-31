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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.FileSchemaBuilder;
import org.apache.calcite.adapter.govdata.GovDataSubSchemaFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sub-schema factory for the USDA agriculture (AG) schema.
 *
 * <p>Tables are grouped by upstream source so an {@code enabledSources} operand can
 * select a subset (mirrors the ENERGY schema pattern):
 * <ul>
 *   <li>{@code nass} — NASS QuickStats REST API (crop production, livestock inventory)</li>
 *   <li>{@code rma} — RMA Summary of Business (crop insurance)</li>
 *   <li>{@code ers} — ERS Farm Income and Wealth Statistics, Food Dollar Series and meat
 *       supply and disappearance</li>
 *   <li>{@code wasde} — WASDE animal-product projections, one vintage per monthly report</li>
 *   <li>{@code ams} — AMS Illinois retail fertilizer prices</li>
 *   <li>{@code fsa} — FSA program/conservation payments</li>
 *   <li>{@code fas} — FAS Export Sales Reporting (weekly export sales) and agricultural
 *       exports/imports by country (Census HS-10, FAS product definition)</li>
 *   <li>{@code aphis} — APHIS Animal Care inspection reports</li>
 * </ul>
 */
public class AgSchemaFactory implements GovDataSubSchemaFactory {

  private static final Logger LOGGER = LoggerFactory.getLogger(AgSchemaFactory.class);

  private static final Set<String> NASS_TABLES = new HashSet<>(Arrays.asList(
      "nass_crop_production",
      "nass_crop_estimates_current",
      "nass_fats_oils",
      "nass_livestock_inventory",
      "nass_fertilizer_price_index",
      "census_district_rankings",
      "nass_cost_of_pollination"
  ));

  private static final Set<String> RMA_TABLES = new HashSet<>(Arrays.asList(
      "rma_crop_insurance",
      "rma_livestock_insurance"
  ));

  private static final Set<String> ERS_TABLES = new HashSet<>(Arrays.asList(
      "ers_farm_income",
      "ers_farm_income_releases",
      "ers_farm_income_forecast_history",
      "ers_agricultural_trade_outlook",
      "food_dollar_series",
      "ers_meat_supply_disappearance",
      "ers_fertilizer_prices"
  ));

  private static final Set<String> AMS_TABLES = new HashSet<>(Arrays.asList(
      "ams_il_fertilizer_prices"
  ));

  private static final Set<String> WASDE_TABLES = new HashSet<>(Arrays.asList(
      "wasde_livestock_projections"
  ));

  private static final Set<String> FSA_TABLES = new HashSet<>(Arrays.asList(
      "fsa_commodity_payments"
  ));

  private static final Set<String> APHIS_TABLES = new HashSet<>(Arrays.asList(
      "aphis_inspection_reports"
  ));

  private static final Set<String> FAS_TABLES = new HashSet<>(Arrays.asList(
      "fas_export_sales",
      "fas_psd",
      "agricultural_exports",
      "agricultural_imports"
  ));

  @Override
  public String getSchemaResourceName() {
    return "/ag/ag-schema.yaml";
  }

  @Override
  public List<String> getDependencies() {
    return Collections.emptyList();
  }

  @Override
  public void configureSchemaHooks(FileSchemaBuilder builder, Map<String, Object> operand) {
    LOGGER.debug("Configuring hooks for AG schema");

    Set<String> enabledSources = parseEnabledSources(operand);

    for (final String tableName : NASS_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "nass", enabledSources));
    }

    for (final String tableName : RMA_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "rma", enabledSources));
    }

    for (final String tableName : ERS_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "ers", enabledSources));
    }

    for (final String tableName : AMS_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "ams", enabledSources));
    }

    for (final String tableName : WASDE_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "wasde", enabledSources));
    }

    for (final String tableName : FSA_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "fsa", enabledSources));
    }

    for (final String tableName : FAS_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "fas", enabledSources));
    }

    for (final String tableName : APHIS_TABLES) {
      builder.isEnabled(tableName, ctx -> isTableEnabled(tableName, "aphis", enabledSources));
    }

    LOGGER.debug("Configured AG schema hooks: enabledSources={}",
        enabledSources != null ? enabledSources : "all");
  }

  private boolean isTableEnabled(String tableName, String source, Set<String> enabledSources) {
    if (enabledSources != null && !enabledSources.contains(source.toLowerCase())) {
      LOGGER.debug("Table '{}' disabled: source '{}' not in enabledSources", tableName, source);
      return false;
    }
    return true;
  }

  @SuppressWarnings("unchecked")
  private Set<String> parseEnabledSources(Map<String, Object> operand) {
    Object sourcesObj = operand.get("enabledSources");
    if (sourcesObj == null) {
      return null;
    }
    Set<String> sources = new HashSet<>();
    if (sourcesObj instanceof List) {
      for (Object source : (List<Object>) sourcesObj) {
        if (source instanceof String) {
          sources.add(((String) source).toLowerCase());
        }
      }
    } else if (sourcesObj instanceof String[]) {
      for (String source : (String[]) sourcesObj) {
        sources.add(source.toLowerCase());
      }
    }
    return sources;
  }
}
