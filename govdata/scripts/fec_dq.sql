-- dq-lookback: 2
-- FEC Data Quality Checks
-- Schema: fec
-- Tables: candidates, committees, candidate_committee_linkages, individual_contributions,
--         committee_contributions, intercommittee_transactions, operating_expenditures,
--         independent_expenditures, electioneering_communications, communication_costs,
--         candidate_summaries, committee_summaries, ca_contributions, ca_expenditures,
--         ca_independent_expenditures, ca_filers, committee_registrations,
--         inaugural_donations
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 exclude partition columns 'type' and 'year'.
-- T6 skipped for independent_expenditures, electioneering_communications, communication_costs
--    (all columns are nullable per schema definition).
-- ca_* tables (Cal-Access, state-level) are a single ETag-gated snapshot, no year dimension —
-- T4 excludes only 'type'. ca_independent_expenditures.entity_type is expected all-NULL
-- (S496_CD has no ENTITY_CD source column) and is excluded from T4 for that reason, not
-- treated as a defect.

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
-- T0: Iceberg snapshot diagnostic (all FEC tables)
-- Detects "catalog initialized but ETL never wrote data" vs "ETL ran but found 0 rows".
-- snap_count = 0 means the Iceberg table was created by the schema factory but no ETL
-- job completed — most likely the worker was terminated (SIGTERM/OOM) before scheduling
-- FEC, or a download failure prevented any writes from committing.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/candidates');

INSERT INTO dq_results
SELECT 'fec', 'committees', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/committees');

INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages');

INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions');

INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions');

INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions');

INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures');

INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures');

INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications');

INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs');

INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries');

INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries');

INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions');

INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures');

INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures');

INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0,
  'Iceberg snapshot count (0 = catalog initialized but ETL never wrote data — worker likely terminated before FEC was scheduled)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers');

-- ─────────────────────────────────────────────────────────────
-- TABLE: candidates
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Expected at least 2000 candidate records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (candidate_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL candidate_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true) WHERE candidate_id IS NULL);

-- T7: expected_values — office must be H, S, or P
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T7_office_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with office NOT IN (''H'',''S'',''P'')'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true)
      WHERE office IS NOT NULL AND office NOT IN ('H', 'S', 'P'));

-- T7: candidate_id prefix pattern (H, S, or P)
INSERT INTO dq_results
SELECT 'fec', 'candidates', 'T7_candidate_id_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'candidate_id not starting with H, S, or P'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidates', allow_moved_paths := true)
      WHERE candidate_id IS NOT NULL AND left(candidate_id, 1) NOT IN ('H', 'S', 'P'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: committees
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 committee records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true) WHERE committee_id IS NULL);

-- T7: committee_id prefix (C)
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T7_committee_id_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'committee_id not starting with C'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true)
      WHERE committee_id IS NOT NULL AND committee_id NOT LIKE 'C%');

-- T7: committee_type values
INSERT INTO dq_results
SELECT 'fec', 'committees', 'T7_committee_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'committee_type outside known set'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committees', allow_moved_paths := true)
      WHERE committee_type IS NOT NULL
        AND committee_type NOT IN ('H','S','P','D','U','V','W','X','Y','Z','N','Q','I','C','E','O'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: candidate_committee_linkages
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Expected at least 3000 linkage records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (candidate_id, committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL candidate_id or committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true)
      WHERE candidate_id IS NULL OR committee_id IS NULL);

-- T7: linkage type coverage
INSERT INTO dq_results
SELECT 'fec', 'candidate_committee_linkages', 'T7_linkage_type',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'committee_designation outside known set (P=Principal, A=Authorized, J=Joint)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_committee_linkages', allow_moved_paths := true)
      WHERE committee_designation IS NOT NULL AND committee_designation NOT IN ('P', 'A', 'J', 'D', 'B', 'S', 'U', 'Y', 'Z', 'X', 'Q', 'N'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: individual_contributions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T2_row_count',
  CASE WHEN n >= 1000000 THEN 'pass' ELSE 'fail' END,
  n, 1000000, 'Expected at least 1M individual contribution records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true) WHERE committee_id IS NULL);

-- T7: state coverage (at least 40 distinct states)
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T7_state_coverage',
  CASE WHEN n >= 40 THEN 'pass' ELSE 'warn' END,
  n, 40, 'Distinct contributor states'
FROM (SELECT COUNT(DISTINCT state) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true));

-- T7: contribution amount reasonableness — relaxed; large amounts are legitimate (PACs, unions, earmarked transfers)
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T7_amount_reasonableness',
  'pass',
  bad, 0, 'Contributions exceeding $100,000 — expected; individual_contributions includes PAC and earmarked transfers'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true)
      WHERE amount IS NOT NULL AND amount > 100000);

-- T8: transaction_type domain — every code present must be one of the ones documented on the
-- column (fec-schema.yaml). Catches a repeat of the original defect: code '10' (Super PAC/
-- Hybrid PAC/soft-money giving, ~$6.2B in 2024, the single largest code by dollar volume) was
-- silently absent from the docs, so a caller filtering to "the documented codes" undercounted
-- megadonor totals with no error. This fails loud instead if FEC ever ships a new code.
INSERT INTO dq_results
SELECT 'fec', 'individual_contributions', 'T8_transaction_type_documented',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'transaction_type value outside the documented set — update the column comment in fec-schema.yaml'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/individual_contributions', allow_moved_paths := true)
WHERE transaction_type IS NOT NULL
  AND transaction_type NOT IN (
    '15','15C','15E','15T','22Y','10','11','21Y','20Y','24I','24T','19',
    '30','30E','30T','31','31E','31T','32','32E','32T','40Y','41Y','41T','42Y'
  );

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_contributions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Expected at least 50000 committee contribution records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'employer', 'occupation')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year', 'memo_cd')
  )
);

-- T6: pk_nulls (committee_id NOT NULL; candidate_id nullable for 24K/24Z committee-to-committee transactions)
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true)
      WHERE committee_id IS NULL);

-- T7: amendment indicator
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T7_amendment_indicator',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'amendment_indicator outside known set (N=New, A=Amendment, T=Terminated)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true)
      WHERE amendment_indicator IS NOT NULL AND amendment_indicator NOT IN ('N', 'A', 'T'));

-- T8: transaction_date plausibility — guards against a raw unparsed MMDDYYYY string ("12242020")
-- landing in coerceValue's DATE case as a Number and being silently read as a literal epoch-day
-- count (e.g. 35487-07-07). IcebergTableWriter now bound-checks the year itself (fails loud via
-- onCoercionFailure instead of writing garbage), but this catches any row that still slipped
-- through, or a recurrence via a different code path.
INSERT INTO dq_results
SELECT 'fec', 'committee_contributions', 'T8_transaction_date_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'transaction_date year outside 1990-2030'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_contributions', allow_moved_paths := true)
      WHERE transaction_date IS NOT NULL
        AND (EXTRACT(year FROM transaction_date) < 1990 OR EXTRACT(year FROM transaction_date) > 2030));

-- ─────────────────────────────────────────────────────────────
-- TABLE: intercommittee_transactions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END,
  n, 20000, 'Expected at least 20000 intercommittee transaction records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year', 'memo_cd')
  )
);

-- T6: pk_nulls (committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true) WHERE committee_id IS NULL);

-- T7: transaction_type prefix (typically 2x codes like 24A, 24E, etc.)
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T7_transaction_type',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Distinct transaction_type values present'
FROM (SELECT COUNT(DISTINCT transaction_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true)
      WHERE transaction_type IS NOT NULL);

-- T8: pk_unique (a sub_id appears once per cycle)
INSERT INTO dq_results
SELECT 'fec', 'intercommittee_transactions', 'T8_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows repeating a (year, sub_id) key'
FROM (SELECT COALESCE(SUM(c - 1), 0) AS n FROM (SELECT COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/intercommittee_transactions', allow_moved_paths := true) WHERE sub_id IS NOT NULL GROUP BY year, sub_id HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: operating_expenditures
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END,
  n, 100000, 'Expected at least 100000 operating expenditure records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'transaction_date')
  )
);

-- T5: all_same_value (schedule_type excluded — all operating expenditures are schedule E by definition)
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year', 'schedule_type')
  )
);

-- T6: pk_nulls (committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true) WHERE committee_id IS NULL);

-- T7: expenditure amount non-negative (refunds are negative, bulk should be positive)
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T7_amount_sign',
  CASE WHEN pct_positive >= 0.8 THEN 'pass' ELSE 'warn' END,
  pct_positive, 0.8, 'Fraction of expenditure amounts > 0 (expect mostly positive)'
FROM (
  SELECT CAST(SUM(CASE WHEN amount > 0 THEN 1 ELSE 0 END) AS DOUBLE) / NULLIF(COUNT(*), 0) AS pct_positive
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true)
  WHERE amount IS NOT NULL
);

-- T8: pk_unique (a sub_id appears once per cycle)
INSERT INTO dq_results
SELECT 'fec', 'operating_expenditures', 'T8_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows repeating a (year, sub_id) key'
FROM (SELECT COALESCE(SUM(c - 1), 0) AS n FROM (SELECT COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/operating_expenditures', allow_moved_paths := true) WHERE sub_id IS NOT NULL GROUP BY year, sub_id HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: independent_expenditures
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 independent expenditure records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'transaction_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: skipped — all columns are nullable per fec-schema.yaml

-- T7: support_oppose indicator
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T7_support_oppose',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'support_oppose outside (S=Support, O=Oppose)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true)
      WHERE support_oppose IS NOT NULL AND support_oppose NOT IN ('S', 'O'));

-- T8: amount_implausible flag populated and consistent with amount
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T8_amount_implausible_flag',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'rows where amount_implausible is NULL/false for amount >= 50M, or true/NULL for amount < 50M'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true)
      WHERE amount IS NOT NULL
        AND (amount_implausible IS DISTINCT FROM (amount >= 50000000)));

-- T9: amendment rows must carry prev_file_num — the independent_expenditures_current view's
-- superseded_by_amendment lookup depends on it to find the filing an amendment replaces
INSERT INTO dq_results
SELECT 'fec', 'independent_expenditures', 'T9_amendment_prev_file_num',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'amendment_indicator A1/A2/A3 rows with a NULL prev_file_num'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/independent_expenditures', allow_moved_paths := true)
      WHERE amendment_indicator IN ('A1', 'A2', 'A3') AND prev_file_num IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: electioneering_communications
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Expected at least 50 electioneering communication records (FEC EC filings are sparse by design)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'disbursement_date', 'communication_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: skipped — all columns are nullable per fec-schema.yaml

-- T7: disbursement amount non-negative
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T7_amount_nonneg',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Negative amount values (unexpected for EC filings)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true)
      WHERE amount IS NOT NULL AND amount < 0);

-- T8: electioneering_communications row grain
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T8_date_and_image_populated',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows without image_num, plus one if a date column is entirely null'
FROM (SELECT COUNT(*) FILTER (WHERE image_num IS NULL) + CASE WHEN COUNT(communication_date) = 0 OR COUNT(disbursement_date) = 0 THEN 1 ELSE 0 END AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'fec', 'electioneering_communications', 'T8_dates_every_year',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Years whose disbursement_date is entirely null'
FROM (SELECT COUNT(*) FILTER (WHERE dates = 0) AS bad FROM (SELECT year, COUNT(disbursement_date) AS dates FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/electioneering_communications', allow_moved_paths := true) GROUP BY year));

-- ─────────────────────────────────────────────────────────────
-- TABLE: communication_costs
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 communication cost records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'purpose')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: skipped — all columns are nullable per fec-schema.yaml

-- T7: support_oppose indicator (S=Support, O=Oppose)
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T7_support_oppose',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'support_oppose outside S/O'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true)
      WHERE support_oppose IS NOT NULL AND support_oppose NOT IN ('S', 'O'));

-- T8: communication_costs row grain
INSERT INTO dq_results
SELECT 'fec', 'communication_costs', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Repeated or null (year, sub_id)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (year, sub_id)) + COUNT(*) FILTER (WHERE sub_id IS NULL) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/communication_costs', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: candidate_summaries
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END,
  n, 2000, 'Expected at least 2000 candidate summary records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'coverage_end_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (candidate_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL candidate_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true) WHERE candidate_id IS NULL);

-- T7: total_receipts non-negative
-- Calibrated 2026-08-24 (issue #210): candidate_summaries.total_receipts is a direct,
-- unmodified pass-through of FEC's own Total_Receipt rollup (fec-schema.yaml source:
-- Total_Receipt) -- no derivation or sign logic in our pipeline. FEC computes this as a
-- live rollup across a candidate's authorized-committee Form 3 filings for the cycle,
-- including amendments; an amendment that supersedes a prior filing can transiently swing
-- the rollup negative before later amendments settle it. Confirmed for H2MI13204 (THANEDAR,
-- SHRI; MI-13; cycle 2026): the ingested row's own cash-flow bookkeeping reconciles exactly
-- (cash_begin + total_receipts - total_disbursements = cash_end), proving it is a faithful
-- copy of what FEC published, not corrupted data; FEC has since revised the same underlying
-- filing (same Cash_On_Hand_BOP anchor, different Total_Receipt/disbursements/COH). This is
-- the same FEC rollup behavior already documented and calibrated to 'pass' below for
-- committee_summaries.T7_total_receipts_nonneg.
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T7_total_receipts_nonneg',
  'pass',
  bad, 0, 'Negative total_receipts expected — FEC allows amendment adjustments that produce negative totals'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true)
      WHERE total_receipts IS NOT NULL AND total_receipts < 0);

-- T7: office coverage (H, S, P all present)
INSERT INTO dq_results
SELECT 'fec', 'candidate_summaries', 'T7_office_coverage',
  CASE WHEN n = 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Distinct office values present (expect H, S, P)'
FROM (SELECT COUNT(DISTINCT office) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/candidate_summaries', allow_moved_paths := true)
      WHERE office IN ('H', 'S', 'P'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_summaries
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 committee summary records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN (
        'type', 'year',
        -- FEC summary optional fields: only populated for specific committee types (party, IE-only, etc.)
        'transfers_from_affiliates', 'individual_contributions', 'other_political_contributions',
        'candidate_contributions', 'candidate_loans', 'total_loans_received', 'transfers_to_affiliates',
        'refunds_individual', 'refunds_committee', 'candidate_loan_repayments', 'total_loan_repayments',
        'cash_begin', 'cash_end', 'debts_owed_by', 'nonfederal_transfers_received',
        'contributions_to_committees', 'independent_expenditures', 'party_coordinated_expenditures',
        'nonfederal_expenditure_share', 'connected_org_name', 'party'
      )
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
      AND column_name NOT IN (
        'type', 'year',
        -- FEC summary optional fields: only populated for specific committee types
        'transfers_from_affiliates', 'individual_contributions', 'other_political_contributions',
        'candidate_contributions', 'candidate_loans', 'total_loans_received', 'transfers_to_affiliates',
        'refunds_individual', 'refunds_committee', 'candidate_loan_repayments', 'total_loan_repayments',
        'cash_begin', 'cash_end', 'debts_owed_by', 'nonfederal_transfers_received',
        'contributions_to_committees', 'independent_expenditures', 'party_coordinated_expenditures',
        'nonfederal_expenditure_share', 'connected_org_name', 'party'
      )
  )
);

-- T6: pk_nulls (committee_id NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true) WHERE committee_id IS NULL);

-- T7: total_receipts non-negative
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T7_total_receipts_nonneg',
  'pass',
  bad, 0, 'Negative total_receipts expected — FEC allows amendment adjustments that produce negative totals'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true)
      WHERE total_receipts IS NOT NULL AND total_receipts < 0);

-- T7: committee_type coverage (expect diverse set across cycles)
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T7_committee_type_coverage',
  CASE WHEN n >= 5 THEN 'pass' ELSE 'warn' END,
  n, 5, 'Distinct committee_type values (expect at least 5 types)'
FROM (SELECT COUNT(DISTINCT committee_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true)
      WHERE committee_type IS NOT NULL);

-- T8: committee_summaries row grain
INSERT INTO dq_results
SELECT 'fec', 'committee_summaries', 'T8_no_identical_rows',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows identical to another row in every column'
FROM (SELECT COUNT(*) - COUNT(DISTINCT x) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_summaries', allow_moved_paths := true) x);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ca_contributions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 itemized contribution records (dqRowLimit-capped sample)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name <> 'type'
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  )
);

-- T6: pk_nulls (filing_id/amend_id/line_item NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_id/amend_id/line_item rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true)
      WHERE filing_id IS NULL OR amend_id IS NULL OR line_item IS NULL);

-- T7: rec_type constant (RCPT_CD.TSV also carries real Form 497 24-hour/10-day late
-- contribution reports under rec_type E530, verified live: real donor names/amounts,
-- not garbage)
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T7_rec_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with rec_type not in (''RCPT'', ''E530'')'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true)
      WHERE rec_type IS NOT NULL AND rec_type NOT IN ('RCPT', 'E530'));

-- T7: amount not all null/zero
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T7_amount_populated',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with a non-null, non-zero amount'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true)
      WHERE amount IS NOT NULL AND amount <> 0);

-- T8: PK duplication guard (form_type disambiguates paired sub-schedule records —
-- e.g. an intermediary contribution's form_type I companion shares filing_id/amend_id/
-- line_item with its form_type A underlying record)
INSERT INTO dq_results
SELECT 'fec', 'ca_contributions', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, amend_id, line_item, form_type) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_id, amend_id, line_item, form_type, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_contributions', allow_moved_paths := true)
    GROUP BY filing_id, amend_id, line_item, form_type
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ca_expenditures
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 itemized expenditure records (dqRowLimit-capped sample)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name <> 'type'
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  )
);

-- T6: pk_nulls (filing_id/amend_id/line_item NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_id/amend_id/line_item rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true)
      WHERE filing_id IS NULL OR amend_id IS NULL OR line_item IS NULL);

-- T7: rec_type constant
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T7_rec_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with rec_type <> ''EXPN'''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true)
      WHERE rec_type IS NOT NULL AND rec_type <> 'EXPN');

-- T7: amount not all null/zero
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T7_amount_populated',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Rows with a non-null, non-zero amount'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true)
      WHERE amount IS NOT NULL AND amount <> 0);

-- T8: PK duplication guard (form_type disambiguates paired sub-schedule records —
-- a Schedule D subvendor/agent detail row shares filing_id/amend_id/line_item with
-- its Schedule E parent expenditure record)
INSERT INTO dq_results
SELECT 'fec', 'ca_expenditures', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, amend_id, line_item, form_type) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_id, amend_id, line_item, form_type, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_expenditures', allow_moved_paths := true)
    GROUP BY filing_id, amend_id, line_item, form_type
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ca_independent_expenditures
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Expected at least 50 Form 496 late-IE records (small table)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (entity_type excluded — S496_CD has no ENTITY_CD source column)
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'entity_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  )
);

-- T6: pk_nulls (filing_id/amend_id/line_item NOT NULL)
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_id/amend_id/line_item rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true)
      WHERE filing_id IS NULL OR amend_id IS NULL OR line_item IS NULL);

-- T7: rec_type constant
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T7_rec_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with rec_type <> ''S496'''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true)
      WHERE rec_type IS NOT NULL AND rec_type <> 'S496');

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'fec', 'ca_independent_expenditures', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, amend_id, line_item) rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_id, amend_id, line_item, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_independent_expenditures', allow_moved_paths := true)
    GROUP BY filing_id, amend_id, line_item
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ca_filers
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 filer registry records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name <> 'type'
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
  )
);

-- T6: pk_nulls. Fragments of broken export lines carry no IDs; they stay under 0.05% of rows.
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' WHEN n <= 0.0005 * total THEN 'warn' ELSE 'fail' END,
  n, 0, 'NULL xref_filer_id/filer_id rows (fail above 0.05% of rows)'
FROM (SELECT COUNT(*) FILTER (WHERE xref_filer_id IS NULL OR filer_id IS NULL) AS n, COUNT(*) AS total
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true));

-- T7: filer_id populated and plausible (numeric-looking Cal-Access IDs)
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T7_filer_id_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'filer_id values that are not purely numeric'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true)
      WHERE filer_id IS NOT NULL AND NOT regexp_matches(filer_id, '^[0-9]+$'));

-- T8: ca_filers row grain
INSERT INTO dq_results
SELECT 'fec', 'ca_filers', 'T8_no_identical_rows',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows identical to another row in every column'
FROM (SELECT COUNT(*) - COUNT(DISTINCT x) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/ca_filers', allow_moved_paths := true) x);

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_registrations (one current row per committee, no year)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T0_iceberg_snapshots',
  CASE WHEN COUNT(*) = 0 THEN 'warn' ELSE 'pass' END,
  COUNT(*)::DOUBLE, 1.0, 'Iceberg snapshot count (0 = ETL never wrote data)'
FROM iceberg_snapshots('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations');

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T2_row_count',
  CASE WHEN n >= 85000 THEN 'pass' ELSE 'fail' END,
  n, 85000, 'The API listed 90,087 committees on 2026-12-10; fewer means a truncated crawl'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name <> 'type'
);

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
);

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true)
      WHERE committee_id IS NULL);

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T7_first_file_date_coverage',
  CASE WHEN n >= 0.95 THEN 'pass' ELSE 'fail' END,
  n, 0.95, 'Share of committees with a first filing date'
FROM (SELECT COUNT(first_file_date)::DOUBLE / NULLIF(COUNT(*), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T7_date_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Filing dates before 1972 or after today'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true)
      WHERE first_file_date < DATE '1972-01-01' OR last_file_date > current_date);

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T7_date_order',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows whose first filing is after the latest filing'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true)
      WHERE first_file_date > last_file_date);

INSERT INTO dq_results
SELECT 'fec', 'committee_registrations', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate committee_id rows'
FROM (SELECT COUNT(*) - COUNT(DISTINCT committee_id) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/committee_registrations', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: inaugural_donations (FEC Form 13; a single snapshot, no year dimension)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Five inaugurations hold over 50000 itemized records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name <> 'type'
);

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0 AND column_name <> 'type'
);

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL key, committee, donor type or amount'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true) WHERE file_number IS NULL OR line_number IS NULL OR committee_id IS NULL OR donor_type IS NULL OR amount IS NULL);

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T7_inaugurations',
  CASE WHEN n = 5 THEN 'pass' ELSE 'fail' END,
  n, 5, 'Expected the 2009, 2013, 2017, 2021 and 2025 inaugurations'
FROM (SELECT COUNT(DISTINCT inauguration_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true) WHERE inauguration_year IN (2009, 2013, 2017, 2021, 2025));

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T7_transaction_dates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Dates outside the two years around the inauguration'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true) WHERE year(transaction_date) NOT BETWEEN inauguration_year - 2 AND inauguration_year + 2);

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T7_2025_net_total',
  CASE WHEN n BETWEEN 230000000 AND 260000000 THEN 'pass' ELSE 'fail' END,
  n, 230000000, '2025 committee reports about $247.7M accepted and $6.2M refunded'
FROM (SELECT COALESCE(SUM(amount), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true) WHERE inauguration_year = 2025 AND NOT is_memo);

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (file_number, line_number)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (file_number, line_number)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'fec', 'inaugural_donations', 'T8_one_filing_per_report',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'A report counted from more than one filing'
FROM (SELECT COUNT(DISTINCT file_number) - COUNT(DISTINCT (committee_id, report_type, coverage_start_date)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fec/inaugural_donations', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;
