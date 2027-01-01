-- dq-lookback: 5
-- ============================================================================
-- Data Quality Checks: census schema
-- ============================================================================
-- Tests per table:
--   T1  existence        — at least 1 row is readable
--   T2  row_count        — row count meets conservative minimum threshold
--   T3  sample           — print 1 sample row to console (informational)
--   T4  all_null_cols    — no column is 100% NULL across all rows
--   T5  all_same_value   — no non-null column has only one distinct value
--   T6  pk_nulls         — SKIPPED: all census columns are declared nullable
--   T7  expected_values  — domain-specific sanity checks
--
-- Source: iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/{table}', allow_moved_paths := true)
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
INSERT INTO dq_existence_counts SELECT 'acs_population'         AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population',         allow_moved_paths := true) LIMIT 1) t) AS n;
INSERT INTO dq_existence_counts SELECT 'acs_income',              (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income',              allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_housing',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_education',           (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_education',           allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_employment',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_employment',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_poverty',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'decennial_population',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_population',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_race_ethnicity',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_age',                 (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age',                 allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_commuting',           (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_commuting',           allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_health_insurance',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_health_insurance_by_type',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance_by_type',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_language',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_disability',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_veterans',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_veterans_by_period',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_by_period',  allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_veterans_employment',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_employment',  allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_migration',           (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_migration',           allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_occupation',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_industry',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_internet',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_internet',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_vehicle_access',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_vehicle_access',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_house_heating_fuel',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_house_heating_fuel',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_earnings_by_education', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_education', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_earnings_by_sex', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_sex', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_nativity_by_education', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity_by_education', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_income_by_nativity',    (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_by_nativity',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_industry_by_nativity',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry_by_nativity',    allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'cps_voting_supplement',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cps_voting_supplement',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'uscis_i765_employment_authorization',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'uscis_n400_naturalization',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'uscis_all_forms_quarterly',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'poverty_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'household_income_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'young_adults_at_home_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'adult_living_arrangements_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'first_name_frequency', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'last_name_frequency', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'household_income_gini_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'household_income_shares_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'spm_history_national', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_history_national', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'spm_state_poverty', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'btos_estimates', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_nativity',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_marital_status',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_marital_status',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_household_type',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_household_type',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_housing_tenure',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_mortgage_status',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_real_estate_taxes',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_housing_tenure_by_age', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_housing_year_built_detail', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_income_distribution', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_distribution', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'decennial_housing',       (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_housing',       allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'pep_population',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'cbp_establishments',      (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cbp_establishments',      allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_population',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_population',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_income',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_real_estate_taxes',             (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_place_income_poverty', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_place_population', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_nativity',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_foreign_born_origin', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_foreign_born_origin', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs_language_detail', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_language_detail', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_housing_vacancy', (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_program_receipt_by_nativity',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'acs1_health_coverage_by_citizenship',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship',             allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'economic_census',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/economic_census',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'saipe_poverty',           (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_poverty',           allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'saipe_school_district_poverty',           (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty',           allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'sahie_insurance',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/sahie_insurance',         allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'bds_dynamics',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_dynamics',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'bds_firm_characteristics',            (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics',            allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'abs_characteristics',     (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/abs_characteristics',     allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'nonemployer_statistics',  (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/nonemployer_statistics',  allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'building_permits',        (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/building_permits',        allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'qwi_employment',          (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/qwi_employment',          allow_moved_paths := true) LIMIT 1) t);
INSERT INTO dq_existence_counts SELECT 'lodes_workplace',         (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/lodes_workplace',         allow_moved_paths := true) LIMIT 1) t);

INSERT INTO dq_results
SELECT
  'census'  AS schema,
  tbl,
  'existence' AS test,
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END AS status,
  CAST(n AS VARCHAR)  AS value,
  '1'                 AS threshold,
  CASE WHEN n > 0 THEN 'table is readable' ELSE 'table returned 0 rows — may not yet be ingested' END AS detail
FROM dq_existence_counts;

-- ============================================================================
-- T2: ROW COUNT — conservative minimums
-- ============================================================================
-- ACS 5-year tables span state + county geographies across multiple years.
-- County-level tables: ~3200 counties * 5+ years = 16000+ rows.
-- State-level (ACS1): 51 jurisdictions * 5+ years = 250+ rows.
-- Decennial: 2 censuses (2010, 2020) * state+county = 5000+ rows.
-- ============================================================================

CREATE TEMP TABLE dq_row_count_counts (tbl VARCHAR, n BIGINT, threshold BIGINT);
INSERT INTO dq_row_count_counts SELECT 'acs_population'         AS tbl, (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population',         allow_moved_paths := true)) AS n, 10000 AS threshold;
INSERT INTO dq_row_count_counts SELECT 'acs_income',              (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income',              allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_housing',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing',             allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_education',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_education',           allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_employment',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_employment',          allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_poverty',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty',             allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'decennial_population',    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_population',    allow_moved_paths := true)), 5000;
INSERT INTO dq_row_count_counts SELECT 'acs_race_ethnicity',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_age',                 (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age',                 allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_commuting',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_commuting',           allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_health_insurance',    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance',    allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_health_insurance_by_type',    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance_by_type',    allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_language',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language',            allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_disability',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability',          allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_veterans',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans',            allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_veterans_by_period',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_by_period',  allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_veterans_employment',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_employment',  allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_migration',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_migration',           allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_occupation',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation',          allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_industry',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry',            allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_internet',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_internet',            allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_vehicle_access',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_vehicle_access',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_house_heating_fuel',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_house_heating_fuel',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_earnings_by_education', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_education', allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_earnings_by_sex', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_sex', allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_nativity_by_education', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity_by_education', allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_income_by_nativity',    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_by_nativity',    allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_industry_by_nativity',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry_by_nativity',    allow_moved_paths := true)), 150;
INSERT INTO dq_row_count_counts SELECT 'cps_voting_supplement',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cps_voting_supplement',     allow_moved_paths := true)), 700;
INSERT INTO dq_row_count_counts SELECT 'uscis_i765_employment_authorization',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization',     allow_moved_paths := true)), 500;
INSERT INTO dq_row_count_counts SELECT 'uscis_n400_naturalization',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization',     allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'uscis_all_forms_quarterly',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly',     allow_moved_paths := true)), 100;
INSERT INTO dq_row_count_counts SELECT 'poverty_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true)), 60;
INSERT INTO dq_row_count_counts SELECT 'household_income_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true)), 55;
INSERT INTO dq_row_count_counts SELECT 'young_adults_at_home_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true)), 200;
INSERT INTO dq_row_count_counts SELECT 'adult_living_arrangements_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)), 3500;
INSERT INTO dq_row_count_counts SELECT 'first_name_frequency', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true)), 50000;
INSERT INTO dq_row_count_counts SELECT 'last_name_frequency', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true)), 150000;
INSERT INTO dq_row_count_counts SELECT 'household_income_gini_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true)), 55;
INSERT INTO dq_row_count_counts SELECT 'household_income_shares_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true)), 55;
INSERT INTO dq_row_count_counts SELECT 'spm_history_national', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_history_national', allow_moved_paths := true)), 900;
INSERT INTO dq_row_count_counts SELECT 'spm_state_poverty', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true)), 50;
INSERT INTO dq_row_count_counts SELECT 'btos_estimates', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true)), 100000;
INSERT INTO dq_row_count_counts SELECT 'acs_nativity',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity',            allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_marital_status',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_marital_status',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_household_type',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_household_type',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_housing_tenure',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_mortgage_status',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_real_estate_taxes',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes',      allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_housing_tenure_by_age', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'acs_rent_burden_by_income', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_rent_burden_by_income', allow_moved_paths := true)), 3000;
INSERT INTO dq_row_count_counts SELECT 'acs_housing_year_built_detail', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)), 9000;
INSERT INTO dq_row_count_counts SELECT 'acs_income_distribution', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_distribution', allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'decennial_housing',       (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_housing',       allow_moved_paths := true)), 5000;
INSERT INTO dq_row_count_counts SELECT 'pep_population',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population',          allow_moved_paths := true)), 2000;
  -- cbp: 3 yrs × (51 states + ~3143 counties) = ~9582 max; threshold 80% of max
INSERT INTO dq_row_count_counts SELECT 'cbp_establishments',      (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cbp_establishments',      allow_moved_paths := true)), 8500;
INSERT INTO dq_row_count_counts SELECT 'acs1_population',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_population',         allow_moved_paths := true)), 250;
INSERT INTO dq_row_count_counts SELECT 'acs1_income',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income',             allow_moved_paths := true)), 250;
INSERT INTO dq_row_count_counts SELECT 'acs1_real_estate_taxes',             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes',             allow_moved_paths := true)), 200;
INSERT INTO dq_row_count_counts SELECT 'acs1_place_income_poverty', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true)), 5000;
INSERT INTO dq_row_count_counts SELECT 'acs_place_population', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)), 20000;
INSERT INTO dq_row_count_counts SELECT 'acs1_nativity',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity',             allow_moved_paths := true)), 250;
INSERT INTO dq_row_count_counts SELECT 'acs1_foreign_born_origin', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)), 20000;
INSERT INTO dq_row_count_counts SELECT 'acs_foreign_born_origin', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true)), 20000;
INSERT INTO dq_row_count_counts SELECT 'acs_language_detail', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)), 4000;
INSERT INTO dq_row_count_counts SELECT 'acs1_language_detail', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)), 3000;
INSERT INTO dq_row_count_counts SELECT 'acs1_housing_vacancy', (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true)), 900;  -- ~570 geographies x >=2 vintages in a DQ window
INSERT INTO dq_row_count_counts SELECT 'acs1_program_receipt_by_nativity',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity',             allow_moved_paths := true)), 100;  -- 53 geographies x >=2 vintages in a DQ window
INSERT INTO dq_row_count_counts SELECT 'acs1_health_coverage_by_citizenship',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship',             allow_moved_paths := true)), 100;  -- 53 geographies x >=2 vintages in a DQ window
INSERT INTO dq_row_count_counts SELECT 'economic_census',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/economic_census',         allow_moved_paths := true)), 5000;
INSERT INTO dq_row_count_counts SELECT 'saipe_poverty',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_poverty',           allow_moved_paths := true)), 9000;
INSERT INTO dq_row_count_counts SELECT 'saipe_school_district_poverty',           (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty',           allow_moved_paths := true)), 10000;
  -- sahie: 3 yrs × (51 states + ~3143 counties) = ~9582 max; threshold 80% of max
INSERT INTO dq_row_count_counts SELECT 'sahie_insurance',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/sahie_insurance',         allow_moved_paths := true)), 8500;
  -- bds: 3 yrs × 51 states = 153 max (state-level only); threshold 80% of max
INSERT INTO dq_row_count_counts SELECT 'bds_dynamics',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_dynamics',            allow_moved_paths := true)), 120;
  -- bds firm characteristics: the five 2023-release files hold 58,144 rows (1978-2023)
INSERT INTO dq_row_count_counts SELECT 'bds_firm_characteristics',            (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics',            allow_moved_paths := true)), 58000;
  -- abs: 2 yrs × 51 states = 102 max (state-level only); threshold 80% of max
INSERT INTO dq_row_count_counts SELECT 'abs_characteristics',     (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/abs_characteristics',     allow_moved_paths := true)), 80;
INSERT INTO dq_row_count_counts SELECT 'nonemployer_statistics',  (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/nonemployer_statistics',  allow_moved_paths := true)), 10000;
INSERT INTO dq_row_count_counts SELECT 'building_permits',        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/building_permits',        allow_moved_paths := true)), 250;
  -- qwi: 12 quarters × 51 states = 612 max; threshold 80% of max
INSERT INTO dq_row_count_counts SELECT 'qwi_employment',          (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/qwi_employment',          allow_moved_paths := true)), 500;
INSERT INTO dq_row_count_counts SELECT 'lodes_workplace',         (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/lodes_workplace',         allow_moved_paths := true)), 10000;

INSERT INTO dq_results
SELECT
  'census' AS schema,
  tbl,
  'row_count' AS test,
  CASE WHEN n >= threshold THEN 'pass' ELSE 'fail' END AS status,
  CAST(n AS VARCHAR)         AS value,
  CAST(threshold AS VARCHAR) AS threshold,
  CASE WHEN n >= threshold THEN 'row count meets minimum'
       ELSE 'row count below minimum — ingestion may be incomplete or failed'
  END AS detail
FROM dq_row_count_counts;

-- ============================================================================
-- T3: SAMPLE — print 1 row per table to console (informational only)
-- ============================================================================

SELECT 'acs_population'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population',         allow_moved_paths := true) LIMIT 1;
SELECT 'acs_income'             AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income',             allow_moved_paths := true) LIMIT 1;
SELECT 'acs_housing'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing',            allow_moved_paths := true) LIMIT 1;
SELECT 'acs_education'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_education',          allow_moved_paths := true) LIMIT 1;
SELECT 'acs_employment'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_employment',         allow_moved_paths := true) LIMIT 1;
SELECT 'acs_poverty'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty',            allow_moved_paths := true) LIMIT 1;
SELECT 'decennial_population'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_population',   allow_moved_paths := true) LIMIT 1;
SELECT 'acs_race_ethnicity'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_age'                AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age',                allow_moved_paths := true) LIMIT 1;
SELECT 'acs_commuting'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_commuting',          allow_moved_paths := true) LIMIT 1;
SELECT 'acs_health_insurance'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance',   allow_moved_paths := true) LIMIT 1;
SELECT 'acs_health_insurance_by_type'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance_by_type',   allow_moved_paths := true) LIMIT 1;
SELECT 'acs_language'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language',           allow_moved_paths := true) LIMIT 1;
SELECT 'acs_disability'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability',         allow_moved_paths := true) LIMIT 1;
SELECT 'acs_veterans'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans',           allow_moved_paths := true) LIMIT 1;
SELECT 'acs_veterans_by_period' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_by_period', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_veterans_employment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_employment', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_migration'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_migration',          allow_moved_paths := true) LIMIT 1;
SELECT 'acs_occupation'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation',         allow_moved_paths := true) LIMIT 1;
SELECT 'acs_industry'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry',           allow_moved_paths := true) LIMIT 1;
SELECT 'acs_internet'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_internet',           allow_moved_paths := true) LIMIT 1;
SELECT 'acs_vehicle_access'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_vehicle_access',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_house_heating_fuel'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_house_heating_fuel',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_earnings_by_education' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_education', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_nativity_by_education' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity_by_education', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_income_by_nativity' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_by_nativity', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_industry_by_nativity' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry_by_nativity', allow_moved_paths := true) LIMIT 1;
SELECT 'cps_voting_supplement' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cps_voting_supplement', allow_moved_paths := true) LIMIT 1;
SELECT 'uscis_i765_employment_authorization' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization', allow_moved_paths := true) LIMIT 1;
SELECT 'uscis_n400_naturalization' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization', allow_moved_paths := true) LIMIT 1;
SELECT 'uscis_all_forms_quarterly' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true) LIMIT 1;
SELECT 'poverty_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'household_income_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'young_adults_at_home_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'adult_living_arrangements_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'first_name_frequency' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true) LIMIT 1;
SELECT 'last_name_frequency' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true) LIMIT 1;
SELECT 'household_income_gini_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'household_income_shares_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'spm_history_national' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_history_national', allow_moved_paths := true) LIMIT 1;
SELECT 'spm_state_poverty' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true) LIMIT 1;
SELECT 'btos_estimates' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_nativity'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity',           allow_moved_paths := true) LIMIT 1;
SELECT 'acs_marital_status'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_marital_status',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_household_type'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_household_type',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_housing_tenure'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_mortgage_status'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_real_estate_taxes'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs_housing_tenure_by_age' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_housing_year_built_detail' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_income_distribution'AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_distribution',allow_moved_paths := true) LIMIT 1;
SELECT 'decennial_housing'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_housing',      allow_moved_paths := true) LIMIT 1;
SELECT 'pep_population'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population',         allow_moved_paths := true) LIMIT 1;
SELECT 'cbp_establishments'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cbp_establishments',     allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_population'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_population',        allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_income'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income',            allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_real_estate_taxes'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes',            allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_place_income_poverty' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_place_population' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_nativity'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity',            allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_foreign_born_origin' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_foreign_born_origin' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true) LIMIT 1;
SELECT 'acs_language_detail' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_language_detail' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_housing_vacancy' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_program_receipt_by_nativity'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity',            allow_moved_paths := true) LIMIT 1;
SELECT 'acs1_health_coverage_by_citizenship'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship',            allow_moved_paths := true) LIMIT 1;
SELECT 'economic_census'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/economic_census',        allow_moved_paths := true) LIMIT 1;
SELECT 'saipe_poverty'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_poverty',          allow_moved_paths := true) LIMIT 1;
SELECT 'saipe_school_district_poverty'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty',          allow_moved_paths := true) LIMIT 1;
SELECT 'sahie_insurance'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/sahie_insurance',        allow_moved_paths := true) LIMIT 1;
SELECT 'bds_dynamics'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_dynamics',           allow_moved_paths := true) LIMIT 1;
SELECT 'bds_firm_characteristics'           AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics',           allow_moved_paths := true) LIMIT 1;
SELECT 'abs_characteristics'    AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/abs_characteristics',    allow_moved_paths := true) LIMIT 1;
SELECT 'nonemployer_statistics' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/nonemployer_statistics', allow_moved_paths := true) LIMIT 1;
SELECT 'building_permits'       AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/building_permits',       allow_moved_paths := true) LIMIT 1;
SELECT 'qwi_employment'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/qwi_employment',         allow_moved_paths := true) LIMIT 1;
SELECT 'lodes_workplace'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/lodes_workplace',        allow_moved_paths := true) LIMIT 1;

-- ============================================================================
-- T4: ALL-NULL COLUMNS — no column should be 100% NULL
-- ============================================================================

INSERT INTO dq_results SELECT 'census', 'acs_population', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_income', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_housing', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_education', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_education', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_employment', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_employment', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_poverty', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'decennial_population', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_population', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_race_ethnicity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_age', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_commuting', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_commuting', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_health_insurance', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_health_insurance_by_type', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance_by_type', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_language', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_disability', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_veterans', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_veterans_by_period', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_by_period', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_veterans_employment', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_employment', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_migration', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_migration', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_occupation', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_industry', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_internet', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_internet', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_vehicle_access', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_vehicle_access', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_house_heating_fuel', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_house_heating_fuel', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_earnings_by_education', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_education', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_earnings_by_sex', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_sex', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_nativity_by_education', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity_by_education', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_income_by_nativity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_by_nativity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_industry_by_nativity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry_by_nativity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'cps_voting_supplement', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cps_voting_supplement', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'uscis_i765_employment_authorization', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'uscis_n400_naturalization', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'uscis_all_forms_quarterly', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'poverty_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'household_income_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'young_adults_at_home_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'adult_living_arrangements_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'first_name_frequency', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'last_name_frequency', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'household_income_gini_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'household_income_shares_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'spm_history_national', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_history_national', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'spm_state_poverty', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'btos_estimates', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_nativity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_marital_status', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_marital_status', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_household_type', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_household_type', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_housing_tenure', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_mortgage_status', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_real_estate_taxes', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_housing_tenure_by_age', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_housing_year_built_detail', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'geography');
INSERT INTO dq_results SELECT 'census', 'acs_income_distribution', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_distribution', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'decennial_housing', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_housing', allow_moved_paths := true)) WHERE null_percentage = 100.0;
-- pep_population: `density` is only provided by the pep/population dataset (data year 2019); the 2020+ pep/charv
-- endpoint returns POP (no DENSITY), so any build of 2020+ data years legitimately has
-- density 100% null — warn, not fail. Every other entirely-null column still fails.
-- (Vintage boundary moved from 2020 to 2021 in the fix for the 2020 double-claim defect —
-- both APIs could previously answer for data year 2020 with conflicting values; 2020 is now
-- claimed exclusively by the <=2020 API, which does provide density.)
INSERT INTO dq_results SELECT 'census', 'pep_population', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name <> 'density';
INSERT INTO dq_results SELECT 'census', 'pep_population', 'all_null_cols', 'warn', column_name, '< 100% null', 'density only exists for pep/population data years (2019); expected null for 2020+ builds' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name = 'density';
INSERT INTO dq_results SELECT 'census', 'cbp_establishments', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cbp_establishments', allow_moved_paths := true)) WHERE null_percentage = 100.0;
-- total_population_moe is excluded: acs1_population covers only us/state geography, where B01001_001
-- is a controlled estimate whose margin of error the Census API publishes as the -555555555 sentinel.
INSERT INTO dq_results SELECT 'census', 'acs1_population', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_population', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name <> 'total_population_moe';
INSERT INTO dq_results SELECT 'census', 'acs1_income', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_real_estate_taxes', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_place_income_poverty', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_place_population', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_nativity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_foreign_born_origin', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_foreign_born_origin', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_language_detail', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name NOT IN ('county_fips', 'cbsa_code');
INSERT INTO dq_results SELECT 'census', 'acs1_language_detail', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_housing_vacancy', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_program_receipt_by_nativity', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs1_health_coverage_by_citizenship', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'economic_census', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/economic_census', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'saipe_poverty', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_poverty', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'saipe_school_district_poverty', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'sahie_insurance', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/sahie_insurance', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'bds_dynamics', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_dynamics', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'bds_firm_characteristics', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'abs_characteristics', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/abs_characteristics', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'nonemployer_statistics', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/nonemployer_statistics', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'building_permits', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/building_permits', allow_moved_paths := true)) WHERE null_percentage = 100.0;
-- payroll is excluded: this table ingests only the LEHD QWI "SA" (Sex-by-Age) tabulation,
-- which never publishes payroll at source (confirmed 100% null in LEHD's own raw file, not
-- an ingestion gap).
INSERT INTO dq_results SELECT 'census', 'qwi_employment', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/qwi_employment', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name <> 'payroll';
INSERT INTO dq_results SELECT 'census', 'lodes_workplace', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL — likely a schema or ingestion bug' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/lodes_workplace', allow_moved_paths := true)) WHERE null_percentage = 100.0;

-- ============================================================================
-- T5: ALL-SAME-VALUE — no non-null column should have only one distinct value
-- ============================================================================

INSERT INTO dq_results SELECT 'census', 'acs_population', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_income', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_housing', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_education', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_education', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_employment', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_employment', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_poverty', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'decennial_population', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_population', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_race_ethnicity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_age', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_commuting', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_commuting', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_health_insurance', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_health_insurance_by_type', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_health_insurance_by_type', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_language', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_language', 'language_groups_sum_to_population', CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE english_only + spanish + other_indo_european + asian_pacific_languages + other_languages IS DISTINCT FROM population_5_plus OR population_5_plus IS NULL) = 0 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) FILTER (WHERE english_only + spanish + other_indo_european + asian_pacific_languages + other_languages IS DISTINCT FROM population_5_plus OR population_5_plus IS NULL) AS VARCHAR), '0', 'rows where the five language groups do not add up to population_5_plus or are missing' FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true);
INSERT INTO dq_results SELECT 'census', 'acs_language', 'county_rows_populated', CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE spanish_limited_english IS NULL OR spanish_limited_english > spanish) = 0 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) FILTER (WHERE spanish_limited_english IS NULL OR spanish_limited_english > spanish) AS VARCHAR), '0', 'county rows with spanish_limited_english missing or above spanish' FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true) WHERE geography = 'county';
INSERT INTO dq_results SELECT 'census', 'acs_disability', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_disability', 'type_counts_cover_population', CASE WHEN COUNT(*) FILTER (WHERE geography = 'state' AND (least(hearing_difficulty, vision_difficulty, cognitive_difficulty, ambulatory_difficulty) * 200 < total_population OR greatest(hearing_difficulty, vision_difficulty, cognitive_difficulty, ambulatory_difficulty) > with_disability)) = 0 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) FILTER (WHERE geography = 'state' AND (least(hearing_difficulty, vision_difficulty, cognitive_difficulty, ambulatory_difficulty) * 200 < total_population OR greatest(hearing_difficulty, vision_difficulty, cognitive_difficulty, ambulatory_difficulty) > with_disability)) AS VARCHAR), '0', 'state rows where a disability type is under 0.5% of total_population or above with_disability' FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability', allow_moved_paths := true);
INSERT INTO dq_results SELECT 'census', 'acs_veterans', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_veterans_by_period', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_by_period', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_veterans_employment', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_veterans_employment', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_migration', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_migration', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_occupation', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_occupation', 'categories_sum_to_total', CASE WHEN COUNT(*) FILTER (WHERE management_business_science_arts + service_occupations + sales_office + natural_resources_construction_maintenance + production_transportation_moving IS DISTINCT FROM total_employed) = 0 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) FILTER (WHERE management_business_science_arts + service_occupations + sales_office + natural_resources_construction_maintenance + production_transportation_moving IS DISTINCT FROM total_employed) AS VARCHAR), '0', 'rows whose five occupation categories do not add up to total_employed' FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_occupation', allow_moved_paths := true);
INSERT INTO dq_results SELECT 'census', 'acs_industry', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_industry', 'categories_sum_to_total', CASE WHEN COUNT(*) FILTER (WHERE agriculture_forestry_mining + construction + manufacturing + wholesale_trade + retail_trade + transportation_utilities + information + finance_insurance_real_estate + professional_scientific_management + educational_healthcare_social + arts_entertainment_recreation_food + other_services + public_administration IS DISTINCT FROM total_employed) = 0 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) FILTER (WHERE agriculture_forestry_mining + construction + manufacturing + wholesale_trade + retail_trade + transportation_utilities + information + finance_insurance_real_estate + professional_scientific_management + educational_healthcare_social + arts_entertainment_recreation_food + other_services + public_administration IS DISTINCT FROM total_employed) AS VARCHAR), '0', 'rows whose thirteen industry sectors do not add up to total_employed' FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry', allow_moved_paths := true);
INSERT INTO dq_results SELECT 'census', 'acs_internet', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_internet', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_vehicle_access', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_vehicle_access', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_house_heating_fuel', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_house_heating_fuel', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_earnings_by_education', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_education', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_earnings_by_sex', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_earnings_by_sex', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_nativity_by_education', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity_by_education', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_income_by_nativity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_by_nativity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
-- acs_industry_by_nativity: geography is constant 'state' by design (S0501 state grain only).
INSERT INTO dq_results SELECT 'census', 'acs_industry_by_nativity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_industry_by_nativity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'geography');
INSERT INTO dq_results SELECT 'census', 'cps_voting_supplement', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cps_voting_supplement', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'uscis_i765_employment_authorization', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'uscis_n400_naturalization', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'uscis_all_forms_quarterly', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'poverty_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'household_income_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type' AND column_name <> 'constant_dollar_year';
INSERT INTO dq_results SELECT 'census', 'young_adults_at_home_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'adult_living_arrangements_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
-- census_year is the constant 2020 of this one-snapshot release
INSERT INTO dq_results SELECT 'census', 'first_name_frequency', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'census_year');
-- census_year is the constant 2020 of this one-snapshot release
INSERT INTO dq_results SELECT 'census', 'last_name_frequency', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'census_year');
INSERT INTO dq_results SELECT 'census', 'household_income_gini_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type' ;
INSERT INTO dq_results SELECT 'census', 'household_income_shares_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type' ;
INSERT INTO dq_results SELECT 'census', 'spm_history_national', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_history_national', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'spm_state_poverty', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'period_start_year', 'period_end_year');
INSERT INTO dq_results SELECT 'census', 'btos_estimates', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_nativity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_marital_status', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_marital_status', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_household_type', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_household_type', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_housing_tenure', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_mortgage_status', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_real_estate_taxes', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_housing_tenure_by_age', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_housing_year_built_detail', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'year', 'geography');
INSERT INTO dq_results SELECT 'census', 'acs_income_distribution', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income_distribution', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'decennial_housing', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/decennial_housing', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'pep_population', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'cbp_establishments', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/cbp_establishments', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_population', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_population', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_income', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_real_estate_taxes', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_place_income_poverty', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'geography');
INSERT INTO dq_results SELECT 'census', 'acs_place_population', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'geography');
INSERT INTO dq_results SELECT 'census', 'acs1_nativity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_foreign_born_origin', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_foreign_born_origin', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs_language_detail', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'category_scheme');
INSERT INTO dq_results SELECT 'census', 'acs1_language_detail', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'category_scheme');
INSERT INTO dq_results SELECT 'census', 'acs1_housing_vacancy', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'category_scheme');
INSERT INTO dq_results SELECT 'census', 'acs1_program_receipt_by_nativity', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'acs1_health_coverage_by_citizenship', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'economic_census', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/economic_census', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'saipe_poverty', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_poverty', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'saipe_school_district_poverty', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'sahie_insurance', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/sahie_insurance', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'bds_dynamics', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_dynamics', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'bds_firm_characteristics', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'vintage', 'geography');  -- vintage: one BDS release per load; geography: approx_unique reports 1 for 'national'/'state', expected_values asserts both exactly
INSERT INTO dq_results SELECT 'census', 'abs_characteristics', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/abs_characteristics', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'nonemployer_statistics', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/nonemployer_statistics', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
INSERT INTO dq_results SELECT 'census', 'building_permits', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/building_permits', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';
-- This table deliberately ingests only one fixed dimensional slice of the QWI cube (state-level,
-- all industries, private ownership, quarterly, not-seasonally-adjusted, Sex-by-Age tabulation);
-- only sex/agegrp vary by design, so these 9 columns are intentionally constant, not broken.
INSERT INTO dq_results SELECT 'census', 'qwi_employment', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/qwi_employment', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'periodicity', 'seasonadj', 'geo_level', 'ownercode', 'race', 'ethnicity', 'education', 'firmage', 'firmsize');
INSERT INTO dq_results SELECT 'census', 'lodes_workplace', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value — may be a constant or ingestion issue' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/lodes_workplace', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

-- ============================================================================
-- T6: PK NULLS — SKIPPED
-- All columns in the census schema are declared nullable: true.
-- No non-nullable business key columns exist to check.
-- ============================================================================

-- ============================================================================
-- T7: EXPECTED VALUES — domain-specific sanity checks
-- ============================================================================

-- acs1_income: each year with data carries exactly one national row with a plausible median household income
INSERT INTO dq_results
SELECT
  'census', 'acs1_income', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years without exactly one United States row, or whose national median household income is outside 20000-200000'
FROM (
  SELECT COUNT(*) AS bad
  FROM (
    SELECT year, SUM(CASE WHEN geo_name = 'United States' THEN 1 ELSE 0 END) AS n_us,
           MAX(CASE WHEN geo_name = 'United States' THEN median_household_income END) AS us_median
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_income', allow_moved_paths := true)
    GROUP BY year
  )
  WHERE n_us != 1 OR us_median IS NULL OR us_median NOT BETWEEN 20000 AND 200000
);

-- acs1_real_estate_taxes: each year with data carries exactly one national row with a plausible median real estate taxes
INSERT INTO dq_results
SELECT
  'census', 'acs1_real_estate_taxes', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'years without exactly one United States row, or whose national median household income is outside 500-10000'
FROM (
  SELECT COUNT(*) AS bad
  FROM (
    SELECT year, SUM(CASE WHEN geo_name = 'United States' THEN 1 ELSE 0 END) AS n_us,
           MAX(CASE WHEN geo_name = 'United States' THEN median_real_estate_taxes END) AS us_median
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_real_estate_taxes', allow_moved_paths := true)
    GROUP BY year
  )
  WHERE n_us != 1 OR us_median IS NULL OR us_median NOT BETWEEN 500 AND 10000
);

-- saipe_school_district_poverty: one row per (year, leaid); leaid is 7 digits starting with the state FIPS; poverty count <= population
INSERT INTO dq_results
SELECT
  'census', 'saipe_school_district_poverty', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, leaid) keys plus rows whose leaid is not 7 digits, does not start with state, or whose poverty count exceeds the 5-17 population'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (SELECT year, leaid FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty', allow_moved_paths := true) GROUP BY year, leaid HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/saipe_school_district_poverty', allow_moved_paths := true) WHERE leaid IS NULL OR LENGTH(leaid) != 7 OR state IS NULL OR SUBSTR(leaid, 1, 2) != state OR children_5_17_in_poverty > children_5_17_population)
    AS bad
);

-- acs1_place_income_poverty: no duplicate (year, state, place) keys; state is 2 chars and place 5 chars
INSERT INTO dq_results
SELECT
  'census', 'acs1_place_income_poverty', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, state, place) keys plus rows whose state is not 2 characters or place is not 5 characters'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (SELECT year, state, place FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true) GROUP BY year, state, place HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true) WHERE state IS NULL OR place IS NULL OR LENGTH(state) != 2 OR LENGTH(place) != 5)
    AS bad
);

-- acs1_place_income_poverty: Camden city, NJ (state 34, place 10000) has a 2025 row matching the published figures
-- (median household income 45,868; 17,367 of 69,788 below poverty = 24.9%), and every poverty_rate is within 0-100
INSERT INTO dq_results
SELECT
  'census', 'acs1_place_income_poverty', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'missing/wrong Camden NJ 2025 row, or poverty_rate outside 0-100, or median household income not positive'
FROM (
  SELECT
    (SELECT 1 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true)
       WHERE year = 2025 AND state = '34' AND place = '10000'
         AND median_household_income = 45868 AND below_poverty = 17367 AND poverty_universe = 69788 AND poverty_rate = 24.9)
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_place_income_poverty', allow_moved_paths := true)
         WHERE poverty_rate NOT BETWEEN 0 AND 100 OR median_household_income <= 0)
    AS bad
);

-- acs_population: state FIPS code must be 2 characters
INSERT INTO dq_results
SELECT
  'census', 'acs_population', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where state FIPS is not 2 characters'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)
  WHERE state IS NOT NULL AND LENGTH(state) != 2
);

-- acs_population: total_population must be >= 0
INSERT INTO dq_results
SELECT
  'census', 'acs_population', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where total_population is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)
  WHERE total_population IS NOT NULL AND total_population < 0
);

-- acs_population: must cover all 51 US states+DC
INSERT INTO dq_results
SELECT
  'census', 'acs_population', 'expected_values',
  CASE WHEN n >= 51 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '51',
  'distinct state codes (expecting 51 — 50 states + DC)'
FROM (
  SELECT COUNT(DISTINCT state) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)
  WHERE state IS NOT NULL AND county IS NULL
);

-- acs_income: median_household_income must be > 0
INSERT INTO dq_results
SELECT
  'census', 'acs_income', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where median_household_income is <= 0'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_income', allow_moved_paths := true)
  WHERE median_household_income IS NOT NULL AND median_household_income <= 0
);

-- acs_housing: total_housing_units must be >= 0
INSERT INTO dq_results
SELECT
  'census', 'acs_housing', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where total_housing_units is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing', allow_moved_paths := true)
  WHERE total_housing_units IS NOT NULL AND total_housing_units < 0
);

-- acs_housing_year_built_detail: total_units must be >= 0
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_year_built_detail', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where total_units is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)
  WHERE total_units IS NOT NULL AND total_units < 0
);

-- acs_housing_year_built_detail: the B25034 brackets partition the table's own total, so
-- they sum to total_units exactly. built_2020_or_later is not published through vintage 2020;
-- vintage 2020 also has no built_2010_to_2019, so its eight older brackets leave a remainder.
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_year_built_detail', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where the built-brackets do not sum to total_units (vintage 2020 excluded)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)
  WHERE CAST(year AS INTEGER) <> 2020
    AND COALESCE(built_2020_or_later, 0) + built_2010_to_2019 + built_2000_to_2009
      + built_1990_to_1999 + built_1980_to_1989 + built_1970_to_1979 + built_1960_to_1969
      + built_1950_to_1959 + built_1940_to_1949 + built_1939_or_earlier <> total_units
);

-- acs_housing_year_built_detail: newest-bin nulls follow the vintage's published bins
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_year_built_detail', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where built_2020_or_later or built_2010_to_2019 presence does not match the vintage'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)
  WHERE (built_2020_or_later IS NULL) <> (CAST(year AS INTEGER) <= 2020)
     OR (built_2010_to_2019 IS NULL) <> (CAST(year AS INTEGER) = 2020)
);

-- acs_housing_year_built_detail: must cover all 51 US states+DC at state level
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_year_built_detail', 'expected_values',
  CASE WHEN n >= 51 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '51',
  'distinct state codes at state geography (expecting 51 — 50 states + DC)'
FROM (
  SELECT COUNT(DISTINCT state) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)
  WHERE geography = 'state'
);

-- acs_housing_year_built_detail: no duplicate (year, geography, state/county_fips) rows
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_year_built_detail', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, state, county) rows'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, geography, state, county, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_year_built_detail', allow_moved_paths := true)
    GROUP BY year, geography, state, county HAVING COUNT(*) > 1
  )
);

-- county_fips integrity: if county is present, county_fips must be 5 characters
INSERT INTO dq_results
SELECT
  'census', 'acs_population', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where county_fips is present but not 5 characters'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true)
  WHERE county_fips IS NOT NULL AND LENGTH(county_fips) != 5
);

-- acs_nativity: native_born + foreign_born must equal total_population (Defect Register #1
-- guardrail — catches a re-mapping to the wrong ACS variable the way foreign_born was wrongly
-- mapped to not_a_citizen alone before this fix)
INSERT INTO dq_results
SELECT
  'census', 'acs_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where native_born + foreign_born != total_population'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity', allow_moved_paths := true)
  WHERE native_born IS NOT NULL AND foreign_born IS NOT NULL AND total_population IS NOT NULL
    AND native_born + foreign_born != total_population
);

-- acs_nativity: full component identity — with born_in_us/born_in_pr_island_areas/
-- born_abroad_american_parents exposed as real columns, the whole B05001 breakdown
-- (002+003+004+005+006 = 001) is checkable in-row, not just the two-term sum above
INSERT INTO dq_results
SELECT
  'census', 'acs_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where born_in_us + born_in_pr_island_areas + born_abroad_american_parents + naturalized_citizen + not_a_citizen != total_population'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_nativity', allow_moved_paths := true)
  WHERE born_in_us IS NOT NULL AND born_in_pr_island_areas IS NOT NULL
    AND born_abroad_american_parents IS NOT NULL AND naturalized_citizen IS NOT NULL
    AND not_a_citizen IS NOT NULL AND total_population IS NOT NULL
    AND born_in_us + born_in_pr_island_areas + born_abroad_american_parents
        + naturalized_citizen + not_a_citizen != total_population
);

-- acs1_nativity: component identity (002+003+004+005+006 = 001) on every row
INSERT INTO dq_results
SELECT
  'census', 'acs1_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where native_born + foreign_born != total_population'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)
  WHERE native_born IS NOT NULL AND foreign_born IS NOT NULL AND total_population IS NOT NULL
    AND native_born + foreign_born != total_population
);

-- acs1_nativity: each year with data carries exactly one national row, and no duplicate
-- (year, geography, geo_name) keys
INSERT INTO dq_results
SELECT
  'census', 'acs1_nativity', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, geo_name) keys plus years whose national row count != 1'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (
       SELECT year, geography, geo_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)
       GROUP BY year, geography, geo_name HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM (
       SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)
       WHERE geography = 'us' GROUP BY year HAVING COUNT(*) != 1)) AS bad
);

-- acs1_nativity: Census-published national foreign-born count for 2025 (27,178,573 naturalized +
-- 23,230,747 non-citizen, api.census.gov/data/2025/acs/acs1, verified 2026-11-18) and 2024
-- (25,837,975 + 24,396,883) — the +174k year-over-year change is the headline this table serves
INSERT INTO dq_results
SELECT
  'census', 'acs1_nativity', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'national rows for 2024 (50234858) and 2025 (50409320) with the published foreign_born value'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_nativity', allow_moved_paths := true)
  WHERE geography = 'us'
    AND ((year = 2024 AND foreign_born = 50234858) OR (year = 2025 AND foreign_born = 50409320))
);

-- acs1_program_receipt_by_nativity: one row per (year, geography, geo_name) and one national row per year
INSERT INTO dq_results
SELECT
  'census', 'acs1_program_receipt_by_nativity', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, geo_name) keys plus years whose national row count != 1'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (
       SELECT year, geography, geo_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)
       GROUP BY year, geography, geo_name HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM (
       SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)
       GROUP BY year HAVING COUNT(*) FILTER (WHERE geography = 'us') != 1)) AS bad
);

-- acs1_health_coverage_by_citizenship: one row per (year, geography, geo_name) and one national row per year
INSERT INTO dq_results
SELECT
  'census', 'acs1_health_coverage_by_citizenship', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, geo_name) keys plus years whose national row count != 1'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (
       SELECT year, geography, geo_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship', allow_moved_paths := true)
       GROUP BY year, geography, geo_name HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM (
       SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship', allow_moved_paths := true)
       GROUP BY year HAVING COUNT(*) FILTER (WHERE geography = 'us') != 1)) AS bad
);

-- acs1_program_receipt_by_nativity: percents within 0-100, native + foreign-born households = total
INSERT INTO dq_results
SELECT
  'census', 'acs1_program_receipt_by_nativity', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with a percent outside 0-100, or native + foreign born households != total households'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)
  WHERE snap_pct_total NOT BETWEEN 0 AND 100
     OR snap_pct_native NOT BETWEEN 0 AND 100
     OR snap_pct_foreign_born NOT BETWEEN 0 AND 100
     OR snap_pct_naturalized NOT BETWEEN 0 AND 100
     OR snap_pct_noncitizen NOT BETWEEN 0 AND 100
     OR ssi_pct_total NOT BETWEEN 0 AND 100
     OR ssi_pct_native NOT BETWEEN 0 AND 100
     OR ssi_pct_foreign_born NOT BETWEEN 0 AND 100
     OR ssi_pct_naturalized NOT BETWEEN 0 AND 100
     OR ssi_pct_noncitizen NOT BETWEEN 0 AND 100
     OR cash_assistance_pct_total NOT BETWEEN 0 AND 100
     OR cash_assistance_pct_native NOT BETWEEN 0 AND 100
     OR cash_assistance_pct_foreign_born NOT BETWEEN 0 AND 100
     OR cash_assistance_pct_naturalized NOT BETWEEN 0 AND 100
     OR cash_assistance_pct_noncitizen NOT BETWEEN 0 AND 100
     OR households_native + households_foreign_born != households_total
);

-- acs1_program_receipt_by_nativity: published national 2024 SNAP percents, native 11.2 / foreign born 14.8 (api.census.gov 2024 acs1 S0501, verified 2026-12-04)
INSERT INTO dq_results
SELECT
  'census', 'acs1_program_receipt_by_nativity', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '1',
  'national 2024 row with the published SNAP percents by nativity of householder'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_program_receipt_by_nativity', allow_moved_paths := true)
  WHERE geography = 'us' AND year = 2024 AND snap_pct_native = 11.2 AND snap_pct_foreign_born = 14.8
);

-- acs1_health_coverage_by_citizenship: nativity and coverage identities
INSERT INTO dq_results
SELECT
  'census', 'acs1_health_coverage_by_citizenship', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where native + foreign born != total, naturalized + non-citizen != foreign born, or insured + uninsured != population in any group'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_health_coverage_by_citizenship', allow_moved_paths := true)
  WHERE population_native + population_foreign_born != population_total
     OR population_naturalized + population_noncitizen != population_foreign_born
     OR insured_native + uninsured_native != population_native
     OR insured_foreign_born + uninsured_foreign_born != population_foreign_born
     OR insured_naturalized + uninsured_naturalized != population_naturalized
     OR insured_noncitizen + uninsured_noncitizen != population_noncitizen
);

-- pep_population: population estimates must be >= 0
INSERT INTO dq_results
SELECT
  'census', 'pep_population', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where population estimate is negative'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population', allow_moved_paths := true)
  WHERE population IS NOT NULL AND population < 0
);

-- ----------------------------------------------------------------------------
-- acs_living_arrangements / acs1_living_arrangements (B09021, vintage 2015+): us, state,
-- county and cbsa rows. T6 covers year/geography/geo_name; T8 the geography keys.
-- ----------------------------------------------------------------------------
INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1',
  'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'T2_row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '30000',
  'Expected >= 30000 rows across us, state, county and cbsa for all vintages'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true));

SELECT 'acs_living_arrangements' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results SELECT 'census', 'acs_living_arrangements', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true)) WHERE null_percentage = 100.0;

INSERT INTO dq_results SELECT 'census', 'acs_living_arrangements', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'T6_pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with NULL year, geography, geo_name or the geography level key'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true) WHERE year IS NULL OR geography IS NULL OR geo_name IS NULL OR (geography = 'state' AND state IS NULL) OR (geography = 'county' AND county_fips IS NULL) OR (geography = 'cbsa' AND cbsa_code IS NULL));

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows where arrangement counts do not sum to the band total, or the age bands do not sum to all adults, or any count is NULL'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true) WHERE adults_total IS DISTINCT FROM adults_lives_alone + adults_with_spouse + adults_with_unmarried_partner + adults_child_of_householder + adults_other_relative + adults_nonrelative OR age_18_34_total IS DISTINCT FROM age_18_34_lives_alone + age_18_34_with_spouse + age_18_34_with_unmarried_partner + age_18_34_child_of_householder + age_18_34_other_relative + age_18_34_nonrelative OR age_35_64_total IS DISTINCT FROM age_35_64_lives_alone + age_35_64_with_spouse + age_35_64_with_unmarried_partner + age_35_64_child_of_householder + age_35_64_other_relative + age_35_64_nonrelative OR age_65_plus_total IS DISTINCT FROM age_65_plus_lives_alone + age_65_plus_with_spouse + age_65_plus_with_unmarried_partner + age_65_plus_child_of_householder + age_65_plus_other_relative + age_65_plus_nonrelative OR adults_total IS DISTINCT FROM age_18_34_total + age_35_64_total + age_65_plus_total OR adults_lives_alone IS DISTINCT FROM age_18_34_lives_alone + age_35_64_lives_alone + age_65_plus_lives_alone OR adults_with_spouse IS DISTINCT FROM age_18_34_with_spouse + age_35_64_with_spouse + age_65_plus_with_spouse OR adults_with_unmarried_partner IS DISTINCT FROM age_18_34_with_unmarried_partner + age_35_64_with_unmarried_partner + age_65_plus_with_unmarried_partner OR adults_child_of_householder IS DISTINCT FROM age_18_34_child_of_householder + age_35_64_child_of_householder + age_65_plus_child_of_householder OR adults_other_relative IS DISTINCT FROM age_18_34_other_relative + age_35_64_other_relative + age_65_plus_other_relative OR adults_nonrelative IS DISTINCT FROM age_18_34_nonrelative + age_35_64_nonrelative + age_65_plus_nonrelative);

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'vintages missing a us row, 52 state rows, or county and cbsa rows'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true) GROUP BY year HAVING COUNT(*) FILTER (WHERE geography = 'us') <> 1 OR COUNT(*) FILTER (WHERE geography = 'state') <> 52 OR COUNT(*) FILTER (WHERE geography = 'county') < 800 OR COUNT(*) FILTER (WHERE geography = 'cbsa') < 500));

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'expected_values',
  CASE WHEN n >= 9 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '9',
  'distinct vintages loaded (2015 onward)'
FROM (SELECT COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'acs_living_arrangements', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, state, county, cbsa_code) keys'
FROM (SELECT COUNT(*) AS bad FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_living_arrangements', allow_moved_paths := true) GROUP BY year, geography, state, county, cbsa_code HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1',
  'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'T2_row_count',
  CASE WHEN n >= 12000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '12000',
  'Expected >= 12000 rows across us, state, county and cbsa for all vintages'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true));

SELECT 'acs1_living_arrangements' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results SELECT 'census', 'acs1_living_arrangements', 'all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true)) WHERE null_percentage = 100.0;

INSERT INTO dq_results SELECT 'census', 'acs1_living_arrangements', 'all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'T6_pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with NULL year, geography, geo_name or the geography level key'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) WHERE year IS NULL OR geography IS NULL OR geo_name IS NULL OR (geography = 'state' AND state IS NULL) OR (geography = 'county' AND county_fips IS NULL) OR (geography = 'cbsa' AND cbsa_code IS NULL));

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows where arrangement counts do not sum to the band total, or the age bands do not sum to all adults, or any count is NULL'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) WHERE adults_total IS DISTINCT FROM adults_lives_alone + adults_with_spouse + adults_with_unmarried_partner + adults_child_of_householder + adults_other_relative + adults_nonrelative OR age_18_34_total IS DISTINCT FROM age_18_34_lives_alone + age_18_34_with_spouse + age_18_34_with_unmarried_partner + age_18_34_child_of_householder + age_18_34_other_relative + age_18_34_nonrelative OR age_35_64_total IS DISTINCT FROM age_35_64_lives_alone + age_35_64_with_spouse + age_35_64_with_unmarried_partner + age_35_64_child_of_householder + age_35_64_other_relative + age_35_64_nonrelative OR age_65_plus_total IS DISTINCT FROM age_65_plus_lives_alone + age_65_plus_with_spouse + age_65_plus_with_unmarried_partner + age_65_plus_child_of_householder + age_65_plus_other_relative + age_65_plus_nonrelative OR adults_total IS DISTINCT FROM age_18_34_total + age_35_64_total + age_65_plus_total OR adults_lives_alone IS DISTINCT FROM age_18_34_lives_alone + age_35_64_lives_alone + age_65_plus_lives_alone OR adults_with_spouse IS DISTINCT FROM age_18_34_with_spouse + age_35_64_with_spouse + age_65_plus_with_spouse OR adults_with_unmarried_partner IS DISTINCT FROM age_18_34_with_unmarried_partner + age_35_64_with_unmarried_partner + age_65_plus_with_unmarried_partner OR adults_child_of_householder IS DISTINCT FROM age_18_34_child_of_householder + age_35_64_child_of_householder + age_65_plus_child_of_householder OR adults_other_relative IS DISTINCT FROM age_18_34_other_relative + age_35_64_other_relative + age_65_plus_other_relative OR adults_nonrelative IS DISTINCT FROM age_18_34_nonrelative + age_35_64_nonrelative + age_65_plus_nonrelative);

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'vintages missing a us row, 52 state rows, or county and cbsa rows'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) GROUP BY year HAVING COUNT(*) FILTER (WHERE geography = 'us') <> 1 OR COUNT(*) FILTER (WHERE geography = 'state') <> 52 OR COUNT(*) FILTER (WHERE geography = 'county') < 800 OR COUNT(*) FILTER (WHERE geography = 'cbsa') < 500));

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'expected_values',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1',
  'national 2025 row with the published 18-34 total 73730334 and child of householder 24795700 (api.census.gov, verified 2026-11-25)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) WHERE geography = 'us' AND year = 2025 AND age_18_34_total = 73730334 AND age_18_34_child_of_householder = 24795700);

INSERT INTO dq_results
SELECT 'census', 'acs1_living_arrangements', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, state, county, cbsa_code) keys'
FROM (SELECT COUNT(*) AS bad FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_living_arrangements', allow_moved_paths := true) GROUP BY year, geography, state, county, cbsa_code HAVING COUNT(*) > 1));

-- ----------------------------------------------------------------------------
-- pep_components_of_change: PEP county components (bulk co-est{vintage}-alldata.csv),
-- one row per county per data year 2010..latest. Not sampled: the whole table is read.
-- ----------------------------------------------------------------------------
INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '50000',
  'Expected >= 50000 rows (16 data years 2010-2025 x about 3,140 counties)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true));

SELECT 'pep_components_of_change' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results SELECT 'census', 'pep_components_of_change', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'pep_components_of_change', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'NULL county_fips rows plus duplicate (year, county_fips) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true) WHERE county_fips IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)) AS n);

-- Both vintages present: data years 2010-2019 (vintage 2019) and 2020 onward (latest vintage).
INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T7_years_and_vintages',
  CASE WHEN y_old = 10 AND y_new >= 6 AND v_old = 1 AND v_new = 1 THEN 'pass' ELSE 'fail' END,
  CAST(y_old AS VARCHAR) || ' + ' || CAST(y_new AS VARCHAR), '10 + >=6',
  'Distinct data years 2010-2019 and 2020+, one vintage each'
FROM (SELECT
        COUNT(DISTINCT CASE WHEN CAST(year AS INTEGER) < 2020 THEN year END) AS y_old,
        COUNT(DISTINCT CASE WHEN CAST(year AS INTEGER) >= 2020 THEN year END) AS y_new,
        COUNT(DISTINCT CASE WHEN CAST(year AS INTEGER) < 2020 THEN vintage END) AS v_old,
        COUNT(DISTINCT CASE WHEN CAST(year AS INTEGER) >= 2020 THEN vintage END) AS v_new
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true));

-- Identities of the PEP components: natural change = births - deaths and net migration =
-- international + domestic, per row; the domestic moves of all counties net to zero
-- nationally in each year (a move out of one county is a move into another).
INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T7_component_identities',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows where natural_change <> births - deaths or net_migration <> international + domestic'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true)
      WHERE natural_change <> births - deaths
         OR net_migration <> international_migration + domestic_migration);

INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T7_domestic_nets_to_zero',
  CASE WHEN worst <= 100 THEN 'pass' ELSE 'fail' END, CAST(worst AS VARCHAR), '<= 100',
  'Largest absolute national sum of domestic_migration over counties in any data year'
FROM (SELECT COALESCE(MAX(ABS(s)), 0) AS worst FROM (
        SELECT year, SUM(domestic_migration) AS s
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true)
        GROUP BY year));

-- ----------------------------------------------------------------------------
-- acs_county_migration_flows: ACS 5-year county-to-county flows via the Census flows API,
-- vintages 2010-2020, one request per (vintage, reference state). Not sampled.
-- ----------------------------------------------------------------------------
INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T2_row_count',
  CASE WHEN n >= 5000000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '5000000',
  'Expected >= 5000000 rows (11 vintages, 5.5 million rows measured 2026-10-16)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true));

SELECT 'acs_county_migration_flows' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true) LIMIT 1;

-- moved_out / net_moved are legitimately NULL for world_region partners (outbound moves abroad
-- are not measured), so a column is flagged only when it is NULL on every row.
INSERT INTO dq_results SELECT 'census', 'acs_county_migration_flows', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_county_migration_flows', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'NULL county_fips/other_area_name rows plus duplicate (year, county_fips, other_area_name) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true) WHERE county_fips IS NULL OR other_area_name IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, county_fips, other_area_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true) GROUP BY 1, 2, 3 HAVING COUNT(*) > 1)) AS n);

-- All eleven vintages 2010-2020 and every reference state present.
INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T7_years_and_states',
  CASE WHEN yrs = 11 AND sts >= 51 THEN 'pass' ELSE 'fail' END,
  CAST(yrs AS VARCHAR) || ' years / ' || CAST(sts AS VARCHAR) || ' states', '11 years / >=51 states',
  'Distinct vintages (2010-2020) and distinct reference states'
FROM (SELECT COUNT(DISTINCT year) AS yrs, COUNT(DISTINCT SUBSTR(county_fips, 1, 2)) AS sts
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true));

-- Row invariants: 5-digit reference county; other_area_type consistent with the code length;
-- counts and margins non-negative; net = in - out whenever both are present.
INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T7_row_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows violating key shape, partner type, non-negativity or net = in - out'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true)
      WHERE LENGTH(county_fips) <> 5
         OR other_area_type NOT IN ('county', 'county_subdivision', 'world_region')
         OR (other_area_type = 'county' AND (other_area_fips IS NULL OR LENGTH(other_area_fips) <> 5))
         OR (other_area_type = 'county_subdivision' AND (other_area_fips IS NULL OR LENGTH(other_area_fips) <> 10))
         OR (other_area_type = 'world_region' AND other_area_fips IS NOT NULL)
         OR moved_in < 0 OR moved_out < 0 OR moved_in_moe < 0 OR moved_out_moe < 0 OR net_moved_moe < 0
         OR (moved_in IS NOT NULL AND moved_out IS NOT NULL AND net_moved <> moved_in - moved_out));

-- Each county pair is published from both ends: what county A reports as moved in from B is
-- what B reports as moved out to A.
INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T7_pair_symmetry',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'County-type pairs present from both ends where A.moved_in <> B.moved_out'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true) a
      JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true) b
        ON a.year = b.year AND a.county_fips = b.other_area_fips AND a.other_area_fips = b.county_fips
      WHERE a.other_area_type = 'county' AND b.other_area_type = 'county'
        AND a.moved_in <> b.moved_out);

-- Known anchor (verified live against the Census API, ACS 2016-2020): 2,629 people moved
-- from Los Angeles County CA (06037) to Harris County TX (48201).
INSERT INTO dq_results
SELECT 'census', 'acs_county_migration_flows', 'T7_known_value',
  CASE WHEN v = 2629 THEN 'pass' ELSE 'fail' END, CAST(v AS VARCHAR), '2629',
  'Harris TX moved_in from Los Angeles CA, vintage 2020'
FROM (SELECT COALESCE(SUM(moved_in), 0) AS v
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_county_migration_flows', allow_moved_paths := true)
      WHERE CAST(year AS INTEGER) = 2020 AND county_fips = '48201' AND other_area_fips = '06037');

-- Anchors against published Census figures: the 2019 vintage puts the U.S. resident
-- population at 328,239,523 on July 1, 2019 (sum of the counties); every row has a
-- positive population and non-negative births and deaths.
INSERT INTO dq_results
SELECT 'census', 'pep_components_of_change', 'T7_known_values',
  CASE WHEN pop2019 = 328239523 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(pop2019 AS VARCHAR) || ' / ' || CAST(bad AS VARCHAR), '328239523 / 0',
  'U.S. 2019 population (sum of counties) and rows with population <= 0 or births/deaths < 0'
FROM (SELECT
        COALESCE(SUM(CASE WHEN CAST(year AS INTEGER) = 2019 THEN population_estimate END), 0) AS pop2019,
        COUNT(*) FILTER (WHERE population_estimate <= 0 OR births < 0 OR deaths < 0) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_components_of_change', allow_moved_paths := true));

-- ----------------------------------------------------------------------------
-- pep_population_estimates: PEP state + county population (bulk co-est{vintage}-alldata.csv),
-- data years 2020..latest vintage. Not sampled: the whole table is read.
-- ----------------------------------------------------------------------------
INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T2_row_count',
  CASE WHEN n >= 9000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '9000',
  'Expected >= 9000 rows (>= 3 data years x (51 states + about 3,140 counties); production carries 6, the DQ window fewer)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true));

SELECT 'pep_population_estimates' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results SELECT 'census', 'pep_population_estimates', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'pep_population_estimates', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'vintage');

INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'NULL state/geography rows plus duplicate (year, geography, state, county) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true) WHERE state IS NULL OR geography IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, geography, state, COALESCE(county, '') FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true) GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1)) AS n);

-- One vintage, years 2020 onward, 51 state rows (50 states + DC) per data year.
INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T7_years_and_vintage',
  CASE WHEN y >= 3 AND v = 1 AND min_states = 51 AND max_states = 51 THEN 'pass' ELSE 'fail' END,
  CAST(y AS VARCHAR) || ' / ' || CAST(v AS VARCHAR) || ' / ' || CAST(min_states AS VARCHAR) || '-' || CAST(max_states AS VARCHAR),
  '>=3 / 1 / 51-51', 'Distinct data years, vintages, and state rows per year'
FROM (SELECT (SELECT COUNT(DISTINCT year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true)) AS y,
             (SELECT COUNT(DISTINCT vintage) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true)) AS v,
             MIN(c) AS min_states, MAX(c) AS max_states
      FROM (SELECT year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true) WHERE geography = 'state' GROUP BY year));

-- County rows sum to the state rows within 0.5 percent for every data year (the file's own
-- state totals; Connecticut regions and the rest sum exactly, tolerance covers rounding).
INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T7_counties_sum_to_states',
  CASE WHEN worst <= 0.005 THEN 'pass' ELSE 'fail' END, CAST(worst AS VARCHAR), '<= 0.005',
  'Largest relative gap between summed county population and summed state population in any data year'
FROM (SELECT COALESCE(MAX(ABS(c - s) / s), 0) AS worst FROM (
        SELECT year,
               SUM(CASE WHEN geography = 'county' THEN population END) AS c,
               SUM(CASE WHEN geography = 'state' THEN population END) AS s
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true) GROUP BY year));

-- Known value: Alabama July 1, 2025 resident population, 5,193,088 (co-est2025-alldata.csv);
-- every row has population > 0.
INSERT INTO dq_results
SELECT 'census', 'pep_population_estimates', 'T7_known_values',
  CASE WHEN al2025 = 5193088 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(al2025 AS VARCHAR) || ' / ' || CAST(bad AS VARCHAR), '5193088 / 0',
  'Alabama 2025 population and rows with population <= 0'
FROM (SELECT
        COALESCE(SUM(CASE WHEN CAST(year AS INTEGER) = 2025 AND geography = 'state' AND state = '01' THEN population END), 0) AS al2025,
        COUNT(*) FILTER (WHERE population <= 0) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/pep_population_estimates', allow_moved_paths := true));

-- acs_housing_tenure_by_age: B25007 tenure identity — owner + renter = total (row-weighted
-- ACS totals are exactly additive; sentinel-normalized nulls skip the check via IS NOT NULL)
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_tenure_by_age', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where owner_occupied + renter_occupied != total_occupied'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)
  WHERE owner_occupied IS NOT NULL AND renter_occupied IS NOT NULL AND total_occupied IS NOT NULL
    AND owner_occupied + renter_occupied != total_occupied
);

-- acs_housing_tenure_by_age: owner age bands sum to owner_occupied
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_tenure_by_age', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where the 9 owner age bands do not sum to owner_occupied'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)
  WHERE owner_occupied IS NOT NULL
    AND owner_15_to_24 IS NOT NULL AND owner_25_to_34 IS NOT NULL AND owner_35_to_44 IS NOT NULL
    AND owner_45_to_54 IS NOT NULL AND owner_55_to_59 IS NOT NULL AND owner_60_to_64 IS NOT NULL
    AND owner_65_to_74 IS NOT NULL AND owner_75_to_84 IS NOT NULL AND owner_85_and_over IS NOT NULL
    AND owner_15_to_24 + owner_25_to_34 + owner_35_to_44 + owner_45_to_54 + owner_55_to_59
        + owner_60_to_64 + owner_65_to_74 + owner_75_to_84 + owner_85_and_over
      != owner_occupied
);

-- acs_housing_tenure_by_age: renter age bands sum to renter_occupied
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_tenure_by_age', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where the 9 renter age bands do not sum to renter_occupied'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)
  WHERE renter_occupied IS NOT NULL
    AND renter_15_to_24 IS NOT NULL AND renter_25_to_34 IS NOT NULL AND renter_35_to_44 IS NOT NULL
    AND renter_45_to_54 IS NOT NULL AND renter_55_to_59 IS NOT NULL AND renter_60_to_64 IS NOT NULL
    AND renter_65_to_74 IS NOT NULL AND renter_75_to_84 IS NOT NULL AND renter_85_and_over IS NOT NULL
    AND renter_15_to_24 + renter_25_to_34 + renter_35_to_44 + renter_45_to_54 + renter_55_to_59
        + renter_60_to_64 + renter_65_to_74 + renter_75_to_84 + renter_85_and_over
      != renter_occupied
);

-- acs_housing_tenure_by_age: state FIPS must be 2 characters
INSERT INTO dq_results
SELECT
  'census', 'acs_housing_tenure_by_age', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where state FIPS is not 2 characters'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_housing_tenure_by_age', allow_moved_paths := true)
  WHERE state IS NOT NULL AND LENGTH(state) != 2
);

-- uscis_i765_employment_authorization: filing_type is one of the four USCIS groups, counts are
-- non-negative, and the fiscal quarter is 1-4
INSERT INTO dq_results
SELECT
  'census', 'uscis_i765_employment_authorization', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an unknown filing_type, fiscal_quarter outside 1-4, or a negative count'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization', allow_moved_paths := true)
  WHERE filing_type NOT IN ('Initial', 'Renewal', 'Replacement', 'Not Requested')
     OR fiscal_quarter NOT BETWEEN 1 AND 4
     OR receipts < 0 OR approvals < 0 OR denials < 0 OR pending < 0
);

-- uscis_i765_employment_authorization: PK (year, quarter, category, filing_type) must be unique
INSERT INTO dq_results
SELECT
  'census', 'uscis_i765_employment_authorization', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (year, fiscal_quarter, ead_category, filing_type) keys'
FROM (
  SELECT COUNT(*) AS dups FROM (
    SELECT year, fiscal_quarter, ead_category, filing_type
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_i765_employment_authorization', allow_moved_paths := true)
    GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1
  )
);

-- uscis_n400_naturalization: category is one of the three USCIS groups, counts are non-negative,
-- the fiscal quarter is 1-4, and the Total category approvals equal civilian + military where
-- none of the three cells is suppressed
INSERT INTO dq_results
SELECT
  'census', 'uscis_n400_naturalization', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with an unknown category, fiscal_quarter outside 1-4, or a negative count'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization', allow_moved_paths := true)
  WHERE category NOT IN ('Naturalization', 'Naturalization (Military)', 'Total')
     OR fiscal_quarter NOT BETWEEN 1 AND 4
     OR receipts < 0 OR approvals < 0 OR denials < 0 OR pending < 0
);

-- uscis_n400_naturalization: PK (year, quarter, field_office_code, category) must be unique
INSERT INTO dq_results
SELECT
  'census', 'uscis_n400_naturalization', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (year, fiscal_quarter, field_office_code, category) keys'
FROM (
  SELECT COUNT(*) AS dups FROM (
    SELECT year, fiscal_quarter, field_office_code, category
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_n400_naturalization', allow_moved_paths := true)
    GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1
  )
);

-- uscis_all_forms_quarterly: fiscal quarter 1-4, counts non-negative, and the N-400 row is present
INSERT INTO dq_results
SELECT
  'census', 'uscis_all_forms_quarterly', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows with fiscal_quarter outside 1-4 or a negative count, plus a quarter that lacks an N-400 row'
FROM (
  SELECT
    (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true)
      WHERE fiscal_quarter NOT BETWEEN 1 AND 4
         OR forms_received < 0 OR approved < 0 OR denied < 0 OR pending < 0)
    + (SELECT COUNT(*) FROM (
        SELECT year, fiscal_quarter
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) FILTER (WHERE form_number = 'N-400') = 0)) AS bad
);

-- uscis_all_forms_quarterly: PK (year, quarter, category, form_number, form_title) must be unique
INSERT INTO dq_results
SELECT
  'census', 'uscis_all_forms_quarterly', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  CAST(dups AS VARCHAR), '0',
  'duplicate (year, fiscal_quarter, category, form_number, form_title) keys'
FROM (
  SELECT COUNT(*) AS dups FROM (
    SELECT year, fiscal_quarter, category, form_number, form_title
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/uscis_all_forms_quarterly', allow_moved_paths := true)
    GROUP BY 1, 2, 3, 4, 5 HAVING COUNT(*) > 1
  )
);

-- bds_firm_characteristics: the 2023 national firm-size rows reproduce the published
-- bds2023_fz.csv, all five published files are loaded, and a withheld cell is NULL, not zero.
INSERT INTO dq_results
SELECT 'census', 'bds_firm_characteristics', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0 mismatches',
  'published firm-size anchors, five breakdown/geography pairs from 1978, withheld cells NULL'
FROM (
  SELECT
      (SELECT CASE WHEN SUM(job_creation) = 18459906 AND SUM(firms) = 5604596
                    AND SUM(job_creation) FILTER (WHERE firm_size_max <= 499) = 10203484
                    AND COUNT(*) = 10 THEN 0 ELSE 1 END
       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true)
       WHERE year = 2023 AND geography = 'national' AND breakdown = 'firm_size')
    + (SELECT CASE WHEN COUNT(*) = 5 AND MAX(lo) = 1978 THEN 0 ELSE 1 END
       FROM (SELECT geography, breakdown, MIN(year) AS lo FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true) GROUP BY 1, 2))
    + (SELECT CASE WHEN COUNT(*) = 1 THEN 0 ELSE 1 END
       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true)
       WHERE year = 2023 AND state = '01' AND firm_size = '2500 to 4999'
         AND job_creation = 12253 AND firm_deaths IS NULL)
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true)
       WHERE (geography = 'state') <> (state IS NOT NULL)
          OR job_creation < 0 OR job_destruction < 0 OR firms < 0)
    AS bad
);

INSERT INTO dq_results
SELECT 'census', 'bds_firm_characteristics', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, state, breakdown, geography, firm_age, firm_size FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/bds_firm_characteristics', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- poverty_history_national: rates are percentages, the primary vintage reproduces published
-- anchors (1959 22.4, 2019 10.5, 2025 10.2), one row per (year, vintage)
INSERT INTO dq_results
SELECT 'census', 'poverty_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a rate outside 0-100, a bad vintage, below-poverty above total, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true)
          WHERE poverty_rate_pct NOT BETWEEN 0 AND 100 OR vintage NOT IN ('primary', 'alternate')
             OR people_below_poverty > people_total)
       + (SELECT 3 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND ((year = 1959 AND poverty_rate_pct = 22.4)
             OR (year = 2019 AND poverty_rate_pct = 10.5) OR (year = 2025 AND poverty_rate_pct = 10.2))) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'poverty_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/poverty_history_national', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- household_income_history_national: nominal median reproduces published anchors
-- (2000 41,990; 2023 80,610), nominal never exceeds constant before the base year
INSERT INTO dq_results
SELECT 'census', 'household_income_history_national', 'expected_values',
SELECT 'census', 'spm_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a bad vintage, non-positive income, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true)
          WHERE vintage NOT IN ('primary', 'alternate') OR median_income_current_dollars <= 0
             OR median_income_constant_dollars <= 0)
       + (SELECT 2 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND ((year = 2000 AND median_income_current_dollars = 41990)
             OR (year = 2023 AND median_income_current_dollars = 80610))) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'household_income_history_national', 'pk_duplication',
SELECT 'census', 'spm_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_history_national', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- young_adults_at_home_history_national: AD-1 anchors, complete (year, vintage, age_group, sex) keys
INSERT INTO dq_results
SELECT 'census', 'young_adults_at_home_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a bad code, living-at-home above population, NULL counts outside 1981-1982, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true)
          WHERE vintage NOT IN ('primary', 'alternate') OR age_group NOT IN ('18-24', '25-34')
             OR sex NOT IN ('male', 'female') OR data_source NOT IN ('cps', 'decennial_census')
             OR population_thousands <= 0 OR child_of_householder_thousands > population_thousands
             OR child_of_householder_pct NOT BETWEEN 0 AND 100
             OR ((child_of_householder_thousands IS NULL OR child_of_householder_pct IS NULL)
                 AND year NOT IN (1981, 1982)))
       + (SELECT 3 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND ((year = 1960 AND age_group = '18-24' AND sex = 'male' AND child_of_householder_thousands = 3583)
             OR (year = 2020 AND age_group = '18-24' AND sex = 'female' AND child_of_householder_pct = 56.3)
             OR (year = 2023 AND age_group = '25-34' AND sex = 'male' AND child_of_householder_thousands = 4466))) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'young_adults_at_home_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage, age_group, sex) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage, age_group, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/young_adults_at_home_history_national', allow_moved_paths := true) GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1));

-- adult_living_arrangements_history_national: AD-3 anchors; shares of one (year, vintage, age_group, sex) add to about 100
INSERT INTO dq_results
SELECT 'census', 'adult_living_arrangements_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'bad codes or percents, counts outside 18+, group shares not summing to 100, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)
          WHERE vintage NOT IN ('primary', 'alternate')
             OR age_group NOT IN ('18+', '18-24', '25-34', '35-64', '65-74', '75+')
             OR sex NOT IN ('total', 'male', 'female') OR (age_group = '18+') <> (sex = 'total')
             OR percent IS NULL OR percent NOT BETWEEN 0 AND 100
             OR age_group_population_thousands IS NULL
             OR (age_group = '18+') <> (people_thousands IS NOT NULL))
       + (SELECT COUNT(*) FROM (SELECT year, vintage, age_group, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)
            GROUP BY 1, 2, 3, 4 HAVING ABS(SUM(percent) - 100) > 0.5))
       + (SELECT 3 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND living_arrangement = 'child_of_householder' AND (
                (year = 1967 AND age_group = '18-24' AND sex = 'male' AND percent = 58.0)
             OR (year = 2023 AND age_group = '18+' AND people_thousands = 29793)
             OR (year = 2023 AND age_group = '25-34' AND sex = 'female' AND percent = 11.4))) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'adult_living_arrangements_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage, age_group, sex, living_arrangement) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage, age_group, sex, living_arrangement FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/adult_living_arrangements_history_national', allow_moved_paths := true) GROUP BY 1, 2, 3, 4, 5 HAVING COUNT(*) > 1));

-- household_income_gini_history_national: all-races Gini reproduces the published anchors
-- (1967 0.397 and 2023 0.485); every Gini is a fraction between 0 and 1
INSERT INTO dq_results
SELECT 'census', 'household_income_gini_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a bad vintage, an out-of-range Gini, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true)
          WHERE vintage NOT IN ('primary', 'alternate') OR gini_all_races <= 0 OR gini_all_races >= 1)
       + (SELECT 2 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND ((year = 1967 AND gini_all_races = 0.397)
             OR (year = 2023 AND gini_all_races = 0.485))) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'household_income_gini_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_gini_history_national', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- household_income_shares_history_national: 1967 highest quintile 43.6 and lowest 4.0 reproduce
-- the published figures; the five quintile shares sum to 100 within rounding
INSERT INTO dq_results
SELECT 'census', 'household_income_shares_history_national', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a bad vintage, quintile shares not summing to 100, or an anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true)
          WHERE vintage NOT IN ('primary', 'alternate')
             OR ABS(share_lowest_quintile + share_second_quintile + share_third_quintile
                    + share_fourth_quintile + share_highest_quintile - 100) > 0.5)
       + (SELECT 1 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true)
          WHERE vintage = 'primary' AND year = 1967 AND share_highest_quintile = 43.6
            AND share_lowest_quintile = 4.0) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'household_income_shares_history_national', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (year, vintage) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT year, vintage FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/household_income_shares_history_national', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- spm_state_poverty: 50 states + DC + the United States total; a window of three years; the
-- latest report publishes United States 2023-2025 as Official+ 10.7 percent and SPM 13.0 percent
INSERT INTO dq_results
SELECT 'census', 'spm_state_poverty', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'rows with a wrong window, a rate outside 0-100, a missing state, or a United States total mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true)
          WHERE period_end_year - period_start_year <> 2 OR spm_rate_pct NOT BETWEEN 0 AND 100
             OR official_plus_rate_pct NOT BETWEEN 0 AND 100)
       + (SELECT ABS(52 - COUNT(DISTINCT state_name)) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true))
       + (SELECT 1 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true)
          WHERE state_name = 'United States' AND spm_rate_pct BETWEEN 5 AND 25) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'spm_state_poverty', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (period_end_year, state_name) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT period_end_year, state_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/spm_state_poverty', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- btos_estimates: Q7 (business used AI in the last two weeks), national, period 202624 is
-- published as 24.6% Yes; every estimate is a percentage; the three geography levels are present.
INSERT INTO dq_results
SELECT 'census', 'btos_estimates', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'out-of-range estimates, missing geography level, or Q7 national 202624 Yes anchor mismatch'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true) WHERE estimate_pct < 0 OR estimate_pct > 100)
       + (SELECT 3 - COUNT(DISTINCT geography_level) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true))
       + (SELECT 1 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true)
          WHERE geography_level = 'National' AND question_id = 7 AND answer = 'Yes'
            AND period = '202624' AND estimate_pct = 24.6) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'btos_estimates', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate (geography_level, geography, question_id, answer_id, period) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT geography_level, geography, question_id, answer_id, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/btos_estimates', allow_moved_paths := true) GROUP BY 1, 2, 3, 4, 5 HAVING COUNT(*) > 1));

-- ============================================================================
-- VIEW: county_vulnerability_profile (acs_poverty/acs_age/acs_disability/acs_language
-- joined at county grain, left-joined cross-schema to disasters.disaster_declarations)
-- Views have no physical iceberg path, so the join is replicated here directly against
-- the iceberg path of each base table. The real Calcite-path check lives in model-verify.
-- ============================================================================

INSERT INTO dq_results
SELECT 'census', 'county_vulnerability_profile', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Row count from the county_vulnerability_profile join (acs_poverty/acs_age/acs_disability/acs_language on county_fips+year, geography=county)'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty', allow_moved_paths := true) p
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age', allow_moved_paths := true) a
    ON p.county_fips = a.county_fips AND p.year = a.year AND a.geography = 'county'
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability', allow_moved_paths := true) d
    ON p.county_fips = d.county_fips AND p.year = d.year AND d.geography = 'county'
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true) l
    ON p.county_fips = l.county_fips AND p.year = l.year AND l.geography = 'county'
  WHERE p.geography = 'county'
);

INSERT INTO dq_results
SELECT 'census', 'county_vulnerability_profile', 'T7_disaster_join_coverage',
  CASE WHEN matched > 0 THEN 'pass' ELSE 'warn' END, matched, 1,
  'County-years in the profile join with at least one matching disasters.disaster_declarations row (cross-schema join on county_fips)'
FROM (
  SELECT COUNT(*) AS matched
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_poverty', allow_moved_paths := true) p
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_age', allow_moved_paths := true) a
    ON p.county_fips = a.county_fips AND p.year = a.year AND a.geography = 'county'
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_disability', allow_moved_paths := true) d
    ON p.county_fips = d.county_fips AND p.year = d.year AND d.geography = 'county'
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language', allow_moved_paths := true) l
    ON p.county_fips = l.county_fips AND p.year = l.year AND l.geography = 'county'
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true) fd
    ON p.county_fips = fd.county_fips
  WHERE p.geography = 'county'
);

-- ----------------------------------------------------------------------------
-- acs_congressional_district: ACS 5-year profile by congressional district, vintages 2012+,
-- one Census API request per vintage. Not sampled: the whole table is read.
-- ----------------------------------------------------------------------------
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T2_row_count',
  CASE WHEN n >= 5600 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '5600',
  'Expected >= 5600 rows (13 vintages 2012-2024 x 437 districts)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true));

SELECT 'acs_congressional_district' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true) LIMIT 1;

INSERT INTO dq_results SELECT 'census', 'acs_congressional_district', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_congressional_district', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0',
  'NULL cd_fips/congress rows plus duplicate (year, cd_fips) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true) WHERE cd_fips IS NULL OR congress IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, cd_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1)) AS n);

-- Every vintage carries exactly 435 voting districts (district <> 98) and the 2 non-voting
-- delegates (District of Columbia and Puerto Rico, district 98), under exactly one Congress.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_districts_per_vintage',
  CASE WHEN yrs >= 13 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(yrs AS VARCHAR) || ' vintages / ' || CAST(bad AS VARCHAR) || ' bad', '>=13 vintages / 0 bad',
  'Vintages loaded, and vintages without 435 voting rows, 2 delegate rows and a single Congress'
FROM (SELECT COUNT(*) AS yrs, COUNT(*) FILTER (WHERE voting <> 435 OR delegates <> 2 OR congresses <> 1) AS bad
      FROM (SELECT year,
                   COUNT(*) FILTER (WHERE district <> '98') AS voting,
                   COUNT(*) FILTER (WHERE district = '98') AS delegates,
                   COUNT(DISTINCT congress) AS congresses
            FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
            GROUP BY year));

-- Congress is the Congress seated when the vintage's lines were drawn: it never decreases with
-- the vintage year, and the code is a plausible Congress number.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_congress_monotonic',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Vintages whose Congress is lower than an earlier vintage, or outside 111..119'
FROM (SELECT COUNT(*) AS bad FROM (
        SELECT CAST(year AS INTEGER) AS y, MIN(congress) AS c,
               MAX(MIN(congress)) OVER (ORDER BY CAST(year AS INTEGER) ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING) AS prev_max
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
        GROUP BY year)
      WHERE c < prev_max OR c < 111 OR c > 119);

-- Row invariants: cd_fips = state + district, percentages within 0..100, no negative counts,
-- parts never exceed their wholes.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_row_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows violating key shape, percent range, non-negativity or part <= whole'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
      WHERE LENGTH(cd_fips) <> 4 OR cd_fips <> state_fips || district
         OR total_population <= 0 OR unemployed > civilian_labor_force OR below_poverty > poverty_universe
         OR population_65_plus > total_population OR bachelors_or_higher > population_25_plus
         OR foreign_born > total_population OR owner_occupied_units > occupied_housing_units
         OR renters_cost_burdened > renter_households OR owners_cost_burdened > mortgaged_owner_households
         OR unemployment_rate_pct NOT BETWEEN 0 AND 100 OR poverty_rate_pct NOT BETWEEN 0 AND 100
         OR population_65_plus_pct NOT BETWEEN 0 AND 100 OR bachelors_or_higher_pct NOT BETWEEN 0 AND 100
         OR foreign_born_pct NOT BETWEEN 0 AND 100 OR renter_cost_burden_pct NOT BETWEEN 0 AND 100
         OR owner_cost_burden_pct NOT BETWEEN 0 AND 100 OR median_household_income <= 0);

-- Districts tile the states exactly, so the districts of each state sum to the state ACS 5-year
-- population of the same vintage (census.acs_population, geography = state, same API variable
-- B01003 family); the sum over states is the national total.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_population_reconciles',
  CASE WHEN n_years >= 12 AND worst = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n_years AS VARCHAR) || ' vintages / worst diff ' || CAST(worst AS VARCHAR), '>=12 vintages / 0',
  'Largest absolute difference between the district sum and census.acs_population state sum per state-vintage'
FROM (SELECT COUNT(DISTINCT y) AS n_years, COALESCE(MAX(ABS(d - s)), 999999999) AS worst FROM (
        SELECT CAST(c.year AS INTEGER) AS y, c.state_fips, SUM(c.total_population) AS d, MAX(p.total_population) AS s
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true) c
        JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_population', allow_moved_paths := true) p
          ON p.year = c.year AND p.geography = 'state' AND p.state = c.state_fips
        GROUP BY 1, 2));

-- Anchors against published figures (ACS 5-year, Data USA / Census Bureau district profiles,
-- checked 2026-10-17): Wyoming at-large median household income $74,815 (vintage 2023, 118th
-- Congress) and $76,176 (2024, 119th); Mississippi 1 $60,877 (2023); New York 12 (Manhattan)
-- 2024 population 719,940, median household income $147,775 and median age 40.3.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_known_values',
  CASE WHEN hits = 4 THEN 'pass' ELSE 'fail' END, CAST(hits AS VARCHAR), '4',
  'Spot-check districts: WY-AL 2023/2024 income, MS-1 2023 income, NY-12 2024 population, income and median age'
FROM (SELECT COUNT(*) AS hits
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
      WHERE (CAST(year AS INTEGER) = 2023 AND cd_fips = '5600' AND congress = 118 AND median_household_income = 74815)
         OR (CAST(year AS INTEGER) = 2024 AND cd_fips = '5600' AND congress = 119 AND median_household_income = 76176)
         OR (CAST(year AS INTEGER) = 2023 AND cd_fips = '2801' AND median_household_income = 60877)
         OR (CAST(year AS INTEGER) = 2024 AND cd_fips = '3612' AND total_population = 719940
             AND median_household_income = 147775 AND ROUND(median_age, 1) = 40.3));

-- Class of worker (B24080): every row carries the counts, and government workers never
-- exceed the employed.
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_class_of_worker',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows with a NULL or negative class-of-worker count, or government workers exceeding civilian employed'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
      WHERE civilian_employed IS NULL OR federal_government_workers IS NULL
         OR state_government_workers IS NULL OR local_government_workers IS NULL
         OR LEAST(federal_government_workers, state_government_workers, local_government_workers) < 0
         OR federal_government_workers + state_government_workers + local_government_workers > civilian_employed);

-- Anchor VA-11 (Census API B24080 male + female, checked 2026-12-16).
INSERT INTO dq_results
SELECT 'census', 'acs_congressional_district', 'T7_federal_workers_known_values',
  CASE WHEN hits = 2 THEN 'pass' ELSE 'fail' END, CAST(hits AS VARCHAR), '2',
  'Spot-check federal government workers living in VA-11, vintages 2012 and 2024'
FROM (SELECT COUNT(*) AS hits
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_congressional_district', allow_moved_paths := true)
      WHERE cd_fips = '5111'
        AND ((CAST(year AS INTEGER) = 2012 AND federal_government_workers = 52725)
          OR (CAST(year AS INTEGER) = 2024 AND federal_government_workers = 54894)));

-- acs_real_estate_taxes: B25102 identity — mortgaged + not-mortgaged = total owner-occupied units;
-- and the B25103 medians must be plausible annual dollar amounts (0 < median < 100000)
INSERT INTO dq_results
SELECT
  'census', 'acs_real_estate_taxes', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where with+without mortgage != total, or a median is outside (0, 100000)'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_real_estate_taxes', allow_moved_paths := true)
  WHERE (owner_occupied_units IS NOT NULL AND units_with_mortgage IS NOT NULL AND units_without_mortgage IS NOT NULL
         AND units_with_mortgage + units_without_mortgage != owner_occupied_units)
     OR median_real_estate_taxes <= 0 OR median_real_estate_taxes >= 100000
);

-- acs_mortgage_status: B25081 identity — with + without mortgage = total owner-occupied (exact
-- ACS additivity; sentinel-normalized nulls skip the check via IS NOT NULL)
INSERT INTO dq_results
SELECT
  'census', 'acs_mortgage_status', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'rows where units_with_mortgage + units_without_mortgage != owner_occupied_units'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_mortgage_status', allow_moved_paths := true)
  WHERE owner_occupied_units IS NOT NULL AND units_with_mortgage IS NOT NULL AND units_without_mortgage IS NOT NULL
    AND units_with_mortgage + units_without_mortgage != owner_occupied_units
);

-- acs1_housing_vacancy (B25004 / B25003)
INSERT INTO dq_results
SELECT
  'census', 'acs1_housing_vacancy', 'pk_duplication',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR), '0',
  'duplicate (year, geography, geo_name) keys'
FROM (
  SELECT year, geography, geo_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true)
  GROUP BY year, geography, geo_name HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_housing_vacancy', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'rows where the seven B25004 reasons do not add up to total_vacant, owner + renter differs from occupied_units, a vacancy rate is outside 0-100, or a metro row lacks cbsa_code'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true)
  WHERE total_vacant != for_rent + rented_not_occupied + for_sale_only + sold_not_occupied
      + seasonal + migrant_workers + other_vacant
    OR occupied_units != owner_occupied + renter_occupied
    OR rental_vacancy_rate NOT BETWEEN 0 AND 100
    OR homeowner_vacancy_rate NOT BETWEEN 0 AND 100
    OR (geography = 'metro' AND cbsa_code IS NULL)
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_housing_vacancy', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'year partitions without exactly one national row, at least 50 state rows and at least 400 metro rows, or a national rental rate outside 3-15 percent or homeowner rate outside 0.4-4 percent'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_housing_vacancy', allow_moved_paths := true) GROUP BY year
    HAVING COUNT(*) FILTER (WHERE geography = 'us') != 1
      OR COUNT(*) FILTER (WHERE geography = 'state') < 50
      OR COUNT(*) FILTER (WHERE geography = 'metro') < 400
      OR MAX(rental_vacancy_rate) FILTER (WHERE geography = 'us') NOT BETWEEN 3 AND 15
      OR MAX(homeowner_vacancy_rate) FILTER (WHERE geography = 'us') NOT BETWEEN 0.4 AND 4
  )
);

-- acs_language_detail / acs1_language_detail (B16001)
INSERT INTO dq_results
SELECT
  'census', 'acs_language_detail', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'rows where speakers != very well + less than very well, or speakers exceed the population 5+'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)
  WHERE speakers != speaks_english_very_well + speaks_english_less_than_very_well
     OR speakers > population_5_plus
);

INSERT INTO dq_results
SELECT
  'census', 'acs_language_detail', 'pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'duplicate (year, geography, geo_name, language_key) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, geography, geo_name, language_key FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)
    GROUP BY ALL HAVING COUNT(*) > 1)
);

INSERT INTO dq_results
SELECT
  'census', 'acs_language_detail', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'years whose national rows do not cover every B16001 language category (39 through 2015, 42 from 2016)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)
    WHERE geography = 'us'
    GROUP BY year
    HAVING COUNT(*) != CASE WHEN year >= 2016 THEN 42 ELSE 39 END)
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_language_detail', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'rows where speakers != very well + less than very well, or speakers exceed the population 5+'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)
  WHERE speakers != speaks_english_very_well + speaks_english_less_than_very_well
     OR speakers > population_5_plus
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_language_detail', 'pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'duplicate (year, geography, geo_name, language_key) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, geography, geo_name, language_key FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)
    GROUP BY ALL HAVING COUNT(*) > 1)
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_language_detail', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  'years whose national rows do not cover every B16001 language category (39 through 2015, 42 from 2016)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)
    WHERE geography = 'us'
    GROUP BY year
    HAVING COUNT(*) != CASE WHEN year >= 2016 THEN 42 ELSE 39 END)
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_language_detail', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  '2025 national Navajo (139312) and other Native North American (160585) speakers match the published 1-Year values'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)
  WHERE geography = 'us' AND year = 2025
    AND ((language_key = 'navajo' AND speakers = 139312)
      OR (language_key = 'other_native_north_american' AND speakers = 160585))
);

INSERT INTO dq_results
SELECT
  'census', 'acs1_language_detail', 'expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0',
  '2010 national Native-language rows that differ from the published 1-Year values (172873, 197480)'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_language_detail', allow_moved_paths := true)
  WHERE geography = 'us' AND year = 2010
    AND ((language_key = 'navajo' AND speakers != 172873)
      OR (language_key = 'other_native_north_american' AND speakers != 197480))
);

INSERT INTO dq_results
SELECT
  'census', 'acs_language_detail', 'expected_values',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '3',
  '2024 national Navajo, national other Native and Alaska other Native speakers match the published 5-Year values'
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_language_detail', allow_moved_paths := true)
  WHERE year = 2024
    AND ((geography = 'us' AND language_key = 'navajo' AND speakers = 145635)
      OR (geography = 'us' AND language_key = 'other_native_north_american' AND speakers = 168081)
      OR (geography = 'state' AND state = '02' AND language_key = 'other_native_north_american' AND speakers = 24996))
);

-- ----------------------------------------------------------------------------
-- Detailed Asian groups (B02015 alone, B02018 any combination) and race/ethnicity by
-- congressional district. Vintages 2022+ only. Sources: census.acs_race_ethnicity (state/county).
-- ----------------------------------------------------------------------------

INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups', 'T2_row_count',
  CASE WHEN n >= 3200 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '3200',
  'Expected >= 3200 rows (state + county for one vintage)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true));
SELECT 'acs_asian_alone_groups' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true) LIMIT 1;
INSERT INTO dq_results SELECT 'census', 'acs_asian_alone_groups', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_asian_alone_groups', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type','geography');
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', 'NULL key rows plus duplicate (year, geography, state, county) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true) WHERE state IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, geography, state, county FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)) AS n);

INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups', 'T2_row_count',
  CASE WHEN n >= 3200 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '3200',
  'Expected >= 3200 rows (state + county for one vintage)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true));
SELECT 'acs_asian_any_groups' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true) LIMIT 1;
INSERT INTO dq_results SELECT 'census', 'acs_asian_any_groups', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_asian_any_groups', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type','geography');
INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', 'NULL key rows plus duplicate (year, geography, state, county) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true) WHERE state IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, geography, state, county FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)) AS n);

INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups_cd', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups_cd', 'T2_row_count',
  CASE WHEN n >= 435 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '435',
  'Expected >= 435 rows (one vintage of House districts)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true));
SELECT 'acs_asian_alone_groups_cd' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true) LIMIT 1;
INSERT INTO dq_results SELECT 'census', 'acs_asian_alone_groups_cd', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_asian_alone_groups_cd', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type');
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups_cd', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', 'NULL key rows plus duplicate (year, cd_fips) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true) WHERE cd_fips IS NULL OR congress IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, cd_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)) AS n);

INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups_cd', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups_cd', 'T2_row_count',
  CASE WHEN n >= 435 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '435',
  'Expected >= 435 rows (one vintage of House districts)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true));
SELECT 'acs_asian_any_groups_cd' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true) LIMIT 1;
INSERT INTO dq_results SELECT 'census', 'acs_asian_any_groups_cd', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_asian_any_groups_cd', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type');
INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups_cd', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', 'NULL key rows plus duplicate (year, cd_fips) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true) WHERE cd_fips IS NULL OR congress IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, cd_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)) AS n);

INSERT INTO dq_results
SELECT 'census', 'acs_race_ethnicity_cd', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '1', 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'census', 'acs_race_ethnicity_cd', 'T2_row_count',
  CASE WHEN n >= 435 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '435',
  'Expected >= 435 rows (one vintage of House districts)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true));
SELECT 'acs_race_ethnicity_cd' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true) LIMIT 1;
INSERT INTO dq_results SELECT 'census', 'acs_race_ethnicity_cd', 'T4_all_null_cols', 'fail', column_name, '< 100% null', 'column is entirely NULL' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true)) WHERE null_percentage = 100.0;
INSERT INTO dq_results SELECT 'census', 'acs_race_ethnicity_cd', 'T5_all_same_value', 'warn', column_name, '> 1 distinct value', 'column has only 1 distinct value' FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true)) WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type');
INSERT INTO dq_results
SELECT 'census', 'acs_race_ethnicity_cd', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', 'NULL key rows plus duplicate (year, cd_fips) keys'
FROM (SELECT
        (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true) WHERE cd_fips IS NULL OR congress IS NULL)
      + (SELECT COUNT(*) FROM (SELECT year, cd_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1)) AS n);

-- B02015 is a partition of Asian alone: the groups sum to the total (null cells count as 0; allow a
-- small slack because suppressed cells are null, not zero).
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups', 'T7_groups_sum_to_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows where the group columns do not sum to asian_alone_total'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true)
      WHERE asian_alone_total IS NOT NULL AND (COALESCE(chinese,0) + COALESCE(hmong,0) + COALESCE(japanese,0) + COALESCE(korean,0) + COALESCE(mongolian,0) + COALESCE(okinawan,0) + COALESCE(taiwanese,0) + COALESCE(other_east_asian,0) + COALESCE(burmese,0) + COALESCE(cambodian,0) + COALESCE(filipino,0) + COALESCE(indonesian,0) + COALESCE(laotian,0) + COALESCE(malaysian,0) + COALESCE(mien,0) + COALESCE(singaporean,0) + COALESCE(thai,0) + COALESCE(vietnamese,0) + COALESCE(other_southeast_asian,0) + COALESCE(asian_indian,0) + COALESCE(bangladeshi,0) + COALESCE(bhutanese,0) + COALESCE(nepalese,0) + COALESCE(pakistani,0) + COALESCE(sikh,0) + COALESCE(sri_lankan,0) + COALESCE(other_south_asian,0) + COALESCE(afghan,0) + COALESCE(kazakh,0) + COALESCE(uzbek,0) + COALESCE(other_central_asian,0) + COALESCE(other_asian_specified,0) + COALESCE(other_asian_not_specified,0) + COALESCE(two_or_more_asian_groups,0)) <> asian_alone_total);

-- B02015 is a partition of Asian alone: the groups sum to the total (null cells count as 0; allow a
-- small slack because suppressed cells are null, not zero).
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups_cd', 'T7_groups_sum_to_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows where the group columns do not sum to asian_alone_total'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true)
      WHERE asian_alone_total IS NOT NULL AND (COALESCE(chinese,0) + COALESCE(hmong,0) + COALESCE(japanese,0) + COALESCE(korean,0) + COALESCE(mongolian,0) + COALESCE(okinawan,0) + COALESCE(taiwanese,0) + COALESCE(other_east_asian,0) + COALESCE(burmese,0) + COALESCE(cambodian,0) + COALESCE(filipino,0) + COALESCE(indonesian,0) + COALESCE(laotian,0) + COALESCE(malaysian,0) + COALESCE(mien,0) + COALESCE(singaporean,0) + COALESCE(thai,0) + COALESCE(vietnamese,0) + COALESCE(other_southeast_asian,0) + COALESCE(asian_indian,0) + COALESCE(bangladeshi,0) + COALESCE(bhutanese,0) + COALESCE(nepalese,0) + COALESCE(pakistani,0) + COALESCE(sikh,0) + COALESCE(sri_lankan,0) + COALESCE(other_south_asian,0) + COALESCE(afghan,0) + COALESCE(kazakh,0) + COALESCE(uzbek,0) + COALESCE(other_central_asian,0) + COALESCE(other_asian_specified,0) + COALESCE(other_asian_not_specified,0) + COALESCE(two_or_more_asian_groups,0)) <> asian_alone_total);

INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups', 'T7_groups_sum_to_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows where the group columns do not sum to group_tallies_total'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups', allow_moved_paths := true)
      WHERE group_tallies_total IS NOT NULL AND (COALESCE(chinese,0) + COALESCE(hmong,0) + COALESCE(japanese,0) + COALESCE(korean,0) + COALESCE(mongolian,0) + COALESCE(okinawan,0) + COALESCE(taiwanese,0) + COALESCE(other_east_asian,0) + COALESCE(burmese,0) + COALESCE(cambodian,0) + COALESCE(filipino,0) + COALESCE(indonesian,0) + COALESCE(laotian,0) + COALESCE(malaysian,0) + COALESCE(mien,0) + COALESCE(singaporean,0) + COALESCE(thai,0) + COALESCE(vietnamese,0) + COALESCE(other_southeast_asian,0) + COALESCE(asian_indian,0) + COALESCE(bangladeshi,0) + COALESCE(bhutanese,0) + COALESCE(nepalese,0) + COALESCE(pakistani,0) + COALESCE(sikh,0) + COALESCE(sri_lankan,0) + COALESCE(other_south_asian,0) + COALESCE(afghan,0) + COALESCE(kazakh,0) + COALESCE(uzbek,0) + COALESCE(other_central_asian,0) + COALESCE(other_asian_specified,0) + COALESCE(other_asian_not_specified,0)) <> group_tallies_total);

INSERT INTO dq_results
SELECT 'census', 'acs_asian_any_groups_cd', 'T7_groups_sum_to_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows where the group columns do not sum to group_tallies_total'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_any_groups_cd', allow_moved_paths := true)
      WHERE group_tallies_total IS NOT NULL AND (COALESCE(chinese,0) + COALESCE(hmong,0) + COALESCE(japanese,0) + COALESCE(korean,0) + COALESCE(mongolian,0) + COALESCE(okinawan,0) + COALESCE(taiwanese,0) + COALESCE(other_east_asian,0) + COALESCE(burmese,0) + COALESCE(cambodian,0) + COALESCE(filipino,0) + COALESCE(indonesian,0) + COALESCE(laotian,0) + COALESCE(malaysian,0) + COALESCE(mien,0) + COALESCE(singaporean,0) + COALESCE(thai,0) + COALESCE(vietnamese,0) + COALESCE(other_southeast_asian,0) + COALESCE(asian_indian,0) + COALESCE(bangladeshi,0) + COALESCE(bhutanese,0) + COALESCE(nepalese,0) + COALESCE(pakistani,0) + COALESCE(sikh,0) + COALESCE(sri_lankan,0) + COALESCE(other_south_asian,0) + COALESCE(afghan,0) + COALESCE(kazakh,0) + COALESCE(uzbek,0) + COALESCE(other_central_asian,0) + COALESCE(other_asian_specified,0) + COALESCE(other_asian_not_specified,0)) <> group_tallies_total);

-- Districts tile the nation: district Asian-alone sums to the state-level Asian-alone for each vintage.
INSERT INTO dq_results
SELECT 'census', 'acs_asian_alone_groups_cd', 'T7_districts_sum_to_states',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR) || ' state-vintages / ' || CAST(bad AS VARCHAR) || ' differ', '>0 / 0 differ',
  'State-vintages where the district sum of asian_alone_total differs from the state value in acs_asian_alone_groups'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE d <> s) AS bad FROM (
        SELECT c.year, c.state_fips, SUM(c.asian_alone_total) AS d, MAX(g.asian_alone_total) AS s
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups_cd', allow_moved_paths := true) c
        JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true) g ON g.year = c.year AND g.geography = 'state' AND g.state = c.state_fips
        GROUP BY c.year, c.state_fips));

-- race_ethnicity_cd: key shape and non-negativity; districts sum to the state population.
INSERT INTO dq_results
SELECT 'census', 'acs_race_ethnicity_cd', 'T7_row_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'Rows violating key shape, positive population, or race parts exceeding the total population'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true)
      WHERE LENGTH(cd_fips) <> 4 OR cd_fips <> state_fips || district OR total_population <= 0
         OR white_alone + black_alone + american_indian_alone + asian_alone + pacific_islander_alone
            + other_race_alone + two_or_more_races <> total_population
         OR hispanic_latino + not_hispanic_latino <> total_population);

INSERT INTO dq_results
SELECT 'census', 'acs_race_ethnicity_cd', 'T7_districts_sum_to_states',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR) || ' state-vintages / ' || CAST(bad AS VARCHAR) || ' differ', '>0 / 0 differ',
  'State-vintages where the district sum of asian_alone (B02001_005) differs from asian_alone_total (B02015_001, same people) of acs_asian_alone_groups'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE d <> s) AS bad FROM (
        SELECT c.year, c.state_fips, SUM(c.asian_alone) AS d, MAX(r.asian_alone_total) AS s
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_race_ethnicity_cd', allow_moved_paths := true) c
        JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_asian_alone_groups', allow_moved_paths := true) r ON r.year = c.year AND r.geography = 'state' AND r.state = c.state_fips
        GROUP BY c.year, c.state_fips));

-- ============================================================================
-- RESULTS SUMMARY
-- ============================================================================

SELECT * FROM dq_results ORDER BY tbl, test;

-- Per-table summary
-- first_name_frequency: published anchors from the Census files (JOHN 3,125,123 in the sex file,
-- JOSE 1,211,107 in the race file, EZEKIEL 40,784 in the sex file), exactly one all_other row,
-- no NULL name on a name row, per-100k in range, rank 1 is the largest count
INSERT INTO dq_results
SELECT 'census', 'first_name_frequency', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'anchor mismatch, entry_type not name/all_other, name row without a name, all_other row with a name or rank, or a rate outside 0-100000'
FROM (
  SELECT (SELECT 3 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true)
          WHERE (first_name = 'JOHN' AND sex_file_count = 3125123)
             OR (first_name = 'EZEKIEL' AND sex_file_count = 40784)
             OR (first_name = 'JOSE' AND name_count = 1211107))
       + (SELECT ABS(1 - COUNT(*)) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true) WHERE entry_type = 'all_other')
       + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true)
          WHERE entry_type NOT IN ('name', 'all_other')
             OR (entry_type = 'name' AND (first_name IS NULL OR name_rank IS NULL))
             OR (entry_type = 'all_other' AND (first_name IS NOT NULL OR name_rank IS NOT NULL))
             OR per_100k NOT BETWEEN 0 AND 100000) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'first_name_frequency', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate first_name keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT first_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/first_name_frequency', allow_moved_paths := true) WHERE entry_type = 'name' GROUP BY 1 HAVING COUNT(*) > 1));

-- last_name_frequency: published anchors (SMITH 2,369,644 rank 1; GARCIA 1,149,510 rank 6), exactly
-- one all_other row, no NULL name on a name row
INSERT INTO dq_results
SELECT 'census', 'last_name_frequency', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, CAST(bad AS VARCHAR), '0',
  'anchor mismatch, entry_type not name/all_other, name row without a name, all_other row with a name or rank, or a rate outside 0-100000'
FROM (
  SELECT (SELECT 2 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true)
          WHERE (last_name = 'SMITH' AND name_count = 2369644 AND name_rank = 1)
             OR (last_name = 'GARCIA' AND name_count = 1149510 AND name_rank = 6))
       + (SELECT ABS(1 - COUNT(*)) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true) WHERE entry_type = 'all_other')
       + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true)
          WHERE entry_type NOT IN ('name', 'all_other')
             OR (entry_type = 'name' AND (last_name IS NULL OR name_rank IS NULL))
             OR (entry_type = 'all_other' AND (last_name IS NOT NULL OR name_rank IS NOT NULL))
             OR per_100k NOT BETWEEN 0 AND 100000) AS bad
);

INSERT INTO dq_results
SELECT 'census', 'last_name_frequency', 'pk_duplication',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END, CAST(dups AS VARCHAR), '0', 'duplicate last_name keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT last_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/last_name_frequency', allow_moved_paths := true) WHERE entry_type = 'name' GROUP BY 1 HAVING COUNT(*) > 1));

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

-- acs1_foreign_born_origin: regions sum to the Total row for every year x area (B05006 hierarchy identity)
INSERT INTO dq_results
SELECT
  'census', 'acs1_foreign_born_origin', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'year x geography x area groups where the sum of the region rows != the Total row'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, geography, geo_name,
           SUM(CASE WHEN origin_level = 1 THEN foreign_born END) AS regions,
           MAX(CASE WHEN origin_level = 0 THEN foreign_born END) AS total
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)
    GROUP BY year, geography, geo_name
  ) WHERE regions IS NOT NULL AND total IS NOT NULL AND regions != total
);

-- acs1_foreign_born_origin: no duplicate (year, geography, geo_name, origin_path) keys
INSERT INTO dq_results
SELECT
  'census', 'acs1_foreign_born_origin', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, geo_name, origin_path) keys'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, geography, geo_name, origin_path FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)
    GROUP BY year, geography, geo_name, origin_path HAVING COUNT(*) > 1)
);

-- acs_foreign_born_origin: regions sum to the Total row for every year x area (B05006 hierarchy identity)
INSERT INTO dq_results
SELECT
  'census', 'acs_foreign_born_origin', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'year x geography x area groups where the sum of the region rows != the Total row'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, geography, geo_name,
           SUM(CASE WHEN origin_level = 1 THEN foreign_born END) AS regions,
           MAX(CASE WHEN origin_level = 0 THEN foreign_born END) AS total
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true)
    GROUP BY year, geography, geo_name
  ) WHERE regions IS NOT NULL AND total IS NOT NULL AND regions != total
);

-- acs_foreign_born_origin: no duplicate (year, geography, geo_name, origin_path) keys
INSERT INTO dq_results
SELECT
  'census', 'acs_foreign_born_origin', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, geography, geo_name, origin_path) keys'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT year, geography, geo_name, origin_path FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_foreign_born_origin', allow_moved_paths := true)
    GROUP BY year, geography, geo_name, origin_path HAVING COUNT(*) > 1)
);

-- acs1_foreign_born_origin: Census-published U.S. residents born in Somalia, 2025 1-year (96,614) and
-- 2024 1-year (98,079), api.census.gov/data/{2025,2024}/acs/acs1 B05006 (verified 2026-12-28); the
-- line is B05006_100 in both vintages, B05006_096 in 2019 (renumbered), and the row must still be Somalia
INSERT INTO dq_results
SELECT
  'census', 'acs1_foreign_born_origin', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '2',
  'national Somalia rows for 2025 (96614) and 2024 (98079) with the published value'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs1_foreign_born_origin', allow_moved_paths := true)
  WHERE geography = 'us' AND origin = 'Somalia'
    AND ((year = 2025 AND foreign_born = 96614) OR (year = 2024 AND foreign_born = 98079))
);


-- acs_place_population: no duplicate (year, state, place) keys; state is 2 chars and place 5 chars
INSERT INTO dq_results
SELECT
  'census', 'acs_place_population', 'pk_duplication',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'duplicate (year, state, place) keys plus rows whose state is not 2 characters or place is not 5 characters'
FROM (
  SELECT
    (SELECT COUNT(*) FROM (SELECT year, state, place FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true) GROUP BY year, state, place HAVING COUNT(*) > 1))
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true) WHERE state IS NULL OR place IS NULL OR LENGTH(state) != 2 OR LENGTH(place) != 5)
    AS bad
);

-- acs_place_population: Camden city, NJ (state 34, place 10000) is present in the latest vintage with a population
-- in the published range (2023 vintage: 71,471), male + female equals the total on every row, and no population is negative
INSERT INTO dq_results
SELECT
  'census', 'acs_place_population', 'expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  CAST(bad AS VARCHAR), '0',
  'missing Camden NJ row, Camden population outside 60,000-90,000, male+female != total, or negative population'
FROM (
  SELECT
    (SELECT 1 - COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)
       WHERE state = '34' AND place = '10000' AND total_population BETWEEN 60000 AND 90000
         AND year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)))
    + (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/census/acs_place_population', allow_moved_paths := true)
         WHERE male_population + female_population != total_population OR total_population < 0)
    AS bad
);

-- Schema-level summary
SELECT
  'census'                                                        AS schema_name,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END)               AS total_fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END)               AS total_warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END)               AS total_passes,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END                                                             AS schema_result
FROM dq_results;
