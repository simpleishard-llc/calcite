-- dq-lookback: 1
-- Health Data Quality Checks
-- Schema: health
-- Tables: fda_ndc_products, fda_drug_approvals, fda_approval_review_times, fda_patent_review_periods, fda_novel_drug_approvals, fda_drug_recalls, fda_drug_shortages,
--         fda_drug_shortages_history, fda_adverse_events, fda_device_recalls, clinical_trials,
--         clinical_trial_conditions, clinical_trial_interventions, cdc_covid_vaccinations,
--         cms_hospital_quality, medicaid_drug_utilization, cdc_mortality, cdc_brfss,
--         cms_open_payments, rxnorm_drugs, who_gho_indicators, cms_pos_facilities,
--         ahrf_physician_supply, cms_pos_termination_history, hospital_cost_report_financials,
--         chr_premature_death_trends, chr_medicare_preventive_care_trends, oecd_health_expenditure
-- All tables are Iceberg; reads via iceberg_scan.
-- Partition columns per table:
--   Most tables: 'type'
--   cdc_mortality: 'source_type'
--   cms_open_payments: 'payment_type'
-- T4/T5 exclude partition columns.
-- T6 skipped for cdc_covid_vaccinations, cdc_brfss, cdc_mortality, cms_open_payments, rxnorm_drugs
--    (no non-partition, non-nullable columns in those tables).

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_region='auto';

CREATE TEMP TABLE dq_results (
  schema   VARCHAR,
  tbl      VARCHAR,
  test     VARCHAR,
  status   VARCHAR,
  value    DOUBLE,
  threshold DOUBLE,
  detail   VARCHAR
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_ndc_products
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true));

-- T2: row_count (~134k records expected)
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T2_row_count',
  CASE WHEN n >= 25000 THEN 'pass' ELSE 'fail' END,
  n, 25000, 'Expected at least 25000 NDC product records (openFDA API 26k cap applies)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (product_ndc NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL product_ndc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true) WHERE product_ndc IS NULL);

-- T7: product_type values
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T7_product_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'product_type outside known set'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true)
      WHERE product_type IS NOT NULL
        AND product_type NOT IN (
          'HUMAN OTC DRUG', 'HUMAN PRESCRIPTION DRUG', 'BULK INGREDIENT',
          'DRUG FOR FURTHER PROCESSING', 'NON-STANDARDIZED ALLERGENIC',
          'PLASMA DERIVATIVE', 'VACCINE', 'STANDARDIZED ALLERGENIC',
          'CELLULAR THERAPY', 'LICENSED VACCINE BULK INTERMEDIATE',
          'ANIMAL DRUG FOR FURTHER PROCESSING'));

-- T7: marketing_category diversity
INSERT INTO dq_results
SELECT 'health', 'fda_ndc_products', 'T7_marketing_category_coverage',
  CASE WHEN n >= 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Distinct marketing_category values (NDA, ANDA, OTC MONOGRAPH expected)'
FROM (SELECT COUNT(DISTINCT marketing_category) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_ndc_products', allow_moved_paths := true)
      WHERE marketing_category IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_drug_approvals
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true));

-- T2: row_count (~29k records expected)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Expected at least 20000 FDA drug approval records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (product_type excluded: not populated by FDA drugs@FDA API)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'product_type')
  )
);

-- T5: all_same_value (product_type excluded: not populated by FDA drugs@FDA API)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'product_type')
  )
);

-- T6: pk_nulls (application_number NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL application_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true) WHERE application_number IS NULL);

-- T7: application_number prefix (NDA, BLA, or ANDA)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T7_application_number_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'application_number not starting with NDA, BLA, or ANDA'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true)
      WHERE application_number IS NOT NULL
        AND NOT (application_number LIKE 'NDA%' OR application_number LIKE 'BLA%' OR application_number LIKE 'ANDA%'));

-- T7: review_priority values
INSERT INTO dq_results
SELECT 'health', 'fda_drug_approvals', 'T7_review_priority',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'review_priority outside (STANDARD, PRIORITY)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_approvals', allow_moved_paths := true)
      WHERE review_priority IS NOT NULL AND review_priority NOT IN ('STANDARD', 'PRIORITY', 'UNKNOWN', 'N/A', '901 REQUIRED', '901 ORDER'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_approval_review_times
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true));

-- T2: row_count (one row per approved original NDA/BLA, ~5k expected)
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Expected at least 3000 approved original NDA/BLA rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL application_number or submission_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true)
      WHERE application_number IS NULL OR submission_number IS NULL);

-- T7: coverage of the 20-year window — share of 2006+ approvals whose letter yielded a date
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T7_recent_coverage',
  CASE WHEN pct >= 85 THEN 'pass' ELSE 'warn' END,
  pct, 85, 'Percent of 2006+ approvals with a parsed receipt date (letter_status OK or ORIGINAL_RECEIPT_NOT_IN_LETTER)'
FROM (SELECT 100.0 * COUNT(*) FILTER (WHERE letter_status IN ('OK', 'ORIGINAL_RECEIPT_NOT_IN_LETTER')) / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true)
      WHERE approval_date >= DATE '2006-01-01');

-- T8: review days plausible — receipt precedes approval; the longest real review is 24 years (NDA021164, 1999 to 2023)
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T8_review_days_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'negative review_days, or review_days over 12000'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true)
      WHERE letter_status = 'OK'
        AND (review_days < 0 OR review_days > 12000 OR final_cycle_review_days < 0
             OR last_received_date < received_date));

-- T9: PK duplication
INSERT INTO dq_results
SELECT 'health', 'fda_approval_review_times', 'T9_pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  dup, 0, 'Duplicate (application_number, submission_number) keys'
FROM (SELECT COUNT(*) AS dup FROM (
        SELECT application_number, submission_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_approval_review_times', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_patent_review_periods
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true));

-- T2: row_count (about 900 notices 2006-2025 in the Federal Register)
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 product rows for notices since 2000'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true) LIMIT 3;

-- T4: all-null columns (ind_effective_date is legitimately NULL for drugs with no IND, not for the whole table)
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T4_all_null_cols',
  CASE WHEN n_null = 0 THEN 'pass' ELSE 'warn' END,
  n_null, 0, 'Columns with 100% null values: ' || COALESCE(cols, 'none')
FROM (SELECT COUNT(*) AS n_null, STRING_AGG(column_name, ', ') AS cols
      FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true))
      WHERE null_percentage = 100);

-- T5: all-same-value columns (the iceberg year partition varies; nothing here is constant)
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T5_all_same_value',
  CASE WHEN n_same = 0 THEN 'pass' ELSE 'warn' END,
  n_same, 0, 'Columns with a single distinct value: ' || COALESCE(cols, 'none')
FROM (SELECT COUNT(*) AS n_same, STRING_AGG(column_name, ', ') AS cols
      FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true))
      WHERE approx_unique = 1);

-- T6: PK nulls
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL document_number or product_name'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true)
      WHERE document_number IS NULL OR product_name IS NULL);

-- T7: share of DETERMINATION rows whose dates were read (notices since 2006)
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T7_parse_coverage',
  CASE WHEN pct >= 90 THEN 'pass' ELSE 'warn' END,
  pct, 90, 'Percent of 2006+ DETERMINATION rows with parse_status OK'
FROM (SELECT 100.0 * COUNT(*) FILTER (WHERE parse_status = 'OK') / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true)
      WHERE notice_type = 'DETERMINATION' AND year >= 2006);

-- T8: dates in order (a misread date shows up as an approval before a submission or a submission before the testing start)
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T8_dates_ordered',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'OK DETERMINATION rows with submission_date after approval_date or ind_effective_date after submission_date'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true)
      WHERE parse_status = 'OK' AND notice_type = 'DETERMINATION'
        AND (submission_date > approval_date
             OR (ind_effective_date IS NOT NULL AND ind_effective_date > submission_date)));

-- T8b: FDA's stated approval-phase length against its own dates. A handful of published notices contradict their dates
-- (XERAVA 2024-04227 states 243 days for 28 Sep 2017 to 27 Aug 2018, 333 days); those are the source's, so the check is a share, not zero.
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T8b_stated_length_matches_dates',
  CASE WHEN pct <= 2.0 THEN 'pass' ELSE 'warn' END,
  pct, 2.0, 'Percent of OK DETERMINATION rows whose stated approval phase differs from approval_date - submission_date by more than 5 days'
FROM (SELECT 100.0 * COUNT(*) FILTER (WHERE ABS((approval_date - submission_date) - approval_phase_days) > 5) / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true)
      WHERE parse_status = 'OK' AND notice_type = 'DETERMINATION');

-- T9: PK duplication
INSERT INTO dq_results
SELECT 'health', 'fda_patent_review_periods', 'T9_pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  dup, 0, 'Duplicate (document_number, product_name) keys'
FROM (SELECT COUNT(*) AS dup FROM (
        SELECT document_number, product_name
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_patent_review_periods', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_novel_drug_approvals
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true));

-- T2: row_count (1,387 approvals 1985-2025 at the 2026-05 revision; the file only grows)
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T2_row_count',
  CASE WHEN n >= 1350 THEN 'pass' ELSE 'fail' END,
  n, 1350, 'Expected at least 1350 novel drug approvals'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true))
    WHERE approx_unique <= 1
      -- application_type is NDA/BLA (COUNT(DISTINCT) = 2); approx_unique reads it as 1
      AND column_name NOT IN ('type', 'application_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL application_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true) WHERE application_number IS NULL);

-- T7: dates present and in order; every approval has both dates, receipt precedes approval
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T7_dates',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'missing receipt/approval date, approval before receipt, or review_days over 12000'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true)
      WHERE receipt_date IS NULL OR approval_date IS NULL OR approval_date < receipt_date
         OR review_days > 12000 OR YEAR(approval_date) <> approval_year);

-- T8: designation vocabulary and year range
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T8_designation_and_years',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'review_designation outside the five published values, or approval_year outside 1985..current'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true)
      WHERE review_designation IS NULL
         OR NOT (review_designation IN ('Standard', 'Priority', 'Priority (used priority review voucher)',
                                        'Priority (indication [A] only)', 'Priority (indication [B] only)'))
         OR review_priority NOT IN ('STANDARD', 'PRIORITY')
         OR approval_year < 1985 OR approval_year > YEAR(CURRENT_DATE));

-- T9: PK duplication
INSERT INTO dq_results
SELECT 'health', 'fda_novel_drug_approvals', 'T9_pk_duplicates',
  CASE WHEN dup = 0 THEN 'pass' ELSE 'fail' END,
  dup, 0, 'Duplicate application_number keys'
FROM (SELECT COUNT(*) AS dup FROM (
        SELECT application_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_novel_drug_approvals', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_drug_recalls
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 FDA drug recall records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (recall_number NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'NULL recall_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true) WHERE recall_number IS NULL);

-- T7: classification values (Class I/II/III + Not Yet Classified)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T7_classification',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'classification outside (Class I, Class II, Class III, Not Yet Classified)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true)
      WHERE classification IS NOT NULL AND classification NOT IN ('Class I', 'Class II', 'Class III', 'Not Yet Classified'));

-- T7: status values
INSERT INTO dq_results
SELECT 'health', 'fda_drug_recalls', 'T7_status',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'status outside (Terminated, Ongoing, Completed)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_recalls', allow_moved_paths := true)
      WHERE status IS NOT NULL AND status NOT IN ('Terminated', 'Ongoing', 'Completed'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_drug_shortages
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true));

-- T2: row_count (whole dataset is ~1,600 rows — single unpaginated bulk partition)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 FDA drug shortage episode records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls_or_dupes (package_ndc + initial_posting_date). WARN not FAIL — a handful of
-- exact-duplicate rows are a known artifact in FDA's own source feed (confirmed live 27 Aug
-- 2026: 4 duplicate pairs out of 1,624 total rows), not a pipeline defect.
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T6_pk_nulls_or_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'NULL package_ndc/initial_posting_date, or duplicate (package_ndc, initial_posting_date) pairs'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT package_ndc, initial_posting_date, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true)
    WHERE package_ndc IS NULL OR initial_posting_date IS NULL
    GROUP BY 1, 2
    UNION ALL
    SELECT package_ndc, initial_posting_date, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true)
    WHERE package_ndc IS NOT NULL AND initial_posting_date IS NOT NULL
    GROUP BY 1, 2
    HAVING COUNT(*) > 1
  )
);

-- T7: status values
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages', 'T7_status',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'status outside (Current, To Be Discontinued, Resolved)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages', allow_moved_paths := true)
      WHERE status IS NOT NULL AND status NOT IN ('Current', 'To Be Discontinued', 'Resolved'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_drug_shortages_history (Wayback Machine captures of FDA's own CSV export)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true));

-- T2: row_count (each snapshot is ~1,600-2,100 rows; threshold scaled down for a DQ-mode
-- partial-timestamp validation run rather than the full ~99-snapshot production set)
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 rows across ingested snapshots'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols. Counts non-null values: SUMMARIZE rounds null_percentage to two decimals,
-- which reports a column holding a few values in 200k rows as 100% null.
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    UNPIVOT (
      -- company_info_link is empty in the source export itself
      SELECT COUNT(COLUMNS(* EXCLUDE (company_info_link)))
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true)
    ) ON COLUMNS(*) INTO NAME column_name VALUE non_null
  )
  WHERE non_null = 0
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: exact duplicate rows, or NULL presentation. The export has no unique column subset, so
-- the grain is the distinct export line.
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T6_duplicate_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows identical in every column to another row'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true))
    - (SELECT COUNT(*) FROM (SELECT DISTINCT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true))) AS n
);

INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T6_null_presentation',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL snapshot_date or presentation'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true)
      WHERE snapshot_date IS NULL OR presentation IS NULL);

-- T7: status values
INSERT INTO dq_results
SELECT 'health', 'fda_drug_shortages_history', 'T7_status',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'status outside (Current, To Be Discontinued, Resolved)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_drug_shortages_history', allow_moved_paths := true)
      WHERE status IS NOT NULL AND status NOT IN ('Current', 'To Be Discontinued', 'Resolved'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: chr_premature_death (County Health Rankings; one national CSV, nation/state/county rows)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true));

-- T2: row_count (1 nation + 51 states/DC + ~3,143-3,155 counties/county-equivalents)
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T2_row_count',
  CASE WHEN n >= 3100 THEN 'pass' ELSE 'fail' END,
  n, 3100, 'Expected ~3,200 rows (1 nation + 51 states + ~3,150 counties)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true))
    WHERE approx_unique <= 1
      -- release_year is legitimately constant: this table is one annual CHR release file, not
      -- a multi-year time series (see the table comment)
      AND column_name NOT IN ('type', 'release_year')
  )
);

-- T6: pk_nulls (fips_code NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fips_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true) WHERE fips_code IS NULL);

-- T7: geo_level domain
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T7_geo_level_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'geo_level outside (nation, state, county)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true)
      WHERE geo_level NOT IN ('nation', 'state', 'county'));

-- T7: county row count (distinct US counties/county-equivalents)
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T7_county_count',
  CASE WHEN n BETWEEN 3000 AND 3300 THEN 'pass' ELSE 'fail' END,
  n, 3143, 'Distinct county-grain fips_code values (expected ~3,143-3,155)'
FROM (SELECT COUNT(DISTINCT fips_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true) WHERE geo_level = 'county');

-- T7: premature_death_rate plausibility (YPLL per 100k; national historical range is roughly
-- 4,000-12,000, county extremes run far higher — bound loosely, not tightly). The upper bound
-- clears the real maximum in the 2025 release, 46,418 for Buffalo County SD (verified against
-- the source CSV): the South Dakota tribal-land counties legitimately sit near 40,000-46,000,
-- so a tighter ceiling warns on correct data every run.
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death', 'T7_rate_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'premature_death_rate outside plausible [500, 60000] YPLL-per-100k range'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death', allow_moved_paths := true)
      WHERE premature_death_rate IS NOT NULL AND (premature_death_rate < 500 OR premature_death_rate > 60000));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_state_vital_provisional (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true));

-- T2: row_count (1,980 upstream at 2026-09-02: state x year x month x 3 indicators)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T2_row_count',
  CASE WHEN n >= 1900 THEN 'pass' ELSE 'fail' END,
  n, 1900, 'Expected ~1,980 rows (jurisdiction x month x indicator)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL state, year, month or indicator'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true)
      WHERE state IS NULL OR year IS NULL OR month IS NULL OR indicator IS NULL);

-- T7: indicator domain
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T7_indicator_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'indicator outside (Number of Live Births, Number of Deaths, Number of Infant Deaths)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true)
      WHERE indicator NOT IN ('Number of Live Births', 'Number of Deaths', 'Number of Infant Deaths'));

-- T7: jurisdiction coverage (50 states + DC + territories + the UNITED STATES total row)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_vital_provisional', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct state values'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_vital_provisional', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_county_overdose_deaths (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_county_overdose_deaths', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true));

-- T2: row_count (226,368 upstream at 2026-09-02; grows monthly)
INSERT INTO dq_results
SELECT 'health', 'cdc_county_overdose_deaths', 'T2_row_count',
  CASE WHEN n >= 200000 THEN 'pass' ELSE 'fail' END,
  n, 200000, 'Expected ~226,000+ rows (county x 12-month-ending period)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_county_overdose_deaths', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      -- footnote is populated only on suppressed rows, so it is legitimately sparse but not
      -- fully null; type is the constant discriminator
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_county_overdose_deaths', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL fips, year or month'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true)
      WHERE fips IS NULL OR year IS NULL OR month IS NULL);

-- T7: county coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_county_overdose_deaths', 'T7_county_coverage',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Distinct county fips values'
FROM (SELECT COUNT(DISTINCT fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_overdose_deaths', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_ari_activity_state (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_ari_activity_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'cdc_ari_activity_state', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Latest-week snapshot: one row per geography (56 at 2026-11-15)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_ari_activity_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_ari_activity_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL week_end or geography or label'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true)
      WHERE week_end IS NULL OR geography IS NULL OR label IS NULL);

-- T7: coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_ari_activity_state', 'T7_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct geographies (states, DC, NYC, PR, nation)'
FROM (SELECT COUNT(DISTINCT geography) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ari_activity_state', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_covid_death_rates_state (data.cdc.gov mpx5-t7tu; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T2_row_count',
  CASE WHEN n >= 40000 THEN 'pass' ELSE 'fail' END,
  n, 40000, 'Full history from 2020'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'None' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'None' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'data_as_of')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL key column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) WHERE jurisdiction IS NULL OR period_type IS NULL OR period_end IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_state_coverage',
  CASE WHEN n = 52 THEN 'pass' ELSE 'fail' END,
  n, 52, 'Distinct state_fips: 50 states, DC, PR'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_fips_on_state_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'state_fips set exactly on geo_level=state'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) WHERE (geo_level = 'state') <> (state_fips IS NOT NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_period_types',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END,
  n, 3, 'weekly, cumulative, three_month'
FROM (SELECT COUNT(DISTINCT period_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_us_cumulative_toll',
  CASE WHEN n >= 1100000 THEN 'pass' ELSE 'fail' END,
  n, 1100000, 'US cumulative COVID-19 deaths (about 1.24M through 2025)'
FROM (SELECT MAX(covid_deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) WHERE geo_level = 'national' AND period_type = 'cumulative');

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_age_adjusted_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Cumulative state age-adjusted rate outside 50-1000, or missing, at the latest period'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) WHERE geo_level = 'state' AND period_type = 'cumulative' AND period_end = (SELECT MAX(period_end) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true)) AND (age_adjusted_rate IS NULL OR age_adjusted_rate NOT BETWEEN 50 AND 1000));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T7_suppression_kept_null',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Suppressed weekly counts stay NULL'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) WHERE period_type = 'weekly' AND covid_deaths IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_death_rates_state', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate primary keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT jurisdiction, period_type, period_end FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_death_rates_state', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_covid_deaths_weekly_state (data.cdc.gov r8kw-7aab; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T2_row_count',
  CASE WHEN n >= 18000 THEN 'pass' ELSE 'fail' END,
  n, 18000, 'Full history from 2020'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'None' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'None' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'data_as_of', 'footnote')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL key column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true) WHERE jurisdiction IS NULL OR week_ending_date IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T7_state_coverage',
  CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END,
  n, 51, 'Distinct state_fips: 49 states (New York is partial_state), DC, PR'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T7_reaches_2026',
  CASE WHEN n >= 2026 THEN 'pass' ELSE 'fail' END,
  n, 2026, 'Latest week-ending year'
FROM (SELECT EXTRACT(YEAR FROM MAX(week_ending_date)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T7_us_covid_toll',
  CASE WHEN n >= 1100000 THEN 'pass' ELSE 'fail' END,
  n, 1100000, 'Sum of national weekly COVID-19 deaths'
FROM (SELECT SUM(covid_deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true) WHERE geo_level = 'national');

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T7_suppression_kept_null',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Suppressed counts stay NULL'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true) WHERE covid_deaths IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_covid_deaths_weekly_state', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate primary keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT jurisdiction, week_ending_date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_deaths_weekly_state', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_ili_activity_state_archive (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_ili_activity_state_archive', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'cdc_ili_activity_state_archive', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected 5,775 rows (frozen archive)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_ili_activity_state_archive', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_ili_activity_state_archive', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL week_ending or state or activity_level'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true)
      WHERE week_ending IS NULL OR state IS NULL OR activity_level IS NULL);

-- T7: coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_ili_activity_state_archive', 'T7_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states/jurisdictions'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_ili_activity_state_archive', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_resp_net_rates (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_resp_net_rates', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'cdc_resp_net_rates', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END,
  n, 100000, 'Expected ~126,000 rows at 2026-11-15'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_resp_net_rates', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_resp_net_rates', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL surveillance_network or season or date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true)
      WHERE surveillance_network IS NULL OR season IS NULL OR date IS NULL);

-- T7: coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_resp_net_rates', 'T7_coverage',
  CASE WHEN n >= 4 THEN 'pass' ELSE 'fail' END,
  n, 4, 'Distinct surveillance networks (COVID-NET, RSV-NET, FluSurv-NET, Combined)'
FROM (SELECT COUNT(DISTINCT surveillance_network) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_resp_net_rates', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_places_county (data.cdc.gov Socrata swc5-untb; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true));

-- T2: row_count (229,298 upstream at 2026-09-29)
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T2_row_count',
  CASE WHEN n >= 200000 THEN 'pass' ELSE 'fail' END,
  n, 200000, 'Expected ~229,000 rows (county x measure x value type x year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL locationid, year, measureid or data_value_type'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true)
      WHERE locationid IS NULL OR year IS NULL OR measureid IS NULL OR data_value_type IS NULL);

-- T7: county coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T7_county_coverage',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Distinct county FIPS values'
FROM (SELECT COUNT(DISTINCT locationid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true));

-- T7: asthma measure present with plausible prevalence (percent of adults)
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T7_asthma_range',
  CASE WHEN n >= 2900 AND lo >= 0 AND hi <= 30 THEN 'pass' ELSE 'fail' END,
  n, 2900, 'CASTHMA crude-prevalence counties per year; values 0-30 percent'
FROM (SELECT COUNT(*) AS n, MIN(CAST(data_value AS DOUBLE)) AS lo, MAX(CAST(data_value AS DOUBLE)) AS hi
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true)
      WHERE measureid = 'CASTHMA' AND data_value_type = 'Crude prevalence' AND year = '2023');

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cdc_places_county', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, locationid, measureid, datavaluetypeid) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, locationid, measureid, datavaluetypeid FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_places_county', allow_moved_paths := true)
  GROUP BY 1,2,3,4 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_county_injury_mortality (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_county_injury_mortality', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true));

-- T2: row_count (132,000 upstream at 2026-09-02)
INSERT INTO dq_results
SELECT 'health', 'cdc_county_injury_mortality', 'T2_row_count',
  CASE WHEN n >= 120000 THEN 'pass' ELSE 'fail' END,
  n, 120000, 'Expected ~132,000 rows (county x intent x period)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_county_injury_mortality', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_county_injury_mortality', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL geoid, intent or period'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true)
      WHERE geoid IS NULL OR intent IS NULL OR period IS NULL);

-- T7: county coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_county_injury_mortality', 'T7_county_coverage',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Distinct county geoid values'
FROM (SELECT COUNT(DISTINCT geoid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_county_injury_mortality', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_state_injury_mortality (data.cdc.gov Socrata fpsi-y8tj; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true));

-- T2: row_count (2,142 upstream at 2026-11-20: 51 states x 6 intents x 7 periods)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T2_row_count',
  CASE WHEN n >= 2100 THEN 'pass' ELSE 'fail' END,
  n, 2100, 'Expected ~2,142 rows (state x intent x period)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (type is a constant discriminator)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL geoid, intent, period or year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true)
      WHERE geoid IS NULL OR intent IS NULL OR period IS NULL OR year IS NULL);

-- T7: state coverage (50 states + DC)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T7_state_coverage',
  CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END,
  n, 51, 'Distinct state geoid values'
FROM (SELECT COUNT(DISTINCT geoid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true));

-- T8: pk duplication (geoid, intent, period)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (geoid, intent, period) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT geoid, intent, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true)
  GROUP BY 1,2,3 HAVING COUNT(*) > 1));

-- T9: expected value (California All_Homicide 2023 = 5.1, 2024 = 4.5 per 100,000, per CDC)
INSERT INTO dq_results
SELECT 'health', 'cdc_state_injury_mortality', 'T9_ca_homicide_known_values',
  CASE WHEN ABS(r23 - 5.1) < 0.05 AND ABS(r24 - 4.5) < 0.05 THEN 'pass' ELSE 'fail' END,
  r24, 4.5, 'California All_Homicide rate 2023=5.1, 2024=4.5'
FROM (SELECT MAX(CASE WHEN year = 2023 THEN rate END) AS r23,
             MAX(CASE WHEN year = 2024 THEN rate END) AS r24
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_state_injury_mortality', allow_moved_paths := true)
      WHERE name = 'California' AND intent = 'All_Homicide' AND period = CAST(year AS VARCHAR));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_sti_surveillance (CDC NCHHSTP AtlasPlus; monthly full re-read, 2000 onward)
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T2_row_count
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T2_row_count',
  CASE WHEN n >= 500000 THEN 'pass' ELSE 'fail' END,
  n, 500000, 'About 24k rows per year since 2000'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No all-null columns'
       ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ' ORDER BY column_name) AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No constant columns'
       ELSE 'Constant columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ' ORDER BY column_name) AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')
  )
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'No nulls in primary key or data_status'
FROM (SELECT COUNT(*) FILTER (WHERE year IS NULL OR indicator_code IS NULL OR geo_level IS NULL OR geo_name IS NULL OR sex IS NULL OR age_group IS NULL OR race_ethnicity IS NULL OR data_status IS NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_six_diseases
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_six_diseases',
  CASE WHEN n = 6 THEN 'pass' ELSE 'fail' END,
  n, 6, 'All six STI indicators present'
FROM (SELECT COUNT(DISTINCT indicator_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_year_span
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_year_span',
  CASE WHEN n >= 24 THEN 'pass' ELSE 'fail' END,
  n, 24, 'Years with county case counts (2000-2023 finalized)'
FROM (SELECT COUNT(DISTINCT year) FILTER (WHERE geo_level = 'county' AND cases IS NOT NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_county_grain
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_county_grain',
  CASE WHEN n >= 3100 THEN 'pass' ELSE 'fail' END,
  n, 3100, 'Counties with 2023 values'
FROM (SELECT COUNT(DISTINCT county_fips) FILTER (WHERE year = 2023 AND cases IS NOT NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_geo_codes
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_geo_codes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'FIPS codes match geo_level'
FROM (SELECT COUNT(*) FILTER (WHERE (geo_level = 'national' AND (state_fips IS NOT NULL OR county_fips IS NOT NULL)) OR (geo_level = 'state' AND (state_fips IS NULL OR county_fips IS NOT NULL)) OR (geo_level = 'county' AND (county_fips IS NULL OR length(county_fips) <> 5)) OR geo_level NOT IN ('national', 'state', 'county')) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_texas_congenital_2023
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_texas_congenital_2023',
  CASE WHEN n BETWEEN 200 AND 280 THEN 'pass' ELSE 'fail' END,
  n, 200, 'Texas 2023 congenital syphilis rate per 100k live births (238.4 at onboarding)'
FROM (SELECT MAX(rate_per_100k) FILTER (WHERE indicator_code = 214 AND year = 2023 AND geo_level = 'state' AND state_fips = '48') AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T7_value_ranges
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Non-negative values consistent with data_status'
FROM (SELECT COUNT(*) FILTER (WHERE cases < 0 OR rate_per_100k < 0 OR (data_status = 'Not Suppressed' AND cases IS NULL) OR (data_status = 'Data not available' AND (rate_per_100k IS NOT NULL OR (cases IS NOT NULL AND age_group <> 'Unknown' AND race_ethnicity <> 'Unknown')))) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- T8_pk_duplicates
INSERT INTO dq_results
SELECT 'health', 'cdc_sti_surveillance', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Primary key is unique'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (year, indicator_code, geo_level, geo_name, sex, age_group, race_ethnicity)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_sti_surveillance', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_nndss_weekly (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true));

-- T2: row_count (1,991,640 upstream at 2026-09-27: reporting_area x disease x mmwr_week, 2022-2026)
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T2_row_count',
  CASE WHEN n >= 1900000 THEN 'pass' ELSE 'fail' END,
  n, 1900000, 'Expected ~1,990,000+ rows (reporting_area x disease x mmwr_week)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL reporting_area, mmwr_year, mmwr_week or disease'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true)
      WHERE reporting_area IS NULL OR mmwr_year IS NULL OR mmwr_week IS NULL OR disease IS NULL);

-- T7: disease coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T7_disease_coverage',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Distinct disease label values (139 upstream at 2026-09-27)'
FROM (SELECT COUNT(DISTINCT disease) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true));

-- T7: measles present
INSERT INTO dq_results
SELECT 'health', 'cdc_nndss_weekly', 'T7_measles_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with disease LIKE Measles%'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nndss_weekly', allow_moved_paths := true)
      WHERE disease LIKE 'Measles%');

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_school_vaccination_coverage (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true));

-- T2: row_count (8,753 upstream at 2026-09-27: geography x vaccine/dose x school_year, 2009-10 to 2025-26)
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T2_row_count',
  CASE WHEN n >= 8000 THEN 'pass' ELSE 'fail' END,
  n, 8000, 'Expected ~8,750 rows (geography x vaccine/dose x school_year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL vaccine, geography_type, geography or school_year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true)
      WHERE vaccine IS NULL OR geography_type IS NULL OR geography IS NULL OR school_year IS NULL);

-- T7: vaccine coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T7_vaccine_coverage',
  CASE WHEN n >= 5 THEN 'pass' ELSE 'fail' END,
  n, 5, 'Distinct vaccine values (7 upstream at 2026-09-27, including MMR and Exemption)'
FROM (SELECT COUNT(DISTINCT vaccine) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true));

-- T7: MMR national 2025-26 sanity check
INSERT INTO dq_results
SELECT 'health', 'cdc_school_vaccination_coverage', 'T7_mmr_national_current',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with vaccine=MMR, geography=United States, school_year=2025-26'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_school_vaccination_coverage', allow_moved_paths := true)
      WHERE vaccine = 'MMR' AND geography = 'United States' AND school_year = '2025-26');

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_nis_child_vaccination_coverage (data.cdc.gov Socrata fhky-rtsk; NIS-Child)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true));

-- 141,052 upstream at 2026-11-25
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T2_row_count',
  CASE WHEN n >= 135000 THEN 'pass' ELSE 'fail' END,
  n, 135000, 'Expected ~141,000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL vaccine, geography, birth_cohort, dimension_type or dimension'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true)
      WHERE vaccine IS NULL OR geography_type IS NULL OR geography IS NULL OR birth_cohort IS NULL
         OR dimension_type IS NULL OR dimension IS NULL);

-- The lower bound is not floored: CDC publishes normal-approximation intervals that go below 0
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with estimate or CI upper outside 0-100, or CI lower above 100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true)
      WHERE coverage_estimate NOT BETWEEN 0 AND 100 OR ci_95_upper NOT BETWEEN 0 AND 100 OR ci_95_lower > 100);

-- 3 rows upstream at 2026-11-25: South Dakota Hep A "62.4 to 51.4" and "61.8 to 51.4", Kansas
-- Hep A 66.0 with "53.2 to 61.3"
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T7_ci_brackets_estimate',
  CASE WHEN n <= 3 THEN 'pass' ELSE 'fail' END,
  n, 3, 'Rows whose estimate is outside its own confidence interval'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true)
      WHERE coverage_estimate < ci_95_lower OR coverage_estimate > ci_95_upper);

-- NA is published for ~1.5% of rows; a mostly-null estimate means the parse broke
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T7_estimate_populated',
  CASE WHEN n >= 0.95 THEN 'pass' ELSE 'fail' END,
  n, 0.95, 'Share of rows with a coverage estimate'
FROM (SELECT COUNT(coverage_estimate)::DOUBLE / NULLIF(COUNT(*), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true));

-- MMWR 73(38): HepB birth dose, born 2018-2019, 80.3% (95% CI 79.4-81.1)
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T7_hepb_birth_dose_published',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'US HepB birth dose 2018-2019 matches MMWR 80.3 (79.4-81.1)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true)
      WHERE vaccine = 'Hep B' AND dose = '≥1 Dose, 3 Day (Birth Dose)' AND geography = 'United States'
        AND birth_cohort = '2018-2019' AND dimension = '0-3 Days'
        AND coverage_estimate = 80.3 AND ci_95_lower = 79.4 AND ci_95_upper = 81.1);

-- T8: pk duplication
INSERT INTO dq_results
SELECT 'health', 'cdc_nis_child_vaccination_coverage', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicated primary-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_nis_child_vaccination_coverage', allow_moved_paths := true)
  GROUP BY type, vaccine, dose, geography_type, geography, birth_cohort, dimension_type, dimension
  HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_teen_birth_rates_county (data.cdc.gov Socrata; one paginated JSON artifact)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_teen_birth_rates_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true));

-- T2: row_count (56,466 upstream at 2026-09-02: county x year)
INSERT INTO dq_results
SELECT 'health', 'cdc_teen_birth_rates_county', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Expected ~56,000 rows (county x year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_teen_birth_rates_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_teen_birth_rates_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL combined_fips_code or year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true)
      WHERE combined_fips_code IS NULL OR year IS NULL);

-- T7: county coverage
INSERT INTO dq_results
SELECT 'health', 'cdc_teen_birth_rates_county', 'T7_county_coverage',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Distinct county combined_fips_code values'
FROM (SELECT COUNT(DISTINCT combined_fips_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_teen_birth_rates_county', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_yrbss_mental_health (data.cdc.gov Socrata nu3s-3dwd; question x area x subgroup x year)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true));

-- T2: row_count (7,160 upstream at 2026-12-12: 2019, 2021, 2023)
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T2_row_count',
  CASE WHEN n >= 7000 THEN 'pass' ELSE 'fail' END,
  n, 7000, 'Expected ~7,160 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL year, question, area, demographics_type or demographics_value'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true)
      WHERE year IS NULL OR question IS NULL OR area IS NULL
         OR demographics_type IS NULL OR demographics_value IS NULL);

-- T7: expected years and national persistent-sadness anchor (2021 national overall was ~42%)
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T7_years_and_anchor',
  CASE WHEN yrs >= 3 AND anchor BETWEEN 38 AND 46 THEN 'pass' ELSE 'fail' END,
  yrs, 3, 'Distinct years; 2021 national overall persistent sadness percent = ' || COALESCE(CAST(anchor AS VARCHAR), 'NULL')
FROM (
  SELECT (SELECT COUNT(DISTINCT year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true)) AS yrs,
         (SELECT MAX(TRY_CAST(percent AS DOUBLE)) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true)
           WHERE year = '2021' AND area_abbr = 'XX' AND demographics_type = 'Total'
             AND question LIKE '%sad or hopeless%') AS anchor
);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cdc_yrbss_mental_health', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, question, area, demographics_type, demographics_value) groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_yrbss_mental_health', allow_moved_paths := true)
  GROUP BY year, question, area, demographics_type, demographics_value
  HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nchs_state_preterm_births (NCHS Stats of the States map JSON; state x year)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true));

-- T2: row_count (12 years x 51 = 612 upstream at 2026-11-20)
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T2_row_count',
  CASE WHEN n >= 561 THEN 'pass' ELSE 'fail' END,
  n, 561, 'Expected ~612 rows (51 states incl. DC x 12 data years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL year, state_abbr or preterm_birth_pct'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true)
      WHERE year IS NULL OR state_abbr IS NULL OR preterm_birth_pct IS NULL);

-- T7: value range (percent of births; every state well inside 3-25)
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T7_value_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with preterm_birth_pct outside 3-25'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true)
      WHERE preterm_birth_pct < 3 OR preterm_birth_pct > 25);

-- T7b: state coverage
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T7_state_coverage',
  CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END,
  n, 51, 'Distinct state_abbr (50 states + DC)'
FROM (SELECT COUNT(DISTINCT state_abbr) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true));

-- T8: pk_duplication
INSERT INTO dq_results
SELECT 'health', 'nchs_state_preterm_births', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, state_abbr) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, state_abbr FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_preterm_births', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nchs_state_low_birthweight (NCHS Stats of the States map JSON; state x year)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true));

-- T2: row_count (12 years x 51 = 612 upstream at 2026-11-20)
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T2_row_count',
  CASE WHEN n >= 561 THEN 'pass' ELSE 'fail' END,
  n, 561, 'Expected ~612 rows (51 states incl. DC x 12 data years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL year, state_abbr or low_birthweight_pct'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true)
      WHERE year IS NULL OR state_abbr IS NULL OR low_birthweight_pct IS NULL);

-- T7: value range (percent of births; every state well inside 3-25)
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T7_value_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with low_birthweight_pct outside 3-25'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true)
      WHERE low_birthweight_pct < 3 OR low_birthweight_pct > 25);

-- T7b: state coverage
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T7_state_coverage',
  CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END,
  n, 51, 'Distinct state_abbr (50 states + DC)'
FROM (SELECT COUNT(DISTINCT state_abbr) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true));

-- T8: pk_duplication
INSERT INTO dq_results
SELECT 'health', 'nchs_state_low_birthweight', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, state_abbr) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, state_abbr FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_state_low_birthweight', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_adverse_events
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true));

-- T2: row_count (DQ sample: one capped partition file from each of several publication years)
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T2_row_count',
  CASE WHEN n >= 8000 THEN 'pass' ELSE 'fail' END,
  n, 8000, 'Expected 2000 reports from each of 4 sampled publication quarters'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true));

-- T7: history_retained (a current-year run window must still load the older partition files)
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T7_history_retained',
  CASE WHEN older > 0 AND recent > 0 THEN 'pass' ELSE 'fail' END,
  older, 1, 'Reports received 2012 or earlier, alongside ' || recent || ' from the last two years'
FROM (SELECT
    COUNT(*) FILTER (WHERE TRY_CAST(receive_year AS INTEGER) <= 2012) AS older,
    COUNT(*) FILTER (WHERE TRY_CAST(receive_year AS INTEGER) >= year(current_date) - 1) AS recent
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (safety_report_id NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL safety_report_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true) WHERE safety_report_id IS NULL);

-- T6: one row per report
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'safety_report_id values on more than one row'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT safety_report_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true)
  GROUP BY safety_report_id HAVING COUNT(*) > 1));

-- T7: serious flag values (1 = serious)
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T7_serious_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'serious value not in (1, 2)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true)
      WHERE serious IS NOT NULL AND serious NOT IN ('1', '2'));

-- T7: patient_sex values (1=male, 2=female)
INSERT INTO dq_results
SELECT 'health', 'fda_adverse_events', 'T7_patient_sex',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'patient_sex value not in (1, 2)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_adverse_events', allow_moved_paths := true)
      WHERE patient_sex IS NOT NULL AND patient_sex NOT IN ('0', '1', '2'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fda_device_recalls
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 FDA device recall records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (cfres_id NOT NULL; warn because older records may have null cfres_id)
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'NULL cfres_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true) WHERE cfres_id IS NULL);

-- T7: recall_status values (Open, Classified and Completed are valid FDA device recall states)
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T7_recall_status',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'recall_status outside (Terminated, Ongoing, Open, Classified, Completed)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true)
      WHERE recall_status IS NOT NULL AND recall_status NOT IN ('Terminated', 'Ongoing', 'Open, Classified', 'Completed'));

-- T7: root_cause_description non-null rate (FDA device recalls use 43+ granular categories; no closed set)
INSERT INTO dq_results
SELECT 'health', 'fda_device_recalls', 'T7_root_cause_null_rate',
  CASE WHEN null_pct <= 10.0 THEN 'pass' ELSE 'warn' END,
  null_pct, 10.0, 'root_cause_description null rate above 10%'
FROM (SELECT 100.0 * COUNT(*) FILTER (WHERE root_cause_description IS NULL) / COUNT(*) AS null_pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_device_recalls', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: clinical_trials
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true));

-- T2: row_count (~500k studies total)
INSERT INTO dq_results
-- DQ-mode sample: clinical_trials has dqRowLimit=25000 (per fetch-unit), so DQ holds ~25k, not
-- the prod ~500k. Cap-aware floor; do not raise to prod scale.
SELECT 'health', 'clinical_trials', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Sampled via dqRowLimit=25000 (DQ mode); prod has ~500k studies'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (enrollment_count excluded: optional field, not populated for all studies)
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'enrollment_count')
  )
);

-- T5: all_same_value (enrollment_count excluded: optional field, not populated for all studies)
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'enrollment_count')
  )
);

-- T6: pk_nulls (nct_id NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL nct_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true) WHERE nct_id IS NULL);

-- T7: study_type values
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T7_study_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'study_type outside known set'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true)
      WHERE study_type IS NOT NULL
        AND study_type NOT IN ('INTERVENTIONAL', 'OBSERVATIONAL', 'EXPANDED_ACCESS'));

-- T7: funder_type values
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T7_funder_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'funder_type outside known set'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true)
      WHERE funder_type IS NOT NULL
        AND funder_type NOT IN ('INDUSTRY', 'NIH', 'OTHER_GOV', 'FED', 'INDIV', 'NETWORK', 'RRCF', 'STATE', 'UNKNOWN', 'OTHER'));

-- T8: has_results reporting rate sanity (registry-wide rate is ~13-20%; a DQ-sample rate
-- outside a wide 1-60% band signals the field mapping broke, not normal sample variance)
INSERT INTO dq_results
SELECT 'health', 'clinical_trials', 'T8_has_results_rate',
  CASE WHEN pct BETWEEN 1.0 AND 60.0 THEN 'pass' ELSE 'warn' END,
  pct, 0, 'Percent of sampled studies with has_results = true'
FROM (
  SELECT 100.0 * SUM(CASE WHEN has_results THEN 1 ELSE 0 END) / COUNT(*) AS pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trials', allow_moved_paths := true)
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: clinical_trial_conditions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true));

-- T2: row_count (proportional to clinical_trials sample; ~1.8 conditions per trial)
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T2_row_count',
  CASE WHEN n >= 1500 THEN 'pass' ELSE 'fail' END,
  n, 1500, 'Expected at least 1500 clinical trial condition records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (nct_id, condition_name NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL nct_id or condition_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true)
      WHERE nct_id IS NULL OR condition_name IS NULL);

-- T7: nct_id format (NCT prefix)
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_conditions', 'T7_nct_id_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'nct_id not starting with NCT'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_conditions', allow_moved_paths := true)
      WHERE nct_id IS NOT NULL AND nct_id NOT LIKE 'NCT%');

-- ─────────────────────────────────────────────────────────────
-- TABLE: clinical_trial_interventions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true));

-- T2: row_count (proportional to clinical_trials sample; ~1.6 interventions per trial)
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T2_row_count',
  CASE WHEN n >= 1500 THEN 'pass' ELSE 'fail' END,
  n, 1500, 'Expected at least 1500 clinical trial intervention records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (nct_id, intervention_name NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL nct_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true)
      WHERE nct_id IS NULL);

-- T7: intervention_type values
INSERT INTO dq_results
SELECT 'health', 'clinical_trial_interventions', 'T7_intervention_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'intervention_type outside known set'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/clinical_trial_interventions', allow_moved_paths := true)
      WHERE intervention_type IS NOT NULL
        AND intervention_type NOT IN ('BEHAVIORAL', 'BIOLOGICAL', 'COMBINATION_PRODUCT', 'DEVICE', 'DIAGNOSTIC_TEST',
                                      'DIETARY_SUPPLEMENT', 'DRUG', 'GENETIC', 'PROCEDURE', 'RADIATION', 'OTHER'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_covid_vaccinations
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_covid_vaccinations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true));

-- T2: row_count (data frozen at 2023-05-12)
INSERT INTO dq_results
SELECT 'health', 'cdc_covid_vaccinations', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 CDC COVID vaccination records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cdc_covid_vaccinations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cdc_covid_vaccinations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: skipped — all non-partition columns are nullable per health-schema.yaml

-- T7: demographic_category diversity
INSERT INTO dq_results
SELECT 'health', 'cdc_covid_vaccinations', 'T7_demographic_coverage',
  CASE WHEN n >= 5 THEN 'pass' ELSE 'warn' END,
  n, 5, 'Distinct demographic_category values (age groups, race/ethnicity, overall)'
FROM (SELECT COUNT(DISTINCT demographic_category) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_covid_vaccinations', allow_moved_paths := true)
      WHERE demographic_category IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_hospital_quality
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true));

-- T2: row_count (~5,426 facilities)
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 CMS hospital quality records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (facility_id NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL facility_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true) WHERE facility_id IS NULL);

-- T7: state coverage (hospitals in all 50 states)
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with hospital records'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true)
      WHERE state IS NOT NULL);

-- T7: overall_rating range
INSERT INTO dq_results
SELECT 'health', 'cms_hospital_quality', 'T7_overall_rating',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'overall_rating outside (1-5 or Not Available)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_hospital_quality', allow_moved_paths := true)
      WHERE overall_rating IS NOT NULL
        AND overall_rating NOT IN ('1', '2', '3', '4', '5', 'Not Available', ''));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_nursing_home
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true));

-- T2: row_count (~14,690 facilities)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T2_row_count',
  CASE WHEN n >= 14000 THEN 'pass' ELSE 'fail' END,
  n, 14000, 'Expected at least 14000 CMS nursing home records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (ccn NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL ccn rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true) WHERE ccn IS NULL);

-- T7: state coverage (facilities in all 50 states)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with nursing home records'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true)
      WHERE state IS NOT NULL);

-- T7: staffing hours plausible (a real facility's total nurse hours per resident per day
-- is a small positive number, typically 1-10; catches a unit/decimal parsing error)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T7_staffing_hours_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'total_nurse_hours_per_resident_day outside [0, 24]'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true)
      WHERE total_nurse_hours_per_resident_day IS NOT NULL
        AND total_nurse_hours_per_resident_day <> ''
        AND (TRY_CAST(total_nurse_hours_per_resident_day AS DOUBLE) < 0
             OR TRY_CAST(total_nurse_hours_per_resident_day AS DOUBLE) > 24));

-- T7: deficiency count present for at least some facilities (proves the join between
-- staffing and health-inspection data this table exists to provide actually landed)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home', 'T7_deficiencies_populated',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Rows with a non-null, non-empty total_health_deficiencies'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home', allow_moved_paths := true)
      WHERE total_health_deficiencies IS NOT NULL AND total_health_deficiencies <> '');

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_nursing_home_deficiencies
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true));

-- T2: row_count (~419K citations)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T2_row_count',
  CASE WHEN n >= 400000 THEN 'pass' ELSE 'fail' END,
  n, 400000, 'Expected at least 400K CMS health deficiency citations'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true))
    WHERE approx_unique <= 1
      -- survey_type is always 'Health' (Fire Safety Deficiencies are a separate CMS dataset),
      -- deficiency_prefix is always 'F' (federal tag) — both real constants, excluded from warn.
      AND column_name NOT IN ('type', 'survey_type', 'deficiency_prefix')
  )
);

-- T6: pk_nulls (ccn, survey_date, deficiency_tag_number NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL PK-component rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true)
      WHERE ccn IS NULL OR survey_date IS NULL OR deficiency_tag_number IS NULL);

-- T7: state coverage (citations in all 50 states + territories)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with deficiency citations'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true)
      WHERE state IS NOT NULL);

-- T7: scope_severity_code values valid (A–L scale)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T7_severity_codes_valid',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'scope_severity_code outside A–L'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true)
      WHERE scope_severity_code IS NOT NULL
        AND scope_severity_code <> ''
        AND scope_severity_code NOT IN ('A','B','C','D','E','F','G','H','I','J','K','L'));

-- T7: serious citations present (G–L severity = actual harm / immediate jeopardy)
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T7_serious_citations_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Rows with G–L scope_severity_code'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true)
      WHERE scope_severity_code IN ('G','H','I','J','K','L'));

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cms_nursing_home_deficiencies', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate PK rows (ccn + survey_date + deficiency_tag_number + inspection_cycle)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT ccn, survey_date, deficiency_tag_number, inspection_cycle, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_nursing_home_deficiencies', allow_moved_paths := true)
    GROUP BY ccn, survey_date, deficiency_tag_number, inspection_cycle
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_pbj_nurse_staffing
-- (dqRowLimit=30000 caps the DQ sample to the first ~2 days of the newest quarter —
-- see govdata-dq-patterns "single-fetch bulk caveat"; thresholds below are sized to
-- that sample, not the full ~9GB/37-quarter production history)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true));

-- T2: row_count (dqRowLimit-capped sample: ~15K facilities/day x up to 2 days)
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END,
  n, 10000, 'Expected at least 10K rows (dqRowLimit=30000-capped sample)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true))
    WHERE approx_unique <= 1
      -- year/report_quarter are real constants within a dqRowLimit-capped single-quarter sample
      AND column_name NOT IN ('type', 'year', 'report_quarter')
  )
);

-- T6: pk_nulls (ccn, work_date NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL PK-component rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true)
      WHERE ccn IS NULL OR work_date IS NULL);

-- T7: state coverage
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'warn' END,
  n, 50, 'Distinct states with staffing rows in the capped sample'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true)
      WHERE state IS NOT NULL);

-- T7: resident_census populated
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T7_census_populated',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with a non-null resident_census'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true)
      WHERE resident_census IS NOT NULL);

-- T7: rn_hours populated (core staffing metric should not be universally null)
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T7_rn_hours_populated',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with a non-null rn_hours'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true)
      WHERE rn_hours IS NOT NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cms_pbj_nurse_staffing', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate PK rows (ccn + work_date)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT ccn, work_date, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pbj_nurse_staffing', allow_moved_paths := true)
    GROUP BY ccn, work_date
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: medicaid_drug_utilization
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true));

-- T2: row_count (~5M records/year, one partition per year from 2019)
INSERT INTO dq_results
-- DQ-mode sample: medicaid_drug_utilization has dqRowLimit=25000 per fetch-unit (per year), so
-- DQ holds ~25k x year-combinations, NOT the prod ~5.3M. Cap-aware floor; do not raise to prod scale.
SELECT 'health', 'medicaid_drug_utilization', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Sampled via dqRowLimit=25000/period (DQ mode); prod has ~5M per year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (state, ndc, year, quarter NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state, ndc, year, or quarter rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true)
      WHERE state IS NULL OR ndc IS NULL OR year IS NULL OR quarter IS NULL);

-- T7: quarter values
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T7_quarter_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'quarter outside (Q1, Q2, Q3, Q4)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true)
      WHERE quarter IS NOT NULL AND quarter NOT IN ('Q1', 'Q2', 'Q3', 'Q4'));

-- T7: each year holds its own dataset's rows (one id per year; a wrong id would repeat a year)
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T7_year_coverage',
  CASE WHEN n >= 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct years'
FROM (SELECT COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true));

-- T8: no PK duplication
INSERT INTO dq_results
SELECT 'health', 'medicaid_drug_utilization', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (state, ndc, year, quarter, utilization_type)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state, ndc, year, quarter, utilization_type
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_drug_utilization', allow_moved_paths := true)
  GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_mortality
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Expected at least 20000 CDC mortality records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
-- week_ending_date/age_adjusted_rate excluded: structurally null (weekly-only / annual-only fields)
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('source_type', 'week_ending_date', 'age_adjusted_rate')
  )
);

-- T5: all_same_value
-- week_ending_date/age_adjusted_rate excluded: structurally null (weekly-only / annual-only fields)
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('source_type', 'week_ending_date', 'age_adjusted_rate')
  )
);

-- T6: skipped — only source_type is NOT NULL and it is the partition column

-- T7: source_type values (annual, weekly)
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T7_source_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'source_type outside (annual, weekly)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true)
      WHERE source_type IS NOT NULL AND source_type NOT IN ('annual', 'weekly'));

-- T7: cause_name diversity (annual data)
INSERT INTO dq_results
SELECT 'health', 'cdc_mortality', 'T7_cause_name_coverage',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'warn' END,
  n, 10, 'Distinct cause_name values in annual data'
FROM (SELECT COUNT(DISTINCT cause_name) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_mortality', allow_moved_paths := true)
      WHERE source_type = 'annual' AND cause_name IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_brfss
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
-- DQ-mode sample: cdc_brfss has dqRowLimit=25000 (per fetch-unit), so DQ holds ~25k, not the
-- prod count. Cap-aware floor; do not raise to prod scale.
SELECT 'health', 'cdc_brfss', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Sampled via dqRowLimit=25000 (DQ mode); prod is the full BRFSS prevalence set'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
-- break_out/break_out_category excluded pending re-ETL with transformer fix
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'break_out', 'break_out_category')
  )
);

-- T5: all_same_value
-- break_out/break_out_category excluded pending re-ETL with transformer fix
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'break_out', 'break_out_category')
  )
);

-- T6: skipped — only type is NOT NULL and it is the partition column

-- T9: pk_duplicates — offset pages can repeat one row and skip another with the count unchanged
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T9_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows repeating (year, state, question, response, break_out_category, break_out)'
FROM (
  SELECT COUNT(*) - COUNT(DISTINCT (year, state, question, response, break_out_category, break_out)) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true)
);

-- T7: state coverage (50 states + DC)
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'warn' END,
  n, 50, 'Distinct states in BRFSS data'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true)
      WHERE state IS NOT NULL);

-- T7: year coverage — catches the year-partition collapse. Every commit goes through
-- replacePartitionsDataFiles, so a table keyed only on `type` has each run replace all prior
-- years with just its own; production sat at a single year (2018 of 2011-2024) undetected
-- because nothing asserted on year breadth. Bound is 2, not the full upstream 14: a DQ run only
-- ingests its own year window (current + lookback), so a full-range threshold would fail here
-- for a reason that is not a defect. One distinct year is the collapse signature.
INSERT INTO dq_results
SELECT 'health', 'cdc_brfss', 'T7_year_coverage',
  CASE WHEN n >= 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct years present (1 means the year partitions collapsed)'
FROM (SELECT COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_brfss', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_open_payments
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true));

-- T2: row_count
-- DQ-mode sample: cms_open_payments has dqRowLimit=25000 per fetch-unit (per payment_type x
-- program year), so DQ holds ~25k x the capped combinations (general alone ~ 7yr x 25k = 175k),
-- NOT the prod ~100M. Threshold is a cap-aware floor; do NOT raise it to a prod-scale count.
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Sampled via dqRowLimit=25000/period across program years (DQ mode); prod loads full ~100M'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('payment_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('payment_type')
  )
);

-- T6: skipped — only payment_type is NOT NULL and it is the partition column

-- T7: payment_type values (general, research, ownership)
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T7_payment_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'payment_type outside (general, research, ownership)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true)
      WHERE payment_type IS NOT NULL AND payment_type NOT IN ('general', 'research', 'ownership'));

-- T7: all three payment types present
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments', 'T7_payment_type_coverage',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Distinct payment_type values (expect general, research, ownership)'
FROM (SELECT COUNT(DISTINCT payment_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_open_payments_provider_profiles
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true));

-- T2: row_count (full file is about 1.6 million rows)
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T2_row_count',
  CASE WHEN n >= 1000000 THEN 'pass' ELSE 'fail' END,
  n, 1000000, 'Profile supplement holds about 1.6M profiles'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true))
    WHERE null_percentage = 100.0
  )
);

-- T5: all_same_value (type is the constant discriminator)
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: PK nulls
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T6_pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Null primary-key values'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true) WHERE physician_profile_id IS NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_provider_profiles', 'T8_pk_duplicates',
  CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END,
  d, 0, 'Duplicate physician_profile_id rows'
FROM (SELECT COUNT(*) - COUNT(DISTINCT physician_profile_id) AS d FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_provider_profiles', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_open_payments_profile_id_mapping
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true));

-- T2: row_count (published file has about 3,000 rows)
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Mapping file holds about 3,000 pairs'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true))
    WHERE null_percentage = 100.0
  )
);

-- T5: all_same_value (type is the constant discriminator)
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: PK nulls
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T6_pk_nulls',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Null primary-key values'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true) WHERE primary_profile_id IS NULL OR secondary_profile_id IS NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cms_open_payments_profile_id_mapping', 'T8_pk_duplicates',
  CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END,
  d, 0, 'Duplicate (primary, secondary) pairs; a secondary can legitimately map to more than one primary in the source'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (primary_profile_id, secondary_profile_id)) AS d FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_open_payments_profile_id_mapping', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: rxnorm_drugs
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true));

-- T2: row_count (~37k concepts)
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T2_row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END,
  n, 30000, 'Expected at least 30000 RxNorm drug concept records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: skipped — only type is NOT NULL and it is the partition column

-- T7: tty values (IN, BN, SCD only per schema source query)
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T7_tty_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'tty outside (IN=ingredient, BN=brand name, SCD=clinical drug)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true)
      WHERE tty IS NOT NULL AND tty NOT IN ('IN', 'BN', 'SCD'));

-- T7: all three term types present
INSERT INTO dq_results
SELECT 'health', 'rxnorm_drugs', 'T7_tty_coverage',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Distinct tty values (expect IN, BN, SCD)'
FROM (SELECT COUNT(DISTINCT tty) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rxnorm_drugs', allow_moved_paths := true)
      WHERE tty IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_pos_facilities (CMS Provider of Services File; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END, n, 10000, 'Expected >=10000 facility rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL provider_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true) WHERE provider_number IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate provider_number rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT provider_number, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true)
  GROUP BY provider_number HAVING COUNT(*) > 1
));

-- T7 regression guard: all five provider categories must be present — the non-hospital
-- categories come from a different CMS file than hospitals
INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T7_provider_categories_present',
  CASE WHEN n = 5 THEN 'pass' ELSE 'fail' END, n, 5, 'Distinct provider categories among 01, 06, 12, 19, 21'
FROM (SELECT COUNT(DISTINCT provider_category_code) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true)
  WHERE provider_category_code IN ('01', '06', '12', '19', '21'));

-- T7 regression guard: hospitals (category 01) must be present with real bed counts —
-- this is the SIII view's sole health-side input.
INSERT INTO dq_results
SELECT 'health', 'cms_pos_facilities', 'T7_hospital_beds_present',
  CASE WHEN n > 0 AND total_beds > 0 THEN 'pass' ELSE 'fail' END, total_beds, 1,
  'Hospitals (category 01) with a non-null bed_count; total beds summed'
FROM (SELECT COUNT(*) AS n, SUM(bed_count) AS total_beds
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_facilities', allow_moved_paths := true)
  WHERE provider_category_code = '01' AND bed_count IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ahrf_physician_supply (HRSA AHRF county-level file; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END, n, 3000, 'Expected >=3000 county rows (3,235 in the 2024-2025 release)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

-- T5: all_same_value (population_data_year, physician_data_year excluded: AHRF is a wide
-- file with year-suffixed column families, not a year-series table — the transformer
-- picks ONE newest-year suffix per family per load and stamps every county row with it
-- (see AhrfPhysicianSupplyTransformer + the table comment in health-schema.yaml), so
-- these two columns are legitimately constant across the whole table on every load, the
-- same point-in-time-snapshot pattern as banking.summary's nationwide-rollup exception.)
INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'population_data_year', 'physician_data_year')));

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true) WHERE county_fips IS NULL);

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true)
  GROUP BY county_fips HAVING COUNT(*) > 1
));

-- T7 regression guard: primary_care_physicians_per_100k must be populated for a real
-- majority of counties and stay within a plausible range — this is the target metric
-- the table exists for (closes the physician-density eval gap).
INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_supply', 'T7_pcp_rate_plausible',
  CASE WHEN n > 1000 AND max_rate < 1000 THEN 'pass' ELSE 'fail' END, n, 1000,
  'Counties with non-null primary_care_physicians_per_100k (n); max rate must stay < 1000/100k'
FROM (SELECT COUNT(*) AS n, MAX(primary_care_physicians_per_100k) AS max_rate
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_supply', allow_moved_paths := true)
  WHERE primary_care_physicians_per_100k IS NOT NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: hrsa_hpsa_designations (HRSA HPSA files; partition cols: type, discipline_code)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T2_row_count',
  CASE WHEN n >= 140000 THEN 'pass' ELSE 'fail' END, n, 140000,
  'Expected >=140000 rows (148,920 distinct source rows on 2026-12-07)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true))
  WHERE null_percentage = 100.0);

-- type and data_as_of_date are constant by construction: one file generation per load.
INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'data_as_of_date'));

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with a NULL primary key column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true)
  WHERE hpsa_id IS NULL OR discipline_code IS NULL OR component_type_code IS NULL
    OR geography_id IS NULL OR designation_date IS NULL);

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T7_discipline_coverage',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, n, 3,
  'Disciplines with at least 20000 rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT discipline_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true)
  GROUP BY discipline_code HAVING COUNT(*) >= 20000));

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T7_expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with an unknown status or component type, a score outside 0-26, or a malformed county_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true)
  WHERE status_code NOT IN ('D','P','W') OR component_type_code NOT IN ('SCTY','CSD','CT','UNK')
    OR hpsa_score NOT BETWEEN 0 AND 26
    OR NOT regexp_full_match(county_fips, '[0-9]{5}'));

-- Georgia has 159 counties; a designated primary care shortage area in part of a county is
-- the common case there, so a low count means county_fips or status_code was lost.
INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T7_county_count_plausible',
  CASE WHEN n BETWEEN 100 AND 159 THEN 'pass' ELSE 'fail' END, n, 100,
  'Georgia counties with any part in a primary care HPSA (status D or P)'
FROM (SELECT COUNT(DISTINCT county_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true)
  WHERE state_abbr = 'GA' AND discipline_code = 'PC' AND status_code IN ('D','P'));

INSERT INTO dq_results
SELECT 'health', 'hrsa_hpsa_designations', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Duplicate (hpsa_id, discipline_code, component_type_code, geography_id, designation_date)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hrsa_hpsa_designations', allow_moved_paths := true)
  GROUP BY hpsa_id, discipline_code, component_type_code, geography_id, designation_date
  HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: ahrf_physician_specialty (HRSA AHRF county x specialty x year; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 county x specialty x year rows (3,235 counties x ~50 specialties x 2 years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips / specialty / data_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true)
  WHERE county_fips IS NULL OR specialty IS NULL OR data_year IS NULL);

INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (county_fips, specialty, data_year) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, specialty, data_year, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true)
  GROUP BY county_fips, specialty, data_year HAVING COUNT(*) > 1
));

-- T7 regression guard (the gap this table closes, govdata-ops#1472): general OB-GYN must be
-- present for more than one data year and the newest-year national MD count must be plausible.
INSERT INTO dq_results
SELECT 'health', 'ahrf_physician_specialty', 'T7_obgyn_plausible',
  CASE WHEN yrs >= 2 AND total BETWEEN 20000 AND 60000 THEN 'pass' ELSE 'fail' END, total, 20000,
  'obgyn_gen: distinct data years (>=2) and newest-year national MD count within 20000-60000'
FROM (SELECT COUNT(DISTINCT data_year) AS yrs,
    SUM(CASE WHEN data_year = (SELECT MAX(data_year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true)) THEN md_physicians END) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ahrf_physician_specialty', allow_moved_paths := true) WHERE specialty = 'obgyn_gen');

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
-- ============================================================================
-- T1/T2 — tables previously absent from this file entirely.
-- A table with no checks emits no dq rows, which reads as healthy rather than as
-- untested; that is how four zero-row geo tables went unnoticed. Existence +
-- row_count only — deliberately minimal, to be deepened per table.
-- ============================================================
-- TABLE: medicare_advantage_determinations (new 4 Dec 2026)
-- ============================================================

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T2_row_count',
  CASE WHEN n >= 1900 THEN 'pass' ELSE 'fail' END,
  n, 1900, 'At least one full contract year (about 1,900-2,700 contract-quarter rows per year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'No NULL key columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE contract_id IS NULL OR contract_year IS NULL OR report_quarter IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'One row per contract, year and quarter'
FROM (SELECT COUNT(*) AS n FROM (SELECT contract_id, contract_year, report_quarter FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T7_no_negative_counts',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Counts are never negative'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE LEAST(COALESCE(determinations_fully_favorable, 0), COALESCE(determinations_partially_favorable, 0), COALESCE(determinations_adverse, 0), COALESCE(service_determinations_fully_favorable, 0), COALESCE(service_determinations_partially_favorable, 0), COALESCE(service_determinations_adverse, 0), COALESCE(claim_determinations_fully_favorable, 0), COALESCE(claim_determinations_partially_favorable, 0), COALESCE(claim_determinations_adverse, 0), COALESCE(determinations_total, 0), COALESCE(determinations_withdrawn, 0), COALESCE(determinations_dismissed, 0), COALESCE(determinations_timely, 0), COALESCE(reconsiderations_fully_favorable, 0), COALESCE(reconsiderations_partially_favorable, 0), COALESCE(reconsiderations_adverse, 0), COALESCE(service_reconsiderations_fully_favorable, 0), COALESCE(service_reconsiderations_partially_favorable, 0), COALESCE(service_reconsiderations_adverse, 0), COALESCE(claim_reconsiderations_fully_favorable, 0), COALESCE(claim_reconsiderations_partially_favorable, 0), COALESCE(claim_reconsiderations_adverse, 0), COALESCE(reconsiderations_total, 0), COALESCE(reconsiderations_withdrawn, 0), COALESCE(reconsiderations_dismissed, 0), COALESCE(reconsiderations_timely, 0)) < 0);

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T7_split_adds_up',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Where a service/claim split exists it sums to the all-types count'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE service_determinations_adverse + claim_determinations_adverse <> determinations_adverse OR service_reconsiderations_adverse + claim_reconsiderations_adverse <> reconsiderations_adverse);

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T7_total_matches_outcomes_2017_on',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'From 2017 the reported total equals the sum of the three outcomes'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE contract_year >= 2017 AND (determinations_total <> determinations_fully_favorable + determinations_partially_favorable + determinations_adverse OR reconsiderations_total <> reconsiderations_fully_favorable + reconsiderations_partially_favorable + reconsiderations_adverse));

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T7_service_denial_rate',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Each year from 2014 the national service denial rate is between 2 and 15 percent'
FROM (SELECT COUNT(*) AS bad FROM (SELECT contract_year, SUM(service_determinations_partially_favorable + service_determinations_adverse) * 100.0 / SUM(service_determinations_fully_favorable + service_determinations_partially_favorable + service_determinations_adverse) AS pct FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE contract_year >= 2014 GROUP BY 1) WHERE pct IS NULL OR pct NOT BETWEEN 2 AND 15);

INSERT INTO dq_results
SELECT 'health', 'medicare_advantage_determinations', 'T7_kff_2019_anchor',
  CASE WHEN n = 0 OR v BETWEEN 37000000 AND 37300000 THEN 'pass' ELSE 'fail' END,
  COALESCE(v, 0), 37172239, '2019 service determinations match the source file and KFF (about 37.2 million); vacuous if 2019 not in scope'
FROM (SELECT COUNT(*) AS n, SUM(service_determinations_fully_favorable + service_determinations_partially_favorable + service_determinations_adverse) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_advantage_determinations', allow_moved_paths := true) WHERE contract_year = 2019);

-- ============================================================
-- TABLE: fda_tobacco_retailer_inspections (new 14 Dec 2026)
-- ============================================================

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'At least one full fiscal year (FY2011 alone is about 24,000 records; later years 25,000-160,000)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'No NULL key, flag or decision-date columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE fiscal_year IS NULL OR source_row IS NULL OR underage_purchaser_involved IS NULL OR sale_to_underage_purchaser IS NULL OR decision_date IS NULL OR state IS NULL OR outcome IS NULL);

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'One row per fiscal year and source record position'
FROM (SELECT COUNT(*) AS n FROM (SELECT fiscal_year, source_row FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_year_matches_fiscal_year',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'The year partition equals fiscal_year'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE year <> fiscal_year);

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_decision_date_in_fiscal_year',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'decision_date lies in October (fiscal_year-1) through September (fiscal_year)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE decision_date < MAKE_DATE(fiscal_year - 1, 10, 1) OR decision_date > MAKE_DATE(fiscal_year, 9, 30));

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_sale_implies_underage_purchaser',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'A sale to an underage purchaser only occurs on a check that used one'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE sale_to_underage_purchaser AND NOT underage_purchaser_involved);

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_known_states',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'state is a two-letter code'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE state NOT SIMILAR TO '[A-Z][A-Z]');

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_national_sale_rate',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Each fiscal year with at least 5,000 checks has a national sale-to-minor rate between 3 and 25 percent'
FROM (SELECT COUNT(*) AS bad FROM (SELECT fiscal_year, COUNT(*) AS checks, SUM(CASE WHEN sale_to_underage_purchaser THEN 1 ELSE 0 END) * 100.0 / COUNT(*) AS pct FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE underage_purchaser_involved GROUP BY 1) WHERE checks >= 5000 AND pct NOT BETWEEN 3 AND 25);

INSERT INTO dq_results
SELECT 'health', 'fda_tobacco_retailer_inspections', 'T7_bridge_michigan_fy2026_anchor',
  CASE WHEN n = 0 OR (checks BETWEEN 2900 AND 3100 AND sales BETWEEN 830 AND 880) THEN 'pass' ELSE 'fail' END,
  COALESCE(sales, 0), 857, 'FY2026 Michigan: 857 sales in 2,974 undercover checks (Bridge Michigan, 7 Dec 2026); vacuous if FY2026 not in scope; tolerance for FDA rewriting the file'
FROM (SELECT COUNT(*) AS n, SUM(CASE WHEN underage_purchaser_involved THEN 1 ELSE 0 END) AS checks, SUM(CASE WHEN sale_to_underage_purchaser THEN 1 ELSE 0 END) AS sales FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/fda_tobacco_retailer_inspections', allow_moved_paths := true) WHERE fiscal_year = 2026 AND state = 'MI');

-- ============================================================================

INSERT INTO dq_results
WITH counts AS (
  SELECT 'who_gho_indicators' AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/who_gho_indicators', allow_moved_paths := true) LIMIT 1)) AS n
)
SELECT 'health', tbl, 'existence',
       CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
       n, 1,
       CASE WHEN n > 0 THEN 'readable' ELSE 'NO ROWS — table unreadable or never written' END
FROM counts;

-- who_health_snapshot selects the both-sexes rows by code, so an unknown code empties its columns.
INSERT INTO dq_results
WITH c AS (
  SELECT COUNT(*) FILTER (WHERE sex = 'SEX_BTSX') AS both_sexes,
         COUNT(*) FILTER (WHERE sex NOT IN ('SEX_BTSX', 'SEX_MLE', 'SEX_FMLE')) AS unknown
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/who_gho_indicators', allow_moved_paths := true)
)
SELECT 'health', 'who_gho_indicators', 'sex_codes',
       CASE WHEN both_sexes > 0 AND unknown = 0 THEN 'pass' ELSE 'fail' END,
       unknown, 0,
       'SEX_BTSX rows=' || both_sexes || ', rows with an unknown sex code=' || unknown
FROM c;


-- ─────────────────────────────────────────────────────────────
-- TABLE: va_medical_facilities (new 13 Sep 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true));

-- T2: row_count (~1,696 features per prior live check)
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 VA medical facility records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols — street_address, homeless_poc, homeless_poc_email are excluded here
-- because the source publishes them for only a fraction of rows (street_address is
-- populated almost exclusively for Vet Center/Mobile Vet Center rows, NULL for most
-- VAMC/CBOC/HCC rows; only a subset of facilities have a Homeless Program POC).
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'street_address', 'homeless_poc', 'homeless_poc_email')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (station_number NOT NULL)
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL station_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true) WHERE station_number IS NULL);

-- T7: state coverage (VA operates facilities in every state and several territories;
-- 50 is a safe floor)
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with VA medical facilities'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true) WHERE state IS NOT NULL);

-- T8: geocoding present (every row must have a real lat/lon — the reason this table exists
-- is to enable distance computation; a null lat/lon renders the row useless for that)
INSERT INTO dq_results
SELECT 'health', 'va_medical_facilities', 'T8_geocoding_present',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with NULL latitude or longitude'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_medical_facilities', allow_moved_paths := true)
  WHERE latitude IS NULL OR longitude IS NULL
);


-- ─────────────────────────────────────────────────────────────
-- TABLE: va_access_to_care_wait_times (new 14 Sep 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true));

-- T2: row_count (52 states x 20 specialties; a few hundred PWT-enrolled facilities nationally)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 facility x specialty wait-time rows nationally'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols — avg_wait_time_days excluded: confirmed live 14 Sep 2026 that the source
-- no longer publishes this metric for any row (see table comment); not a defect.
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'state', 'avg_wait_time_days')
  )
);

-- T5: all_same_value — avg_wait_time_days excluded for the same reason as T4 above.
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'avg_wait_time_days')
  )
);

-- T6: pk_nulls (facility_id, appt_type_name together form the PK)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL facility_id or appt_type_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true) WHERE facility_id IS NULL OR appt_type_name IS NULL);

-- T7: state coverage (same floor as va_medical_facilities)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with VA access-to-care wait-time records'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true) WHERE state IS NOT NULL);

-- T8: pk_duplication guard (facility_id, appt_type_name) must be unique
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (facility_id, appt_type_name) pairs'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT facility_id, appt_type_name
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times', allow_moved_paths := true)
    GROUP BY facility_id, appt_type_name
    HAVING COUNT(*) > 1
  )
);


-- ─────────────────────────────────────────────────────────────
-- TABLE: va_access_to_care_wait_times_history (dated daily partitions)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true));

-- T2: every snapshot_date holds a full national load
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Smallest facility x specialty row count of any snapshot_date'
FROM (SELECT COALESCE(MIN(c), 0) AS n FROM (SELECT snapshot_date, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true) GROUP BY snapshot_date));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true) LIMIT 3;

-- T4: fully-null columns (avg_wait_time_days is unpublished by the source; snapshot_date is
-- legitimately constant until a second day has loaded)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'state', 'avg_wait_time_days')
  )
);

-- T5: single-value columns (avg_wait_time_days is unpublished by the source; snapshot_date is
-- legitimately constant until a second day has loaded)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'snapshot_date', 'avg_wait_time_days')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL snapshot_date, facility_id or appt_type_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true) WHERE snapshot_date IS NULL OR facility_id IS NULL OR appt_type_name IS NULL);

-- T7: state coverage
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Smallest distinct-state count of any snapshot_date'
FROM (SELECT COALESCE(MIN(c), 0) AS n FROM (SELECT snapshot_date, COUNT(DISTINCT state) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true) GROUP BY snapshot_date));

-- T8: pk_duplication guard (snapshot_date, facility_id, appt_type_name)
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (snapshot_date, facility_id, appt_type_name) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT snapshot_date, facility_id, appt_type_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true) GROUP BY snapshot_date, facility_id, appt_type_name HAVING COUNT(*) > 1));

-- T9: wait values present and plausible
INSERT INTO dq_results
SELECT 'health', 'va_access_to_care_wait_times_history', 'T9_wait_values',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Out-of-range (below 0 or above 1000 days) wait values; also fails when no row has a wait time'
FROM (SELECT COUNT(new_patient_wait_days) AS n, COUNT(*) FILTER (WHERE new_patient_wait_days NOT BETWEEN 0 AND 1000 OR established_patient_wait_days NOT BETWEEN 0 AND 1000) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_access_to_care_wait_times_history', allow_moved_paths := true));


-- ─────────────────────────────────────────────────────────────
-- TABLE: ssa_oasdi_county (new 13 Sep 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true));

-- T2: row_count (a single state/year DQ slice: ~1 total row + N counties)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'At least one row present for the DQ-scoped state/year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols — county_fips excluded (NULL by design on each state's total row)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'county_fips')
  )
);

-- T6: pk_nulls (state_abbr, county_name, data_year required)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_abbr, county_name, or data_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
      WHERE state_abbr IS NULL OR county_name IS NULL OR data_year IS NULL);

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (state_abbr, county_fips, data_year) rows (county_fips NULL only for the one total row per state/year)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_abbr, county_fips, data_year, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
  GROUP BY state_abbr, county_fips, data_year HAVING COUNT(*) > 1
));

-- T7: disabled_workers_count present and plausible (the SSDI figure this table exists for)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T7_disabled_workers_present',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with NULL disabled_workers_count'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
      WHERE disabled_workers_count IS NULL);

-- T7: total_count roughly equals the sum of its 7 named components (within rounding)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T7_total_count_reconciles',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows where total_count differs from the sum of its beneficiary-type components by >1% and more than 25 (SSA rounds county figures to 5)'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT total_count,
      (COALESCE(retired_workers_count,0) + COALESCE(spouses_retirement_count,0)
       + COALESCE(children_retirement_count,0) + COALESCE(widowers_parents_count,0)
       + COALESCE(children_survivors_count,0) + COALESCE(disabled_workers_count,0)
       + COALESCE(spouses_disability_count,0) + COALESCE(children_disability_count,0)) AS component_sum
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
    WHERE total_count IS NOT NULL AND total_count > 0
  ) x
  WHERE ABS(x.total_count - x.component_sum) / x.total_count > 0.01
    AND ABS(x.total_count - x.component_sum) > 25
);

-- T7: every year carries one state-total row for each of the 50 states plus DC
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T7_state_total_coverage',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Years without exactly 51 state-total rows over 51 distinct states'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT data_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
  GROUP BY data_year
  HAVING COUNT(*) FILTER (WHERE county_fips IS NULL) <> 51
      OR COUNT(DISTINCT state_abbr) FILTER (WHERE county_fips IS NULL) <> 51
));

-- T7: county rows exist for every state total, and add up to it (SSA rounds county counts)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T7_county_sum_matches_state_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'State-years with no county rows, or county total_count sum off the state total by >1%'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT state_abbr, data_year,
    SUM(total_count) FILTER (WHERE county_fips IS NULL) AS state_total,
    SUM(total_count) FILTER (WHERE county_fips IS NOT NULL) AS county_sum
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
  GROUP BY state_abbr, data_year
) x
WHERE state_total IS NULL OR county_sum IS NULL
   OR ABS(county_sum - state_total) / state_total > 0.01);

-- T7: county_fips is a real county code (a total row carries NULL, never a state code)
INSERT INTO dq_results
SELECT 'health', 'ssa_oasdi_county', 'T7_county_fips_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'county_fips not a 5-digit state+county code, or county_name starting "Total" on a county row'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/ssa_oasdi_county', allow_moved_paths := true)
      WHERE county_fips IS NOT NULL
        AND (NOT regexp_full_match(county_fips, '(0[1-9]|[1-5][0-9])[0-9]{3}')
             OR county_fips LIKE '%000' OR county_name LIKE 'Total%'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: medicare_geographic_variation (new 13 Sep 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true));

-- T2: row_count (~37,000 rows across 2014-2024, National+State+County x 3 age levels)
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T2_row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END,
  n, 30000, 'Expected at least 30000 rows across the full 2014-2024 file'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols — geo_fips excluded (NULL by design for National rows and the 'ZZ' bucket)
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'geo_fips')
  )
);

-- T6: pk_nulls (data_year, geo_level, age_level required)
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL data_year, geo_level, or age_level rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true)
      WHERE data_year IS NULL OR geo_level IS NULL OR age_level IS NULL);

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (data_year, geo_level, geo_desc, age_level) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT data_year, geo_level, geo_desc, age_level, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true)
  GROUP BY data_year, geo_level, geo_desc, age_level HAVING COUNT(*) > 1
));

-- T7: geo_level values are exactly the 3 expected
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T7_geo_level_values',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Distinct geo_level values (expect National, State, County)'
FROM (SELECT COUNT(DISTINCT geo_level) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true));

-- T7: total_medicare_payment_per_capita in a plausible range where present (not suppressed)
INSERT INTO dq_results
SELECT 'health', 'medicare_geographic_variation', 'T7_per_capita_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with total_medicare_payment_per_capita outside a plausible [500, 50000] USD range'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicare_geographic_variation', allow_moved_paths := true)
      WHERE total_medicare_payment_per_capita IS NOT NULL
        AND (total_medicare_payment_per_capita < 500 OR total_medicare_payment_per_capita > 50000));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cms_pos_termination_history (static snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T2_row_count',
  CASE WHEN n >= 40000 THEN 'pass' ELSE 'fail' END, n, 40000, 'Expected >=40000 termination-history rows (44,707 at onboard, same POS facility universe as cms_pos_facilities)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL provider_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true) WHERE provider_number IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate provider_number rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT provider_number, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true)
  GROUP BY provider_number HAVING COUNT(*) > 1
));

-- T7 regression guard: all five provider categories must be present — the non-hospital
-- categories come from a different CMS file than hospitals
INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T7_provider_categories_present',
  CASE WHEN n = 5 THEN 'pass' ELSE 'fail' END, n, 5, 'Distinct provider categories among 01, 06, 12, 19, 21'
FROM (SELECT COUNT(DISTINCT provider_category_code) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true)
  WHERE provider_category_code IN ('01', '06', '12', '19', '21'));

-- T7: is_terminated must be derived exactly from termination_date presence (the table
-- comment's contract), and terminated rows must carry a plausibly-dated event
INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T7_is_terminated_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows where is_terminated disagrees with termination_date presence'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true)
      WHERE is_terminated <> (termination_date IS NOT NULL));

-- T7: termination dates must be plausible — not a broken-date sentinel (pre-1900) and not
-- future. CMS's own POS data contains one genuine legacy value (Shriners Hospitals,
-- CCN 19038E, terminated 1963-05-07 pre-Medicare), so the bound is widened to 1900
-- rather than Medicare's 1965 start.
INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T7_termination_date_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Terminated rows with a sentinel (pre-1900) or future termination_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true)
      WHERE termination_date IS NOT NULL
        AND (termination_date < DATE '1900-01-01' OR termination_date > CURRENT_DATE));

-- T7 regression guard: a real, well-known closure must be present and correctly coded —
-- Hahnemann University Hospital (CCN 390290) closed 2019-09-06, code 01
INSERT INTO dq_results
SELECT 'health', 'cms_pos_termination_history', 'T7_known_closure_present',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Hahnemann University Hospital 390290 terminated 2019-09-06 code 01'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cms_pos_termination_history', allow_moved_paths := true)
      WHERE provider_number = '390290'
        AND is_terminated AND termination_code = '01' AND termination_date = DATE '2019-09-06');

-- ─────────────────────────────────────────────────────────────
-- TABLE: hospital_cost_report_financials (CMS HCRIS, snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END, n, 5000, 'Expected >=5000 hospital cost reports (6,103 FY2023 at onboard ~ one per US hospital)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

-- T5: fiscal_year is excluded — CMS replaces this dataset in place with the newest
-- final-settled fiscal year (FY2023 at onboard), so fiscal_year is legitimately constant
-- across the whole table on every load (see the table comment in health-schema.yaml).
INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'fiscal_year')));

INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL provider_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true) WHERE provider_number IS NULL);

-- T6 dupes: the natural key is (provider_number, fiscal_year, report_record_number) —
-- (provider_number, fiscal_year) alone is NOT unique at source: a change-of-ownership
-- or rename splits a hospital's fiscal year into two non-overlapping report periods
-- (9 such CCN-pairs in FY2023, e.g. EVEREST REHABILITATION → ROGERS REHABILITATION 2023,
-- Jan-Feb and Mar-Dec), each with a distinct report_record_number.
INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (provider_number, fiscal_year, report_record_number) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT provider_number, fiscal_year, report_record_number, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true)
  GROUP BY provider_number, fiscal_year, report_record_number HAVING COUNT(*) > 1
));

-- T7: fiscal_year in a sane window (Medicare cost reports cannot pre-date 2010-ish and
-- cannot post-date next year); revenue of a real hospital is non-negative
INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T7_fiscal_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with fiscal_year outside [2010, current year + 2]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true)
      WHERE fiscal_year IS NOT NULL
        AND (fiscal_year < 2010 OR fiscal_year > YEAR(CURRENT_DATE) + 2));

-- T7 regression guard: a major academic medical center's headline numbers must be present —
-- Mayo Clinic Hospital Rochester (CCN 240010) reported ~$3.70B net patient revenue, ~$1.24B
-- net income for FY2023 (verified live at onboard)
INSERT INTO dq_results
SELECT 'health', 'hospital_cost_report_financials', 'T7_mayo_headline',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Mayo Clinic Hospital Rochester 240010 present with FY2023 revenue in billions'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_cost_report_financials', allow_moved_paths := true)
      WHERE provider_number = '240010' AND fiscal_year = 2023
        AND net_patient_revenue BETWEEN 3.0e9 AND 5.0e9
        AND net_income BETWEEN 0.5e9 AND 2.0e9);

-- ─────────────────────────────────────────────────────────────
-- TABLE: chr_premature_death_trends (CHR trends, snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T2_row_count',
  CASE WHEN n >= 70000 THEN 'pass' ELSE 'fail' END, n, 70000, 'Expected >=70000 premature-death trend rows (76,378 at onboard: nation/state/county * 46 yearspans)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

-- T5: trend_break_flag and differ_flag are excluded — CHR codes both flags as exactly
-- '1' or NULL (verified against the DQ build 2026-09-14), so each is legitimately
-- single-valued, the same "expectedly single value" exception census applies to
-- pep_population.density.
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'trend_break_flag', 'differ_flag')));

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL fips_code or yearspan rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true)
      WHERE fips_code IS NULL OR yearspan IS NULL);

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (fips_code, yearspan) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT fips_code, yearspan, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true)
  GROUP BY fips_code, yearspan HAVING COUNT(*) > 1
));

-- T7: geo_level is exactly the 3-grain vocabulary, and rate is a positive YPLL rate
INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T7_geo_level_values',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END, n, 3, 'Distinct geo_level values (expect nation, state, county)'
FROM (SELECT COUNT(DISTINCT geo_level) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T7_period_end_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with period_end_year outside [1997, current year] (CHR trends starts 1997-1999)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true)
      WHERE period_end_year IS NOT NULL
        AND (period_end_year < 1997 OR period_end_year > YEAR(CURRENT_DATE)));

INSERT INTO dq_results
SELECT 'health', 'chr_premature_death_trends', 'T7_rate_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'County rows with premature_death_rate outside a plausible (0, 100000] YPLL-per-100k range'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_premature_death_trends', allow_moved_paths := true)
      WHERE geo_level = 'county' AND premature_death_rate IS NOT NULL
        AND (premature_death_rate <= 0 OR premature_death_rate > 100000));

-- ─────────────────────────────────────────────────────────────
-- TABLE: chr_medicare_preventive_care_trends (CHR trends, Medicare FFS measures, snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 rows (35,037 per measure x 3 measures at onboard)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true) LIMIT 3;

-- T4: numerator, denominator, ci_low and ci_high are empty for these measures in CHR's 2025 file,
-- so they are excluded; trend_break_flag and differ_flag are sparse.
INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'numerator', 'denominator', 'ci_low', 'ci_high', 'trend_break_flag', 'differ_flag')));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'numerator', 'denominator', 'ci_low', 'ci_high', 'trend_break_flag', 'differ_flag')));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL fips_code, measure_id or yearspan rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
      WHERE fips_code IS NULL OR measure_id IS NULL OR yearspan IS NULL);

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (fips_code, measure_id, yearspan) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT fips_code, measure_id, yearspan, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
  GROUP BY fips_code, measure_id, yearspan HAVING COUNT(*) > 1
));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T7_measure_values',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, n, 3, 'Distinct measure_id values (expect 5, 50, 155)'
FROM (SELECT COUNT(DISTINCT measure_id) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
      WHERE measure_id IN (5, 50, 155));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T7_geo_level_values',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END, n, 3, 'Distinct geo_level values (expect nation, state, county)'
FROM (SELECT COUNT(DISTINCT geo_level) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T7_period_end_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with period_end_year outside [2012, current year]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
      WHERE period_end_year IS NOT NULL
        AND (period_end_year < 2012 OR period_end_year > YEAR(CURRENT_DATE)));

INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T7_value_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'Rows with value outside [0,1] for the two screening measures or outside [0, 50000] per 100k for preventable stays (CHR publishes 0 and values up to 40000 verbatim for very small counties)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
      WHERE value IS NOT NULL
        AND ((value_unit = 'proportion' AND (value < 0 OR value > 1))
          OR (value_unit = 'per_100000_enrollees' AND (value < 0 OR value > 50000))));

-- Known value: Story County IA 2022 flu vaccinations 0.69 (CHR 2025 trends file)
INSERT INTO dq_results
SELECT 'health', 'chr_medicare_preventive_care_trends', 'T7_known_value',
  CASE WHEN n = 1 THEN 'pass' ELSE 'warn' END, n, 1, 'Story County IA (19169) 2022 flu vaccinations = 0.69'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/chr_medicare_preventive_care_trends', allow_moved_paths := true)
      WHERE fips_code = '19169' AND measure_id = 155 AND period_end_year = 2022 AND ABS(value - 0.69) < 0.0001);

-- ─────────────────────────────────────────────────────────────
-- TABLE: oecd_health_expenditure (OECD SHA, snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END, n, 50000, 'Expected >=50000 rows (72,886 at onboard: ~60 areas x financing schemes x units x years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

-- T5: obs_status is excluded: OECD flags only a minority of observations, so it can be sparse.
INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'obs_status')));

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) WHERE ref_area IS NULL OR year IS NULL OR financing_scheme IS NULL OR unit_measure IS NULL OR price_base IS NULL);

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (ref_area, year, financing_scheme, unit_measure, price_base) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) GROUP BY ref_area, year, financing_scheme, unit_measure, price_base HAVING COUNT(*) > 1));

-- T7: U.S. 2022 total current health expenditure is about 16.7 percent of GDP (OECD Health at a Glance 2023/24)
INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T7_usa_2022_pct_gdp',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'USA 2022 total expenditure percent of GDP between 16 and 17.5'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) WHERE ref_area = 'USA' AND year = 2022 AND financing_scheme = '_T' AND unit_measure = 'PT_B1GQ' AND value BETWEEN 16.0 AND 17.5);

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T7_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with year outside [1970, current year]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) WHERE year < 1970 OR year > YEAR(CURRENT_DATE));

INSERT INTO dq_results
SELECT 'health', 'oecd_health_expenditure', 'T7_pct_gdp_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'PT_B1GQ rows outside [0, 40] percent of GDP (zero is a real value: a scheme with no spending)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/oecd_health_expenditure', allow_moved_paths := true) WHERE unit_measure = 'PT_B1GQ' AND value IS NOT NULL AND (value < 0 OR value > 40));

-- ─────────────────────────────────────────────────────────────
-- TABLE: aca_qhp_county_premiums (new 7 Nov 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true));

-- T2: row_count — one plan year covers ~1,500 HealthCare.gov-state county/rating-area rows
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'At least 1000 county rows for the DQ-scoped plan year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL plan_year, state_abbr, county_fips or rating_area rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true)
      WHERE plan_year IS NULL OR state_abbr IS NULL OR county_fips IS NULL OR rating_area IS NULL);

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (plan_year, state_abbr, county_fips, rating_area) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT plan_year, state_abbr, county_fips, rating_area, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true)
  GROUP BY plan_year, state_abbr, county_fips, rating_area HAVING COUNT(*) > 1
));

-- T7: benchmark premium is a plausible monthly dollar figure for a 21-year-old
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T7_benchmark_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'benchmark_silver_premium_age21 outside $100-$2500 per month'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true)
      WHERE benchmark_silver_premium_age21 IS NOT NULL
        AND (benchmark_silver_premium_age21 < 100 OR benchmark_silver_premium_age21 > 2500));

-- T7: benchmark is never below the lowest Silver premium, and a benchmark exists
-- exactly when the county has two or more Silver plans with a premium
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T7_benchmark_consistent',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows where benchmark < lowest silver, or benchmark NULL with >=2 silver plans and a lowest silver'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true)
      WHERE benchmark_silver_premium_age21 < lowest_silver_premium_age21
         OR (benchmark_silver_premium_age21 IS NULL AND silver_plan_count >= 2
             AND lowest_silver_premium_age21 IS NOT NULL));

-- T7: counts are coherent (issuers cannot outnumber plans; silver is a subset of all plans)
INSERT INTO dq_results
SELECT 'health', 'aca_qhp_county_premiums', 'T7_counts_coherent',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows where issuer_count > plan_count, silver_plan_count > plan_count, or silver_issuer_count > issuer_count'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_qhp_county_premiums', allow_moved_paths := true)
      WHERE issuer_count > plan_count OR silver_plan_count > plan_count
         OR silver_issuer_count > issuer_count OR plan_count < 1);

-- ─────────────────────────────────────────────────────────────
-- TABLE: aca_rate_review_products (new 7 Nov 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true));

-- T2: row_count — one plan year has ~1,100 individual-market products (PY2027: 1,146)
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T2_row_count',
  CASE WHEN n >= 800 THEN 'pass' ELSE 'fail' END,
  n, 800, 'At least 800 product rows for the DQ-scoped plan year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL plan_year, state_abbr, submission_id or product_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true)
      WHERE plan_year IS NULL OR state_abbr IS NULL OR submission_id IS NULL OR product_id IS NULL);

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (plan_year, submission_id, product_id) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT plan_year, submission_id, product_id, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true)
  GROUP BY plan_year, submission_id, product_id HAVING COUNT(*) > 1
));

-- T7: filed changes are plausible percents (PY2027 spans -6.2 to +93.4; a fraction read as a
-- percent would put every row inside +/-2)
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T7_rate_change_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'rate_change_product_pct outside -60..300 percent'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true)
      WHERE rate_change_product_pct IS NOT NULL
        AND (rate_change_product_pct < -60 OR rate_change_product_pct > 300));

-- T7: unit guard — the enrollment-weighted mean change is several percent, not a fraction
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T7_rate_change_scale',
  CASE WHEN m BETWEEN 2 AND 40 THEN 'pass' ELSE 'fail' END,
  m, 2, 'Enrollment-weighted mean rate_change_product_pct should be 2..40 percent'
FROM (SELECT SUM(enrollment * rate_change_product_pct) / NULLIF(SUM(enrollment), 0) AS m
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true) WHERE rate_change_product_pct IS NOT NULL);

-- T7: only the CMS determinations seen in the file (or NULL), and a 2-letter state
INSERT INTO dq_results
SELECT 'health', 'aca_rate_review_products', 'T7_domain_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'determination not in (Not Unreasonable, Not Unreasonable (Modified), Unreasonable) or state_abbr not 2 letters or negative enrollment/plan_count < 1'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_rate_review_products', allow_moved_paths := true)
      WHERE (determination IS NOT NULL AND determination NOT IN ('Not Unreasonable', 'Not Unreasonable (Modified)', 'Unreasonable'))
         OR LENGTH(state_abbr) <> 2 OR enrollment < 0 OR plan_count < 1);

-- ─────────────────────────────────────────────────────────────
-- TABLE: aca_oep_county_plan_selections (new 7 Nov 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true));

-- T2: row_count — one plan year covers ~2,000 HealthCare.gov-state counties
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T2_row_count',
  CASE WHEN n >= 1500 THEN 'pass' ELSE 'fail' END,
  n, 1500, 'At least 1500 county rows for the DQ-scoped plan year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL plan_year, state_abbr or county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true) WHERE plan_year IS NULL OR state_abbr IS NULL OR county_fips IS NULL);

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (plan_year, state_abbr, county_fips) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT plan_year, state_abbr, county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true) GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- T7: parts cannot exceed the whole (new + returning = selections; metal bands never above selections)
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T7_parts_vs_total',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows where new+returning != selections, or any metal band or the APTC count exceeds selections'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true)
      WHERE (plan_selections IS NOT NULL AND new_consumers IS NOT NULL AND returning_consumers IS NOT NULL
             AND new_consumers + returning_consumers <> plan_selections)
         OR metal_bronze > plan_selections OR metal_silver > plan_selections
         OR metal_gold > plan_selections OR aptc_consumers > plan_selections);

-- T7: average premium is a plausible monthly dollar figure
INSERT INTO dq_results
SELECT 'health', 'aca_oep_county_plan_selections', 'T7_premium_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'avg_premium outside $100-$2500 per month'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_oep_county_plan_selections', allow_moved_paths := true) WHERE avg_premium IS NOT NULL AND (avg_premium < 100 OR avg_premium > 2500));

-- TABLE: aca_effectuated_enrollment_monthly / _annual (new 7 Nov 2026)

INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T2_row_count', CASE WHEN n >= 6000 THEN 'pass' ELSE 'fail' END, n, 6000, 'CMS dataset had 6000+ rows at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true) LIMIT 3;

-- T6: PK nulls
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null geo_level/platform/benefit_year/enrollment'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true) WHERE geo_level IS NULL OR platform IS NULL OR benefit_year IS NULL OR effectuated_enrollment IS NULL);

-- T8: PK duplicates
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (state, platform, year, month) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT COALESCE(state_abbr,'US'), platform, benefit_year, month_num FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- T7: All = HealthCare.gov + SBE for the national total
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T7_platform_sum', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'National rows where All differs from HealthCare.gov + SBE by more than 1%'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT benefit_year, month_num,
         MAX(CASE WHEN platform='All' THEN effectuated_enrollment END) a,
         SUM(CASE WHEN platform<>'All' THEN effectuated_enrollment END) b
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true) WHERE geo_level='National' GROUP BY ALL) WHERE ABS(a-b) > 0.01*a);

INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T2_row_count', CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END, n, 500, 'CMS dataset had 500+ rows at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true) LIMIT 3;

-- T6: PK nulls
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null geo_level/platform/benefit_year/enrollment'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true) WHERE geo_level IS NULL OR platform IS NULL OR benefit_year IS NULL OR effectuated_enrollment IS NULL);

-- T8: PK duplicates
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (state, platform, year) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT COALESCE(state_abbr,'US'), platform, benefit_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- T7: All = HealthCare.gov + SBE for the national total
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T7_platform_sum', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'National rows where All differs from HealthCare.gov + SBE by more than 1%'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT benefit_year,
         MAX(CASE WHEN platform='All' THEN effectuated_enrollment END) a,
         SUM(CASE WHEN platform<>'All' THEN effectuated_enrollment END) b
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true) WHERE geo_level='National' GROUP BY ALL) WHERE ABS(a-b) > 0.01*a);

-- T7: independent headline check — Feb 2026 national effectuated enrollment ~19.2M (CMS early-2026 snapshot)
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_monthly', 'T7_feb2026_headline', CASE WHEN n BETWEEN 19000000 AND 19400000 THEN 'pass' ELSE 'fail' END, n, 19200000, 'National All Feb 2026 effectuated enrollment'
FROM (SELECT COALESCE(MAX(effectuated_enrollment),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_monthly', allow_moved_paths := true) WHERE geo_level='National' AND platform='All' AND benefit_year=2026 AND month_num=2);

-- T7: APTC share is a fraction
INSERT INTO dq_results
SELECT 'health', 'aca_effectuated_enrollment_annual', 'T7_pct_range', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'pct_aptc/pct_csr outside 0-1'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/aca_effectuated_enrollment_annual', allow_moved_paths := true) WHERE pct_aptc NOT BETWEEN 0 AND 1 OR pct_csr NOT BETWEEN 0 AND 1);

-- ============================================================================
-- TABLE: medicaid_chip_enrollment_monthly (new 9 Nov 2026) — issue #1135
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T2_row_count', CASE WHEN n >= 11000 THEN 'pass' ELSE 'fail' END, n, 11000, 'PI file had 11220 rows at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null state/period/status'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true) WHERE state_abbr IS NULL OR reporting_period IS NULL OR report_status IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (state, period, status) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT state_abbr, reporting_period, report_status FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T7_states', CASE WHEN n BETWEEN 51 AND 52 THEN 'pass' ELSE 'fail' END, n, 51, '50 states + DC'
FROM (SELECT COUNT(DISTINCT state_abbr) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T7_wa_apr2026', CASE WHEN n BETWEEN 1700000 AND 1900000 THEN 'pass' ELSE 'fail' END, n, 1790000, 'WA total Medicaid+CHIP enrollment Apr 2026 (published 1,788,884 P / 1,794,120 U)'
FROM (SELECT COALESCE(MAX(total_medicaid_chip_enrollment),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true) WHERE state_abbr='WA' AND reporting_period='202604');

INSERT INTO dq_results
SELECT 'health', 'medicaid_chip_enrollment_monthly', 'T7_parts_sum', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows where Medicaid + CHIP differs from combined total by more than 2%'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_chip_enrollment_monthly', allow_moved_paths := true) WHERE total_medicaid_enrollment IS NOT NULL AND total_chip_enrollment IS NOT NULL AND total_medicaid_chip_enrollment > 0 AND ABS(total_medicaid_enrollment + total_chip_enrollment - total_medicaid_chip_enrollment) > 0.02 * total_medicaid_chip_enrollment);

-- ============================================================================
-- TABLE: medicaid_expenditures_by_state_quarter (new 9 Nov 2026) — issue #1137
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T2_row_count', CASE WHEN n >= 2600 THEN 'pass' ELSE 'fail' END, n, 2600, 'Source had 2622 rows (57 jurisdictions x 46 quarters) at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null state/quarter/fiscal_year'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE state_abbr IS NULL OR quarter_end_date IS NULL OR fiscal_year IS NULL OR fiscal_quarter IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (state, quarter) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT state_abbr, quarter_end_date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_jurisdictions', CASE WHEN n = 57 THEN 'pass' ELSE 'fail' END, n, 57, '50 states + DC + 5 territories + National Totals'
FROM (SELECT COUNT(DISTINCT state_abbr) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_unmapped_state', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows whose CMS state name has no state_abbr mapping'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE state_abbr IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_totals_numeric', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows where total_computable or total_federal_share failed to parse (comma/space format)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE total_computable IS NULL OR total_federal_share IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_federal_le_total', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows with non-negative total where federal share exceeds total by over 0.1 percent (negative adjustment quarters, e.g. CA 2017-06-30, and Guam 2019-03-31 off by $398 are source values)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE total_computable >= 0 AND total_federal_share > total_computable * 1.001);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_wa_fy2024', CASE WHEN n BETWEEN 21500000000 AND 22400000000 THEN 'pass' ELSE 'fail' END, n, 21954309742, 'WA FY2024 total computable (Dec23-Sep24 quarters) summed 21,954,309,742 at build time'
FROM (SELECT COALESCE(SUM(total_computable),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE state_abbr='WA' AND fiscal_year=2024);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_wa_fy2024_federal', CASE WHEN n BETWEEN 13500000000 AND 14400000000 THEN 'pass' ELSE 'fail' END, n, 13937763409, 'WA FY2024 federal share summed 13,937,763,409 at build time'
FROM (SELECT COALESCE(SUM(total_federal_share),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE state_abbr='WA' AND fiscal_year=2024);

INSERT INTO dq_results
SELECT 'health', 'medicaid_expenditures_by_state_quarter', 'T7_fiscal_year_quarters', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'quarter_end_date months inconsistent with fiscal_quarter (Dec=1, Mar=2, Jun=3, Sep=4)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_expenditures_by_state_quarter', allow_moved_paths := true) WHERE fiscal_quarter <> CASE MONTH(quarter_end_date) WHEN 12 THEN 1 WHEN 3 THEN 2 WHEN 6 THEN 3 WHEN 9 THEN 4 END OR fiscal_quarter IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: va_claims_workload (new 14 Nov 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true));

-- T2: row_count (one fiscal year = ~52 weeks x ~25 lines)
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 weekly line rows for one fiscal year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true) ORDER BY week_ending DESC LIMIT 3;

-- T4: all_null_cols — ep_code is NULL by design on total rows, not fully null overall
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value — line_type excluded: it has two values ('total','ep'); SUMMARIZE's approx_unique reports 1 for it
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'line_type')
  )
);

-- T6: pk_nulls (week_ending, line_type, line_description)
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL week_ending, line_type, or line_description rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true) WHERE week_ending IS NULL OR line_type IS NULL OR line_description IS NULL);

-- T7: headline week 2026-09-26 — read from the live workbook at build time (670,845 pending, 74,448 over 125 days)
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T7_headline_pending_2026_09_26',
  CASE WHEN n = 670845 THEN 'pass' ELSE 'fail' END,
  n, 670845, 'Rating Bundle total pending for the week ending 2026-09-26'
FROM (SELECT COALESCE(SUM(pending_claims), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true) WHERE week_ending = DATE '2026-09-26' AND line_type = 'total' AND line_description LIKE 'Compensation and Pension Rating Bundle%');

INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T7_headline_backlog_2026_09_26',
  CASE WHEN n = 74448 THEN 'pass' ELSE 'fail' END,
  n, 74448, 'Rating Bundle total pending over 125 days for the week ending 2026-09-26'
FROM (SELECT COALESCE(SUM(pending_over_125_days), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true) WHERE week_ending = DATE '2026-09-26' AND line_type = 'total' AND line_description LIKE 'Compensation and Pension Rating Bundle%');

-- T7: over-125 never exceeds pending
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T7_backlog_le_pending',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows where pending_over_125_days > pending_claims'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true) WHERE pending_over_125_days > pending_claims);

-- T8: pk_duplication guard (week_ending, line_type, line_description)
INSERT INTO dq_results
SELECT 'health', 'va_claims_workload', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (week_ending, line_type, line_description) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT week_ending, line_type, line_description
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/va_claims_workload', allow_moved_paths := true)
    GROUP BY week_ending, line_type, line_description
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nhe_national (CMS NHE historical tables; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END, n, 10000, 'Expected >=10000 rows (20 categories x payer paths x 65 years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true) ORDER BY year DESC LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary-key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true) WHERE year IS NULL OR service_category IS NULL OR payer_path IS NULL);

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, service_category, payer_path) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, service_category, payer_path, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true)
  GROUP BY year, service_category, payer_path HAVING COUNT(*) > 1
));

-- T7 regression guard: published anchors. 1960 total NHE = $27,122M, 2024 = $5,278,588M
-- (CMS NHE2024 release); hospital total must stay below the all-service total.
INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T7_known_totals',
  CASE WHEN y1960 = 27122 AND y2024 > 5000000 AND y2024 < 6000000 THEN 'pass' ELSE 'fail' END, y2024, 5278588,
  'Total National Health Expenditures: 1960 must be 27122, 2024 within 5.0M-6.0M ($ millions)'
FROM (SELECT
  MAX(CASE WHEN year = 1960 THEN amount_millions END) AS y1960,
  MAX(CASE WHEN year = 2024 THEN amount_millions END) AS y2024
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true)
  WHERE service_category = 'Total National Health Expenditures' AND payer_path = 'All payers');

INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T7_payer_path_unambiguous',
  CASE WHEN n >= 3 THEN 'pass' ELSE 'fail' END, n, 3,
  'Federal/State and Local rows must be nested under Medicaid and CHIP paths (>=3 distinct paths ending Federal)'
FROM (SELECT COUNT(DISTINCT payer_path) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true)
  WHERE payer = 'Federal' AND payer_path LIKE '%>%Federal');

-- Structures and Equipment's total has two depth-1 breakdowns, so it is excluded at the top level.
INSERT INTO dq_results
SELECT 'health', 'nhe_national', 'T7_children_sum_to_parent',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END, COUNT(*), 0,
  'Direct children of a payer_path must sum to it (within rounding); a mis-nested row breaks this'
FROM (
  SELECT year, service_category,
    CASE WHEN depth = 1 THEN 'All payers' ELSE regexp_replace(payer_path, ' > [^>]+$', '') END AS parent,
    SUM(amount_millions) AS children, COUNT(*) AS k
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true)
  WHERE depth > 0 AND payer NOT LIKE 'Total CMS Programs%'
  GROUP BY ALL
) c
JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_national', allow_moved_paths := true) p
  ON p.year = c.year AND p.service_category = c.service_category AND p.payer_path = c.parent
WHERE ABS(c.children - p.amount_millions) > c.k
  AND NOT (p.service_category = 'Total Structures and Equipment' AND p.depth = 0);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nhe_summary (CMS NHE historical tables; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows (5 measures x items x 65 years)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true) ORDER BY year DESC LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary-key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true) WHERE year IS NULL OR measure IS NULL OR item IS NULL);

INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, measure, item) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, measure, item, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true)
  GROUP BY year, measure, item HAVING COUNT(*) > 1
));

-- T7 regression guard: NHE share of GDP in 2024 is about 18%; 1960 about 5%.
INSERT INTO dq_results
SELECT 'health', 'nhe_summary', 'T7_pct_of_gdp_plausible',
  CASE WHEN y1960 BETWEEN 4 AND 6 AND y2024 BETWEEN 16 AND 20 THEN 'pass' ELSE 'fail' END, y2024, 18,
  'pct_of_gdp: 1960 in 4-6, 2024 in 16-20'
FROM (SELECT
  MAX(CASE WHEN year = 1960 THEN value END) AS y1960,
  MAX(CASE WHEN year = 2024 THEN value END) AS y2024
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nhe_summary', allow_moved_paths := true) WHERE measure = 'pct_of_gdp');



-- ============================================================
-- TABLE: medicaid_enrollment_by_eligibility_group — issue #1240
-- ============================================================
INSERT INTO dq_results
SELECT 'health', 'medicaid_enrollment_by_eligibility_group', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_enrollment_by_eligibility_group', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_enrollment_by_eligibility_group', 'T2_row_count', CASE WHEN n >= 31000 THEN 'pass' ELSE 'fail' END, n, 31000, 'Source had 31164 rows at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_enrollment_by_eligibility_group', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_enrollment_by_eligibility_group', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null state/period/group'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_enrollment_by_eligibility_group', allow_moved_paths := true) WHERE state_abbr IS NULL OR reporting_period IS NULL OR eligibility_group IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_enrollment_by_eligibility_group', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (state, period, group) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT state_abbr, reporting_period, eligibility_group FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_enrollment_by_eligibility_group', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'medicaid_enrollment_by_eligibility_group', 'T7_groups', CASE WHEN n = 7 THEN 'pass' ELSE 'fail' END, n, 7, 'Seven major eligibility groups'
FROM (SELECT COUNT(DISTINCT eligibility_group) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_enrollment_by_eligibility_group', allow_moved_paths := true));

-- ============================================================================
-- TABLE: meps_ic_employer_coverage (new 15 Nov 2026) — issue #1249
-- 18 survey years (2008-2025) x 16 tables x 52 geographies x 8 firm-size columns = 119,808 rows
-- (2008-2020 from the HTML state tables, 2021-2025 from the per-geography workbooks; #2320)
-- Excluded from T5 (all-same-value): none expected to be constant.
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T2_row_count', CASE WHEN n >= 115000 THEN 'pass' ELSE 'fail' END, n, 119808, '18 years x 16 tables x 52 geographies x 8 size columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T4_all_null_cols', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'estimate/std_error/state_abbr/census_division entirely NULL'
FROM (SELECT CASE WHEN COUNT(estimate) = 0 OR COUNT(std_error) = 0 OR COUNT(state_abbr) = 0 OR COUNT(census_division) = 0 THEN 1 ELSE 0 END AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T5_all_same_value', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'survey_year/source_table/measure/firm_size/estimate has a single distinct value'
FROM (SELECT (CASE WHEN COUNT(DISTINCT survey_year)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT source_table)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT measure)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT firm_size)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT estimate)<2 THEN 1 ELSE 0 END) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null survey_year/source_table/measure/unit/geo_level/firm_size/low_reliability'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE survey_year IS NULL OR source_table IS NULL OR measure IS NULL OR unit IS NULL OR geo_level IS NULL OR firm_size IS NULL OR low_reliability IS NULL);

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (survey_year, source_table, measure, geography, firm_size) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT survey_year, source_table, measure, COALESCE(state_abbr,'US'), firm_size FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_years', CASE WHEN n = 18 THEN 'pass' ELSE 'fail' END, n, 18, 'Survey years 2008-2025'
FROM (SELECT COUNT(DISTINCT survey_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_recent_premium', CASE WHEN n >= 1 AND lo >= 5000 AND hi <= 12000 THEN 'pass' ELSE 'fail' END, n, 1, 'US Total average single premium 2021-2025 is a plausible dollar figure (5,000-12,000)'
FROM (SELECT COUNT(*) AS n, MIN(estimate) AS lo, MAX(estimate) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE source_table = 'tiic1' AND geo_level = 'national' AND firm_size = 'Total' AND survey_year >= 2021);

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_recent_geographies', CASE WHEN n = 52 THEN 'pass' ELSE 'fail' END, n, 52, 'Every 2021-2025 year carries United States + 50 states + DC'
FROM (SELECT MIN(g) AS n FROM (SELECT survey_year, COUNT(DISTINCT COALESCE(state_abbr,'US')) AS g FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE survey_year >= 2021 GROUP BY survey_year));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_tables', CASE WHEN n = 16 THEN 'pass' ELSE 'fail' END, n, 16, 'Sixteen AHRQ state tables per year'
FROM (SELECT COUNT(DISTINCT source_table) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_geographies', CASE WHEN n = 52 THEN 'pass' ELSE 'fail' END, n, 52, 'United States + 50 states + DC'
FROM (SELECT COUNT(DISTINCT COALESCE(state_abbr,'US')) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_firm_sizes', CASE WHEN n = 8 THEN 'pass' ELSE 'fail' END, n, 8, 'Six size bands + under-50 and 50-or-more roll-ups'
FROM (SELECT COUNT(DISTINCT firm_size) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_pct_range', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'percent/share estimates outside 0-100'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE unit = 'percent' AND estimate IS NOT NULL AND (estimate < 0 OR estimate > 100));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_dollar_range', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'dollar estimates outside 0-40000'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE unit = 'dollars' AND estimate IS NOT NULL AND (estimate < 0 OR estimate > 40000));

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_us_offer_2020', CASE WHEN n BETWEEN 50.5 AND 51.7 THEN 'pass' ELSE 'fail' END, n, 51.1, 'US all-size share of establishments offering insurance, 2020 (AHRQ tiia2: 51.1)'
FROM (SELECT COALESCE(MAX(estimate),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE survey_year=2020 AND measure='establishments_offering_pct' AND geo_level='national' AND firm_size='Total');

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_us_offer_2008', CASE WHEN n BETWEEN 55.9 AND 56.9 THEN 'pass' ELSE 'fail' END, n, 56.4, 'US all-size share of establishments offering insurance, 2008 (AHRQ tiia2: 56.4)'
FROM (SELECT COALESCE(MAX(estimate),0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE survey_year=2008 AND measure='establishments_offering_pct' AND geo_level='national' AND firm_size='Total');

INSERT INTO dq_results
SELECT 'health', 'meps_ic_employer_coverage', 'T7_small_vs_large', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years where under-10 offer rate is not below the 1000+ offer rate (US)'
FROM (SELECT COUNT(*) AS bad FROM (SELECT survey_year, MAX(CASE WHEN firm_size='Less than 10 employees' THEN estimate END) s, MAX(CASE WHEN firm_size='1000 or more employees' THEN estimate END) l FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/meps_ic_employer_coverage', allow_moved_paths := true) WHERE measure='establishments_offering_pct' AND geo_level='national' GROUP BY survey_year) WHERE s IS NULL OR l IS NULL OR s >= l);


-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_maternal_mortality_provisional (data.cdc.gov e2d5-ggg7; national 12-month-ending series)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true));

-- T2: row_count (870 upstream at 2026-11-17: 15 groups x 58 months)
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T2_row_count',
  CASE WHEN n >= 800 THEN 'pass' ELSE 'fail' END,
  n, 800, 'Expected ~870 rows (group/subgroup x 12-month-ending month since 2019-01)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (footnote is null on unsuppressed rows only; it is legitimately non-null somewhere)
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with NULL group, subgroup, year_of_death or month_of_death'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true)
      WHERE "group" IS NULL OR subgroup IS NULL OR year_of_death IS NULL OR month_of_death IS NULL);

-- T7: national total rate in a plausible range (Total/Total rows)
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T7_total_rate_range',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Total/Total rows with rate outside 5-60 per 100,000, or no Total/Total rows'
FROM (SELECT COUNT(*) AS n,
        COUNT(*) FILTER (WHERE TRY_CAST(maternal_mortality_rate AS DOUBLE) < 5
                            OR TRY_CAST(maternal_mortality_rate AS DOUBLE) > 60
                            OR TRY_CAST(maternal_mortality_rate AS DOUBLE) IS NULL) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true)
      WHERE "group" = 'Total' AND subgroup = 'Total');

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'cdc_maternal_mortality_provisional', 'T8_pk_duplicates',
  CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END,
  d, 0, 'Duplicate (group, subgroup, year_of_death, month_of_death) keys'
FROM (SELECT COUNT(*) AS d FROM (
        SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_maternal_mortality_provisional', allow_moved_paths := true)
        GROUP BY "group", subgroup, year_of_death, month_of_death HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: life_table_national (new 18 Nov 2026, simpleishard-llc/govdata-ops#1331)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true));

-- T2: every loaded (report, sex[, group/state]) table is a full 101-age life table
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T2_row_count',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Tables not holding exactly 101 age rows (0..100)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT report, data_year, sex, population_group, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true) GROUP BY report, data_year, sex, population_group HAVING COUNT(*) <> 101));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true))
        WHERE null_percentage = 100.0));

INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a key or measure column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
      WHERE data_year IS NULL OR sex IS NULL OR age IS NULL OR life_expectancy_years IS NULL
         OR qx IS NULL OR lx IS NULL OR population_group IS NULL);

INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (population_group, data_year, sex, age) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT population_group, data_year, sex, age, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
  GROUP BY population_group, data_year, sex, age HAVING COUNT(*) > 1));

-- T7: radix and range - lx starts at 100000, qx in [0,1], ex decreasing never negative, e0 plausible
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_life_table_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0,
  'Rows with lx(0) <> 100000, qx outside [0,1], ex <= 0, or e0 outside 55-90'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
      WHERE (age = 0 AND (ABS(lx - 100000) > 0.5 OR life_expectancy_years NOT BETWEEN 55 AND 90))
         OR qx < 0 OR qx > 1 OR life_expectancy_years <= 0);

-- T7: e65 is below e0 and above 10 for every table (a swapped column would break this)
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_e65_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Tables whose e65 is outside 8-30 years or not below e0'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT report, data_year, sex, population_group, MAX(CASE WHEN age = 0 THEN life_expectancy_years END) AS e0,
         MAX(CASE WHEN age = 65 THEN life_expectancy_years END) AS e65
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true) GROUP BY report, data_year, sex, population_group)
  WHERE e65 NOT BETWEEN 8 AND 30 OR e65 >= e0);

-- T7: one annual table per year from 2000 with no gap (govdata-ops#2027)
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_year_coverage',
  CASE WHEN mn = 2000 AND n = mx - mn + 1 THEN 'pass' ELSE 'fail' END, n, 25,
  'Expected contiguous data years starting at 2000'
FROM (SELECT MIN(data_year) AS mn, MAX(data_year) AS mx, COUNT(DISTINCT data_year) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true));

-- T7: published anchor - U.S. total-population e65 for 2000 is 17.6 (Health, United States)
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_e65_2000_anchor',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Total/total e65 rows for 2000 within 17.55-17.69'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
      WHERE data_year = 2000 AND sex = 'total' AND population_group = 'Total population' AND age = 65
        AND life_expectancy_years BETWEEN 17.55 AND 17.69);

-- T7: one canonical spelling per population group
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_population_group_labels',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose population_group is not a canonical label'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
      WHERE population_group NOT IN ('Total population', 'Hispanic', 'White', 'Black', 'White, non-Hispanic',
        'Black, non-Hispanic', 'Asian, non-Hispanic', 'American Indian and Alaska Native, non-Hispanic'));

-- T7: the headline series exists for every loaded data year (total population, both sexes)
INSERT INTO dq_results
SELECT 'health', 'life_table_national', 'T7_total_population_each_year',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Loaded reports missing the total-population total/male/female tables'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT report, COUNT(DISTINCT sex) AS sexes FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_national', allow_moved_paths := true)
  WHERE population_group = 'Total population' GROUP BY report HAVING COUNT(DISTINCT sex) <> 3));

-- ─────────────────────────────────────────────────────────────
-- TABLE: life_table_state (new 18 Nov 2026, simpleishard-llc/govdata-ops#1331)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true));

-- T2: every loaded (report, sex[, group/state]) table is a full 101-age life table
INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T2_row_count',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Tables not holding exactly 101 age rows (0..100)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT report, data_year, sex, state_fips, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true) GROUP BY report, data_year, sex, state_fips HAVING COUNT(*) <> 101));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true))
        WHERE null_percentage = 100.0));

INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a key or measure column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true)
      WHERE data_year IS NULL OR sex IS NULL OR age IS NULL OR life_expectancy_years IS NULL
         OR qx IS NULL OR lx IS NULL OR state_fips IS NULL);

INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (state_fips, data_year, sex, age) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_fips, data_year, sex, age, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true)
  GROUP BY state_fips, data_year, sex, age HAVING COUNT(*) > 1));

-- T7: radix and range - lx starts at 100000, qx in [0,1], ex decreasing never negative, e0 plausible
INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T7_life_table_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0,
  'Rows with lx(0) <> 100000, qx outside [0,1], ex <= 0, or e0 outside 55-90'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true)
      WHERE (age = 0 AND (ABS(lx - 100000) > 0.5 OR life_expectancy_years NOT BETWEEN 55 AND 90))
         OR qx < 0 OR qx > 1 OR life_expectancy_years <= 0);

-- T7: e65 is below e0 and above 10 for every table (a swapped column would break this)
INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T7_e65_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Tables whose e65 is outside 8-30 years or not below e0'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT report, data_year, sex, state_fips, MAX(CASE WHEN age = 0 THEN life_expectancy_years END) AS e0,
         MAX(CASE WHEN age = 65 THEN life_expectancy_years END) AS e65
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true) GROUP BY report, data_year, sex, state_fips)
  WHERE e65 NOT BETWEEN 8 AND 30 OR e65 >= e0);

-- T7: 51 jurisdictions x 3 sexes per loaded report
INSERT INTO dq_results
SELECT 'health', 'life_table_state', 'T7_51_jurisdictions',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Loaded reports not holding 51 jurisdictions x 3 sexes'
FROM (SELECT COUNT(*) AS bad FROM (
  SELECT report, COUNT(DISTINCT state_fips) AS j, COUNT(DISTINCT sex) AS sx FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state', allow_moved_paths := true)
  GROUP BY report HAVING COUNT(DISTINCT state_fips) <> 51 OR COUNT(DISTINCT sex) <> 3));

-- ─────────────────────────────────────────────────────────────
-- TABLE: life_table_state_decennial (simpleishard-llc/govdata-ops#2027)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T2_row_count',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Tables not holding exactly 110 age rows (0..109)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_name, population_group, sex, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true) GROUP BY state_name, population_group, sex HAVING COUNT(*) <> 110));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true))
        WHERE null_percentage = 100.0));

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a key or measure column, or state_fips not NULL exactly on state rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true)
      WHERE geo_level IS NULL OR state_name IS NULL OR population_group IS NULL OR sex IS NULL OR age IS NULL
         OR data_year IS NULL OR qx IS NULL OR lx IS NULL OR life_expectancy_years IS NULL
         OR (geo_level = 'state') <> (state_fips IS NOT NULL));

-- T7: one canonical spelling per population group
INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T7_population_group_labels',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose population_group is not a canonical label'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true)
      WHERE population_group NOT IN ('Total population', 'White', 'Black'));

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (state_name, population_group, sex, age) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_name, population_group, sex, age, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true)
  GROUP BY state_name, population_group, sex, age HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T7_life_table_invariants',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0,
  'Rows with lx(0) <> 100000, qx outside [0,1], ex <= 0, or e0 outside 55-90'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true)
      WHERE (age = 0 AND (ABS(lx - 100000) > 0.5 OR life_expectancy_years NOT BETWEEN 55 AND 90))
         OR qx < 0 OR qx > 1 OR life_expectancy_years <= 0);

-- T7: all 51 jurisdictions plus the U.S., each with total-population total/male/female
INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T7_51_jurisdictions_plus_us',
  CASE WHEN n = 156 THEN 'pass' ELSE 'fail' END, n, 156, 'Total-population (jurisdiction, sex) tables: 52 x 3'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT DISTINCT state_name, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true) WHERE population_group = 'Total population'));

-- T7: published anchors - NVSR 60-09 gives e65 20.42 for Hawaii (highest) and 16.61 for Kentucky (lowest)
INSERT INTO dq_results
SELECT 'health', 'life_table_state_decennial', 'T7_e65_published_extremes',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'Hawaii 20.42 and Kentucky 16.61'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/life_table_state_decennial', allow_moved_paths := true)
      WHERE geo_level = 'state' AND population_group = 'Total population' AND sex = 'total' AND age = 65
        AND ((state_name = 'Hawaii' AND ROUND(life_expectancy_years, 2) = 20.42)
          OR (state_name = 'Kentucky' AND ROUND(life_expectancy_years, 2) = 16.61)));

-- ─────────────────────────────────────────────────────────────
-- TABLE: foster_care_state_annual
-- (ACF Child Welfare Outcomes state pages: 52 jurisdictions x latest five fiscal years)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T2_row_count',
  CASE WHEN n >= 260 THEN 'pass' ELSE 'fail' END,
  n, 260, '52 jurisdictions x at least 5 fiscal years'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year or state_abbr'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE fiscal_year IS NULL OR state_abbr IS NULL);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_jurisdictions_per_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Fiscal years without exactly 52 jurisdictions'
FROM (SELECT COUNT(*) AS n FROM (SELECT fiscal_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) GROUP BY fiscal_year HAVING COUNT(DISTINCT state_abbr) <> 52));

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_national_in_care',
  CASE WHEN n BETWEEN 300000 AND 450000 THEN 'pass' ELSE 'fail' END,
  n, 390000, 'National children in care on 9/30 FY2021 (AFCARS national total is about 390 thousand)'
FROM (SELECT SUM(in_care_sep_30) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE fiscal_year = 2021);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_flow_balance',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows where Oct 1 + entered - exited differs from Sep 30 by more than 1 percent'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE ABS(in_care_oct_1 + entered_care - exited_care - in_care_sep_30) > GREATEST(5, in_care_sep_30 * 0.01));

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_core_nulls',
  CASE WHEN n <= 5 THEN 'pass' ELSE 'fail' END,
  n, 5, 'Rows without an in-care count (site suppresses a few for data quality)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE in_care_sep_30 IS NULL OR entered_care IS NULL OR exited_care IS NULL);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_pct_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Exit percentages outside 0-100 or summing over 101'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE exit_adoption_pct < 0 OR exit_reunification_pct > 100 OR exit_adoption_pct + exit_guardianship_pct + exit_reunification_pct + exit_other_pct > 101);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T7_iowa_2024_anchor',
  CASE WHEN n = 3733 THEN 'pass' ELSE 'fail' END,
  COALESCE(n, 0), 3733, 'Iowa children in care on 9/30 FY2024 as printed on the Iowa page'
FROM (SELECT MAX(in_care_sep_30) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) WHERE state_abbr = 'IA' AND fiscal_year = 2024);

INSERT INTO dq_results
SELECT 'health', 'foster_care_state_annual', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (fiscal_year, state_abbr)'
FROM (SELECT COUNT(*) AS n FROM (SELECT fiscal_year, state_abbr FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/foster_care_state_annual', allow_moved_paths := true) GROUP BY fiscal_year, state_abbr HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: hhs_ocr_breaches
-- (full snapshot of the HHS OCR portal: ~7.4K archive + ~0.7K under-investigation rows;
-- the portal has no case id, so there is no unique key — see T8)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true));

-- T2: row_count (portal held ~8.1K breaches on 2026-11-19; it only grows)
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T2_row_count',
  CASE WHEN n >= 7500 THEN 'pass' ELSE 'fail' END,
  n, 7500, 'Expected at least 7.5K breach rows (both tabs)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (no unique key exists; entity_name + breach_submission_date are the natural pair)
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL entity_name or breach_submission_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true)
      WHERE entity_name IS NULL OR breach_submission_date IS NULL);

-- T7: both portal tabs loaded
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T7_both_tabs_loaded',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct report_status values (Under Investigation + Archive)'
FROM (SELECT COUNT(DISTINCT report_status) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true));

-- T7: history reaches the portal's first year and the current one
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T7_year_range',
  CASE WHEN lo = 2009 AND hi >= 2026 THEN 'pass' ELSE 'fail' END,
  hi - lo, 17, 'Expected breach_year 2009 through at least 2026; got ' || lo || '-' || hi
FROM (SELECT MIN(breach_year) AS lo, MAX(breach_year) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true));

-- T7: individuals_affected is at least the 500-person reporting threshold wherever populated
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T7_threshold_500',
  CASE WHEN n <= 50 THEN 'pass' ELSE 'warn' END,
  n, 50, 'Rows with individuals_affected below 500 (OCR revises counts after the fact)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true) WHERE individuals_affected < 500);

-- T7: state coverage (50 states + DC + territories)
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'warn' END,
  n, 50, 'Distinct states with breach rows'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true) WHERE state IS NOT NULL);

-- T7: known anchor row — Anthem, 78.8M individuals, the largest breach on the portal (2015)
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T7_anthem_2015_anchor',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with individuals_affected >= 78,000,000 in 2015'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true)
      WHERE breach_year = 2015 AND individuals_affected >= 78000000);

-- T8: duplicate (entity_name, breach_submission_date, individuals_affected, breach_type, breach_location)
-- Exact duplicates exist in OCR's own export (3 on 2026-11-19); warn on growth, not on presence.
INSERT INTO dq_results
SELECT 'health', 'hhs_ocr_breaches', 'T8_pk_duplication',
  CASE WHEN n <= 10 THEN 'pass' ELSE 'warn' END,
  n, 10, 'Exact-duplicate breach rows in the source feed (not a pipeline defect)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT entity_name, breach_submission_date, state, individuals_affected, breach_type, breach_location
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hhs_ocr_breaches', allow_moved_paths := true)
    GROUP BY ALL
    HAVING COUNT(*) > 1
  )
);

SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;

-- ============================================================
-- TABLE: rhtp_state_awards (new 20 Nov 2026) — issue #1391
-- ============================================================

SELECT 'health', 'rhtp_state_awards', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true));

SELECT 'health', 'rhtp_state_awards', 'T2_row_count', CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, '2 fiscal years x 50 states'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) LIMIT 3;

SELECT 'health', 'rhtp_state_awards', 'T4_all_null_cols', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'award_amount/state_abbr/announced_date entirely NULL'
FROM (SELECT CASE WHEN COUNT(award_amount)=0 OR COUNT(state_abbr)=0 OR COUNT(announced_date)=0 THEN 1 ELSE 0 END AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true));

SELECT 'health', 'rhtp_state_awards', 'T5_all_same_value', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'fiscal_year/state_abbr/award_amount has a single distinct value'
FROM (SELECT (CASE WHEN COUNT(DISTINCT fiscal_year)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT state_abbr)<2 THEN 1 ELSE 0 END)+(CASE WHEN COUNT(DISTINCT award_amount)<2 THEN 1 ELSE 0 END) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true));

SELECT 'health', 'rhtp_state_awards', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Null fiscal_year/state_abbr/award_amount'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) WHERE fiscal_year IS NULL OR state_abbr IS NULL OR award_amount IS NULL);

SELECT 'health', 'rhtp_state_awards', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (fiscal_year, state_abbr) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT fiscal_year, state_abbr FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

SELECT 'health', 'rhtp_state_awards', 'T7_states_per_year', CASE WHEN n = 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Fifty states in every year'
FROM (SELECT MIN(c) AS n FROM (SELECT COUNT(DISTINCT state_abbr) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) GROUP BY fiscal_year));

SELECT 'health', 'rhtp_state_awards', 'T7_known_values', CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, n, 3, 'CMS-published FY26 Wyoming 205004743, New Jersey 147250806, Texas 281319361'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) WHERE fiscal_year=2026 AND ((state_abbr='WY' AND award_amount=205004743) OR (state_abbr='NJ' AND award_amount=147250806) OR (state_abbr='TX' AND award_amount=281319361)));

SELECT 'health', 'rhtp_state_awards', 'T7_total_range', CASE WHEN n BETWEEN 9500000000 AND 10500000000 THEN 'pass' ELSE 'fail' END, n, 10000000000, 'Each year totals about $10B'
FROM (SELECT MIN(tot) AS n FROM (SELECT SUM(award_amount) AS tot FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/rhtp_state_awards', allow_moved_paths := true) GROUP BY fiscal_year));


-- ============================================================
-- TABLES: msha_coal_dust_samples, msha_mnm_health_samples (new 21 Nov 2026) — issue #1412
-- ============================================================

-- msha_coal_dust_samples
INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T2_row_count',
  CASE WHEN n >= 2500000 THEN 'pass' ELSE 'fail' END,
  n, 2500000, 'Expected at least 2500000 rows (full file since 2000-01-01)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true))
        WHERE null_percentage = 100.0 AND column_name NOT IN ('type'))
);

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true))
        WHERE approx_unique <= 1 AND column_name NOT IN ('type'))
);

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL mine_id, sample_date or key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) WHERE mine_id IS NULL OR sample_date IS NULL OR (cassette_num IS NULL AND cpdm_file_name IS NULL));

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T7_year_range',
  CASE WHEN lo = 2000 AND hi >= 2026 THEN 'pass' ELSE 'fail' END,
  hi - lo, 26, 'Expected sample year 2000 through at least 2026'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T7_no_future_dates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows dated after today (source typos are dropped at load)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) WHERE sample_date > CURRENT_DATE);

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T7_negative_concentration',
  CASE WHEN n <= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Rows with negative concentration (33 CPDM rows are negative in the MSHA source; fail on growth)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) WHERE concentration_mg_m3 < 0);

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T7_quartz_joined',
  CASE WHEN n >= 150000 THEN 'pass' ELSE 'warn' END,
  n, 150000, 'Rows carrying a quartz_pct from the Quartz Samples join'
FROM (SELECT COUNT(quartz_pct) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T7_cpdm_present',
  CASE WHEN n >= 1000000 THEN 'pass' ELSE 'warn' END,
  n, 1000000, 'CPDM (continuous monitor) rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) WHERE device_type = 'CPDM');

INSERT INTO dq_results
SELECT 'health', 'msha_coal_dust_samples', 'T8_pk_duplication',
  CASE WHEN n <= 500 THEN 'pass' ELSE 'warn' END,
  n, 500, 'Duplicate (cassette_num, cpdm_file_name) keys in the source feed (11 gravimetric and ~120 CPDM on 2026-11-21)'
FROM (SELECT COUNT(*) AS n FROM (SELECT cassette_num, cpdm_file_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_coal_dust_samples', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- msha_mnm_health_samples
INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T2_row_count',
  CASE WHEN n >= 300000 THEN 'pass' ELSE 'fail' END,
  n, 300000, 'Expected at least 300000 rows (full file since 2000-01-01)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true))
        WHERE null_percentage = 100.0 AND column_name NOT IN ('type'))
);

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true))
        WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'protection_used', 'short_term_exposure'))
);

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL mine_id, sample_date or key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) WHERE mine_id IS NULL OR sample_date IS NULL OR sample_no IS NULL);

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T7_year_range',
  CASE WHEN lo = 2000 AND hi >= 2026 THEN 'pass' ELSE 'fail' END,
  hi - lo, 26, 'Expected sample year 2000 through at least 2026'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T7_no_future_dates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows dated after today (source typos are dropped at load)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) WHERE sample_date > CURRENT_DATE);

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T7_negative_concentration',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with negative concentration'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) WHERE concentration < 0);

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T7_silica_present',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Respirable quartz (silica) samples'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) WHERE contaminant_desc ILIKE 'Quartz%');

INSERT INTO dq_results
SELECT 'health', 'msha_mnm_health_samples', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate sample_no (source key)'
FROM (SELECT COUNT(*) AS n FROM (SELECT sample_no FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/msha_mnm_health_samples', allow_moved_paths := true) GROUP BY sample_no HAVING COUNT(*) > 1));


-- =====================================================================
-- TABLE: cdc_wonder_cancer_incidence (USCS, CDC WONDER D210) — one row per year x state
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence', 'T2_row_count', CASE WHEN n BETWEEN 1260 AND 1275 THEN 'pass' ELSE 'fail' END, n, 1260, '25 diagnosis years of 49 to 51 jurisdictions'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence', 'T6_pk_nulls', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/state/state_fips/cases (totals rows must not be loaded)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence', allow_moved_paths := true) WHERE year IS NULL OR state IS NULL OR state_fips IS NULL OR TRY_CAST(cases AS BIGINT) IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence', 'T7_years', CASE WHEN n = 25 THEN 'pass' ELSE 'fail' END, n, 25, 'Diagnosis years 1999-2023, each with at least 49 jurisdictions'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence', allow_moved_paths := true) WHERE CAST(year AS INTEGER) BETWEEN 1999 AND 2023 GROUP BY year HAVING COUNT(DISTINCT state_fips) >= 49));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence', 'T8_pk_duplicates', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, state_fips) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, state_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));


-- TABLE: cdc_wonder_tb: a WONDER totals row has a label but no code or measure
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_tb', 'T2_row_count', CASE WHEN n >= 1600 THEN 'pass' ELSE 'fail' END, n, 1600, 'Detail rows of the release'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_tb', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_tb', 'T6_totals_rows', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/state/state_fips/cases (totals rows must not be loaded)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_tb', allow_moved_paths := true) WHERE year IS NULL OR state IS NULL OR state_fips IS NULL OR cases IS NULL);


-- TABLE: cdc_wonder_cause_of_death: a WONDER totals row has a label but no code or measure
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death', 'T2_row_count', CASE WHEN n >= 3300 THEN 'pass' ELSE 'fail' END, n, 3300, 'Detail rows of the release'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death', 'T6_totals_rows', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/icd_subchapter_code/deaths (totals rows must not be loaded)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death', allow_moved_paths := true) WHERE year IS NULL OR icd_subchapter_code IS NULL OR deaths IS NULL);


-- TABLE: cdc_wonder_cause_of_death_2018_2024: a WONDER totals row has a label but no code or measure
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T2_row_count', CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Detail rows of the release'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T6_totals_rows', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/icd_subchapter_code/deaths (totals rows must not be loaded)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true) WHERE year IS NULL OR icd_subchapter_code IS NULL OR deaths IS NULL);


-- TABLE: cdc_wonder_vaers: a WONDER totals row has a label but no code or measure
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_vaers', 'T2_row_count', CASE WHEN n >= 2100 THEN 'pass' ELSE 'fail' END, n, 2100, 'Detail rows of the release'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_vaers', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_vaers', 'T6_totals_rows', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL events (totals rows must not be loaded)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_vaers', allow_moved_paths := true) WHERE events IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: food_insecurity_state (simpleishard-llc/govdata-ops#2254)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T2_row_count',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Periods not holding exactly 52 rows (U.S., 50 states, DC)'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_start_year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) GROUP BY period_start_year HAVING COUNT(*) <> 52));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true))
        WHERE null_percentage = 100.0));

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a key or measure column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) WHERE period_start_year IS NULL OR period_end_year IS NULL OR geo_level IS NULL OR households IS NULL OR food_insecurity_pct IS NULL OR very_low_food_security_pct IS NULL OR food_insecurity_moe_pp IS NULL OR very_low_food_security_moe_pp IS NULL OR (geo_level = 'state' AND (state_abbr IS NULL OR state_fips IS NULL)));

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (period_start_year, geo_level, state_abbr) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_start_year, geo_level, state_abbr, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) GROUP BY period_start_year, geo_level, state_abbr HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T7_rate_ranges',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows with a rate outside 0-50 percent, very low above food insecurity, or margin of error outside 0-10 points'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) WHERE food_insecurity_pct NOT BETWEEN 0 AND 50 OR very_low_food_security_pct NOT BETWEEN 0 AND 30 OR very_low_food_security_pct > food_insecurity_pct OR food_insecurity_moe_pp NOT BETWEEN 0 AND 10 OR very_low_food_security_moe_pp NOT BETWEEN 0 AND 10 OR period_end_year - period_start_year <> 2);

INSERT INTO dq_results
SELECT 'health', 'food_insecurity_state', 'T7_one_national_row',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Periods without exactly one national row'
FROM (SELECT COUNT(*) AS bad FROM (SELECT period_start_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/food_insecurity_state', allow_moved_paths := true) GROUP BY period_start_year HAVING SUM(CASE WHEN geo_level = 'national' THEN 1 ELSE 0 END) <> 1));


-- ============================================================================
-- TABLE: medicaid_sdp_preprints (new Dec 2026) — issue #2270
-- One row per CMS-approved SDP preprint (1,216 at build time). Excluded from T4/T5: type.
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T2_row_count', CASE WHEN n >= 1200 THEN 'pass' ELSE 'fail' END, n, 1216, 'Listing held 1216 preprints at build time'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T4_all_null_cols', CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T5_all_same_value', CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T6_pk_nulls', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL node_id/state_abbr/amount_basis rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true) WHERE node_id IS NULL OR state_abbr IS NULL OR amount_basis IS NULL);

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate node_id keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT node_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- T7 regression guard: stated caps for rating periods starting in 2025 sum to about 144 billion
-- dollars across all preprints (new, renewal, amendment) at build time; amounts must not be negative.
INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T7_amounts_plausible',
  CASE WHEN neg = 0 AND bil BETWEEN 100 AND 200 AND stated > 700 THEN 'pass' ELSE 'fail' END, bil, 144,
  'No negative amounts (CMS states $0 on a few preprints); 2025 rating-period stated caps 100-200 billion; >700 rows with a stated amount'
FROM (SELECT
  COUNT(*) FILTER (WHERE stated_amount_usd < 0) AS neg,
  SUM(stated_amount_usd) FILTER (WHERE year(rating_period_start) = 2025) / 1e9 AS bil,
  COUNT(*) FILTER (WHERE amount_basis = 'stated') AS stated
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'medicaid_sdp_preprints', 'T7_stated_has_amount', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'amount_basis = stated iff stated_amount_usd is not null'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/medicaid_sdp_preprints', allow_moved_paths := true) WHERE (amount_basis = 'stated') <> (stated_amount_usd IS NOT NULL));


-- ============================================================================
-- TABLE: hospital_obstetric_status_county (simpleishard-llc/govdata-ops#2471)
-- One row per county and year, 2010-2024. Excluded from T4/T5: type.
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T2_row_count', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years not holding 3000-3300 counties'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) GROUP BY year HAVING COUNT(*) NOT BETWEEN 3000 AND 3300));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T4_all_null_cols', CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T5_all_same_value', CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T6_pk_nulls', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a key or flag column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) WHERE county_fips IS NULL OR state_fips IS NULL OR county_name IS NULL OR state_name IS NULL OR year IS NULL OR has_obstetric_services IS NULL);

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T6_pk_dupes', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (county_fips, year) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT county_fips, year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) GROUP BY county_fips, year HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T7_ranges', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rows with a year outside 2010-2024, a FIPS not 5 digits or a state_fips not matching the county prefix'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) WHERE year NOT BETWEEN 2010 AND 2024 OR length(county_fips) <> 5 OR state_fips <> substr(county_fips, 1, 2));

INSERT INTO dq_results
SELECT 'health', 'hospital_obstetric_status_county', 'T7_share_with_ob', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years where the share of counties with obstetric services is outside 30-60 percent'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, AVG(CASE WHEN has_obstetric_services THEN 1.0 ELSE 0.0 END) AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_obstetric_status_county', allow_moved_paths := true) GROUP BY year HAVING AVG(CASE WHEN has_obstetric_services THEN 1.0 ELSE 0.0 END) NOT BETWEEN 0.30 AND 0.60));

-- ============================================================
-- TABLES: cdc_wonder_cause_of_death_2018_2024, cdc_wonder_multiple_cause_of_death_2018_2024
-- ============================================================

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T2_row_count',
  CASE WHEN n >= 900 THEN 'pass' ELSE 'fail' END,
  n, 900, 'Seven data years 2018-2024'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T7_year_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose year is not exactly four digits'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true) WHERE year IS NULL OR NOT regexp_full_match(year, '[0-9]{4}'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cause_of_death_2018_2024', 'T7_year_coverage',
  CASE WHEN n = 7 THEN 'pass' ELSE 'fail' END,
  n, 7, 'Distinct years from 2018 through 2024 matched by equality'
FROM (SELECT COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cause_of_death_2018_2024', allow_moved_paths := true) WHERE year IN ('2018','2019','2020','2021','2022','2023','2024'));


INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_multiple_cause_of_death_2018_2024', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_multiple_cause_of_death_2018_2024', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_multiple_cause_of_death_2018_2024', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Seven data years 2018-2024'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_multiple_cause_of_death_2018_2024', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_multiple_cause_of_death_2018_2024', 'T7_year_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose year is not exactly four digits'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_multiple_cause_of_death_2018_2024', allow_moved_paths := true) WHERE year IS NULL OR NOT regexp_full_match(year, '[0-9]{4}'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_multiple_cause_of_death_2018_2024', 'T7_year_coverage',
  CASE WHEN n = 7 THEN 'pass' ELSE 'fail' END,
  n, 7, 'Distinct years from 2018 through 2024 matched by equality'
FROM (SELECT COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_multiple_cause_of_death_2018_2024', allow_moved_paths := true) WHERE year IN ('2018','2019','2020','2021','2022','2023','2024'));
-- TABLE: cdc_wonder_cancer_incidence_by_site (USCS, CDC WONDER D210) — one row per year x state x cancer site
-- 25 diagnosis years (1999-2023), about 5,000 published cells per year.
-- Excluded from T5 (all-same-value): type (partition constant).
-- ============================================================================
INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T2_row_count', CASE WHEN n >= 110000 THEN 'pass' ELSE 'fail' END, n, 110000, '25 years of about 5,000 state x site cells'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T4_all_null_cols', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'A column is entirely NULL'
FROM (SELECT CASE WHEN COUNT(year) = 0 OR COUNT(state) = 0 OR COUNT(state_fips) = 0 OR COUNT(cancer_site) = 0 OR COUNT(site_hierarchy_level) = 0 OR COUNT(cases) = 0 OR COUNT(population) = 0 OR COUNT(age_adjusted_rate) = 0 OR COUNT(age_adjusted_rate_lower_ci) = 0 OR COUNT(age_adjusted_rate_upper_ci) = 0 OR COUNT(is_suppressed) = 0 THEN 1 ELSE 0 END AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T5_all_same_value', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'A column has a single distinct value'
FROM (SELECT (CASE WHEN COUNT(DISTINCT year) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT state) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT state_fips) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT cancer_site) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT site_hierarchy_level) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT cases) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT population) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT age_adjusted_rate) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT age_adjusted_rate_lower_ci) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT age_adjusted_rate_upper_ci) < 2 THEN 1 ELSE 0 END) + (CASE WHEN COUNT(DISTINCT is_suppressed) < 2 THEN 1 ELSE 0 END) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T6_pk_nulls', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'NULL year/state/state_fips/cancer_site/population/is_suppressed'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE year IS NULL OR state IS NULL OR state_fips IS NULL OR cancer_site IS NULL OR population IS NULL OR is_suppressed IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_years', CASE WHEN n = 25 THEN 'pass' ELSE 'fail' END, n, 25, 'Diagnosis years 1999-2023, each with at least 4,000 rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE year BETWEEN 1999 AND 2023 GROUP BY year HAVING COUNT(*) >= 4000));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_states_2022', CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END, n, 51, '50 states and DC have a 2022 lung cancer rate'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE year = 2022 AND cancer_site = 'Lung and Bronchus' AND age_adjusted_rate IS NOT NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_suppression', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Counts and rates are present exactly when not suppressed, and published counts are at least 16'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE (is_suppressed AND (cases IS NOT NULL OR age_adjusted_rate IS NOT NULL)) OR (NOT is_suppressed AND (cases IS NULL OR age_adjusted_rate IS NULL OR cases < 16)));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_rate_in_interval', CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Rate outside its confidence interval, or negative'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE age_adjusted_rate < age_adjusted_rate_lower_ci OR age_adjusted_rate > age_adjusted_rate_upper_ci OR age_adjusted_rate < 0);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_wv_lung_2022', CASE WHEN n BETWEEN 70 AND 85 THEN 'pass' ELSE 'fail' END, n, 77, 'West Virginia 2022 lung and bronchus age-adjusted rate (ALA State of Lung Cancer 2026 reports 75.8 over 2018-2022)'
FROM (SELECT COALESCE(MAX(age_adjusted_rate), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE year = 2022 AND state_fips = '54' AND cancer_site = 'Lung and Bronchus');

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T7_wv_lung_rank_2022', CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'West Virginia ranks second on the 2022 lung cancer rate, behind Kentucky'
FROM (SELECT COALESCE(MAX(r), 0) AS n FROM (SELECT state_fips, RANK() OVER (ORDER BY age_adjusted_rate DESC) AS r FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) WHERE year = 2022 AND cancer_site = 'Lung and Bronchus') WHERE state_fips = '54');

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_cancer_incidence_by_site', 'T8_pk_duplicates', CASE WHEN d = 0 THEN 'pass' ELSE 'fail' END, d, 0, 'Duplicate (year, state_fips, cancer_site) keys'
FROM (SELECT COUNT(*) AS d FROM (SELECT year, state_fips, cancer_site FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_cancer_incidence_by_site', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_wonder_deaths_by_icd10_code
-- (about 3,700-3,900 codes per year with at least one death, 1999 onward)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T2_row_count',
  CASE WHEN n >= 80000 THEN 'pass' ELSE 'fail' END,
  n, 80000, 'Expected at least 80000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) WHERE year IS NULL OR icd_code IS NULL OR cause IS NULL OR icd_category IS NULL OR is_suppressed IS NULL OR population IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, icd_code)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, icd_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T7_suppression_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'deaths must be NULL exactly when suppressed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) WHERE is_suppressed <> (deaths IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 from D76/D77, 2018 onward from D158/D157'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database IN ('D76', 'D77')));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T7_codes_per_year',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Fewest codes in any year (a truncated response drops suppressed rows)'
FROM (SELECT MIN(c) AS n FROM (SELECT year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) GROUP BY year));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_icd10_code', 'T7_o00_9_anchor',
  CASE WHEN n = 21 THEN 'pass' ELSE 'fail' END,
  n, 21, 'O00.9 underlying deaths, 2014 (11) plus 2020 (10), as published by CDC WONDER'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_icd10_code', allow_moved_paths := true) WHERE icd_code = 'O00.9' AND year IN (2014, 2020));

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_wonder_deaths_by_113_cause
-- (NCHS 113 Selected Causes of Death, about 130 rows per year)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T2_row_count',
  CASE WHEN n >= 2500 THEN 'pass' ELSE 'fail' END,
  n, 2500, 'Expected at least 2500 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) WHERE year IS NULL OR cause_113 IS NULL OR (icd_codes IS NULL AND cause_113 <> 'All other diseases (Residual)') OR hierarchy_level IS NULL OR is_rankable IS NULL OR is_suppressed IS NULL OR population IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, cause_113, icd_codes)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, cause_113, icd_codes FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T7_suppression_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'deaths must be NULL exactly when suppressed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) WHERE is_suppressed <> (deaths IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 from D76/D77, 2018 onward from D158/D157'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database IN ('D76', 'D77')));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause', 'T7_tuberculosis_2014_anchor',
  CASE WHEN n = 493 THEN 'pass' ELSE 'fail' END,
  n, 493, 'Tuberculosis (A16-A19) deaths in 2014, as published by CDC WONDER'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) WHERE year = 2014 AND icd_codes = 'A16-A19');

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_wonder_deaths_by_race_sex
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T2_row_count',
  CASE WHEN n >= 40000 THEN 'pass' ELSE 'fail' END,
  n, 40000, 'Expected at least 40000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
);

-- TABLE: cdc_wonder_deaths_by_113_cause_age
-- (NCHS 113 Selected Causes of Death by ten-year age group, year by cause by age)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T2_row_count',
  CASE WHEN n >= 30000 THEN 'pass' ELSE 'fail' END,
  n, 30000, 'Expected at least 30000 rows (about 36500 as of 2024)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE year IS NULL OR hispanic_origin IS NULL OR race IS NULL OR sex IS NULL OR cause_113 IS NULL OR hierarchy_level IS NULL OR is_suppressed IS NULL OR race_classification IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, hispanic_origin, race, sex, cause_113, icd_codes)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, hispanic_origin, race, sex, cause_113, icd_codes FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_suppression_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'deaths must be NULL exactly when suppressed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE is_suppressed <> (deaths IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 are D76 bridged, 2018 onward D158 single'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database = 'D76') OR (year < 2018) <> (race_classification = 'bridged'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_population_by_origin',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'population is NULL exactly when Hispanic origin is Not Stated'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE (hispanic_origin = 'Not Stated') <> (population IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_core_groups_present',
  CASE WHEN k = 26 * 2 * 3 AND rated = k THEN 'pass' ELSE 'fail' END,
  rated, 156, 'All-cause age-adjusted rate for Black and White, both sexes and each sex, every year 1999-2024'
FROM (SELECT COUNT(*) AS k, COUNT(age_adjusted_rate) AS rated FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE year <= 2024 AND cause_113 = 'All causes' AND hispanic_origin = 'All origins' AND race IN ('Black or African American', 'White'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_origin_parts_sum',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'All-cause deaths by Hispanic origin must add up to All origins (groups with no suppressed part)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, race, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE cause_113 = 'All causes' GROUP BY year, race, sex HAVING COUNT(*) FILTER (WHERE is_suppressed) = 0 AND SUM(deaths) FILTER (WHERE hispanic_origin = 'All origins') <> SUM(deaths) FILTER (WHERE hispanic_origin <> 'All origins')));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_rate_range',
  CASE WHEN lo > 0 AND hi < 3000 THEN 'pass' ELSE 'fail' END,
  hi, 3000, 'All-cause age-adjusted rates between 0 and 3000 per 100,000'
FROM (SELECT MIN(age_adjusted_rate) AS lo, MAX(age_adjusted_rate) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE cause_113 = 'All causes');

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_black_male_1999_anchor',
  CASE WHEN v = 1449.4 THEN 'pass' ELSE 'fail' END,
  v, 1449.4, 'Age-adjusted rate, non-Hispanic Black males 1999, as CDC WONDER publishes it'
FROM (SELECT MAX(age_adjusted_rate) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE year = 1999 AND cause_113 = 'All causes' AND hispanic_origin = 'Not Hispanic or Latino' AND race = 'Black or African American' AND sex = 'Male');

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_race_sex', 'T7_causes_per_year',
  CASE WHEN lo >= 100 THEN 'pass' ELSE 'fail' END,
  lo, 100, 'Each year carries at least 100 causes for White females, all origins'
FROM (SELECT MIN(k) AS lo FROM (SELECT year, COUNT(*) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_race_sex', allow_moved_paths := true) WHERE race = 'White' AND sex = 'Female' AND hispanic_origin = 'All origins' GROUP BY year));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nchs_death_rates_life_expectancy
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T2_row_count',
  CASE WHEN n >= 1071 THEN 'pass' ELSE 'fail' END,
  n, 1071, 'Expected at least 1071 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true) WHERE year IS NULL OR race IS NULL OR sex IS NULL);

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, race, sex)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, race, sex FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T7_year_range',
  CASE WHEN lo = 1900 AND hi = 2018 AND k = 119 THEN 'pass' ELSE 'fail' END,
  k, 119, 'Closed series 1900-2018 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T7_all_races_2018_anchor',
  CASE WHEN v = 723.6 THEN 'pass' ELSE 'fail' END,
  v, 723.6, '2018 all-race, both-sex age-adjusted death rate published by NCHS'
FROM (SELECT MAX(age_adjusted_death_rate) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true) WHERE year = 2018 AND race = 'All Races' AND sex = 'Both Sexes');

INSERT INTO dq_results
SELECT 'health', 'nchs_death_rates_life_expectancy', 'T7_black_male_1993_anchor',
  CASE WHEN v = 1631.1 THEN 'pass' ELSE 'fail' END,
  v, 1631.1, '1993 Black male age-adjusted death rate as published'
FROM (SELECT MAX(age_adjusted_death_rate) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/nchs_death_rates_life_expectancy', allow_moved_paths := true) WHERE year = 1993 AND race = 'Black' AND sex = 'Male');

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) WHERE year IS NULL OR cause_113 IS NULL OR age_group IS NULL OR (icd_codes IS NULL AND cause_113 <> 'All other diseases (Residual)') OR hierarchy_level IS NULL OR is_rankable IS NULL OR is_suppressed IS NULL OR (population IS NULL AND age_group <> 'Not Stated'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, cause_113, icd_codes, age_group)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, cause_113, icd_codes, age_group FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_suppression_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'deaths must be NULL exactly when suppressed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) WHERE is_suppressed <> (deaths IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 from D76/D77, 2018 onward from D158/D157'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database IN ('D76', 'D77')));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_age_groups_present',
  CASE WHEN k >= 10 AND young > 0 AND old > 0 THEN 'pass' ELSE 'fail' END,
  k, 11, 'Ten-year age groups including infants and 85+'
FROM (SELECT COUNT(DISTINCT age_group) AS k, COUNT(*) FILTER (WHERE age_group LIKE '< 1%') AS young, COUNT(*) FILTER (WHERE age_group LIKE '85+%') AS old FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_age_sum_within_total',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Sum of age-group deaths must not exceed the all-age total of cdc_wonder_deaths_by_113_cause'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT a.year, a.icd_codes, SUM(a.deaths) AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) a GROUP BY a.year, a.cause_113, a.icd_codes) x
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause', allow_moved_paths := true) t ON t.year = x.year AND t.icd_codes = x.icd_codes AND t.deaths IS NOT NULL
  WHERE x.s > t.deaths);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_113_cause_age', 'T7_drowning_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Accidental drowning and submersion (W65-W74) has age-specific deaths in 2020'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_113_cause_age', allow_moved_paths := true) WHERE year = 2020 AND icd_codes = 'W65-W74');

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_wonder_deaths_by_pregnancy_category
-- (categories O00-O07, underlying and any-mention counts)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T2_row_count',
  CASE WHEN n >= 200 THEN 'pass' ELSE 'fail' END,
  n, 200, 'Expected at least 200 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true))
    WHERE approx_unique <= 1
      -- crude_rate: causes this rare round to 0.0 per 100,000 wherever CDC publishes a rate
      AND column_name NOT IN ('type', 'crude_rate')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) WHERE year IS NULL OR cause_basis IS NULL OR icd_category IS NULL OR category_name IS NULL OR is_suppressed IS NULL OR population IS NULL);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, cause_basis, icd_category)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, cause_basis, icd_category FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_suppression_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'deaths must be NULL exactly when suppressed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) WHERE is_suppressed <> (deaths IS NULL));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 from D76/D77, 2018 onward from D158/D157'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database IN ('D76', 'D77')));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_o00_any_mention_2014_2019',
  CASE WHEN n = 106 THEN 'pass' ELSE 'fail' END,
  n, 106, 'Any-mention ectopic pregnancy deaths 2014-2019'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) WHERE icd_category = 'O00' AND cause_basis = 'any_mention' AND year BETWEEN 2014 AND 2019);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_o00_underlying_2020_2024',
  CASE WHEN n = 136 THEN 'pass' ELSE 'fail' END,
  n, 136, 'Underlying-cause ectopic pregnancy deaths 2020-2024'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) WHERE icd_category = 'O00' AND cause_basis = 'underlying' AND year BETWEEN 2020 AND 2024);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_deaths_by_pregnancy_category', 'T7_underlying_within_any_mention',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Category-years where underlying deaths exceed any-mention deaths'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) u JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_deaths_by_pregnancy_category', allow_moved_paths := true) a ON u.year = a.year AND u.icd_category = a.icd_category AND u.cause_basis = 'underlying' AND a.cause_basis = 'any_mention' WHERE u.deaths > a.deaths);

-- ─────────────────────────────────────────────────────────────
-- TABLE: cdc_wonder_drug_overdose_deaths_by_drug_class
-- (9 drug classes per year, 1999 onward)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T2_row_count',
  CASE WHEN n >= 234 THEN 'pass' ELSE 'fail' END,
  n, 234, 'At least 9 classes x 26 years'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) ORDER BY year, drug_class LIMIT 3;

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key or required values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) WHERE year IS NULL OR drug_class IS NULL OR deaths IS NULL OR population IS NULL OR age_adjusted_rate IS NULL OR (icd_codes IS NULL) <> (drug_class = 'All drug overdose deaths'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, drug_class)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, drug_class FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_year_range',
  CASE WHEN lo = 1999 AND hi >= 2024 AND k = hi - lo + 1 THEN 'pass' ELSE 'fail' END,
  k, 26, 'Years 1999 through at least 2024 with no gap'
FROM (SELECT MIN(year) AS lo, MAX(year) AS hi, COUNT(DISTINCT year) AS k FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_classes_per_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years without all 9 drug classes'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) GROUP BY year HAVING COUNT(DISTINCT drug_class) <> 9));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_database_by_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years through 2017 from D77, 2018 onward from D157'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) WHERE (year < 2018) <> (wonder_database = 'D77'));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_class_within_total',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Drug-class rows not below that year total of overdose deaths'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) c JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) t ON c.year = t.year AND t.drug_class = 'All drug overdose deaths' AND c.drug_class <> t.drug_class WHERE c.deaths >= t.deaths);

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_t404_anchor',
  CASE WHEN n = 71331 THEN 'pass' ELSE 'fail' END,
  n, 71331, 'T40.4 overdose deaths, 1999 (730) plus 2021 (70,601), as published by NCHS'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) WHERE drug_class = 'Synthetic opioids other than methadone' AND year IN (1999, 2021));

INSERT INTO dq_results
SELECT 'health', 'cdc_wonder_drug_overdose_deaths_by_drug_class', 'T7_total_anchor',
  CASE WHEN n = 123548 THEN 'pass' ELSE 'fail' END,
  n, 123548, 'All drug overdose deaths, 1999 (16,849) plus 2021 (106,699), as published by NCHS'
FROM (SELECT SUM(deaths) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/cdc_wonder_drug_overdose_deaths_by_drug_class', allow_moved_paths := true) WHERE drug_class = 'All drug overdose deaths' AND year IN (1999, 2021));

-- ─────────────────────────────────────────────────────────────
-- TABLE: neiss_injuries
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T1_existence', CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true));

-- A DQ run covers the current year and one prior year; each NEISS year holds 300k+ cases.
INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T2_row_count', CASE WHEN n >= 300000 THEN 'pass' ELSE 'fail' END, n, 300000,
  'At least one full NEISS year (300k+ cases)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols. Optional codes (other_race, other_diagnosis*, body_part_2, diagnosis_2) are blank
-- in most cases but are not null in every year, so a fully-null column is a real parse problem.
INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')
  )
);

-- T6: required columns carry no nulls
INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T6_required_not_null', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'cpsc_case_number, treatment_date, stratum, psu, weight, year are never null'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true)
      WHERE cpsc_case_number IS NULL OR treatment_date IS NULL OR stratum IS NULL OR psu IS NULL OR weight IS NULL OR year IS NULL);

-- T7: year column matches the treatment date; weight positive; stratum is a known design value;
-- the weighted national estimate of ED-treated consumer-product injuries is in the millions.
INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T7_value_ranges',
  CASE WHEN bad_year = 0 AND bad_weight = 0 AND bad_stratum = 0 AND est_millions BETWEEN 5 AND 20 THEN 'pass' ELSE 'fail' END,
  bad_year + bad_weight + bad_stratum, 0,
  'year = year(treatment_date); weight > 0; stratum in S/M/L/V/C; weighted estimate of the newest year ' || CAST(round(est_millions, 1) AS VARCHAR) || ' million (expect 5-20)'
FROM (SELECT
  COUNT(*) FILTER (WHERE year <> year(treatment_date)) AS bad_year,
  COUNT(*) FILTER (WHERE weight <= 0) AS bad_weight,
  COUNT(*) FILTER (WHERE stratum NOT IN ('S','M','L','V','C')) AS bad_stratum,
  SUM(weight) FILTER (WHERE year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true))) / 1e6 AS est_millions
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true));

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'neiss_injuries', 'T8_pk_duplicates', CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'cpsc_case_number is unique'
FROM (SELECT COUNT(*) AS n FROM (SELECT cpsc_case_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/neiss_injuries', allow_moved_paths := true)
      GROUP BY cpsc_case_number HAVING COUNT(*) > 1));


-- ─────────────────────────────────────────────────────────────
-- TABLE: hospital_locations (new 30 Dec 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value (method is one constant string by design)
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL hospital_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true) WHERE hospital_id IS NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate hospital_id values'
FROM (SELECT COUNT(*) AS n FROM (SELECT hospital_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true) GROUP BY hospital_id HAVING COUNT(*) > 1));

-- T7: coverage — HIFLD lists open hospitals in every state; 50 is a floor
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T7_state_coverage',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Distinct states with hospitals'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true));

-- T9: coordinates inside the US footprint (Guam/CNMI/American Samoa/Palau included)
INSERT INTO dq_results
SELECT 'health', 'hospital_locations', 'T9_coordinates_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with latitude outside -15..72 or longitude outside -180..180'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_locations', allow_moved_paths := true)
  WHERE latitude NOT BETWEEN -15 AND 72 OR longitude NOT BETWEEN -180 AND 180
);


-- ─────────────────────────────────────────────────────────────
-- TABLE: hospital_access_by_county (new 30 Dec 2026)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Expected at least 3000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value (method is one constant string by design)
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'method')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true) WHERE county_fips IS NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate county_fips values'
FROM (SELECT COUNT(*) AS n FROM (SELECT county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true) GROUP BY county_fips HAVING COUNT(*) > 1));

-- T7: expected-value ranges — distances are non-negative, below 1,500 miles, and percent
-- columns are 0..100 and monotone (over 50 miles implies over 25 implies over 10)
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T7_value_ranges',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with out-of-range or non-monotone distance values'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true)
  WHERE mean_miles_to_acute_hospital < 0 OR mean_miles_to_acute_hospital > 1500
     OR mean_miles_to_any_hospital > mean_miles_to_acute_hospital + 0.01
     OR pct_pop_over_10_miles_from_acute NOT BETWEEN 0 AND 100
     OR pct_pop_over_25_miles_from_acute > pct_pop_over_10_miles_from_acute
     OR pct_pop_over_50_miles_from_acute > pct_pop_over_25_miles_from_acute
);

-- T9: sanity against a known fact — a dense metro county has a short distance and a large
-- empty Western county a long one (Cook IL mean under 5 miles; Loving TX over 25 miles)
INSERT INTO dq_results
SELECT 'health', 'hospital_access_by_county', 'T9_known_counties',
  CASE WHEN ok = 2 THEN 'pass' ELSE 'fail' END,
  ok, 2, 'Cook IL mean < 5 mi and Loving TX mean > 25 mi'
FROM (
  SELECT COUNT(*) AS ok
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/health/hospital_access_by_county', allow_moved_paths := true)
  WHERE (county_fips = '17031' AND mean_miles_to_acute_hospital < 5)
     OR (county_fips = '48301' AND mean_miles_to_acute_hospital > 25)
);
