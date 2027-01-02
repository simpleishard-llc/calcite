-- dq-lookback: 1
-- ============================================================================
-- Data Quality Script: banking schema
-- Sources: FDIC BankFind Suite (institutions, locations, history, failures,
--          sod, financials, summary), CFPB Consumer Complaint Database
--          (consumer_complaints), Federal Reserve Board bulk CSV
--          (enforcement_actions), NCUA 5300 Call Report zips (credit union tables)
-- Tables: 10 Iceberg tables
-- ============================================================================

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_region='auto';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';

CREATE TEMP TABLE dq_results(
  schema    VARCHAR,
  tbl       VARCHAR,
  test      VARCHAR,
  status    VARCHAR,
  value     DOUBLE,
  threshold DOUBLE,
  detail    VARCHAR
);

-- ============================================================================
-- institutions (FDIC-insured entities snapshot; ~27,836 rows; partition: type)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'row_count',
  CASE WHEN n < 20000 THEN 'fail' ELSE 'pass' END,
  n, 20000, 'FDIC confirmed ~27,836 institutions total (active and inactive, snapshot table)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

-- T6: pk_nulls (cert NOT NULL)
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL cert'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true)
  WHERE cert IS NULL
);

-- T7: active status includes both true and false (snapshot covers both live and closed institutions)
INSERT INTO dq_results
SELECT 'banking', 'institutions', 'expected_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'warn' END,
  n, 2, 'distinct active values; a moment where every institution is active would be surprising but not necessarily wrong'
FROM (SELECT COUNT(DISTINCT active) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/institutions', allow_moved_paths := true));

-- ============================================================================
-- locations (branch/office snapshot; ~70K+ rows nationwide; partition: type)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'locations', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'banking', 'locations', 'row_count',
  CASE WHEN n < 70000 THEN 'fail' ELSE 'pass' END,
  n, 70000, 'FDIC nationwide branch count (California alone was 5,548)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'locations', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'locations', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

-- T6: pk_nulls (uninum NOT NULL)
INSERT INTO dq_results
SELECT 'banking', 'locations', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL uninum'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/locations', allow_moved_paths := true)
  WHERE uninum IS NULL
);

-- ============================================================================
-- history (structure-change events; branch open/close/merger; partitions: type, year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'history', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true));

-- T2: row_count. Year-partitioned; a single year's count varies widely (1934 has far fewer
-- events than a modern year). 1000 is a conservative per-partition floor, not a full-table
-- expectation — the DQ window will typically hold one or a few recent years' worth of events.
INSERT INTO dq_results
SELECT 'banking', 'history', 'row_count',
  CASE WHEN n < 1000 THEN 'fail' ELSE 'pass' END,
  n, 1000, 'conservative per-partition floor (year-partitioned; older years are naturally sparser than recent ones)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'history', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'history', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')
);

-- T6: pk_nulls (transnum NOT NULL)
INSERT INTO dq_results
SELECT 'banking', 'history', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL transnum'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true)
  WHERE transnum IS NULL
);

-- T7: changecode_label has multiple distinct non-null values (open/close/merger event types)
INSERT INTO dq_results
SELECT 'banking', 'history', 'expected_values',
  CASE WHEN n < 2 THEN 'warn' ELSE 'pass' END,
  n, 2, 'distinct non-null changecode_label values'
FROM (
  SELECT COUNT(DISTINCT changecode_label) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/history', allow_moved_paths := true)
  WHERE changecode_label IS NOT NULL
);

-- ============================================================================
-- failures (bank failure resolutions; ~4,115 total since 1934; partitions: type, year)
-- ============================================================================

-- T1: existence. Full-table COUNT(*), no year filter, so the check reflects overall table
-- health rather than one year's slice. A genuinely quiet multi-year stretch is not expected
-- to zero out the whole table, but 'warn' (not 'fail') on zero avoids over-alarming on the
-- same sparse-year condition T2 is built to tolerate.
INSERT INTO dq_results
SELECT 'banking', 'failures', 'existence',
  CASE WHEN n = 0 THEN 'warn' ELSE 'pass' END,
  n, 1, 'row count across all years'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true));

-- T2: row_count. Failures are naturally sparse — some years have zero failures nationwide,
-- a legitimately correct outcome in calm banking periods, not a defect. 'warn' not 'fail' on
-- a low count so a genuine quiet stretch doesn't page anyone.
INSERT INTO dq_results
SELECT 'banking', 'failures', 'row_count',
  CASE WHEN n < 1 THEN 'warn' ELSE 'pass' END,
  n, 1, 'failures are naturally sparse per year; a zero-failure window is a legitimate outcome in calm banking periods'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'failures', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'failures', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'transaction_type')
);

-- T6: pk_nulls (fail_date, institution_name NOT NULL; id is null for a failure known
-- only from the Failed Bank List)
INSERT INTO dq_results
SELECT 'banking', 'failures', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL fail_date or institution_name'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true)
  WHERE fail_date IS NULL OR institution_name IS NULL
);

-- T7: list_duplicates. A list-only row (null id) must not repeat a failure the API
-- also returned for the same bank in the same year.
INSERT INTO dq_results
SELECT 'banking', 'failures', 'list_duplicates',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'cert+year present both with and without an API id, or repeated among list-only rows'
FROM (
  SELECT COUNT(*) AS n
  FROM (
    SELECT cert, year
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true)
    GROUP BY cert, year
    HAVING COUNT(*) FILTER (WHERE id IS NULL) > 0 AND COUNT(*) > 1
  )
);

-- T8: transaction_type. Every row is a failure or an assistance transaction.
INSERT INTO dq_results
SELECT 'banking', 'failures', 'transaction_type',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'transaction_type NULL or not FAILURE/ASSISTANCE'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true)
  WHERE transaction_type IS NULL OR transaction_type NOT IN ('FAILURE', 'ASSISTANCE')
);

-- T9: acquirer_sentinel. A missing acquirer is NULL, not the API's '0'.
INSERT INTO dq_results
SELECT 'banking', 'failures', 'acquirer_sentinel',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'acquirer name, city or state equals 0'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/failures', allow_moved_paths := true)
  WHERE acquirer_name = '0' OR acquirer_city = '0' OR acquirer_state_abbr = '0'
);

-- ============================================================================
-- enforcement_actions (Federal Reserve enforcement actions; ~2,893 rows since
-- 1989, full-history bulk CSV refetched each cycle; partition: type only)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count across full history'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true));

-- T2: row_count. Not year-windowed — one fetch is the Fed's entire published history,
-- so a low count is a real defect (parse failure or a truncated fetch), not a sparse
-- period like failures'.
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'row_count',
  CASE WHEN n < 1000 THEN 'fail' ELSE 'pass' END,
  n, 1000, 'full-history bulk file; ~2,893 rows observed as of 2026-09'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

-- T6: pk_nulls (effective_date NOT NULL; no single-column PK exists in the source —
-- effective_date + banking_organization is not unique, see table comment)
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL effective_date'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true)
  WHERE effective_date IS NULL
);

-- T7: action_type has multiple distinct non-null values (real variety of enforcement
-- action types, not a parse artifact collapsing everything into one label)
INSERT INTO dq_results
SELECT 'banking', 'enforcement_actions', 'action_type_variety',
  CASE WHEN n < 2 THEN 'fail' ELSE 'pass' END,
  n, 2, 'distinct non-null action_type values'
FROM (
  SELECT COUNT(DISTINCT action_type) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/enforcement_actions', allow_moved_paths := true)
  WHERE action_type IS NOT NULL AND action_type != ''
);

-- ============================================================================
-- sod (Summary of Deposits; one row per branch per annual survey; partitions: type, year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'sod', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true));

-- T2: row_count. No confirmed per-year SOD row count at DQ-script authoring time; 1000 is a
-- conservative floor pending real data — tighten once an actual annual SOD load count is observed.
INSERT INTO dq_results
SELECT 'banking', 'sod', 'row_count',
  CASE WHEN n < 1000 THEN 'fail' ELSE 'pass' END,
  n, 1000, 'conservative per-partition floor pending observed real data (unconfirmed)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'sod', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'sod', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')
);

-- T6: pk_nulls (uninum NOT NULL). uninum is unique per year, not a global PK across years.
INSERT INTO dq_results
SELECT 'banking', 'sod', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL uninum'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/sod', allow_moved_paths := true)
  WHERE uninum IS NULL
);

-- ============================================================================
-- financials (quarterly call report; composite grain cert+repdte; partitions: type, year;
-- dqRowLimit-capped)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'financials', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true));

-- T2: row_count. dqRowLimit caps the fetch at an exact value TBD by the schema YAML; 500 is a
-- conservative floor that holds regardless of the exact cap chosen.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'row_count',
  CASE WHEN n < 500 THEN 'fail' ELSE 'pass' END,
  n, 500, 'conservative floor below the dqRowLimit cap (exact cap value set in the schema YAML)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'financials', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'financials', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')
);

-- T6: pk_nulls. No single-column PK — the grain is composite (cert, repdte) — so check the
-- leading key component, cert, for NOT NULL instead of a synthetic single-column PK.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL cert (composite grain is cert+repdte; no single-column PK)'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
  WHERE cert IS NULL
);

-- T7: CRE loan / total risk-based capital fields are genuinely populated for at least some
-- banks in the sample (only banks with CRE exposure report LNRENRES/LNRECONS/LNREMULT; RBC
-- is a near-universal post-Basel-III field). Warns, not fails, since a narrow DQ sample
-- window could genuinely miss every CRE-exposed bank.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'cre_rbc_fields_populated',
  CASE WHEN n_cre = 0 OR n_rbc = 0 THEN 'warn' ELSE 'pass' END,
  n_cre, 1, 'rows with a non-null CRE loan field (n_cre) and total_risk_based_capital (n_rbc=' || n_rbc || ')'
FROM (
  SELECT
    COUNT(*) FILTER (WHERE cre_nonfarm_nonresidential_thousands IS NOT NULL
                         OR cre_construction_land_dev_thousands IS NOT NULL
                         OR cre_multifamily_thousands IS NOT NULL) AS n_cre,
    COUNT(*) FILTER (WHERE total_risk_based_capital_thousands IS NOT NULL) AS n_rbc
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
);

-- T8: loan/deposit columns are populated on (nearly) every row. LNCON/LNAG have a small
-- real null population (LNAG larger in 2010-2011), so only the near-universal items are held
-- to a threshold; each category must still be present on at least some rows.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'loan_fields_populated',
  CASE WHEN n_core_null > n * 0.01 OR n_cat = 0 OR n_con = 0 OR n_ag = 0 THEN 'fail' ELSE 'pass' END,
  n_core_null, 0, 'rows missing a core loan/deposit field, of ' || n
FROM (
  SELECT COUNT(*) AS n,
    COUNT(*) FILTER (WHERE total_deposits_thousands IS NULL
                        OR net_loans_and_leases_thousands IS NULL
                        OR total_loans_and_leases_thousands IS NULL
                        OR real_estate_loans_thousands IS NULL
                        OR commercial_industrial_loans_thousands IS NULL) AS n_core_null,
    COUNT(*) FILTER (WHERE commercial_industrial_loans_thousands > 0) AS n_cat,
    COUNT(*) FILTER (WHERE consumer_loans_thousands > 0) AS n_con,
    COUNT(*) FILTER (WHERE agricultural_loans_thousands > 0) AS n_ag
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
);

-- Domestic deposits never exceed total deposits. Net loans exceed gross loans only where the
-- source reports a negative loan-loss allowance, so more than 0.1% of rows indicates swapped or
-- mismapped columns.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'loan_deposit_ordering',
  CASE WHEN dep > 0 OR net > 0.001 * total THEN 'fail' ELSE 'pass' END,
  dep + net, 0, 'rows with domestic deposits > total deposits, plus rows with net loans > total loans (allowed up to 0.1% of rows)'
FROM (
  SELECT COUNT(*) AS total,
    COUNT(*) FILTER (WHERE net_loans_and_leases_thousands > total_loans_and_leases_thousands) AS net,
    COUNT(*) FILTER (WHERE domestic_deposits_thousands > total_deposits_thousands) AS dep
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
);

-- T10: auto-loan items are populated from 2011 and net charge-offs equal charge-offs less
-- recoveries (NTAUTO = DRAUTO - CRAUTO) on the bulk of rows.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'auto_loan_fields',
  CASE WHEN n_auto = 0 OR n_pre > 0 OR n_bad > n_auto * 0.01 THEN 'fail' ELSE 'pass' END,
  n_bad, 0, 'rows where net charge-offs != charge-offs - recoveries, of ' || n_auto || ' with auto loans; pre-2011 rows with auto data: ' || n_pre
FROM (
  SELECT COUNT(*) FILTER (WHERE auto_loans_thousands > 0) AS n_auto,
    COUNT(*) FILTER (WHERE repdte < DATE '2011-01-01' AND auto_loans_thousands IS NOT NULL) AS n_pre,
    COUNT(*) FILTER (WHERE auto_net_charge_offs_ytd_thousands IS NOT NULL
                       AND auto_net_charge_offs_ytd_thousands
                           <> auto_charge_offs_ytd_thousands - auto_recoveries_ytd_thousands) AS n_bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
);

-- T11: deposit composition columns are populated. Report dates from 1995 on, where these items
-- are near-universal. Retirement accounts are reported from 2006-06-30. The institution-reported
-- uninsured figure is null for most smaller banks in some years (2017 to mid-2019), so it is
-- only required to be present on some rows.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'deposit_composition_populated',
  CASE WHEN n_null > n * 0.01 OR n_ret_null > n_ret * 0.01 OR n_ni = 0 OR n_unins = 0
            OR n_una = 0 OR n_bro = 0 THEN 'fail' ELSE 'pass' END,
  n_null, 0, 'rows missing a deposit composition field, of ' || n || '; retirement missing ' || n_ret_null || ' of ' || n_ret
FROM (
  SELECT COUNT(*) AS n,
    COUNT(*) FILTER (WHERE noninterest_bearing_deposits_thousands IS NULL
                        OR interest_bearing_deposits_thousands IS NULL
                        OR insured_deposits_thousands IS NULL
                        OR uninsured_deposits_thousands IS NULL
                        OR brokered_deposits_thousands IS NULL
                        OR deposit_accounts_within_limit_thousands IS NULL
                        OR deposit_accounts_over_limit_thousands IS NULL) AS n_null,
    COUNT(*) FILTER (WHERE repdte >= DATE '2006-06-30') AS n_ret,
    COUNT(*) FILTER (WHERE repdte >= DATE '2006-06-30'
                       AND (retirement_accounts_within_limit_thousands IS NULL
                         OR retirement_accounts_over_limit_thousands IS NULL)) AS n_ret_null,
    COUNT(*) FILTER (WHERE noninterest_bearing_deposits_thousands > 0) AS n_ni,
    COUNT(*) FILTER (WHERE uninsured_deposits_thousands > 0) AS n_unins,
    COUNT(*) FILTER (WHERE reported_uninsured_deposits_thousands > 0) AS n_una,
    COUNT(*) FILTER (WHERE brokered_deposits_thousands > 0) AS n_bro
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
  WHERE repdte >= DATE '1995-01-01'
);

-- T12: deposit composition identities, which catch a swapped or mismapped field. From 1995:
-- noninterest-bearing + interest-bearing = domestic deposits, and the four account-size amounts
-- = insured + uninsured. A few source rows differ, so each fails only above 1% of rows.
INSERT INTO dq_results
SELECT 'banking', 'financials', 'deposit_composition_identities',
  CASE WHEN n_split > n * 0.01 OR n_size > n * 0.01 THEN 'fail' ELSE 'pass' END,
  n_split + n_size, 0, 'split mismatches ' || n_split || ', account-size mismatches ' || n_size || ', of ' || n
FROM (
  SELECT COUNT(*) AS n,
    COUNT(*) FILTER (WHERE ABS(noninterest_bearing_deposits_thousands
        + interest_bearing_deposits_thousands - domestic_deposits_thousands) > 2) AS n_split,
    COUNT(*) FILTER (WHERE ABS(deposit_accounts_within_limit_thousands
        + deposit_accounts_over_limit_thousands
        + COALESCE(retirement_accounts_within_limit_thousands, 0)
        + COALESCE(retirement_accounts_over_limit_thousands, 0)
        - insured_deposits_thousands - uninsured_deposits_thousands) > 2) AS n_size
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/financials', allow_moved_paths := true)
  WHERE repdte >= DATE '1995-01-01'
);

-- ============================================================================
-- summary (industry-wide rollup, ~8,107 rows; grain year x state, state_abbr nullable for
-- nationwide row; partitions: type, year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'summary', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true));

-- T2: row_count. No confirmed per-year row count at DQ-script authoring time (grain is
-- year x state plus one nationwide row); 10 is a conservative floor pending real data.
INSERT INTO dq_results
SELECT 'banking', 'summary', 'row_count',
  CASE WHEN n < 10 THEN 'fail' ELSE 'pass' END,
  n, 10, 'conservative per-partition floor pending observed real data (unconfirmed)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols. state_abbr IS NULL rows are expected (nationwide rollups), but T4 only
-- flags columns that are ENTIRELY null, so a partially-null state_abbr column is never flagged
-- here and needs no special exclusion.
INSERT INTO dq_results
SELECT 'banking', 'summary', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'summary', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')
);

-- T6: pk_nulls. Grain is year x state_abbr x charter_class; nationwide rollups are state_abbr
-- 'US' and 'USA', so every key column must be non-null.
INSERT INTO dq_results
SELECT 'banking', 'summary', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL year, state_abbr or charter_class'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true)
  WHERE year IS NULL OR state_abbr IS NULL OR charter_class IS NULL
);

-- T7: pk_dupes. One row per (year, state_abbr, charter_class).
INSERT INTO dq_results
SELECT 'banking', 'summary', 'pk_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'duplicate (year, state_abbr, charter_class) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT year, state_abbr, charter_class
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/summary', allow_moved_paths := true)
    GROUP BY 1, 2, 3 HAVING COUNT(*) > 1
  )
);

-- ============================================================================
-- consumer_complaints (CFPB complaints scoped to 5 bank-relevant products; huge source volume
-- (17.2M total unfiltered); partitions: type, year, state, product; dqRowLimit-capped)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true));

-- T2: row_count. dqRowLimit caps the fetch; 100 is a conservative floor that holds regardless
-- of the exact cap chosen.
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'row_count',
  CASE WHEN n < 100 THEN 'fail' ELSE 'pass' END,
  n, 100, 'conservative floor below the dqRowLimit cap (exact cap value set in the schema YAML)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols. has_narrative is excluded from T4 and T5: CFPB no longer publishes it, so
-- a fresh fetch holds NULL.
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'state_abbr', 'product', 'has_narrative')
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'state_abbr', 'product', 'has_narrative')
);

-- T6: pk_nulls (complaint_id NOT NULL)
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL complaint_id'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true)
  WHERE complaint_id IS NULL
);

-- T7: product scoped to the 5 bank-relevant categories (checking/savings, mortgage, credit
-- card, money transfer, debt collection) — excludes credit-reporting/student-loan complaints
INSERT INTO dq_results
SELECT 'banking', 'consumer_complaints', 'expected_values',
  CASE WHEN n < 5 THEN 'warn' ELSE 'pass' END,
  n, 5, 'distinct product values (expect the 5 scoped bank-relevant categories)'
FROM (SELECT COUNT(DISTINCT product) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/consumer_complaints', allow_moved_paths := true));

-- ============================================================================
-- ncua_branch_locations (NCUA credit union branches; quarterly from 2010-09)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true));

-- T2: row_count. ~19,000-23,000 sites per quarter, 64 quarters from 2010-09 to 2026-06.
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'row_count',
  CASE WHEN n < 1200000 THEN 'fail' ELSE 'pass' END,
  n, 1200000, 'Expected >=1,200,000 rows across the quarterly cycles from 2010-09'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'cycle')
);

-- T6: pk_nulls (cycle, cu_number, site_id)
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL cycle, cu_number, or site_id rows'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true)
  WHERE cycle IS NULL OR cu_number IS NULL OR site_id IS NULL
);

-- T6b: pk_dupes (cycle, cu_number, site_id) — site_id alone is scoped per credit union,
-- not globally unique, so cu_number is part of the real key.
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'pk_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Duplicate (cycle, cu_number, site_id) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT cycle, cu_number, site_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true)
    GROUP BY cycle, cu_number, site_id HAVING COUNT(*) > 1
  )
);

-- T7: cycle_count. 64 quarters are published from 2010-09 to 2026-06.
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'cycle_count',
  CASE WHEN n < 64 THEN 'fail' ELSE 'pass' END,
  n, 64, 'Distinct cycle values present (every quarter from 2010-09)'
FROM (SELECT COUNT(DISTINCT cycle) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true));

-- T8: encoding. No replacement characters in the text columns.
INSERT INTO dq_results
SELECT 'banking', 'ncua_branch_locations', 'replacement_chars',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Rows with U+FFFD in a text column'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_branch_locations', allow_moved_paths := true)
  WHERE contains(concat_ws('|', cu_name, site_name, address, city, county_name), chr(65533))
);

-- ============================================================================
-- cra_small_business_lending (FFIEC CRA aggregate A1-1 - small biz originations
-- by county/tract/income group; partitions: type, year; ~29 years 1996-2024)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true));

-- T2: row_count. A recent year holds ~100K A1-1 records (activity year 2024:
-- 100,498 rows across ~3,100 counties x ~14 MFI buckets x tract level plus
-- county/MSA totals); earlier years are sparser. 25K is a conservative
-- per-partition floor that older years (1996-2004, smaller CRA reporter
-- universe) can also clear.
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'row_count',
  CASE WHEN n < 25000 THEN 'fail' ELSE 'pass' END,
  n, 25000, 'Expected >=25,000 rows per year (year-partitioned; production spans 1996-2024)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
);

-- T5: all_same_value — activity_year is genuinely constant within any single-year
-- partition, so exclude it (real constant, not a defect). Same for the two
-- source-constant discriminators loan_type=4 (Small Business) and
-- action_taken_type=1 (Originations), which A1-1's spec fixes for every row.
-- split_county is also excluded: per the FFIEC spec it is 'Y' only for a county
-- newly split by an OMB MSA/MD boundary change that year — most years have zero
-- such counties, so a single-year DQ window legitimately seeing only 'N' is
-- expected, not evidence of a broken feed (confirmed: activity year 2024 has
-- 96,798 'N' rows and 0 'Y' rows).
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'activity_year', 'split_county')
);

-- T6: pk_nulls. No single-column PK, but every row below the MSA/MD-total grain
-- must at minimum name a state FIPS. report_level='210' rows are MSA/MD totals,
-- which by the FFIEC spec span multiple states/counties and so correctly carry
-- blank state/county (confirmed: all 417 NULL-state_fips rows in activity year
-- 2024 are report_level=210) — excluded here rather than treated as a defect.
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL state_fips outside MSA/MD-total (report_level=210) rows'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true)
  WHERE (state_fips IS NULL OR state_fips = '') AND report_level <> '210'
);

-- T7: report_level takes the four documented shapes (NULL for tract-x-income-group
-- rows, '100' income-group totals, '200' county totals, '210' MSA/MD totals).
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'expected_values',
  CASE WHEN n < 3 THEN 'warn' ELSE 'pass' END,
  n, 3, 'distinct non-null report_level values (expect 100 / 200 / 210)'
FROM (
  SELECT COUNT(DISTINCT report_level) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true)
  WHERE report_level IS NOT NULL AND report_level <> ''
);

-- T7b: county-total rows carry a resolvable county_fips joinable to geo.counties.
-- report_level '200' is the county-total grain; on those rows both state_fips and
-- county_code must be populated and the derived county_fips must be 5 chars.
INSERT INTO dq_results
SELECT 'banking', 'cra_small_business_lending', 'county_fips_shape',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'county-total rows (report_level=200) whose county_fips is not 5 chars'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/cra_small_business_lending', allow_moved_paths := true)
  WHERE report_level = '200' AND (county_fips IS NULL OR LENGTH(county_fips) <> 5)
);

-- ============================================================================
-- ncua_financials (NCUA 5300 Call Report; one row per credit union per quarter, 1994+)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true));

-- T2: row_count. A single year is ~17-20K rows at the current count of credit unions.
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'row_count',
  CASE WHEN n < 4000 THEN 'fail' ELSE 'pass' END,
  n, 4000, 'Expected at least one full quarter of credit unions'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'quarter', 'cycle')
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL cycle, cu_number or join_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) WHERE cycle IS NULL OR cu_number IS NULL OR join_number IS NULL);

-- T6b: pk_dupes
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'pk_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Duplicate (cycle, cu_number) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT cycle, cu_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) GROUP BY cycle, cu_number HAVING COUNT(*) > 1));

-- T6c: join_number identifies one credit union per cycle
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'join_number_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Duplicate (cycle, join_number) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT cycle, join_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) GROUP BY cycle, join_number HAVING COUNT(*) > 1));

-- T7a: every quarter since 1994-03 is present up to the latest loaded one
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'quarter_gaps',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Quarters missing between the first and last loaded cycle'
FROM (SELECT (MAX(year * 4 + quarter) - MIN(year * 4 + quarter) + 1) - COUNT(DISTINCT cycle) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true));

-- T7: June/December filings cover the whole industry (over 4,000 credit unions in every year)
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'full_quarter_coverage',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'June/December cycles with fewer than 4,000 credit unions'
FROM (SELECT COUNT(*) AS n FROM (SELECT cycle FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) WHERE quarter IN (2, 4) GROUP BY cycle HAVING COUNT(*) < 4000));

-- T7b: industry totals in the June/December cycles are in whole dollars and plausible
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'industry_totals',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'June/December cycles with total assets outside 100B-10T USD or members outside 50M-300M'
FROM (SELECT COUNT(*) AS n FROM (SELECT cycle FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) WHERE quarter IN (2, 4) GROUP BY cycle HAVING SUM(total_assets) NOT BETWEEN 100000000000 AND 10000000000000 OR SUM(members) NOT BETWEEN 50000000 AND 300000000));

-- T7c: net worth is on the form from December 2000
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'net_worth_present',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Rows from 2001 on with NULL net_worth or net_worth_ratio_pct'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) WHERE year >= 2001 AND (net_worth IS NULL OR net_worth_ratio_pct IS NULL));

-- T7d: core account columns are populated
INSERT INTO dq_results
SELECT 'banking', 'ncua_financials', 'core_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Rows with NULL total_assets, members, total_loans or total_shares_and_deposits'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_financials', allow_moved_paths := true) WHERE total_assets IS NULL OR members IS NULL OR total_loans IS NULL OR total_shares_and_deposits IS NULL);

-- ============================================================================
-- bhc_financials (Federal Reserve FR Y-9C via FFIEC NIC BHCF file; one row per bank holding company per quarter, 2000+)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true));

-- T2: row_count (one quarter holds 350 or more FR Y-9C filers)
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'row_count',
  CASE WHEN n < 350 THEN 'fail' ELSE 'pass' END,
  n, 350, 'Expected at least one full quarter of holding companies'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5: all_same_value (report_date is constant when the run covers a single quarter)
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'quarter', 'report_date')
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL rssd_id or report_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) WHERE rssd_id IS NULL OR report_date IS NULL);

-- T6b: pk_dupes
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'pk_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Duplicate (rssd_id, report_date) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT rssd_id, report_date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) GROUP BY rssd_id, report_date HAVING COUNT(*) > 1));

-- T7: Wells Fargo & Company is present with a plausible headcount and balance sheet in every loaded quarter
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'wells_fargo_values',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Quarters where Wells Fargo & Company (RSSD 1120754) is missing, has FTE outside 150k-300k, or assets outside 1T-3T USD'
FROM (SELECT COUNT(*) AS n FROM (SELECT quarter, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) GROUP BY year, quarter HAVING COUNT(*) FILTER (WHERE rssd_id = 1120754 AND full_time_equivalent_employees BETWEEN 150000 AND 300000 AND total_assets_thousands BETWEEN 1000000000 AND 3000000000) = 0));

-- T7b: income items accumulate within the year: December noninterest expense never trails the September figure
INSERT INTO dq_results
SELECT 'banking', 'bhc_financials', 'ytd_monotonic',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Holding companies whose year-to-date noninterest expense falls from September to December'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) d JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/bhc_financials', allow_moved_paths := true) s ON s.rssd_id = d.rssd_id AND s.year = d.year AND s.quarter = 3 WHERE d.quarter = 4 AND d.noninterest_expense_ytd_thousands < s.noninterest_expense_ytd_thousands * 0.95 AND s.noninterest_expense_ytd_thousands > 0);

-- ============================================================================
-- ncua_auto_loans
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'existence',
  CASE WHEN n = 0 THEN 'fail' ELSE 'pass' END,
  n, 1, 'row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'all_null_cols',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'all_same_value',
  CASE WHEN COUNT(*) > 0 THEN 'fail' ELSE 'pass' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'quarter', 'cycle')
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'pk_nulls',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'NULL cycle or cu_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true) WHERE cycle IS NULL OR cu_number IS NULL);

-- T6b: pk_dupes
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'pk_dupes',
  CASE WHEN n > 0 THEN 'fail' ELSE 'pass' END,
  n, 0, 'Duplicate (cycle, cu_number) rows'
FROM (SELECT COUNT(*) AS n FROM (SELECT cycle, cu_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true) GROUP BY cycle, cu_number HAVING COUNT(*) > 1));

-- T7: vehicle balances exist and delinquent balances never exceed the loan balance
INSERT INTO dq_results
SELECT 'banking', 'ncua_auto_loans', 'vehicle_balances',
  CASE WHEN bad > 0 OR pos < 1000 THEN 'fail' ELSE 'pass' END,
  bad, 0, 'Rows with delinquent_total above the loan balance (value) or fewer than 1,000 rows with a vehicle balance (' || pos || ')'
FROM (SELECT COUNT(*) FILTER (WHERE new_vehicle_delinquent_total > new_vehicle_loans OR used_vehicle_delinquent_total > used_vehicle_loans) AS bad,
             COUNT(*) FILTER (WHERE new_vehicle_loans > 0 OR used_vehicle_loans > 0) AS pos
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/banking/ncua_auto_loans', allow_moved_paths := true));

-- ============================================================================
-- Final results
-- ============================================================================
SELECT schema, tbl AS table_name, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;
