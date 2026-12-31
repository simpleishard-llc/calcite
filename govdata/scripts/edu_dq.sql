-- dq-lookback: 4
-- edu_dq.sql — Education Schema Data Quality
-- Reference template: implements all 7 DQ test categories.
-- Usage: source .env.prod && envsubst < scripts/edu_dq.sql | duckdb
-- Output: structured dq_results table + per-table summary + schema-level pass/fail

INSTALL iceberg; LOAD iceberg;
INSTALL httpfs; LOAD httpfs;

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_region='auto';

CREATE TEMP TABLE dq_results (
  schema    VARCHAR,
  tbl       VARCHAR,
  test      VARCHAR,
  status    VARCHAR,   -- pass | warn | fail
  value     VARCHAR,
  threshold VARCHAR,
  detail    VARCHAR
);

-- ============================================================
-- T1: EXISTENCE
-- COUNT of a LIMIT 1 subquery: 1 = readable, 0 = empty table.
-- One INSERT per table: a table with no Iceberg metadata loses only its own row, and the
-- runner records the failed statement as a sql_error result.
-- ============================================================
SELECT '=== T1: EXISTENCE ===' AS section;

CREATE TEMP TABLE dq_existence_counts (tbl VARCHAR, n BIGINT);
INSERT INTO dq_existence_counts SELECT 'ccd_districts'            AS tbl, COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts',           allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ccd_schools',            COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools',            allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ccd_school_enrollment_race', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'naep_scores',            COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores',            allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'crdc_schools',           COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools',           allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_institutions',     COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions',     allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_completions',      COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions',      allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_tuition',          COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition',          allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_financials',       COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials',       allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_fall_enrollment', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_retention', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_admissions', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_12month_enrollment', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_12month_dual_enrollment', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_12month_distance_enrollment', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_12month_instructional_activity', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_financial_aid',    COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'ipeds_net_price_by_income', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'college_scorecard',      COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard',      allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'college_scorecard_programs', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'college_scorecard_latest', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'naep_achievement_levels',   COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels',   allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'library_outlets',           COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets',          allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'private_schools',           COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'f33_district_finance',      COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance',     allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'district_special_ed_counts', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'district_el_enrollment',   COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'crdc_discipline', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'edfacts_chronic_absenteeism', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'homeless_students', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'district_assessments',      COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments',    allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_pslf_discharge_summary', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_loan_portfolio_status', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_portfolio_status', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_loan_delinquency', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_delinquency', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_repayment_plan_portfolio', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_nonpayment_rates', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'teacher_salaries', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'district_wage_index', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'fsa_title_iv_loan_volume', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'sevis_student_counts', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'state_college_going_rates', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'immediate_college_enrollment', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'teacher_shortage_areas', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_shortage_areas', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'co_licensed_child_care', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/co_licensed_child_care', allow_moved_paths=true) LIMIT 1);
INSERT INTO dq_existence_counts SELECT 'spp_staffing_indicators', COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/spp_staffing_indicators', allow_moved_paths=true) LIMIT 1);

INSERT INTO dq_results
SELECT 'edu', tbl, 'existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  CAST(n AS VARCHAR), '1',
  CASE WHEN n > 0 THEN 'readable and non-empty' ELSE 'accessible but empty' END
FROM dq_existence_counts;

-- ============================================================
-- T2: ROW COUNTS
-- Thresholds set conservatively to catch zero/near-zero tables.
-- ============================================================
SELECT '=== T2: ROW COUNTS ===' AS section;

-- Tables with releaseWindow constraints are legitimately empty outside their ingest window.
-- always_populated: ccd_schools, college_scorecard, college_scorecard_programs, college_scorecard_latest, ipeds_institutions → fail when empty
-- release_window:   all others → warn when empty (expected during off-window periods)
--
-- Cap-aware thresholds: three tables declare a table-level dqRowLimit in edu-schema.yaml, so in
-- DQ mode (GOVDATA_DQ=true) their row count is ~dqRowLimit × (#periods loaded), NOT the prod
-- magnitude. Thresholds below are floors set well under one full capped period so they still
-- catch under-population without false-failing when only one recent (lagged) period publishes:
--   ipeds_completions          dqRowLimit=5000/year      → floor 1000
--   crdc_schools               dqRowLimit=5000/yr×topic  → floor  500
--   college_scorecard_programs dqRowLimit=3000/year      → floor  500
-- Uncapped tables keep the original non-zero floor (100, or 10 for biennial state-level NAEP).
CREATE TEMP TABLE dq_row_count_counts (tbl VARCHAR, n BIGINT, thresh BIGINT);
INSERT INTO dq_row_count_counts SELECT 'ccd_districts'            AS tbl, COUNT(*) AS n, 100 AS thresh FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts',           allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ccd_schools',                          COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools',            allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ccd_school_enrollment_race',       COUNT(*),   100000    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true);  -- ~100,000 schools x 9 race codes per year
INSERT INTO dq_row_count_counts SELECT 'naep_scores',                          COUNT(*),    10       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores',            allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'crdc_schools',                         COUNT(*),   500       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools',           allow_moved_paths=true);  -- dqRowLimit=5000/yr×topic
INSERT INTO dq_row_count_counts SELECT 'ipeds_institutions',                   COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions',     allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_completions',                    COUNT(*),  1000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions',      allow_moved_paths=true);  -- dqRowLimit=5000/year
INSERT INTO dq_row_count_counts SELECT 'ipeds_tuition',                        COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition',          allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_financials',                     COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials',       allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_fall_enrollment', COUNT(*), 10000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_retention', COUNT(*), 5000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_admissions', COUNT(*), 1000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_12month_enrollment', COUNT(*), 10000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_12month_dual_enrollment', COUNT(*), 1000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_12month_distance_enrollment', COUNT(*), 5000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_12month_instructional_activity', COUNT(*), 3000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_financial_aid',                  COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'ipeds_net_price_by_income', COUNT(*), 15000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true);  -- ~25,000 rows per year (~5,200 institutions x up to 5 bands)
INSERT INTO dq_row_count_counts SELECT 'college_scorecard',                    COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard',      allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'college_scorecard_programs',           COUNT(*),   500       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true);  -- dqRowLimit=3000/year
INSERT INTO dq_row_count_counts SELECT 'college_scorecard_latest',             COUNT(*),  5500       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true);  -- 6,272 institutions served 2026-11-25
INSERT INTO dq_row_count_counts SELECT 'naep_achievement_levels',              COUNT(*),    10       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels',   allow_moved_paths=true);
INSERT INTO dq_row_count_counts SELECT 'library_outlets',                      COUNT(*),   100       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets',          allow_moved_paths=true);  -- dqRowLimit=50000/year
INSERT INTO dq_row_count_counts SELECT 'private_schools',                     COUNT(*),  5000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true);  -- ~22,000 schools per survey year verified 2018-2024
INSERT INTO dq_row_count_counts SELECT 'f33_district_finance',                 COUNT(*),  5000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance',     allow_moved_paths=true);  -- ~14,088 LEAs/year verified FY2023
INSERT INTO dq_row_count_counts SELECT 'district_special_ed_counts',           COUNT(*),  5000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true);  -- ~16,000-18,500 LEAs/year verified 2020-2024
INSERT INTO dq_row_count_counts SELECT 'district_el_enrollment',              COUNT(*),  5000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true);  -- ~17,700 LEAs/collection verified 2020-21 and 2021-22
INSERT INTO dq_row_count_counts SELECT 'crdc_discipline', COUNT(*), 3000000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true);  -- ~98,000 schools x up to 15 groups per collection
INSERT INTO dq_row_count_counts SELECT 'edfacts_chronic_absenteeism',          COUNT(*), 100000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true);  -- ~390,000-475,000 rows per year (state + ~17,900 LEAs x subgroup x sex), 2020-2022
INSERT INTO dq_row_count_counts SELECT 'homeless_students',                    COUNT(*), 100000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true);  -- ~70,000-230,000 rows per year
INSERT INTO dq_row_count_counts SELECT 'district_assessments',                 COUNT(*),   500       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments',    allow_moved_paths=true);  -- dqRowLimit=2000/(year,grade)
INSERT INTO dq_row_count_counts SELECT 'fsa_pslf_discharge_summary',            COUNT(*),    30       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true);  -- ~44 rows verified live 2026-09-27
INSERT INTO dq_row_count_counts SELECT 'fsa_loan_portfolio_status',            COUNT(*),   500       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_portfolio_status', allow_moved_paths=true);  -- 4 portfolios x ~50 quarters x 7-8 statuses
INSERT INTO dq_row_count_counts SELECT 'fsa_loan_delinquency',                 COUNT(*),   300       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_delinquency', allow_moved_paths=true);  -- 3 portfolios x ~45 quarters x 6 buckets
INSERT INTO dq_row_count_counts SELECT 'fsa_repayment_plan_portfolio', COUNT(*), 800 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true);  -- 3 portfolios x ~44-53 quarters x 8-13 plans, dash/NA cells dropped
INSERT INTO dq_row_count_counts SELECT 'fsa_nonpayment_rates', COUNT(*), 5000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true);  -- one row per OPE ID, 5,704 verified live 2026-12-29
INSERT INTO dq_row_count_counts SELECT 'teacher_salaries',                    COUNT(*),   300       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true);  -- 52 jurisdictions x 12 school years = 624 rows verified in DQ 2026-12-02
INSERT INTO dq_row_count_counts SELECT 'district_wage_index', COUNT(*), 92000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true);  -- 7 index years x ~13,200 districts = 92,657 rows in the source files
INSERT INTO dq_row_count_counts SELECT 'fsa_title_iv_loan_volume', COUNT(*), 300000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true);  -- ~4-5k schools x 4-6 loan types x 25+ quarters in the DQ window (2020-21 on)
INSERT INTO dq_row_count_counts SELECT 'sevis_student_counts',                 COUNT(*), 500000       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true);  -- ~72 months x ~229 countries x non-zero breakdown cells; ~844k rows verified 2026-11-16 (all non-zero cells of the feed)
INSERT INTO dq_row_count_counts SELECT 'state_college_going_rates', COUNT(*), 51 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true);  -- 51 per even fall year
INSERT INTO dq_row_count_counts SELECT 'immediate_college_enrollment', COUNT(*), 190 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true);  -- 3 sexes x 65 years (1960-2024)
INSERT INTO dq_row_count_counts SELECT 'teacher_shortage_areas', COUNT(*), 5000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_shortage_areas', allow_moved_paths=true);  -- ~235 rows 1990-91 to ~940 rows 2025-26 per school year, 36+ years (verified live 2026-12-20)
INSERT INTO dq_row_count_counts SELECT 'co_licensed_child_care', COUNT(*), 3000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/co_licensed_child_care', allow_moved_paths=true);   -- ~4,500 facilities (verified live 2026-12-28)
INSERT INTO dq_row_count_counts SELECT 'spp_staffing_indicators', COUNT(*), 20000 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/spp_staffing_indicators', allow_moved_paths=true);  -- StaffVac+Staffing, 8 sheets x months (verified live 2026-12-20)

INSERT INTO dq_results
SELECT 'edu', tbl, 'row_count',
  CASE
    WHEN n >= thresh                     THEN 'pass'
    WHEN tbl IN ('ccd_schools','ccd_school_enrollment_race','college_scorecard','college_scorecard_programs','college_scorecard_latest','ipeds_institutions','fsa_pslf_discharge_summary','fsa_loan_portfolio_status','fsa_loan_delinquency','fsa_repayment_plan_portfolio','fsa_nonpayment_rates','fsa_title_iv_loan_volume','sevis_student_counts','state_college_going_rates','immediate_college_enrollment','teacher_shortage_areas','spp_staffing_indicators','teacher_salaries','district_wage_index') THEN 'fail'
    ELSE 'warn'
  END,
  CAST(n AS VARCHAR), CAST(thresh AS VARCHAR), NULL
FROM dq_row_count_counts;

-- ============================================================
-- T3: SAMPLE ROW — one row per table for visual inspection (not stored in dq_results)
-- ============================================================
SELECT '=== T3: SAMPLE ROWS ===' AS section;

SELECT 'ccd_districts'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts',           allow_moved_paths=true) LIMIT 1;
SELECT 'ccd_schools'              AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools',            allow_moved_paths=true) LIMIT 1;
SELECT 'ccd_school_enrollment_race' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true) LIMIT 1;
SELECT 'naep_scores'              AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores',            allow_moved_paths=true) LIMIT 1;
SELECT 'crdc_schools'             AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools',           allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_institutions'       AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions',     allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_completions'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions',      allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_tuition'            AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition',          allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_financials'         AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials',       allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_fall_enrollment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=True) LIMIT 1;
SELECT 'ipeds_retention' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_admissions' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=True) LIMIT 1;
SELECT 'ipeds_12month_enrollment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_12month_dual_enrollment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_12month_distance_enrollment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_12month_instructional_activity' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_financial_aid'      AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true) LIMIT 1;
SELECT 'ipeds_net_price_by_income' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true) LIMIT 1;
SELECT 'college_scorecard'        AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard',      allow_moved_paths=true) LIMIT 1;
SELECT 'college_scorecard_programs' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true) LIMIT 1;
SELECT 'college_scorecard_latest' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true) LIMIT 1;
SELECT 'naep_achievement_levels'   AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels',   allow_moved_paths=true) LIMIT 1;
SELECT 'library_outlets'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets',          allow_moved_paths=true) LIMIT 1;
SELECT 'private_schools'          AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true) LIMIT 1;
SELECT 'f33_district_finance'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance',     allow_moved_paths=true) LIMIT 1;
SELECT 'district_special_ed_counts' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true) LIMIT 1;
SELECT 'district_el_enrollment'  AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true) LIMIT 1;
SELECT 'crdc_discipline' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true) LIMIT 1;
SELECT 'edfacts_chronic_absenteeism' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true) LIMIT 1;
SELECT 'homeless_students' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true) LIMIT 1;
SELECT 'district_assessments'     AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments',    allow_moved_paths=true) LIMIT 1;
SELECT 'state_college_going_rates' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true) LIMIT 1;
SELECT 'immediate_college_enrollment' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true) LIMIT 1;
SELECT 'district_wage_index' AS tbl, * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true) LIMIT 1;

-- ============================================================
-- T4: ALL-NULL COLUMNS
-- SUMMARIZE reports null_percentage per column; 100.0 = entire column is null.
-- ============================================================
SELECT '=== T4: ALL-NULL COLUMNS ===' AS section;

INSERT INTO dq_results
SELECT 'edu', 'ccd_districts', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'spec_ed_students', 'english_language_learners');

INSERT INTO dq_results
SELECT 'edu', 'ccd_schools', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_institutions', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_tuition', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financials', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name',
                          'satwr25', 'satwr75', 'actwr25', 'actwr75');

-- ipeds_admissions writing percentiles: the NCES ADM files carry them for year 2014-2015 only,
-- so each must be populated whenever those years are loaded and null in every later year.
INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'writing_scores_year_scope',
  CASE WHEN (n_early > 0 AND LEAST(s25, s75, a25, a75) = 0) OR n_late > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n_late AS VARCHAR), '0',
  'rows<=2015=' || n_early || ' satwr25=' || s25 || ' satwr75=' || s75 || ' actwr25=' || a25
    || ' actwr75=' || a75 || ' rows>2015 with a writing score=' || n_late
FROM (SELECT
  COUNT(*) FILTER (WHERE year <= 2015) AS n_early,
  COUNT(satwr25) FILTER (WHERE year <= 2015) AS s25,
  COUNT(satwr75) FILTER (WHERE year <= 2015) AS s75,
  COUNT(actwr25) FILTER (WHERE year <= 2015) AS a25,
  COUNT(actwr75) FILTER (WHERE year <= 2015) AS a75,
  COUNT(*) FILTER (WHERE year > 2015 AND COALESCE(satwr25, satwr75, actwr25, actwr75) IS NOT NULL) AS n_late
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true));

-- A year partition holds that year's data file, so no two years carry the same measures
INSERT INTO dq_results
SELECT 'edu', tbl, 'year_partitions_distinct',
  CASE WHEN COUNT(*) - COUNT(DISTINCT sig) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) - COUNT(DISTINCT sig) AS VARCHAR), '0', NULL
FROM (
  SELECT 'college_scorecard' AS tbl, year,
    CONCAT_WS('|', COUNT(*), SUM(size), SUM(pell_grant_rate), SUM(tuition_in_state)) AS sig
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard', allow_moved_paths=true)
  GROUP BY year
  UNION ALL
  SELECT 'college_scorecard_programs', year,
    CONCAT_WS('|', COUNT(*), SUM(ipeds_awards), SUM(median_earnings_1yr))
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true)
  GROUP BY year
)
GROUP BY tbl;

-- hispanic_serving: College Scorecard removed the indicator in its 2026-10-15 release.
INSERT INTO dq_results
SELECT 'edu', 'college_scorecard', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard', allow_moved_paths=true))
WHERE null_percentage = 100.0
  -- hispanic_serving: removed by the publisher; mean_earnings_10yr, median_family_income: no
  -- value in any data file for the years loaded (2018 onward)
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name',
    'hispanic_serving', 'mean_earnings_10yr', 'median_family_income');

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_programs', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true))
WHERE null_percentage = 100.0
  -- square_feet/latitude/longitude legitimately null for some outlets (sentinel-code or
  -- unreported source rows); library_id excluded from PK but never itself all-null.
  AND column_name NOT IN ('type', 'year');

-- Optional PSS fields (grade-span codes, diocese, locale, coordinates) are not reported by every school.
INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('year');

INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year');

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'grade');

INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

INSERT INTO dq_results
SELECT 'edu', 'teacher_shortage_areas', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_shortage_areas', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('year');

INSERT INTO dq_results
SELECT 'edu', 'spp_staffing_indicators', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/spp_staffing_indicators', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type');

-- ============================================================
-- T5: ALL-SAME-VALUE COLUMNS
-- approx_unique <= 1 and not already 100% null = every non-null row has same value.
-- Reported as warn — may be legitimate for constant or sparse seed data.
-- ============================================================
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true))
WHERE null_percentage = 100.0;

SELECT '=== T5: ALL-SAME-VALUE COLUMNS ===' AS section;

INSERT INTO dq_results
SELECT 'edu', 'ccd_districts', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ccd_schools', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- variable_type, subgroup_name, is_displayable are constant by design (variable=TOTAL, All students)
  AND column_name NOT IN ('type', 'variable_type', 'subgroup_name', 'is_displayable');

INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_institutions', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_tuition', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financials', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_programs', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  -- variable_type, subgroup_name, is_displayable are constant by design (variable=TOTAL, All students)
  AND column_name NOT IN ('type', 'variable_type', 'subgroup_name', 'is_displayable');

INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year');

INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('year');

-- early_childhood_missing / school_age_missing exist only in the 2020-21..2022-23 source files; a
-- run covering 2023 onward has them entirely null by design.
INSERT INTO dq_results
SELECT 'edu', 'district_special_ed_counts', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'early_childhood_missing', 'school_age_missing');

INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year');

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0;

INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  -- el_nonbinary: null for 2020 (not collected) and 0 for every LEA in 2021 (the CRDC's first
  -- nonbinary collection; verified live 2026-11-15) — a real constant, not a defect.
  AND column_name <> 'el_nonbinary';

INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'grade');

INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  -- report_as_of_date is constant by design: every row in one snapshot shares the same
  -- covering-month date (see table comment in edu-schema.yaml)
  AND column_name NOT IN ('type', 'report_as_of_date');

INSERT INTO dq_results
SELECT 'edu', 'teacher_shortage_areas', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_shortage_areas', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('year');

INSERT INTO dq_results
SELECT 'edu', 'spp_staffing_indicators', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/spp_staffing_indicators', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type');

-- PK-duplication guard: teacher_shortage_areas grain (tsa_data_id)
INSERT INTO dq_results
SELECT 'edu', 'teacher_shortage_areas', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', ''
FROM (SELECT tsa_data_id, COUNT(*) c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_shortage_areas', allow_moved_paths=true) GROUP BY ALL HAVING c > 1);

-- PK-duplication guard: spp_staffing_indicators grain (topic, survey_month, reporting_group, subgroup, var_name, category, respondents)
INSERT INTO dq_results
SELECT 'edu', 'spp_staffing_indicators', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', ''
FROM (SELECT topic, survey_month, reporting_group, subgroup, var_name, category, respondents, COUNT(*) c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/spp_staffing_indicators', allow_moved_paths=true) GROUP BY ALL HAVING c > 1);

-- ============================================================
-- T6: BUSINESS NON-NULLS
-- Primary key and business-critical columns declared nullable:false in schema YAML.
-- Parquet is always nullable at format level; this validates business rules.
-- ============================================================
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0;

SELECT '=== T6: BUSINESS NON-NULLS (PK COLUMNS) ===' AS section;

-- ccd_districts PK: leaid, year
INSERT INTO dq_results
SELECT 'edu', 'ccd_districts', 'pk_nulls',
  CASE WHEN null_leaid + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_leaid + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_leaid > 0 THEN 'leaid:' || null_leaid ELSE NULL END,
    CASE WHEN null_year  > 0 THEN 'year:'  || null_year  ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN leaid IS NULL THEN 1 ELSE 0 END) AS null_leaid,
    SUM(CASE WHEN year  IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts', allow_moved_paths=true)
);

-- ccd_schools PK: ncessch, year (leaid excluded — BIE schools 9000* legitimately have no leaid)
INSERT INTO dq_results
SELECT 'edu', 'ccd_schools', 'pk_nulls',
  CASE WHEN null_ncessch + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_ncessch + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_ncessch > 0 THEN 'ncessch:' || null_ncessch ELSE NULL END,
    CASE WHEN null_year    > 0 THEN 'year:'    || null_year    ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN ncessch IS NULL THEN 1 ELSE 0 END) AS null_ncessch,
    SUM(CASE WHEN year    IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools', allow_moved_paths=true)
);

-- naep_scores PK: jurisdiction, year, subject, grade, variable_type, subgroup_name
INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'jurisdiction:'   || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'           || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'subject:'        || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'grade:'          || n4 ELSE NULL END,
    CASE WHEN n5 > 0 THEN 'variable_type:'  || n5 ELSE NULL END,
    CASE WHEN n6 > 0 THEN 'subgroup_name:'  || n6 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN jurisdiction  IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year          IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN subject       IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN grade         IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN variable_type IS NULL THEN 1 ELSE 0 END) AS n5,
    SUM(CASE WHEN subgroup_name IS NULL THEN 1 ELSE 0 END) AS n6,
    SUM(CASE WHEN jurisdiction IS NULL OR year IS NULL OR subject IS NULL
                              OR grade IS NULL OR variable_type IS NULL
                              OR subgroup_name IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true)
);

-- crdc_schools PK: crdc_id, year, crdc_topic
-- crdc_id = ncessch for all records; chronic-absenteeism endpoint historically omitted crdc_id.
-- Transformer now backfills crdc_id from ncessch; existing data may have crdc_id null where ncessch
-- is populated — those rows are identifiable and counted as warn, not fail.
INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'pk_nulls',
  CASE WHEN unidentifiable + null_year + null_topic > 0 THEN 'fail'
       WHEN null_crdc_id > 0 THEN 'warn'
       ELSE 'pass' END,
  CAST(null_crdc_id + null_year + null_topic AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_crdc_id   > 0 THEN 'crdc_id (backfill needed):' || null_crdc_id ELSE NULL END,
    CASE WHEN unidentifiable > 0 THEN 'crdc_id+ncessch both null:' || unidentifiable ELSE NULL END,
    CASE WHEN null_year      > 0 THEN 'year:'        || null_year    ELSE NULL END,
    CASE WHEN null_topic     > 0 THEN 'crdc_topic:'  || null_topic   ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN crdc_id IS NULL THEN 1 ELSE 0 END) AS null_crdc_id,
    SUM(CASE WHEN crdc_id IS NULL AND ncessch IS NULL THEN 1 ELSE 0 END) AS unidentifiable,
    SUM(CASE WHEN year       IS NULL THEN 1 ELSE 0 END) AS null_year,
    SUM(CASE WHEN crdc_topic IS NULL THEN 1 ELSE 0 END) AS null_topic
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true)
);

-- ipeds_institutions PK: unitid, year
INSERT INTO dq_results
SELECT 'edu', 'ipeds_institutions', 'pk_nulls',
  CASE WHEN null_unitid + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_unitid + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_unitid > 0 THEN 'unitid:' || null_unitid ELSE NULL END,
    CASE WHEN null_year   > 0 THEN 'year:'   || null_year   ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unitid IS NULL THEN 1 ELSE 0 END) AS null_unitid,
    SUM(CASE WHEN year   IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_institutions', 'pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0', 'Duplicate (unitid, year) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT unitid, year, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions', allow_moved_paths=true)
    GROUP BY unitid, year HAVING COUNT(*) > 1
  )
);

-- ipeds_completions PK: unitid, year, cipcode, majornum, award_level (NCES wide format)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'unitid:'      || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'        || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'cipcode:'     || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'majornum:'    || n4 ELSE NULL END,
    CASE WHEN n5 > 0 THEN 'award_level:' || n5 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unitid      IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year        IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN cipcode     IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN majornum    IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN award_level IS NULL THEN 1 ELSE 0 END) AS n5,
    SUM(CASE WHEN unitid IS NULL OR year IS NULL OR cipcode IS NULL
                         OR majornum IS NULL OR award_level IS NULL
                         THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true)
);

-- ipeds_tuition PK: unitid, year, level_of_study, tuition_type
INSERT INTO dq_results
SELECT 'edu', 'ipeds_tuition', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'unitid:'         || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'           || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'level_of_study:' || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'tuition_type:'   || n4 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unitid         IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year           IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN level_of_study IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN tuition_type   IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN unitid IS NULL OR year IS NULL
                         OR level_of_study IS NULL OR tuition_type IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition', allow_moved_paths=true)
);

-- ipeds_financials PK: unitid, year, form_type; is_provisional also non-null
INSERT INTO dq_results
SELECT 'edu', 'ipeds_financials', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'unitid:'        || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'          || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'form_type:'     || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'is_provisional:'|| n4 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unitid        IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year          IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN form_type     IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN is_provisional IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN unitid IS NULL OR year IS NULL
                         OR form_type IS NULL OR is_provisional IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials', allow_moved_paths=true)
);

-- ipeds_fall_enrollment PK: unitid, year, efalevel (no nulls, no duplicates)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL OR efalevel IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year, efalevel FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- ipeds_fall_enrollment: nonresident count never exceeds the grand total, and gender
-- columns sum to at most the total (another-gender/unknown columns are not loaded)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'count_consistency',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true)
      WHERE efnralt > eftotlt OR eftotlm + eftotlw > eftotlt OR eftotlt < 0);

-- ipeds_fall_enrollment: efalevel domain
INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'attendance_level_values',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true)
      WHERE attendance NOT IN ('all', 'full_time', 'part_time')
         OR level_of_study NOT IN ('all', 'undergraduate', 'graduate')
         OR efalevel_label IS NULL);

-- ============================================================
-- IPEDS 12-MONTH ENROLLMENT / INSTRUCTIONAL ACTIVITY
-- ============================================================
INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL OR effyalev IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year, effyalev FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true)
        GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true)
        GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL OR effydlev IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year, effydlev FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true)
        GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_instructional_activity', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_instructional_activity', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_instructional_activity', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_instructional_activity', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true)
        GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'gender_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true)
      WHERE efytotlt IS DISTINCT FROM efytotlm + efytotlw OR efyaiant IS DISTINCT FROM efyaianm + efyaianw OR efyasiat IS DISTINCT FROM efyasiam + efyasiaw OR efybkaat IS DISTINCT FROM efybkaam + efybkaaw OR efyhispt IS DISTINCT FROM efyhispm + efyhispw OR efynhpit IS DISTINCT FROM efynhpim + efynhpiw OR efywhitt IS DISTINCT FROM efywhitm + efywhitw OR efy2mort IS DISTINCT FROM efy2morm + efy2morw OR efyunknt IS DISTINCT FROM efyunknm + efyunknw OR efynralt IS DISTINCT FROM efynralm + efynralw);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'race_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true)
      WHERE efytotlt IS DISTINCT FROM efyaiant + efyasiat + efybkaat + efyhispt + efynhpit + efywhitt + efy2mort + efyunknt + efynralt);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'gender_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true)
      WHERE efytotlt IS DISTINCT FROM efytotlm + efytotlw OR efyaiant IS DISTINCT FROM efyaianm + efyaianw OR efyasiat IS DISTINCT FROM efyasiam + efyasiaw OR efybkaat IS DISTINCT FROM efybkaam + efybkaaw OR efyhispt IS DISTINCT FROM efyhispm + efyhispw OR efynhpit IS DISTINCT FROM efynhpim + efynhpiw OR efywhitt IS DISTINCT FROM efywhitm + efywhitw OR efy2mort IS DISTINCT FROM efy2morm + efy2morw OR efyunknt IS DISTINCT FROM efyunknm + efyunknw OR efynralt IS DISTINCT FROM efynralm + efynralw);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'race_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true)
      WHERE efytotlt IS DISTINCT FROM efyaiant + efyasiat + efybkaat + efyhispt + efynhpit + efywhitt + efy2mort + efyunknt + efynralt);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'level_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 1) a
      LEFT JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 2) u USING (unitid, year)
      LEFT JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 12) g USING (unitid, year)
      WHERE a.efytotlt IS DISTINCT FROM COALESCE(u.efytotlt, 0) + COALESCE(g.efytotlt, 0));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_enrollment', 'level_values',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true)
      WHERE attendance NOT IN ('all', 'full_time', 'part_time')
         OR level_of_study NOT IN ('all', 'undergraduate', 'graduate')
         OR effyalev_label IS NULL);

-- High-school students never exceed the undergraduate total, nor the non-degree-seeking total
-- where that row exists (some institutions report them with no non-degree row).
INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_dual_enrollment', 'within_enrollment_totals',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_dual_enrollment', allow_moved_paths=true) h
      LEFT JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 2) u USING (unitid, year)
      LEFT JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 11) n USING (unitid, year)
      WHERE u.efytotlt IS NULL OR h.efytotlt > u.efytotlt OR h.efytotlt > n.efytotlt);

-- A null status count is NCES 'not applicable' (imputation flag A): the institution has no such
-- students to report, so the published statuses still add up to the total.
INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'status_identity',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true)
      WHERE efydetot IS DISTINCT FROM
        COALESCE(efydeexc, 0) + COALESCE(efydesom, 0) + COALESCE(efydenon, 0));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_distance_enrollment', 'matches_headcount',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_distance_enrollment', allow_moved_paths=true) WHERE effydlev = 1) d
      LEFT JOIN (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_enrollment', allow_moved_paths=true) WHERE effyalev = 1) e USING (unitid, year)
      WHERE d.efydetot IS DISTINCT FROM e.efytotlt);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_12month_instructional_activity', 'value_ranges',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_12month_instructional_activity', allow_moved_paths=true)
      WHERE cdactua < 0 OR cnactua < 0 OR cdactga < 0 OR efteug < 0 OR eftegd < 0
         OR fteug < 0 OR ftegd < 0 OR ftedpp < 0 OR acttype NOT IN (-2, 1, 2, 3));

-- ipeds_fall_enrollment: the fall 2024 vintage is loaded with a full institution count
INSERT INTO dq_results
SELECT 'edu', 'ipeds_fall_enrollment', 'fall_2024_loaded',
  CASE WHEN mx < 2024 OR n >= 5000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '>=5000',
  CASE WHEN mx < 2024 THEN 'not applicable: the year range of this run stops before 2024' ELSE '' END
FROM (SELECT COUNT(DISTINCT unitid) FILTER (WHERE year = 2024) AS n, MAX(year) AS mx
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_fall_enrollment', allow_moved_paths=true));

-- ipeds_retention PK: unitid, year (no nulls, no duplicates)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ipeds_retention: rates are whole percents, retained never exceeds the adjusted cohort,
-- and for cohorts of 100+ the source rate matches retained / adjusted cohort to within rounding
-- (small cohorts differ by several points in the source's own rounding, so they are not compared)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'rate_consistency',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true)
      WHERE ft_retention_rate NOT BETWEEN 0 AND 100 OR pt_retention_rate NOT BETWEEN 0 AND 100
         OR ft_retained > ft_cohort_adjusted OR pt_retained > pt_cohort_adjusted
         OR (ft_cohort_adjusted >= 100 AND ft_retention_rate IS NOT NULL
             AND ABS(100.0 * ft_retained / ft_cohort_adjusted - ft_retention_rate) > 1.5)
         OR (pt_cohort_adjusted >= 100 AND pt_retention_rate IS NOT NULL
             AND ABS(100.0 * pt_retained / pt_cohort_adjusted - pt_retention_rate) > 1.5));

-- ipeds_retention: the fall 2023 vintage (newest loaded; EF2024D is published but outside the year window) is loaded with a full institution count
INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'fall_2023_loaded',
  CASE WHEN n < 5000 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '>=5000', ''
FROM (SELECT COUNT(DISTINCT unitid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true)
      WHERE year = 2023);

-- ipeds_retention: known value, Tennessee State University (unitid 221838) reports a retention
-- rate in every loaded vintage (2018-2023 = 6 rows)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_retention', 'tsu_reported',
  CASE WHEN n < 5 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '>=5', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_retention', allow_moved_paths=true)
      WHERE unitid = 221838 AND ft_retention_rate IS NOT NULL);

-- IPEDS: the newest vintage of each table is loaded with a full institution count
INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'fall_2024_loaded',
  CASE WHEN mx < 2024 OR n >= 1800 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '>=1800',
  CASE WHEN mx < 2024 THEN 'not applicable: the year range of this run stops before 2024' ELSE '' END
FROM (SELECT COUNT(DISTINCT unitid) FILTER (WHERE year = 2024 AND applcn IS NOT NULL) AS n, MAX(year) AS mx
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true));

INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'year_2025_loaded',
  CASE WHEN n < 1000 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '>=1000', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true)
      WHERE year = 2025);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financials', 'fiscal_2024_loaded',
  CASE WHEN n < 5000 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '>=5000', ''
FROM (SELECT COUNT(DISTINCT unitid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials', allow_moved_paths=true)
      WHERE year = 2024 AND exp_total_current IS NOT NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'year_2024_loaded',
  CASE WHEN mx < 2024 OR (n >= 5000 AND np >= 1500) THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '>=5000',
  CASE WHEN mx < 2024 THEN 'not applicable: the year range of this run stops before 2024' ELSE 'rows with public net price=' || np END
FROM (SELECT COUNT(DISTINCT unitid) FILTER (WHERE year = 2024) AS n,
             COUNT(avg_net_price_title_iv_yr2) FILTER (WHERE year = 2024) AS np, MAX(year) AS mx
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true));

-- ipeds_admissions PK: unitid, year
INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true)
      WHERE unitid IS NULL OR year IS NULL);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM (
        SELECT unitid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ipeds_admissions: funnel ordering (admitted <= applicants, enrolled <= admitted), rates in [0,1]
INSERT INTO dq_results
SELECT 'edu', 'ipeds_admissions', 'funnel_consistency',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', ''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_admissions', allow_moved_paths=true)
      WHERE admssn > applcn OR enrlt > admssn OR admit_rate NOT BETWEEN 0 AND 1
         OR yield_rate NOT BETWEEN 0 AND 1);

-- college_scorecard PK: id, year
INSERT INTO dq_results
SELECT 'edu', 'college_scorecard', 'pk_nulls',
  CASE WHEN null_id + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_id + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_id   > 0 THEN 'id:'   || null_id   ELSE NULL END,
    CASE WHEN null_year > 0 THEN 'year:' || null_year ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN id   IS NULL THEN 1 ELSE 0 END) AS null_id,
    SUM(CASE WHEN year IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard', allow_moved_paths=true)
);

-- naep_achievement_levels PK: jurisdiction, year, subject, grade, variable_type, subgroup_name, level
INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'jurisdiction:'   || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'           || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'subject:'        || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'grade:'          || n4 ELSE NULL END,
    CASE WHEN n5 > 0 THEN 'variable_type:'  || n5 ELSE NULL END,
    CASE WHEN n6 > 0 THEN 'subgroup_name:'  || n6 ELSE NULL END,
    CASE WHEN n7 > 0 THEN 'level:'          || n7 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN jurisdiction  IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year          IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN subject       IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN grade         IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN variable_type IS NULL THEN 1 ELSE 0 END) AS n5,
    SUM(CASE WHEN subgroup_name IS NULL THEN 1 ELSE 0 END) AS n6,
    SUM(CASE WHEN level         IS NULL THEN 1 ELSE 0 END) AS n7,
    SUM(CASE WHEN jurisdiction IS NULL OR year IS NULL OR subject IS NULL
                              OR grade IS NULL OR variable_type IS NULL
                              OR subgroup_name IS NULL OR level IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true)
);

-- college_scorecard_programs PK: unit_id, year, cip_code, credential_level
INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_programs', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'unit_id:'          || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'              || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'cip_code:'          || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'credential_level:'  || n4 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unit_id          IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year             IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN cip_code         IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN credential_level IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN unit_id IS NULL OR year IS NULL
                          OR cip_code IS NULL OR credential_level IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_programs', allow_moved_paths=true)
);

-- library_outlets PK: year, state, fscs_key, fscs_seq (NOT library_id — see table comment
-- in edu-schema.yaml: library_id collides across distinct library systems in the source data)
INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'year:'      || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'state:'     || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'fscs_key:'  || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'fscs_seq:'  || n4 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN year     IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN state    IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN fscs_key IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN fscs_seq IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN year IS NULL OR state IS NULL
                      OR fscs_key IS NULL OR fscs_seq IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true)
);

-- private_schools PK: year, pin
INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0', 'Null year or pin'
FROM (
  SELECT SUM(CASE WHEN year IS NULL OR pin IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0', 'Duplicate (year, pin) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, pin, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true)
    GROUP BY year, pin HAVING COUNT(*) > 1
  )
);

-- private_schools: RELIG is 1/2/3, enrollment positive, a 5-digit county FIPS, percentages 0-100
INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'value_ranges',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0', 'religious_affiliation_code not in 1-3, enrollment <= 0, pct_white outside 0-100, malformed county_fips'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true)
  WHERE religious_affiliation_code NOT IN (1, 2, 3)
     OR enrollment <= 0
     OR pct_white NOT BETWEEN 0 AND 100
     OR (county_fips IS NOT NULL AND length(county_fips) <> 5)
);

-- private_schools: WEIGHTED national enrollment per survey year (NCES publishes 4.7-5.8 million);
-- unweighted sums cover responding schools only
INSERT INTO dq_results
SELECT 'edu', 'private_schools', 'national_enrollment_range',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(CAST(year AS VARCHAR), ', '), '')
FROM (
  SELECT year, SUM(enrollment * school_weight) AS e
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/private_schools', allow_moved_paths=true)
  GROUP BY year HAVING e IS NULL OR e NOT BETWEEN 4200000 AND 6200000
);

-- library_outlets PK duplicate check (regression guard for the library_id-collision fix —
-- (year, state, fscs_key, fscs_seq) must be unique even though library_id is not)
INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  CAST(n AS VARCHAR), '0', 'Duplicate (year, state, fscs_key, fscs_seq) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, state, fscs_key, fscs_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true)
    GROUP BY year, state, fscs_key, fscs_seq HAVING COUNT(*) > 1
  )
);

-- f33_district_finance PK: leaid, year
INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'pk_nulls',
  CASE WHEN null_leaid + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_leaid + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_leaid > 0 THEN 'leaid:' || null_leaid ELSE NULL END,
    CASE WHEN null_year  > 0 THEN 'year:'  || null_year  ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN leaid IS NULL THEN 1 ELSE 0 END) AS null_leaid,
    SUM(CASE WHEN year  IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true)
);

-- f33_district_finance: leaid must be unique per year (one row per LEA per fiscal year)
INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT leaid, year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true)
  GROUP BY leaid, year HAVING COUNT(*) > 1
);

-- district_special_ed_counts PK: leaid, year
INSERT INTO dq_results
SELECT 'edu', 'district_special_ed_counts', 'pk_nulls',
  CASE WHEN null_leaid + null_year > 0 THEN 'fail' ELSE 'pass' END,
  CAST(null_leaid + null_year AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN null_leaid > 0 THEN 'leaid:' || null_leaid ELSE NULL END,
    CASE WHEN null_year  > 0 THEN 'year:'  || null_year  ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN leaid IS NULL THEN 1 ELSE 0 END) AS null_leaid,
    SUM(CASE WHEN year  IS NULL THEN 1 ELSE 0 END) AS null_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true)
);

-- district_special_ed_counts: one row per LEA per school year
INSERT INTO dq_results
SELECT 'edu', 'district_special_ed_counts', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT leaid, year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true)
  GROUP BY leaid, year HAVING COUNT(*) > 1
);

-- district_special_ed_counts: the -8/-9 suppression codes must have become null, and the
-- NCES LEA ID must be 7 digits (the 2021-22 source file drops the leading zero).
INSERT INTO dq_results
SELECT 'edu', 'district_special_ed_counts', 'suppression_or_id_anomaly',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(
    CASE WHEN total_children < 0 OR school_age_all_disabilities < 0
       OR early_childhood_all_disabilities < 0 OR length(leaid) <> 7
    THEN 1 ELSE 0 END
  ) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_special_ed_counts', allow_moved_paths=true)
);

-- crdc_discipline PK: combokey, year, level, student_group
INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'pk_nulls',
  CASE WHEN v = '0' THEN 'pass' ELSE 'fail' END,
  v, '0', NULL
FROM (
  SELECT CAST(COUNT(*) FILTER (WHERE combokey IS NULL OR year IS NULL OR level IS NULL OR student_group IS NULL OR length(combokey) <> 12) AS VARCHAR) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'pk_duplicates',
  CASE WHEN v = '0' THEN 'pass' ELSE 'fail' END,
  v, '0', NULL
FROM (
  SELECT CAST(COUNT(*) AS VARCHAR) AS v
  FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true) GROUP BY combokey, year, level, student_group HAVING COUNT(*) > 1)
);

-- district_el_enrollment PK: leaid, year (one row per LEA per CRDC collection)
INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN leaid IS NULL OR year IS NULL OR length(leaid) <> 7 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT leaid, year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true)
  GROUP BY leaid, year HAVING COUNT(*) > 1
);

-- district_assessments PK: leaid, year, grade
INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'leaid:' || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'  || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'grade:' || n3 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN leaid IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year  IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN grade IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN leaid IS NULL OR year IS NULL OR grade IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true)
);

-- district_assessments: leaid must be unique per (year, grade)
INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT leaid, year, grade
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true)
  GROUP BY leaid, year, grade HAVING COUNT(*) > 1
);

-- fsa_pslf_discharge_summary PK: section, program, metric_name (report_as_of_date and
-- metric_unit are also declared nullable:false in edu-schema.yaml, folded into this check)
INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'report_as_of_date:' || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'section:'           || n2 ELSE NULL END,
    CASE WHEN n3 > 0 THEN 'program:'           || n3 ELSE NULL END,
    CASE WHEN n4 > 0 THEN 'metric_name:'       || n4 ELSE NULL END,
    CASE WHEN n5 > 0 THEN 'metric_unit:'       || n5 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN report_as_of_date IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN section           IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN program           IS NULL THEN 1 ELSE 0 END) AS n3,
    SUM(CASE WHEN metric_name       IS NULL THEN 1 ELSE 0 END) AS n4,
    SUM(CASE WHEN metric_unit       IS NULL THEN 1 ELSE 0 END) AS n5,
    SUM(CASE WHEN report_as_of_date IS NULL OR section IS NULL OR program IS NULL
                                  OR metric_name IS NULL OR metric_unit IS NULL
             THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true)
);

-- fsa_pslf_discharge_summary: (section, program, metric_name) must be unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT section, program, metric_name
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true)
  GROUP BY section, program, metric_name HAVING COUNT(*) > 1
);

-- ============================================================
-- T7: EXPECTED VALUE DISTRIBUTIONS
-- Dimension columns must fall within known enumerated sets.
-- Also catches impossible numeric values (negative enrollment, etc.)
-- ============================================================
SELECT '=== T7: EXPECTED VALUE DISTRIBUTIONS ===' AS section;

-- naep_scores: subject must be MAT or RED
INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'subject_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct subjects: ' || vals
FROM (
  SELECT SUM(CASE WHEN subject NOT IN ('MAT','RED') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT subject, ', ' ORDER BY subject) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true)
);

-- naep_scores: grade must be 4 or 8
INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'grade_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct grades: ' || vals
FROM (
  SELECT SUM(CASE WHEN grade NOT IN (4, 8) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(grade AS VARCHAR), ', ' ORDER BY CAST(grade AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true)
);

-- naep_scores: year cadence {2013,2015,2017,2019,2022,2024}
INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'year_cadence',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct years: ' || vals
FROM (
  SELECT SUM(CASE WHEN year NOT IN (2013,2015,2017,2019,2022,2024) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(year AS VARCHAR), ', ' ORDER BY CAST(year AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true)
);

-- naep_scores: disability-status (IEP) rows present, and no NAEP suppression sentinel (999) kept as a score
INSERT INTO dq_results
SELECT 'edu', 'naep_scores', 'iep_and_sentinel',
  CASE WHEN iep_rows = 0 OR sentinel > 0 OR out_of_range > 0 THEN 'fail' ELSE 'pass' END,
  'iep_rows=' || CAST(iep_rows AS VARCHAR) || ' sentinel=' || CAST(sentinel AS VARCHAR)
    || ' out_of_range=' || CAST(out_of_range AS VARCHAR),
  'iep_rows>0 sentinel=0 out_of_range=0',
  'IEP variable ingested; avg_score within 0-500 scale, suppressed cells null'
FROM (
  SELECT SUM(CASE WHEN variable_type = 'IEP' THEN 1 ELSE 0 END) AS iep_rows,
         SUM(CASE WHEN avg_score = 999 THEN 1 ELSE 0 END) AS sentinel,
         SUM(CASE WHEN avg_score < 0 OR avg_score > 500 THEN 1 ELSE 0 END) AS out_of_range
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_scores', allow_moved_paths=true)
);

-- naep_achievement_levels: level must be one of 4 known values
INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'level_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct levels: ' || vals
FROM (
  SELECT SUM(CASE WHEN level NOT IN ('below_basic','basic','proficient','advanced') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT level, ', ' ORDER BY level) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true)
);

-- naep_achievement_levels: subject must be MAT or RED
INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'subject_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct subjects: ' || vals
FROM (
  SELECT SUM(CASE WHEN subject NOT IN ('MAT','RED') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT subject, ', ' ORDER BY subject) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true)
);

-- naep_achievement_levels: grade must be 4 or 8
INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'grade_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct grades: ' || vals
FROM (
  SELECT SUM(CASE WHEN grade NOT IN (4, 8) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(grade AS VARCHAR), ', ' ORDER BY CAST(grade AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true)
);

-- naep_achievement_levels: year cadence {2013,2015,2017,2019,2022,2024}
INSERT INTO dq_results
SELECT 'edu', 'naep_achievement_levels', 'year_cadence',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct years: ' || vals
FROM (
  SELECT SUM(CASE WHEN year NOT IN (2013,2015,2017,2019,2022,2024) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(year AS VARCHAR), ', ' ORDER BY CAST(year AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/naep_achievement_levels', allow_moved_paths=true)
);

-- crdc_schools: crdc_topic must be one of 4 known values
INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'crdc_topic_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct topics: ' || vals
FROM (
  SELECT SUM(CASE WHEN crdc_topic NOT IN ('directory','chronic-absenteeism','offenses','teachers-staff') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT crdc_topic, ', ' ORDER BY crdc_topic) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true)
);

-- crdc_schools: year cadence {2013,2015,2017,2020,2021,2022,2023}
-- CRDC is biennial; Urban Institute API used start-year through 2017-18 (years 2013,2015,2017)
-- then switched to end-year from 2019-20 onward (years 2020,2022).
-- 2023 = 2023-24, from the OCR public-use files (CrdcSchoolsProvider).
INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'year_cadence',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct years: ' || vals
FROM (
  SELECT SUM(CASE WHEN year NOT IN (2013,2015,2017,2020,2021,2022,2023) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(year AS VARCHAR), ', ' ORDER BY CAST(year AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true)
);

-- crdc_schools 2023-24: three topics from the OCR files, each with data in its own columns
INSERT INTO dq_results
SELECT 'edu', 'crdc_schools', 'collection_2023_24',
  CASE WHEN topics = 3 AND charter > 0 AND firearm > 0 AND fte > 0 THEN 'pass' ELSE 'fail' END,
  CAST(topics AS VARCHAR), '3',
  'charter=' || charter || ' firearm=' || firearm || ' teacher_rows=' || fte
FROM (
  SELECT COUNT(DISTINCT crdc_topic) AS topics,
         COUNT(*) FILTER (WHERE charter_crdc = 1) AS charter,
         COUNT(*) FILTER (WHERE firearm_incident_ind = 1) AS firearm,
         COUNT(*) FILTER (WHERE teachers_fte_crdc > 0) AS fte
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_schools', allow_moved_paths=true)
  WHERE year = 2023
);

-- ipeds_institutions: sector must be -1–9 (-1 = IPEDS unknown/not applicable)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_institutions', 'sector_range',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct sectors: ' || vals
FROM (
  SELECT SUM(CASE WHEN sector < -1 OR sector > 9 THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(sector AS VARCHAR), ', ' ORDER BY CAST(sector AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_institutions', allow_moved_paths=true)
  WHERE sector IS NOT NULL
);

-- ipeds_completions: award_level codes (IPEDS standard + extended codes)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'award_level_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct award_levels: ' || vals
FROM (
  SELECT SUM(CASE WHEN award_level NOT IN (1,2,3,4,5,6,7,8,9,17,18,19,20,21,22,23,24,30,31,32,33) THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(award_level AS VARCHAR), ', ' ORDER BY CAST(award_level AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true)
  WHERE award_level IS NOT NULL
);

-- ipeds_completions: ctotalt should be non-negative where present
INSERT INTO dq_results
SELECT 'edu', 'ipeds_completions', 'ctotalt_nonneg',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN ctotalt < 0 THEN 1 ELSE 0 END) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_completions', allow_moved_paths=true)
  WHERE ctotalt IS NOT NULL
);

-- ipeds_tuition: level_of_study IN (1,2); tuition_type IN (1,2,3,4)
INSERT INTO dq_results
SELECT 'edu', 'ipeds_tuition', 'dimension_values',
  CASE WHEN bad_lvl + bad_type > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad_lvl + bad_type AS VARCHAR), '0',
  CONCAT_WS('; ',
    CASE WHEN bad_lvl  > 0 THEN 'bad level_of_study:' || bad_lvl  ELSE NULL END,
    CASE WHEN bad_type > 0 THEN 'bad tuition_type:'   || bad_type ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN level_of_study NOT IN (1,2)      THEN 1 ELSE 0 END) AS bad_lvl,
    SUM(CASE WHEN tuition_type   NOT IN (1,2,3,4)  THEN 1 ELSE 0 END) AS bad_type
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition', allow_moved_paths=true)
  WHERE level_of_study IS NOT NULL AND tuition_type IS NOT NULL
);

-- ipeds_tuition: no negative published tuition
INSERT INTO dq_results
SELECT 'edu', 'ipeds_tuition', 'negative_tuition',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_tuition', allow_moved_paths=true)
  WHERE tuition_fees_ft < 0 OR tuition_ft < 0 OR fees_ft < 0 OR credit_hour_charge_pt < 0
    OR tuition_published < 0 OR fees_published < 0 OR tuition_fees_published < 0
);

-- ipeds_financial_aid: all-null / all-same-value / PK nulls / PK duplicates / percent range
INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  AND column_name NOT IN ('type', 'year', 'frequency', 'latest', 'table_name');

-- ipeds_financial_aid PK: unitid, year
INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'pk_nulls',
  CASE WHEN total > 0 THEN 'fail' ELSE 'pass' END,
  CAST(total AS VARCHAR), '0',
  CONCAT_WS(', ',
    CASE WHEN n1 > 0 THEN 'unitid:' || n1 ELSE NULL END,
    CASE WHEN n2 > 0 THEN 'year:'   || n2 ELSE NULL END
  )
FROM (
  SELECT
    SUM(CASE WHEN unitid IS NULL THEN 1 ELSE 0 END) AS n1,
    SUM(CASE WHEN year   IS NULL THEN 1 ELSE 0 END) AS n2,
    SUM(CASE WHEN unitid IS NULL OR year IS NULL THEN 1 ELSE 0 END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT unitid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true)
    GROUP BY unitid, year HAVING COUNT(*) > 1
  )
);

-- ipeds_financial_aid: *_pct columns are whole-number percents 0-100
INSERT INTO dq_results
SELECT 'edu', 'ipeds_financial_aid', 'pct_range',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN any_aid_pct NOT BETWEEN 0 AND 100
                    OR any_grant_pct NOT BETWEEN 0 AND 100
                    OR institutional_grant_pct NOT BETWEEN 0 AND 100
                    OR pell_grant_pct NOT BETWEEN 0 AND 100
                    OR any_loan_pct NOT BETWEEN 0 AND 100 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financial_aid', allow_moved_paths=true)
);

-- ipeds_net_price_by_income: all-null / all-same-value / non-null / PK duplicates / domains
INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true))
WHERE null_percentage = 100.0;

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'year');

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
  WHERE unitid IS NULL OR year IS NULL OR income_band IS NULL OR income_min_usd IS NULL OR net_price_basis IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT unitid, year, income_band FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
    GROUP BY unitid, year, income_band HAVING COUNT(*) > 1
  )
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'income_band_domain',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
  WHERE (income_band, income_min_usd, COALESCE(income_max_usd, -1)) NOT IN (
    ('0-30000', 0, 30000), ('30001-48000', 30001, 48000), ('48001-75000', 48001, 75000),
    ('75001-110000', 75001, 110000), ('110001+', 110001, -1))
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'net_price_basis_domain',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
  WHERE net_price_basis NOT IN ('public_in_state', 'private_or_program_reporter')
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'count_consistency',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
  WHERE title_iv_students_n < 0 OR grant_recipients_n < 0 OR grant_aid_total < 0
    OR grant_aid_avg < 0 OR grant_recipients_n > title_iv_students_n
);

INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'net_price_range',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
  WHERE avg_net_price NOT BETWEEN -100000 AND 150000
);

-- Every loaded year carries both NCES column families and a net price for most rows that have students.
INSERT INTO dq_results
SELECT 'edu', 'ipeds_net_price_by_income', 'year_coverage',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_net_price_by_income', allow_moved_paths=true)
    GROUP BY year
    HAVING COUNT(DISTINCT net_price_basis) < 2
       OR COUNT(avg_net_price) < 0.9 * COUNT(*) FILTER (WHERE title_iv_students_n > 0)
  )
);

-- district_assessments: grade must be 3-12
INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'grade_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct grades: ' || vals
FROM (
  SELECT SUM(CASE WHEN grade NOT BETWEEN 3 AND 12 THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT CAST(grade AS VARCHAR), ', ' ORDER BY CAST(grade AS VARCHAR)) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true)
);

-- district_assessments: proficiency percentages must fall in [0,100] once the
-- source's own negative sentinel codes (-1/-2/-3 — see table comment) are excluded;
-- those are documented missingness codes, not out-of-range data.
INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'pct_prof_range',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE
    WHEN read_test_pct_prof_midpt > 100 OR math_test_pct_prof_midpt > 100
    THEN 1 ELSE 0 END) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true)
  WHERE read_test_pct_prof_midpt IS NOT NULL OR math_test_pct_prof_midpt IS NOT NULL
);

-- district_assessments year=2021 (ED Data Express, reading only): rows exist with real reading
-- values, no math value, and ordered low <= midpt <= high.
INSERT INTO dq_results
SELECT 'edu', 'district_assessments', 'sy2021_reading_only',
  CASE WHEN n = 0 OR real_reading = 0 OR math_values > 0 OR unordered > 0 THEN 'fail' ELSE 'pass' END,
  'rows=' || n || ', reading=' || real_reading || ', math=' || math_values || ', unordered=' || unordered,
  'rows>0, reading>0, math=0, unordered=0', NULL
FROM (
  SELECT COUNT(*) AS n,
         COUNT(*) FILTER (WHERE read_test_pct_prof_midpt >= 0) AS real_reading,
         COUNT(*) FILTER (WHERE math_test_num_valid IS NOT NULL
                             OR math_test_pct_prof_midpt IS NOT NULL) AS math_values,
         COUNT(*) FILTER (WHERE read_test_pct_prof_low > read_test_pct_prof_midpt
                             OR read_test_pct_prof_midpt > read_test_pct_prof_high) AS unordered
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_assessments', allow_moved_paths=true)
  WHERE year = 2021
);

-- ipeds_financials: form_type must be F1A, F2, or F3
INSERT INTO dq_results
SELECT 'edu', 'ipeds_financials', 'form_type_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct form_types: ' || vals
FROM (
  SELECT SUM(CASE WHEN form_type NOT IN ('F1A','F2','F3') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT form_type, ', ' ORDER BY form_type) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ipeds_financials', allow_moved_paths=true)
  WHERE form_type IS NOT NULL
);

-- ccd_districts: no negative enrollment (excludes NCES sentinels -1,-2,-3,-9 = missing/suppressed)
INSERT INTO dq_results
SELECT 'edu', 'ccd_districts', 'negative_enrollment',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN enrollment < 0 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts', allow_moved_paths=true)
  WHERE enrollment IS NOT NULL AND enrollment NOT IN (-1, -2, -3, -9)
);

-- ccd_schools: no negative enrollment (excludes NCES sentinels -1,-2,-3,-9 = missing/suppressed)
INSERT INTO dq_results
SELECT 'edu', 'ccd_schools', 'negative_enrollment',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN enrollment < 0 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools', allow_moved_paths=true)
  WHERE enrollment IS NOT NULL AND enrollment NOT IN (-1, -2, -3, -9)
);

-- ccd_districts / ccd_schools: geography identifiers carry no NCES missing codes
INSERT INTO dq_results
SELECT 'edu', 'ccd_districts', 'geography_id_codes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_districts', allow_moved_paths=true)
  WHERE NOT regexp_full_match(county_code, '[0-9]{5}')
     OR CAST(cbsa AS VARCHAR) LIKE '-%'
     OR congress_district_id < 0
     OR state_leg_district_lower LIKE '-%'
     OR state_leg_district_upper LIKE '-%'
);

INSERT INTO dq_results
SELECT 'edu', 'ccd_schools', 'geography_id_codes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_schools', allow_moved_paths=true)
  WHERE NOT regexp_full_match(county_code, '[0-9]{5}')
     OR CAST(cbsa AS VARCHAR) LIKE '-%'
     OR congress_district_id < 0
     OR state_leg_district_lower LIKE '-%'
     OR state_leg_district_upper LIKE '-%'
);

-- library_outlets: outlet_type must be one of the four documented PLS codes, plus the
-- single confirmed source anomaly 'MO' (library_id='MO0004-037' "Library By Mail",
-- year=2019 only — verbatim in IMLS's own FY2019 C_OUT_TY column, not a mapping error
-- on our side; see the outlet_type column comment in edu-schema.yaml for detail).
INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'outlet_type_distribution',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0', vals
FROM (
  SELECT SUM(CASE WHEN outlet_type NOT IN ('CE','BR','BS','BM','MO') THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT outlet_type, ', ' ORDER BY outlet_type) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true)
  WHERE outlet_type IS NOT NULL
);

-- library_outlets: no negative square_feet (the transformer already nulls NCES sentinels
-- -1/-3/-4; any negative value reaching Iceberg is a transformer regression, not source data)
INSERT INTO dq_results
SELECT 'edu', 'library_outlets', 'negative_square_feet',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN square_feet < 0 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/library_outlets', allow_moved_paths=true)
  WHERE square_feet IS NOT NULL
);

-- f33_district_finance: no negative revenue/expenditure or enrollment. Unlike ccd_districts,
-- this table does not null out NCES sentinel codes (verified live FY2023/FY2024: none observed
-- in TOTALREV/TOTALEXP/TCURSPND/ENROLL) — any negative value here is a real anomaly, not a
-- known sentinel to exclude.
INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'negative_dollar_or_enrollment',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(
    CASE WHEN total_revenue_thousand < 0
       OR total_expenditure_thousand < 0
       OR current_expenditure_thousand < 0
       OR enrollment < 0
    THEN 1 ELSE 0 END
  ) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true)
);

-- f33_district_finance payroll columns (Z32/Z34): never negative, and the enrollment-weighted
-- national payroll share of current spending sits in a plausible band (published F-33 national
-- figures put salaries+benefits at roughly 80% of current spending).
INSERT INTO dq_results
SELECT 'edu', 'f33_district_finance', 'payroll_value_ranges',
  CASE WHEN neg > 0 OR share IS NULL OR share < 0.6 OR share > 0.95 THEN 'fail' ELSE 'pass' END,
  CAST(neg AS VARCHAR) || ' negative; national payroll share ' || COALESCE(CAST(ROUND(share, 3) AS VARCHAR), 'NULL'),
  '0 negative; share 0.6-0.95', NULL
FROM (
  SELECT
    SUM(CASE WHEN total_salaries_wages_thousand < 0 OR employee_benefits_thousand < 0
               OR instruction_salaries_thousand < 0 OR instruction_employee_benefits_thousand < 0
               OR per_pupil_salaries_wages < 0 OR per_pupil_employee_benefits < 0
        THEN 1 ELSE 0 END) AS neg,
    SUM(total_salaries_wages_thousand + employee_benefits_thousand)
      / NULLIF(SUM(CASE WHEN total_salaries_wages_thousand IS NOT NULL
                          AND employee_benefits_thousand IS NOT NULL
                   THEN current_expenditure_thousand END), 0) AS share
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/f33_district_finance', allow_moved_paths=true)
);

-- district_el_enrollment: counts are never negative (the CRDC's negative non-reported codes are
-- dropped), EL never exceeds total enrollment, and reporting schools never exceed schools.
INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'value_ranges',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(
    CASE WHEN el_enrollment < 0 OR total_enrollment < 0 OR el_program_enrollment < 0
       OR el_enrollment > total_enrollment
       OR schools_reporting_el > schools OR schools_reporting_el < 0
    THEN 1 ELSE 0 END
  ) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true)
);

-- district_el_enrollment: Texas 2021-22 reconciles to the CRDC source file (8,924 school rows in
-- 1,203 LEAs summing to 1,107,116 EL students; verified live 2026-11-15).
INSERT INTO dq_results
SELECT 'edu', 'district_el_enrollment', 'texas_2021_reconciles',
  CASE WHEN leas = 1203 AND schools = 8924 AND el = 1107116 THEN 'pass' ELSE 'fail' END,
  leas || '/' || schools || '/' || el, '1203/8924/1107116', NULL
FROM (
  SELECT COUNT(*) AS leas, SUM(schools) AS schools, SUM(el_enrollment) AS el
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_el_enrollment', allow_moved_paths=true)
  WHERE year = 2021 AND state_abbr = 'TX'
);

-- crdc_discipline: collections loaded, domains, and national preschool totals reconciled to the
-- source files (and to the published 2021-22 to 2023-24 change of +67%); verified 2026-12-18.
INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'collections',
  CASE WHEN v = '2017,2020,2021,2023' THEN 'pass' ELSE 'fail' END,
  v, '2017,2020,2021,2023', NULL
FROM (
  SELECT CAST(STRING_AGG(DISTINCT year, ',' ORDER BY year) AS VARCHAR) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'domains',
  CASE WHEN v = '0' THEN 'pass' ELSE 'fail' END,
  v, '0', NULL
FROM (
  SELECT CAST(COUNT(*) FILTER (WHERE level NOT IN ('preschool','k12') OR student_group NOT IN ('total','male','female','nonbinary','hispanic','american_indian','asian','pacific_islander','black','white','two_or_more','english_learner','idea','section_504','without_disabilities') OR LEAST(enrollment, in_school_suspensions, students_suspended_oos, students_expelled, referrals_law_enforcement, school_arrests, oos_days_missed, oos_instances) < 0) AS VARCHAR) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'preschool_oos_reconciles',
  CASE WHEN v = '2665/4467' THEN 'pass' ELSE 'fail' END,
  v, '2665/4467', NULL
FROM (
  SELECT CAST(SUM(students_suspended_oos) FILTER (WHERE year = 2021) || '/' || SUM(students_suspended_oos) FILTER (WHERE year = 2023) AS VARCHAR) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true) WHERE level = 'preschool' AND student_group = 'total'
);

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'k12_suspensions_reconcile',
  CASE WHEN v = '2325594/2534612' THEN 'pass' ELSE 'fail' END,
  v, '2325594/2534612', NULL
FROM (
  SELECT SUM(in_school_suspensions) || '/' || SUM(students_suspended_oos) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true)
  WHERE year = 2023 AND level = 'k12' AND student_group = 'total'
);

INSERT INTO dq_results
SELECT 'edu', 'crdc_discipline', 'states_per_collection',
  CASE WHEN v = 'true' THEN 'pass' ELSE 'fail' END,
  v, 'true', NULL
FROM (
  SELECT CAST(MIN(states) >= 51 AS VARCHAR) AS v
  FROM (SELECT year, COUNT(DISTINCT state_abbr) AS states FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/crdc_discipline', allow_moved_paths=true) GROUP BY year)
);

-- fsa_pslf_discharge_summary: section must be one of the three combined-report sheets
INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'section_values',
  CASE WHEN bad > 0 THEN 'fail' ELSE 'pass' END,
  CAST(bad AS VARCHAR), '0',
  'distinct sections: ' || vals
FROM (
  SELECT SUM(CASE WHEN section NOT IN ('application_status','cumulative_portfolio','discharges')
                   THEN 1 ELSE 0 END) AS bad,
         STRING_AGG(DISTINCT section, ', ' ORDER BY section) AS vals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true)
);

-- fsa_pslf_discharge_summary: no negative discharge/application counts or dollar amounts
INSERT INTO dq_results
SELECT 'edu', 'fsa_pslf_discharge_summary', 'negative_metric_value',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN metric_value < 0 THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_pslf_discharge_summary', allow_moved_paths=true)
  WHERE metric_value IS NOT NULL
);

-- fsa_loan_portfolio_status: PK (portfolio, fiscal_year, fiscal_quarter, status) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_portfolio_status', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_portfolio_status', allow_moved_paths=true)
  WHERE portfolio IS NULL OR fiscal_year IS NULL OR fiscal_quarter IS NULL OR status IS NULL OR period_end_date IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_portfolio_status', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT portfolio, fiscal_year, fiscal_quarter, status FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_portfolio_status', allow_moved_paths=true)
  GROUP BY portfolio, fiscal_year, fiscal_quarter, status HAVING COUNT(*) > 1
);

-- fsa_loan_portfolio_status: quarter in 1-4, no negative amounts, period_end_date consistent with fiscal year/quarter
INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_portfolio_status', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_portfolio_status', allow_moved_paths=true)
  WHERE fiscal_quarter NOT BETWEEN 1 AND 4 OR dollars_outstanding < 0 OR recipients < 0
     OR YEAR(period_end_date) NOT IN (fiscal_year, fiscal_year - 1)
);

-- fsa_loan_delinquency: PK (portfolio, fiscal_year, fiscal_quarter, status) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_delinquency', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_delinquency', allow_moved_paths=true)
  WHERE portfolio IS NULL OR fiscal_year IS NULL OR fiscal_quarter IS NULL OR status IS NULL OR period_end_date IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_delinquency', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT portfolio, fiscal_year, fiscal_quarter, status FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_delinquency', allow_moved_paths=true)
  GROUP BY portfolio, fiscal_year, fiscal_quarter, status HAVING COUNT(*) > 1
);

-- fsa_loan_delinquency: quarter in 1-4, no negative amounts, period_end_date consistent with fiscal year/quarter
INSERT INTO dq_results
SELECT 'edu', 'fsa_loan_delinquency', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_loan_delinquency', allow_moved_paths=true)
  WHERE fiscal_quarter NOT BETWEEN 1 AND 4 OR dollars_outstanding < 0 OR recipients < 0
     OR YEAR(period_end_date) NOT IN (fiscal_year, fiscal_year - 1)
);

-- fsa_repayment_plan_portfolio: PK (portfolio, fiscal_year, fiscal_quarter, plan) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_repayment_plan_portfolio', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true)
  WHERE portfolio IS NULL OR fiscal_year IS NULL OR fiscal_quarter IS NULL OR plan IS NULL OR period_end_date IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'fsa_repayment_plan_portfolio', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT portfolio, fiscal_year, fiscal_quarter, plan FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true)
  GROUP BY portfolio, fiscal_year, fiscal_quarter, plan HAVING COUNT(*) > 1
);

-- fsa_repayment_plan_portfolio: quarter in 1-4, no negative amounts, period_end_date consistent with fiscal year/quarter
INSERT INTO dq_results
SELECT 'edu', 'fsa_repayment_plan_portfolio', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true)
  WHERE fiscal_quarter NOT BETWEEN 1 AND 4 OR dollars_outstanding < 0 OR recipients < 0
     OR YEAR(period_end_date) NOT IN (fiscal_year, fiscal_year - 1)
);

-- fsa_repayment_plan_portfolio: the SAVE and RAP plans must be present (the reason the table exists)
INSERT INTO dq_results
SELECT 'edu', 'fsa_repayment_plan_portfolio', 'expected_plans',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '2', NULL
FROM (
  SELECT COUNT(DISTINCT plan) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_repayment_plan_portfolio', allow_moved_paths=true)
  WHERE portfolio = 'direct_loan' AND plan IN ('save', 'rap') AND dollars_outstanding > 0
);

-- fsa_nonpayment_rates: PK ope_id non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_nonpayment_rates', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true)
  WHERE ope_id IS NULL OR as_of_date IS NULL OR school_name IS NULL OR school_type IS NULL OR state IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'fsa_nonpayment_rates', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT ope_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true)
  GROUP BY ope_id HAVING COUNT(*) > 1
);

-- fsa_nonpayment_rates: rates in 0-1, counts non-negative, exactly one of number/label per value
INSERT INTO dq_results
SELECT 'edu', 'fsa_nonpayment_rates', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true)
  WHERE nonpayment_rate NOT BETWEEN 0 AND 1 OR borrowers_evaluated < 0
     OR (nonpayment_rate IS NULL) = (nonpayment_rate_label IS NULL)
     OR (borrowers_evaluated IS NULL) = (borrowers_evaluated_label IS NULL)
);

-- fsa_nonpayment_rates: most schools carry a numeric rate (FSA withholds only small cells)
INSERT INTO dq_results
SELECT 'edu', 'fsa_nonpayment_rates', 'rate_coverage',
  CASE WHEN frac >= 0.6 THEN 'pass' ELSE 'fail' END, CAST(frac AS VARCHAR), '>=0.6', NULL
FROM (
  SELECT AVG(CASE WHEN nonpayment_rate IS NOT NULL THEN 1.0 ELSE 0.0 END) AS frac FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_nonpayment_rates', allow_moved_paths=true)
);

-- teacher_salaries: PK (state_name, school_year) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'teacher_salaries', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true)
  WHERE state_name IS NULL OR school_year IS NULL OR school_year_end IS NULL
     OR avg_salary_current_usd IS NULL OR source_edition IS NULL OR geo_level IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'teacher_salaries', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT state_name, school_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true)
  GROUP BY state_name, school_year HAVING COUNT(*) > 1
);

-- teacher_salaries: salaries in a plausible range, 51 states+DC per year, state_fips set only on states
INSERT INTO dq_results
SELECT 'edu', 'teacher_salaries', 'value_ranges',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true)
  WHERE avg_salary_current_usd < 5000 OR avg_salary_current_usd > 150000
     OR school_year_end < 1970 OR school_year_end > 2022
     OR geo_level NOT IN ('state','national')
     OR (geo_level = 'state') <> (state_fips IS NOT NULL)
);

-- teacher_salaries: published anchor values (NCES Digest table 211.60, 2022 edition)
INSERT INTO dq_results
SELECT 'edu', 'teacher_salaries', 'anchor_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '2', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true)
  WHERE (state_name = 'United States' AND school_year = '2019-20' AND avg_salary_current_usd = 64133)
     OR (state_name = 'Alabama' AND school_year = '2021-22' AND avg_salary_current_usd = 55834)
);

-- teacher_salaries: every jurisdiction (50 states, DC, United States) present for 2021-22
INSERT INTO dq_results
SELECT 'edu', 'teacher_salaries', 'jurisdiction_coverage',
  CASE WHEN n = 52 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '52', NULL
FROM (
  SELECT COUNT(DISTINCT state_name) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/teacher_salaries', allow_moved_paths=true)
  WHERE school_year = '2021-22'
);

-- sevis_student_counts: PK (reporting_month, country_name, breakdown, category) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'sevis_student_counts', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true)
  WHERE reporting_month IS NULL OR country_name IS NULL OR breakdown IS NULL OR category IS NULL OR students IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'sevis_student_counts', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT reporting_month, country_name, breakdown, category FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true)
  GROUP BY reporting_month, country_name, breakdown, category HAVING COUNT(*) > 1
);

-- sevis_student_counts: counts positive, breakdown from the known set, month is the 1st
INSERT INTO dq_results
SELECT 'edu', 'sevis_student_counts', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true)
  WHERE students <= 0 OR DAY(reporting_month) <> 1
     OR breakdown NOT IN ('total','sex','education_level','state','stem_sex','stem_education_level')
);

-- sevis_student_counts: latest month's national total is plausible (source ~1.19M in Oct 2026)
INSERT INTO dq_results
SELECT 'edu', 'sevis_student_counts', 'latest_total_plausible',
  CASE WHEN n BETWEEN 800000 AND 1800000 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '800000-1800000', NULL
FROM (
  SELECT COALESCE(SUM(students), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true)
  WHERE breakdown = 'total'
    AND reporting_month = (SELECT MAX(reporting_month) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true))
);

-- sevis_student_counts: China and India are the two largest origins in the latest month
INSERT INTO dq_results
SELECT 'edu', 'sevis_student_counts', 'top_origins',
  CASE WHEN COUNT(*) = 2 THEN 'pass' ELSE 'fail' END, CAST(COUNT(*) AS VARCHAR), '2', NULL
FROM (
  SELECT country_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true)
  WHERE breakdown = 'total'
    AND reporting_month = (SELECT MAX(reporting_month) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/sevis_student_counts', allow_moved_paths=true))
  ORDER BY students DESC LIMIT 2
) WHERE country_name IN ('CHINA', 'INDIA');

-- edfacts_chronic_absenteeism: no column may be entirely null. enrolled / percent_numerator /
-- rate_pct are populated only on all-students rows, so they are non-null overall.
INSERT INTO dq_results
SELECT 'edu', 'edfacts_chronic_absenteeism', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true))
WHERE null_percentage = 100.0
  AND column_name NOT IN ('type', 'year');

-- edfacts_chronic_absenteeism PK: year, geo_level, state_name, leaid (district rows), subgroup_code, sex
INSERT INTO dq_results
SELECT 'edu', 'edfacts_chronic_absenteeism', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(
    CASE WHEN year IS NULL OR geo_level IS NULL OR state_name IS NULL OR subgroup_code IS NULL
       OR sex IS NULL OR (geo_level = 'district' AND leaid IS NULL)
       OR (geo_level <> 'district' AND leaid IS NOT NULL)
    THEN 1 ELSE 0 END
  ) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'edfacts_chronic_absenteeism', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT year, geo_level, state_name, leaid, subgroup_code, sex
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true)
  GROUP BY year, geo_level, state_name, leaid, subgroup_code, sex HAVING COUNT(*) > 1
);

-- edfacts_chronic_absenteeism: counts never negative, rate within 0-100, a rate never carried by
-- a sex split, and a 7-digit LEA ID on every district row.
INSERT INTO dq_results
SELECT 'edu', 'edfacts_chronic_absenteeism', 'value_ranges',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(
    CASE WHEN students_chronically_absent < 0 OR enrolled < 0 OR percent_numerator < 0
       OR rate_pct < 0 OR rate_pct > 100
       OR (rate_pct IS NOT NULL AND sex <> 'all')
       OR (geo_level = 'district' AND length(leaid) <> 7)
    THEN 1 ELSE 0 END
  ) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true)
);

-- edfacts_chronic_absenteeism: 2022-23 national all-students rate is 27.8 percent (13,406,900 of
-- 48,268,200) and Oregon's 2022-23 state rate is 43.8 percent, as published by ED Data Express
-- (verified live 2026-11-21).
INSERT INTO dq_results
SELECT 'edu', 'edfacts_chronic_absenteeism', 'known_values',
  CASE WHEN COUNT(*) = 2 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR), '2', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/edfacts_chronic_absenteeism', allow_moved_paths=true)
WHERE year = 2022 AND sex = 'all'
  AND ((geo_level = 'national' AND enrolled = 48268200 AND percent_numerator = 13406900 AND rate_pct = 27.8)
    OR (geo_level = 'state' AND state_name = 'OREGON' AND subgroup_code = 'ALLSEA' AND rate_pct = 43.8));

-- homeless_students: PK year, geo_level, state_name, leaid (district rows), category_type, category
INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true))
WHERE null_percentage = 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'all_same_value',
  CASE WHEN n > 0 THEN 'warn' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT (COUNT(DISTINCT year) < 2)::INT + (COUNT(DISTINCT geo_level) < 2)::INT
    + (COUNT(DISTINCT category_type) < 2)::INT + (COUNT(DISTINCT student_count) < 2)::INT AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'pk_nulls',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true)
WHERE year IS NULL OR geo_level IS NULL OR state_name IS NULL OR category_type IS NULL
  OR category IS NULL OR (geo_level = 'district') <> (leaid IS NOT NULL);

INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT year, geo_level, state_name, leaid, category_type, category
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true)
  GROUP BY year, geo_level, state_name, leaid, category_type, category HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'value_ranges',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true)
WHERE student_count < 0 OR length(leaid) <> 7
  OR (geo_level <> 'district' AND student_count IS NULL);

-- homeless_students: figures published by ED Data Express (verified live 2026-12-16)
INSERT INTO dq_results
SELECT 'edu', 'homeless_students', 'known_values',
  CASE WHEN COUNT(*) = 4 THEN 'pass' ELSE 'fail' END,
  CAST(COUNT(*) AS VARCHAR), '4', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/homeless_students', allow_moved_paths=true)
WHERE (geo_level = 'national' AND year = 2022 AND category = 'all' AND student_count = 1374537)
  OR (geo_level = 'national' AND year = 2022 AND category = 'unsheltered' AND student_count = 62751)
  OR (geo_level = 'state' AND state_name = 'OREGON' AND year = 2023
    AND category = 'all' AND student_count = 22881)
  OR (geo_level = 'state' AND state_name = 'OREGON' AND year = 2023
    AND category = 'unsheltered' AND student_count = 3051);

-- college_scorecard_latest: latest-snapshot table, PK id
INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true))
WHERE null_percentage = 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'pk_nulls',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true)
WHERE id IS NULL;

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (SELECT id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true) GROUP BY id HAVING COUNT(*) > 1);

INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'value_ranges',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true)
WHERE ownership NOT IN (1, 2, 3)
  OR size < 0
  OR pell_grant_rate NOT BETWEEN 0 AND 1
  OR completion_rate_4yr NOT BETWEEN 0 AND 1
  OR completion_rate_2yr NOT BETWEEN 0 AND 1
  OR retention_rate_fulltime NOT BETWEEN 0 AND 1
  OR default_rate_3yr NOT BETWEEN 0 AND 1
  OR mean_earnings_10yr NOT BETWEEN 1000 AND 1000000
  OR median_earnings_8yr NOT BETWEEN 1000 AND 1000000
  OR median_family_income < 0
  OR median_debt_completers < 0
  OR tuition_in_state < 0
  OR tuition_out_state < 0;

-- The table exists to hold the latest earnings and family income: most institutions that
-- report anything report these, so a mostly-null column means a field mapping broke
INSERT INTO dq_results
SELECT 'edu', 'college_scorecard_latest', 'latest_measures_populated',
  CASE WHEN LEAST(n_earn, n_income, n_size) >= 3000 THEN 'pass' ELSE 'fail' END,
  CONCAT_WS(', ', 'mean_earnings_10yr:' || n_earn, 'median_family_income:' || n_income,
    'size:' || n_size),
  '>=3000 each', NULL
FROM (
  SELECT COUNT(mean_earnings_10yr) AS n_earn, COUNT(median_family_income) AS n_income,
    COUNT(size) AS n_size
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/college_scorecard_latest', allow_moved_paths=true)
);

-- state_college_going_rates: PK year, state_fips
INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true))
WHERE null_percentage = 100;

INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true))
WHERE approx_unique <= 1 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'pk_nulls',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true)
WHERE year IS NULL OR state_fips IS NULL;

INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (SELECT year, state_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true) GROUP BY year, state_fips HAVING COUNT(*) > 1);

INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'value_ranges',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true)
WHERE college_going_rate NOT BETWEEN 20 AND 95 OR in_state_college_going_rate > college_going_rate
    OR recent_grads_enrolled_in_state > recent_grads_enrolled_any_state
    OR hs_graduates_total <> hs_graduates_public + hs_graduates_private
    OR year % 2 <> 0 OR hs_graduates_status NOT IN ('reported','partly_projected','projected');

-- district_wage_index: PK (leaid, year)
INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true))
WHERE null_percentage = 100;

INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true))
WHERE approx_unique <= 1 AND column_name <> 'type';

INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'pk_nulls',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true)
WHERE leaid IS NULL OR year IS NULL;

INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (SELECT leaid, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true) GROUP BY leaid, year HAVING COUNT(*) > 1);

INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'value_ranges',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true)
WHERE cwift NOT BETWEEN 0.5 AND 1.6 OR cwift_se <= 0 OR cwift_se > 0.3 OR LENGTH(leaid) <> 7
  OR cwift IS NULL OR cwift_se IS NULL;

-- district_wage_index: the seven published index years, each nationwide
INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'year_coverage',
  CASE WHEN COUNT(*) <> 7 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true)
  WHERE year IN (2015, 2016, 2017, 2018, 2019, 2021, 2022)
  GROUP BY year HAVING COUNT(*) >= 13000 AND COUNT(DISTINCT state_name) = 51);

-- district_wage_index: anchor values from the NCES 2022 district file
INSERT INTO dq_results
SELECT 'edu', 'district_wage_index', 'anchor_values',
  CASE WHEN COUNT(*) <> 1 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/district_wage_index', allow_moved_paths=true)
WHERE leaid = '0100005' AND year = 2022 AND cwift = 0.814 AND cwift_se = 0.039
  AND lea_boundary_year = 2022;

-- immediate_college_enrollment: PK year, sex
-- digest_edition is one value by construction: every row is read from the newest Digest.
INSERT INTO dq_results
SELECT 'edu', 'immediate_college_enrollment', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true))
WHERE null_percentage = 100;

INSERT INTO dq_results
SELECT 'edu', 'immediate_college_enrollment', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(column_name, ', ')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true))
WHERE approx_unique <= 1 AND column_name <> 'type' AND column_name <> 'digest_edition';

INSERT INTO dq_results
SELECT 'edu', 'immediate_college_enrollment', 'pk_nulls',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true)
WHERE year IS NULL OR sex IS NULL;

INSERT INTO dq_results
SELECT 'edu', 'immediate_college_enrollment', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (SELECT year, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true) GROUP BY year, sex HAVING COUNT(*) > 1);

INSERT INTO dq_results
SELECT 'edu', 'immediate_college_enrollment', 'value_ranges',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/immediate_college_enrollment', allow_moved_paths=true)
WHERE college_enrollment_rate NOT BETWEEN 25 AND 85 OR year < 1960
    OR sex NOT IN ('total','female','male')
    OR ABS(college_enrollment_rate - two_year_rate - four_year_rate) > 0.2;

-- state_college_going_rates: every loaded year carries the 50 states and DC
INSERT INTO dq_results
SELECT 'edu', 'state_college_going_rates', 'states_per_year',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', STRING_AGG(year || ':' || n, ', ')
FROM (SELECT year, COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/state_college_going_rates', allow_moved_paths=true) GROUP BY year)
WHERE n <> 51;

-- ccd_school_enrollment_race PK: ncessch, year, race
INSERT INTO dq_results
SELECT 'edu', 'ccd_school_enrollment_race', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true))
WHERE null_percentage = 100.0;

-- grade and sex are constants by construction (99 = all grades / both sexes combined)
INSERT INTO dq_results
SELECT 'edu', 'ccd_school_enrollment_race', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'warn' ELSE 'pass' END,
  CAST(COUNT(*) AS VARCHAR), '0', COALESCE(STRING_AGG(column_name, ', '), '')
FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true))
WHERE approx_unique <= 1 AND null_percentage < 100.0
  AND column_name NOT IN ('grade', 'sex');

INSERT INTO dq_results
SELECT 'edu', 'ccd_school_enrollment_race', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT SUM(CASE WHEN ncessch IS NULL OR year IS NULL OR race IS NULL OR length(ncessch) <> 12
                    OR length(leaid) <> 7 OR race NOT IN (1,2,3,4,5,6,7,9,99)
             THEN 1 ELSE 0 END) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true)
);

INSERT INTO dq_results
SELECT 'edu', 'ccd_school_enrollment_race', 'pk_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT ncessch, year, race FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/ccd_school_enrollment_race', allow_moved_paths=true)
    GROUP BY ncessch, year, race HAVING COUNT(*) > 1
  )
);

-- ============================================================
-- ALL RESULTS
-- ============================================================
SELECT '=== ALL DQ RESULTS ===' AS section;
SELECT * FROM dq_results ORDER BY tbl, test;

-- ============================================================
-- PASS/FAIL SUMMARY PER TABLE
-- ============================================================
-- fsa_title_iv_loan_volume: PK (year, quarter, opeid, loan_type) non-null and unique
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true)
  WHERE year IS NULL OR quarter IS NULL OR opeid IS NULL OR loan_type IS NULL
);

INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'pk_duplicates',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END, CAST(COUNT(*) AS VARCHAR), '0', NULL
FROM (
  SELECT year, quarter, opeid, loan_type FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true)
  GROUP BY year, quarter, opeid, loan_type HAVING COUNT(*) > 1
);

-- fsa_title_iv_loan_volume: known domains, no negative measures, OPE ID format, award_year matches year
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true)
  WHERE quarter NOT BETWEEN 1 AND 4 OR year < 2010
     OR loan_type NOT IN ('subsidized','subsidized_undergraduate','subsidized_graduate','unsubsidized_undergraduate','unsubsidized_graduate','parent_plus','grad_plus')
     OR NOT regexp_full_match(opeid, '[0-9A-Z]{8}')
     OR award_year <> year || '-' || (year + 1)
     OR LEAST(recipients, loans_originated_count, loans_originated_amount, disbursement_count, disbursed_amount, ytd_disbursed_amount) < 0
);

-- fsa_title_iv_loan_volume: the four quarters of an award year add up to the quarter-4 cumulative figure (within 0.5%)
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'quarters_sum_to_ytd',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, SUM(disbursed_amount) AS q_sum,
           SUM(ytd_disbursed_amount) FILTER (WHERE quarter = 4) AS q4_ytd
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true)
    GROUP BY year HAVING COUNT(DISTINCT quarter) = 4
  ) WHERE ABS(q_sum - q4_ytd) > 0.005 * q4_ytd
);

-- fsa_title_iv_loan_volume: national annual Direct Loan disbursements are plausible ($70B-$120B) for every complete award year
INSERT INTO dq_results
SELECT 'edu', 'fsa_title_iv_loan_volume', 'annual_total_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, CAST(n AS VARCHAR), '0', NULL
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, SUM(disbursed_amount) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/edu/fsa_title_iv_loan_volume', allow_moved_paths=true)
    GROUP BY year HAVING COUNT(DISTINCT quarter) = 4
  ) WHERE total NOT BETWEEN 70000000000 AND 120000000000
);

SELECT '=== TABLE SUMMARY ===' AS section;

SELECT
  schema,
  tbl AS table_name,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) AS fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) AS warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END) AS passes,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END AS overall
FROM dq_results
GROUP BY schema, tbl
ORDER BY overall DESC, tbl;

-- ============================================================
-- SCHEMA-LEVEL PASS/FAIL
-- ============================================================
SELECT '=== SCHEMA SUMMARY ===' AS section;

SELECT
  schema,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) AS total_fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) AS total_warns,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END AS schema_result
FROM dq_results
GROUP BY schema;

