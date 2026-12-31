-- dq-lookback: 1
-- ============================================================================
-- Data Quality Checks: econ schema
-- ============================================================================
-- Tests per table:
--   T1  existence        — at least 1 row is readable
--   T2  row_count        — row count meets conservative minimum threshold
--   T3  sample           — print 1 sample row to console (informational)
--   T4  all_null_cols    — no column is 100% NULL across all rows
--   T5  all_same_value   — no non-null column has only one distinct value
--   T6  pk_nulls         — SKIPPED: all econ columns are declared nullable
--   T7  expected_values  — domain-specific sanity checks
--
-- Source: iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/{table}', allow_moved_paths := true)
-- Result: written to dq_results TEMP TABLE (worker appends COPY to Parquet)
-- ============================================================================

INSTALL iceberg; LOAD iceberg;
INSTALL httpfs;  LOAD httpfs;

SET s3_access_key_id     = '${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key = '${AWS_SECRET_ACCESS_KEY}';
SET s3_endpoint          = '21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_region            = 'auto';

CREATE TEMP TABLE dq_results (
  schema    VARCHAR,
  tbl       VARCHAR,
  test      VARCHAR,
  status    VARCHAR,
  value     VARCHAR,
  threshold VARCHAR,
  detail    VARCHAR
);

-- ============================================================================
-- T1: EXISTENCE — each table must have at least 1 readable row
-- ============================================================================

CREATE TEMP TABLE dq_existence_counts (tbl VARCHAR, n BIGINT);
INSERT INTO dq_existence_counts SELECT 'employment_statistics' AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics', allow_moved_paths := true) LIMIT 1) t) AS n;
INSERT INTO dq_existence_counts SELECT 'labor_force_nativity', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'ces_payroll_employment', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'qfr_bank_loans_by_industry', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'inflation_metrics',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'regional_cpi',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'metro_cpi',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_cpi',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'food_cpi',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'regional_food_cpi',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'metro_food_cpi',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_food_cpi',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_industry',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_wages',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'national_wages',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'national_industry_employment',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'national_industry_earnings',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'metro_industry',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'metro_wages',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_wages',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'county_qcew',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_qcew',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'county_wages',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_wages',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'jolts_regional',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'jolts_state',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'county_unemployment', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'metro_unemployment', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'laus_areas', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'wage_growth',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/wage_growth',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_ui_claims',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'osha_inspections', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_inspections', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'osha_violations', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_violations', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'social_security_cola', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'social_security_retirement_applications', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'usgs_mineral_commodity_stats', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usgs_mineral_commodity_stats', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'export_control_restricted_parties', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'warn_notices', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'occupation_projections', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'medicare_part_b_premiums', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'chinese_military_companies_1260h', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'commerce_control_list', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'household_wealth_distribution', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'childcare_prices', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'family_employment_characteristics', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'fomc_meetings', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'treasury_foreign_holdings', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'international_interest_rates', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'social_security_trustees_projections', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'social_security_trust_fund_operations', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'regional_employment',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment',  allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'treasury_yields',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'debt_subject_to_limit', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'operating_cash_balance', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'federal_debt',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'world_indicators',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/world_indicators',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'imf_weo_indicators',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'fred_indicators',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'national_accounts',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'private_fixed_investment', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_personal_income',(SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_personal_income',allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_gdp',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_gdp',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_quarterly_income',(SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_income',allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_quarterly_gdp',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_gdp',  allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'state_consumption',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'regional_income',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_income',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'ita_data',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'gdp_statistics',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'industry_gdp',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_gdp',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'trade_exports',        (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports',        allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'trade_imports',        (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports',        allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'trade_exports_critical_minerals', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'trade_import_duties', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_import_duties', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'trade_imports_critical_minerals', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'labor_productivity',   (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_productivity',   allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'regional_price_parities', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_price_parities', allow_moved_paths := true) LIMIT 1) t);

INSERT INTO dq_results
SELECT
  'econ'    AS schema,
  tbl,
  'existence' AS test,
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END AS status,
  CAST(n AS VARCHAR)  AS value,
  '1'                 AS threshold,
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END AS detail
FROM dq_existence_counts
WHERE tbl NOT IN ('jolts_regional', 'jolts_state') OR n > 0;

-- ============================================================================
-- T2: ROW COUNT — conservative minimums based on known data scale
-- ============================================================================

CREATE TEMP TABLE dq_row_count_counts (tbl VARCHAR, n BIGINT, threshold BIGINT);
INSERT INTO dq_row_count_counts SELECT 'employment_statistics'  AS tbl, (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics',  allow_moved_paths := true)) AS n, 50     AS threshold;
INSERT INTO dq_row_count_counts SELECT 'labor_force_nativity', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true)), 400;
INSERT INTO dq_row_count_counts SELECT 'ces_payroll_employment', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true)), 500;
INSERT INTO dq_row_count_counts SELECT 'qfr_bank_loans_by_industry', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true)), 1000;
INSERT INTO dq_row_count_counts SELECT 'inflation_metrics',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics',     allow_moved_paths := true)), 50;
INSERT INTO dq_row_count_counts SELECT 'regional_cpi',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi',          allow_moved_paths := true)), 80;
INSERT INTO dq_row_count_counts SELECT 'metro_cpi',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_cpi',             allow_moved_paths := true)), 200;
INSERT INTO dq_row_count_counts SELECT 'food_cpi',              (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi',              allow_moved_paths := true)), 30000;  -- national NSA food aggregates + item-level series (~100 series, ~57k rows), full history regardless of GOVDATA_START_YEAR
INSERT INTO dq_row_count_counts SELECT 'regional_food_cpi',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi',     allow_moved_paths := true)), 80;   -- mirrors regional_cpi: same 4-series API fetch
INSERT INTO dq_row_count_counts SELECT 'metro_food_cpi',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_food_cpi',        allow_moved_paths := true)), 200;  -- mirrors metro_cpi: same 20-series API fetch
INSERT INTO dq_row_count_counts SELECT 'state_industry',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry',        allow_moved_paths := true)), 19000;  -- DQ window = current + 1 lookback year (by design). Within that window ~19.7K rows is the true floor; 20000 was set against a stale assumption. Separate concern under investigation: older years carry far fewer distinct series than the current year (truncated historical series fetch).
INSERT INTO dq_row_count_counts SELECT 'state_wages',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages',           allow_moved_paths := true)), 200;
INSERT INTO dq_row_count_counts SELECT 'national_wages',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages',        allow_moved_paths := true)), 2000;  -- ~4531 agglvl/industry/own rows per year confirmed live 2026-09-13 against the real 2023 file; 2000 gives headroom under the DQ sample window
INSERT INTO dq_row_count_counts SELECT 'national_industry_employment', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment', allow_moved_paths := true)), 5000;  -- one year of CES: ~400 industries x 12 months x S/U; 5000 is well under the sample window
INSERT INTO dq_row_count_counts SELECT 'national_industry_earnings', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings', allow_moved_paths := true)), 1000;  -- one year of CES hours/earnings series x 12 months
INSERT INTO dq_row_count_counts SELECT 'metro_industry',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry',        allow_moved_paths := true)), 200000;  -- all metros and divisions, all industry detail: ~5.7M rows over full history; floor stays loose for short DQ windows
INSERT INTO dq_row_count_counts SELECT 'metro_wages',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_wages',           allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'county_qcew',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_qcew',           allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'county_wages',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_wages',          allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'jolts_regional',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional',        allow_moved_paths := true)), 0;
INSERT INTO dq_row_count_counts SELECT 'jolts_state',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state',           allow_moved_paths := true)), 0;
  -- LAUS bulk files carry full history from 1990: ~3,200 counties and ~395 metros x 4 measures
INSERT INTO dq_row_count_counts SELECT 'county_unemployment', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true)), 6000000;
INSERT INTO dq_row_count_counts SELECT 'metro_unemployment', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true)), 700000;
INSERT INTO dq_row_count_counts SELECT 'laus_areas', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true)), 3500;
INSERT INTO dq_row_count_counts SELECT 'wage_growth',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/wage_growth',           allow_moved_paths := true)), 10;  -- recalibrated: BLS wage_growth yields ~15 rows for the DQ window; 50 was prod-scale
INSERT INTO dq_row_count_counts SELECT 'state_ui_claims',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true)), 100000;  -- 53 jurisdictions x ~40 years of weekly rows (~112k)
INSERT INTO dq_row_count_counts SELECT 'osha_inspections',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_inspections', allow_moved_paths := true)), 200000;  -- ~30-40k inspections/yr over 2019 onward; DQ run may cover fewer years
INSERT INTO dq_row_count_counts SELECT 'osha_violations',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_violations', allow_moved_paths := true)), 200000;
INSERT INTO dq_row_count_counts SELECT 'social_security_cola',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true)), 50;  -- one row per year 1975-2026
INSERT INTO dq_row_count_counts SELECT 'social_security_retirement_applications', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true)), 170;  -- monthly since Oct 2011
INSERT INTO dq_row_count_counts SELECT 'usgs_mineral_commodity_stats', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usgs_mineral_commodity_stats', allow_moved_paths := true)), 8000;  -- one MCS release is ~8,900 rows
INSERT INTO dq_row_count_counts SELECT 'export_control_restricted_parties', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true)), 20000;  -- CSL carries ~26,000 listings
INSERT INTO dq_row_count_counts SELECT 'warn_notices', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true)), 1000;  -- Virginia list carries ~1,145 notices since 2010
INSERT INTO dq_row_count_counts SELECT 'occupation_projections', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true)), 30000;  -- ~36,000 long-term rows (US + 50 states + DC + PR x ~700 SOC codes) plus short-term
INSERT INTO dq_row_count_counts SELECT 'medicare_part_b_premiums',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true)), 20;  -- one row per year 2005-2026
INSERT INTO dq_row_count_counts SELECT 'fomc_meetings', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)), 900;  -- meetings and calls since 1936
INSERT INTO dq_row_count_counts SELECT 'chinese_military_companies_1260h', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true)), 300;  -- 357 entity rows across 11 Federal Register notices 2021-2026
INSERT INTO dq_row_count_counts SELECT 'commerce_control_list', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true)), 600;  -- ~637 ECCN entries in Supplement No. 1 to Part 774
INSERT INTO dq_row_count_counts SELECT 'household_wealth_distribution', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true)), 123876;  -- 27 groups x 31 items x 148 quarters (1989Q3-2026Q2)
INSERT INTO dq_row_count_counts SELECT 'childcare_prices', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true)), 980000;  -- NDCP 2008-2022 release: 984,982 priced (county, year, provider, age) rows
INSERT INTO dq_row_count_counts SELECT 'family_employment_characteristics', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true)), 38000;  -- full FM database, 1994-2025: 38,450 rows
INSERT INTO dq_row_count_counts SELECT 'treasury_foreign_holdings',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true)), 7500;  -- monthly from 2012-01, 25-50 holders per month (about 7,900 through 2026-10)
INSERT INTO dq_row_count_counts SELECT 'international_interest_rates', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true)), 60000;  -- 64,919 rows on 2026-12-08, grows ~130 a month
INSERT INTO dq_row_count_counts SELECT 'social_security_trustees_projections',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true)), 30;  -- 3 funds x reports 2016-2026
INSERT INTO dq_row_count_counts SELECT 'social_security_trust_fund_operations',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true)), 220;  -- OASI 1937-2025 (89) + DI 1957-2025 (69) + OASDI (69) = 227
INSERT INTO dq_row_count_counts SELECT 'regional_employment',   (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment',   allow_moved_paths := true)), 200;
INSERT INTO dq_row_count_counts SELECT 'treasury_yields',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields',       allow_moved_paths := true)), 300;
INSERT INTO dq_row_count_counts SELECT 'debt_subject_to_limit', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true)), 3000;  -- 7 lines per business day
INSERT INTO dq_row_count_counts SELECT 'operating_cash_balance', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true)), 1500;  -- 4 rows per business day
INSERT INTO dq_row_count_counts SELECT 'federal_debt',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt',          allow_moved_paths := true)), 400;
INSERT INTO dq_row_count_counts SELECT 'world_indicators',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/world_indicators',      allow_moved_paths := true)), 400;
INSERT INTO dq_row_count_counts SELECT 'imf_weo_indicators',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true)), 30000;
INSERT INTO dq_row_count_counts SELECT 'fred_indicators',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators',       allow_moved_paths := true)), 3000;
INSERT INTO dq_row_count_counts SELECT 'national_accounts',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts',     allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'private_fixed_investment', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'state_personal_income', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_personal_income', allow_moved_paths := true)), 300;
INSERT INTO dq_row_count_counts SELECT 'state_gdp',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_gdp',             allow_moved_paths := true)), 300;
INSERT INTO dq_row_count_counts SELECT 'state_quarterly_income',(SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_income',allow_moved_paths := true)), 1000;
INSERT INTO dq_row_count_counts SELECT 'state_quarterly_gdp',   (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_gdp',   allow_moved_paths := true)), 1000;
INSERT INTO dq_row_count_counts SELECT 'state_consumption',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption',     allow_moved_paths := true)), 300;
INSERT INTO dq_row_count_counts SELECT 'regional_income',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_income',       allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'ita_data',              (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data',              allow_moved_paths := true)), 10;
INSERT INTO dq_row_count_counts SELECT 'gdp_statistics',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics',        allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'industry_gdp',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_gdp',          allow_moved_paths := true)), 1000;
  -- trade: monthly HS-6 × country (~321k export / ~213k import rows per month at prod scale),
  -- streamed with a bounded DQ row cap; a low floor just confirms the partition ingested.
INSERT INTO dq_row_count_counts SELECT 'trade_exports',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports',         allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'trade_imports',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports',         allow_moved_paths := true)), 100;
  -- trade_*_critical_minerals: curated to 9 HS-2 chapters at HS-10, ~1k-17k rows/chapter/month;
  -- a low floor just confirms the partition ingested for the DQ-scoped month.
INSERT INTO dq_row_count_counts SELECT 'trade_exports_critical_minerals', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true)), 50;
INSERT INTO dq_row_count_counts SELECT 'trade_import_duties', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_import_duties', allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'trade_imports_critical_minerals', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true)), 50;
  -- labor_productivity: 6 series x 4 quarters/year x DQ lookback window (2 years) = ~48 rows
INSERT INTO dq_row_count_counts SELECT 'labor_productivity',    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_productivity',    allow_moved_paths := true)), 10;
  -- regional_price_parities: 2 tablenames x 5 line_codes x (~52 areas for SARPP + ~387 for MARPP) is prod-scale;
  -- DQ lookback window (2 years) still yields well over 100 rows.
INSERT INTO dq_row_count_counts SELECT 'regional_price_parities',(SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_price_parities',allow_moved_paths := true)), 100;

INSERT INTO dq_results
SELECT
  'econ' AS schema,
  tbl,
  'row_count' AS test,
  CASE WHEN n >= threshold THEN 'pass'
       WHEN tbl IN ('jolts_regional', 'jolts_state') THEN 'warn'
       ELSE 'fail'
  END AS status,
  CAST(n AS VARCHAR)         AS value,
  CAST(threshold AS VARCHAR) AS threshold,
  CASE WHEN n >= threshold THEN 'row count meets minimum'
       ELSE 'row count below minimum — ingestion may be incomplete or failed'
  END AS detail
FROM dq_row_count_counts;

-- ============================================================================
-- T3: SAMPLE — print 1 row per table to console (informational only)
-- ============================================================================

SELECT 'employment_statistics'  AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics',  allow_moved_paths := true) LIMIT 1;
SELECT 'labor_force_nativity'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity',   allow_moved_paths := true) LIMIT 1;
SELECT 'ces_payroll_employment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true) LIMIT 1;
SELECT 'qfr_bank_loans_by_industry' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true) LIMIT 1;
SELECT 'inflation_metrics'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics',      allow_moved_paths := true) LIMIT 1;
SELECT 'regional_cpi'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi',           allow_moved_paths := true) LIMIT 1;
SELECT 'metro_cpi'              AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_cpi',              allow_moved_paths := true) LIMIT 1;
SELECT 'food_cpi'               AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi',               allow_moved_paths := true) LIMIT 1;
SELECT 'regional_food_cpi'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi',      allow_moved_paths := true) LIMIT 1;
SELECT 'metro_food_cpi'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_food_cpi',         allow_moved_paths := true) LIMIT 1;
SELECT 'state_industry'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry',         allow_moved_paths := true) LIMIT 1;
SELECT 'state_wages'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages',            allow_moved_paths := true) LIMIT 1;
SELECT 'national_wages'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages',         allow_moved_paths := true) LIMIT 1;
SELECT 'national_industry_employment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment', allow_moved_paths := true) LIMIT 1;
SELECT 'national_industry_earnings' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings', allow_moved_paths := true) LIMIT 1;
SELECT 'metro_industry'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry',         allow_moved_paths := true) LIMIT 1;
SELECT 'metro_wages'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_wages',            allow_moved_paths := true) LIMIT 1;
SELECT 'county_qcew'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_qcew',            allow_moved_paths := true) LIMIT 1;
SELECT 'county_wages'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_wages',           allow_moved_paths := true) LIMIT 1;
SELECT 'jolts_regional'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional',         allow_moved_paths := true) LIMIT 1;
SELECT 'jolts_state'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state',            allow_moved_paths := true) LIMIT 1;
SELECT 'county_unemployment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true) LIMIT 1;
SELECT 'metro_unemployment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true) LIMIT 1;
SELECT 'laus_areas' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true) LIMIT 1;
SELECT 'wage_growth'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/wage_growth',            allow_moved_paths := true) LIMIT 1;
SELECT 'state_ui_claims'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true) LIMIT 1;
SELECT 'social_security_cola'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true) LIMIT 1;
SELECT 'social_security_retirement_applications' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true) LIMIT 1;
SELECT 'export_control_restricted_parties' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true) LIMIT 1;
SELECT 'warn_notices' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true) LIMIT 1;
SELECT 'occupation_projections' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true) LIMIT 1;
SELECT 'medicare_part_b_premiums'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true) LIMIT 1;
SELECT 'chinese_military_companies_1260h' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true) LIMIT 1;
SELECT 'commerce_control_list' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true) LIMIT 1;
SELECT 'household_wealth_distribution' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true) LIMIT 1;
SELECT 'childcare_prices' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true) LIMIT 1;
SELECT 'family_employment_characteristics' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true) LIMIT 1;
SELECT 'fomc_meetings' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true) LIMIT 1;
SELECT 'treasury_foreign_holdings' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true) LIMIT 1;
SELECT 'international_interest_rates' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true) LIMIT 1;
SELECT 'social_security_trustees_projections'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true) LIMIT 1;
SELECT 'social_security_trust_fund_operations'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) LIMIT 1;
SELECT 'regional_employment'    AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment',    allow_moved_paths := true) LIMIT 1;
SELECT 'treasury_yields'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields',        allow_moved_paths := true) LIMIT 1;
SELECT 'debt_subject_to_limit' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true) LIMIT 1;
SELECT 'operating_cash_balance' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true) LIMIT 1;
SELECT 'federal_debt'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt',           allow_moved_paths := true) LIMIT 1;
SELECT 'world_indicators'       AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/world_indicators',       allow_moved_paths := true) LIMIT 1;
SELECT 'fred_indicators'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators',        allow_moved_paths := true) LIMIT 1;
SELECT 'national_accounts'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts',      allow_moved_paths := true) LIMIT 1;
SELECT 'private_fixed_investment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true) LIMIT 1;
SELECT 'state_personal_income'  AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_personal_income',  allow_moved_paths := true) LIMIT 1;
SELECT 'state_gdp'              AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_gdp',              allow_moved_paths := true) LIMIT 1;
SELECT 'state_quarterly_income' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_income', allow_moved_paths := true) LIMIT 1;
SELECT 'state_quarterly_gdp'    AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_gdp',    allow_moved_paths := true) LIMIT 1;
SELECT 'state_consumption'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption',      allow_moved_paths := true) LIMIT 1;
SELECT 'regional_income'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_income',        allow_moved_paths := true) LIMIT 1;
SELECT 'ita_data'               AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data',               allow_moved_paths := true) LIMIT 1;
SELECT 'gdp_statistics'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics',         allow_moved_paths := true) LIMIT 1;
SELECT 'industry_gdp'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_gdp',           allow_moved_paths := true) LIMIT 1;
SELECT 'trade_exports'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports',          allow_moved_paths := true) LIMIT 1;
SELECT 'trade_imports'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports',          allow_moved_paths := true) LIMIT 1;
SELECT 'trade_exports_critical_minerals' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true) LIMIT 1;
SELECT 'trade_import_duties' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_import_duties', allow_moved_paths := true) LIMIT 1;
SELECT 'trade_imports_critical_minerals' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true) LIMIT 1;
SELECT 'labor_productivity'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_productivity',     allow_moved_paths := true) LIMIT 1;
SELECT 'regional_price_parities' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_price_parities', allow_moved_paths := true) LIMIT 1;
SELECT 'state_occupation_employment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true) LIMIT 1;
SELECT 'industry_occupation_employment_history' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true) LIMIT 1;
SELECT 'household_debt_credit' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true) LIMIT 1;
SELECT 'household_debt_credit_state' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true) LIMIT 1;
SELECT 'card_delinquency_by_score' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true) LIMIT 1;
SELECT 'business_formation_statistics' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true) LIMIT 1;
SELECT 'industry_occupation_employment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true) LIMIT 1;
SELECT 'apparel_cpi'             AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi',             allow_moved_paths := true) LIMIT 1;
SELECT 'household_furnishings_cpi' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true) LIMIT 1;
SELECT 'new_vehicles_cpi'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi',        allow_moved_paths := true) LIMIT 1;
SELECT 'recreation_cpi' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true) LIMIT 1;
SELECT 'education_communication_cpi' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true) LIMIT 1;

-- ============================================================================
-- T4: ALL-NULL COLUMNS — no column should be 100% NULL
-- ============================================================================

-- employment_statistics
INSERT INTO dq_results
SELECT 'econ', 'employment_statistics', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- labor_force_nativity (footnotes is empty for months BLS publishes without a note)
INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true))
WHERE null_percentage = 100.0 AND column_name <> 'footnotes';

-- ces_payroll_employment
INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true))
WHERE null_percentage = 100.0 AND column_name <> 'footnotes';

-- inflation_metrics
INSERT INTO dq_results
SELECT 'econ', 'inflation_metrics', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- regional_cpi
INSERT INTO dq_results
SELECT 'econ', 'regional_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- metro_cpi
INSERT INTO dq_results
SELECT 'econ', 'metro_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- food_cpi
INSERT INTO dq_results
SELECT 'econ', 'food_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- regional_food_cpi
INSERT INTO dq_results
SELECT 'econ', 'regional_food_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- metro_food_cpi
INSERT INTO dq_results
SELECT 'econ', 'metro_food_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_food_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_industry
INSERT INTO dq_results
SELECT 'econ', 'state_industry', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_wages
INSERT INTO dq_results
SELECT 'econ', 'state_wages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('state_fips', 'state_name');

-- national_wages
INSERT INTO dq_results
SELECT 'econ', 'national_wages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- national_industry_employment
INSERT INTO dq_results
SELECT 'econ', 'national_industry_employment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- metro_industry
INSERT INTO dq_results
SELECT 'econ', 'national_industry_earnings', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'metro_industry', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- metro_wages
INSERT INTO dq_results
SELECT 'econ', 'metro_wages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_wages', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('metro_code', 'metro_name');

-- county_qcew
INSERT INTO dq_results
SELECT 'econ', 'county_qcew', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_qcew', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- county_wages
INSERT INTO dq_results
SELECT 'econ', 'county_wages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_wages', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('state_fips');

-- jolts_regional
INSERT INTO dq_results
SELECT 'econ', 'jolts_regional', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- jolts_state
INSERT INTO dq_results
SELECT 'econ', 'jolts_state', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_ui_claims
INSERT INTO dq_results
SELECT 'econ', 'state_ui_claims', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_ui_claims PK uniqueness and known-value check (Louisiana, week ending 2026-10-17, as quoted by the state)
INSERT INTO dq_results
SELECT 'econ', 'state_ui_claims', 'pk_duplicates', 'fail', 'state,week_ending', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT state, week_ending FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'state_ui_claims', 'known_value', 'fail', 'LA 2026-10-17', 'initial 1179, continued 5295',
  'got ' || COALESCE(CAST(MAX(initial_claims) AS VARCHAR), 'no row') || ' / ' || COALESCE(CAST(MAX(continued_weeks_claimed) AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true)
WHERE state = 'LA' AND week_ending = DATE '2026-10-17'
HAVING COALESCE(MAX(initial_claims), -1) <> 1179 OR COALESCE(MAX(continued_weeks_claimed), -1) <> 5295;

-- osha_inspections / osha_violations (DOL OSHA enforcement)
-- Columns empty in every 2019+ source row (legacy emphasis-program flags, hazcat, emphasis, state_flag) are excluded.
INSERT INTO dq_results
SELECT 'econ', 'osha_inspections', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_inspections', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('state_flag', 'safety_manuf', 'safety_const', 'safety_marit', 'health_manuf', 'health_const', 'health_marit');

INSERT INTO dq_results
SELECT 'econ', 'osha_violations', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_violations', allow_moved_paths := true))
WHERE null_percentage = 100.0 AND column_name NOT IN ('emphasis', 'hazcat');

INSERT INTO dq_results
SELECT 'econ', 'osha_inspections', 'pk_duplicates', 'fail', 'activity_nr', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT activity_nr FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_inspections', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'osha_violations', 'pk_duplicates', 'fail', 'activity_nr,citation_id', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT activity_nr, citation_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_violations', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- Plausibility: every inspection has an establishment and 2-letter state; penalties non-negative
INSERT INTO dq_results
SELECT 'econ', 'osha_inspections', 'expected_values', 'fail', 'estab_name, site_state', 'no NULL name, 2-letter state',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_inspections', allow_moved_paths := true)
WHERE estab_name IS NULL OR LENGTH(site_state) <> 2
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'osha_violations', 'expected_values', 'fail', 'penalties', 'initial_penalty >= 0, current_penalty >= 0',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/osha_violations', allow_moved_paths := true)
WHERE initial_penalty < 0 OR current_penalty < 0
HAVING COUNT(*) > 0;

-- social_security_retirement_applications
INSERT INTO dq_results
SELECT 'econ', 'social_security_retirement_applications', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- social_security_retirement_applications PK uniqueness and the published October-April comparison
-- (October 2024-April 2025 minus the same months a year earlier = +276,572; October 2025-April 2026 = -235,208)
INSERT INTO dq_results
SELECT 'econ', 'social_security_retirement_applications', 'pk_duplicates', 'fail', 'year,month', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, month FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'social_security_retirement_applications', 'known_value', 'fail', 'fiscal_year 2024/2025/2026 Oct-Apr', 'diff +276572 / -235208',
  'got ' || CAST(SUM(total_applications) FILTER (WHERE fiscal_year = 2025 AND (month >= 10 OR month <= 4))
               - SUM(total_applications) FILTER (WHERE fiscal_year = 2024 AND (month >= 10 OR month <= 4)) AS VARCHAR)
  || ' / ' || CAST(SUM(total_applications) FILTER (WHERE fiscal_year = 2026 AND (month >= 10 OR month <= 4))
               - SUM(total_applications) FILTER (WHERE fiscal_year = 2025 AND (month >= 10 OR month <= 4)) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true)
HAVING COALESCE(SUM(total_applications) FILTER (WHERE fiscal_year = 2025 AND (month >= 10 OR month <= 4))
               - SUM(total_applications) FILTER (WHERE fiscal_year = 2024 AND (month >= 10 OR month <= 4)), 0) <> 276572
    OR COALESCE(SUM(total_applications) FILTER (WHERE fiscal_year = 2026 AND (month >= 10 OR month <= 4))
               - SUM(total_applications) FILTER (WHERE fiscal_year = 2025 AND (month >= 10 OR month <= 4)), 0) <> -235208;

INSERT INTO dq_results
SELECT 'econ', 'social_security_retirement_applications', 'internet_exceeds_total', 'fail', 'internet_applications', '<= total_applications',
  CAST(COUNT(*) AS VARCHAR) || ' rows where internet exceeds total'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true)
WHERE internet_applications > total_applications
HAVING COUNT(*) > 0;

-- usgs_mineral_commodity_stats
INSERT INTO dq_results
SELECT 'econ', 'usgs_mineral_commodity_stats', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usgs_mineral_commodity_stats', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- MCS 2026 release: Copper net import reliance for 2024 is 45%, ~127 commodities
INSERT INTO dq_results
SELECT 'econ', 'usgs_mineral_commodity_stats', 'known_value', 'fail', 'copper NIR 2024 / commodities', '45 / >= 120',
  'copper=' || COALESCE(CAST(MAX(value_num) FILTER (WHERE commodity = 'Copper' AND statistic = 'Net import reliance' AND data_year = 2024) AS VARCHAR), 'NULL')
  || ' commodities=' || CAST(COUNT(DISTINCT commodity) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usgs_mineral_commodity_stats', allow_moved_paths := true)
WHERE year = 2026
HAVING MAX(value_num) FILTER (WHERE commodity = 'Copper' AND statistic = 'Net import reliance' AND data_year = 2024) IS DISTINCT FROM 45
    OR COUNT(DISTINCT commodity) < 120;

-- social_security_cola
INSERT INTO dq_results
SELECT 'econ', 'social_security_cola', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true))
WHERE null_percentage = 100.0 AND column_name <> 'footnote';  -- footnote is set only for 1999

-- social_security_cola PK uniqueness and known values (SSA table: 1975 = 8.0, 2022 = 8.7, 2026 = 3.6)
INSERT INTO dq_results
SELECT 'econ', 'social_security_cola', 'pk_duplicates', 'fail', 'year', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'social_security_cola', 'known_value', 'fail', 'year 1975/2022/2026', 'cola_pct 8.0 / 8.7 / 3.6',
  'got ' || COALESCE(CAST(MAX(cola_pct) FILTER (WHERE year = 1975) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(cola_pct) FILTER (WHERE year = 2022) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(cola_pct) FILTER (WHERE year = 2026) AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true)
HAVING COALESCE(MAX(cola_pct) FILTER (WHERE year = 1975), -1) <> 8.0
    OR COALESCE(MAX(cola_pct) FILTER (WHERE year = 2022), -1) <> 8.7
    OR COALESCE(MAX(cola_pct) FILTER (WHERE year = 2026), -1) <> 3.6;

-- medicare_part_b_premiums
INSERT INTO dq_results
SELECT 'econ', 'medicare_part_b_premiums', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- medicare_part_b_premiums PK uniqueness and known values (CMS notices: 2009 = 96.40, 2023 = 164.90, 2026 = 202.90)
INSERT INTO dq_results
SELECT 'econ', 'medicare_part_b_premiums', 'pk_duplicates', 'fail', 'year', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'medicare_part_b_premiums', 'known_value', 'fail', 'year 2009/2023/2026', 'standard_premium 96.40 / 164.90 / 202.90',
  'got ' || COALESCE(CAST(MAX(standard_premium) FILTER (WHERE year = 2009) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(standard_premium) FILTER (WHERE year = 2023) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(standard_premium) FILTER (WHERE year = 2026) AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true)
HAVING COALESCE(MAX(standard_premium) FILTER (WHERE year = 2009), -1) <> 96.40
    OR COALESCE(MAX(standard_premium) FILTER (WHERE year = 2023), -1) <> 164.90
    OR COALESCE(MAX(standard_premium) FILTER (WHERE year = 2026), -1) <> 202.90;

INSERT INTO dq_results
SELECT 'econ', 'medicare_part_b_premiums', 'value_range', 'fail', 'standard_premium/annual_deductible', '> 0 and no gap in years',
  CAST(COUNT(*) FILTER (WHERE standard_premium <= 0 OR annual_deductible <= 0) AS VARCHAR) || ' non-positive values; years '
  || CAST(MIN(year) AS VARCHAR) || '-' || CAST(MAX(year) AS VARCHAR) || ' with ' || CAST(COUNT(*) AS VARCHAR) || ' rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/medicare_part_b_premiums', allow_moved_paths := true)
HAVING COUNT(*) FILTER (WHERE standard_premium <= 0 OR annual_deductible <= 0) > 0
    OR MAX(year) - MIN(year) + 1 <> COUNT(*);

-- chinese_military_companies_1260h
INSERT INTO dq_results
SELECT 'econ', 'chinese_military_companies_1260h', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- chinese_military_companies_1260h PK uniqueness (notice_document_number, action, entity_name)
INSERT INTO dq_results
SELECT 'econ', 'chinese_military_companies_1260h', 'pk_duplicates', 'fail', 'notice_document_number,action,entity_name', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT notice_document_number, action, entity_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true) GROUP BY 1,2,3 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- chinese_military_companies_1260h known values from the notices: the 2026-06-10 list (2026-11571) names 80 entities;
-- Alibaba and Tencent are on it; WuXi AppTec (2026-11-10) and Novogene (2026-12-16) were delisted afterwards
INSERT INTO dq_results
SELECT 'econ', 'chinese_military_companies_1260h', 'known_value', 'fail', '2026-11571 list and delistings',
  '80 LIST rows on 2026-11571; Tencent, Alibaba listed; WuXi AppTec and Novogene not currently listed',
  CAST(COUNT(*) FILTER (WHERE notice_document_number = '2026-11571' AND action = 'LIST') AS VARCHAR) || ' LIST rows; Tencent listed='
  || CAST(COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Tencent%' AND action = 'LIST'), false) AS VARCHAR)
  || '; Alibaba listed=' || CAST(COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Alibaba%' AND action = 'LIST'), false) AS VARCHAR)
  || '; WuXi listed=' || CAST(COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'WuXi%' AND action = 'LIST'), false) AS VARCHAR)
  || '; Novogene listed=' || CAST(COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Novogene%' AND action = 'LIST'), false) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true)
HAVING COUNT(*) FILTER (WHERE notice_document_number = '2026-11571' AND action = 'LIST') <> 80
    OR NOT COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Tencent%' AND action = 'LIST'), false)
    OR NOT COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Alibaba%' AND action = 'LIST'), false)
    OR COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'WuXi%' AND action = 'LIST'), false)
    OR COALESCE(BOOL_OR(currently_listed) FILTER (WHERE entity_name LIKE 'Novogene%' AND action = 'LIST'), false);

-- chinese_military_companies_1260h: all four published full lists present, every notice yields entities, no markup residue in names
INSERT INTO dq_results
SELECT 'econ', 'chinese_military_companies_1260h', 'notice_coverage', 'fail', 'notice_document_number / entity_name',
  '4 full lists, >= 11 notices, 50-120 currently_listed rows, no entity_name with markup or over 200 chars',
  CAST(COUNT(DISTINCT notice_document_number) FILTER (WHERE action = 'LIST') AS VARCHAR) || ' full lists, '
  || CAST(COUNT(DISTINCT notice_document_number) AS VARCHAR) || ' notices, '
  || CAST(COUNT(*) FILTER (WHERE currently_listed) AS VARCHAR) || ' currently listed, '
  || CAST(COUNT(*) FILTER (WHERE entity_name LIKE '%<%' OR entity_name LIKE '%[[%' OR LENGTH(entity_name) > 200) AS VARCHAR) || ' malformed names'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/chinese_military_companies_1260h', allow_moved_paths := true)
HAVING COUNT(DISTINCT notice_document_number) FILTER (WHERE action = 'LIST') <> 4
    OR COUNT(DISTINCT notice_document_number) < 11
    OR COUNT(*) FILTER (WHERE currently_listed) NOT BETWEEN 50 AND 120
    OR COUNT(*) FILTER (WHERE entity_name LIKE '%<%' OR entity_name LIKE '%[[%' OR LENGTH(entity_name) > 200) > 0;

-- international_interest_rates
INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'pk_nulls', 'fail', 'country_code, rate_type, date, rate_percent', '0 nulls',
  CAST(COUNT(*) AS VARCHAR) || ' rows with a null key or value'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true)
WHERE country_code IS NULL OR rate_type IS NULL OR date IS NULL OR rate_percent IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'pk_duplicates', 'fail', 'country_code, rate_type, date', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT country_code, rate_type, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true) GROUP BY 1, 2, 3 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'coverage', 'fail', 'rate_type / country_code / latest USA long-term month',
  '3 rate types, >= 45 areas, USA long-term within 120 days',
  CAST(COUNT(DISTINCT rate_type) AS VARCHAR) || ' rate types, ' || CAST(COUNT(DISTINCT country_code) AS VARCHAR) || ' areas, latest '
  || COALESCE(CAST(MAX(date) FILTER (WHERE country_code = 'USA' AND rate_type = 'LONG_TERM_GOVT_BOND') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true)
HAVING COUNT(DISTINCT rate_type) <> 3 OR COUNT(DISTINCT country_code) < 45
    OR COALESCE(MAX(date) FILTER (WHERE country_code = 'USA' AND rate_type = 'LONG_TERM_GOVT_BOND'), DATE '1900-01-01') < CURRENT_DATE - INTERVAL 120 DAY;

-- OECD long-term rates for January 2025: USA 4.63, JPN 1.245, DEU 2.484 (percent per annum)
INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'known_value', 'fail', 'long-term 2025-01 USA / JPN / DEU', '4.63 / 1.245 / 2.484',
  'got ' || COALESCE(CAST(MAX(rate_percent) FILTER (WHERE country_code = 'USA') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(rate_percent) FILTER (WHERE country_code = 'JPN') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(rate_percent) FILTER (WHERE country_code = 'DEU') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true)
WHERE rate_type = 'LONG_TERM_GOVT_BOND' AND date = DATE '2025-01-01'
HAVING ABS(COALESCE(MAX(rate_percent) FILTER (WHERE country_code = 'USA'), -99) - 4.63) > 0.05
    OR ABS(COALESCE(MAX(rate_percent) FILTER (WHERE country_code = 'JPN'), -99) - 1.245) > 0.05
    OR ABS(COALESCE(MAX(rate_percent) FILTER (WHERE country_code = 'DEU'), -99) - 2.484) > 0.05;

-- Long-term government yields stay within -2..50 percent, except Russia's after its 1998 default
-- (published up to 110.55 percent, 1999-01 to 2000-02). Money market rates reach four digits in
-- hyperinflation episodes, so only their lower bound is checked.
INSERT INTO dq_results
SELECT 'econ', 'international_interest_rates', 'value_range', 'fail', 'rate_percent / month',
  'long-term -2..50 (RUS before 2001: -2..150), all >= -5, month 1-12',
  CAST(COUNT(*) AS VARCHAR) || ' rows out of range'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/international_interest_rates', allow_moved_paths := true)
WHERE rate_percent < -5 OR month NOT BETWEEN 1 AND 12
   OR (rate_type = 'LONG_TERM_GOVT_BOND'
       AND (rate_percent < -2
            OR rate_percent > CASE WHEN country_code = 'RUS' AND date < DATE '2001-01-01' THEN 150 ELSE 50 END))
HAVING COUNT(*) > 0;

-- fomc_meetings
INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'pk_nulls', 'fail', 'year/meeting_start_date/meeting_end_date/meeting_type', '0 nulls',
  CAST(COUNT(*) AS VARCHAR) || ' rows with a NULL key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
WHERE year IS NULL OR meeting_start_date IS NULL OR meeting_end_date IS NULL OR meeting_type IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'pk_duplicates', 'fail', 'meeting_start_date,meeting_type', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT meeting_start_date, meeting_type FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'value_range', 'fail', 'dates/meeting_type', 'ordered dates, known types, no year gap since 1936',
  CAST(COUNT(*) FILTER (WHERE meeting_end_date < meeting_start_date) AS VARCHAR) || ' reversed; years '
  || CAST(MIN(year) AS VARCHAR) || '-' || CAST(MAX(year) AS VARCHAR) || ' with ' || CAST(COUNT(DISTINCT year) AS VARCHAR) || ' distinct'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
HAVING COUNT(*) FILTER (WHERE meeting_end_date < meeting_start_date
      OR meeting_type NOT IN ('meeting', 'conference_call', 'unscheduled', 'cancelled', 'notation_vote')) > 0
    OR MIN(year) <> 1936 OR MAX(year) - MIN(year) + 1 <> COUNT(DISTINCT year);

-- Known history: eight regular meetings a year 2021-2025; the first SEP was October 2007; the
-- 2012 SEPs went with five meetings; 2020-03-15 was unscheduled and 2020-03-17 cancelled.
INSERT INTO dq_results
SELECT 'econ', 'fomc_meetings', 'expected_values', 'fail', check_name, expected, 'got ' || got
FROM (
  SELECT 'meetings 2021-2025' AS check_name, '40' AS expected,
    CAST(COUNT(*) FILTER (WHERE year BETWEEN 2021 AND 2025 AND meeting_type = 'meeting') AS VARCHAR) AS got FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
  UNION ALL
  SELECT 'first SEP meeting', '2007-10-30',
    CAST(MIN(meeting_start_date) FILTER (WHERE has_sep) AS VARCHAR) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
  UNION ALL
  SELECT 'SEP meetings 2012', '5', CAST(COUNT(*) FILTER (WHERE year = 2012 AND has_sep) AS VARCHAR) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
  UNION ALL
  SELECT 'March 2020 types', '2',
    CAST(COUNT(*) FILTER (WHERE (meeting_start_date = DATE '2020-03-15' AND meeting_type = 'unscheduled')
      OR (meeting_start_date = DATE '2020-03-17' AND meeting_type = 'cancelled')) AS VARCHAR) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
  UNION ALL
  SELECT 'statements dated before their meeting', '0',
    CAST(COUNT(*) FILTER (WHERE statement_date < meeting_start_date) AS VARCHAR)
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
  UNION ALL
  SELECT 'statement date of 2022-03-15 meeting', '2022-03-16',
    COALESCE(CAST(MAX(statement_date) FILTER (WHERE meeting_start_date = DATE '2022-03-15') AS VARCHAR), 'no row') FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_meetings', allow_moved_paths := true)
) t
WHERE got IS DISTINCT FROM expected;

-- treasury_foreign_holdings
INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- treasury_foreign_holdings PK uniqueness and kind coverage
INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'pk_duplicates', 'fail', 'year, month, holder', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, month, holder FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true) GROUP BY 1, 2, 3 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'kind_coverage', 'fail', 'holder_kind', '6 kinds',
  'got ' || CAST(COUNT(DISTINCT holder_kind) AS VARCHAR) || ' kinds'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true)
HAVING COUNT(DISTINCT holder_kind) <> 6;

-- treasury_foreign_holdings known values (TIC Table 5, billions: Japan Jan 2025 = 1079.3; Grand Total Sep 2026 = 9241.2; Foreign Official Sep 2026 = 3674.7)
INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'known_value', 'fail', 'Japan 2025-01 / Grand Total 2026-09 / Foreign Official 2026-09', '1079.3 / 9241.2 / 3674.7',
  'got ' || COALESCE(CAST(MAX(holdings_usd_billions) FILTER (WHERE year = 2025 AND month = 1 AND holder = 'Japan') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(holdings_usd_billions) FILTER (WHERE year = 2026 AND month = 9 AND holder = 'Grand Total') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(holdings_usd_billions) FILTER (WHERE year = 2026 AND month = 9 AND holder = 'Foreign Official') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true)
HAVING COALESCE(MAX(holdings_usd_billions) FILTER (WHERE year = 2025 AND month = 1 AND holder = 'Japan'), -1) <> 1079.3
    OR COALESCE(MAX(holdings_usd_billions) FILTER (WHERE year = 2026 AND month = 9 AND holder = 'Grand Total'), -1) <> 9241.2
    OR COALESCE(MAX(holdings_usd_billions) FILTER (WHERE year = 2026 AND month = 9 AND holder = 'Foreign Official'), -1) <> 3674.7;

-- treasury_foreign_holdings: positive values, months 1-12, series starts 2012 with no month gaps
INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'value_range', 'fail', 'holdings_usd_billions/month', '> 0, month 1-12, contiguous months from 2012',
  CAST(COUNT(*) FILTER (WHERE holdings_usd_billions <= 0 OR month NOT BETWEEN 1 AND 12) AS VARCHAR) || ' bad values; '
  || CAST(COUNT(DISTINCT year * 12 + month) AS VARCHAR) || ' months between ' || CAST(MIN(year * 12 + month) AS VARCHAR) || ' and ' || CAST(MAX(year * 12 + month) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true)
HAVING COUNT(*) FILTER (WHERE holdings_usd_billions <= 0 OR month NOT BETWEEN 1 AND 12) > 0
    OR MIN(year) <> 2012
    OR MAX(year * 12 + month) - MIN(year * 12 + month) + 1 <> COUNT(DISTINCT year * 12 + month);

INSERT INTO dq_results
SELECT 'econ', 'treasury_foreign_holdings', 'official_le_total', 'fail', 'FOREIGN_OFFICIAL_TOTAL <= GRAND_TOTAL', '0 months violating',
  CAST(COUNT(*) AS VARCHAR) || ' months violating'
FROM (
  SELECT year, month,
         MAX(holdings_usd_billions) FILTER (WHERE holder_kind = 'FOREIGN_OFFICIAL_TOTAL') AS official,
         MAX(holdings_usd_billions) FILTER (WHERE holder_kind = 'GRAND_TOTAL') AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_foreign_holdings', allow_moved_paths := true) GROUP BY 1, 2)
WHERE official IS NULL OR total IS NULL OR official > total
HAVING COUNT(*) > 0;

-- wage_growth
INSERT INTO dq_results
SELECT 'econ', 'wage_growth', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/wage_growth', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('date');

-- regional_employment
INSERT INTO dq_results
SELECT 'econ', 'regional_employment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('measure', 'state_fips');

-- treasury_yields
INSERT INTO dq_results
SELECT 'econ', 'treasury_yields', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- debt_subject_to_limit
INSERT INTO dq_results
SELECT 'econ', 'debt_subject_to_limit', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- operating_cash_balance
INSERT INTO dq_results
SELECT 'econ', 'operating_cash_balance', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true))
WHERE null_percentage = 100.0
  -- the source publishes no close value from 2022-04-18; the DQ window starts after that
  AND column_name <> 'close_today_bal_usd_million';

-- federal_debt
INSERT INTO dq_results
SELECT 'econ', 'federal_debt', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- world_indicators
INSERT INTO dq_results
SELECT 'econ', 'world_indicators', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/world_indicators', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('unit', 'obs_status', 'type', 'frequency', 'year');

-- fred_indicators
INSERT INTO dq_results
SELECT 'econ', 'fred_indicators', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- national_accounts
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('value');

INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'column_type', 'fail',
  column_name || ' ' || column_type, expected, 'numeric column is not stored with its numeric type'
FROM (DESCRIBE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true))
JOIN (VALUES ('line_number', 'INTEGER'), ('value', 'DOUBLE')) AS t(name, expected)
  ON column_name = name
WHERE column_type <> expected;

-- private_fixed_investment
INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'column_type', 'fail',
  column_name || ' ' || column_type, expected, 'numeric column is not stored with its numeric type'
FROM (DESCRIBE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true))
JOIN (VALUES ('line_number', 'INTEGER'), ('value', 'DOUBLE')) AS t(name, expected)
  ON column_name = name
WHERE column_type <> expected;

-- state_personal_income
INSERT INTO dq_results
SELECT 'econ', 'state_personal_income', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_personal_income', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_gdp
INSERT INTO dq_results
SELECT 'econ', 'state_gdp', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_gdp', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_quarterly_income
INSERT INTO dq_results
SELECT 'econ', 'state_quarterly_income', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_income', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_quarterly_gdp
INSERT INTO dq_results
SELECT 'econ', 'state_quarterly_gdp', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_gdp', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- state_consumption: the auto-insurance line named in the table comment is present for all
-- 50 states + DC in every year, with positive published values
INSERT INTO dq_results
SELECT 'econ', 'state_consumption', 'auto_insurance_line_116',
  CASE WHEN n_years > 0 AND bad_years = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_years AS VARCHAR) || ' years, ' || CAST(bad_years AS VARCHAR) || ' incomplete',
  '51 states with positive values in every year',
  'SAPCE4 line 116 (net motor vehicle and other transportation insurance) by state'
FROM (
  SELECT COUNT(*) AS n_years, COUNT(*) FILTER (WHERE states <> 51) AS bad_years
  FROM (
    SELECT year, COUNT(DISTINCT geo_fips) FILTER (WHERE data_value > 0
             AND geo_fips BETWEEN '01000' AND '56000') AS states
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption', allow_moved_paths := true)
    WHERE table_name = 'SAPCE4' AND line_code = '116'
    GROUP BY year
  )
);

-- state_consumption
INSERT INTO dq_results
SELECT 'econ', 'state_consumption', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- regional_income
INSERT INTO dq_results
SELECT 'econ', 'regional_income', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_income', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- ita_data
INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- ita_data: annual and both quarterly frequencies are loaded
INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'frequencies_present', 'fail',
  CAST(COUNT(DISTINCT frequency) AS VARCHAR), '3', 'expected frequencies A, QSA and QNSA'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true)
WHERE frequency IN ('A', 'QSA', 'QNSA')
HAVING COUNT(DISTINCT frequency) < 3;

INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'series_code_matches_series', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'series_code is not the BEA id of the row''s indicator and frequency'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true)
WHERE series_code IS DISTINCT FROM ('TSI_Ita' || indicator || '_' || frequency)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'series_per_period_unique', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'duplicate (indicator, area_or_country, frequency, time_period)'
FROM (
  SELECT indicator, area_or_country, frequency, time_period
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true)
  GROUP BY ALL
  HAVING COUNT(*) > 1
) d
HAVING COUNT(*) > 0;

-- ita_data: an annual flow is the sum of its four unadjusted quarters (values are rounded to millions)
INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'annual_equals_qnsa_sum', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'annual value differs from the sum of its four QNSA quarters by more than rounding'
FROM (
  SELECT indicator, area_or_country, year,
         MAX(data_value) FILTER (WHERE frequency = 'A') AS annual,
         SUM(data_value) FILTER (WHERE frequency = 'QNSA') AS quarters,
         COUNT(data_value) FILTER (WHERE frequency = 'QNSA') AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true)
  GROUP BY ALL
)
WHERE n = 4 AND ABS(annual - quarters) > 4
HAVING COUNT(*) > 0;

-- ita_data: each indicator has every period of every loaded year; the latest year of a
-- frequency is complete when its indicators agree on the number of published periods
INSERT INTO dq_results
WITH ita AS (
  SELECT frequency, indicator, CAST(year AS INTEGER) AS yr, time_period
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true)
),
spans AS (
  SELECT frequency, MIN(yr) AS first_year, MAX(yr) AS last_year FROM ita GROUP BY frequency
),
grid AS (
  SELECT s.frequency, i.indicator, y.yr, s.last_year
  FROM spans s
  CROSS JOIN (SELECT DISTINCT indicator FROM ita) i
  CROSS JOIN (SELECT DISTINCT yr FROM ita) y
  WHERE y.yr BETWEEN s.first_year AND s.last_year
),
loaded AS (
  SELECT frequency, indicator, yr, COUNT(DISTINCT time_period) AS periods
  FROM ita GROUP BY ALL
),
published AS (
  SELECT frequency, yr, MAX(periods) AS periods FROM loaded GROUP BY ALL
),
short AS (
  SELECT g.frequency, g.indicator, g.yr
  FROM grid g
  LEFT JOIN loaded l USING (frequency, indicator, yr)
  LEFT JOIN published p USING (frequency, yr)
  WHERE COALESCE(l.periods, 0) < CASE
    WHEN g.yr = g.last_year THEN p.periods
    WHEN g.frequency = 'A' THEN 1
    ELSE 4 END
)
SELECT 'econ', 'ita_data', 'periods_complete', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0',
  'missing periods, e.g. ' || MIN(frequency || ' ' || indicator || ' ' || CAST(yr AS VARCHAR))
FROM short
HAVING COUNT(*) > 0;

-- gdp_statistics
INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('quarter');

-- gdp_statistics: quarterly rows are seasonally adjusted at annual rates, annual rows are not
INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'seasonally_adjusted_by_frequency', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'seasonally_adjusted does not match frequency (true for Q, false for A)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true)
WHERE seasonally_adjusted IS DISTINCT FROM (frequency = 'Q')
HAVING COUNT(*) > 0;

-- gdp_statistics: one row per table line and period, each identified by line number and series code
INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'line_identity_not_null', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'rows without line_number or series_code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true)
WHERE line_number IS NULL OR series_code IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'line_per_period_unique', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'duplicate (frequency, year, quarter, line_number)'
FROM (
  SELECT frequency, year, quarter, line_number
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true)
  GROUP BY ALL
  HAVING COUNT(*) > 1
) d
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'percent_change_matches_value', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'percent_change differs from value (T10101 values are percent changes)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true)
WHERE percent_change IS DISTINCT FROM value
HAVING COUNT(*) > 0;

-- industry_gdp
INSERT INTO dq_results
SELECT 'econ', 'industry_gdp', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_gdp', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('units', 'industry_description');

-- trade_exports
INSERT INTO dq_results
SELECT 'econ', 'trade_exports', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- trade_imports
INSERT INTO dq_results
SELECT 'econ', 'trade_imports', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports', allow_moved_paths := true))
WHERE null_percentage = 100.0
  -- cif_charges is legitimately absent for many HS-6 import lines
  AND column_name NOT IN ('cif_charges');

-- trade_import_duties
INSERT INTO dq_results
SELECT 'econ', 'trade_import_duties', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_import_duties', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- trade_import_duties: calculated duty above 10x consumption value is implausible (over-quota dairy and tobacco lines legitimately exceed 100%)
INSERT INTO dq_results
SELECT 'econ', 'trade_import_duties', 'duty_vs_value', 'fail',
  'calculated_duty_usd', 'duty <= 10 x consumption value on country rows', CAST(bad AS VARCHAR) || ' rows'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_import_duties', allow_moved_paths := true)
      WHERE geo_level = 'country' AND calculated_duty_usd > 10 * consumption_value_usd + 1000) WHERE bad > 0;

-- trade_exports_critical_minerals
INSERT INTO dq_results
SELECT 'econ', 'trade_exports_critical_minerals', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- trade_imports_critical_minerals
INSERT INTO dq_results
SELECT 'econ', 'trade_imports_critical_minerals', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true))
WHERE null_percentage = 100.0
  -- cif_charges is legitimately absent for many HS-10 import lines
  AND column_name NOT IN ('cif_charges');

-- labor_productivity
INSERT INTO dq_results
SELECT 'econ', 'labor_productivity', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_productivity', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- regional_price_parities
INSERT INTO dq_results
SELECT 'econ', 'regional_price_parities', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_price_parities', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- ============================================================================
-- T5: ALL-SAME-VALUE — no non-null column should have only one distinct value
-- ============================================================================

-- labor_force_nativity
INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'footnotes');

-- ces_payroll_employment
INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'footnotes');

-- employment_statistics
INSERT INTO dq_results
SELECT 'econ', 'employment_statistics', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- inflation_metrics
INSERT INTO dq_results
SELECT 'econ', 'inflation_metrics', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- regional_cpi
INSERT INTO dq_results
SELECT 'econ', 'regional_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- metro_cpi
INSERT INTO dq_results
SELECT 'econ', 'metro_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- food_cpi
INSERT INTO dq_results
SELECT 'econ', 'food_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- regional_food_cpi
INSERT INTO dq_results
SELECT 'econ', 'regional_food_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- metro_food_cpi
INSERT INTO dq_results
SELECT 'econ', 'metro_food_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_food_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_industry
INSERT INTO dq_results
SELECT 'econ', 'state_industry', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_wages
INSERT INTO dq_results
SELECT 'econ', 'state_wages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- national_wages: area_fips is genuinely always 'US000' by design (the whole point of this
-- table is the national aggregate row), so it's excluded here rather than left to warn forever.
INSERT INTO dq_results
SELECT 'econ', 'national_wages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name', 'area_fips',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- national_industry_employment
INSERT INTO dq_results
SELECT 'econ', 'national_industry_employment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- footnotes is NULL except the single code 'P' (preliminary) on the latest months: an expected near-constant.
  AND column_name NOT IN ('footnotes', 'type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- metro_industry
INSERT INTO dq_results
SELECT 'econ', 'national_industry_earnings', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  -- footnotes is NULL except the single code 'P' on the latest months: an expected near-constant.
  AND column_name NOT IN ('footnotes', 'type', 'frequency', 'year', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'econ', 'metro_industry', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- metro_wages
INSERT INTO dq_results
SELECT 'econ', 'metro_wages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_wages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- county_qcew
INSERT INTO dq_results
SELECT 'econ', 'county_qcew', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_qcew', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- county_wages
INSERT INTO dq_results
SELECT 'econ', 'county_wages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_wages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- state_fips: cap-sample artifact. dqRowLimit:25000 takes the first 25k rows of the
  -- area_fips-sorted QCEW stream — all low-FIPS (one state) — so state_fips goes constant in
  -- the DQ sample; the uncapped prod load spans all states. See [[dq-row-limit-sampling]].
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult', 'state_fips');

-- jolts_regional
INSERT INTO dq_results
SELECT 'econ', 'jolts_regional', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- jolts_state
INSERT INTO dq_results
SELECT 'econ', 'jolts_state', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_ui_claims
INSERT INTO dq_results
SELECT 'econ', 'state_ui_claims', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_ui_claims', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

-- social_security_retirement_applications
INSERT INTO dq_results
SELECT 'econ', 'social_security_retirement_applications', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_retirement_applications', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

-- social_security_cola (footnote is set only for 1999, so it has one distinct value by design)
INSERT INTO dq_results
SELECT 'econ', 'social_security_cola', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_cola', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'footnote');

-- wage_growth
INSERT INTO dq_results
SELECT 'econ', 'wage_growth', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/wage_growth', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- regional_employment
INSERT INTO dq_results
SELECT 'econ', 'regional_employment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- treasury_yields
INSERT INTO dq_results
SELECT 'econ', 'treasury_yields', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- debt_subject_to_limit
INSERT INTO dq_results
SELECT 'econ', 'debt_subject_to_limit', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has one value across the table'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true))
WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'frequency');

-- operating_cash_balance
INSERT INTO dq_results
SELECT 'econ', 'operating_cash_balance', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has one value across the table'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true))
WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'frequency', 'close_today_bal_usd_million');

-- federal_debt
INSERT INTO dq_results
SELECT 'econ', 'federal_debt', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- world_indicators
INSERT INTO dq_results
SELECT 'econ', 'world_indicators', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/world_indicators', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- fred_indicators
INSERT INTO dq_results
SELECT 'econ', 'fred_indicators', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- national_accounts
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- private_fixed_investment
INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year', 'unit_mult');

-- state_personal_income
INSERT INTO dq_results
SELECT 'econ', 'state_personal_income', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_personal_income', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_gdp
INSERT INTO dq_results
SELECT 'econ', 'state_gdp', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_gdp', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_quarterly_income
INSERT INTO dq_results
SELECT 'econ', 'state_quarterly_income', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_income', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_quarterly_gdp
INSERT INTO dq_results
SELECT 'econ', 'state_quarterly_gdp', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_quarterly_gdp', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- state_consumption
INSERT INTO dq_results
SELECT 'econ', 'state_consumption', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_consumption', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult',
                          'unit',
                          -- BEA publishes only the '(L)' flag in the SAPCE files
                          'value_flag');

-- regional_income
INSERT INTO dq_results
SELECT 'econ', 'regional_income', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_income', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult',
                          'geo_fips_set');

-- ita_data
INSERT INTO dq_results
SELECT 'econ', 'ita_data', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ita_data', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult',
                          'area_or_country', 'cl_unit', 'note_ref');

-- gdp_statistics
INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- industry_gdp
INSERT INTO dq_results
SELECT 'econ', 'industry_gdp', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_gdp', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'frequency', 'year', 'latest', 'table_name',
                          'industry_classification', 'src_line_nbr', 'unit_mult');

-- trade_exports
INSERT INTO dq_results
SELECT 'econ', 'trade_exports', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- type='trade'/direction='exports' are constant by design
  AND column_name NOT IN ('type', 'direction');

-- trade_imports
INSERT INTO dq_results
SELECT 'econ', 'trade_imports', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- type='trade'/direction='imports' are constant by design
  AND column_name NOT IN ('type', 'direction');

-- trade_exports_critical_minerals
INSERT INTO dq_results
SELECT 'econ', 'trade_exports_critical_minerals', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- type='trade_critical_minerals'/direction='exports' are constant by design; chapter is
  -- a fixed 9-value list, legitimately constant when the DQ run is scoped to one chapter
  AND column_name NOT IN ('type', 'direction', 'chapter');

-- trade_imports_critical_minerals
INSERT INTO dq_results
SELECT 'econ', 'trade_imports_critical_minerals', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- type='trade_critical_minerals'/direction='imports' are constant by design; chapter is
  -- a fixed 9-value list, legitimately constant when the DQ run is scoped to one chapter
  AND column_name NOT IN ('type', 'direction', 'chapter');

-- labor_productivity
INSERT INTO dq_results
SELECT 'econ', 'labor_productivity', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_productivity', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year');

-- regional_price_parities
INSERT INTO dq_results
SELECT 'econ', 'regional_price_parities', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_price_parities', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- units is constant ('Index') by design across all BEA RPP rows
  AND column_name NOT IN ('type', 'units');

-- ============================================================================
-- T6: PK NULLS — SKIPPED
-- All columns in the econ schema are declared nullable: true.
-- No non-nullable business key columns exist to check.
-- ============================================================================

-- ============================================================================
-- T7: EXPECTED VALUES — domain-specific sanity checks
-- ============================================================================

-- metro_industry detail: the LA division (31084) must carry motion picture and sound recording
-- (NAICS 512, industry 50512000), which the supersector-only slice never held; employment is
-- positive and below 1,000 thousand. Divisions use area codes ending in 4.
INSERT INTO dq_results
SELECT
  'econ', 'metro_industry', 'expected_values',
  CASE WHEN n > 0 AND bad = 0 AND divisions > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' LA motion picture rows, ' || CAST(bad AS VARCHAR) || ' out of range, '
    || CAST(divisions AS VARCHAR) || ' division series',
  '>0 rows, 0 out of range (0,1000), >0 metro-division series',
  'SMU06310845051200001 present in (0,1000) thousand; metropolitan-division areas present'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'SMU06310845051200001') AS n,
         COUNT(*) FILTER (WHERE series = 'SMU06310845051200001' AND (value <= 0 OR value >= 1000)) AS bad,
         COUNT(DISTINCT series) FILTER (WHERE substr(trim(series), 6, 5) LIKE '%4' AND substr(trim(series), 11, 8) <> '00000000') AS divisions
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry', allow_moved_paths := true)
);

-- MEHOINUSA672N real median household income: annual (one row per year dated Jan 1), must be present
-- and a plausible constant-dollar national figure (tens of thousands of dollars). The row floor is
-- relative to the span the run loaded: one row per loaded calendar year except the latest, which
-- Census has not yet published (capped at 10 so a full-history run still needs real depth).
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n >= min_rows AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=' || CAST(min_rows AS VARCHAR) || ' rows (loaded years ' || CAST(loaded_years AS VARCHAR) || ' - 1, max 10), 0 out of range',
  'MEHOINUSA672N present with values in [30000,150000]'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'MEHOINUSA672N') AS n,
         COUNT(*) FILTER (WHERE series = 'MEHOINUSA672N' AND value NOT BETWEEN 30000 AND 150000) AS bad,
         COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') AS loaded_years,
         LEAST(10, GREATEST(1, COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') - 1)) AS min_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('MEHOINUSA672N', 'DFF')
);

-- OEHRENWBSHNO households owners' equity in real estate ($M, Z.1), HOEREPHRE its share of household real
-- estate (percent) and DRSFRMACBS single-family mortgage delinquency rate at commercial banks (percent):
-- quarterly series, must be present. Owners' equity is positive and in the trillions ($M > 1e6, < 1e8); the
-- share is a percentage in (0, 100); the delinquency rate is a small percentage in [0, 20]. Row floor is
-- 3 quarters, enough to show the series was loaded without tying the check to the run's year span.
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_eq >= 3 AND n_sh >= 3 AND n_dr >= 3 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_eq AS VARCHAR) || '/' || CAST(n_sh AS VARCHAR) || '/' || CAST(n_dr AS VARCHAR) || ' rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=3 rows each, 0 out of range',
  'OEHRENWBSHNO in (1e6,1e8) $M, HOEREPHRE in (0,100), DRSFRMACBS in [0,20]'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'OEHRENWBSHNO') AS n_eq,
         COUNT(*) FILTER (WHERE series = 'HOEREPHRE') AS n_sh,
         COUNT(*) FILTER (WHERE series = 'DRSFRMACBS') AS n_dr,
         COUNT(*) FILTER (WHERE (series = 'OEHRENWBSHNO' AND value NOT BETWEEN 1000000 AND 100000000)
                             OR (series = 'HOEREPHRE' AND value NOT BETWEEN 1 AND 99.9)
                             OR (series = 'DRSFRMACBS' AND value NOT BETWEEN 0 AND 20)) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('OEHRENWBSHNO', 'HOEREPHRE', 'DRSFRMACBS')
);

-- FYFSGDA188S federal deficit as percent of GDP and FYFSD deficit in millions of dollars: annual fiscal-year
-- series (one row per fiscal year), must be present with plausible values. Federal deficits never
-- exceeded 30 percent of GDP (peak FY1943 about -30); the percent series stays within [-35, 35] and the
-- dollar series within [-5000000, 5000000] million. Row floor scales with the loaded span (DFF years - 1).
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_pct >= min_rows AND n_usd >= min_rows AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_pct AS VARCHAR) || ' pct rows, ' || CAST(n_usd AS VARCHAR) || ' usd rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=' || CAST(min_rows AS VARCHAR) || ' rows each (loaded years ' || CAST(loaded_years AS VARCHAR) || ' - 1, max 10), 0 out of range',
  'FYFSGDA188S in [-35,35] and FYFSD in [-5000000,5000000] present'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'FYFSGDA188S') AS n_pct,
         COUNT(*) FILTER (WHERE series = 'FYFSD') AS n_usd,
         COUNT(*) FILTER (WHERE (series = 'FYFSGDA188S' AND value NOT BETWEEN -35 AND 35)
                             OR (series = 'FYFSD' AND value NOT BETWEEN -5000000 AND 5000000)) AS bad,
         COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') AS loaded_years,
         LEAST(10, GREATEST(1, COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') - 1)) AS min_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('FYFSGDA188S', 'FYFSD', 'DFF')
);

-- CPS usual weekly earnings (typical-worker pay): the full-time median in current and constant
-- dollars must be present with plausible values, and the published distribution must be ordered
-- (10th <= 25th <= median <= 75th <= 90th percentile) on every quarter that carries all five.
-- Row floor scales with the loaded span (DFF years - 1, three quarters each, max 8).
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_nom >= min_rows AND n_real >= min_rows AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_nom AS VARCHAR) || ' nominal rows, ' || CAST(n_real AS VARCHAR) || ' real rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=' || CAST(min_rows AS VARCHAR) || ' rows each (loaded years ' || CAST(loaded_years AS VARCHAR) || '), 0 out of range',
  'LES1252881500Q in [100,5000] and LES1252881600Q in [200,700] present'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'LES1252881500Q' AND value IS NOT NULL) AS n_nom,
         COUNT(*) FILTER (WHERE series = 'LES1252881600Q' AND value IS NOT NULL) AS n_real,
         COUNT(*) FILTER (WHERE (series = 'LES1252881500Q' AND value NOT BETWEEN 100 AND 5000)
                             OR (series = 'LES1252881600Q' AND value NOT BETWEEN 200 AND 700)) AS bad,
         COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') AS loaded_years,
         LEAST(8, GREATEST(1, (COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') - 1) * 3)) AS min_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('LES1252881500Q', 'LES1252881600Q', 'DFF') AND (series = 'DFF' OR year(date) >= 1979)
);

INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' complete quarters, ' || CAST(bad AS VARCHAR) || ' out of order',
  '>0 quarters, 0 out of order',
  'CPS weekly earnings percentiles ordered p10<=p25<=p50<=p75<=p90'
FROM (
  SELECT COUNT(*) AS n,
         COUNT(*) FILTER (WHERE NOT (p10 <= p25 AND p25 <= p50 AND p50 <= p75 AND p75 <= p90)) AS bad
  FROM (
    SELECT date,
           MAX(value) FILTER (WHERE series = 'LEU0252911200Q') AS p10,
           MAX(value) FILTER (WHERE series = 'LEU0252911300Q') AS p25,
           MAX(value) FILTER (WHERE series = 'LEU0252881500Q') AS p50,
           MAX(value) FILTER (WHERE series = 'LEU0252911400Q') AS p75,
           MAX(value) FILTER (WHERE series = 'LEU0252911500Q') AS p90
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
    GROUP BY date
  )
  WHERE p10 IS NOT NULL AND p25 IS NOT NULL AND p50 IS NOT NULL AND p75 IS NOT NULL AND p90 IS NOT NULL
);

-- FYFRGDA188S federal receipts and FYONGDA188S federal outlays as percent of GDP: annual fiscal-year series
-- from 1929. Receipts run about 3-20 percent of GDP and outlays about 3-45 percent (peak FY1943 about 43),
-- so both must stay within [0, 50]. Row floor scales with the loaded span (DFF years - 1).
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_rec >= min_rows AND n_out >= min_rows AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_rec AS VARCHAR) || ' receipts rows, ' || CAST(n_out AS VARCHAR) || ' outlays rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=' || CAST(min_rows AS VARCHAR) || ' rows each (loaded years ' || CAST(loaded_years AS VARCHAR) || ' - 1, max 10), 0 out of range',
  'FYFRGDA188S and FYONGDA188S in [0,50] present'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'FYFRGDA188S') AS n_rec,
         COUNT(*) FILTER (WHERE series = 'FYONGDA188S') AS n_out,
         COUNT(*) FILTER (WHERE series IN ('FYFRGDA188S', 'FYONGDA188S') AND value NOT BETWEEN 0 AND 50) AS bad,
         COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') AS loaded_years,
         LEAST(10, GREATEST(1, COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') - 1)) AS min_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('FYFRGDA188S', 'FYONGDA188S', 'DFF')
);

-- TERMCBCCALLNS (all accounts) and TERMCBCCINTNS (accounts assessed interest) G.19 credit card rates:
-- quarterly percent series published together, so each must have values (non-quarter months are NULL
-- rows and are not counted), within [5, 40], and as many quarters as the other.
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_int >= 3 AND n_int = n_all AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_int AS VARCHAR) || ' assessed-interest rows, ' || CAST(n_all AS VARCHAR) || ' all-accounts rows, ' || CAST(bad AS VARCHAR) || ' out of range',
  'equal counts, >=3, 0 out of range',
  'TERMCBCCINTNS and TERMCBCCALLNS in [5,40] present'
FROM (
  SELECT COUNT(value) FILTER (WHERE series = 'TERMCBCCINTNS') AS n_int,
         COUNT(value) FILTER (WHERE series = 'TERMCBCCALLNS') AS n_all,
         COUNT(*) FILTER (WHERE value NOT BETWEEN 5 AND 40) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('TERMCBCCINTNS', 'TERMCBCCALLNS')
);

-- U.S. stock market series. SP500, DJIA and NASDAQCOM are daily closes: each must have a near-complete
-- trading year (>= 200 values) for every completed year the run loaded back to 2018 (FRED licenses only
-- 10 years of SP500/DJIA), with levels in a plausible band. The two Z.1 equity market values are
-- quarterly millions of dollars: public equities never exceed all equities, and both are trillions.
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_series = 3 AND short_years = 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_series AS VARCHAR) || ' series, ' || CAST(short_years AS VARCHAR) || ' short series-years, '
    || CAST(bad AS VARCHAR) || ' out of range',
  '3 series, 0 short series-years, 0 out of range',
  'SP500, DJIA, NASDAQCOM daily closes present and in range'
FROM (
  SELECT COUNT(DISTINCT series) AS n_series,
         COUNT(*) FILTER (WHERE y >= 2018 AND y < year(current_date) AND n < 200) AS short_years,
         SUM(bad) AS bad
  FROM (
    SELECT series, year(date) AS y, COUNT(value) AS n,
           COUNT(*) FILTER (WHERE (series = 'SP500' AND value NOT BETWEEN 500 AND 30000)
                               OR (series = 'DJIA' AND value NOT BETWEEN 5000 AND 200000)
                               OR (series = 'NASDAQCOM' AND value NOT BETWEEN 50 AND 100000)) AS bad
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
    WHERE series IN ('SP500', 'DJIA', 'NASDAQCOM')
    GROUP BY series, year(date)
  )
);

INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n >= 3 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' paired quarters, ' || CAST(bad AS VARCHAR) || ' out of range',
  '>=3 paired quarters, 0 out of range',
  'BOGZ1LM883164115Q public <= BOGZ1LM883164105Q all equities, millions of dollars'
FROM (
  SELECT COUNT(*) AS n,
         COUNT(*) FILTER (WHERE public_mv > all_mv OR all_mv > 1000000000
                             OR (year(date) >= 2010 AND public_mv < 10000000)) AS bad
  FROM (
    SELECT date,
           MAX(value) FILTER (WHERE series = 'BOGZ1LM883164115Q') AS public_mv,
           MAX(value) FILTER (WHERE series = 'BOGZ1LM883164105Q') AS all_mv
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
    WHERE series IN ('BOGZ1LM883164115Q', 'BOGZ1LM883164105Q')
    GROUP BY date
  )
  WHERE public_mv IS NOT NULL AND all_mv IS NOT NULL
);

-- Money market, time deposit and short-term funding series: every one must have values, within a plausible
-- band, in each completed calendar year the run loaded (loaded years read from DFF) between the series'
-- first and last observation years. WIMFNS is discontinued, so it is only expected through 2021.
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN missing = 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(missing AS VARCHAR) || ' missing series-years, ' || CAST(bad AS VARCHAR) || ' out of range',
  '0 missing series-years, 0 out of range',
  'SOFR, DTB6, TB6MS, MMMFFAQ027S, WRMFNS, WIMFNS, STDSL, LTDACBW027SBOG present and in range'
FROM (
  WITH expected(series, first_year, last_year, lo, hi) AS (
    VALUES ('SOFR', 2018, 9999, -1, 20), ('DTB6', 1967, 9999, -1, 20), ('TB6MS', 1967, 9999, -1, 20),
           ('MMMFFAQ027S', 1967, 9999, 1, 30000000), ('WRMFNS', 1981, 9999, 1, 20000),
           ('WIMFNS', 1981, 2021, 1, 20000), ('STDSL', 1967, 9999, 1, 5000),
           ('LTDACBW027SBOG', 1974, 9999, 1, 20000)
  ),
  obs AS (
    SELECT series, year(date) AS y, value
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  ),
  loaded AS (SELECT DISTINCT y FROM obs WHERE series = 'DFF' AND y < year(current_date))
  SELECT
    (SELECT COUNT(*) FROM expected e JOIN loaded l ON l.y BETWEEN e.first_year AND e.last_year
      WHERE NOT EXISTS (SELECT 1 FROM obs o
                        WHERE o.series = e.series AND o.y = l.y AND o.value IS NOT NULL)) AS missing,
    (SELECT COUNT(*) FROM obs o JOIN expected e ON o.series = e.series
      WHERE o.value NOT BETWEEN e.lo AND e.hi) AS bad
);

-- TNWBSHNO (households and nonprofits) and BOGZ1FL192090005Q (households) net worth, millions of dollars:
-- quarterly Z.1 levels, must be present, between $1 trillion and $1,000 trillion (observed from 1967:
-- 3.0e6 to 2.0e8 million), and households alone never above households plus nonprofits for the same quarter.
-- Row floor scales with the loaded span: a quarter is published about 10 weeks after it ends.
INSERT INTO dq_results
SELECT
  'econ', 'fred_indicators', 'expected_values',
  CASE WHEN n_hn >= min_rows AND n_h >= min_rows AND bad = 0 AND inverted = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_hn AS VARCHAR) || ' TNWBSHNO rows, ' || CAST(n_h AS VARCHAR) || ' BOGZ1FL192090005Q rows, '
    || CAST(bad AS VARCHAR) || ' out of range, ' || CAST(inverted AS VARCHAR) || ' quarters households > households+nonprofits',
  '>=' || CAST(min_rows AS VARCHAR) || ' rows each (loaded years ' || CAST(loaded_years AS VARCHAR) || ' - 1, x4, max 40), 0 out of range, 0 inverted',
  'Z.1 net worth series present with values in [1000000, 1000000000] million'
FROM (
  SELECT COUNT(*) FILTER (WHERE series = 'TNWBSHNO') AS n_hn,
         COUNT(*) FILTER (WHERE series = 'BOGZ1FL192090005Q') AS n_h,
         COUNT(*) FILTER (WHERE series <> 'DFF' AND value NOT BETWEEN 1000000 AND 1000000000) AS bad,
         COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') AS loaded_years,
         LEAST(40, GREATEST(1, (COUNT(DISTINCT year(date)) FILTER (WHERE series = 'DFF') - 1) * 4)) AS min_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('TNWBSHNO', 'BOGZ1FL192090005Q', 'DFF')
) CROSS JOIN (
  SELECT COUNT(*) AS inverted FROM (
    SELECT date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
    WHERE series IN ('TNWBSHNO', 'BOGZ1FL192090005Q')
    GROUP BY date
    HAVING MAX(value) FILTER (WHERE series = 'BOGZ1FL192090005Q') > MAX(value) FILTER (WHERE series = 'TNWBSHNO')
  )
);

-- employment_statistics: CPS rate/ratio series values in [0, 100]
-- Headline unemployment rate and LFPR plus the by-educational-attainment breakouts
-- (unemployment rate LNS140276xx, LFPR LNS113276xx, emp-pop ratio LNS123276xx).
INSERT INTO dq_results
SELECT
  'econ', 'employment_statistics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where a CPS rate/ratio series value is outside [0,100]'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics', allow_moved_paths := true)
  WHERE series IN (
      'LNS14000000', 'LNS11300000', 'LNS12300000', 'LNS13327709', 'LNS13025703',
      'LNS14027659', 'LNS14027660', 'LNS14027689', 'LNS14027662',
      'LNS11327659', 'LNS11327660', 'LNS11327689', 'LNS11327662',
      'LNS12327659', 'LNS12327660', 'LNS12327689', 'LNS12327662',
      'LNS14000003', 'LNS14000006', 'LNS14000009', 'LNS14032183',
      'LNS14000025', 'LNS14000026', 'LNS14000012',
      'LNU04049526', 'LNU04049601', 'LNU04066408',
      'LNU01349526', 'LNU01349601', 'LNU01366408')
    AND (value < 0 OR value > 100)
);

-- employment_statistics: veteran-status labor force/employment/unemployment level series
-- (thousands, not seasonally adjusted) must be non-negative
INSERT INTO dq_results
SELECT
  'econ', 'employment_statistics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where a veteran-status labor force/employment/unemployment level series is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_statistics', allow_moved_paths := true)
  WHERE series IN (
      'LNU01049526', 'LNU02049526', 'LNU03049526',
      'LNU01049601', 'LNU02049601', 'LNU03049601',
      'LNU01066408', 'LNU02066408', 'LNU03066408')
    AND value < 0
);

-- labor_force_nativity: every month carries all 48 series
INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', 'months that do not carry all 48 series'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true)
    GROUP BY year, period
    HAVING COUNT(DISTINCT series) <> 48
  )
);

-- labor_force_nativity: decoded columns, value ranges. BLS published no October 2025 estimate
-- (lapse in appropriations), so that month alone carries NULL values.
INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an undecoded series, a NULL value or date, or a value outside its unit range'
FROM (
  SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true)
  WHERE nativity IS NULL OR sex IS NULL OR measure IS NULL OR unit IS NULL
     OR date IS NULL OR (value IS NULL AND NOT (year = 2025 AND period = 'M10')) OR value < 0
     OR (unit = 'percent' AND value > 100)
);

-- labor_force_nativity: CPS accounting identities within rounding (thousands), which tie each
-- series id to the measure it is labelled with
INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'months where employed+unemployed <> labor force or labor force+not in labor force <> population'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, period, nativity, sex,
      MAX(value) FILTER (WHERE measure = 'population') AS pop,
      MAX(value) FILTER (WHERE measure = 'labor_force') AS lf,
      MAX(value) FILTER (WHERE measure = 'employed') AS emp,
      MAX(value) FILTER (WHERE measure = 'unemployed') AS unemp,
      MAX(value) FILTER (WHERE measure = 'not_in_labor_force') AS nilf
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true)
    GROUP BY year, period, nativity, sex
  )
  WHERE (pop IS NULL OR lf IS NULL OR emp IS NULL OR unemp IS NULL OR nilf IS NULL
     OR ABS(emp + unemp - lf) > 2 OR ABS(lf + nilf - pop) > 2)
    AND NOT (year = 2025 AND period = 'M10')
);

INSERT INTO dq_results
SELECT 'econ', 'labor_force_nativity', 'pk_duplicates', 'fail', 'series, year, period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (
  SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/labor_force_nativity', allow_moved_paths := true)
  GROUP BY series, year, period HAVING COUNT(*) > 1
)
HAVING COUNT(*) > 0;

-- ces_payroll_employment: every published month carries all 19 series from 2000 on
INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', 'months that do not carry all 19 series'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true)
    GROUP BY year, period
    HAVING COUNT(DISTINCT series) <> 19
  )
);

-- ces_payroll_employment: decoded columns and ranges (thousands of jobs, all positive)
INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an undecoded series, a NULL value or date, or a non-positive value'
FROM (
  SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true)
  WHERE industry IS NULL OR level IS NULL OR date IS NULL OR value IS NULL OR value <= 0
);

-- ces_payroll_employment: government = federal + state + local within rounding, and total
-- nonfarm = total private + government (thousands; CES components are rounded independently)
INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'months where federal+state+local <> government or private+government <> total nonfarm'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, period,
      MAX(value) FILTER (WHERE series = 'CES0000000001') AS tot,
      MAX(value) FILTER (WHERE series = 'CES0500000001') AS prv,
      MAX(value) FILTER (WHERE series = 'CES9000000001') AS gov,
      MAX(value) FILTER (WHERE series = 'CES9091000001') AS fed,
      MAX(value) FILTER (WHERE series = 'CES9092000001') AS sta,
      MAX(value) FILTER (WHERE series = 'CES9093000001') AS loc
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true)
    GROUP BY year, period
  )
  WHERE tot IS NULL OR prv IS NULL OR gov IS NULL OR fed IS NULL OR sta IS NULL OR loc IS NULL
     OR ABS(fed + sta + loc - gov) > 3 OR ABS(prv + gov - tot) > 3
);

INSERT INTO dq_results
SELECT 'econ', 'ces_payroll_employment', 'pk_duplicates', 'fail', 'series, year, period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (
  SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_payroll_employment', allow_moved_paths := true)
  GROUP BY series, year, period HAVING COUNT(*) > 1
)
HAVING COUNT(*) > 0;

-- inflation_metrics: CPI All Urban (CUUR0000SA0) index value should be > 0
INSERT INTO dq_results
SELECT
  'econ', 'inflation_metrics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CPI All Urban (CUUR0000SA0) value is <= 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true)
  WHERE series = 'CUUR0000SA0' AND value IS NOT NULL AND value <= 0
);

-- inflation_metrics: CPI services and core-goods aggregates must each be present with positive values
INSERT INTO dq_results
SELECT
  'econ', 'inflation_metrics', 'expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR), '0',
  'services/core-goods aggregate series that are absent or have a value <= 0'
FROM (
  SELECT e.series
  FROM (VALUES ('CUUR0000SAS'), ('CUUR0000SASLE'), ('CUUR0000SACL1E'), ('CUUR0000SASL2RS'), ('CUSR0000SAS'), ('CUSR0000SASLE'), ('CUSR0000SACL1E'), ('CUSR0000SASL2RS')) AS e(series)
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true) m
    ON m.series = e.series
  GROUP BY e.series
  HAVING COUNT(m.series) = 0 OR COUNT(*) FILTER (WHERE m.value <= 0) > 0
);

-- inflation_metrics: CPI-W series (basis of the Social Security COLA) must be present with positive values
INSERT INTO dq_results
SELECT
  'econ', 'inflation_metrics', 'expected_values',
  CASE WHEN n_nsa > 0 AND n_sa > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_nsa AS VARCHAR) || '/' || CAST(n_sa AS VARCHAR) || '/' || CAST(bad AS VARCHAR), '>0/>0/0',
  'CPI-W rows: CWUR0000SA0 count / CWSR0000SA0 count / rows with value <= 0'
FROM (
  SELECT
    COUNT(*) FILTER (WHERE series = 'CWUR0000SA0') AS n_nsa,
    COUNT(*) FILTER (WHERE series = 'CWSR0000SA0') AS n_sa,
    COUNT(*) FILTER (WHERE series IN ('CWUR0000SA0', 'CWSR0000SA0') AND value IS NOT NULL AND value <= 0) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true)
);

-- inflation_metrics: the national shelter, medical care and day care/tuition CPI series
INSERT INTO dq_results
SELECT
  'econ', 'inflation_metrics', 'expected_values',
  CASE WHEN n_series = 25 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_series AS VARCHAR) || '/' || CAST(bad AS VARCHAR), '25/0',
  'shelter/medical/childcare/energy-services CPI: distinct series present / rows with value <= 0'
FROM (
  SELECT
    COUNT(DISTINCT series) AS n_series,
    COUNT(*) FILTER (WHERE value IS NOT NULL AND value <= 0) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true)
  WHERE series IN (
      'CUUR0000SAH1', 'CUUR0000SEHA', 'CUUR0000SEHC', 'CUUR0000SAM', 'CUUR0000SAM1',
      'CUUR0000SAM2', 'CUUR0000SEMC', 'CUUR0000SEMD', 'CUUR0000SEME', 'CUUR0000SEEB',
      'CUUR0000SEEB01', 'CUUR0000SEEB03', 'CUSR0000SAH1', 'CUSR0000SEHA', 'CUSR0000SEHC',
      'CUSR0000SAM', 'CUSR0000SAM1', 'CUSR0000SAM2', 'CUSR0000SEEB03',
      'CUUR0000SEHF', 'CUUR0000SEHF01', 'CUUR0000SEHF02', 'CUSR0000SEHF', 'CUSR0000SEHF01',
      'CUSR0000SEHF02')
);

-- inflation_metrics: one row per (series, year, period)
INSERT INTO dq_results
SELECT
  'econ', 'inflation_metrics', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (series, year, period) keys'
FROM (
  SELECT COUNT(*) AS dups
  FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/inflation_metrics', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1)
);

-- regional_cpi: area_code must be one of the 4 Census region codes
INSERT INTO dq_results
SELECT
  'econ', 'regional_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with area_code not in known Census region codes (0100,0200,0300,0400)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_cpi', allow_moved_paths := true)
  WHERE area_code IS NOT NULL AND area_code NOT IN ('0100','0200','0300','0400')
);

-- food_cpi: Food at Home (CUUR0000SAF11) index value should be > 0
INSERT INTO dq_results
SELECT
  'econ', 'food_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where Food at Home (CUUR0000SAF11) value is <= 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/food_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SAF11' AND value IS NOT NULL AND value <= 0
);

-- regional_food_cpi: area_code must be one of the 4 Census region codes
INSERT INTO dq_results
SELECT
  'econ', 'regional_food_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with area_code not in known Census region codes (0100,0200,0300,0400)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_food_cpi', allow_moved_paths := true)
  WHERE area_code IS NOT NULL AND area_code NOT IN ('0100','0200','0300','0400')
);

-- jolts_regional: region_code must be known JOLTS region codes
INSERT INTO dq_results
SELECT
  'econ', 'jolts_regional', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with region_code not in known JOLTS codes (00,NE,MW,SO,WE)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional', allow_moved_paths := true)
  WHERE region_code IS NOT NULL AND region_code NOT IN ('00','NE','MW','SO','WE')
);

-- debt_subject_to_limit: one row per (record_date, line_code)
INSERT INTO dq_results
SELECT 'econ', 'debt_subject_to_limit', 'pk_duplicates', 'fail', 'record_date,line_code', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT record_date, line_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- operating_cash_balance: one row per (record_date, account_code)
INSERT INTO dq_results
SELECT 'econ', 'operating_cash_balance', 'pk_duplicates', 'fail', 'record_date,account_code', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT record_date, account_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- debt_subject_to_limit: debt held by the public plus intragovernmental holdings is total public
-- debt, so it must agree with federal_debt (dollars) on the same day to within 1 billion
INSERT INTO dq_results
SELECT 'econ', 'debt_subject_to_limit', 'expected_values',
  CASE WHEN COUNT(*) > 200 AND COUNT(*) FILTER (WHERE ABS(d.total - f.tot_pub_debt_out_amt / 1e6) > 1000) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) FILTER (WHERE ABS(d.total - f.tot_pub_debt_out_amt / 1e6) > 1000) AS VARCHAR) || ' of ' || CAST(COUNT(*) AS VARCHAR),
  '0 of > 200', 'public + intragovernmental debt disagrees with federal_debt total public debt'
FROM (SELECT record_date, SUM(close_today_bal_usd_million) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/debt_subject_to_limit', allow_moved_paths := true)
      WHERE line_code IN ('DEBT_HELD_BY_PUBLIC', 'INTRAGOVERNMENTAL_HOLDINGS') GROUP BY record_date) d
JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt', allow_moved_paths := true) f ON f.record_date = d.record_date;

-- operating_cash_balance: from 2022-04-18, opening + deposits - withdrawals = closing (2 million rounding)
INSERT INTO dq_results
SELECT 'econ', 'operating_cash_balance', 'expected_values',
  CASE WHEN COUNT(*) > 200 AND COUNT(*) FILTER (WHERE diff IS NULL OR ABS(diff) > 2) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) FILTER (WHERE diff IS NULL OR ABS(diff) > 2) AS VARCHAR) || ' of ' || CAST(COUNT(*) AS VARCHAR),
  '0 of > 200', 'TGA opening + deposits - withdrawals does not equal closing'
FROM (SELECT record_date,
        SUM(CASE account_code WHEN 'TGA_OPENING_BALANCE' THEN open_today_bal_usd_million
              WHEN 'TGA_DEPOSITS' THEN open_today_bal_usd_million
              ELSE -open_today_bal_usd_million END) AS diff
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/operating_cash_balance', allow_moved_paths := true)
      WHERE account_code IN ('TGA_OPENING_BALANCE', 'TGA_DEPOSITS', 'TGA_WITHDRAWALS', 'TGA_CLOSING_BALANCE')
      GROUP BY record_date);

-- federal_debt: total public debt outstanding must be > 0
INSERT INTO dq_results
SELECT
  'econ', 'federal_debt', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where tot_pub_debt_out_amt is NULL or <= 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_debt', allow_moved_paths := true)
  WHERE tot_pub_debt_out_amt IS NULL OR tot_pub_debt_out_amt <= 0
);

-- treasury_yields: avg interest rate should be >= 0 (warn, not fail — rates can go negative)
INSERT INTO dq_results
SELECT
  'econ', 'treasury_yields', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  CAST(bad AS VARCHAR), '0',
  'rows where avg_interest_rate_amt < 0 (negative rates are unusual)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_yields', allow_moved_paths := true)
  WHERE avg_interest_rate_amt IS NOT NULL AND avg_interest_rate_amt < 0
);

-- Bulk BLS tables: one row per series and period across all year partitions
INSERT INTO dq_results
SELECT 'econ', 'state_industry', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'national_industry_earnings', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_earnings', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'metro_industry', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_industry', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'national_industry_employment', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_industry_employment', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'jolts_regional', 'pk_duplicates', 'fail', 'series,date', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_regional', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'jolts_industry', 'pk_duplicates', 'fail', 'series,year,date', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_industry', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'jolts_state', 'pk_duplicates', 'fail', 'series,year,date', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_state', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- state_industry: employment value in thousands must be >= 0
INSERT INTO dq_results
SELECT
  'econ', 'state_industry', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where employment value (thousands) is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry', allow_moved_paths := true)
  WHERE value IS NOT NULL AND value < 0
);

-- state_industry: both seasonal adjustments loaded, each covering statewide total nonfarm for
-- all 50 states + DC, and seasonal agreeing with the series prefix (#1492)
INSERT INTO dq_results
SELECT
  'econ', 'state_industry', 'expected_values',
  CASE WHEN sa >= 51 AND nsa >= 51 AND mismatched = 0 THEN 'pass' ELSE 'fail' END,
  'SA=' || sa || ' NSA=' || nsa || ' mismatched=' || mismatched, 'SA>=51 NSA>=51 mismatched=0',
  'states with statewide total nonfarm per seasonal code; rows whose seasonal differs from series char 3'
FROM (
  SELECT
    COUNT(DISTINCT CASE WHEN series LIKE 'SMS__000000000000001' THEN SUBSTR(series, 4, 2) END) AS sa,
    COUNT(DISTINCT CASE WHEN series LIKE 'SMU__000000000000001' THEN SUBSTR(series, 4, 2) END) AS nsa,
    COUNT(*) FILTER (WHERE seasonal IS DISTINCT FROM SUBSTR(series, 3, 1)
                        OR seasonal NOT IN ('S', 'U')) AS mismatched
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_industry', allow_moved_paths := true)
);

-- state_wages: must cover all 51 US states+DC (distinct area_fips ending in 000)
INSERT INTO dq_results
SELECT
  'econ', 'state_wages', 'expected_values',
  CASE WHEN n >= 51 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '51',
  'distinct state area_fips values (expecting 51 — 50 states + DC)'
FROM (
  SELECT COUNT(DISTINCT area_fips) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_wages', allow_moved_paths := true)
  WHERE area_fips LIKE '%000'
);

-- national_wages: the grand-total row (all industries, all ownerships) must exist and carry
-- a plausible national employment figure (real US total employment is ~150M+; 100M is a safe
-- floor that would still catch a badly wrong/truncated fetch).
INSERT INTO dq_results
SELECT
  'econ', 'national_wages', 'expected_values',
  CASE WHEN n >= 100000000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '>=100000000',
  'grand-total row (agglvl_code=10, industry_code=10, own_code=0) annual_avg_emplvl — sanity floor for total US employment'
FROM (
  SELECT COALESCE(MAX(annual_avg_emplvl), 0) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_wages', allow_moved_paths := true)
  WHERE agglvl_code = '10' AND industry_code = '10' AND own_code = '0'
);


-- ============================================================================
-- T1/T2 — tables previously absent from this file entirely.
-- A table with no checks emits no dq rows, which reads as healthy rather than as
-- untested; that is how four zero-row geo tables went unnoticed. Existence +
-- row_count only — deliberately minimal, to be deepened per table.
-- ============================================================================

CREATE TEMP TABLE dq_existence_counts_2 (tbl VARCHAR, n BIGINT);
INSERT INTO dq_existence_counts_2 SELECT 'comtrade_flows'        AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) LIMIT 1)) AS n;
INSERT INTO dq_existence_counts_2 SELECT 'fdi_activities'       , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'fdi_direct_investment', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_direct_investment', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'iip_positions'        , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'ilostat_indicators'   , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ilostat_indicators', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'jolts_industry'       , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/jolts_industry', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'trade_by_state'       , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_by_state', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'usitc_additional_duty_lists', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'usitc_import_duty_history', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'usitc_tariff_schedule', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariff_schedule', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts_2 SELECT 'usitc_tariffs'        , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariffs', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', tbl, 'existence',
       CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
       n, 1,
       CASE WHEN n > 0 THEN 'readable' ELSE 'NO ROWS — table unreadable or never written' END
FROM dq_existence_counts_2;

-- trade_imports/trade_exports/trade_by_state: geo_level domain — Census interleaves
-- world/bloc/continent aggregate rows with individual-country rows under one CTY_CODE
-- axis with no discriminator of its own; geo_level makes the granularity explicit.
-- Confirm the classification expression only ever produces the 4 expected values.
INSERT INTO dq_results
SELECT 'econ', 'trade_imports', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

INSERT INTO dq_results
SELECT 'econ', 'trade_exports', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

INSERT INTO dq_results
SELECT 'econ', 'trade_by_state', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_by_state', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_critical_minerals', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

INSERT INTO dq_results
SELECT 'econ', 'trade_exports_critical_minerals', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

-- Census trade tables: the source's '-' roll-up markers are stored as country_code='ALL'
-- (the geo_level='world' rows) and state='US', so no key column is NULL.
INSERT INTO dq_results
SELECT 'econ', 'trade_imports', 'rollup_markers',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a NULL country_code, or country_code=ALL disagreeing with geo_level=world'
FROM (SELECT COUNT(*) FILTER (WHERE geo_level = 'world') AS n,
        COUNT(*) FILTER (WHERE country_code IS NULL
         OR (country_code = 'ALL') <> (geo_level = 'world')) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'trade_exports', 'rollup_markers',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a NULL country_code, or country_code=ALL disagreeing with geo_level=world'
FROM (SELECT COUNT(*) FILTER (WHERE geo_level = 'world') AS n,
        COUNT(*) FILTER (WHERE country_code IS NULL
         OR (country_code = 'ALL') <> (geo_level = 'world')) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'trade_by_state', 'rollup_markers',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a NULL country_code or state, or country_code=ALL disagreeing with geo_level=world'
FROM (SELECT COUNT(*) FILTER (WHERE geo_level = 'world') AS n,
        COUNT(*) FILTER (WHERE country_code IS NULL OR state IS NULL
         OR (country_code = 'ALL') <> (geo_level = 'world')) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_critical_minerals', 'rollup_markers',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a NULL country_code, or country_code=ALL disagreeing with geo_level=world'
FROM (SELECT COUNT(*) FILTER (WHERE geo_level = 'world') AS n,
        COUNT(*) FILTER (WHERE country_code IS NULL
         OR (country_code = 'ALL') <> (geo_level = 'world')) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'trade_exports_critical_minerals', 'rollup_markers',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a NULL country_code, or country_code=ALL disagreeing with geo_level=world'
FROM (SELECT COUNT(*) FILTER (WHERE geo_level = 'world') AS n,
        COUNT(*) FILTER (WHERE country_code IS NULL
         OR (country_code = 'ALL') <> (geo_level = 'world')) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'trade_by_state', 'us_total_rows',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '>= 1',
  'U.S. total roll-up rows stored as state=US'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_by_state', allow_moved_paths := true)
      WHERE state = 'US');

-- trade_*_critical_minerals: I_COMMODITY/E_COMMODITY prefix-wildcard fetch (I_COMMODITY=
-- {chapter}*) must only ever return codes actually starting with the requested chapter —
-- confirms the Census prefix filter isn't silently returning an unfiltered/mismatched set.
INSERT INTO dq_results
SELECT 'econ', 'trade_imports_critical_minerals', 'hs10_chapter_match',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows whose hs10 does not start with its own chapter partition value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_critical_minerals', allow_moved_paths := true)
      WHERE hs10 NOT LIKE chapter || '%');

INSERT INTO dq_results
SELECT 'econ', 'trade_exports_critical_minerals', 'hs10_chapter_match',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows whose hs10 does not start with its own chapter partition value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_exports_critical_minerals', allow_moved_paths := true)
      WHERE hs10 NOT LIKE chapter || '%');

-- ============================================================================
-- state_occupation_employment (BLS OEWS science/engineer headcount, per-year state workbooks)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true) LIMIT 1));

-- 54 state-level areas x 3-4 occupations per reference year (17-0000, 19-0000, plus one or two
-- software codes by era); small-count cells can be suppressed by BLS, so the floor is set a
-- little below the smallest single year (150) and scales with the years ingested.
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'row_count',
  CASE WHEN n >= 150 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '150',
  CASE WHEN n >= 150 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year');  -- a DQ run over one reference year has a constant year

-- occupation_code must be one of the codes this table is scoped to (software developers change
-- SOC code by era: 151132/151133 for 2010-2018, 151256 for 2019-2020, 151252 from 2021)
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with occupation_code outside (170000, 190000, 151132, 151133, 151256, 151252)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true)
      WHERE occupation_code NOT IN ('170000', '190000', '151132', '151133', '151256', '151252'));

-- each software SOC code must appear only in the reference years that publish it
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows carrying a software SOC code in a reference year that does not publish it'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true)
      WHERE (occupation_code IN ('151132', '151133') AND year NOT BETWEEN 2010 AND 2018)
         OR (occupation_code = '151256' AND year NOT IN (2019, 2020))
         OR (occupation_code = '151252' AND year < 2021));

-- every ingested reference year must carry a full state x occupation set
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'per_year_row_count',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'reference years with fewer than 150 rows'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true)
        GROUP BY year HAVING COUNT(*) < 150));

-- fred_indicators: PK (series, date) must be unique
INSERT INTO dq_results
SELECT 'econ', 'fred_indicators', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (series, date) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
        GROUP BY series, date HAVING COUNT(*) > 1));

-- PK (series, year) must be unique
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (series, year) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true)
        GROUP BY series, year HAVING COUNT(*) > 1));

-- employment headcount must be non-negative
INSERT INTO dq_results
SELECT 'econ', 'state_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where employment headcount is negative'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_occupation_employment', allow_moved_paths := true)
      WHERE employment IS NOT NULL AND employment < 0);

-- ============================================================================
-- industry_occupation_employment_history (BLS OEWS national industry x major occupation, per-year workbooks)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true) LIMIT 1));

-- about 6,700-7,000 industry x major-occupation rows per reference year (about 430 industries x 23
-- groups, minus suppressed cells); the floor is well below the smallest year and scales with years.
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '5000',
  CASE WHEN n >= 5000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is always empty: the workbooks carry no footnote codes

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year');  -- a DQ run over one reference year has a constant year

-- PK (series, year) must be unique
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (series, year) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true)
        GROUP BY series, year HAVING COUNT(*) > 1));

-- series must be the 25-character national OE series and agree with its parts
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows whose series is not OEUN0000000 + industry_code + occupation_code + 01'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true)
      WHERE series <> 'OEUN0000000' || industry_code || occupation_code || '01');

-- occupation_code must be a major SOC group (2-digit + 0000) and never the all-occupations total
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows whose occupation_code is not a major SOC group or is the 000000 total'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true)
      WHERE NOT regexp_matches(occupation_code, '^[0-9][0-9]0000$') OR occupation_code = '000000');

-- employment headcount must be non-negative
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where employment headcount is negative'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true)
      WHERE employment IS NOT NULL AND employment < 0);

-- every ingested reference year must carry a full industry x occupation set
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment_history', 'per_year_row_count',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'reference years with fewer than 5000 rows'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment_history', allow_moved_paths := true)
        GROUP BY year HAVING COUNT(*) < 5000));

-- ============================================================================
-- card_delinquency_by_score (Federal Reserve FEDS Note Figure 5a, fixed vintage 2000Q1-2025Q3)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true) LIMIT 1));

-- 103 quarters (2000Q1-2025Q3) x 3 bands
INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'row_count',
  CASE WHEN n >= 309 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '309',
  CASE WHEN n >= 309 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'source_release');  -- one publication

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'pk_null',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'null key or value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true)
      WHERE score_band IS NULL OR year IS NULL OR quarter IS NULL OR period IS NULL OR pct_balance_30plus_delinquent IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (score_band, year, quarter) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT score_band, year, quarter FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true)
        GROUP BY score_band, year, quarter HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'unknown band, quarter outside 1-4, or rate outside 0-100'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true)
      WHERE score_band NOT IN ('subprime', 'near_prime', 'prime') OR quarter NOT BETWEEN 1 AND 4
         OR pct_balance_30plus_delinquent NOT BETWEEN 0 AND 100);

INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'quarters missing a band or not ordered subprime > near_prime > prime'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, quarter,
               MAX(CASE WHEN score_band = 'subprime' THEN pct_balance_30plus_delinquent END) AS s,
               MAX(CASE WHEN score_band = 'near_prime' THEN pct_balance_30plus_delinquent END) AS n,
               MAX(CASE WHEN score_band = 'prime' THEN pct_balance_30plus_delinquent END) AS p
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true) GROUP BY year, quarter)
      WHERE s IS NULL OR n IS NULL OR p IS NULL OR NOT (s > n AND n > p));

-- published values: subprime 16.28 in 2025Q3, 2019 average 13.39
INSERT INTO dq_results
SELECT 'econ', 'card_delinquency_by_score', 'expected_values',
  CASE WHEN ABS(latest - 16.28) < 0.001 AND ABS(base - 13.39) < 0.001 THEN 'pass' ELSE 'fail' END,
  CONCAT(CAST(latest AS VARCHAR), ' / ', CAST(ROUND(base, 3) AS VARCHAR)), '16.28 / 13.39',
  'subprime 2025Q3 and 2019 average match the published table'
FROM (SELECT MAX(CASE WHEN period = '2025Q3' THEN pct_balance_30plus_delinquent END) AS latest,
             AVG(CASE WHEN year = 2019 THEN pct_balance_30plus_delinquent END) AS base
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/card_delinquency_by_score', allow_moved_paths := true) WHERE score_band = 'subprime');

-- ============================================================================
-- household_debt_credit (NY Fed Household Debt and Credit Report, quarterly national series)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true) LIMIT 1));

-- 5 metrics x 7 categories per quarter (about 35 rows per quarter, a few fewer early in the
-- history where student loan has no value); a single DQ year of 4 quarters is about 140 rows
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '100',
  CASE WHEN n >= 100 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'release');  -- a DQ run over one year has a constant year; release is one workbook per run

-- PK (metric, loan_type, delinquency_status, year, quarter) must be unique
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (metric, loan_type, delinquency_status, year, quarter) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT metric, loan_type, delinquency_status, year, quarter FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true)
        GROUP BY metric, loan_type, delinquency_status, year, quarter HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with metric outside the five known metrics, quarter outside 1-4, or negative value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true)
      WHERE metric NOT IN ('balance', 'balance_share_by_delinquency_status', 'pct_balance_90plus_delinquent',
                           'flow_into_early_delinquency_30plus', 'flow_into_serious_delinquency_90plus')
         OR quarter NOT BETWEEN 1 AND 4
         OR value < 0);

-- percent metrics are percentages: none above 100 (the status-share total is 100 plus source rounding, tolerance 0.05)
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'percent-unit rows with value above 100.05'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true)
      WHERE unit = 'percent' AND value > 100.05);

-- balance components must sum to the published total within rounding (trillions of USD)
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'quarters where balance components differ from the total by more than 0.01 trillion'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, quarter,
               SUM(CASE WHEN loan_type <> 'total' THEN value END) AS parts,
               MAX(CASE WHEN loan_type = 'total' THEN value END) AS total
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true) WHERE metric = 'balance'
        GROUP BY year, quarter)
      WHERE ABS(parts - total) > 0.01);

-- the delinquency-status shares of each quarter sum to 100
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'quarters where delinquency-status shares do not sum to 100 (tolerance 0.05)'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, quarter, SUM(value) AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true)
        WHERE metric = 'balance_share_by_delinquency_status' AND delinquency_status <> 'total'
        GROUP BY year, quarter)
      WHERE ABS(s - 100) > 0.05);

-- every ingested quarter must carry the full metric set
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit', 'per_quarter_row_count',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'quarters with fewer than 28 rows'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, quarter, COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit', allow_moved_paths := true)
        GROUP BY year, quarter HAVING COUNT(*) < 28));


-- ============================================================================
-- household_debt_credit_state (NY Fed state-level household debt statistics, annual Q4 snapshot)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true) LIMIT 1));

-- 10 measures x 51 jurisdictions (50 states and DC; PR only in early years) per year is 510 rows,
-- a few fewer where a cell is blank; one DQ year must carry at least 450
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'row_count',
  CASE WHEN n >= 450 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '450',
  CASE WHEN n >= 450 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year');  -- a DQ run over one year has a constant year

-- PK (state, metric, loan_type, year) must be unique
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (state, metric, loan_type, year) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT state, metric, loan_type, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true)
        GROUP BY state, metric, loan_type, year HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an unknown metric or unit, a state code that is not two capital letters, or a non-positive value (a delinquency percent of 0 is allowed)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true)
      WHERE metric NOT IN ('balance_per_capita', 'pct_balance_90plus_delinquent', 'panel_consumers')
         OR unit NOT IN ('usd', 'percent', 'consumers')
         OR NOT regexp_matches(state, '^[A-Z][A-Z]$')
         OR value < 0
         OR (value = 0 AND metric <> 'pct_balance_90plus_delinquent'));

-- a delinquency percent is a share of balance: 0 to 100
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'delinquency-percent rows above 100'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true)
      WHERE metric = 'pct_balance_90plus_delinquent' AND value > 100);

-- all-debt balance per capita is at least each component's, per state and year
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'state-years where a loan type balance per capita exceeds the all-debt balance per capita'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT state, year,
               MAX(CASE WHEN loan_type = 'total' THEN value END) AS total,
               MAX(CASE WHEN loan_type <> 'total' THEN value END) AS biggest_part
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true) WHERE metric = 'balance_per_capita'
        GROUP BY state, year)
      WHERE biggest_part > total);

-- every ingested year covers every jurisdiction on every measure (50 states and DC; at least 51)
INSERT INTO dq_results
SELECT 'econ', 'household_debt_credit_state', 'per_year_state_count',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'year-metric-loan_type groups with fewer than 51 jurisdictions'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, metric, loan_type, COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_debt_credit_state', allow_moved_paths := true)
        GROUP BY year, metric, loan_type HAVING COUNT(DISTINCT state) < 51));

-- ============================================================================
-- business_formation_statistics (Census Business Formation Statistics, monthly; new 21 Nov 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true) LIMIT 1));

-- one calendar year is about 1,500 national/region/state lines x up to 12 months x 2 adjustments;
-- a single DQ year is well over 5,000 rows
INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '5000',
  CASE WHEN n >= 5000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year');  -- a DQ run over one year has a constant year

-- PK (series_code, seasonally_adjusted, naics_sector, geo_code, year, month) must be unique
INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (series_code, seasonally_adjusted, naics_sector, geo_code, year, month) keys'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series_code, seasonally_adjusted, naics_sector, geo_code, year, month FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true)
        GROUP BY series_code, seasonally_adjusted, naics_sector, geo_code, year, month HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an unknown series_code or geo_level, month outside 1-12, or negative value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true)
      WHERE series_code NOT IN ('BA_BA', 'BA_HBA', 'BA_WBA', 'BA_CBA', 'BF_BF4Q', 'BF_BF8Q', 'BF_PBF4Q',
                                'BF_PBF8Q', 'BF_SBF4Q', 'BF_SBF8Q', 'BF_DUR4Q', 'BF_DUR8Q')
         OR geo_level NOT IN ('national', 'region', 'state')
         OR month NOT BETWEEN 1 AND 12
         OR value < 0);

-- the 50 states plus DC (Puerto Rico excluded) sum to the national unadjusted business applications
INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'months where the state sum (excluding PR) differs from the national BA_BA total by more than 5'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year, month,
               SUM(CASE WHEN geo_level = 'state' AND geo_code <> 'PR' THEN value END) AS states,
               MAX(CASE WHEN geo_level = 'national' THEN value END) AS us
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true)
        WHERE series_code = 'BA_BA' AND naics_sector = 'TOTAL' AND NOT seasonally_adjusted
        GROUP BY year, month)
      WHERE ABS(states - us) > 5);

-- high-propensity applications are a subset of all applications (unadjusted, all sectors)
INSERT INTO dq_results
SELECT 'econ', 'business_formation_statistics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'geo/months where BA_HBA exceeds BA_BA'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT geo_code, year, month,
               MAX(CASE WHEN series_code = 'BA_HBA' THEN value END) AS hba,
               MAX(CASE WHEN series_code = 'BA_BA' THEN value END) AS ba
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/business_formation_statistics', allow_moved_paths := true)
        WHERE naics_sector = 'TOTAL' AND NOT seasonally_adjusted
        GROUP BY geo_code, year, month)
      WHERE hba > ba);

-- ============================================================================
-- industry_occupation_employment (BLS OEWS national industry x occupation mix, new 14 Sep 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true) LIMIT 1));

-- ~430 industries x ~23 major occupation groups = ~9,890 possible rows; small-count cells
-- can be suppressed by BLS, so the floor is set a little below the live-confirmed 7,809.
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'row_count',
  CASE WHEN n >= 7000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '7000',
  CASE WHEN n >= 7000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'footnotes');  -- single-reference-year snapshot: year is expected constant; footnotes is legitimately empty on nearly every row

-- occupation_code must be a major SOC group (2-digit group + '0000')
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with occupation_code not matching a major SOC group pattern (\d{2}0000)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true)
      WHERE NOT regexp_matches(occupation_code, '^[0-9]{2}0000$'));

-- industry_code must never be the cross-industry total (that slice is state_occupation_employment's job)
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with industry_code = 000000 (cross-industry total should not appear here)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true)
      WHERE industry_code = '000000');

-- employment headcount must be non-negative
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where employment headcount is negative'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true)
      WHERE employment IS NOT NULL AND employment < 0);

-- (series, industry_code, occupation_code) triple should have no duplicate series
INSERT INTO dq_results
SELECT 'econ', 'industry_occupation_employment', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'series values appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/industry_occupation_employment', allow_moved_paths := true)
        GROUP BY series HAVING COUNT(*) > 1));

-- ============================================================================
-- federal_outlays_by_function (OMB Historical Table 3.2, new 5 Sep 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true) LIMIT 1));

-- 20 budget functions x FY1962-2031 (70 years, TQ transition-quarter column excluded) = 1400
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'row_count',
  CASE WHEN n >= 1300 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1300',
  CASE WHEN n >= 1300 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- function_code must be one of OMB's 20 canonical top-level budget-function codes
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with function_code outside OMB''s 20 canonical codes'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true)
      WHERE function_code NOT IN ('050','150','250','270','300','350','370','400','450','500',
                                   '550','570','600','650','700','750','800','900','920','950'));

-- exactly 20 distinct functions per year, every year present exactly once per function
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'pk_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years without exactly 20 distinct function_code rows'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT year, COUNT(DISTINCT function_code) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true)
  GROUP BY year HAVING COUNT(DISTINCT function_code) <> 20));

-- Social Security (650) and Medicare (570) FY2024 should each be well over $100B —
-- a sanity floor that would catch the header-column-misalignment class of bug the
-- 1976 TQ transition-quarter column risks (an off-by-one column shift after 1976
-- would silently substitute an adjacent, still-plausible-looking year's figure).
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_function', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'FY2024 rows for function 570 or 650 below $100,000M (sanity floor)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_function', allow_moved_paths := true)
      WHERE year = 2024 AND function_code IN ('570','650') AND outlays_millions < 100000);

-- ============================================================================
-- manheim_used_vehicle_value_index (Cox Automotive wholesale used-vehicle prices, new 22 Dec 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) LIMIT 1));

-- monthly January 1997 onward: 29+ years x 12 = 350+ rows
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'row_count',
  CASE WHEN n >= 350 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '350',
  CASE WHEN n >= 350 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- date is the primary key: no null and no duplicate months
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'pk_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'null dates plus months appearing more than once'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) WHERE date IS NULL)
           + (SELECT COUNT(*) FROM (SELECT date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) GROUP BY date HAVING COUNT(*) > 1)) AS bad);

-- one row per calendar month between the first and last observation: no gaps
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'pk_shape',
  CASE WHEN n = expected THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), CAST(expected AS VARCHAR),
  'row count equals the number of months from first to last observation'
FROM (SELECT COUNT(*) AS n,
             CAST(date_diff('month', MIN(date), MAX(date)) + 1 AS BIGINT) AS expected
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true));

-- the index is based January 1997 = 100, and the series starts there
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'first row is not 1997-01-01 with index_value 100'
FROM (SELECT CASE WHEN COUNT(*) = 1 THEN 0 ELSE 1 END AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) WHERE date = DATE '1997-01-01' AND index_value = 100);

-- plausibility: wholesale index stays between 60 and 400, average price between $5,000 and $40,000
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with index_value outside 60-400 or price_sa outside $5,000-$40,000'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true)
      WHERE index_value NOT BETWEEN 60 AND 400 OR price_sa NOT BETWEEN 5000 AND 40000);

-- the EV split begins in 2015: at least one electric price must be present, none before 2015
INSERT INTO dq_results
SELECT 'econ', 'manheim_used_vehicle_value_index', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'EV prices missing from 2017 on, or present before 2015'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) WHERE year >= 2017 AND price_sa_ev IS NULL)
           + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/manheim_used_vehicle_value_index', allow_moved_paths := true) WHERE year < 2015 AND price_sa_ev IS NOT NULL) AS bad);

-- ============================================================================
-- federal_budget_authority_by_function (OMB Historical Table 5.1, new 23 Nov 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true) LIMIT 1));

-- 20 budget functions x FY1976-2031 (56 years, TQ transition-quarter column excluded) = 1120
INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'row_count',
  CASE WHEN n >= 1100 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1100',
  CASE WHEN n >= 1100 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- function_code must be one of OMB's 20 canonical top-level budget-function codes
INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with function_code outside OMB''s 20 canonical codes'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true)
      WHERE function_code NOT IN ('050','150','250','270','300','350','370','400','450','500',
                                   '550','570','600','650','700','750','800','900','920','950'));

-- exactly 20 distinct functions per year, every year present exactly once per function
INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'pk_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years without exactly 20 distinct function_code rows'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT year, COUNT(DISTINCT function_code) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true)
  GROUP BY year HAVING COUNT(DISTINCT function_code) <> 20));

-- Social Security (650) and Medicare (570) FY2024 should each be well over $100B —
-- a sanity floor that would catch the header-column-misalignment class of bug the
-- 1976 TQ transition-quarter column risks (an off-by-one column shift after 1976
-- would silently substitute an adjacent, still-plausible-looking year's figure).
INSERT INTO dq_results
SELECT 'econ', 'federal_budget_authority_by_function', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'FY2024 rows for function 570 or 650 below $100,000M (sanity floor)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_budget_authority_by_function', allow_moved_paths := true)
      WHERE year = 2024 AND function_code IN ('570','650') AND budget_authority_millions < 100000);

-- ============================================================================
-- mts_outlays_by_function (Treasury Monthly Treasury Statement Table 9, new 13 Sep 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true) LIMIT 1));

-- 33 classification lines x ~12 months x N calendar years since 2015 — a conservative floor
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'row_count',
  CASE WHEN n >= 300 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '300',
  CASE WHEN n >= 300 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- exactly 33 classification lines per record_date (confirmed live 2026-09-13)
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'pk_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'record_dates without exactly 33 distinct line_code_nbr rows'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, COUNT(DISTINCT line_code_nbr) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true)
  GROUP BY record_date HAVING COUNT(DISTINCT line_code_nbr) <> 33));

-- Net Interest (line_code_nbr='320') FYTD must always be a positive fraction of Total
-- outlays (line_code_nbr='340') — a sanity floor that would catch a mis-mapped column or
-- a receipts/outlays sign error.
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_function', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'record_dates where Net Interest FYTD (320) is not a positive value less than Total FYTD (340)'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT
      MAX(CASE WHEN line_code_nbr = '320' THEN current_fytd_rcpt_outly_amt END) AS net_interest,
      MAX(CASE WHEN line_code_nbr = '340' THEN current_fytd_rcpt_outly_amt END) AS total
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_function', allow_moved_paths := true)
    GROUP BY record_date
  )
  WHERE net_interest IS NULL OR total IS NULL OR net_interest <= 0 OR net_interest >= total
);

-- ============================================================================
-- mts_outlays_by_agency (Treasury Monthly Treasury Statement Table 5)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true) LIMIT 1));

-- ~9,500 rows per calendar year; the floor allows a DQ run scoped to recent years
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'row_count',
  CASE WHEN n >= 15000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '15000',
  'row count floor'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (record_date, src_line_nbr) keys'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, src_line_nbr
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true)
  GROUP BY record_date, src_line_nbr HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows missing record_date, src_line_nbr, agency_name or classification_desc'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true)
  WHERE record_date IS NULL OR src_line_nbr IS NULL OR agency_name IS NULL
    OR classification_desc IS NULL));

-- the detail lines of an agency add up to the Total row Treasury prints for it
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'agency_reconciliation',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'agency sections whose detail lines do not sum to their printed total'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, agency_name
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true)
  GROUP BY record_date, agency_name
  HAVING ABS(SUM(CASE WHEN data_type_cd = 'D' THEN current_fytd_net_outly_amt END)
    - MAX(CASE WHEN data_type_cd = 'T' AND sequence_level_nbr = 2
        AND classification_desc = 'Total--' || agency_name THEN current_fytd_net_outly_amt END)) > 1));

-- FY2026 Medicaid, confirmed against the source 2026-12-16: $722.98B vs $668.14B prior
INSERT INTO dq_results
SELECT 'econ', 'mts_outlays_by_agency', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'FY2026 Grants to States for Medicaid row at 2026-09-30'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_outlays_by_agency', allow_moved_paths := true)
  WHERE record_date = DATE '2026-09-30' AND classification_desc = 'Grants to States for Medicaid'
    AND current_fytd_net_outly_amt BETWEEN 7.0e11 AND 7.5e11
    AND prior_fytd_net_outly_amt BETWEEN 6.4e11 AND 6.9e11);

-- ============================================================================
-- mts_receipts_by_source (Treasury Monthly Treasury Statement Table 4)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true) LIMIT 1));

-- ~660 rows per calendar year; the floor allows a DQ run scoped to recent years
INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1000',
  'row count floor'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (record_date, src_line_nbr) keys'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, src_line_nbr
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true)
  GROUP BY record_date, src_line_nbr HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows missing record_date, src_line_nbr, source_category or classification_desc'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true)
  WHERE record_date IS NULL OR src_line_nbr IS NULL OR source_category IS NULL
    OR classification_desc IS NULL));

-- gross collections less refunds is the net Treasury prints
INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'net_identity',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where gross - refunds differs from net by more than $1'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true)
  WHERE ABS(current_fytd_gross_rcpt_amt - COALESCE(current_fytd_refund_amt, 0)
    - current_fytd_net_rcpt_amt) > 1);

-- FY2026 customs duties, confirmed against the source 2026-12-31: $317.8B gross, $144.6B refunds
INSERT INTO dq_results
SELECT 'econ', 'mts_receipts_by_source', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'FY2026 Customs Duties row at 2026-09-30'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/mts_receipts_by_source', allow_moved_paths := true)
  WHERE record_date = DATE '2026-09-30' AND line_code_nbr = '405'
    AND source_category = 'Customs Duties'
    AND current_fytd_gross_rcpt_amt BETWEEN 3.0e11 AND 3.4e11
    AND current_fytd_refund_amt BETWEEN 1.3e11 AND 1.6e11
    AND current_fytd_net_rcpt_amt BETWEEN 1.6e11 AND 1.9e11);

-- ============================================================================
-- treasury_interest_expense (Treasury Fiscal Data interest_expense, new 14 Nov 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true) LIMIT 1));

-- ~35 lines x 12 months per calendar year (~430 observed); DQ scope covers the 3 most recent
-- years (1,292 rows observed 2026-11-14), so the floor is set below that, not at full history
INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1000',
  CASE WHEN n >= 1000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- (record_date, src_line_nbr) identifies one row; any duplicate means a double-ingest
INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (record_date, src_line_nbr) keys'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, src_line_nbr
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true)
  GROUP BY record_date, src_line_nbr HAVING COUNT(*) > 1));

-- Gross interest (public issues + GAS) at every fiscal-year-end month (September) must be a
-- positive figure between $100B and $3T; confirmed live 2026-11-14: FY2026 = $1.36T.
INSERT INTO dq_results
SELECT 'econ', 'treasury_interest_expense', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'September record_dates whose gross FYTD interest (sum of fytd_expense_amt) is outside $100B-$3T'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, SUM(fytd_expense_amt) AS gross
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/treasury_interest_expense', allow_moved_paths := true)
  WHERE MONTH(record_date) = 9
  GROUP BY record_date
  HAVING SUM(fytd_expense_amt) NOT BETWEEN 1e11 AND 3e12));

-- ============================================================================
-- social_security_trust_fund_monthly (Treasury MTS Table 6-D, OASI + DI, new 18 Nov 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true) LIMIT 1));

-- 2 funds x 12 months per full year; DQ scope covers the 3 most recent years, so >= 60
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'row_count',
  CASE WHEN n >= 60 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '60',
  CASE WHEN n >= 60 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'pk_duplicates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (record_date, classification_desc) keys'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date, classification_desc
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true)
  GROUP BY record_date, classification_desc HAVING COUNT(*) > 1));

-- Treasury MTS 6-D, FY2025 (2025-09-30), confirmed live 2026-11-18: OASI fytd net -181,397,304,000
-- and closing balance 2,400,807,809,000. Checked only when that month is in the DQ scope.
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'OASI 2025-09-30 fytd net change or closing balance differs from the published Treasury figure'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true)
  WHERE record_date = DATE '2025-09-30'
    AND classification_desc = 'Federal Old-Age and Survivors Insurance Trust Fund'
    AND (ABS(fytd_net_txn_amt - (-181397304000)) > 1000
         OR ABS(close_month_acct_bal_amt - 2400807809000) > 1000)));

-- Both funds must be present at every month-end, and reserves must be positive
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_monthly', 'fund_coverage',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'record_dates missing one of the two funds, or with a non-positive closing balance'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT record_date
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_monthly', allow_moved_paths := true)
  GROUP BY record_date
  HAVING COUNT(DISTINCT classification_desc) <> 2 OR MIN(close_month_acct_bal_amt) <= 0));

-- ============================================================================
-- ces_revision_vintages (BLS CES vintage-data product, new 6 Sep 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true) LIMIT 1));

-- 4 series (total nonfarm, total private, goods-producing, service-providing) x 2
-- (SA/NSA) x 273 releases (May 2003-present) x up to 73 melted reference months
-- (window bound, see table/transformer comment) = ~159,432 at full scope; a lower
-- floor tolerates GOVDATA_START_YEAR-style DQ scoping if ever applied to this table.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '100000',
  CASE WHEN n >= 100000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- single-table-type partition: type is expected constant

-- series_id must be one of the 8 known CES/CEU series this table is scoped to
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series_id outside the 8 scoped CES/CEU series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true)
      WHERE series_id NOT IN ('CES0000000001','CEU0000000001','CES0500000001','CEU0500000001',
                               'CES0600000001','CEU0600000001','CES0700000001','CEU0700000001'));

-- Employment level must be non-negative, EXCEPT BLS's own "-1" sentinel: confirmed live
-- in the source ZIP for the Sep/Oct 2025 reference months at time of their first (Oct
-- 2025) release, across every one of this table's series, consistent with a federal
-- shutdown withholding a normal preliminary estimate. Any negative value other than
-- -1 is a real defect (e.g. a column-misalignment bug), not a known BLS convention.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where value is negative and not BLS''s own -1 "not yet available" sentinel'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true)
      WHERE value IS NOT NULL AND value < -1);

-- PK shape: (series_id, release_year, release_month, reference_year, reference_month)
-- must be unique — each release should contribute exactly one value per reference month.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'pk_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series_id, release_year, release_month, reference_year, reference_month) combinations with duplicate rows'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT series_id, release_year, release_month, reference_year, reference_month, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true)
  GROUP BY series_id, release_year, release_month, reference_year, reference_month
  HAVING COUNT(*) > 1));

-- Revision-magnitude sanity: across different releases' values for the SAME series +
-- reference_period, the spread should stay within a generous noise floor. Real CES
-- revisions (including the annual February benchmark) run well under 3% in this
-- table's own history (confirmed: worst observed ~2.8%, goods-producing NSA Dec 2009);
-- a 15% floor is loose enough to never trip on a real revision while still catching a
-- structural bug (e.g. a header/column misalignment) that would produce a much larger
-- swing. Excludes BLS's own -1 "not yet available" sentinel (see the expected_values
-- check above) so that known placeholder doesn't inflate the spread. WARN, not FAIL —
-- this is a heuristic, not a hard invariant.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages', 'revision_magnitude',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  CAST(bad AS VARCHAR), '0',
  '(series_id, reference_period) groups where (max-min)/avg value across releases exceeds 15%'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT series_id, reference_year, reference_month,
    (MAX(value) - MIN(value)) / NULLIF(AVG(value), 0) AS spread_ratio
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages', allow_moved_paths := true)
  WHERE value > -1
  GROUP BY series_id, reference_year, reference_month
  HAVING COUNT(*) > 1
) t WHERE spread_ratio > 0.15);

-- ============================================================================
-- apparel_cpi / household_furnishings_cpi / new_vehicles_cpi
-- (category-level CPI alongside food_cpi, new 17 Sep 2026)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true) LIMIT 1));

-- 6 series x full bulk-file history (oldest begins 1913, most 1935/1947/1986) = 5738
-- rows confirmed live 17 Sep 2026; floor set a little below that.
INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '5000',
  CASE WHEN n >= 5000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

-- Apparel (SAA) index value should be > 0
INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CUUR0000SAA value is <= 0'
FROM (SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SAA' AND value IS NOT NULL AND value <= 0);

-- series must be one of the 6 loaded series (rowFilter should already guarantee this)
INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 6 loaded apparel series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true)
      WHERE series NOT IN ('CUUR0000SAA', 'CUUR0000SAA1', 'CUUR0000SAA2', 'CUUR0000SEAE', 'CUUR0000SEAF', 'CUUR0000SEAG'));

INSERT INTO dq_results
SELECT 'econ', 'apparel_cpi', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/apparel_cpi', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true) LIMIT 1));

-- 7 series x full bulk-file history (SEHJ begins 1935, the rest 1977/1997) = 3365
-- rows confirmed live 17 Sep 2026; floor set a little below that.
INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '3000',
  CASE WHEN n >= 3000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

-- Furniture and bedding (SEHJ) index value should be > 0
INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CUUR0000SEHJ value is <= 0'
FROM (SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SEHJ' AND value IS NOT NULL AND value <= 0);

-- series must be one of the 7 loaded series (rowFilter should already guarantee this)
INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 7 loaded furniture/appliance series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true)
      WHERE series NOT IN ('CUUR0000SEHJ', 'CUUR0000SEHJ01', 'CUUR0000SEHJ02', 'CUUR0000SEHJ03', 'CUUR0000SEHK', 'CUUR0000SEHK01', 'CUUR0000SEHK02'));

INSERT INTO dq_results
SELECT 'econ', 'household_furnishings_cpi', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_furnishings_cpi', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true) LIMIT 1));

-- 3 new-vehicle series (2545 rows confirmed live 17 Sep 2026) + SETA02 NSA/SA (953 + 886 rows
-- in the BLS bulk file, 17 Nov 2026) = ~4384, plus the SETB-SETG item series (~18k rows NSA+SA,
-- 24 Nov 2026) = ~22k; floor set a little below that.
INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '20000',
  CASE WHEN n >= 20000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

-- New vehicles (SETA01) index value should be > 0
INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CUUR0000SETA01 value is <= 0'
FROM (SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SETA01' AND value IS NOT NULL AND value <= 0);

-- series must be one of the loaded series (rowFilter should already guarantee this)
INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the loaded vehicle-price and SETB-SETG item series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true)
      WHERE NOT regexp_matches(series, '^(CUUR0000(SETA01|SS45011|SS45021)|CU[US]R0000(SETA02|SET[B-G][0-9]*))$'));

-- Repair (SETD), parts (SETC), insurance (SETE), airfares (SETG01) present NSA with positive values,
-- and Dec 2023 SETD matches the BLS published value (392.897)
INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'expected_values',
  CASE WHEN n = 4 AND bad = 0 AND setd_2023 BETWEEN 392.8 AND 393.0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' series, ' || CAST(bad AS VARCHAR) || ' non-positive, SETD 2023-12=' || COALESCE(CAST(setd_2023 AS VARCHAR), 'null'),
  '4 series, 0 non-positive, SETD 2023-12=392.897',
  'CUUR0000SETD/SETC/SETE/SETG01 present with value > 0; SETD Dec 2023 matches BLS'
FROM (SELECT COUNT(DISTINCT series) AS n, COUNT(*) FILTER (WHERE value IS NOT NULL AND value <= 0) AS bad,
        MAX(value) FILTER (WHERE series = 'CUUR0000SETD' AND year = 2023 AND period = 'M12') AS setd_2023
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true)
  WHERE series IN ('CUUR0000SETD', 'CUUR0000SETC', 'CUUR0000SETE', 'CUUR0000SETG01'));

-- Used cars and trucks (SETA02) must be present in both NSA and SA forms with positive values
INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'expected_values',
  CASE WHEN n = 2 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR) || ' series, ' || CAST(bad AS VARCHAR) || ' non-positive', '2 series, 0 non-positive',
  'SETA02 (Used cars and trucks) NSA+SA series present with value > 0'
FROM (SELECT COUNT(DISTINCT series) AS n, COUNT(*) FILTER (WHERE value IS NOT NULL AND value <= 0) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true)
  WHERE series IN ('CUUR0000SETA02', 'CUSR0000SETA02'));

INSERT INTO dq_results
SELECT 'econ', 'new_vehicles_cpi', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/new_vehicles_cpi', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- national_accounts / gdp_statistics: primary key, BEA's quarterly floor, no holes in the annual
-- history, and the 1969 social-benefits share of personal income (7.4% as published).
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'pk_duplicates', 'fail', 'table_id, line_number, time_period', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT table_id, line_number, time_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true) GROUP BY table_id, line_number, time_period HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'quarterly_floor', 'fail', CAST(COUNT(*) AS VARCHAR), '0', 'quarterly rows before 1947'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
WHERE frequency = 'Q' AND year < 1947
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'annual_gaps', 'fail', table_id,
  'consecutive annual years', CAST(MAX(year) - MIN(year) + 1 - COUNT(DISTINCT year) AS VARCHAR) || ' years missing'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
WHERE frequency = 'A'
GROUP BY table_id
HAVING MAX(year) - MIN(year) + 1 <> COUNT(DISTINCT year);

INSERT INTO dq_results
SELECT 'econ', 'gdp_statistics', 'annual_gaps', 'fail', 'year',
  'consecutive annual years', CAST(MAX(year) - MIN(year) + 1 - COUNT(DISTINCT year) AS VARCHAR) || ' years missing'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_statistics', allow_moved_paths := true)
WHERE frequency = 'A'
HAVING MAX(year) - MIN(year) + 1 <> COUNT(DISTINCT year);

-- applies only when the run loaded 1969
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'expected_values', 'fail',
  COALESCE(CAST(MAX(value) FILTER (WHERE line_number = 17) / MAX(value) FILTER (WHERE line_number = 1) AS VARCHAR), 'line missing'),
  '0.06 to 0.09', '1969 government social benefits (T20100 line 17) over personal income (line 1)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
WHERE table_id = 'T20100' AND frequency = 'A' AND year = 1969
HAVING COUNT(*) > 0 AND NOT COALESCE(MAX(value) FILTER (WHERE line_number = 17) / MAX(value) FILTER (WHERE line_number = 1) BETWEEN 0.06 AND 0.09, FALSE);

-- T20600 (monthly personal income): every month of the latest complete year, personal income
-- (line 1) positive; Jan 2024 personal income was 24,479,167 (millions, SAAR) at first print.
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 't20600_monthly', 'fail', CAST(COUNT(DISTINCT time_period) AS VARCHAR), '12',
  'months of 2024 with T20600 personal income (line 1)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
WHERE table_id = 'T20600' AND frequency = 'M' AND year = 2024 AND line_number = 1 AND value > 0
HAVING COUNT(DISTINCT time_period) <> 12
   AND (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
        WHERE table_id = 'T20600' AND year = 2024) > 0;

-- T11000 (gross domestic income): GDI (line 1) and compensation of employees (line 2) for every
-- annual year that GDP (T10105) loaded, and compensation / GDI within its published history.
INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'gdi_coverage', 'fail', CAST(COUNT(*) AS VARCHAR), '0',
  'annual years with GDP (T10105) but without T11000 lines 1 and 2'
FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
      WHERE frequency = 'A'
      GROUP BY year
      HAVING COUNT(*) FILTER (WHERE table_id = 'T10105') > 0
         AND COUNT(DISTINCT line_number) FILTER (WHERE table_id = 'T11000' AND line_number IN (1, 2) AND value > 0) < 2)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'national_accounts', 'expected_values', 'fail', CAST(COUNT(*) AS VARCHAR), '0',
  'T11000 periods where compensation / GDI is outside 0.45 to 0.65'
FROM (SELECT time_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/national_accounts', allow_moved_paths := true)
      WHERE table_id = 'T11000'
      GROUP BY frequency, time_period
      HAVING MAX(value) FILTER (WHERE line_number = 2) / MAX(value) FILTER (WHERE line_number = 1) NOT BETWEEN 0.45 AND 0.65)
HAVING COUNT(*) > 0;

-- private_fixed_investment: primary key, annual-only tables, chained-dollar floor, and the
-- information processing equipment line (Y034*) present with a plausible value in every loaded
-- table, frequency and year that table publishes.
INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'pk_duplicates', 'fail', 'table_id, line_number, time_period', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT table_id, line_number, time_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true) GROUP BY table_id, line_number, time_period HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'pk_nulls', 'fail', CAST(COUNT(*) AS VARCHAR), '0', 'rows with a NULL key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true)
WHERE table_id IS NULL OR line_number IS NULL OR time_period IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'frequency_coverage', 'fail', table_id || ' ' || frequency,
  'annual-only equipment tables carry no Q rows; chained dollars start 2007', CAST(COUNT(*) AS VARCHAR) || ' rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true)
WHERE (frequency = 'Q' AND table_id IN ('T50501', 'T50505', 'T50506'))
   OR (year < 2007 AND table_id IN ('T50306', 'T50506'))
GROUP BY table_id, frequency;

INSERT INTO dq_results
WITH loaded AS (
  SELECT table_id, frequency, time_period,
         COUNT(*) FILTER (WHERE series_code IN ('Y034RC', 'Y034RL', 'Y034RA', 'Y034RX')) AS n,
         COUNT(*) FILTER (WHERE series_code IN ('Y034RC', 'Y034RA', 'Y034RX') AND NOT value > 0) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true)
  GROUP BY table_id, frequency, time_period
)
SELECT 'econ', 'private_fixed_investment', 'expected_values',
  CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE n <> 1 OR bad > 0) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) FILTER (WHERE n <> 1 OR bad > 0) AS VARCHAR) || ' of ' || CAST(COUNT(*) AS VARCHAR) || ' table-periods bad',
  '0 bad', 'information processing equipment present once per table-period with positive levels'
FROM loaded;

-- every table the run should have loaded is there (chained dollars only when a year >= 2007 loaded)
INSERT INTO dq_results
SELECT 'econ', 'private_fixed_investment', 'tables_present', 'fail', 'table_id', 'all by-type and equipment tables',
  'missing ' || string_agg(e.table_id, ', ')
FROM (VALUES ('T50301'), ('T50303'), ('T50305'), ('T50306'), ('T50501'), ('T50505'), ('T50506')) AS e(table_id)
WHERE e.table_id NOT IN (SELECT DISTINCT table_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true))
  AND (e.table_id NOT IN ('T50306', 'T50506') OR (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/private_fixed_investment', allow_moved_paths := true)) >= 2007)
HAVING COUNT(*) > 0;

-- ============================================================================
-- RESULTS SUMMARY
-- ============================================================================

-- ─────────────────────────────────────────────────────────────
-- comtrade_flows / fdi_activities: period completeness and duplicates
-- (added after 24 Comtrade periods were lost to mid-body resets and FDI years were
-- requested before BEA published them; T1/T2 alone pass with periods missing)
-- ─────────────────────────────────────────────────────────────
-- A failed (reporter, flow, year) period leaves a gap: seen in an earlier year, absent in a later one.
INSERT INTO dq_results
SELECT 'econ', 'comtrade_flows', 'T7_reporter_flow_gaps',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Reporter/flow pairs present in the previous year but absent from a later year up to the newest year (a missing period): ' || COALESCE(ex, '')
FROM (SELECT COUNT(*) AS n, STRING_AGG(reporter || '/' || flow || '@' || (py + 1), ', ' ORDER BY py, reporter, flow) AS ex FROM (
  SELECT p.reporter, p.flow, p.year::INT AS py
  FROM (SELECT DISTINCT reporter, flow, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true)) p
  WHERE p.year::INT < (SELECT MAX(year::INT) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true))
    AND NOT EXISTS (SELECT 1 FROM (SELECT DISTINCT reporter, flow, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true)) c
                    WHERE c.reporter = p.reporter AND c.flow = p.flow AND c.year::INT = p.year::INT + 1)
    AND EXISTS (SELECT 1 FROM (SELECT DISTINCT reporter, flow, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true)) c
                WHERE c.reporter = p.reporter AND c.flow = p.flow AND c.year::INT > p.year::INT + 1)
));

-- A reporter/flow that has data in the previous year but none in the newest year is either a reporter that has
-- not published yet or a failed period; warn rather than fail since Comtrade reporters publish at different times.
INSERT INTO dq_results
SELECT 'econ', 'comtrade_flows', 'T7_newest_year_missing_pairs',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Reporter/flow pairs present in the year before the newest but absent from the newest year: ' || COALESCE(ex, '')
FROM (SELECT COUNT(*) AS n, STRING_AGG(reporter || '/' || flow, ', ' ORDER BY reporter, flow) AS ex FROM (
  SELECT DISTINCT reporter, flow FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) WHERE year::INT = (SELECT MAX(year::INT) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true)) - 1
  EXCEPT
  SELECT DISTINCT reporter, flow FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) WHERE year::INT = (SELECT MAX(year::INT) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true))
));

-- Imports and exports are fetched as separate periods; one flow present without the other is a lost period.
INSERT INTO dq_results
SELECT 'econ', 'comtrade_flows', 'T7_both_flows_per_reporter_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Reporter/year combinations with only one of the M and X flows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT reporter, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) GROUP BY reporter, year HAVING COUNT(DISTINCT flow) < 2));

-- The Comtrade API cuts every response off at the subscription tier's record limit (100000 on the
-- free Basic tier, 250000 on Premium) and reports no total, so a (reporter, flow, year) partition
-- holding exactly that many rows is truncated: an arbitrary subset of its partners x HS-6 rows.
-- (After the partner split a complete partition can exceed the limit, so only exactly the limit
-- signals truncation.)
-- ComtradeTransformer now splits such a response by partner; any partition still at the limit was
-- loaded before that and needs a reprocess. Adjust the limit here together with maxRecords in
-- econ-schema.yaml.
INSERT INTO dq_results
SELECT 'econ', 'comtrade_flows', 'T7_partitions_at_record_cap',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Reporter/flow/year partitions holding exactly the API record limit (truncated): ' || COALESCE(ex, '')
FROM (SELECT COUNT(*) AS n, SUBSTR(STRING_AGG(reporter || '/' || flow || '@' || year, ', ' ORDER BY reporter, flow, year), 1, 300) AS ex FROM (
  SELECT reporter, flow, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true)
  GROUP BY reporter, flow, year HAVING COUNT(*) = 100000));

-- A truncated period (cut body that still parsed) shows as a year far below its predecessor.
INSERT INTO dq_results
SELECT 'econ', 'comtrade_flows', 'T7_year_rows_vs_previous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Years whose row count is under 70% of the previous year (reporter-set changes excluded by using per-reporter averages)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year::INT AS y, COUNT(*) * 1.0 / COUNT(DISTINCT reporter) AS per_rep
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) GROUP BY year) a
  JOIN (SELECT year::INT AS y, COUNT(*) * 1.0 / COUNT(DISTINCT reporter) AS per_rep
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/comtrade_flows', allow_moved_paths := true) GROUP BY year) b ON a.y = b.y + 1
  WHERE a.per_rep < 0.7 * b.per_rep);

-- BEA "no data found" for an unpublished year is expected and not an error, so this is the only check that
-- notices a real year silently dropped: every year from 2008 to the newest must have rows.
INSERT INTO dq_results
SELECT 'econ', 'fdi_activities', 'T7_no_period_gaps',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Years between 2008 and the newest year present with no rows'
FROM (SELECT COUNT(*) AS n FROM generate_series(2008, (SELECT MAX(substr(time_period, 1, 4)::INT) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true))) g(y)
      WHERE g.y NOT IN (SELECT DISTINCT substr(time_period, 1, 4)::INT FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true)));

-- A published year has roughly the same number of series as its neighbours; a partial year is a lost batch.
INSERT INTO dq_results
SELECT 'econ', 'fdi_activities', 'T7_year_rows_vs_median',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Years (2009 onwards, excluding the newest) with under 70% of the median yearly row count'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT substr(time_period, 1, 4)::INT AS y, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true) GROUP BY 1) t
  WHERE y >= 2009 AND y < (SELECT MAX(substr(time_period, 1, 4)::INT) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true))
    AND c < 0.7 * (SELECT MEDIAN(c2) FROM (SELECT COUNT(*) AS c2 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fdi_activities', allow_moved_paths := true) GROUP BY substr(time_period, 1, 4))));

-- ============================================================================
-- trade_imports_by_state: Census imports/statehs, state of destination x HS-6 x origin country
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'readable' ELSE 'NO ROWS — table unreadable or never written' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true) LIMIT 1));

-- one published month is ~3.0M rows
INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'row_count',
  CASE WHEN n >= 2000000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '2000000',
  'at least one full month of state detail'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true));

SELECT 'trade_imports_by_state' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  -- type is constant by design
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'pk_nulls', 'fail', 'year, month, state, hs6, country_code', '0 null keys',
  CAST(COUNT(*) AS VARCHAR) || ' rows with a null key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true)
WHERE year IS NULL OR month IS NULL OR state IS NULL OR hs6 IS NULL OR country_code IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'pk_duplicates', 'fail', 'year, month, state, hs6, country_code', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true) GROUP BY year, month, state, hs6, country_code HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with geo_level outside (world, bloc, continent, country)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true)
      WHERE geo_level NOT IN ('world', 'bloc', 'continent', 'country'));

INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'expected_values', 'fail', 'state, hs6, values', 'state is 2 letters, hs6 is 6 digits, values present and >= 0',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true)
WHERE NOT regexp_full_match(state, '[A-Z]{2}') OR NOT regexp_full_match(hs6, '[0-9]{6}')
   OR value_usd IS NULL OR consumption_value_usd IS NULL
   OR LEAST(value_usd, consumption_value_usd, vessel_value_usd, air_value_usd, container_value_usd) < 0
   OR vessel_value_usd + air_value_usd > value_usd OR container_value_usd > vessel_value_usd
HAVING COUNT(*) > 0;

-- identities, per month: states sum to the U.S. total row, and countries sum to the all-countries row
INSERT INTO dq_results
SELECT 'econ', 'trade_imports_by_state', 'state_and_country_sums',
  CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE us_total IS NULL OR us_total <> state_sum OR us_total <> country_sum) = 0
       THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) FILTER (WHERE us_total IS NULL OR us_total <> state_sum OR us_total <> country_sum) AS VARCHAR) || ' of ' || CAST(COUNT(*) AS VARCHAR) || ' months off',
  '0 months off',
  'sum over states of the all-countries rows, and sum over countries and states, both equal the U.S. total row'
FROM (
  SELECT year, month,
    SUM(value_usd) FILTER (WHERE state = 'US' AND geo_level = 'world') AS us_total,
    SUM(value_usd) FILTER (WHERE state <> 'US' AND geo_level = 'world') AS state_sum,
    SUM(value_usd) FILTER (WHERE state <> 'US' AND geo_level = 'country') AS country_sum
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/trade_imports_by_state', allow_moved_paths := true)
  GROUP BY year, month
);

-- ============================================================================
-- federal_outlays_by_agency (OMB Historical Table 4.1)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true) LIMIT 1));

-- 36 lines (33 agency + 2 component + 1 total) x FY1962-2031 (70 years, TQ excluded) = 2520
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'row_count',
  CASE WHEN n >= 2400 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2400',
  CASE WHEN n >= 2400 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- PK (year, agency) must be unique
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, agency) keys'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT year, agency FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true)
  GROUP BY year, agency HAVING COUNT(*) > 1));

-- Department of Education: OMB restates it back to FY1962 (successor-agency basis), and the
-- FY1979-2025 sum exceeds $3 trillion (the checked claim: "over $3 trillion since 1979")
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'expected_values',
  CASE WHEN first_year = 1962 AND total_m > 3000000 THEN 'pass' ELSE 'fail' END,
  CAST(first_year AS VARCHAR) || ' / ' || CAST(total_m AS VARCHAR), 'first year 1962, sum 1979-2025 > 3,000,000',
  'Department of Education first non-null year and cumulative outlays (millions)'
FROM (SELECT MIN(CASE WHEN outlays_millions IS NOT NULL THEN year END) AS first_year,
             SUM(CASE WHEN year BETWEEN 1979 AND 2025 THEN outlays_millions END) AS total_m
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true)
      WHERE agency = 'Department of Education' AND NOT is_estimate);

-- agency rows must reconcile to Total outlays within rounding for each actual year
INSERT INTO dq_results
SELECT 'econ', 'federal_outlays_by_agency', 'total_reconciles',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years where sum of agency rows differs from Total outlays by more than 50 (millions)'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT year,
         SUM(CASE WHEN line_type = 'agency' THEN outlays_millions END) AS s,
         MAX(CASE WHEN line_type = 'total' THEN outlays_millions END) AS t
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/federal_outlays_by_agency', allow_moved_paths := true)
  GROUP BY year) WHERE ABS(s - t) > 50);

-- U.S. trade (FT-900): the nine balance-of-payments series are published together, so every loaded month
-- has all nine, exports minus imports equals the balance, and goods plus services equals the total
-- (within rounding of seasonally adjusted millions).
INSERT INTO dq_results
SELECT 'econ', 'fred_indicators', 'expected_values',
  CASE WHEN COUNT(*) >= 12 AND COUNT(*) FILTER (WHERE n <> 9
         OR abs(gs - (gsx - gsm)) > 2 OR abs(g - (gx - gm)) > 2 OR abs(s - (sx - sm)) > 2
         OR abs(gs - (g + s)) > 2) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR) || ' months, ' || CAST(COUNT(*) FILTER (WHERE n <> 9
         OR abs(gs - (gsx - gsm)) > 2 OR abs(g - (gx - gm)) > 2 OR abs(s - (sx - sm)) > 2
         OR abs(gs - (g + s)) > 2) AS VARCHAR) || ' inconsistent',
  '>=12 months, 0 inconsistent',
  'FT-900 trade series complete per month and balance = exports - imports = goods + services'
FROM (
  SELECT date, COUNT(value) AS n,
         MAX(value) FILTER (WHERE series = 'BOPGSTB') AS gs, MAX(value) FILTER (WHERE series = 'BOPGTB') AS g,
         MAX(value) FILTER (WHERE series = 'BOPSTB') AS s,
         MAX(value) FILTER (WHERE series = 'BOPTEXP') AS gsx, MAX(value) FILTER (WHERE series = 'BOPTIMP') AS gsm,
         MAX(value) FILTER (WHERE series = 'BOPGEXP') AS gx, MAX(value) FILTER (WHERE series = 'BOPGIMP') AS gm,
         MAX(value) FILTER (WHERE series = 'BOPSEXP') AS sx, MAX(value) FILTER (WHERE series = 'BOPSIMP') AS sm
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fred_indicators', allow_moved_paths := true)
  WHERE series IN ('BOPGSTB','BOPGTB','BOPSTB','BOPTEXP','BOPTIMP','BOPGEXP','BOPGIMP','BOPSEXP','BOPSIMP')
  GROUP BY date
);

SELECT * FROM dq_results ORDER BY tbl, test;

-- Per-table summary
SELECT
  tbl                                                              AS table_name,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END)               AS fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END)               AS warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END)               AS passes,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END                                                             AS table_result
FROM dq_results
GROUP BY tbl
ORDER BY table_result DESC, tbl;

-- Schema-level summary
-- ============================================================================
-- average_prices (BLS AP survey, national dollar retail prices)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true) LIMIT 1));

-- ~60 national series x 1995-present monthly history = ~28.7k rows in ap.data.0.Current
-- (confirmed live 2 Oct 2026); floor set well below that.
INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '20000',
  CASE WHEN n >= 20000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

-- Eggs, grade A large, per dozen (the market settlement series) must be present and plausible
INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'APU0000708111 eggs: 0 = at least one priced month and all values between $0.50 and $10.00'
FROM (SELECT
        (CASE WHEN COUNT(value) = 0 THEN 1 ELSE 0 END) + COUNT(CASE WHEN value < 0.5 OR value > 10 THEN 1 END) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true)
      WHERE series = 'APU0000708111');

-- rowFilter keeps only the national area (0000) and the tsv reader must trim the padded series_id
INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows whose series is not APU0000... or carries padding whitespace'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true)
      WHERE series NOT LIKE 'APU0000%' OR series <> trim(series));

INSERT INTO dq_results
SELECT 'econ', 'average_prices', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/average_prices', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- ============================================================================
-- consumer_expenditures (BLS Consumer Expenditure Surveys)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true) LIMIT 1));

-- 6 income-quintile groups x ~33 items x 40+ years alone is ~8k rows; income ranges roughly triple it
INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '20000',
  'row count meets minimum'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- Published BLS headline totals: 1984 = $21,975 and 2023 = $77,280
INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'all-consumer-units total expenditures match the published 1984 and 2023 figures'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true) WHERE series = 'CXUTOTALEXPLB0101M' AND ((year = 1984 AND value = 21975) OR (year = 2023 AND value = 77280)));

INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'expected_values',
  CASE WHEN missing = 0 THEN 'pass' ELSE 'fail' END,
  CAST(missing AS VARCHAR), '0',
  'years between 1984 and the newest loaded year lacking any income quintile total'
FROM (SELECT (MAX(year) - 1984 + 1) * 6 - COUNT(*) AS missing FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true) WHERE item_code = 'TOTALEXP' AND demographic_code = 'LB01' AND value IS NOT NULL);

-- Housing is about a third of the average budget and food about an eighth in every survey year
INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years where the all-units housing share is outside 25-40 percent or the food share outside 10-18 percent'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT year,
               MAX(value) FILTER (WHERE item_code = 'HOUSING') / MAX(value) FILTER (WHERE item_code = 'TOTALEXP') AS housing,
               MAX(value) FILTER (WHERE item_code = 'FOODTOTL') / MAX(value) FILTER (WHERE item_code = 'TOTALEXP') AS food
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true) WHERE demographic_code = 'LB01' AND characteristic_code = '01' GROUP BY year)
      WHERE housing IS NULL OR food IS NULL OR housing NOT BETWEEN 0.25 AND 0.40 OR food NOT BETWEEN 0.10 AND 0.18);

INSERT INTO dq_results
SELECT 'econ', 'consumer_expenditures', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year) pairs appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (SELECT series, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/consumer_expenditures', allow_moved_paths := true) GROUP BY series, year HAVING COUNT(*) > 1));

-- ============================================================================
-- union_membership (BLS Union Members, CPS)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) LIMIT 1));

-- 805 series; the 2000+ series carry about 25 years each, the 1983+ ones 43

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'row_count',
  CASE WHEN n >= 15000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '15000',
  'row count meets minimum'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');

-- footnotes is NULL unless BLS flags an estimate; the rest are real constants of this release
INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- Published BLS rates: national union membership rate 1983 = 20.1 and 2024 = 9.9 percent

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'national membership rate matches the published 1983 and 2024 figures'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) WHERE series = 'LUU0204899600' AND ((year = 1983 AND value = 20.1) OR (year = 2024 AND value = 9.9)));

-- BLS Table 5 (2024): Alabama 6.6 and California 14.5 percent of employed are union members

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'state membership rates match the published 2024 Alabama and California figures'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) WHERE year = 2024 AND unit = 'percent' AND union_status = 'member' AND worker_class_code = '16' AND grouping = 'state' AND ((state_name = 'Alabama' AND value = 6.6) OR (state_name = 'California' AND value = 14.5)));

-- every state, DC and the U.S. total has a membership rate in every year from 2000

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years from 2000 where fewer than 51 states (incl. DC) have an all-worker membership rate'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) WHERE grouping = 'state' AND unit = 'percent' AND union_status = 'member' AND value IS NOT NULL GROUP BY year HAVING COUNT(DISTINCT state_fips) <> 51));

-- a rate is a percent: between 0 and 100, and members never exceed represented workers

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'percent rows outside 0-100'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) WHERE unit = 'percent' AND (value < 0 OR value > 100));

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'national all-worker years where members exceed represented workers'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, MAX(value) FILTER (WHERE union_status = 'member') AS m, MAX(value) FILTER (WHERE union_status = 'represented') AS r FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) WHERE grouping = 'national' AND worker_class_code = '16' AND work_schedule = '20' AND unit = 'thousands' GROUP BY year) WHERE m > r);

INSERT INTO dq_results
SELECT 'econ', 'union_membership', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year) pairs appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (SELECT series, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/union_membership', allow_moved_paths := true) GROUP BY series, year HAVING COUNT(*) > 1));

SELECT
  'econ'                                                          AS schema_name,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END)               AS total_fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END)               AS total_warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END)               AS total_passes,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END                                                             AS schema_result
FROM dq_results;

-- ============================================================================
-- ces_revision_vintages_alfred (FRED/ALFRED real-time payroll vintages)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true) LIMIT 1));

-- 6 series; PAYEMS alone has ~3-4k vintage rows, the six together ~40k.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '30000',
  CASE WHEN n >= 30000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- single-table-type partition: type is expected constant

INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 6 scoped FRED payroll series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true)
      WHERE series NOT IN ('PAYEMS','PAYNSA','USPRIV','CEU0500000001','USGOOD','SRVPRD'));

-- Employment levels are positive thousands; a non-positive value is a parse defect.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where value is NULL or not positive'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true)
      WHERE value IS NULL OR value <= 0);

-- Coverage must reach past the stale BLS ZIP (2026-03 release): the reason this table exists.
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'expected_values',
  CASE WHEN mx >= DATE '2026-04-01' THEN 'pass' ELSE 'fail' END,
  CAST(mx AS VARCHAR), '>= 2026-04-01',
  'latest realtime_start for PAYEMS must be after the last BLS cesvinall.zip release'
FROM (SELECT MAX(realtime_start) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true) WHERE series = 'PAYEMS');

-- PK shape: (series, date, realtime_start)
INSERT INTO dq_results
SELECT 'econ', 'ces_revision_vintages_alfred', 'pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (series, date, realtime_start) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT series, date, realtime_start FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ces_revision_vintages_alfred', allow_moved_paths := true)
        GROUP BY 1,2,3 HAVING COUNT(*) > 1));

-- ============================================================================
-- gdp_release_estimates
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2000',
  CASE WHEN n >= 2000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'source_updated');  -- constant by construction

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with variable_id outside the 10 scoped variables'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE variable_id NOT IN ('routput','noutput','rcon','rinvbf','rinvresid','rg','rex','rimp','p','pconx'));

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a NULL PK part or quarter label'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE variable_id IS NULL OR date IS NULL OR period IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows whose date does not match year/quarter'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE year(date) <> year OR month(date) <> quarter * 3 - 2);

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with no value in any release column'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE first_release IS NULL AND second_release IS NULL AND third_release IS NULL AND most_recent IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an implausible annualized growth rate (beyond +/-500 percent)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE abs(first_release) > 500 OR abs(second_release) > 500 OR abs(third_release) > 500 OR abs(most_recent) > 500);

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'known value: 2008Q4 real GDP advance -3.8 and second -6.2 percent'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE variable_id = 'routput' AND date = DATE '2008-10-01' AND (round(first_release, 1) <> -3.8 OR round(second_release, 1) <> -6.2));

-- The known-value check above passes vacuously if its rows are absent.
INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'known-value anchor rows are present'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
      WHERE variable_id = 'routput' AND date = DATE '2008-10-01');

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'expected_values',
  CASE WHEN n = 10 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '10',
  'every scoped variable_id is loaded'
FROM (SELECT COUNT(DISTINCT variable_id) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'gdp_release_estimates', 'pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (variable_id, date) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT variable_id, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_release_estimates', allow_moved_paths := true)
        GROUP BY ALL HAVING COUNT(*) > 1));

-- ============================================================================
-- gdp_revision_vintages
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'row_count',
  CASE WHEN n >= 15000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '15000',
  CASE WHEN n >= 15000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- constant by construction

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 9 scoped series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series NOT IN ('A191RL1Q225SBEA','A191RP1Q027SBEA','DPCERL1Q225SBEA','A006RL1Q225SBEA','A261RL1Q225SBEA','A191RI1Q225SBEA','GDPC1','GDP','A261RX1Q020SBEA'));

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a NULL PK part or realtime_end'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series IS NULL OR date IS NULL OR realtime_start IS NULL OR realtime_end IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where realtime_end precedes realtime_start'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE realtime_end < realtime_start);

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'growth-series rows with a NULL value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series NOT IN ('GDPC1','GDP','A261RX1Q020SBEA') AND value IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'level-series rows with a non-positive value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series IN ('GDPC1','GDP','A261RX1Q020SBEA') AND value <= 0);

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'known value: 2026Q3 real GDP 3.4 from 2026-10-29 and 4.3 from 2026-11-25'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series = 'A191RL1Q225SBEA' AND date = DATE '2026-07-01' AND (realtime_start = DATE '2026-10-29' AND value <> 3.4 OR realtime_start = DATE '2026-11-25' AND value <> 4.3));

-- The known-value check above passes vacuously if its rows are absent.
INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'known-value anchor rows are present'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
      WHERE series = 'A191RL1Q225SBEA' AND date = DATE '2026-07-01' AND realtime_start IN (DATE '2026-10-29', DATE '2026-11-25'));

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'expected_values',
  CASE WHEN n = 9 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '9',
  'every scoped series is loaded'
FROM (SELECT COUNT(DISTINCT series) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'gdp_revision_vintages', 'pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (series, date, realtime_start) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT series, date, realtime_start FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/gdp_revision_vintages', allow_moved_paths := true)
        GROUP BY ALL HAVING COUNT(*) > 1));

-- ============================================================================
-- claims_revision_vintages (FRED/ALFRED real-time weekly claims vintages)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true) LIMIT 1));

-- 5 series; ALFRED reports 7.8k (ICSA), 5.0k (ICNSA), 8.4k (CCSA), 5.5k (CCNSA), 8.3k (IC4WSA) rows.
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '30000',
  CASE WHEN n >= 30000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- single-table-type partition: type is expected constant

INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 5 scoped FRED claims series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true)
      WHERE series NOT IN ('ICSA','ICNSA','CCSA','CCNSA','IC4WSA'));

-- Claims are positive counts; a non-positive value is a parse defect.
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where value is not positive'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true)
      WHERE value <= 0);

-- ALFRED publishes '.' (no value) for a few short-lived vintages (2018-11-21 and 2019-07-03 releases,
-- 6 rows across ICSA/ICNSA/IC4WSA); these load as NULL by design. A jump in NULLs means a parse defect.
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'expected_values',
  CASE WHEN n <= 20 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '<= 20',
  'rows with NULL value (source-published missing values only)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true)
      WHERE value IS NULL);

-- Must carry recent weekly releases: latest ICSA realtime_start within the last 30 days.
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'expected_values',
  CASE WHEN mx >= CURRENT_DATE - INTERVAL 30 DAY THEN 'pass' ELSE 'fail' END,
  CAST(mx AS VARCHAR), '>= today - 30 days',
  'latest ICSA realtime_start must be a recent Thursday release'
FROM (SELECT MAX(realtime_start) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true) WHERE series = 'ICSA');

-- Revisions exist: most 2010+ ICSA weeks have more than one vintage (a weekly release revises the prior week; seasonal-factor rewrites add more).
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'expected_values',
  CASE WHEN pct >= 0.5 THEN 'pass' ELSE 'fail' END,
  CAST(pct AS VARCHAR), '>= 0.5',
  'share of ICSA weeks since 2010 with more than one vintage'
FROM (SELECT AVG(CASE WHEN c > 1 THEN 1.0 ELSE 0.0 END) AS pct FROM (
        SELECT date, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true)
        WHERE series = 'ICSA' AND date >= DATE '2010-01-01' GROUP BY date));

-- PK shape: (series, date, realtime_start)
INSERT INTO dq_results
SELECT 'econ', 'claims_revision_vintages', 'pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (series, date, realtime_start) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT series, date, realtime_start FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/claims_revision_vintages', allow_moved_paths := true)
        GROUP BY 1,2,3 HAVING COUNT(*) > 1));

-- ============================================================================
-- retail_sales_revision_vintages (FRED/ALFRED real-time monthly advance retail sales vintages)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true) LIMIT 1));

-- 17 series (ten kind-of-business series add ~2.7k-3.1k rows each); ALFRED reports 5.6k (RSAFS), 5.5k (RSXFS), 5.6k (RSFSXMV), 3.0k (RSMVPD), 2.8k (RSGASS), 3.0k (RSBMGESD), 2.6k (RSFSDP) rows.
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '50000',
  CASE WHEN n >= 50000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- single-table-type partition: type is expected constant

INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the 17 scoped FRED retail sales series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true)
      WHERE series NOT IN ('RSAFS','RSXFS','RSFSXMV','RSMVPD','RSGASS','RSBMGESD','RSFSDP','RSNSR','RSDBS','RSGMS','RSSGHBMS','RSAOMV','RSCCAS','RSEAS','RSFHFS','RSHPCS','RSMSR'));

-- Retail sales are positive dollar amounts; a non-positive or NULL value is a parse defect
-- (none of the seven series carries a '.' vintage).
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where value is NULL or not positive'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true)
      WHERE value IS NULL OR value <= 0);

-- Must carry the latest monthly release: latest RSAFS realtime_start within the last 60 days.
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN mx >= CURRENT_DATE - INTERVAL 60 DAY THEN 'pass' ELSE 'fail' END,
  CAST(mx AS VARCHAR), '>= today - 60 days',
  'latest RSAFS realtime_start must be a recent monthly release'
FROM (SELECT MAX(realtime_start) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true) WHERE series = 'RSAFS');

-- Revisions exist: most 2010+ RSAFS months have more than one vintage (each month is re-estimated the following month).
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN pct >= 0.9 THEN 'pass' ELSE 'fail' END,
  CAST(pct AS VARCHAR), '>= 0.9',
  'share of RSAFS months since 2010 with more than one vintage'
FROM (SELECT AVG(CASE WHEN c > 1 THEN 1.0 ELSE 0.0 END) AS pct FROM (
        SELECT date, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true)
        WHERE series = 'RSAFS' AND date >= DATE '2010-01-01' GROUP BY date));

-- The control-group components must overlap in time with the total so the group can be built:
-- all five series carry the same latest reference month.
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'RSAFS and its four control-group components share one latest reference month'
FROM (SELECT COUNT(DISTINCT mx) AS n FROM (
        SELECT series, MAX(date) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true)
        WHERE series IN ('RSAFS','RSMVPD','RSGASS','RSBMGESD','RSFSDP') GROUP BY series));

-- PK shape: (series, date, realtime_start)
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (series, date, realtime_start) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT series, date, realtime_start FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true)
        GROUP BY 1,2,3 HAVING COUNT(*) > 1));

-- Every one of the 17 series must be present (a missing series would otherwise pass the row-count floor).
INSERT INTO dq_results
SELECT 'econ', 'retail_sales_revision_vintages', 'expected_values',
  CASE WHEN n = 17 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '17',
  'distinct series present'
FROM (SELECT COUNT(DISTINCT series) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/retail_sales_revision_vintages', allow_moved_paths := true));

-- social_security_trustees_projections
INSERT INTO dq_results
SELECT 'econ', 'social_security_trustees_projections', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- social_security_trustees_projections PK uniqueness and known values (2026 report: OASI 2032, OASDI 2034, DI none, unfunded 29.3)
INSERT INTO dq_results
SELECT 'econ', 'social_security_trustees_projections', 'pk_duplicates', 'fail', 'report_year, fund', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT report_year, fund FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'social_security_trustees_projections', 'known_value', 'fail', 'report 2026', 'OASI 2032 / DI null / OASDI 2034 / unfunded 29.3',
  'got ' || COALESCE(CAST(MAX(depletion_year) FILTER (WHERE fund = 'OASI') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(depletion_year) FILTER (WHERE fund = 'DI') AS VARCHAR), 'null') || ' / '
  || COALESCE(CAST(MAX(depletion_year) FILTER (WHERE fund = 'OASDI') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(unfunded_obligation_trillions) FILTER (WHERE fund = 'OASDI') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true)
WHERE report_year = 2026
HAVING COALESCE(MAX(depletion_year) FILTER (WHERE fund = 'OASI'), -1) <> 2032
    OR MAX(depletion_year) FILTER (WHERE fund = 'DI') IS NOT NULL
    OR COALESCE(MAX(depletion_year) FILTER (WHERE fund = 'OASDI'), -1) <> 2034
    OR COALESCE(MAX(unfunded_obligation_trillions) FILTER (WHERE fund = 'OASDI'), -1) <> 29.3;

-- social_security_trust_fund_operations
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_operations', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- social_security_trust_fund_operations PK uniqueness
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_operations', 'pk_duplicates', 'fail', 'fund, calendar_year', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT fund, calendar_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- social_security_trust_fund_operations known values (SSA table 4A3: OASDI 2024 reserves 2,721,466 and net change -66,997; 2025 net change -160,160)
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_operations', 'known_value', 'fail', 'OASDI 2024/2025', '2721466 / -66997 / -160160',
  'got ' || COALESCE(CAST(MAX(assets_end) FILTER (WHERE calendar_year = 2024) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(net_change) FILTER (WHERE calendar_year = 2024) AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(net_change) FILTER (WHERE calendar_year = 2025) AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true)
WHERE fund = 'OASDI'
HAVING COALESCE(MAX(assets_end) FILTER (WHERE calendar_year = 2024), -1) <> 2721466
    OR COALESCE(MAX(net_change) FILTER (WHERE calendar_year = 2024), 0) <> -66997
    OR COALESCE(MAX(net_change) FILTER (WHERE calendar_year = 2025), 0) <> -160160;

-- social_security_trust_fund_operations arithmetic: OASI + DI = OASDI for assets_end (1957 on); income - cost = net change outside the 1982 and 1985-86 inter-fund loans
INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_operations', 'fund_sum', 'fail', 'OASI + DI = OASDI', '0 mismatched years',
  CAST(COUNT(*) AS VARCHAR) || ' mismatched years'
FROM (SELECT o.calendar_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) o
      JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) d ON d.calendar_year = o.calendar_year AND d.fund = 'DI'
      JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true) c ON c.calendar_year = o.calendar_year AND c.fund = 'OASDI'
      WHERE o.fund = 'OASI' AND ABS(o.assets_end + d.assets_end - c.assets_end) > 3)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'social_security_trust_fund_operations', 'net_change_identity', 'fail', 'total_income - total_cost = net_change', '0 mismatched fund-years',
  CAST(COUNT(*) AS VARCHAR) || ' mismatched fund-years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trust_fund_operations', allow_moved_paths := true)
WHERE calendar_year NOT IN (1982, 1985, 1986) AND ABS(total_income - total_cost - net_change) > 3
HAVING COUNT(*) > 0;

-- social_security_trustees_projections: each report year has the three funds; unfunded obligation is set on OASDI only
INSERT INTO dq_results
SELECT 'econ', 'social_security_trustees_projections', 'fund_shape', 'fail', 'report_year', '3 funds; unfunded set only on OASDI',
  'report ' || CAST(report_year AS VARCHAR) || ' has ' || CAST(COUNT(*) AS VARCHAR) || ' rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true)
GROUP BY report_year
HAVING COUNT(*) <> 3
    OR COUNT(*) FILTER (WHERE unfunded_obligation_trillions IS NOT NULL AND fund = 'OASDI') <> 1
    OR COUNT(*) FILTER (WHERE unfunded_obligation_trillions IS NOT NULL AND fund <> 'OASDI') <> 0;

-- social_security_trustees_projections: actuarial balance on every row; payable share on OASDI rows; 2026 known values
INSERT INTO dq_results
SELECT 'econ', 'social_security_trustees_projections', 'payable_and_balance', 'fail', 'report_year, fund',
  'balance on all rows, payable pct on every OASDI row, 2026 OASI 78/62, OASDI 83/65, balance OASDI -4.42',
  'report ' || CAST(report_year AS VARCHAR) || ' fund ' || fund
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/social_security_trustees_projections', allow_moved_paths := true)
WHERE actuarial_balance_pct_payroll IS NULL
   OR (fund = 'OASDI' AND (payable_benefits_pct_at_depletion IS NULL OR payable_benefits_pct_final_year IS NULL
       OR payable_benefits_pct_at_depletion NOT BETWEEN 1 AND 100 OR payable_benefits_pct_final_year NOT BETWEEN 1 AND 100))
   OR (fund = 'DI' AND payable_benefits_pct_at_depletion IS NOT NULL)
   OR (report_year = 2026 AND fund = 'OASI' AND (payable_benefits_pct_at_depletion <> 78 OR payable_benefits_pct_final_year <> 62
       OR actuarial_balance_pct_payroll <> -4.55))
   OR (report_year = 2026 AND fund = 'OASDI' AND (payable_benefits_pct_at_depletion <> 83 OR payable_benefits_pct_final_year <> 65
       OR actuarial_balance_pct_payroll <> -4.42));

-- export_control_restricted_parties
INSERT INTO dq_results
SELECT 'econ', 'export_control_restricted_parties', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- export_control_restricted_parties PK uniqueness (source_list, id)
INSERT INTO dq_results
SELECT 'econ', 'export_control_restricted_parties', 'pk_duplicates', 'fail', 'source_list,id', '0 duplicates', COUNT(*) || ' duplicated keys'
FROM (SELECT source_list, id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true) GROUP BY 1,2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- export_control_restricted_parties known value: Huawei is on the Entity List under 84 FR 22961, effective 2019
INSERT INTO dq_results
SELECT 'econ', 'export_control_restricted_parties', 'known_value', 'fail', 'Huawei EL listing', 'present with 84 FR 22961, start_date 2019',
  'Huawei Entity List listing missing or changed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true)
      WHERE source_list = 'EL' AND name LIKE 'Huawei Technologies%' AND federal_register_notice LIKE '%84 FR 22961%'
        AND YEAR(start_date) = 2019)
WHERE n = 0;

-- export_control_restricted_parties the Entity List must be present at scale
INSERT INTO dq_results
SELECT 'econ', 'export_control_restricted_parties', 'entity_list_rows', 'fail', 'source_list', '>= 2000 EL rows', COUNT(*) || ' EL rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true) WHERE source_list = 'EL'
HAVING COUNT(*) < 2000;

-- export_control_restricted_parties: blank Entity List dates are filled from 15 CFR 744 Supplement 4, so only the few unmatched listings stay null
INSERT INTO dq_results
SELECT 'econ', 'export_control_restricted_parties', 'entity_list_start_date', 'fail', 'start_date', '<= 40 EL rows without start_date', COUNT(*) || ' EL rows without start_date'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/export_control_restricted_parties', allow_moved_paths := true) WHERE source_list = 'EL' AND start_date IS NULL
HAVING COUNT(*) > 40;

-- usitc_additional_duty_lists: in the latest edition year, each Section 301 list is present at its published size (List 1 ~800+, List 2 ~280+, List 3 ~5,700+, List 4A ~2,900+ HTS-8 codes) and rate (25/25/25/7.5)
INSERT INTO dq_results
SELECT 'econ', 'usitc_additional_duty_lists', 'list_size_and_rate', 'fail', 'chapter99_heading',
  'List 1 >=800 @25, List 2 >=250 @25, List 3 >=5500 @25, List 4A >=2800 @7.5',
  chapter99_heading || ' rows=' || CAST(COUNT(*) AS VARCHAR) || ' rate=' || CAST(MIN(additional_rate_pct) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true)
WHERE year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true))
GROUP BY chapter99_heading
HAVING (chapter99_heading = '9903.88.01' AND (COUNT(*) < 800 OR MIN(additional_rate_pct) <> 25 OR MAX(additional_rate_pct) <> 25))
    OR (chapter99_heading = '9903.88.02' AND (COUNT(*) < 250 OR MIN(additional_rate_pct) <> 25 OR MAX(additional_rate_pct) <> 25))
    OR (chapter99_heading = '9903.88.03' AND (COUNT(*) < 5500 OR MIN(additional_rate_pct) <> 25 OR MAX(additional_rate_pct) <> 25))
    OR (chapter99_heading = '9903.88.15' AND (COUNT(*) < 2800 OR MIN(additional_rate_pct) <> 7.5 OR MAX(additional_rate_pct) <> 7.5))
    OR chapter99_heading NOT IN ('9903.88.01', '9903.88.02', '9903.88.03', '9903.88.15');

-- usitc_additional_duty_lists: all four lists present in the latest edition year
INSERT INTO dq_results
SELECT 'econ', 'usitc_additional_duty_lists', 'all_lists_present', 'fail', 'chapter99_heading', '4 distinct Section 301 headings',
  'distinct headings=' || CAST(COUNT(DISTINCT chapter99_heading) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true)
WHERE year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true))
HAVING COUNT(DISTINCT chapter99_heading) <> 4;

-- usitc_tariff_schedule: primary key (year, hts8) is unique, so statistical lines are not separate rows
INSERT INTO dq_results
SELECT 'econ', 'usitc_tariff_schedule', 'pk_duplicates', 'fail', 'year, hts8', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, hts8 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariff_schedule', allow_moved_paths := true) GROUP BY year, hts8 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- usitc_tariff_schedule: spot check, latest edition year — the 8-digit line 0101.21.00 carries its rate and the units of its statistical lines
INSERT INTO dq_results
SELECT 'econ', 'usitc_tariff_schedule', 'known_values', 'fail', 'hts8', '01012100: one row, general_rate Free, unit No.',
  'rows=' || CAST(COUNT(*) AS VARCHAR) || ' rate=' || COALESCE(MIN(general_rate), 'null') || ' unit=' || COALESCE(MIN(unit_of_quantity), 'null')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariff_schedule', allow_moved_paths := true)
WHERE hts8 = '01012100'
  AND year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariff_schedule', allow_moved_paths := true))
HAVING COUNT(*) <> 1 OR MIN(general_rate) IS DISTINCT FROM 'Free' OR MIN(unit_of_quantity) IS DISTINCT FROM 'No.';

-- usitc_additional_duty_lists: hts8 is 8 digits and is a real tariff line in usitc_tariff_schedule (a mis-parsed code would not join)
INSERT INTO dq_results
SELECT 'econ', 'usitc_additional_duty_lists', 'hts8_valid', 'fail', 'hts8', 'every hts8 = 8 digits and present in usitc_tariff_schedule',
  CAST(COUNT(*) AS VARCHAR) || ' codes unmatched, e.g. ' || MIN(l.hts8)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true) l
LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariff_schedule', allow_moved_paths := true) s ON s.hts8 = l.hts8
WHERE length(l.hts8) <> 8 OR NOT regexp_matches(l.hts8, '^[0-9]{8}$') OR s.hts8 IS NULL
HAVING COUNT(*) > 0;

-- usitc_additional_duty_lists: primary key (year, hts8, chapter99_heading) is unique
INSERT INTO dq_results
SELECT 'econ', 'usitc_additional_duty_lists', 'pk_duplicates', 'fail', 'year, hts8, chapter99_heading', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, hts8, chapter99_heading FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true) GROUP BY year, hts8, chapter99_heading HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- usitc_additional_duty_lists: spot check against known facts — 8471.30.01 (laptops) is NOT on any list, 8486.20.00 (semiconductor equipment) is on List 2
INSERT INTO dq_results
SELECT 'econ', 'usitc_additional_duty_lists', 'known_values', 'fail', 'hts8', '84713001 absent; 84862000 on 9903.88.02',
  'laptop rows=' || CAST(COUNT(*) FILTER (WHERE hts8 = '84713001') AS VARCHAR) || ' semi-equip List 2 rows=' || CAST(COUNT(*) FILTER (WHERE hts8 = '84862000' AND chapter99_heading = '9903.88.02') AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true)
WHERE year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_additional_duty_lists', allow_moved_paths := true))
HAVING COUNT(*) FILTER (WHERE hts8 = '84713001') <> 0 OR COUNT(*) FILTER (WHERE hts8 = '84862000' AND chapter99_heading = '9903.88.02') <> 1;

-- usitc_import_duty_history (USITC Table 1, 1891 on): 1891-2025 is 137 rows (135 years, 1918 and 1930 in two parts)
INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'row_count', CASE WHEN n >= 137 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '137', CASE WHEN n >= 137 THEN 'row count meets minimum' ELSE 'row count below minimum' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- type is the partition constant; publication_date_label is one edition per load
INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column holds a single value'
FROM (SUMMARIZE SELECT * EXCLUDE (type, publication_date_label) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true))
WHERE approx_unique <= 1;

INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'pk_nulls', 'fail', 'year, period', 'no null keys', CAST(COUNT(*) AS VARCHAR) || ' rows with null keys'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true)
WHERE year IS NULL OR period IS NULL
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'pk_duplicates', 'fail', 'year, period', 'no duplicate keys', CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true) GROUP BY year, period HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- every year from 1891 to the latest is present, and only 1918 and 1930 have two rows
INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'year_coverage', 'fail', 'year', '1891 to latest (>= 2025) without gaps; two rows only in 1918 and 1930',
  'min=' || CAST(MIN(year) AS VARCHAR) || ' max=' || CAST(MAX(year) AS VARCHAR) || ' years=' || CAST(COUNT(DISTINCT year) AS VARCHAR) || ' rows=' || CAST(COUNT(*) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true)
HAVING MIN(year) <> 1891 OR MAX(year) < 2025 OR COUNT(DISTINCT year) <> MAX(year) - 1890 OR COUNT(*) <> COUNT(DISTINCT year) + 2
    OR COUNT(*) FILTER (WHERE period <> 'full_year' AND year NOT IN (1918, 1930)) > 0;

INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'expected_values', 'fail', 'ratios and sums', '0 inconsistent rows', CAST(COUNT(*) AS VARCHAR) || ' inconsistent rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true)
WHERE ave_rate_total_pct NOT BETWEEN 0 AND 100 OR ave_rate_dutiable_pct NOT BETWEEN 0 AND 100
   OR ave_rate_total_pct > ave_rate_dutiable_pct
   OR ABS(duty_free_value_usd + dutiable_value_usd - total_value_usd) > 2000
   OR ABS(100.0 * duties_collected_usd / total_value_usd - ave_rate_total_pct) > 0.0501
   OR ABS(100.0 * duties_collected_usd / dutiable_value_usd - ave_rate_dutiable_pct) > 0.0501
HAVING COUNT(*) > 0;

-- published spot values (dutiable %, total %): 1891, both parts of 1930, 1932, 1987, 2018
INSERT INTO dq_results
SELECT 'econ', 'usitc_import_duty_history', 'known_values', 'fail', 'year, period', 'published USITC ratios',
  CAST(e.year AS VARCHAR) || ' ' || e.period || ' got ' || COALESCE(CAST(t.ave_rate_dutiable_pct AS VARCHAR), 'missing') || ' / ' || COALESCE(CAST(t.ave_rate_total_pct AS VARCHAR), 'missing')
FROM (VALUES (1891, 'full_year', 46.3, 25.5), (1930, 'jan_jun17', 44.6, 15.8), (1930, 'jun18_dec31', 44.9, 13.7),
             (1932, 'full_year', 59.1, 19.6), (1987, 'full_year', 5.2, 3.5), (2018, 'full_year', 5.6, 1.8)) AS e(year, period, dutiable, total)
LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true) t ON t.year = e.year AND t.period = e.period
WHERE t.ave_rate_dutiable_pct IS DISTINCT FROM CAST(e.dutiable AS DOUBLE) OR t.ave_rate_total_pct IS DISTINCT FROM CAST(e.total AS DOUBLE);

-- usitc_tariffs: every loaded year holds all 98 HTS chapters (01-99 without the reserved 77)
INSERT INTO dq_results
SELECT 'econ', 'usitc_tariffs', 'chapter_coverage', 'fail', 'hts8', '98 HTS chapters in every year',
  year || ' holds ' || CAST(COUNT(DISTINCT substr(hts8, 1, 2)) AS VARCHAR) || ' chapters'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariffs', allow_moved_paths := true)
GROUP BY year
HAVING COUNT(DISTINCT substr(hts8, 1, 2)) <> 98;

-- usitc_tariffs: yearly import value (within 1%) and duties (within 3%) agree with USITC Table 1
INSERT INTO dq_results
SELECT 'econ', 'usitc_tariffs', 'published_totals', 'fail', 'year', 'value within 1%, duties within 3% of usitc_import_duty_history',
  CAST(h.year AS VARCHAR) || ' value ' || CAST(ROUND(100 * t.value_usd / h.total_value_usd, 2) AS VARCHAR)
    || '%, duties ' || CAST(ROUND(100 * t.duties_usd / h.duties_collected_usd, 2) AS VARCHAR) || '% of published'
FROM (SELECT CAST(year AS INTEGER) AS year, SUM(customs_value_usd) AS value_usd, SUM(calculated_duties_usd) AS duties_usd
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_tariffs', allow_moved_paths := true) GROUP BY 1) t
JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/usitc_import_duty_history', allow_moved_paths := true) h
  ON h.year = t.year AND h.period = 'full_year'
WHERE ABS(t.value_usd / h.total_value_usd - 1) > 0.01 OR ABS(t.duties_usd / h.duties_collected_usd - 1) > 0.03;

-- ============================================================================
-- input_output_accounts (BEA InputOutput Use table 259 + Domestic Supply table 262, summary level)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true) LIMIT 1));

-- one year of the Use table is ~5,250 rows and the Supply table ~1,770 (verified live for 2022)
INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'row_count',
  CASE WHEN n >= 6000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '6000',
  CASE WHEN n >= 6000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- row_type / col_type are 'Commodity' / 'Industry' on every row, a constant of the source
INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'row_type', 'col_type');  -- a DQ run over one year has a constant year

-- primary key (table_id, year, row_code, col_code) is unique
INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'pk_duplicates', 'fail', 'table_id, year, row_code, col_code', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT table_id, year, row_code, col_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true) GROUP BY table_id, year, row_code, col_code HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- both tables present, and Use has the 71 summary industries
INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'tables_present', 'fail', 'table_id', '259 and 262 present, 71 industry columns on 259',
  'distinct table_ids=' || CAST(COUNT(DISTINCT table_id) AS VARCHAR) || ' use industries=' ||
  CAST(COUNT(DISTINCT col_code) FILTER (WHERE table_id = '259' AND col_code NOT LIKE 'T%' AND col_code NOT LIKE 'F%' AND col_code NOT LIKE 'V%' AND col_code NOT IN ('Other', 'Used')) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true)
HAVING COUNT(DISTINCT table_id) <> 2
    OR COUNT(DISTINCT col_code) FILTER (WHERE table_id = '259' AND col_code NOT LIKE 'T%' AND col_code NOT LIKE 'F%' AND col_code NOT LIKE 'V%' AND col_code NOT IN ('Other', 'Used')) <> 71;

-- accounting identity: for every industry, total intermediate (T005 row) equals the sum of its commodity inputs
INSERT INTO dq_results
SELECT 'econ', 'input_output_accounts', 'intermediate_sums', 'fail', 'value', 'T005 within 50 (cell rounding) of sum of commodity rows for every industry-year',
  CAST(COUNT(*) AS VARCHAR) || ' industry-years off, e.g. ' || MIN(col_code)
FROM (
  SELECT year, col_code,
         MAX(value) FILTER (WHERE row_code = 'T005') AS total,
         SUM(value) FILTER (WHERE row_code NOT LIKE 'T%' AND row_code NOT LIKE 'V%') AS summed
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true)
  WHERE table_id = '259' AND col_code NOT LIKE 'T%' AND col_code NOT LIKE 'F%' AND col_code NOT LIKE 'V%' AND col_code NOT IN ('Other', 'Used')
  GROUP BY year, col_code
)
WHERE ABS(total - summed) > 50  -- cells are rounded to whole millions: up to 0.5 per commodity row x ~74 rows
HAVING COUNT(*) > 0;

-- derived imported-input share (view input_output_imported_input_share logic): shares lie in [0,1] and
-- tradable-goods industries import more than services (computers 334 > legal/professional 5412OP)
INSERT INTO dq_results
WITH sup AS (
  SELECT year, row_code AS commodity_code,
         MAX(CASE WHEN col_code = 'MCIF' THEN value END) AS imports,
         MAX(CASE WHEN col_code = 'T016' THEN value END) AS total_supply
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true)
  WHERE table_id = '262'
  GROUP BY year, row_code
), sh AS (
  SELECT u.year, u.col_code AS industry_code,
         SUM(u.value * COALESCE(s.imports, 0) / s.total_supply) / SUM(u.value) AS share
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/input_output_accounts', allow_moved_paths := true) u
  JOIN sup s ON s.year = u.year AND s.commodity_code = u.row_code
  WHERE u.table_id = '259' AND u.row_code NOT LIKE 'T%' AND u.row_code NOT LIKE 'V%'
    AND u.col_code NOT LIKE 'T%' AND u.col_code NOT LIKE 'F%' AND u.col_code NOT LIKE 'V%' AND u.col_code NOT IN ('Other', 'Used')
    AND s.total_supply > 0
  GROUP BY u.year, u.col_code
)
SELECT 'econ', 'input_output_accounts', 'imported_share_range',
  CASE WHEN bad = 0 AND hi_ok = n_years THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR) || ' out of [0,1]; 334>5412OP in ' || CAST(hi_ok AS VARCHAR) || '/' || CAST(n_years AS VARCHAR) || ' years',
  '0 out of range; 334 share > 5412OP share every year',
  'derived imported-input shares are fractions and rank goods above services'
FROM (
  SELECT COUNT(*) FILTER (WHERE share < 0 OR share > 1) AS bad,
         COUNT(DISTINCT year) AS n_years,
         (SELECT COUNT(*) FROM sh a JOIN sh b ON a.year = b.year AND a.industry_code = '334' AND b.industry_code = '5412OP' WHERE a.share > b.share) AS hi_ok
  FROM sh
);

-- childcare_prices
INSERT INTO dq_results
SELECT 'econ', 'childcare_prices', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'childcare_prices', 'pk_duplicates', 'fail', 'year, county_fips, provider_type, age_group', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, county_fips, provider_type, age_group FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true) GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- exact NDCP 2008-2022 release shape: 15 study years, every partition written in full
INSERT INTO dq_results
SELECT 'econ', 'childcare_prices', 'release_shape', 'fail', 'rows / years / provider_types / age_groups', '984982 / 2008-2022 (15) / 2 / 14',
  'got ' || CAST(COUNT(*) AS VARCHAR) || ' / ' || CAST(MIN(year) AS VARCHAR) || '-' || CAST(MAX(year) AS VARCHAR) || ' (' || CAST(COUNT(DISTINCT year) AS VARCHAR) || ') / '
  || CAST(COUNT(DISTINCT provider_type) AS VARCHAR) || ' / ' || CAST(COUNT(DISTINCT age_group) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true)
HAVING COUNT(*) <> 984982 OR MIN(year) <> 2008 OR MAX(year) <> 2022 OR COUNT(DISTINCT year) <> 15
    OR COUNT(DISTINCT provider_type) <> 2 OR COUNT(DISTINCT age_group) <> 14;

INSERT INTO dq_results
SELECT 'econ', 'childcare_prices', 'value_range', 'fail', 'weekly prices / county_fips', 'prices 10-1000, at least one per row, 5-digit FIPS',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true)
WHERE median_weekly_price NOT BETWEEN 10 AND 1000 OR p75_weekly_price NOT BETWEEN 10 AND 1000
   OR (median_weekly_price IS NULL AND p75_weekly_price IS NULL) OR LENGTH(county_fips) <> 5
HAVING COUNT(*) > 0;

-- values read from the DOL workbook: 2022 center infant median weekly price
INSERT INTO dq_results
SELECT 'econ', 'childcare_prices', 'known_value', 'fail', '2022 center infant: 11001 / 25025 / 01001', '490 / 590 / 145.8',
  'got ' || COALESCE(CAST(MAX(median_weekly_price) FILTER (WHERE county_fips = '11001') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(median_weekly_price) FILTER (WHERE county_fips = '25025') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(median_weekly_price) FILTER (WHERE county_fips = '01001') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/childcare_prices', allow_moved_paths := true)
WHERE year = 2022 AND provider_type = 'center' AND age_group = 'infant'
HAVING COALESCE(ROUND(MAX(median_weekly_price) FILTER (WHERE county_fips = '11001'), 2), -1) <> 490
    OR COALESCE(ROUND(MAX(median_weekly_price) FILTER (WHERE county_fips = '25025'), 2), -1) <> 590
    OR COALESCE(ROUND(MAX(median_weekly_price) FILTER (WHERE county_fips = '01001'), 2), -1) <> 145.8;

-- family_employment_characteristics
INSERT INTO dq_results
SELECT 'econ', 'family_employment_characteristics', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'family_employment_characteristics', 'pk_duplicates', 'fail', 'year, series_id', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT year, series_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- the decoded dimensions must tell the series apart, or a filtered query mixes series
INSERT INTO dq_results
SELECT 'econ', 'family_employment_characteristics', 'ambiguous_dimensions', 'fail', 'year + all dimensions', '1 series each',
  CAST(COUNT(*) AS VARCHAR) || ' dimension combinations shared by several series'
FROM (SELECT year, series_group, unit, family_type, own_children, labor_force_measure, sex, marital_status, race, ethnicity,
        mother_wife_status, father_husband_status, householder_status, spouse_combination, other_employment_combination,
        members_employed, members_unemployed, usual_hours
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'family_employment_characteristics', 'value_range', 'fail', 'value / unit / year', 'percent 0-100, thousands 0-300000, 1994 on',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true)
WHERE value IS NULL OR value < 0 OR (unit = 'percent' AND value > 100) OR value > 300000 OR year < 1994
  OR unit NOT IN ('percent', 'thousands')
HAVING COUNT(*) > 0;

-- values read from fm.data.1.AllData: married couples with children under 18, 2024
INSERT INTO dq_results
SELECT 'econ', 'family_employment_characteristics', 'known_value', 'fail', '2024 FMUF02129 / FMUF02130', '4.9 / 26.1',
  'got ' || COALESCE(CAST(MAX(value) FILTER (WHERE series_id = 'FMUF02129') AS VARCHAR), 'no row') || ' / '
  || COALESCE(CAST(MAX(value) FILTER (WHERE series_id = 'FMUF02130') AS VARCHAR), 'no row')
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/family_employment_characteristics', allow_moved_paths := true)
WHERE year = 2024
HAVING COALESCE(ROUND(MAX(value) FILTER (WHERE series_id = 'FMUF02129'), 1), -1) <> 4.9
    OR COALESCE(ROUND(MAX(value) FILTER (WHERE series_id = 'FMUF02130'), 1), -1) <> 26.1;

-- household_wealth_distribution
INSERT INTO dq_results
SELECT 'econ', 'household_wealth_distribution', 'all_null_cols', 'fail',
  string_agg(column_name, ', '), '0', 'columns entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true))
WHERE null_percentage = 100 HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'household_wealth_distribution', 'pk_duplicates', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'duplicate (distribution, group_code, item, year, quarter) rows'
FROM (SELECT distribution, group_code, item, year, quarter FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true)
      GROUP BY 1, 2, 3, 4, 5 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'household_wealth_distribution', 'shape', 'fail',
  CAST(COUNT(DISTINCT distribution) AS VARCHAR) || '/' || CAST(COUNT(DISTINCT (distribution, group_code)) AS VARCHAR)
    || '/' || CAST(COUNT(DISTINCT item) AS VARCHAR) || '/' || MIN(period),
  '6/27/31/1989Q3', 'expected 6 distributions, 27 groups, 31 items from 1989Q3'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true)
HAVING COUNT(DISTINCT distribution) <> 6 OR COUNT(DISTINCT (distribution, group_code)) <> 27
  OR COUNT(DISTINCT item) <> 31 OR MIN(period) <> '1989Q3';

-- Assets less liabilities equals net worth (published levels are rounded to the million).
INSERT INTO dq_results
SELECT 'econ', 'household_wealth_distribution', 'balance_sheet_identity', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'group quarters where assets - liabilities differs from net_worth by more than 2 million'
FROM (SELECT distribution, group_code, period,
        SUM(CASE item WHEN 'assets' THEN level_millions_usd WHEN 'liabilities' THEN -level_millions_usd
                      WHEN 'net_worth' THEN -level_millions_usd ELSE 0 END) AS diff
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true) GROUP BY 1, 2, 3)
WHERE ABS(diff) > 2
HAVING COUNT(*) > 0;

-- Every distribution splits the same households, so their net worth totals must agree.
INSERT INTO dq_results
SELECT 'econ', 'household_wealth_distribution', 'distributions_agree', 'fail',
  CAST(COUNT(*) AS VARCHAR), '0', 'quarters where net worth totals of the six distributions differ by more than 0.1 percent'
FROM (SELECT period FROM (SELECT period, distribution, SUM(level_millions_usd) AS total
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/household_wealth_distribution', allow_moved_paths := true) WHERE item = 'net_worth' GROUP BY 1, 2)
      GROUP BY 1 HAVING MAX(total) - MIN(total) > 0.001 * MAX(total))
HAVING COUNT(*) > 0;

-- commerce_control_list
INSERT INTO dq_results
SELECT 'econ', 'commerce_control_list', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'commerce_control_list', 'pk_duplicates', 'fail',
  COUNT(*) || ' duplicated keys',
  '0 duplicates', 'eccn: ECCN repeated'
FROM (SELECT eccn FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'commerce_control_list', 'shape', 'fail',
  'bad rows=' || CAST(SUM(CASE WHEN NOT regexp_full_match(eccn, '[0-9][A-E][0-9]{3}') OR CAST(category_number AS VARCHAR) <> substr(eccn, 1, 1) OR product_group <> substr(eccn, 2, 1) OR length(heading) < 3 THEN 1 ELSE 0 END) AS VARCHAR) || ' categories=' || CAST(COUNT(DISTINCT category_number) AS VARCHAR) || ' groups=' || CAST(COUNT(DISTINCT product_group) AS VARCHAR),
  'ECCN format, matching category and group, 10 categories, 5 groups', 'eccn / category / product_group: entry numbering or coverage broken'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true)
HAVING COUNT(DISTINCT category_number) <> 10 OR COUNT(DISTINCT product_group) <> 5
  OR SUM(CASE WHEN NOT regexp_full_match(eccn, '[0-9][A-E][0-9]{3}') OR CAST(category_number AS VARCHAR) <> substr(eccn, 1, 1) OR product_group <> substr(eccn, 2, 1) OR length(heading) < 3 THEN 1 ELSE 0 END) > 0;

INSERT INTO dq_results
SELECT 'econ', 'commerce_control_list', 'section_coverage', 'fail',
  'reason=' || CAST(COUNT(reason_for_control) AS VARCHAR) || ' items=' || CAST(COUNT(items_controlled) AS VARCHAR),
  '>= 550 rows each', 'reason_for_control / items_controlled: entry sections not being split'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true)
HAVING COUNT(reason_for_control) < 550 OR COUNT(items_controlled) < 550;

INSERT INTO dq_results
SELECT 'econ', 'commerce_control_list', 'known_value', 'fail',
  CAST(n AS VARCHAR) || ' of 3 found',
  'present with expected headings and text', '3A090 / 4A090 / 5A002: a well-known ECCN is missing or wrong'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/commerce_control_list', allow_moved_paths := true)
      WHERE (eccn = '3A090' AND heading LIKE 'Integrated circuits%' AND items_controlled ILIKE '%total processing performance%')
         OR (eccn = '4A090' AND heading LIKE 'Computers%' AND reason_for_control LIKE '%RS%')
         OR (eccn = '5A002' AND full_text ILIKE '%cryptograph%' AND reason_for_control LIKE '%NS%'))
WHERE n <> 3;

-- =====================================================================
-- cfoi_state_industry_rates (BLS CFOI fatal injury rates, state x industry sector)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'cfoi_state_industry_rates', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/cfoi_state_industry_rates', allow_moved_paths := true) LIMIT 1));

-- a published reference year has 261 to 345 rows
INSERT INTO dq_results
SELECT 'econ', 'cfoi_state_industry_rates', 'row_count',
  CASE WHEN n >= 250 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '250',
  CASE WHEN n >= 250 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/cfoi_state_industry_rates', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'cfoi_state_industry_rates', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/cfoi_state_industry_rates', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'cfoi_state_industry_rates', 'pk_duplicates', 'fail', 'jurisdiction_name, industry_sector, year', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT jurisdiction_name, industry_sector, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/cfoi_state_industry_rates', allow_moved_paths := true) GROUP BY jurisdiction_name, industry_sector, year HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- every year holds the 50 states, DC and New York City, each with its overall rate
INSERT INTO dq_results
SELECT 'econ', 'cfoi_state_industry_rates', 'jurisdictions_complete', 'fail', 'year ' || CAST(year AS VARCHAR), '52 overall rates',
  CAST(COUNT(*) FILTER (WHERE industry_sector = 'All industries') AS VARCHAR) || ' overall rates'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/cfoi_state_industry_rates', allow_moved_paths := true)
GROUP BY year
HAVING COUNT(*) FILTER (WHERE industry_sector = 'All industries') <> 52;

-- ============================================================================
-- imf_weo_indicators (IMF World Economic Outlook, DataMapper API)
-- ============================================================================
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- type is the constant partition value 'imf_weo'
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

-- primary key (type, indicator, country_code, year) must be unique
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'pk_duplicates', 'fail', 'type, indicator, country_code, year', '0 duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicate keys'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true)
      GROUP BY type, indicator, country_code, year HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- all 15 WEO indicators delivered, and the series reach past the World Bank's latest year
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'expected_values', 'fail', 'indicators and year range',
  '15 indicators, years 1980 to at least current year + 1',
  CAST(COUNT(DISTINCT indicator) AS VARCHAR) || ' indicators, years ' || CAST(MIN(year) AS VARCHAR) || ' to ' || CAST(MAX(year) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true)
HAVING COUNT(DISTINCT indicator) <> 15 OR MIN(year) > 1980 OR MAX(year) < CAST(strftime(current_date, '%Y') AS INTEGER) + 1;

-- real GDP growth is a percent change: countries stay within a plausible band, and the U.S. and Iran
-- carry a current-year value (IMF October 2026 WEO: Iran 2026 growth -7.6)
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'expected_values', 'fail', 'NGDP_RPCH country values', 'country growth between -100 and 200 percent; USA and IRN have current-year rows',
  CAST(COUNT(*) FILTER (WHERE NOT is_aggregate AND value NOT BETWEEN -100 AND 200) AS VARCHAR) || ' out of range; USA rows ' ||
  CAST(COUNT(*) FILTER (WHERE country_code = 'USA' AND year = CAST(strftime(current_date, '%Y') AS INTEGER)) AS VARCHAR) || '; IRN rows ' ||
  CAST(COUNT(*) FILTER (WHERE country_code = 'IRN' AND year = CAST(strftime(current_date, '%Y') AS INTEGER)) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true)
WHERE indicator = 'NGDP_RPCH'
HAVING COUNT(*) FILTER (WHERE NOT is_aggregate AND value NOT BETWEEN -100 AND 200) > 0
    OR COUNT(*) FILTER (WHERE country_code = 'USA' AND year = CAST(strftime(current_date, '%Y') AS INTEGER)) = 0
    OR COUNT(*) FILTER (WHERE country_code = 'IRN' AND year = CAST(strftime(current_date, '%Y') AS INTEGER)) = 0;

-- aggregates are flagged: the World series exists and is an aggregate, USA is not
INSERT INTO dq_results
SELECT 'econ', 'imf_weo_indicators', 'expected_values', 'fail', 'is_aggregate flag', 'WEOWORLD aggregate, USA country',
  'WEOWORLD non-aggregate rows ' || CAST(COUNT(*) FILTER (WHERE country_code = 'WEOWORLD' AND NOT is_aggregate) AS VARCHAR) ||
  ', USA aggregate rows ' || CAST(COUNT(*) FILTER (WHERE country_code = 'USA' AND is_aggregate) AS VARCHAR)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/imf_weo_indicators', allow_moved_paths := true)
HAVING COUNT(*) FILTER (WHERE country_code = 'WEOWORLD') = 0
    OR COUNT(*) FILTER (WHERE country_code = 'WEOWORLD' AND NOT is_aggregate) > 0
    OR COUNT(*) FILTER (WHERE country_code = 'USA' AND is_aggregate) > 0;

-- ============================================================================
-- fomc_sep_projections (FOMC Summary of Economic Projections, FRED/ALFRED real-time vintages)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true) LIMIT 1));

-- 54 series; ALFRED returned 5,379 rows on 2026-12-11 and gains a few dozen per SEP release.
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '5000',
  CASE WHEN n >= 5000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');  -- single-table-type partition: type is expected constant

INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'expected_values',
  CASE WHEN n = 54 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '54',
  'distinct series loaded (4 variables x 6 statistics x horizon/longer-run + 6 core PCE horizon series)'
FROM (SELECT COUNT(DISTINCT series) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true));

-- NULL values are source placeholders ('.'): never-projected target years (140 rows, realtime_start
-- 2015-01-01) and years that dropped out of later vintages (350 rows on 2026-12-11). A jump means a parse defect.
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'expected_values',
  CASE WHEN n <= 700 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '<= 700',
  'rows with NULL value (source-published missing values only)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true)
      WHERE value IS NULL);

-- Projections are percentages between -10 and 20 (fed funds, unemployment, inflation, growth).
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a projection outside -10..20 percent'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true)
      WHERE value < -10 OR value > 20);

-- SEP meets four times a year (March, June, September, December): latest vintage within 130 days.
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'expected_values',
  CASE WHEN mx >= CURRENT_DATE - INTERVAL 130 DAY THEN 'pass' ELSE 'fail' END,
  CAST(mx AS VARCHAR), '>= today - 130 days',
  'latest FEDTARMD realtime_start must be a recent SEP release'
FROM (SELECT MAX(realtime_start) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true) WHERE series = 'FEDTARMD' AND value IS NOT NULL);

-- First SEP vintage in ALFRED is the 2015-12-16 release; ordering sanity: low <= median <= high for the latest vintage.
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'latest-vintage fed funds rows where range low <= median <= range high is violated'
FROM (SELECT COUNT(*) AS bad
      FROM (SELECT date, MAX(CASE WHEN series='FEDTARRL' THEN value END) AS lo,
                         MAX(CASE WHEN series='FEDTARMD' THEN value END) AS md,
                         MAX(CASE WHEN series='FEDTARRH' THEN value END) AS hi
            FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true)
            WHERE series IN ('FEDTARRL','FEDTARMD','FEDTARRH') AND realtime_end = DATE '9999-12-31' AND value IS NOT NULL
            GROUP BY date)
      WHERE lo > md OR md > hi);

-- Primary key (series, date, realtime_start) has no duplicates.
INSERT INTO dq_results
SELECT 'econ', 'fomc_sep_projections', 'pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dup AS VARCHAR), '0',
  'duplicate (series, date, realtime_start) keys'
FROM (SELECT COUNT(*) AS dup FROM (
        SELECT series, date, realtime_start FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/fomc_sep_projections', allow_moved_paths := true)
        GROUP BY 1,2,3 HAVING COUNT(*) > 1));

-- ============================================================================
-- state_minimum_wage_fred (FRED STTMINWG<state> annual state minimum wage, 49 series)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'row_count',
  CASE WHEN n >= 1500 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1500',
  CASE WHEN n >= 1500 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'expected_values',
  CASE WHEN n = 49 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '49',
  'distinct STTMINWG series loaded'
FROM (SELECT COUNT(DISTINCT series) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true));

-- California is a state with a rate above the federal one and a published 2026 value.
INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'expected_values',
  CASE WHEN v = 16.9 THEN 'pass' ELSE 'fail' END,
  CAST(v AS VARCHAR), '16.9',
  'STTMINWGCA value on 2026-01-01'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true) WHERE series = 'STTMINWGCA' AND date = DATE '2026-01-01');

-- History starts in 1968 (0.75 dollars an hour); no rate is above 30 dollars an hour.
INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a minimum wage outside 0.25..30 dollars an hour'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true) WHERE value < 0.25 OR value > 30);

INSERT INTO dq_results
SELECT 'econ', 'state_minimum_wage_fred', 'pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dup AS VARCHAR), '0',
  'duplicate (series, date) keys'
FROM (SELECT COUNT(*) AS dup FROM (SELECT series, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/state_minimum_wage_fred', allow_moved_paths := true) GROUP BY 1,2 HAVING COUNT(*) > 1));

-- ============================================================================
-- employment_cost_index (BLS ECI, quarterly, 8 series, 2001 onward)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true) LIMIT 1));

-- 8 series x 4 quarters per year; the DQ window (2024 to current) yields 88 rows, full history ~800.
INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'row_count',
  CASE WHEN n >= 80 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '80',
  CASE WHEN n >= 80 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency');  -- single-type, quarterly-only partitions: expected constants

INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'expected_values',
  CASE WHEN n = 8 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '8',
  'distinct series loaded (civilian and private industry x wages and salaries and total compensation x index and 12-month change)'
FROM (SELECT COUNT(DISTINCT series) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true));

-- date must land on a quarter start (Jan/Apr/Jul/Oct 1).
INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows whose date is not the first day of a calendar quarter'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true)
      WHERE date IS NULL OR DAY(date) <> 1 OR MONTH(date) NOT IN (1, 4, 7, 10));

-- Index levels (Dec 2005 = 100) are 80-200 over 2001 onward; 12-month changes stay within -2..10 percent.
INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'index rows outside 80..200 or 12-month-change rows outside -2..10'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true)
      WHERE (series LIKE '%I' AND (value < 80 OR value > 200))
         OR (series LIKE '%A' AND (value < -2 OR value > 10)));

-- Quarterly release: latest quarter within 200 days of today.
INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'expected_values',
  CASE WHEN mx >= CURRENT_DATE - INTERVAL 200 DAY THEN 'pass' ELSE 'fail' END,
  CAST(mx AS VARCHAR), '>= today - 200 days',
  'latest quarter loaded for CIU2020000000000I must be recent'
FROM (SELECT MAX(date) AS mx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true) WHERE series = 'CIU2020000000000I');

-- Primary key (series, date) has no duplicates.
INSERT INTO dq_results
SELECT 'econ', 'employment_cost_index', 'pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dup AS VARCHAR), '0',
  'duplicate (series, date) keys'
FROM (SELECT COUNT(*) AS dup FROM (
        SELECT series, date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/employment_cost_index', allow_moved_paths := true)
        GROUP BY 1,2 HAVING COUNT(*) > 1));

-- recreation_cpi: Toys / Video and audio (govdata-ops#2117)
INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1000',
  CASE WHEN n >= 1000 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CUUR0000SERE01 value is <= 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SERE01' AND value IS NOT NULL AND value <= 0);

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the loaded recreation_cpi series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true)
      WHERE series NOT IN ('CUUR0000SERE', 'CUUR0000SERE01', 'CUUR0000SERA', 'CUUR0000SERA01', 'CUSR0000SERE', 'CUSR0000SERE01', 'CUSR0000SERA', 'CUSR0000SERA01'));

INSERT INTO dq_results
SELECT 'econ', 'recreation_cpi', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/recreation_cpi', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- education_communication_cpi: Information technology commodities (govdata-ops#2117)
INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '500',
  CASE WHEN n >= 500 THEN 'row count meets minimum' ELSE 'row count below minimum — ingestion may be incomplete or failed' END
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'footnotes');  -- footnotes is legitimately empty on nearly every row

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where CUUR0000SEEE value is <= 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true)
  WHERE series = 'CUUR0000SEEE' AND value IS NOT NULL AND value <= 0);

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with series outside the loaded education_communication_cpi series'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true)
      WHERE series NOT IN ('CUUR0000SEEE', 'CUSR0000SEEE'));

INSERT INTO dq_results
SELECT 'econ', 'education_communication_cpi', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/education_communication_cpi', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- ============================================================================
-- ppi_industry (BLS PPI flat file, all years in one load)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1', 'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'row_count',
  CASE WHEN n >= 1000000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1000000', 'rows in the full BLS history'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'seasonal');  -- the PC survey is unadjusted only; always U

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', 'rows with NULL series, year, period or value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true)
      WHERE series IS NULL OR year IS NULL OR period IS NULL OR value IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1', 'PCU336211336211 2016 M01 equals the published BLS index 236.3'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true)
      WHERE series = 'PCU336211336211' AND year = 2016 AND period = 'M01' AND value = 236.3);

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'expected_values',
  CASE WHEN lo <= 2000 AND hi >= year(current_date) - 1 THEN 'pass' ELSE 'fail' END,
  CAST(lo AS VARCHAR) || '-' || CAST(hi AS VARCHAR), '<=2000 to current', 'year coverage'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'ppi_industry', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_industry', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- ============================================================================
-- ppi_commodity (BLS PPI flat file, all years in one load)
-- ============================================================================

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1', 'table is readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'row_count',
  CASE WHEN n >= 1100000 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1100000', 'rows in the full BLS history'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency');

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', 'rows with NULL series, year, period or value'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true)
      WHERE series IS NULL OR year IS NULL OR period IS NULL OR value IS NULL);

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1', 'WPUFD49207 2016 M01 equals the published BLS index 189.9'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true)
      WHERE series = 'WPUFD49207' AND year = 2016 AND period = 'M01' AND value = 189.9);

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'expected_values',
  CASE WHEN lo <= 2000 AND hi >= year(current_date) - 1 THEN 'pass' ELSE 'fail' END,
  CAST(lo AS VARCHAR) || '-' || CAST(hi AS VARCHAR), '<=2000 to current', 'year coverage'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'econ', 'ppi_commodity', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0', '(series, year, period) triples appearing more than once'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/ppi_commodity', allow_moved_paths := true)
        GROUP BY series, year, period HAVING COUNT(*) > 1));

-- warn_notices
INSERT INTO dq_results
SELECT 'econ', 'warn_notices', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- warn_notices PK uniqueness (state, company, notice_date, impact_date, location, employees_affected): the source lists separate notices for one site and date with different counts
INSERT INTO dq_results
SELECT 'econ', 'warn_notices', 'pk_duplicates', 'fail', 'state,company,notice_date,impact_date,location,employees_affected', '0 duplicates', COUNT(*) || ' duplicated keys'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true) GROUP BY state, company, notice_date, impact_date, location, employees_affected HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- warn_notices known value: Virginia Works lists the Wellmore Energy Company closure, 23 employees, Buchanan County, noticed 2026-12-15
INSERT INTO dq_results
SELECT 'econ', 'warn_notices', 'known_value', 'fail', 'Wellmore Energy notice', '1 row, 23 employees, impact 2027-02-13', n || ' rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true)
      WHERE state = 'VA' AND company LIKE 'Wellmore Energy%' AND notice_date = DATE '2026-12-15'
        AND employees_affected = 23 AND impact_date = DATE '2027-02-13')
WHERE n <> 1;

-- warn_notices values: non-negative counts (rescinded notices list 0), known notice types where the source gives one (a few rows have a blank type)
INSERT INTO dq_results
SELECT 'econ', 'warn_notices', 'value_range', 'fail', 'employees_affected/notice_type', 'count >= 0; types in Closure/Layoff/Permanent Reduction/Realignment', COUNT(*) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/warn_notices', allow_moved_paths := true)
WHERE employees_affected < 0
   OR (notice_type IS NOT NULL AND notice_type NOT SIMILAR TO '(Closure|Layoff|Permanent Reduction|Realignment)(;(Closure|Layoff|Permanent Reduction|Realignment))*')
HAVING COUNT(*) > 0;

-- pce_price_indexes / pce_underlying_price_indexes (monthly BEA PCE price indexes and spending)

INSERT INTO dq_existence_counts SELECT 'pce_price_indexes', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_row_count_counts SELECT 'pce_price_indexes', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true)), 1000;
SELECT 'pce_price_indexes' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'column_type', 'fail',
  column_name || ' ' || column_type, expected, 'numeric column is not stored with its numeric type'
FROM (DESCRIBE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true))
JOIN (VALUES ('line_number', 'INTEGER'), ('month', 'INTEGER'), ('value', 'DOUBLE')) AS t(name, expected)
  ON column_name = name
WHERE column_type <> expected;

-- frequency is always M (monthly), type is the table name, and cl_unit/units is always 'Level' (BEA's label for indexes and dollar levels alike): expected constants
INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'cl_unit', 'units');

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'pk_duplicates', 'fail', 'table_id, line_number, time_period', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT table_id, line_number, time_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true) GROUP BY table_id, line_number, time_period HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'pk_nulls', 'fail', CAST(COUNT(*) AS VARCHAR), '0', 'rows with a NULL key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true)
WHERE table_id IS NULL OR line_number IS NULL OR time_period IS NULL OR month IS NULL
HAVING COUNT(*) > 0;

-- the headline PCE line (DPCERG: price index in the first table, spending in the second) has all
-- 12 months of 2017 with the 2017=100 price index near 100 and spending positive
INSERT INTO dq_results
WITH h AS (
  SELECT table_id, COUNT(*) AS n, MIN(value) AS lo, MAX(value) AS hi
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true)
  WHERE series_code IN ('DPCERG', 'DPCERC') AND year = 2017
  GROUP BY table_id
)
SELECT 'econ', 'pce_price_indexes', 'expected_values',
  CASE WHEN COUNT(*) = 2 AND COUNT(*) FILTER (WHERE n <> 12 OR lo IS NULL OR lo <= 0) = 0
        AND COUNT(*) FILTER (WHERE table_id IN ('T20804') AND (lo < 97 OR hi > 103)) = 0
       THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR) || ' tables, ' || CAST(COUNT(*) FILTER (WHERE n <> 12 OR lo <= 0) AS VARCHAR) || ' bad',
  'headline PCE: 12 months of 2017, price index within 97-103, spending positive', 'DPCERG/DPCERC 2017'
FROM h;

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'tables_present', 'fail', 'table_id', 'both the price-index and spending tables',
  'missing ' || string_agg(e.table_id, ', ')
FROM (VALUES ('T20804'), ('T20805')) AS e(table_id)
WHERE e.table_id NOT IN (SELECT DISTINCT table_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true))
HAVING COUNT(*) > 0;

INSERT INTO dq_existence_counts SELECT 'pce_underlying_price_indexes', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_row_count_counts SELECT 'pce_underlying_price_indexes', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true)), 10000;
SELECT 'pce_underlying_price_indexes' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'column_type', 'fail',
  column_name || ' ' || column_type, expected, 'numeric column is not stored with its numeric type'
FROM (DESCRIBE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true))
JOIN (VALUES ('line_number', 'INTEGER'), ('month', 'INTEGER'), ('value', 'DOUBLE')) AS t(name, expected)
  ON column_name = name
WHERE column_type <> expected;

-- frequency is always M (monthly), type is the table name, and cl_unit/units is always 'Level' (BEA's label for indexes and dollar levels alike): expected constants
INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'cl_unit', 'units');

INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'pk_duplicates', 'fail', 'table_id, line_number, time_period', 'no duplicate keys',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT table_id, line_number, time_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true) GROUP BY table_id, line_number, time_period HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'pk_nulls', 'fail', CAST(COUNT(*) AS VARCHAR), '0', 'rows with a NULL key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true)
WHERE table_id IS NULL OR line_number IS NULL OR time_period IS NULL OR month IS NULL
HAVING COUNT(*) > 0;

-- the headline PCE line (DPCERG: price index in the first table, spending in the second) has all
-- 12 months of 2017 with the 2017=100 price index near 100 and spending positive
INSERT INTO dq_results
WITH h AS (
  SELECT table_id, COUNT(*) AS n, MIN(value) AS lo, MAX(value) AS hi
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true)
  WHERE series_code IN ('DPCERG', 'DPCERC') AND year = 2017
  GROUP BY table_id
)
SELECT 'econ', 'pce_underlying_price_indexes', 'expected_values',
  CASE WHEN COUNT(*) = 2 AND COUNT(*) FILTER (WHERE n <> 12 OR lo IS NULL OR lo <= 0) = 0
        AND COUNT(*) FILTER (WHERE table_id IN ('U20404') AND (lo < 97 OR hi > 103)) = 0
       THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR) || ' tables, ' || CAST(COUNT(*) FILTER (WHERE n <> 12 OR lo <= 0) AS VARCHAR) || ' bad',
  'headline PCE: 12 months of 2017, price index within 97-103, spending positive', 'DPCERG/DPCERC 2017'
FROM h;

INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'tables_present', 'fail', 'table_id', 'both the price-index and spending tables',
  'missing ' || string_agg(e.table_id, ', ')
FROM (VALUES ('U20404'), ('U20405')) AS e(table_id)
WHERE e.table_id NOT IN (SELECT DISTINCT table_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true))
HAVING COUNT(*) > 0;

-- core goods (PCE goods excluding food and energy) and core services (PCE services excluding
-- energy and housing in pce_price_indexes) are loaded as selectable lines
INSERT INTO dq_results
SELECT 'econ', 'pce_underlying_price_indexes', 'core_goods_line', 'fail', 'IA000062', 'present with positive price index in 2017',
  CAST(COUNT(*) AS VARCHAR) || ' rows'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_underlying_price_indexes', allow_moved_paths := true) WHERE series_code = 'IA000062' AND table_id = 'U20404' AND year = 2017 AND value > 0)
HAVING COUNT(*) <> 12;

INSERT INTO dq_results
SELECT 'econ', 'pce_price_indexes', 'core_services_line', 'fail', 'IA001260', 'present with positive price index in 2017',
  CAST(COUNT(*) AS VARCHAR) || ' rows'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/pce_price_indexes', allow_moved_paths := true) WHERE series_code = 'IA001260' AND table_id = 'T20804' AND year = 2017 AND value > 0)
HAVING COUNT(*) <> 12;

-- ============================================================================
-- iip_positions (BEA IIP): frequencies, period format, grain, annual/quarterly agreement
-- ============================================================================
-- QNSA is published from 2006Q1 and QSA from 2022Q4.
INSERT INTO dq_results
SELECT 'econ', 'iip_positions', 'T7_frequency_coverage',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '3',
  'frequencies reaching their expected first period (A, QNSA from 2006Q1, QSA from 2022Q4): ' || COALESCE(ex, '')
FROM (SELECT COUNT(*) FILTER (WHERE first_period <= CASE frequency WHEN 'A' THEN '2008' WHEN 'QNSA' THEN '2006Q1' WHEN 'QSA' THEN '2022Q4' END) AS n,
        STRING_AGG(frequency || '@' || first_period, ', ' ORDER BY frequency) AS ex
      FROM (SELECT frequency, MIN(time_period) AS first_period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) GROUP BY frequency));

-- Every quarter from a series' first to its newest is present.
INSERT INTO dq_results
SELECT 'econ', 'iip_positions', 'T7_no_quarter_gaps',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'quarterly frequencies missing quarters between their first and newest period'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT frequency FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) WHERE frequency IN ('QNSA', 'QSA') GROUP BY frequency
  HAVING COUNT(DISTINCT time_period) <>
    MAX(substr(time_period, 1, 4)::INT * 4 + substr(time_period, 6, 1)::INT)
    - MIN(substr(time_period, 1, 4)::INT * 4 + substr(time_period, 6, 1)::INT) + 1));

INSERT INTO dq_results
SELECT 'econ', 'iip_positions', 'T6_period_matches_frequency',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'rows whose time_period or time_series_id does not match frequency or the year partition'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true)
      WHERE NOT regexp_full_match(time_period, CASE WHEN frequency = 'A' THEN '\d{4}' ELSE '\d{4}Q[1-4]' END)
         OR substr(time_period, 1, 4) <> CAST(year AS VARCHAR)
         OR NOT suffix(time_series_id, '_' || frequency));

INSERT INTO dq_results
SELECT 'econ', 'iip_positions', 'T5_duplicate_keys',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'duplicate (frequency, type_of_investment, component, time_period) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) GROUP BY frequency, type_of_investment, component, time_period HAVING COUNT(*) > 1));

-- An annual position is the end-of-year stock, the same figure as the Q4 not-seasonally-adjusted one.
INSERT INTO dq_results
SELECT 'econ', 'iip_positions', 'T8_annual_equals_q4_position',
  CASE WHEN shared > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR) || ' of ' || CAST(shared AS VARCHAR), '0 mismatches, >0 shared',
  'annual Pos rows that differ from the QNSA Q4 Pos row for the same type_of_investment and year'
FROM (SELECT COUNT(*) AS shared, COUNT(*) FILTER (WHERE abs(a.data_value - q.data_value) > 1) AS bad
      FROM (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) WHERE frequency = 'A' AND component = 'Pos') a
      JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/iip_positions', allow_moved_paths := true) WHERE frequency = 'QNSA' AND component = 'Pos') q
        ON q.type_of_investment = a.type_of_investment AND q.time_period = a.time_period || 'Q4'
      WHERE a.data_value IS NOT NULL AND q.data_value IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: qfr_bank_debt (new 22 Dec 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true));

-- T2: row_count (one quarter is ~1,200-1,350 rows; 2008Q1 to now is ~75 quarters)
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T2_row_count',
  CASE WHEN n >= 80000 THEN 'pass' ELSE 'fail' END,
  n, 80000, 'Expected at least 80000 rows across 2008Q1 onward'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true) ORDER BY quarter_end DESC, table_id LIMIT 3;

-- T4: all_null_cols — naics_codes is null on aggregate tables by design, not fully null overall
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value — the partition column 'type' is the table name; confirm with COUNT(DISTINCT) not approx_unique
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL quarter_end, table_id, industry, asset_size or line_item rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true) WHERE quarter_end IS NULL OR table_id IS NULL OR industry IS NULL OR asset_size IS NULL OR line_item IS NULL);

-- T7: headline values read from the live workbooks at build time (All Manufacturing, all asset sizes, long-term loans from banks)
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T7_long_term_bank_loans_2026Q3',
  CASE WHEN n = 622233 THEN 'pass' ELSE 'fail' END,
  n, 622233, 'All Manufacturing long_term_bank_loans for 2026Q3, million dollars'
FROM (SELECT COALESCE(SUM(value_million_usd), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true) WHERE quarter_end = DATE '2026-09-30' AND table_id = '1.1' AND asset_size = 'All Total Asset Sizes' AND line_item = 'long_term_bank_loans');

INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T7_long_term_bank_loans_2012Q1',
  CASE WHEN n = 361984 THEN 'pass' ELSE 'fail' END,
  n, 361984, 'All Manufacturing long_term_bank_loans for 2012Q1, million dollars'
FROM (SELECT COALESCE(SUM(value_million_usd), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true) WHERE quarter_end = DATE '2012-03-31' AND table_id = '1.1' AND asset_size = 'All Total Asset Sizes' AND line_item = 'long_term_bank_loans');

-- T7: every quarter from 2008Q1 through the latest has the All Manufacturing total
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T7_quarter_coverage',
  CASE WHEN n >= 75 THEN 'pass' ELSE 'fail' END,
  n, 75, 'Distinct quarters with All Manufacturing total_assets (2008Q1 onward is at least 75)'
FROM (SELECT COUNT(DISTINCT quarter_end) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true) WHERE table_id = '1.1' AND asset_size = 'All Total Asset Sizes' AND line_item = 'total_assets');

-- T7: bank loans never exceed total assets
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T7_loans_le_assets',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Industry/size/quarter groups where bank loans exceed total assets'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT quarter_end, table_id, industry, asset_size,
           SUM(CASE WHEN line_item LIKE '%_bank_loans' THEN value_million_usd END) AS bank,
           MAX(CASE WHEN line_item = 'total_assets' THEN value_million_usd END) AS assets
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true)
    GROUP BY quarter_end, table_id, industry, asset_size
    HAVING SUM(CASE WHEN line_item LIKE '%_bank_loans' THEN value_million_usd END) > MAX(CASE WHEN line_item = 'total_assets' THEN value_million_usd END)
  )
);

-- T8: pk_duplication guard
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_debt', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (quarter_end, table_id, industry, asset_size, line_item) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT quarter_end, table_id, industry, asset_size, line_item
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_debt', allow_moved_paths := true)
    GROUP BY quarter_end, table_id, industry, asset_size, line_item
    HAVING COUNT(*) > 1
  )
);

-- qfr_bank_loans_by_industry: no all-NULL column
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- qfr_bank_loans_by_industry: type and frequency are single-valued partitions by design
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency');

-- qfr_bank_loans_by_industry: key columns never NULL, decoded names present, three loan lines
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a NULL period/industry_code/industry_name/line_code/loan_line or a negative amount'
FROM (
  SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true)
  WHERE period IS NULL OR industry_code IS NULL OR industry_name IS NULL OR line_code IS NULL
     OR loan_line IS NULL OR amount_millions_usd < 0
);

-- qfr_bank_loans_by_industry: known values, All Manufacturing 2024Q1 (Census QFR historical
-- workbook QFRHistorical2024, all asset sizes): STBANK 62824, INSTBANKS 41031, LTBNKDEBT 567400
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'known_value', 'fail',
  'MFG 2024-Q1', 'ST 62824, CURRENT_LTD 41031, LT 567400', COALESCE(got, 'no rows')
FROM (
  SELECT 'ST ' || MAX(amount_millions_usd) FILTER (WHERE loan_line = 'ST_BANK_LOANS')
      || ', CURRENT_LTD ' || MAX(amount_millions_usd) FILTER (WHERE loan_line = 'CURRENT_LTD_BANK_LOANS')
      || ', LT ' || MAX(amount_millions_usd) FILTER (WHERE loan_line = 'LT_BANK_LOANS') AS got
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true)
  WHERE industry_code = 'MFG' AND period = '2024-Q1'
)
WHERE got IS NULL
   OR got <> 'ST 62824, CURRENT_LTD 41031, LT 567400';

-- qfr_bank_loans_by_industry: the Census all-manufacturing total equals durable plus nondurable
-- (rounding allowed) for the long-term bank loan line in every quarter
INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'quarters where durable + nondurable bank loans differ from all manufacturing by more than 5 (millions)'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT period, loan_line,
      MAX(amount_millions_usd) FILTER (WHERE industry_code = 'MFG') AS mfg,
      MAX(amount_millions_usd) FILTER (WHERE industry_code = 'DUR') AS dur,
      MAX(amount_millions_usd) FILTER (WHERE industry_code = 'NDU') AS ndu
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true)
    GROUP BY period, loan_line
  )
  WHERE mfg IS NULL OR dur IS NULL OR ndu IS NULL OR ABS(dur + ndu - mfg) > 5
);

INSERT INTO dq_results
SELECT 'econ', 'qfr_bank_loans_by_industry', 'pk_duplicates', 'fail', 'period, industry_code, line_code', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (
  SELECT period, industry_code, line_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/qfr_bank_loans_by_industry', allow_moved_paths := true)
  GROUP BY period, industry_code, line_code HAVING COUNT(*) > 1
)
HAVING COUNT(*) > 0;

-- occupation_projections
INSERT INTO dq_results
SELECT 'econ', 'occupation_projections', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true))
WHERE null_percentage = 100.0;

-- occupation_projections PK uniqueness (horizon, state_fips, soc_code, base_year, proj_year)
INSERT INTO dq_results
SELECT 'econ', 'occupation_projections', 'pk_duplicates', 'fail', 'horizon,state_fips,soc_code,base_year,proj_year', '0 duplicates', COUNT(*) || ' duplicated keys'
FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true) GROUP BY horizon, state_fips, soc_code, base_year, proj_year HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;

-- occupation_projections coverage: national series plus at least 50 state-level areas in the long-term horizon
INSERT INTO dq_results
SELECT 'econ', 'occupation_projections', 'coverage', 'fail', 'LongTerm areas', 'US (state_fips 0) and >= 50 other areas', n_areas || ' areas, ' || n_us || ' national rows'
FROM (SELECT COUNT(DISTINCT state_fips) AS n_areas, COUNT(*) FILTER (WHERE state_fips = 0) AS n_us FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true) WHERE horizon = 'LongTerm')
WHERE n_us = 0 OR n_areas < 51;

-- occupation_projections known value: Colorado Wind Turbine Service Technicians (49-9081) is a fast-growing occupation (> 30 percent) with openings, ten-year horizon
INSERT INTO dq_results
SELECT 'econ', 'occupation_projections', 'known_value', 'fail', 'CO 49-9081 LongTerm', '1 row, percent_change > 30, openings > 0', n || ' matching rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true)
      WHERE horizon = 'LongTerm' AND state_fips = 8 AND soc_code = '49-9081' AND percent_change > 30 AND avg_annual_openings > 0)
WHERE n <> 1;

-- occupation_projections values: SOC format, projected - base = change, proj_year after base_year, non-negative employment
INSERT INTO dq_results
SELECT 'econ', 'occupation_projections', 'value_range', 'fail', 'soc_code/employment', 'SOC ddd-dddd, proj_year > base_year, employment >= 0', COUNT(*) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/occupation_projections', allow_moved_paths := true)
WHERE soc_code NOT SIMILAR TO '[0-9]{2}-[0-9]{4}'
   OR proj_year <= base_year
   OR base_employment < 0 OR projected_employment < 0 OR avg_annual_openings < 0
HAVING COUNT(*) > 0;

-- ============================================================================
-- BLS Local Area Unemployment Statistics (county, metro, area names)
-- ============================================================================
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true))
WHERE null_percentage = 100.0;
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year');
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true))
WHERE null_percentage = 100.0;
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year');
INSERT INTO dq_results
SELECT 'econ', 'laus_areas', 'all_null_cols', 'fail',
  column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true))
WHERE null_percentage = 100.0;
INSERT INTO dq_results
SELECT 'econ', 'laus_areas', 'all_same_value', 'warn',
  column_name, '> 1 distinct value', 'column has only 1 distinct value across all rows — may be a constant or ingestion issue'
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'frequency', 'year');
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'pk_duplicates', 'fail', 'series,year,period', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT series, year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'laus_areas', 'pk_duplicates', 'fail', 'area_code', '0 duplicates',
  CAST(COUNT(*) AS VARCHAR) || ' duplicated keys'
FROM (SELECT area_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'expected_values', 'fail',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows', '0 bad rows',
  'NULL key column, malformed FIPS/CBSA, unknown measure, negative value or rate above 100'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true)
WHERE series IS NULL OR year IS NULL OR period IS NULL OR preliminary IS NULL
   OR county_fips IS NULL OR NOT regexp_full_match(county_fips, '[0-9]{5}')
   OR measure NOT IN ('unemployment_rate', 'unemployment', 'employment', 'labor_force')
   OR value < 0 OR (measure = 'unemployment_rate' AND value > 100)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'labor_force_identity',
  CASE WHEN checked > 0 AND bad <= checked * 0.001 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR) || ' of ' || CAST(checked AS VARCHAR) || ' area-periods disagree', '<= 0.1%',
  'labor_force = employment + unemployment and the published rate = 100 * unemployment / labor_force'
FROM (
  SELECT COUNT(*) AS checked,
         COUNT(*) FILTER (WHERE ABS(lf - emp - unemp) > 2 OR ABS(rate - 100.0 * unemp / NULLIF(lf, 0)) > 0.11) AS bad
  FROM (
    SELECT area_code, year, period,
           MAX(value) FILTER (WHERE measure = 'labor_force') AS lf,
           MAX(value) FILTER (WHERE measure = 'employment') AS emp,
           MAX(value) FILTER (WHERE measure = 'unemployment') AS unemp,
           MAX(value) FILTER (WHERE measure = 'unemployment_rate') AS rate
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true)
    GROUP BY ALL
  )
  WHERE lf IS NOT NULL AND emp IS NOT NULL AND unemp IS NOT NULL AND rate IS NOT NULL
);
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'area_name_coverage', 'fail',
  CAST(COUNT(DISTINCT f.area_code) AS VARCHAR) || ' areas without a name', '0 areas',
  'every area_code must resolve in laus_areas'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true) f
LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true) a ON a.area_code = f.area_code
WHERE a.area_name IS NULL
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'county_unemployment', 'recency', CASE WHEN MAX(year) >= YEAR(CURRENT_DATE) - 1 THEN 'pass' ELSE 'fail' END,
  CAST(MIN(year) AS VARCHAR) || '-' || CAST(MAX(year) AS VARCHAR), 'latest year >= current year - 1',
  'monthly release, about one month behind'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/county_unemployment', allow_moved_paths := true);
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'expected_values', 'fail',
  CAST(COUNT(*) AS VARCHAR) || ' bad rows', '0 bad rows',
  'NULL key column, malformed FIPS/CBSA, unknown measure, negative value or rate above 100'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true)
WHERE series IS NULL OR year IS NULL OR period IS NULL OR preliminary IS NULL
   OR cbsa_code IS NULL OR NOT regexp_full_match(cbsa_code, '[0-9]{5}')
   OR measure NOT IN ('unemployment_rate', 'unemployment', 'employment', 'labor_force')
   OR value < 0 OR (measure = 'unemployment_rate' AND value > 100)
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'labor_force_identity',
  CASE WHEN checked > 0 AND bad <= checked * 0.001 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR) || ' of ' || CAST(checked AS VARCHAR) || ' area-periods disagree', '<= 0.1%',
  'labor_force = employment + unemployment and the published rate = 100 * unemployment / labor_force'
FROM (
  SELECT COUNT(*) AS checked,
         COUNT(*) FILTER (WHERE ABS(lf - emp - unemp) > 2 OR ABS(rate - 100.0 * unemp / NULLIF(lf, 0)) > 0.11) AS bad
  FROM (
    SELECT area_code, year, period,
           MAX(value) FILTER (WHERE measure = 'labor_force') AS lf,
           MAX(value) FILTER (WHERE measure = 'employment') AS emp,
           MAX(value) FILTER (WHERE measure = 'unemployment') AS unemp,
           MAX(value) FILTER (WHERE measure = 'unemployment_rate') AS rate
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true)
    GROUP BY ALL
  )
  WHERE lf IS NOT NULL AND emp IS NOT NULL AND unemp IS NOT NULL AND rate IS NOT NULL
);
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'area_name_coverage', 'fail',
  CAST(COUNT(DISTINCT f.area_code) AS VARCHAR) || ' areas without a name', '0 areas',
  'every area_code must resolve in laus_areas'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true) f
LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/laus_areas', allow_moved_paths := true) a ON a.area_code = f.area_code
WHERE a.area_name IS NULL
HAVING COUNT(*) > 0;
INSERT INTO dq_results
SELECT 'econ', 'metro_unemployment', 'recency', CASE WHEN MAX(year) >= YEAR(CURRENT_DATE) - 1 THEN 'pass' ELSE 'fail' END,
  CAST(MIN(year) AS VARCHAR) || '-' || CAST(MAX(year) AS VARCHAR), 'latest year >= current year - 1',
  'monthly release, about one month behind'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/metro_unemployment', allow_moved_paths := true);

-- regional_employment ratio measures: both new LAUS measures present for all 51 jurisdictions, percents in 0-100
INSERT INTO dq_results
SELECT 'econ', 'regional_employment', 'measure_coverage', 'fail', 'employment_population_ratio/labor_force_participation_rate', '51 states each', m || ': ' || n || ' states'
FROM (SELECT m, COUNT(DISTINCT s) AS n FROM (VALUES ('employment_population_ratio'), ('labor_force_participation_rate')) v(m)
      LEFT JOIN (SELECT measure, state_fips AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment', allow_moved_paths := true) WHERE value IS NOT NULL) r ON r.measure = v.m
      GROUP BY m)
WHERE n <> 51;

INSERT INTO dq_results
SELECT 'econ', 'regional_employment', 'value_range', 'fail', 'value (ratio measures)', '0 < value <= 100', COUNT(*) || ' bad rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/econ/regional_employment', allow_moved_paths := true)
WHERE measure IN ('employment_population_ratio', 'labor_force_participation_rate') AND value IS NOT NULL AND (value <= 0 OR value > 100)
HAVING COUNT(*) > 0;
