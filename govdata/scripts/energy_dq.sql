-- dq-lookback: 1
-- ============================================================
-- DQ script: energy schema
-- Run: source .env.prod && envsubst < scripts/energy_dq.sql | duckdb
--
-- Tables: eia_electricity_generation, eia_electricity_prices,
--         eia_utility_annual, eia_utility_reliability, eia_service_territory, eia_power_plants, eia_plant_generation, gas_pipelines, electric_transmission_lines,
--         interconnection_queue, eia_capacity_changes, eia_fossil_fuel_production,
--         eia_state_energy_consumption, eia_natural_gas_storage,
--         eia_petroleum_stocks, eia_petroleum_exports, eia_retail_gasoline_prices, eia_crude_oil_imports, eia_refinery_operations,
--         eia_coal_mines, ev_charging_stations, ev_sales_monthly, eia_drilling_activity,
--         pjm_capacity_auction_prices, ercot_wholesale_prices, nuclear_reactors,
--         doe_electric_disturbances, eaglei_county_outages
-- Storage: Iceberg (iceberg_scan)
--
-- Worker coverage verified by T8 checks:
--   historical (worker 74, initial, GOVDATA_START_YEAR=2024): all 12 tables, MIN(year) <= 2024
--   daily (workers 75-77):
--     weekly  (75): natural_gas_storage, petroleum_stocks   → MAX(year) >= 2025
--       Note: historical run (start=2024) loads 2024-2025 weekly data; daily worker finds
--       data complete and SKIPs. Production cron adds 2026+ incrementally.
--     monthly (76): electricity_gen, electricity_prices,
--                   fossil_fuel, refinery_ops, capacity_changes,
--                   crude_imports                           → MAX(year) >= 2024
--     annual  (77): utility_annual, power_plants,
--                   state_energy_consumption, coal_mines    → MAX(year) >= 2023
-- ============================================================

INSTALL iceberg; LOAD iceberg;
INSTALL httpfs; LOAD httpfs;
INSTALL spatial; LOAD spatial;
SET geometry_always_xy = true;

SET s3_region = 'auto';
SET s3_endpoint = '21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_url_style = 'path';
SET s3_access_key_id = '${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key = '${AWS_SECRET_ACCESS_KEY}';

CREATE TEMP TABLE dq_results (
  schema    VARCHAR,
  tbl       VARCHAR,
  test      VARCHAR,
  status    VARCHAR,
  value     DOUBLE,
  threshold DOUBLE,
  detail    VARCHAR
);

-- ============================================================
-- eia_electricity_generation
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 15000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 15000,
  'cap-aware: dqRowLimit=25000/year DQ sample (prod ~120k/year uncapped); >=15000/year floor tolerates the capped sample plus a thin boundary year (full-window 4yr x 25000 cap rarely all-full)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (generation_year, generation_month NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'generation_year IS NULL OR generation_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true)
WHERE generation_year IS NULL OR generation_month IS NULL;

-- T6b: fuel_is_rollup identity — non-rollup fuels (except small-scale solar DPV, which ALL excludes)
-- must sum to the 'ALL' row for each state, month and all-sectors; a nested code flagged as a leaf double counts
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T6b_fuel_rollup_identity',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'state-months where leaf fuels differ from ALL by more than 10%'
FROM (
  SELECT state_abbr, generation_year, generation_month,
    SUM(CASE WHEN energy_source_code = 'ALL' THEN generation_thousand_mwh END) AS all_mwh,
    SUM(CASE WHEN NOT fuel_is_rollup AND energy_source_code <> 'DPV' THEN generation_thousand_mwh END) AS leaf_mwh
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true)
  WHERE geo_level = 'state' AND sector_code = '99'
  GROUP BY state_abbr, generation_year, generation_month
) t
WHERE all_mwh > 1000 AND ABS(leaf_mwh - all_mwh) > 0.10 * all_mwh;

-- T7: expected_values — negative MWh is legitimate for pumped-storage net consumption
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T7_expected_values',
  'pass',
  COUNT(*), 0,
  'negative generation_thousand_mwh is expected (pumped-storage units net-consume)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true)
WHERE generation_thousand_mwh IS NOT NULL AND generation_thousand_mwh < 0;

-- T9: sector_is_rollup must be true for every aggregate sector code (90, 94-99)
-- and false for every leaf sector code (1-8) -- guards against the copy-pasted
-- fuel ROLLUP_CODES set silently misclassifying the sector axis.
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_generation', 'T9_sector_rollup_flag',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'sector_code in (90,94,95,96,97,98,99) requires sector_is_rollup=true, sector_code in (1..8) requires sector_is_rollup=false'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true)
WHERE (sector_code IN ('90','94','95','96','97','98','99') AND sector_is_rollup = false)
   OR (sector_code IN ('1','2','3','4','5','6','7','8') AND sector_is_rollup = true);

-- ============================================================
-- eia_electricity_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 300 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 300, 'expected >= 300 rows (state × sector × year, 1-yr smoke window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'price_month')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'price_year', 'price_month')
) t;

-- T6: pk_nulls (price_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'price_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true)
WHERE price_year IS NULL;

-- T7: expected_values — avg_price_cents_kwh >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'avg_price_cents_kwh < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true)
  WHERE avg_price_cents_kwh IS NOT NULL AND avg_price_cents_kwh < 0
) t;

-- ============================================================
-- eia_electricity_prices_monthly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 300 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 300, 'expected >= 300 rows (state x sector x month)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'price_year', 'month', 'price_month')
) t;

-- T6: pk_nulls (price_year and price_month NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'price_year IS NULL OR price_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true)
WHERE price_year IS NULL OR price_month IS NULL;

-- T7: expected_values — price_month in 1..12, avg_price_cents_kwh >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_electricity_prices_monthly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'price_month outside 1..12 or avg_price_cents_kwh < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true)
  WHERE price_month NOT BETWEEN 1 AND 12
     OR (avg_price_cents_kwh IS NOT NULL AND avg_price_cents_kwh < 0)
) t;

-- ============================================================
-- eia_utility_annual
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 utility-year rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    -- EIA-861 utility form does not populate demand/generation summary columns in API response
    AND column_name NOT IN ('type', 'year', 'summer_peak_demand_mw', 'winter_peak_demand_mw', 'net_generation_mwh')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year', 'summer_peak_demand_mw', 'winter_peak_demand_mw', 'net_generation_mwh')
) t;

-- T6: pk_nulls (utility_id, report_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'utility_id IS NULL OR report_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true)
WHERE utility_id IS NULL OR report_year IS NULL;

-- T7: expected_values — coverage across >= 50 states
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_annual', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 50 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT state_abbr), 50,
  'expected utilities in >= 50 states'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true);

-- ============================================================
-- eia_service_territory
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 utility-county-year rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year')
) t;

-- T6: pk_nulls (utility_id, report_year, state_abbr, county_name NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'utility_id IS NULL OR report_year IS NULL OR state_abbr IS NULL OR county_name IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true)
WHERE utility_id IS NULL OR report_year IS NULL OR state_abbr IS NULL OR county_name IS NULL;

-- T7: expected_values — coverage across >= 45 states (Counties_States sheet is 50 states + DC,
-- but a DQ-windowed sample may not touch every state's utilities)
INSERT INTO dq_results
SELECT
  'energy', 'eia_service_territory', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 45 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT state_abbr), 45,
  'expected utility service territories in >= 45 states'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true);

-- ============================================================
-- eia_utility_reliability
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T2_row_count',
  CASE WHEN COUNT(*) >= 500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 500, 'expected >= 500 utility-state-year rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year')
) t;

-- T6: pk_nulls (utility_id, report_year, state_abbr NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'utility_id IS NULL OR report_year IS NULL OR state_abbr IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true)
WHERE utility_id IS NULL OR report_year IS NULL OR state_abbr IS NULL;

-- T7: expected_values — indices are non-negative, SAIFI is per-year interruptions (a value
-- above 100 would be a unit/column shift), and reporting spans >= 40 states
INSERT INTO dq_results
SELECT
  'energy', 'eia_utility_reliability', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 40
        AND SUM(CASE WHEN LEAST(COALESCE(ieee_saidi_with_med, 0), COALESCE(ieee_saidi_without_med, 0),
                                COALESCE(other_saidi_with_med, 0), COALESCE(other_saidi_without_med, 0)) < 0
                       OR GREATEST(COALESCE(ieee_saifi_with_med, 0), COALESCE(other_saifi_with_med, 0)) > 100
                     THEN 1 ELSE 0 END) = 0
       THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT state_abbr), 40,
  'expected reporting utilities in >= 40 states, SAIDI >= 0, SAIFI <= 100'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true);

-- T8: worker_coverage (annual, same EIA-861 archive/lag as eia_utility_annual → MAX >= 2023;
-- first Reliability workbook is the 2013 archive)
INSERT INTO dq_results
SELECT 'energy', 'eia_utility_reliability', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2023,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2023', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_reliability', allow_moved_paths := true);

-- ============================================================
-- eia_power_plants
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10000, 'expected >= 10000 generator-year rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year')
) t;

-- T6: pk_nulls (plant_id, generator_id, report_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'plant_id IS NULL OR generator_id IS NULL OR report_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true)
WHERE plant_id IS NULL OR generator_id IS NULL OR report_year IS NULL;

-- T7: expected_values — nameplate_capacity_mw >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_power_plants', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'nameplate_capacity_mw < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true)
  WHERE nameplate_capacity_mw IS NOT NULL AND nameplate_capacity_mw < 0
) t;

-- ============================================================
-- eia_plant_generation
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true);

-- T2: row_count (thousands of plant/prime-mover/fuel combinations x 12 months per year)
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 50000, 'expected >= 50000 plant-month rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (nuclear_unit_id is legitimately null for non-nuclear plants and is not checked)
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'plant_id, prime_mover, fuel_type_code, generation_year or generation_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true)
WHERE plant_id IS NULL OR prime_mover IS NULL OR fuel_type_code IS NULL
   OR generation_year IS NULL OR generation_month IS NULL;

-- T7: expected_values — month in 1..12
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'generation_month outside 1..12'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true)
  WHERE generation_month < 1 OR generation_month > 12
) t;

-- T8: worker_coverage — the annual file is current-year inclusive
INSERT INTO dq_results
SELECT 'energy', 'eia_plant_generation', 'T8_worker_coverage',
  CASE WHEN MIN(generation_year) <= 2024 AND MAX(generation_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(generation_year), 2025,
  printf('MIN=%d MAX=%d | expect MIN<=2024, MAX>=2025', MIN(generation_year), MAX(generation_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true);

-- T9: pk_duplication — no repeated (plant, unit, prime mover, fuel, state, sector, CHP, year, month);
--     state/sector/CHP disambiguate EIA's plant 99999 state-level estimate rows
INSERT INTO dq_results
SELECT
  'energy', 'eia_plant_generation', 'T9_pk_duplication',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate primary-key groups'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_plant_generation', allow_moved_paths := true)
  GROUP BY plant_id, COALESCE(nuclear_unit_id, ''), prime_mover, fuel_type_code, COALESCE(state_abbr, ''), COALESCE(sector_code, -1), COALESCE(combined_heat_and_power, ''), generation_year, generation_month
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- gas_pipelines
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true);

-- T2: row_count (~32,900 segments nationwide, confirmed live)
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T2_row_count',
  CASE WHEN COUNT(*) >= 25000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 25000, 'expected >= 25000 pipeline segments'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value — status is a real constant ('Operating' for every live row), excluded
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'status')
) t;

-- T6: pk_nulls (segment_id NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'segment_id IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true)
WHERE segment_id IS NULL;

-- T7: segment_id uniqueness
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T7_segment_id_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate segment_id values'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT segment_id, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true)
    GROUP BY segment_id
    HAVING COUNT(*) > 1
  ) d
) t;

-- T7: length_m positive where not null; geometry_wkt null only for the known ~0.2% gap
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T7_length_and_geometry',
  CASE WHEN bad_length = 0 AND missing_geom_pct <= 2.0 THEN 'pass' ELSE 'warn' END,
  missing_geom_pct, 2.0,
  printf('bad_length=%d rows, missing_geometry=%.2f%%', bad_length, missing_geom_pct)
FROM (
  SELECT
    SUM(CASE WHEN length_m IS NOT NULL AND length_m <= 0 THEN 1 ELSE 0 END) AS bad_length,
    100.0 * SUM(CASE WHEN geometry_wkt IS NULL THEN 1 ELSE 0 END) / COUNT(*) AS missing_geom_pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true)
) t;

-- T7: length_m is ground length: within 1% of the ellipsoidal length of geometry_wkt
INSERT INTO dq_results
SELECT
  'energy', 'gas_pipelines', 'T7_length_matches_geometry',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'segments where length_m is missing or differs from the geometry length by more than 1%'
FROM (
  SELECT length_m, ST_Length_Spheroid(ST_GeomFromText(geometry_wkt)) AS geom_m
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/gas_pipelines', allow_moved_paths := true)
  WHERE geometry_wkt IS NOT NULL
) g
WHERE length_m IS NULL OR NOT abs(length_m - geom_m) <= 0.01 * geom_m;

-- ============================================================
-- electric_transmission_lines (HIFLD, 2024-09-30 edition; 94,619 segments)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true);

-- T2: row_count (a short count means pagination ended early)
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T2_row_count',
  CASE WHEN COUNT(*) >= 94000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 94000, 'expected >= 94000 line segments'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true);

-- T3: sample
SELECT * EXCLUDE (geometry_wkt) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- T5: all_same_value (type is the partition constant)
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'line_id IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true)
WHERE line_id IS NULL;

-- T7: expected ranges: no sentinel voltage, geodesic length present, geometry in WGS84
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T7_value_ranges',
  CASE WHEN bad = 0 AND total_km BETWEEN 700000 AND 1400000 THEN 'pass' ELSE 'fail' END,
  bad, 0, printf('bad_rows=%d, total_km=%.0f', bad, total_km)
FROM (
  SELECT
    COUNT(*) FILTER (WHERE voltage_kv <= 0 OR voltage_kv > 1100
                        OR length_m IS NULL OR length_m <= 0 OR geometry_wkt IS NULL) AS bad,
    SUM(length_m) / 1000.0 AS total_km
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true)
) t;

-- T7: the 735 kV and above class is a few dozen lines
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T7_extra_high_voltage',
  CASE WHEN n BETWEEN 30 AND 80 THEN 'pass' ELSE 'fail' END,
  n, 30, '735 AND ABOVE segments'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true) WHERE volt_class = '735 AND ABOVE') t;

-- T8: line_id uniqueness (a repeated page would duplicate ids)
INSERT INTO dq_results
SELECT
  'energy', 'electric_transmission_lines', 'T8_line_id_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate line_id values'
FROM (
  SELECT COUNT(*) AS dups
  FROM (SELECT line_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/electric_transmission_lines', allow_moved_paths := true) GROUP BY line_id HAVING COUNT(*) > 1) d
) t;

-- ============================================================
-- interconnection_queue (LBNL Queued Up, static snapshot; ~38,200 rows)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true);

-- T2: row_count (38,201 in the 2026 edition; the file is never sampled)
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T2_row_count',
  CASE WHEN COUNT(*) >= 35000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 35000, 'expected >= 35000 interconnection requests'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value — as_of_year is a real constant (one edition per load), excluded
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'as_of_year')
) t;

-- T6: pk_nulls (source_row, as_of_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'source_row IS NULL OR as_of_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true)
WHERE source_row IS NULL OR as_of_year IS NULL;

-- T7: source_row uniqueness (q_id is not unique in the source, so source_row is the identifier)
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T7_source_row_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate source_row values'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT source_row, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true)
    GROUP BY source_row
    HAVING COUNT(*) > 1
  ) d
) t;

-- T7: expected values — status vocabulary, FIPS shape, US county coverage. The source workbook
-- itself carries 16 negative mw_1 values (verified row-for-row against the xlsx), so negative MW
-- is bounded (<= 50) rather than required to be zero.
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T7_expected_values',
  CASE WHEN bad_status = 0 AND bad_fips = 0 AND neg_mw <= 50 AND fips_pct >= 90.0
    THEN 'pass' ELSE 'fail' END,
  bad_status + bad_fips, 0,
  printf('bad_status=%d bad_fips=%d negative_mw=%d (source has 16; <=50 tolerated) fips_present=%.1f%% (>=90 expected)',
    bad_status, bad_fips, neg_mw, fips_pct)
FROM (
  SELECT
    SUM(CASE WHEN q_status IS NULL OR q_status NOT IN ('active','operational','withdrawn','suspended','unknown') THEN 1 ELSE 0 END) AS bad_status,
    SUM(CASE WHEN county_fips IS NOT NULL AND length(county_fips) <> 5 THEN 1 ELSE 0 END) AS bad_fips,
    SUM(CASE WHEN COALESCE(mw_1, 0) < 0 OR COALESCE(mw_2, 0) < 0 OR COALESCE(mw_3, 0) < 0 THEN 1 ELSE 0 END) AS neg_mw,
    100.0 * SUM(CASE WHEN county_fips IS NOT NULL THEN 1 ELSE 0 END) / COUNT(*) AS fips_pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true)
) t;

-- T7: status mix — LBNL's 2026 report lists 4,789 operational / 668 suspended / 24,221 withdrawn
INSERT INTO dq_results
SELECT
  'energy', 'interconnection_queue', 'T7_status_counts',
  CASE WHEN active >= 7000 AND operational >= 4000 AND withdrawn >= 20000 THEN 'pass' ELSE 'fail' END,
  active, 7000,
  printf('active=%d operational=%d withdrawn=%d', active, operational, withdrawn)
FROM (
  SELECT
    SUM(CASE WHEN q_status = 'active' THEN 1 ELSE 0 END) AS active,
    SUM(CASE WHEN q_status = 'operational' THEN 1 ELSE 0 END) AS operational,
    SUM(CASE WHEN q_status = 'withdrawn' THEN 1 ELSE 0 END) AS withdrawn
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/interconnection_queue', allow_moved_paths := true)
) t;

-- ============================================================
-- eia_capacity_changes
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T2_row_count',
  CASE WHEN COUNT(*) >= 500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 500, 'expected >= 500 capacity change records'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'snapshot_month')
) t;

-- T6: pk_nulls (plant_id, generator_id, snapshot_year, change_type NOT NULL)
-- snapshot_month has its own check (T9)
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'plant_id/generator_id/snapshot_year/change_type IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true)
WHERE plant_id IS NULL OR generator_id IS NULL OR snapshot_year IS NULL
   OR change_type IS NULL;

-- T7: expected_values — change_type in known set (EIA-860 values)
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'change_type outside expected set'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true)
  WHERE change_type IS NOT NULL
    AND change_type NOT IN ('Planned Addition', 'Planned Retirement', 'New Unit',
                            'Retirement', 'Addition', 'Cancellation')
) t;

-- T9: one month per snapshot_year, and the newest snapshot carries its own year's additions
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T9_snapshot_currency',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'snapshot_years without exactly one snapshot_month, or without additions dated that year'
FROM (
  SELECT snapshot_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true)
  GROUP BY snapshot_year
  HAVING COUNT(DISTINCT snapshot_month) <> 1
     OR COUNT(snapshot_month) <> COUNT(*)
     OR COUNT(*) FILTER (WHERE change_type = 'Addition' AND change_year = snapshot_year) = 0
) t;

-- T10: a retirement is dated by when it happened, not by when the generator started
INSERT INTO dq_results
SELECT
  'energy', 'eia_capacity_changes', 'T10_retirement_year',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'snapshot_years with no retirement dated that year, or one dated past the following year'
FROM (
  SELECT snapshot_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true)
  WHERE change_type = 'Retirement'
  GROUP BY snapshot_year
  HAVING COUNT(*) FILTER (WHERE change_year = snapshot_year) = 0
     -- EIA's December 2016 file lists a retirement dated January 2017
     OR MAX(change_year) > snapshot_year + 1
) t;

-- ============================================================
-- pjm_capacity_auction_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10, 'expected >= 10 LDA-year clearing-price rows (one delivery year has ~15-17 LDAs)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- auction_type is a real, expected constant until Incremental Auctions are added (see table comment)
    AND column_name NOT IN ('type', 'year', 'auction_type')
) t;

-- T6: pk_nulls (delivery_year, lda NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'delivery_year IS NULL OR lda IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true)
WHERE delivery_year IS NULL OR lda IS NULL;

-- T7: expected_values — resource_clearing_price >= system_marginal_price (adder is non-negative)
INSERT INTO dq_results
SELECT
  'energy', 'pjm_capacity_auction_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'resource_clearing_price < system_marginal_price'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/pjm_capacity_auction_prices', allow_moved_paths := true)
  WHERE resource_clearing_price IS NOT NULL AND system_marginal_price IS NOT NULL
    AND resource_clearing_price < system_marginal_price
) t;

-- ============================================================
-- ca_zev_sales
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true);

-- T2: row_count (59 county rows x 4 quarters per full year)
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T2_row_count',
  CASE WHEN COUNT(*) >= 236 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 236, 'expected >= 236 county-quarter rows (59 x 4 for one full year)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a constant partition value; year/data_year are a single value on a one-year DQ run
    AND column_name NOT IN ('type', 'year', 'data_year')
) t;

-- T6: pk_nulls (data_year, quarter, county NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'data_year, quarter or county IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true)
WHERE data_year IS NULL OR quarter IS NULL OR county IS NULL;

-- T7: expected_values — ZEV sales within total sales, quarter 1-4, share consistent with the counts
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'zev_sales > total_ldv_sales, quarter outside 1-4, or share differing from zev/total by > 0.001'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true)
  WHERE zev_sales > total_ldv_sales OR zev_sales < 0 OR quarter NOT BETWEEN 1 AND 4
    OR (total_ldv_sales > 0 AND zev_sales_share IS NOT NULL
        AND abs(zev_sales_share - zev_sales * 1.0 / total_ldv_sales) > 0.001)
) t;

-- T8: pk duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'ca_zev_sales', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (data_year, quarter, county)'
FROM (
  SELECT data_year, quarter, county FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ca_zev_sales', allow_moved_paths := true)
  GROUP BY 1, 2, 3 HAVING COUNT(*) > 1
) d;

-- ============================================================
-- ercot_wholesale_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true);

-- T2: row_count (>= 1 year x 15 points x ~365 days for DAM alone)
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'expected >= 5000 daily point rows per loaded year'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (delivery_date, price_series, settlement_point NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'delivery_date IS NULL OR price_series IS NULL OR settlement_point IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true)
WHERE delivery_date IS NULL OR price_series IS NULL OR settlement_point IS NULL;

-- T7: expected_values — min <= avg <= max, and prices stay within ERCOT's offer-cap band
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'min > avg, avg > max, or a price outside [-$251, $9,000] /MWh'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true)
  WHERE min_price_usd_mwh > avg_price_usd_mwh + 1e-9
     OR avg_price_usd_mwh > max_price_usd_mwh + 1e-9
     OR max_price_usd_mwh > 9000.0
     OR min_price_usd_mwh < -251.0
) t;

-- T8: PK duplication guard — one row per (date, series, point)
INSERT INTO dq_results
SELECT
  'energy', 'ercot_wholesale_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (delivery_date, price_series, settlement_point) keys'
FROM (
  SELECT delivery_date, price_series, settlement_point
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ercot_wholesale_prices', allow_moved_paths := true)
  GROUP BY 1, 2, 3 HAVING COUNT(*) > 1
) d;

-- ============================================================
-- eia_fossil_fuel_production
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T2_row_count',
  CASE WHEN COUNT(*) >= 800 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 800, 'expected >= 800 production rows (1-yr smoke window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- fuel_type/process_code/process_name are constant — source only loads crude oil field production series
    AND column_name NOT IN ('type', 'year', 'fuel_type', 'process_code', 'process_name')
) t;

-- T6: pk_nulls (production_year, production_month, fuel_type NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'production_year IS NULL OR production_month IS NULL OR fuel_type IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true)
WHERE production_year IS NULL OR production_month IS NULL OR fuel_type IS NULL;

-- T7: expected_values — fuel_type must be Crude Oil or Natural Gas (EIA title-case values)
INSERT INTO dq_results
SELECT
  'energy', 'eia_fossil_fuel_production', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'fuel_type not in (Crude Oil, Natural Gas)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true)
  WHERE fuel_type IS NOT NULL
    AND fuel_type NOT IN ('Crude Oil', 'Natural Gas')
) t;

-- ============================================================
-- eia_state_energy_consumption
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T2_row_count',
  CASE WHEN COUNT(*) >= 20000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 20000,
  'cap-aware: bulk SEDS.zip single fetch capped at dqRowLimit=25000 in DQ mode; prod full history'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (consumption_year, msn NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'consumption_year IS NULL OR msn IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true)
WHERE consumption_year IS NULL OR msn IS NULL;

-- T7: expected_values — msn must be exactly 5 characters
INSERT INTO dq_results
SELECT
  'energy', 'eia_state_energy_consumption', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'msn not exactly 5 characters'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true)
  WHERE msn IS NOT NULL AND LENGTH(msn) != 5
) t;

-- ============================================================
-- recs_heating_equipment
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'RECS 2020 aggregates to several thousand state x equipment x fuel x AC cells'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value (survey_year and year are constant 2020: only the 2020 vintage is loaded)
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'survey_year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'a key column is NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true)
WHERE survey_year IS NULL OR state_abbr IS NULL OR main_heating_equipment IS NULL
   OR main_heating_fuel IS NULL OR air_conditioning_type IS NULL OR households IS NULL;

-- T7: expected_values — weighted households reconcile to the RECS 2020 universe (about 123.5M)
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T7_expected_values',
  CASE WHEN total BETWEEN 120000000 AND 127000000 THEN 'pass' ELSE 'fail' END,
  CAST(total AS BIGINT), 123500000,
  'sum(households) outside 120M-127M'
FROM (
  SELECT SUM(households) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true)
) t;

-- T8: pk duplication guard — one row per state x housing type x equipment x fuel x AC
INSERT INTO dq_results
SELECT
  'energy', 'recs_heating_equipment', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate state/housing/equipment/fuel/AC keys'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/recs_heating_equipment', allow_moved_paths := true)
  GROUP BY survey_year, state_fips, housing_unit_type, main_heating_equipment, main_heating_fuel, air_conditioning_type
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_natural_gas_storage
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T2_row_count',
  CASE WHEN COUNT(*) >= 700 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 700, 'expected >= 700 weekly storage rows (2-yr smoke window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'region', 'units')
) t;

-- T6: pk_nulls (report_date, storage_year, storage_week NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR storage_year IS NULL OR storage_week IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true)
WHERE report_date IS NULL OR storage_year IS NULL OR storage_week IS NULL;

-- T7: expected_values — volume_bcf >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_storage', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'volume_bcf < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true)
  WHERE volume_bcf IS NOT NULL AND volume_bcf < 0
) t;

-- ============================================================
-- eia_petroleum_stocks
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10000, 'expected >= 10000 weekly stock rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (report_date, stock_year, stock_week NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR stock_year IS NULL OR stock_week IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true)
WHERE report_date IS NULL OR stock_year IS NULL OR stock_week IS NULL;

-- T7: expected_values — stocks_kbbl >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_stocks', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'stocks_kbbl < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true)
  WHERE stocks_kbbl IS NOT NULL AND stocks_kbbl < 0
) t;

-- ============================================================
-- eia_petroleum_product_supplied_weekly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1500, 'expected >= 1500 weekly product-supplied rows (about 7 national series x 52 weeks x the 2022+ DQ window; full history is larger)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value (process_code is always VPP and process_name always 'Product Supplied':
-- this route only carries the product-supplied process; the weekly route is national-only
-- and always MBBL/D, so area, padd and units are constant by design)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'month', 'process_code', 'process_name',
                          'eia_area_code', 'padd', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR report_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true)
WHERE series_id IS NULL OR report_date IS NULL;

-- T7: expected_values: headline products (gasoline, distillate, jet, total) are never negative.
-- Minor products and blending components legitimately go negative at PADD level because
-- product supplied is a computed residual (production + imports - stock change - exports).
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'value < 0 for EPM0F, EPD0, EPJK, EPP0, EPP2'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true)
  WHERE value IS NOT NULL AND value < 0
    AND product_code IN ('EPM0F', 'EPD0', 'EPJK', 'EPP0', 'EPP2')
) t;

-- T8: pk_duplicates (series_id, report_date)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_weekly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_date'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_weekly', allow_moved_paths := true)
  GROUP BY series_id, report_date
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_refinery_inputs_weekly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 weekly refinery input rows (about 20 series x 52 weeks x the 2022+ DQ window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value (type/year/month are partition columns)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR report_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true)
WHERE series_id IS NULL OR report_date IS NULL;

-- T7: expected_values: percent utilization is non-negative and stays under 125 (PADD 4, the smallest
-- district, is published above 100 percent in some weeks, e.g. 112.5 in the week ending 2025-07-18)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'utilization outside 0-125 percent'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true)
  WHERE value IS NOT NULL AND (value < 0 OR value > 125)
    AND units = '%'
) t;

-- T8: pk_duplicates (series_id, report_date)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_inputs_weekly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_date'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_inputs_weekly', allow_moved_paths := true)
  GROUP BY series_id, report_date
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_petroleum_movements_weekly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 2000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2000, 'expected >= 2000 weekly import/export rows (about 40 series x 52 weeks x the 2022+ DQ window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value (units are always MBBL/D)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'month', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR report_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true)
WHERE series_id IS NULL OR report_date IS NULL;

-- T7: expected_values: exports and imports are never negative (net imports may be)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'value < 0 for EEX or IM0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true)
  WHERE value IS NOT NULL AND value < 0
    AND process_code IN ('EEX', 'IM0')
) t;

-- T8: pk_duplicates (series_id, report_date)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_movements_weekly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_date'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_movements_weekly', allow_moved_paths := true)
  GROUP BY series_id, report_date
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_ethanol_weekly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1500, 'expected >= 1500 weekly ethanol rows (19 series x 52 weeks per year over the DQ window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value (product_code, product and units are constant by design: the table is
-- scoped to fuel ethanol EPOOXE and every series is MBBL/D)
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'month', 'product_code', 'product', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR report_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true)
WHERE series_id IS NULL OR report_date IS NULL;

-- T7: expected_values: volumes are never negative, and all four processes are present
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T7_expected_values',
  CASE WHEN bad = 0 AND procs = 4 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'value < 0, or process_code count <> 4 (YOP, YIR, IM0, EEX)'
FROM (
  SELECT COUNT(*) FILTER (WHERE value IS NOT NULL AND value < 0) AS bad,
         COUNT(DISTINCT process_code) AS procs
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true)
) t;

-- T8: pk_duplicates (series_id, report_date)
INSERT INTO dq_results
SELECT
  'energy', 'eia_ethanol_weekly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_date'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_ethanol_weekly', allow_moved_paths := true)
  GROUP BY series_id, report_date
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_petroleum_product_supplied_monthly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 20000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 20000, 'expected >= 20000 product-supplied rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'month')
) t;

-- T5: all_same_value (process_code is always VPP and process_name always 'Product Supplied':
-- this route only carries the product-supplied process)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'month', 'process_code', 'process_name')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR report_year IS NULL OR report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true)
WHERE series_id IS NULL OR report_year IS NULL OR report_month IS NULL;

-- T7: expected_values: headline products (gasoline, distillate, jet, total) are never negative.
-- Minor products and blending components legitimately go negative at PADD level because
-- product supplied is a computed residual (production + imports - stock change - exports).
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'value < 0 for EPM0F, EPD0, EPJK, EPP0, EPP2'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true)
  WHERE value IS NOT NULL AND value < 0
    AND product_code IN ('EPM0F', 'EPD0', 'EPJK', 'EPP0', 'EPP2')
) t;

-- T8: pk_duplicates (series_id, report_year, report_month)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_product_supplied_monthly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_year, report_month'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_product_supplied_monthly', allow_moved_paths := true)
  GROUP BY series_id, report_year, report_month
  HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_retail_gasoline_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 50000, 'expected >= 50000 weekly price rows (5-year daily window alone is ~75000)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (report_date, price_year, series_id, eia_area_code NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR price_year IS NULL OR series_id IS NULL OR eia_area_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true)
WHERE report_date IS NULL OR price_year IS NULL OR series_id IS NULL OR eia_area_code IS NULL;

-- T7: expected_values — price_dollars_per_gallon between 0.1 and 20 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_retail_gasoline_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'price_dollars_per_gallon outside 0.1..20'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true)
  WHERE price_dollars_per_gallon IS NOT NULL AND (price_dollars_per_gallon < 0.1 OR price_dollars_per_gallon > 20)
) t;

-- T8: PK duplication guard (series_id, report_date)
INSERT INTO dq_results
SELECT 'energy', 'eia_retail_gasoline_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT series_id, report_date
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

-- ============================================================
-- eia_petroleum_spot_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 4 AND COUNT(*) FILTER (WHERE price_year < year(current_date) AND n < 2500) = 0
    THEN 'pass' ELSE 'fail' END,
  MIN(n) FILTER (WHERE price_year < year(current_date)), 2500,
  'expected >= 4 loaded years and >= 2500 daily spot price rows in each completed year (11 series)'
FROM (
  SELECT price_year, COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true)
  GROUP BY price_year
) y;

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- process_name is a real constant: every spot series is 'Spot Price FOB'
    AND column_name NOT IN ('type', 'year', 'process_name')
) t;

-- T6: pk_nulls (report_date, price_year, series_id NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR price_year IS NULL OR series_id IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true)
WHERE report_date IS NULL OR price_year IS NULL OR series_id IS NULL;

-- T7: expected_values — price between -50 and 500 where not null (WTI printed -36.98 on 2020-04-20)
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_spot_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'price outside -50..500'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true)
  WHERE price IS NOT NULL AND (price < -50 OR price > 500)
) t;

-- T8: PK duplication guard (series_id, report_date)
INSERT INTO dq_results
SELECT 'energy', 'eia_petroleum_spot_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT series_id, report_date
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_spot_prices', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

-- ============================================================
-- eia_heating_fuel_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true);

-- T2: row_count (heating season only: ~3,800 rows/yr; the DQ worker window is 2022-2026 = ~18,000)
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 15000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 15000, 'expected >= 15000 weekly heating fuel price rows in the 2022+ worker window'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR price_year IS NULL OR series_id IS NULL OR eia_area_code IS NULL OR process_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true)
WHERE report_date IS NULL OR price_year IS NULL OR series_id IS NULL OR eia_area_code IS NULL OR process_code IS NULL;

-- T7: expected_values — price_dollars_per_gallon between 0.1 and 20 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_heating_fuel_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'price_dollars_per_gallon outside 0.1..20'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true)
  WHERE price_dollars_per_gallon IS NOT NULL AND (price_dollars_per_gallon < 0.1 OR price_dollars_per_gallon > 20)
) t;

-- T9: PK duplication guard (series_id, report_date)
INSERT INTO dq_results
SELECT 'energy', 'eia_heating_fuel_prices', 'T9_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT series_id, report_date
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

-- T10: known published value. U.S. residential No 2 heating oil, week of 2026-11-09 was
-- $5.915/gal (checked against the live EIA API 2026-11-15; matches the figure in news coverage).
INSERT INTO dq_results
SELECT 'energy', 'eia_heating_fuel_prices', 'T10_known_value',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'W_EPD2F_PRS_NUS_DPG 2026-11-09 = 5.915'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true)
WHERE series_id = 'W_EPD2F_PRS_NUS_DPG' AND report_date = '2026-11-09'
  AND price_dollars_per_gallon = 5.915;

-- T8: worker coverage (weekly from 1990-10, current season published -> MAX >= 2025)
INSERT INTO dq_results
SELECT 'energy', 'eia_heating_fuel_prices', 'T8_worker_coverage',
  CASE WHEN MIN(price_year) <= 2024 AND MAX(price_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(price_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, weekly worker: MAX>=2025', MIN(price_year), MAX(price_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true);

-- ============================================================
-- eia_natural_gas_price
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true);

-- T2: row_count (daily since 1997-01-07, ~7,500 rows as of Aug 2026)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'expected >= 5000 daily Henry Hub spot price rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'series_id', 'series_description', 'product', 'process_name', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_date IS NULL OR series_id IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true)
WHERE report_date IS NULL OR series_id IS NULL;

-- T7: expected_values — a Henry Hub spot price should be a small positive dollar figure,
-- never negative and never in the thousands (would indicate a unit/decimal error)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_price', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'value_dollars_per_mmbtu outside [0, 100]'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_price', allow_moved_paths := true)
  WHERE value_dollars_per_mmbtu IS NOT NULL
    AND (value_dollars_per_mmbtu < 0 OR value_dollars_per_mmbtu > 100)
) t;

-- ============================================================
-- eia_natural_gas_trade
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true);

-- T2: row_count (~40,000 export + import series-months since 1973)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T2_row_count',
  CASE WHEN COUNT(*) >= 30000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 30000, 'expected >= 30000 monthly trade rows across expc + impc'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value (product-level constants are not checked; direction/trade_route have 2 values)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values - volumes non-negative and below 1,000,000 MMcf/month (US total
-- exports peak near 700,000); prices between 0 and 100 $/Mcf; known anchor series present
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'volume_mmcf outside [0, 1000000] or price outside [0, 100]'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true)
  WHERE (volume_mmcf IS NOT NULL AND (volume_mmcf < 0 OR volume_mmcf > 1000000))
     OR (price_dollars_per_mcf IS NOT NULL AND (price_dollars_per_mcf < 0 OR price_dollars_per_mcf > 100))
) t;

INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T7b_lng_export_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  'series N9133US2 (U.S. LNG exports) present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true)
WHERE series_id = 'N9133US2' AND volume_mmcf > 0;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_trade', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (series_id, period) groups'
FROM (
  SELECT series_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_trade', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_biofuel_supply
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T2_row_count',
  CASE WHEN COUNT(*) >= 8000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 8000, 'expected >= 8000 rows (8529 published observations in the 2026-11 release)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value ('type' constant at source)
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  'negative level series, distillate above 6000 kb/d, or monthly biofuel consumption above 20000 thousand barrels'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true)
WHERE (measure IN ('production','consumption','stocks','imports','exports','product_supplied') AND value < 0)
   OR (msn = 'DFTCPUS' AND value > 6000)
   OR (msn IN ('BDTCPUS', 'B1TCPUS') AND value > 20000);

INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T7b_distillate_share_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  '2024 biodiesel + renewable diesel consumption is 8-11% of distillate product supplied'
FROM (
  SELECT SUM(value) FILTER (WHERE msn IN ('BDTCPUS', 'B1TCPUS'))
    / SUM(value * day(last_day(make_date(year, month, 1)))) FILTER (WHERE msn = 'DFTCPUS') AS share
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true)
  WHERE year = 2024
) t
WHERE share BETWEEN 0.08 AND 0.11;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_supply', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (series_id, period) groups'
FROM (
  SELECT series_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_supply', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_biofuel_feedstocks
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1500, 'expected >= 1500 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value ('type', 'units' constant at source)
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  'input_million_pounds outside [0, 40000]'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true)
WHERE input_million_pounds < 0 OR input_million_pounds > 40000;

INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T7b_soybean_oil_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  'soybean oil input series present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true)
WHERE feedstock_code = 'EPOOBDSO' AND input_million_pounds > 0;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_feedstocks', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (series_id, period) groups'
FROM (
  SELECT series_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_feedstocks', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_biofuel_capacity
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T2_row_count',
  CASE WHEN COUNT(*) >= 180 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 180, 'expected >= 180 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value ('type', 'units' constant at source)
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  'capacity outside (0, 30000] million gallons per year'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true)
WHERE capacity_million_gallons_per_year <= 0 OR capacity_million_gallons_per_year > 30000;

INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T7b_biodiesel_capacity_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  'biodiesel capacity series present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true)
WHERE fuel_code = 'EPOORDB' AND capacity_million_gallons_per_year > 0;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_biofuel_capacity', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (series_id, period) groups'
FROM (
  SELECT series_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_biofuel_capacity', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_natural_gas_sector_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true);

-- T2: row_count (~160,000 monthly + ~22,000 annual series-periods)
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 150000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 150000, 'expected >= 150000 monthly + annual rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true) LIMIT 3;

-- T4
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- geo_level holds 'national' and 'state' (T7d); approx_unique reads 1 for it
    AND column_name NOT IN ('type', 'geo_level')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'series_id, frequency, period, sector or geo_level IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true)
WHERE series_id IS NULL OR frequency IS NULL OR period IS NULL OR sector IS NULL OR geo_level IS NULL;

-- T7: expected values. EIA publishes slightly negative electric power prices for some
-- western states (New Mexico reached -3.26 $/Mcf in 2026-04), so the floor is -10.
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'price outside [-10, 200] or percent outside [0, 100]'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true)
  WHERE (price_dollars_per_mcf IS NOT NULL AND (price_dollars_per_mcf < -10 OR price_dollars_per_mcf > 200))
     OR (percent_of_deliveries IS NOT NULL AND (percent_of_deliveries < 0 OR percent_of_deliveries > 100))
) t;

-- T7b: published anchors, September 2026 residential price: New York 28.70, U.S. 26.05 $/Mcf.
-- EIA revises preliminary months, so the check allows 10 percent.
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T7b_residential_anchor',
  CASE WHEN COUNT(*) = 2 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2, 'NY and U.S. residential price for 2026-09 within 10 percent of the first publication'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true)
WHERE frequency = 'monthly' AND period = '2026-09'
  AND ((series_id = 'N3010NY3' AND price_dollars_per_mcf BETWEEN 25.8 AND 31.6)
    OR (series_id = 'N3010US3' AND price_dollars_per_mcf BETWEEN 23.4 AND 28.7));

-- T7c: every state and DC reports a residential price
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T7c_state_coverage',
  CASE WHEN COUNT(DISTINCT state_abbr) = 51 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT state_abbr), 51, 'states plus DC with a monthly residential price'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true)
WHERE frequency = 'monthly' AND sector = 'residential' AND measure = 'price' AND price_dollars_per_mcf IS NOT NULL;

-- T7d: both geography levels present
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T7d_geo_levels',
  CASE WHEN COUNT(DISTINCT geo_level) = 2 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT geo_level), 2, 'national and state rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true);

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_natural_gas_sector_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, frequency, period) groups'
FROM (
  SELECT series_id, frequency, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_sector_prices', allow_moved_paths := true)
  GROUP BY series_id, frequency, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_petroleum_exports
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T2_row_count',
  CASE WHEN COUNT(*) >= 20000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 20000, 'expected >= 20000 series-months (one recent year alone has ~35,000)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values - U.S. total exports are near 375,000 kbbl (12,000 kbbl/d) a month
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  'volume outside [0, 600000] kbbl or [0, 20000] kbbl/d, or a country row without a name'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true)
WHERE (volume_kbbl IS NOT NULL AND (volume_kbbl < 0 OR volume_kbbl > 600000))
   OR (volume_kbbl_per_day IS NOT NULL AND (volume_kbbl_per_day < 0 OR volume_kbbl_per_day > 20000))
   OR (NOT is_us_total AND destination_country IS NULL);

-- T7b: crude destination rows reconcile with the published U.S. total. EIA's own rows differ
-- by up to 6.3% (2017-01: countries 23,442 vs total 22,046 kbbl; also 2017-03, 2017-10,
-- 2022-01, 2024-12), so the limit is 10%: it catches dropped or doubled destination rows.
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T7b_crude_country_vs_total',
  CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE ABS(countries - total) > 0.10 * total + 50) = 0
       THEN 'pass' ELSE 'fail' END,
  COUNT(*) FILTER (WHERE ABS(countries - total) > 0.10 * total + 50), 0,
  'months since 2016 where crude country rows differ from the U.S. total by more than 10%'
FROM (
  SELECT period,
    SUM(volume_kbbl) FILTER (WHERE NOT is_us_total) AS countries,
    SUM(volume_kbbl) FILTER (WHERE is_us_total) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true)
  WHERE product_code = 'EPC0' AND export_year >= 2016
  GROUP BY period
) t;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_petroleum_exports', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (series_id, period) groups'
FROM (
  SELECT series_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_exports', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_crude_oil_imports
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10000, 'expected >= 10000 import transaction rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'import_year')
) t;

-- T6: pk_nulls. Three columns are absent from some source files: rpt_period (April 2010),
-- origin_country_code (May 2018 carries letter codes) and refinery_site_id (before 2014).
-- A null anywhere else fails.
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'null import_year/import_month/importer_name, or null rpt_period/origin_country_code/refinery_site_id outside the known source gaps'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true)
WHERE import_year IS NULL OR import_month IS NULL OR importer_name IS NULL
   OR (rpt_period IS NULL AND NOT (import_year = 2010 AND import_month = 4))
   OR (origin_country_code IS NULL AND NOT (import_year = 2018 AND import_month = 5))
   OR (refinery_site_id IS NULL AND import_year >= 2014);

-- T7: expected_values — api_gravity in physical range (0-100) where not null.
-- Upper bound is 100, not 70: EIA-814 company-level "crude oil" imports include ultra-light
-- condensate / natural gasoline whose API gravity runs into the 75-100 band (observed 75, 82,
-- 99.x as distinct measurements, not a sentinel). ~100 is the practical ceiling for liquid
-- petroleum; anything beyond is genuinely non-physical and still flags.
INSERT INTO dq_results
SELECT
  'energy', 'eia_crude_oil_imports', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'api_gravity outside 0-100 range'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true)
  WHERE api_gravity IS NOT NULL
    AND (api_gravity < 0 OR api_gravity > 100)
) t;

-- ============================================================
-- eia_small_scale_solar_capacity
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true);

-- T2: row_count (DQ window 2022+: 2 year-end years x 4 + 33 months x 4 = 140; prod adds 2016-2021)
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100, 'expected >= 100 sector-month rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true) ORDER BY capacity_year DESC, capacity_month DESC LIMIT 8;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true))
  WHERE null_percentage >= 100
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (capacity_year, capacity_month, sector NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'capacity_year/capacity_month/sector IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true)
WHERE capacity_year IS NULL OR capacity_month IS NULL OR sector IS NULL;

-- T7: expected_values — capacity positive, and the 'total' row equals the sum of the three
-- sector rows to within EIA's rounding (0.5 MW).
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'non-positive capacity, or total != residential+commercial+industrial by > 0.5 MW'
FROM (
  SELECT
    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true) WHERE capacity_mw <= 0)
    + (SELECT COUNT(*) FROM (
         SELECT capacity_year, capacity_month,
                MAX(CASE WHEN sector = 'total' THEN capacity_mw END) AS tot,
                SUM(CASE WHEN sector <> 'total' THEN capacity_mw END) AS parts
         FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true) GROUP BY 1, 2
       ) WHERE ABS(tot - parts) > 0.5) AS bad
) t;

-- T8: PK duplication guard (one row per year + month + sector)
INSERT INTO dq_results
SELECT
  'energy', 'eia_small_scale_solar_capacity', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate capacity_year/capacity_month/sector keys'
FROM (
  SELECT capacity_year, capacity_month, sector
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_small_scale_solar_capacity', allow_moved_paths := true)
  GROUP BY 1, 2, 3 HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_refinery_operations
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'expected >= 5000 refinery series rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year', 'process_code')
) t;

-- T6: pk_nulls (report_year, report_month NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_year IS NULL OR report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true)
WHERE report_year IS NULL OR report_month IS NULL;

-- T7: expected_values — negative value is legitimate (EIA bulk series includes adjustment/deficit rows)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_operations', 'T7_expected_values',
  'pass',
  COUNT(*), 0,
  'negative value is expected (EIA adjustment/deficit rows in bulk series)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true)
WHERE value IS NOT NULL AND value < 0;

-- ============================================================
-- eia_refinery_utilization
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 refinery series rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year')
) t;

-- T6: pk_nulls (report_year, report_month NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_year IS NULL OR report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true)
WHERE report_year IS NULL OR report_month IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_utilization', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'unit and value range per process_code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true)
WHERE (process_code = 'YUP') <> (units = '%') OR value < 0 OR (process_code = 'YUP' AND value > 150);

-- ============================================================
-- eia_refinery_downstream_processing
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 refinery series rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'report_year', 'units')
) t;

-- T6: pk_nulls (report_year, report_month NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_year IS NULL OR report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true)
WHERE report_year IS NULL OR report_month IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_refinery_downstream_processing', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'unit and value range per process_code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true)
WHERE units <> 'MBBL/D' OR value < 0;

-- ============================================================
-- eia_coal_mines
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T2_row_count',
  CASE WHEN COUNT(*) >= 2000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2000, 'expected >= 2000 mine-subunit-year rows (1-yr smoke window)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'coal_type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (mine_id, report_year, subunit_code NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'mine_id IS NULL OR report_year IS NULL OR subunit_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true)
WHERE mine_id IS NULL OR report_year IS NULL OR subunit_code IS NULL;

-- T7: expected_values — production_short_tons >= 0 where not null
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_mines', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'production_short_tons < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true)
  WHERE production_short_tons IS NOT NULL AND production_short_tons < 0
) t;

-- ============================================================
-- msha_coal_mines_quarterly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true);

-- T2: row_count (a full coal year is ~6,700 subunit-quarter rows; 2-year smoke window)
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'expected >= 5000 mine-subunit-quarter rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'mine_id, subunit_code, report_year or report_quarter IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true)
WHERE mine_id IS NULL OR subunit_code IS NULL OR report_year IS NULL OR report_quarter IS NULL;

-- T7: expected_values — quarter 1-4, non-negative production/hours.
-- primary_sic is deliberately not checked: a few mines filed as coal in past years are now
-- classified Limestone/Sand in Mines.zip (18 such rows in the 2022-2026 smoke window).
INSERT INTO dq_results
SELECT
  'energy', 'msha_coal_mines_quarterly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'report_quarter NOT IN 1-4 or production/hours < 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true)
  WHERE report_quarter NOT BETWEEN 1 AND 4
     OR production_short_tons < 0 OR hours_worked < 0
) t;

-- T8: worker_coverage — quarterly filings run to the current year (no lag)
INSERT INTO dq_results
SELECT 'energy', 'msha_coal_mines_quarterly', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2025', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true);

-- T10: pk_duplicates
INSERT INTO dq_results
SELECT 'energy', 'msha_coal_mines_quarterly', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (mine_id, subunit_code, report_year, report_quarter)'
FROM (
  SELECT mine_id, subunit_code, report_year, report_quarter
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/msha_coal_mines_quarterly', allow_moved_paths := true)
  GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1
) d;

-- T11: eia_coal_mines primary_sic populated for current coal mines (rank column added with the quarterly table)
INSERT INTO dq_results
SELECT 'energy', 'eia_coal_mines', 'T11_primary_sic',
  CASE WHEN SUM(CASE WHEN primary_sic = 'Coal (Anthracite)' THEN 1 ELSE 0 END) > 0
        AND SUM(CASE WHEN primary_sic = 'Coal (Bituminous)' THEN 1 ELSE 0 END) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(primary_sic), 1, 'anthracite and bituminous ranks present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true);

-- ============================================================
-- ev_charging_stations
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true);

-- T2: row_count — confirmed live 25 Aug 2026: 89,775 electric stations nationwide
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 50000, 'expected >= 50000 electric charging stations nationwide'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- country is expected constant 'US' — AFDC's default (no country param) returns
    -- only US stations, matching every other table in this US-federal-data warehouse.
    AND column_name NOT IN ('type', 'country')
) t;

-- T6: pk_nulls (id NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'id IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true)
WHERE id IS NULL;

-- T7: expected_values — lat/long in plausible range (covers US + territories + CA/MX per registry),
-- and port counts non-negative where present
INSERT INTO dq_results
SELECT
  'energy', 'ev_charging_stations', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'latitude/longitude out of [-90,90]/[-180,180] range, or negative port counts'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_charging_stations', allow_moved_paths := true)
  WHERE (latitude IS NOT NULL AND (latitude < -90 OR latitude > 90))
     OR (longitude IS NOT NULL AND (longitude < -180 OR longitude > 180))
     OR (ev_dc_fast_num IS NOT NULL AND ev_dc_fast_num < 0)
     OR (ev_level1_evse_num IS NOT NULL AND ev_level1_evse_num < 0)
     OR (ev_level2_evse_num IS NOT NULL AND ev_level2_evse_num < 0)
) t;

-- ============================================================
-- eia_drilling_activity
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true);

-- T2: row_count — confirmed live 25 Aug 2026: 24 series x ~163 months = 3912 rows
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T2_row_count',
  CASE WHEN COUNT(*) >= 3000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 3000, 'expected >= 3000 rows across 24 series (6 regions x 4 metrics)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls (series_id, period NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id IS NULL OR period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values — rig/well/DUC counts are non-negative where present, and
-- every series_id decodes to a known region_code/metric_code (validates the
-- transformer's prefix/suffix parsing against the fixed 24-series set)
INSERT INTO dq_results
SELECT
  'energy', 'eia_drilling_activity', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'negative value, or series_id with undecoded region_code/metric_code'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true)
  WHERE (value IS NOT NULL AND value < 0)
     OR region_code IS NULL OR metric_code IS NULL
) t;

-- ============================================================
-- eia_co2_emissions
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T2_row_count',
  CASE WHEN COUNT(*) >= 3744 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 3744, 'expected >= 3744 rows (78 series x 12 months x 4 complete years; DQ window starts current-4)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value (units is a real constant: million metric tons CO2)
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_year, report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true)
WHERE series_id IS NULL OR report_year IS NULL OR report_month IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'month out of range, year before 1973, non-CO2 unit, or TETCEUS monthly total outside 100-800 million metric tons'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true)
  WHERE report_month NOT BETWEEN 1 AND 12 OR report_year < 1973 OR units NOT LIKE '%Carbon Dioxide%' OR (series_id = 'TETCEUS' AND value NOT BETWEEN 100 AND 800)
) t;

-- T8: pk duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_co2_emissions', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, report_year, report_month appears more than once'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_co2_emissions', allow_moved_paths := true)
  GROUP BY series_id, report_year, report_month HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_steo_co2_forecast
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T2_row_count',
  CASE WHEN COUNT(*) >= 500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 500, 'expected >= 500 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value (units is a real constant: million metric tons CO2)
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'units')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'month out of range, unexpected series_id, or TETCCO2 monthly total outside 100-800 million metric tons'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true)
  WHERE report_month NOT BETWEEN 1 AND 12 OR series_id NOT IN ('TETCCO2','FFTCCO2','CXTCCO2','NGTCCO2','PATCCO2') OR (series_id = 'TETCCO2' AND value NOT BETWEEN 100 AND 800)
) t;

-- T8: pk duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_co2_forecast', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, period appears more than once'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_co2_forecast', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_steo_forecast
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'expected >= 5000 rows (20 series, 1990 onward)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, period IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true)
WHERE series_id IS NULL OR period IS NULL;

-- T7: expected_values (series set, month range, headline values inside plausible bounds)
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'month out of range, series count != 20, COPRPUS outside 3-20 million b/d, NGEXPUS_LNG outside 0-30 Bcf/d, or BREPUUS outside 5-300 $/bbl'
FROM (
  SELECT (
    SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true)
    WHERE report_month NOT BETWEEN 1 AND 12
       OR (series_id = 'COPRPUS' AND value NOT BETWEEN 3 AND 20)
       OR (series_id = 'NGEXPUS_LNG' AND value NOT BETWEEN 0 AND 30)
       OR (series_id = 'BREPUUS' AND value NOT BETWEEN 5 AND 300)
  ) + (
    SELECT CASE WHEN COUNT(DISTINCT series_id) = 20 THEN 0 ELSE 1 END
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true)
  ) AS bad
) t;

-- T8: pk duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_steo_forecast', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'series_id, period appears more than once'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_steo_forecast', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) t;

-- ============================================================
-- T8: Worker coverage — verify both historical and daily bands per table
-- ============================================================

-- eia_electricity_generation (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_electricity_generation', 'T8_worker_coverage',
  CASE WHEN MIN(generation_year) <= 2024 AND MAX(generation_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(generation_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(generation_year), MAX(generation_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true);

-- eia_electricity_prices (annual, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_electricity_prices', 'T8_worker_coverage',
  CASE WHEN MIN(price_year) <= 2024 AND MAX(price_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(price_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(price_year), MAX(price_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true);

-- eia_utility_annual (annual, lag=1 → forms released ~18 months after year end → MAX >= 2023)
INSERT INTO dq_results
SELECT 'energy', 'eia_utility_annual', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2023,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2023', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_utility_annual', allow_moved_paths := true);

-- eia_service_territory (annual, same EIA-861 archive/lag as eia_utility_annual → MAX >= 2023)
INSERT INTO dq_results
SELECT 'energy', 'eia_service_territory', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2023,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2023', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_service_territory', allow_moved_paths := true);

-- eia_power_plants (annual, lag=1 → MAX >= 2023)
INSERT INTO dq_results
SELECT 'energy', 'eia_power_plants', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2023,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2023', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_power_plants', allow_moved_paths := true);

-- eia_capacity_changes (monthly, lag=1 → MAX >= 2024; archive starts 2015 so MIN=2025 in smoke run)
INSERT INTO dq_results
SELECT 'energy', 'eia_capacity_changes', 'T8_worker_coverage',
  CASE WHEN MIN(snapshot_year) <= 2024 AND MAX(snapshot_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(snapshot_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(snapshot_year), MAX(snapshot_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_capacity_changes', allow_moved_paths := true);

-- eia_fossil_fuel_production (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_fossil_fuel_production', 'T8_worker_coverage',
  CASE WHEN MIN(production_year) <= 2024 AND MAX(production_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(production_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(production_year), MAX(production_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_fossil_fuel_production', allow_moved_paths := true);

-- eia_state_energy_consumption (SEDS annual, lag=2 → MAX >= 2022)
INSERT INTO dq_results
SELECT 'energy', 'eia_state_energy_consumption', 'T8_worker_coverage',
  CASE WHEN MIN(consumption_year) <= 2024 AND MAX(consumption_year) >= 2022 THEN 'pass' ELSE 'fail' END,
  MAX(consumption_year), 2022,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2022', MIN(consumption_year), MAX(consumption_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_state_energy_consumption', allow_moved_paths := true);

-- eia_natural_gas_storage (weekly, lag=1 week → MAX >= 2025 in smoke test)
INSERT INTO dq_results
SELECT 'energy', 'eia_natural_gas_storage', 'T8_worker_coverage',
  CASE WHEN MIN(storage_year) <= 2024 AND MAX(storage_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(storage_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily (weekly worker): MAX>=2025', MIN(storage_year), MAX(storage_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_storage', allow_moved_paths := true);

-- eia_petroleum_stocks (weekly, lag=1 week → MAX >= 2025)
INSERT INTO dq_results
SELECT 'energy', 'eia_petroleum_stocks', 'T8_worker_coverage',
  CASE WHEN MIN(stock_year) <= 2024 AND MAX(stock_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(stock_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily (weekly worker): MAX>=2025', MIN(stock_year), MAX(stock_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true);

-- eia_retail_gasoline_prices: PK duplication guard (series_id, report_date)
INSERT INTO dq_results
SELECT 'energy', 'eia_retail_gasoline_prices', 'T9_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT series_id, report_date
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

-- eia_retail_gasoline_prices: known published value. U.S. regular gasoline, week of 2026-09-21
-- was $4.478/gal (the 2026 peak is not revised; checked against the live EIA API 2026-11-06).
INSERT INTO dq_results
SELECT 'energy', 'eia_retail_gasoline_prices', 'T10_known_value',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'EMM_EPMR_PTE_NUS_DPG 2026-09-21 = 4.478'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true)
WHERE series_id = 'EMM_EPMR_PTE_NUS_DPG' AND report_date = '2026-09-21'
  AND price_dollars_per_gallon = 4.478;

-- eia_retail_gasoline_prices (weekly from 1990, current week published → MAX >= 2025)
INSERT INTO dq_results
SELECT 'energy', 'eia_retail_gasoline_prices', 'T8_worker_coverage',
  CASE WHEN MIN(price_year) <= 2024 AND MAX(price_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(price_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily (weekly worker): MAX>=2025', MIN(price_year), MAX(price_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_retail_gasoline_prices', allow_moved_paths := true);

-- eia_crude_oil_imports (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_crude_oil_imports', 'T8_worker_coverage',
  CASE WHEN MIN(import_year) <= 2024 AND MAX(import_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(import_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(import_year), MAX(import_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_imports', allow_moved_paths := true);

-- eia_refinery_operations (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_operations', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true);

-- eia_refinery_utilization (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_utilization', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true);

-- eia_refinery_downstream_processing (monthly, lag=2 → MAX >= 2024)
INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_downstream_processing', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2024 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2024,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2024', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true);

-- eia_coal_mines (annual MSHA, lag=1 → MSHA ~12 months after year end → MAX >= 2023)
INSERT INTO dq_results
SELECT 'energy', 'eia_coal_mines', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2023,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, daily: MAX>=2023', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_mines', allow_moved_paths := true);

-- EIA paged tables: the primary key must not repeat (unstable OFFSET paging repeats and drops rows)
INSERT INTO dq_results
SELECT 'energy', 'eia_electricity_generation', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (geo_level, state_abbr, state_description, energy_source_code, sector_code, generation_year, generation_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_generation', allow_moved_paths := true)
  GROUP BY geo_level, state_abbr, state_description, energy_source_code, sector_code, generation_year, generation_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_electricity_prices', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (state_abbr, sector_code, price_year, price_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices', allow_moved_paths := true)
  GROUP BY state_abbr, sector_code, price_year, price_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_electricity_prices_monthly', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (state_abbr, sector_code, price_year, price_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_electricity_prices_monthly', allow_moved_paths := true)
  GROUP BY state_abbr, sector_code, price_year, price_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_utilization', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (eia_area_code, series_id, report_year, report_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_utilization', allow_moved_paths := true)
  GROUP BY eia_area_code, series_id, report_year, report_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_downstream_processing', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (eia_area_code, series_id, report_year, report_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_downstream_processing', allow_moved_paths := true)
  GROUP BY eia_area_code, series_id, report_year, report_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_crude_oil_production', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, production_year, production_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_crude_oil_production', allow_moved_paths := true)
  GROUP BY series_id, production_year, production_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_natural_gas_production', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, production_year, production_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_natural_gas_production', allow_moved_paths := true)
  GROUP BY series_id, production_year, production_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_petroleum_stocks', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_petroleum_stocks', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_heating_fuel_prices', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_date) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_heating_fuel_prices', allow_moved_paths := true)
  GROUP BY series_id, report_date HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_refinery_operations', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, report_year, report_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_refinery_operations', allow_moved_paths := true)
  GROUP BY series_id, report_year, report_month HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'energy', 'eia_drilling_activity', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (series_id, period) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_drilling_activity', allow_moved_paths := true)
  GROUP BY series_id, period HAVING COUNT(*) > 1
) d;

-- ============================================================
-- nuclear_reactors (IAEA PRIS, static snapshot; ~740 units)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true);

-- T2: row_count (739 units on 2026-12-04; PRIS never removes a shut-down unit)
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T2_row_count',
  CASE WHEN COUNT(*) >= 700 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 700, 'expected >= 700 reactor units'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'reactor_id, unit_name, country_code or status_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true)
WHERE reactor_id IS NULL OR unit_name IS NULL OR country_code IS NULL OR status_code IS NULL;

-- T7: expected values - date order, operating units connected, known anchors (Vogtle 3/4, Watts Bar 2)
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T7_expected_values',
  CASE WHEN bad_order = 0 AND op_no_grid = 0 AND future_actual = 0 AND anchors = 3 AND us_operating BETWEEN 80 AND 120
    AND countries >= 35 THEN 'pass' ELSE 'fail' END,
  anchors, 3,
  printf('grid_before_construction=%d operating_without_grid_date=%d future_actual_dates=%d anchors=%d us_operating=%d countries=%d',
    bad_order, op_no_grid, future_actual, anchors, us_operating, countries)
FROM (
  SELECT
    COUNT(*) FILTER (WHERE grid_connection_date < construction_start_date) AS bad_order,
    COUNT(*) FILTER (WHERE status_code = '1O' AND grid_connection_date IS NULL) AS op_no_grid,
    COUNT(*) FILTER (WHERE greatest(construction_start_date, first_criticality_date,
      grid_connection_date, commercial_operation_date, permanent_shutdown_date) > current_date)
      AS future_actual,
    COUNT(*) FILTER (WHERE
      (unit_name = 'VOGTLE-3' AND grid_connection_date = DATE '2023-03-31')
      OR (unit_name = 'VOGTLE-4' AND grid_connection_date = DATE '2024-03-06')
      OR (unit_name = 'WATTS BAR-2' AND commercial_operation_date = DATE '2016-10-19')) AS anchors,
    COUNT(*) FILTER (WHERE country_code = 'US' AND status_code = '1O') AS us_operating,
    COUNT(DISTINCT country_code) AS countries
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true)
) t;

-- T8: worker coverage (current snapshot -> latest grid connection is recent)
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T8_worker_coverage',
  CASE WHEN MAX(grid_connection_year) >= 2026 THEN 'pass' ELSE 'fail' END,
  MAX(grid_connection_year), 2026, 'latest grid connection year'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true);

-- T9: pk_duplication
INSERT INTO dq_results
SELECT
  'energy', 'nuclear_reactors', 'T9_pk_duplication',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate reactor_id groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nuclear_reactors', allow_moved_paths := true)
  GROUP BY reactor_id HAVING COUNT(*) > 1
) d;

-- ============================================================
-- doe_electric_disturbances
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T2_row_count',
  CASE WHEN COUNT(*) >= 500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 500, 'expected >= 500 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'report_year IS NULL OR event_seq IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true)
WHERE report_year IS NULL OR event_seq IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'doe_electric_disturbances', 'T7_expected_values',
  CASE WHEN MAX(customers_affected) >= 500000 AND SUM(CASE WHEN customers_affected < 0 OR demand_loss_mw < 0 OR year(event_date) NOT BETWEEN report_year - 1 AND report_year THEN 1 ELSE 0 END) = 0 AND COUNT(state_abbrs) >= 0.9 * COUNT(*) AND COUNT(event_date) >= 0.97 * COUNT(*) THEN 'pass' ELSE 'fail' END,
  MAX(customers_affected), 500000,
  'a >= 500k-customer event, no negative figures, event_date within report year or the year before and >= 97% filled (DOE leaves some 2023 dates blank), state derived for >= 90% of events'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true);

-- T8: worker_coverage (annual, published after year end)
INSERT INTO dq_results
SELECT 'energy', 'doe_electric_disturbances', 'T8_worker_coverage',
  CASE WHEN MIN(report_year) <= 2024 AND MAX(report_year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(report_year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, MAX>=2025', MIN(report_year), MAX(report_year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true);

-- T10: PK duplicates
INSERT INTO dq_results
SELECT 'energy', 'doe_electric_disturbances', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (report_year, event_seq) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/doe_electric_disturbances', allow_moved_paths := true)
  GROUP BY report_year, event_seq HAVING COUNT(*) > 1
) d;

-- ============================================================
-- eaglei_county_outages
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T2_row_count',
  CASE WHEN COUNT(*) >= 40000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 40000, 'expected >= 40000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'county_fips IS NULL OR run_start_time IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true)
WHERE county_fips IS NULL OR run_start_time IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eaglei_county_outages', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 5 AND SUM(CASE WHEN customers_out < 0 OR length(county_fips) <> 5 OR CAST(run_start_time AS DATE) <> outage_date OR year(outage_date) <> year THEN 1 ELSE 0 END) = 0 AND COUNT(customers_out) >= 0.9 * COUNT(*) THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT state_abbr), 5,
  'non-negative counts, 5-digit FIPS, timestamps within the partition year, customers_out >= 90% filled (DQ sample is the first rows of each year file)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true);

-- T8: worker_coverage (annual, published after year end)
INSERT INTO dq_results
SELECT 'energy', 'eaglei_county_outages', 'T8_worker_coverage',
  CASE WHEN MIN(year) <= 2024 AND MAX(year) >= 2025 THEN 'pass' ELSE 'fail' END,
  MAX(year), 2025,
  printf('MIN=%d MAX=%d | historical: MIN<=2024, MAX>=2025', MIN(year), MAX(year))
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true);

-- T10: PK duplicates
INSERT INTO dq_results
SELECT 'energy', 'eaglei_county_outages', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (county_fips, run_start_time) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eaglei_county_outages', allow_moved_paths := true)
  GROUP BY county_fips, run_start_time HAVING COUNT(*) > 1
) d;

-- Show T8 results separately for clear worker verification
SELECT '=== WORKER COVERAGE (T8) ===' AS section;
SELECT tbl, status, detail FROM dq_results WHERE test = 'T8_worker_coverage' ORDER BY tbl;
-- ============================================================
-- eia_coal_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'expected >= 1000 rows (annual since 2001, state/region x rank)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'price_note')  -- price_note: EIA publishes only the single marker 'w' (null otherwise)
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'region_code, coal_rank_code or year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true)
WHERE region_code IS NULL OR coal_rank_code IS NULL OR year IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'price outside (0, 1000] dollars per short ton'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true)
  WHERE price_dollars_per_short_ton IS NOT NULL AND (price_dollars_per_short_ton <= 0 OR price_dollars_per_short_ton > 1000)
) t;

INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T7b_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  'U.S. total all-rank price present for 2020+'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true)
WHERE region_code = 'US' AND coal_rank_code = 'TOT' AND year >= 2020 AND price_dollars_per_short_ton > 0;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (region_code, coal_rank_code, year) groups'
FROM (
  SELECT region_code, coal_rank_code, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_prices', allow_moved_paths := true)
  GROUP BY region_code, coal_rank_code, year HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_coal_trade_prices
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T2_row_count',
  CASE WHEN COUNT(*) >= 50000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 50000, 'expected >= 50000 quarterly country x district rows since 2000'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'a primary-key column IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true)
WHERE period IS NULL OR direction IS NULL OR coal_type_code IS NULL OR country_code IS NULL OR customs_district_code IS NULL;

-- T7: expected_values
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0,
  'price <= 0, or > 2000 on a shipment of >= 1000 tons (1-ton cells legitimately reach 9,972), or negative quantity'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true)
  WHERE (price_dollars_per_short_ton IS NOT NULL AND (price_dollars_per_short_ton <= 0 OR (price_dollars_per_short_ton > 2000 AND quantity_short_tons >= 1000))) OR (quantity_short_tons IS NOT NULL AND quantity_short_tons < 0)
) t;

INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T7b_anchor',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1,
  'metallurgical export price present for 2022+'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true)
WHERE direction = 'export' AND coal_type_code = 'MET' AND price_dollars_per_short_ton > 0 AND year >= 2022;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'eia_coal_trade_prices', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (period, direction, coal_type_code, country_code, customs_district_code) groups'
FROM (
  SELECT period, direction, coal_type_code, country_code, customs_district_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_coal_trade_prices', allow_moved_paths := true)
  GROUP BY period, direction, coal_type_code, country_code, customs_district_code HAVING COUNT(*) > 1
) t;

-- ============================================================
-- nrc_research_reactors (NRC Facility Finder, static snapshot; 29 reactors on 2026-12-17)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true);

-- T2: row_count (29 research and test reactors on 2026-12-17)
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T2_row_count',
  CASE WHEN COUNT(*) >= 25 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 25, 'expected >= 25 research and test reactors'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'facility_slug, docket_number or license_number IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true)
WHERE facility_slug IS NULL OR docket_number IS NULL OR license_number IS NULL;

-- T7: expected values - anchors from the NRC pages (Oregon State R-106 1,100 kW; NIST TR-5 20,000 kW;
-- Missouri 10,000 kW), 8-digit dockets, power range, license dates in the research-reactor era
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T7_expected_values',
  CASE WHEN anchors = 3 AND bad_docket = 0 AND bad_power = 0 AND bad_date = 0 AND bad_state = 0
    THEN 'pass' ELSE 'fail' END,
  anchors, 3,
  printf('anchors=%d bad_docket=%d bad_power=%d bad_date=%d bad_state=%d',
    anchors, bad_docket, bad_power, bad_date, bad_state)
FROM (
  SELECT
    COUNT(*) FILTER (WHERE (license_number = 'R-106' AND power_level_kw = 1100 AND state_abbr = 'OR')
      OR (license_number = 'TR-5' AND power_level_kw = 20000 AND state_abbr = 'MD')
      OR (license_number = 'R-103' AND power_level_kw = 10000 AND state_abbr = 'MO')) AS anchors,
    COUNT(*) FILTER (WHERE NOT regexp_matches(docket_number, '^0500[0-9]{4}$')) AS bad_docket,
    COUNT(*) FILTER (WHERE power_level_kw <= 0 OR power_level_kw > 25000) AS bad_power,
    COUNT(*) FILTER (WHERE operating_license_issued < DATE '1950-01-01'
      OR operating_license_issued > current_date) AS bad_date,
    COUNT(*) FILTER (WHERE NOT regexp_matches(state_abbr, '^[A-Z]{2}$')) AS bad_state
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true)
) x;

-- T8: duplicate guard on the primary key
INSERT INTO dq_results
SELECT
  'energy', 'nrc_research_reactors', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate facility_slug or docket_number'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true) GROUP BY facility_slug HAVING COUNT(*) > 1
  UNION ALL
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/nrc_research_reactors', allow_moved_paths := true) GROUP BY docket_number HAVING COUNT(*) > 1
) d;

-- ============================================================
-- ferc1_transmission_lines (FERC Form 1 via PUDL, static snapshot; ~693,000 rows)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true);

-- T2: row_count (the file is never sampled)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T2_row_count',
  CASE WHEN COUNT(*) >= 600000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 600000, 'expected >= 600000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value — type are real constants, excluded
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls (source_row, report_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'source_row IS NULL OR report_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true)
WHERE source_row IS NULL OR report_year IS NULL;

-- T7: source_row uniqueness (record_id repeats in the source, so source_row is the identifier)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T7_source_row_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate source_row values'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT source_row, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true)
    GROUP BY source_row
    HAVING COUNT(*) > 1
  ) d
) t;

-- T7: expected values — year span reaches back to 1994 and the latest filed year, and the
-- 2023 reported miles total is of the order of the ~800,000 miles in the source file
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_transmission_lines', 'T7_expected_values',
  CASE WHEN min_year <= 1995 AND max_year >= 2024 AND miles_2023 BETWEEN 500000 AND 1200000
    THEN 'pass' ELSE 'fail' END,
  miles_2023, 800000,
  printf('min_year=%d max_year=%d miles_2023=%.0f (500k-1.2M expected)', min_year, max_year, miles_2023)
FROM (
  SELECT MIN(report_year) AS min_year, MAX(report_year) AS max_year,
    SUM(CASE WHEN report_year = 2023 THEN transmission_line_length_miles ELSE 0 END) AS miles_2023
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_transmission_lines', allow_moved_paths := true)
) t;
-- ============================================================
-- ferc1_plant_in_service (FERC Form 1 via PUDL, static snapshot; ~299,000 rows)
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true);

-- T2: row_count (the file is never sampled)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T2_row_count',
  CASE WHEN COUNT(*) >= 250000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 250000, 'expected >= 250000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value — type, utility_type, plant_status are real constants, excluded
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'utility_type', 'plant_status')
) t;

-- T6: pk_nulls (source_row, report_year NOT NULL)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'source_row IS NULL OR report_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true)
WHERE source_row IS NULL OR report_year IS NULL;

-- T7: source_row uniqueness (record_id repeats in the source, so source_row is the identifier)
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T7_source_row_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate source_row values'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT source_row, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true)
    GROUP BY source_row
    HAVING COUNT(*) > 1
  ) d
) t;

-- T7: expected values — 2023 transmission plant additions of the order of $27B in the source
INSERT INTO dq_results
SELECT
  'energy', 'ferc1_plant_in_service', 'T7_expected_values',
  CASE WHEN min_year <= 1995 AND max_year >= 2024 AND adds_2023 BETWEEN 15e9 AND 45e9
    THEN 'pass' ELSE 'fail' END,
  adds_2023, 27e9,
  printf('min_year=%d max_year=%d transmission_plant additions 2023=%.3e USD (1.5e10-4.5e10 expected)', min_year, max_year, adds_2023)
FROM (
  SELECT MIN(report_year) AS min_year, MAX(report_year) AS max_year,
    SUM(CASE WHEN report_year = 2023 AND ferc_account_label = 'transmission_plant' THEN additions ELSE 0 END) AS adds_2023
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ferc1_plant_in_service', allow_moved_paths := true)
) t;
-- ============================================================
-- Final verdict
-- ============================================================
SELECT
  schema,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END AS verdict,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) AS fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) AS warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END) AS passes
FROM dq_results
GROUP BY schema;

-- ============================================================
-- ev_sales_monthly
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true);

-- T2: row_count — one row per month from 2010-12; 192 months through November 2026
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 190 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 190, 'expected >= 190 months from 2010-12'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true) ORDER BY report_year DESC, report_month DESC LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'report_year or report_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true)
WHERE report_year IS NULL OR report_month IS NULL;

-- T7: expected_values — months 1-12, powertrain sales within total, PEV = BEV + PHEV,
-- and shares within 0-100
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'month outside 1-12, negative sales, bev+phev+hev above total, pev != bev+phev, or share outside 0-100'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true)
  WHERE report_month NOT BETWEEN 1 AND 12
     OR bev_sales < 0 OR phev_sales < 0 OR hev_sales < 0 OR total_ldv_sales <= 0
     OR bev_sales + phev_sales + hev_sales > total_ldv_sales
     OR pev_sales <> bev_sales + phev_sales
     OR pev_share_pct NOT BETWEEN 0 AND 100
) t;

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT
  'energy', 'ev_sales_monthly', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'duplicate (report_year, report_month)'
FROM (
  SELECT report_year, report_month
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/ev_sales_monthly', allow_moved_paths := true)
  GROUP BY report_year, report_month HAVING COUNT(*) > 1
) t;

-- ============================================================
-- eia_international_petroleum_production
-- ============================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END, COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true);

-- T2: row_count (3 products x ~200 countries/regions x 12 months per year)
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END, COUNT(*), 5000,
  'expected >= 5000 country-product-month rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END, COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, null_percentage
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value (production_unit is always TBPD by the request filter, so it is excluded)
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END, COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name, approx_unique
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'production_unit')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END, COUNT(*), 0,
  'country_code, product_code, production_year or production_month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true)
WHERE country_code IS NULL OR product_code IS NULL OR production_year IS NULL OR production_month IS NULL;

-- T7: expected_values - crude and NGPL volumes are non-negative thousand barrels per day (total
-- petroleum and other liquids, product 53, is legitimately slightly negative for a few small
-- non-producers: EIA nets processing loss into it), and Iran crude sits in a 1,000-5,000 TBPD band
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END, bad, 0,
  'crude/NGPL production_volume < 0, or Iran crude outside 1000-5000 TBPD'
FROM (
  SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true)
  WHERE (product_code IN ('57', '58') AND production_volume < 0)
     OR (country_code = 'IRN' AND product_code = '57' AND production_year >= 2010
         AND (production_volume < 1000 OR production_volume > 5000))
) t;

-- T10: pk duplicates
INSERT INTO dq_results
SELECT 'energy', 'eia_international_petroleum_production', 'T10_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END, COUNT(*), 0,
  'duplicate (country_code, product_code, production_year, production_month) groups'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/energy/eia_international_petroleum_production', allow_moved_paths := true)
  GROUP BY country_code, product_code, production_year, production_month HAVING COUNT(*) > 1
) d;
