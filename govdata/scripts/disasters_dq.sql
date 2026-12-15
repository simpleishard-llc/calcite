-- dq-lookback: 1
-- U.S. Disasters Data Quality Checks
-- Schema: disasters
-- Tables: disaster_declarations, public_assistance_projects, hazard_mitigation_projects,
--         nfip_claims, nfip_policies, nfip_multiple_loss_properties, storm_events,
--         wildfire_perimeters, usgs_seismic_hazard_by_county, ihp_housing_assistance_owners, ihp_housing_assistance_renters, ihp_valid_registrations_by_county,
--         wildland_fire_incident_reviews
--         wildland_fire_entrapment_annual
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 exclude partition columns 'type' and 'year'.
-- nfip_policies is capped by dqRowLimit (50k/year) in DQ mode, so its T2 threshold is a
-- per-year sample floor, not the true population.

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
-- TABLE: disaster_declarations
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'disaster_declarations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declarations', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Expected >=50 declaration rows in window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declarations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declarations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declarations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declarations', allow_moved_paths := true) WHERE id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: disaster_declaration_denials
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Source holds 1316 turndowns (1953 to present)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

-- current_request_status is a real constant ('Turndown'): this source lists denials only
INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'current_request_status')));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true) WHERE id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T7_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate id values'
FROM (SELECT COUNT(*) AS n FROM (SELECT id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true) GROUP BY id HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'disaster_declaration_denials', 'T8_status_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with status other than Turndown or request type outside Major Disaster/Emergency'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/disaster_declaration_denials', allow_moved_paths := true)
  WHERE current_request_status <> 'Turndown' OR declaration_request_type NOT IN ('Major Disaster', 'Emergency'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: public_assistance_projects
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'public_assistance_projects', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'public_assistance_projects', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Expected >=50 PA project rows in window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'public_assistance_projects', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'public_assistance_projects', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'public_assistance_projects', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL hash rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/public_assistance_projects', allow_moved_paths := true) WHERE hash IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: hazard_mitigation_projects
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END, n, 20, 'Expected >=20 HMA project rows in window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL project_identifier rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true) WHERE project_identifier IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'hazard_mitigation_projects', 'T7_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicated project_identifier values'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT project_identifier FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/hazard_mitigation_projects', allow_moved_paths := true)
  GROUP BY 1 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nfip_claims
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Expected >=50 claim rows in window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true) WHERE id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'nfip_claims', 'T7_structure_and_net_payment_fields',
  CASE WHEN n > 0 AND ocd_pct >= 80 AND net_pct >= 99 AND bad_dates = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'rows=' || n || ' original_construction_date non-null %=' || ocd_pct || ' net_building_payment non-null %=' || net_pct
    || ' sentinel/future construction dates=' || bad_dates
FROM (SELECT COUNT(*) AS n,
        ROUND(100.0 * COUNT(original_construction_date) / COUNT(*), 1) AS ocd_pct,
        ROUND(100.0 * COUNT(net_building_payment) / COUNT(*), 1) AS net_pct,
        COUNT(*) FILTER (WHERE original_construction_date < DATE '1700-01-01'
                            OR original_construction_date > CURRENT_DATE) AS bad_dates
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_claims', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nfip_policies (dqRowLimit-sampled)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'nfip_policies', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_policies', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 policy rows in sampled window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'nfip_policies', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_policies', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_policies', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_policies', allow_moved_paths := true) WHERE id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nfip_multiple_loss_properties (snapshot, no year axis)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'nfip_multiple_loss_properties', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_multiple_loss_properties', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Expected >=50 repetitive-loss property rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'nfip_multiple_loss_properties', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_multiple_loss_properties', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true))
    -- boolean flag columns (nfip_rl/nfip_srl/fma_rl/fma_srl/etc.) legitimately have only 2
    -- distinct values; as_of_date is one value for the whole file (a single wholesale
    -- snapshot publish, not a per-row field) — exclude these from the single-value check
    -- rather than the whole table.
    WHERE approx_unique <= 1 AND column_name NOT IN (
      'type', 'post_firm_construction_indicator', 'primary_residence_indicator',
      'nfip_rl', 'nfip_srl', 'fma_rl', 'fma_srl', 'mitigated_indicator', 'insured_indicator',
      'as_of_date')));

INSERT INTO dq_results
SELECT 'disasters', 'nfip_multiple_loss_properties', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nfip_multiple_loss_properties', allow_moved_paths := true) WHERE id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ihp_housing_assistance_owners (snapshot, no year axis; full OpenFEMA dataset, not sampled)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T2_row_count',
  CASE WHEN n >= 150000 THEN 'pass' ELSE 'fail' END, n, 150000,
  'Expected >=150000 rows (OpenFEMA published 160625 on 2026-10-16)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name <> 'type'));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name <> 'type'));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows plus duplicate id values'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true) WHERE id IS NULL)
           + (SELECT COUNT(*) FROM (SELECT id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true) GROUP BY id HAVING COUNT(*) > 1)) AS n);

-- County FIPS comes from the declaration of the same disaster number and area name; rows
-- stay NULL only for tribal areas and area names no declaration lists. Measured 97.5 percent
-- resolved on 2026-10-16; fail below 95 percent.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T7_county_fips_resolution',
  CASE WHEN share >= 0.95 THEN 'pass' ELSE 'fail' END, ROUND(share, 4), 0.95,
  'Share of rows with a county_fips (unresolved are tribal areas or unlisted area names)'
FROM (SELECT COUNT(county_fips) * 1.0 / COUNT(*) AS share FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T7_fips_shape',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose county_fips is not 5 digits or does not start with state_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true)
      WHERE county_fips IS NOT NULL
        AND (LENGTH(county_fips) <> 5 OR state_fips IS NULL OR SUBSTR(county_fips, 1, 2) <> state_fips));

-- Counts and dollars are non-negative; approvals and inspections cannot exceed the valid
-- registrations of the same row. (The approved total is NOT checked against its parts:
-- about 9 percent of FEMA's own rows differ by more than $1, and renters' damage degrees do
-- not sum to total_inspected in the source either.)
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with a negative count/amount, or approved or inspected above valid registrations'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true)
      WHERE valid_registrations < 0 OR total_damage < 0 OR total_approved_ihp_amount < 0
         OR repair_replace_amount < 0 OR rental_amount < 0 OR other_needs_amount < 0
         OR approved_for_assistance > valid_registrations OR total_inspected > valid_registrations);

-- Known anchor: Hurricane Harvey (DR-4332) damaged owner-occupied homes in Harris County TX
-- (48201); FEMA inspected about 130,000 of them (130,520 on 2026-10-16).
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_owners', 'T7_known_value',
  CASE WHEN insp >= 100000 THEN 'pass' ELSE 'fail' END, insp, 100000,
  'Harvey DR-4332 Harris County TX owners inspected, expected >= 100000 (county_fips 48201)'
FROM (SELECT COALESCE(SUM(total_inspected), 0) AS insp
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true)
      WHERE disaster_number = 4332 AND county_fips = '48201');

-- ─────────────────────────────────────────────────────────────
-- TABLE: ihp_housing_assistance_renters (snapshot, no year axis; full OpenFEMA dataset, not sampled)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T2_row_count',
  CASE WHEN n >= 140000 THEN 'pass' ELSE 'fail' END, n, 140000,
  'Expected >=140000 rows (OpenFEMA published 148157 on 2026-10-16)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name <> 'type'));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name <> 'type'));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL id rows plus duplicate id values'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true) WHERE id IS NULL)
           + (SELECT COUNT(*) FROM (SELECT id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true) GROUP BY id HAVING COUNT(*) > 1)) AS n);

-- County FIPS comes from the declaration of the same disaster number and area name; rows
-- stay NULL only for tribal areas and area names no declaration lists. Measured 97.5 percent
-- resolved on 2026-10-16; fail below 95 percent.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T7_county_fips_resolution',
  CASE WHEN share >= 0.95 THEN 'pass' ELSE 'fail' END, ROUND(share, 4), 0.95,
  'Share of rows with a county_fips (unresolved are tribal areas or unlisted area names)'
FROM (SELECT COUNT(county_fips) * 1.0 / COUNT(*) AS share FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T7_fips_shape',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose county_fips is not 5 digits or does not start with state_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true)
      WHERE county_fips IS NOT NULL
        AND (LENGTH(county_fips) <> 5 OR state_fips IS NULL OR SUBSTR(county_fips, 1, 2) <> state_fips));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_housing_assistance_renters', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with a negative count/amount, or approved or inspected above valid registrations'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true)
      WHERE valid_registrations < 0 OR total_approved_ihp_amount < 0
         OR repair_replace_amount < 0 OR rental_amount < 0 OR other_needs_amount < 0
         OR approved_for_assistance > valid_registrations OR total_inspected > valid_registrations);

-- ─────────────────────────────────────────────────────────────
-- TABLE: ihp_valid_registrations_by_county (snapshot, no year axis; aggregate of the full
-- OpenFEMA IndividualsAndHouseholdsProgramValidRegistrations v2 bulk file, not sampled)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END, n, 10000,
  'Expected >=10000 disaster x county rows (11349 from the 2026-10-15 file)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name <> 'type'));

INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name <> 'type'));

-- Grain: one row per disaster x county; a row with no county is one area name of a state.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T6_pk_nulls_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL disaster_number/registrations rows plus duplicate disaster x county (or x state x area name) keys'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
              WHERE disaster_number IS NULL OR registrations IS NULL)
           + (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
              GROUP BY disaster_number, county_fips,
                       CASE WHEN county_fips IS NULL THEN state_abbr END,
                       CASE WHEN county_fips IS NULL THEN county_name END
              HAVING COUNT(*) > 1)) AS n);

INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_fips_shape',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose county_fips is not 5 digits or does not start with state_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
      WHERE county_fips IS NOT NULL
        AND (LENGTH(county_fips) <> 5 OR state_fips IS NULL OR SUBSTR(county_fips, 1, 2) <> state_fips));

-- The registrations that have no county: 3.3 percent of the source rows carry no fips; the
-- declarations resolve most of them. What is left (1.0 percent on 2026-10-15) is almost all
-- FEMA's catch-all disaster numbers 6xxx/9xxx (no declaration), asserted separately below.
-- Fail at 2 percent.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_county_fips_resolution',
  CASE WHEN share <= 0.02 THEN 'pass' ELSE 'fail' END, ROUND(share, 5), 0.02,
  'Share of registrations in rows with no county_fips (tribal or statewide areas, unlisted names)'
FROM (SELECT SUM(registrations) FILTER (WHERE county_fips IS NULL) * 1.0 / SUM(registrations) AS share
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true));

-- Disaster numbers from 6000 up are FEMA catch-alls with no declaration (10 numbers, 264,113
-- registrations = 1.0 percent on 2026-10-15). A real disaster appearing there would be a
-- change in FEMA's numbering, so fail above 2 percent.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_undeclared_disaster_numbers',
  CASE WHEN share <= 0.02 THEN 'pass' ELSE 'fail' END, ROUND(share, 5), 0.02,
  'Share of registrations under disaster numbers >= 6000 (FEMA catch-all numbers without a declaration)'
FROM (SELECT SUM(registrations) FILTER (WHERE disaster_number >= 6000) * 1.0 / SUM(registrations) AS share
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true));

-- Cross-check against the housing-assistance tables: they cover the same registrations at
-- disaster x county x city x ZIP. On 2026-10-15 the aggregate held 1.2 percent more (26,243,551
-- against 25,951,630 summed over owners and renters). Pass within 5 percent either way.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_vs_housing_assistance',
  CASE WHEN ratio BETWEEN 0.95 AND 1.05 THEN 'pass' ELSE 'fail' END, ROUND(ratio, 4), 1.0,
  'Registrations here over valid registrations in ihp_housing_assistance_owners + _renters, expected within 5 percent'
FROM (SELECT (SELECT SUM(registrations) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)) * 1.0
           / ((SELECT SUM(valid_registrations) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_owners', allow_moved_paths := true))
            + (SELECT SUM(valid_registrations) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_housing_assistance_renters', allow_moved_paths := true))) AS ratio);

-- Splits that partition the registrations must add back up to them: tenure, the seven income
-- ranges plus unreported, and the six household sizes.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_partitions_sum_to_registrations',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows where tenure, income or household-size splits do not sum to registrations'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
      WHERE owner_registrations + renter_registrations + tenure_unknown_registrations <> registrations
         OR income_zero_registrations + income_under_15000_registrations
            + income_15000_to_30000_registrations + income_30001_to_60000_registrations
            + income_60001_to_120000_registrations + income_120001_to_175000_registrations
            + income_over_175000_registrations + income_unreported_registrations <> registrations
         OR household_1_person_registrations + household_2_person_registrations
            + household_3_person_registrations + household_4_person_registrations
            + household_5_person_registrations + household_over_5_person_registrations
            <> registrations);

-- Counts and dollars are non-negative; every subset count is at most the registrations; the
-- total IHP award is housing plus other needs on every registration, so on every row.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with a negative amount, a subset count above registrations, or ihp_amount <> ha_amount + ona_amount'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
      WHERE registrations <= 0 OR fips_from_declaration_registrations > registrations
         OR ihp_awarded_registrations > ihp_eligible_registrations
         OR inspections_returned > inspections_issued OR inspections_issued > registrations
         OR destroyed_registrations > registrations OR ihp_eligible_registrations > registrations
         OR ihp_amount < 0 OR ha_amount < 0 OR ona_amount < 0 OR repair_amount < 0
         OR replacement_amount < 0 OR rental_assistance_amount < 0
         OR real_property_verified_loss < 0 OR personal_property_verified_loss < 0
         OR ABS(ihp_amount - (ha_amount + ona_amount)) > 0.01 * registrations);

-- Known anchor: Hurricane Harvey (DR-4332), Harris County TX (48201): 449,336 registrations in
-- the 2026-10-15 file; ihp_housing_assistance_owners + _renters give 447,076 valid registrations.
INSERT INTO dq_results
SELECT 'disasters', 'ihp_valid_registrations_by_county', 'T7_known_value',
  CASE WHEN regs BETWEEN 440000 AND 460000 THEN 'pass' ELSE 'fail' END, regs, 440000,
  'Harvey DR-4332 Harris County TX (48201) registrations, expected 440000-460000'
FROM (SELECT COALESCE(SUM(registrations), 0) AS regs
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/ihp_valid_registrations_by_county', allow_moved_paths := true)
      WHERE disaster_number = 4332 AND county_fips = '48201');

-- ─────────────────────────────────────────────────────────────
-- TABLE: storm_events
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'storm_events', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'storm_events', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 storm event rows in window'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'storm_events', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'storm_events', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'storm_events', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL event_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true) WHERE event_id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildfire_perimeters (static snapshot)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 perimeter rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL incident_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true) WHERE incident_id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeters', 'T7_geometry_present',
  CASE WHEN pct >= 0.80 THEN 'pass' ELSE 'warn' END, pct, 0.80, 'Fraction of rows with non-null geometry_wkt'
FROM (SELECT AVG(CASE WHEN geometry_wkt IS NOT NULL THEN 1.0 ELSE 0.0 END) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeters', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildfire_perimeter_history (static snapshot)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeter_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeter_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeter_history', 'T2_row_count',
  CASE WHEN n >= 90000 THEN 'pass' ELSE 'fail' END, n, 90000, 'Expected >=90000 perimeter rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeter_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeter_history', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL incident_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeter_history', allow_moved_paths := true) WHERE incident_id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_perimeter_history', 'T7_kincade_2019_present',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Kincade 2019 perimeter (>70000 acres)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_perimeter_history', allow_moved_paths := true)
      WHERE UPPER(incident_name) = 'KINCADE' AND fire_year = 2019 AND gis_acres > 70000);

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildfire_risk_by_county (static snapshot, new 5 Sep 2026)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true));

-- 3,144 US counties/equivalents in the source workbook's Counties sheet
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END, n, 3000, 'Expected ~3144 county rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true) WHERE county_fips IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true)
  GROUP BY county_fips HAVING COUNT(*) > 1));

-- county_fips must be a well-formed 5-digit FIPS code (catches the GEOID
-- leading-zero-stripping bug the transformer works around via GEOIDFQ)
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with malformed (non-5-digit) county_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}');

-- exposure fractions and percentile ranks must fall in [0,1]
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_risk_by_county', 'T7_fraction_bounds',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with an exposure fraction or rank outside [0,1]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_risk_by_county', allow_moved_paths := true)
      WHERE (buildings_fraction_minimal_exposure IS NOT NULL AND (buildings_fraction_minimal_exposure < 0 OR buildings_fraction_minimal_exposure > 1))
         OR (buildings_fraction_indirect_exposure IS NOT NULL AND (buildings_fraction_indirect_exposure < 0 OR buildings_fraction_indirect_exposure > 1))
         OR (buildings_fraction_direct_exposure IS NOT NULL AND (buildings_fraction_direct_exposure < 0 OR buildings_fraction_direct_exposure > 1))
         OR (burn_probability_state_rank IS NOT NULL AND (burn_probability_state_rank < 0 OR burn_probability_state_rank > 1))
         OR (burn_probability_national_rank IS NOT NULL AND (burn_probability_national_rank < 0 OR burn_probability_national_rank > 1))
         OR (risk_state_rank IS NOT NULL AND (risk_state_rank < 0 OR risk_state_rank > 1))
         OR (risk_national_rank IS NOT NULL AND (risk_national_rank < 0 OR risk_national_rank > 1)));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fema_nri_earthquake_by_county (static snapshot, new 11 Sep 2026)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true));

-- one row per county: 3,142 in the FEMA NRI layer (verified live at onboard)
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T2_row_count',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END, n, 3000, 'Expected ~3142 county rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true) LIMIT 3;

-- earthquake_events is excluded: FEMA's current NRI layer returns null for EVERY county
-- (verified live at onboard 2026-09-11 and again 2026-09-14 — ERQK_EVNTS is null even for
-- San Francisco/Los Angeles), so this column is expectedly all-null, not an ingestion gap.
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'earthquake_events')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'earthquake_events')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true) WHERE county_fips IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true)
  GROUP BY county_fips HAVING COUNT(*) > 1));

-- county_fips must be a well-formed 5-digit FIPS code
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with malformed (non-5-digit) county_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}');

-- rating vocabulary is NRI's 5-value scale plus the 'Insufficient Data' / 'No Rating' markers FEMA assigns unrated counties; percentiles are 0-100
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T7_rating_domain',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'earthquake_risk_rating outside the NRI rating vocabulary'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true)
      WHERE earthquake_risk_rating IS NOT NULL
        AND earthquake_risk_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating'));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T7_percentile_bounds',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with an NRI percentile outside [0,100]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true)
      WHERE (risk_state_pctl IS NOT NULL AND (risk_state_pctl < 0 OR risk_state_pctl > 100))
         OR (earthquake_eal_score IS NOT NULL AND earthquake_eal_score < 0));

-- known-exposure regression guard: San Francisco County CA sits on the San Andreas and
-- must rate Relatively High or above; Story County IA mid-continent must rate Very Low
-- (both verified live against the NRI at onboard)
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_earthquake_by_county', 'T7_known_exposure',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'San Francisco CA high + Story IA very-low anchor rows present'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_earthquake_by_county', allow_moved_paths := true)
      WHERE (county_fips = '06075' AND earthquake_risk_rating IN ('Relatively High', 'Very High'))
         OR (county_fips = '19169' AND earthquake_risk_rating = 'Very Low'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: usgs_seismic_hazard_by_county (static snapshot)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T2_row_count',
  CASE WHEN n = 3221 THEN 'pass' ELSE 'fail' END, n, 3221, '2020 counties: 50 states + DC (3143) + Puerto Rico (78)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

-- model_version and method are one constant per snapshot by construction
INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'model_version', 'method')));

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
      WHERE county_fips IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
  GROUP BY county_fips HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'county_fips not 5 digits or not prefixed by state_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}' OR SUBSTR(county_fips, 1, 2) <> state_fips);

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T7_value_bounds',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with a null, non-positive or implausible (> 5 g) ground-motion value'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
      WHERE pga_2pct50yr_g IS NULL OR pga_2pct50yr_g <= 0 OR pga_2pct50yr_g > 5
         OR ss_g IS NULL OR ss_g <= 0 OR ss_g > 5
         OR s1_g IS NULL OR s1_g <= 0 OR s1_g > 5
         OR sds_g IS NULL OR sds_g <= 0 OR sds_g > 5
         OR sd1_g IS NULL OR sd1_g <= 0 OR sd1_g > 5
         OR pgam_g IS NULL OR pgam_g <= 0 OR pgam_g > 5
         OR sds_site_class_bc_g IS NULL OR sds_site_class_bc_g <= 0 OR sds_site_class_bc_g > 5
         OR sd1_site_class_bc_g IS NULL OR sd1_site_class_bc_g <= 0 OR sd1_site_class_bc_g > 5);

INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T7_sdc_domain',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'seismic_design_category outside A-F'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
      WHERE seismic_design_category NOT IN ('A', 'B', 'C', 'D', 'E', 'F'));

-- hazard anchors: San Francisco CA is high-shaking; Story IA is low (SDS under 0.167 g, but
-- SD1 0.080 g is above the 0.067 g line, so its design category is B)
INSERT INTO dq_results
SELECT 'disasters', 'usgs_seismic_hazard_by_county', 'T7_known_hazard',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'San Francisco CA high-hazard + Story IA low-hazard anchor rows present'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usgs_seismic_hazard_by_county', allow_moved_paths := true)
      WHERE (county_fips = '06075' AND sds_g >= 1.0 AND seismic_design_category = 'D')
         OR (county_fips = '19169' AND sds_g < 0.2 AND seismic_design_category = 'B'));

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildland_fire_entrapment_annual (hand-transcribed published totals, #2168)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE TRUE);

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T2_row_count',
  CASE WHEN n >= 87 THEN 'pass' ELSE 'fail' END, n, 87, '87 transcribed figures through 2025; rows are only added'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE TRUE);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T4_all_null_cols',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'Fully-null columns'
FROM (SELECT COUNT(*) AS n FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name <> 'type');

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T5_all_same_value',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'Single-value columns'
FROM (SELECT COUNT(*) AS n FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true)) WHERE approx_unique <= 1 AND column_name <> 'type');

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Null key, value or source'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE year IS NULL OR publisher IS NULL OR measure IS NULL OR value IS NULL OR source_url IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, publisher, measure)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) GROUP BY year, publisher, measure HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T7_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years outside 2000 to last year, or negative values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE year < 2000 OR year >= year(current_date) OR value < 0);

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T7_llc_entrapments_2022_2025',
  CASE WHEN n = 4 THEN 'pass' ELSE 'fail' END, n, 4, 'LLC entrapments 2022-2025 = 12, 12, 14, 5'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE publisher = 'Wildland Fire Lessons Learned Center' AND measure = 'entrapments' AND (year, value) IN ((2022, 12), (2023, 12), (2024, 14), (2025, 5)));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_entrapment_annual', 'T7_llc_entrapments_2011_2020',
  CASE WHEN n = 120 THEN 'pass' ELSE 'fail' END, n, 120, 'The 2020 summary states a total of 120 for 2011-2020'
FROM (SELECT SUM(value) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_entrapment_annual', allow_moved_paths := true) WHERE publisher = 'Wildland Fire Lessons Learned Center' AND measure = 'entrapments' AND year BETWEEN 2011 AND 2020);

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildland_fire_incident_reviews (snapshot, LLC incident review database, #2168)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T2_row_count',
  CASE WHEN n >= 2500 THEN 'pass' ELSE 'fail' END, n, 2500, 'Expected >=2500 reviews (2755 on 2026-12-16)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No Fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type'));

-- bia_fatalities: the source records only null or 1 for it.
INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No Single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'bia_fatalities'));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Null review_id, incident_date or incident_year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) WHERE review_id IS NULL OR incident_date IS NULL OR incident_year IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate review_id'
FROM (SELECT COUNT(*) AS n FROM (SELECT review_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) GROUP BY review_id HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T7_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'incident_year outside 1900..current or unlike incident_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) WHERE incident_year < 1900 OR incident_year > year(current_date) OR incident_year <> year(CAST(incident_date AS DATE)));

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T7_entrapments',
  CASE WHEN n >= 350 THEN 'pass' ELSE 'fail' END, n, 350, 'Entrapment/Burnover reviews (405 on 2026-12-16)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) WHERE is_entrapment_classified);

INSERT INTO dq_results
SELECT 'disasters', 'wildland_fire_incident_reviews', 'T7_yarnell_hill',
  CASE WHEN n = 19 THEN 'pass' ELSE 'fail' END, n, 19, 'Yarnell Hill 2013: 19 county/local firefighters died'
FROM (SELECT SUM(county_local_fatalities) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildland_fire_incident_reviews', allow_moved_paths := true) WHERE incident_year = 2013 AND incident_name = 'Yarnell Hill Fire' AND is_entrapment_classified);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nws_zone_county (static snapshot, NWS zone->county crosswalk for storm_events, #955)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true));

-- ~4,800 zone x county rows in the NWS file
INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T2_row_count',
  CASE WHEN n >= 4000 THEN 'pass' ELSE 'fail' END, n, 4000, 'Expected ~4800 zone-county rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL zone/county_fips/state_abbr rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true)
      WHERE zone IS NULL OR county_fips IS NULL OR state_abbr IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (state_abbr, zone, county_fips) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_abbr, zone, county_fips, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true)
  GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with malformed county_fips or zone'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}' OR zone NOT SIMILAR TO '[0-9]{3}');

-- The point of the table: share of zone-coded storm_events property damage 2011-2023 whose zone is
-- in the crosswalk. Measured 81% at onboard ($97.9B single-county + $22.3B multi-county of $148.1B); the
-- rest is Guam (no Census county equivalent) and zones absent from every downloadable NWS release.
INSERT INTO dq_results
SELECT 'disasters', 'nws_zone_county', 'T7_storm_zone_join',
  CASE WHEN pct >= 0.80 THEN 'pass' ELSE 'warn' END, pct, 0.80, 'Share of zone-coded storm_events property damage 2011-2023 whose zone is in the crosswalk'
FROM (SELECT COALESCE(SUM(CASE WHEN z.zone IS NOT NULL THEN s.damage_property END) / NULLIF(SUM(s.damage_property), 0), 0) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/storm_events', allow_moved_paths := true) s
      LEFT JOIN (SELECT DISTINCT state_fips, zone FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nws_zone_county', allow_moved_paths := true)) z
        ON s.state_fips = z.state_fips AND s.cz_fips = z.zone
      WHERE s.cz_type = 'Z' AND CAST(s.year AS INTEGER) BETWEEN 2011 AND 2023);

-- ─────────────────────────────────────────────────────────────
-- TABLE: billion_dollar_events (static snapshot, NOAA NCEI billion-dollar disasters 1980-2024, ops#1202)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true));

-- 403 events in the archived file
INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T2_row_count',
  CASE WHEN n = 403 THEN 'pass' ELSE 'fail' END, n, 403, 'Expected exactly 403 events (1980-2024 archive)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

-- cost_dollar_year is a real constant (every cost_adjusted_musd is in 2024 dollars)
INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'cost_dollar_year')));

INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL event_name/begin_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true)
      WHERE event_name IS NULL OR begin_date IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (event_name, begin_date) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT event_name, begin_date, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true)
  GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- Every event is >= $1B adjusted; unadjusted never exceeds adjusted by more than rounding; end >= begin
INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with cost_adjusted_musd < 1000, negative deaths, end < begin, or begin_year mismatch'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true)
      WHERE cost_adjusted_musd < 1000 OR deaths < 0 OR end_date < begin_date
         OR begin_year <> EXTRACT(year FROM begin_date) OR cost_dollar_year <> 2024);

-- Independent anchor: Hurricane Katrina ($201.3B adjusted per NCEI) is the costliest event
INSERT INTO dq_results
SELECT 'disasters', 'billion_dollar_events', 'T7_known_value',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Hurricane Katrina is the costliest event, > $190B adjusted'
FROM (SELECT COUNT(*) AS n FROM (SELECT event_name, cost_adjusted_musd FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/billion_dollar_events', allow_moved_paths := true)
      ORDER BY cost_adjusted_musd DESC LIMIT 1) WHERE event_name LIKE 'Hurricane Katrina%' AND cost_adjusted_musd > 190000);


-- ─────────────────────────────────────────────────────────────
-- TABLE: wildfire_occurrence_by_state_year (NIFC WFIGS incident locations, state x year, ops#1300)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true));

-- one row per (year, country, state, category) per year: 2015-onward years each carry 50+ US states
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END, n, 50, 'Every loaded year must have at least 50 US state WF rows (min across years)'
FROM (SELECT MIN(c) AS n FROM (SELECT year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true)
  WHERE country = 'US' AND incident_type_category = 'WF' GROUP BY year));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true) LIMIT 3;

-- final_acres is null for incidents without a certified final report; a real source property, so excluded
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'final_acres')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No null PK components (year, country, state_abbr, incident_type_category)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true)
  WHERE year IS NULL OR country IS NULL OR state_abbr IS NULL OR incident_type_category IS NULL);

-- sanity: national WF count per year is in the tens of thousands from 2015 on
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T7_expected_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years with national WF count outside 10k-80k'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, SUM(fire_count) AS f FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true)
  WHERE incident_type_category = 'WF' GROUP BY year) WHERE f < 10000 OR f > 80000);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_state_year', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No duplicate (year, country, state_abbr, incident_type_category)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, country, state_abbr, incident_type_category FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true)
  GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: wildfire_occurrence_by_owner_year (WFIGS incident locations by point-of-origin owner, ops#2092)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Every loaded year must have at least 100 US WF owner/agency rows (min across years)'
FROM (SELECT MIN(c) AS n FROM (SELECT year, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true)
  WHERE country = 'US' AND incident_type_category = 'WF' GROUP BY year));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true) LIMIT 3;

-- owner/agency fields and final_acres are optional in WFIGS reporting (null = not reported); real source properties
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'final_acres')));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No null year, country, state_abbr or incident_type_category (owner/agency are legitimately null)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true)
  WHERE year IS NULL OR country IS NULL OR state_abbr IS NULL OR incident_type_category IS NULL);

-- sanity: national WF count per year is in the tens of thousands from 2015 on
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T7_expected_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years with national WF count outside 10k-80k'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, SUM(fire_count) AS f FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true)
  WHERE incident_type_category = 'WF' GROUP BY year) WHERE f < 10000 OR f > 80000);

-- the owner split must reconcile with the state-year table (same source, coarser grain). WFIGS records are
-- edited live, so two fetches at different times differ by a few incidents; compare yearly WF totals within 1%.
INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T7_reconciles_state_year',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years whose national WF fire_count differs from wildfire_occurrence_by_state_year by more than 1%'
FROM (SELECT COUNT(*) AS bad FROM (SELECT year, SUM(fire_count) AS f FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true) WHERE incident_type_category = 'WF' GROUP BY year) o
  JOIN (SELECT year, SUM(fire_count) AS f FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_state_year', allow_moved_paths := true) WHERE incident_type_category = 'WF' GROUP BY year) s USING (year)
  WHERE ABS(o.f - s.f) > 0.01 * s.f);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No duplicate (year, country, state_abbr, category, owner kind, owner category, protecting agency)'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year', allow_moved_paths := true)
  GROUP BY year, country, state_abbr, incident_type_category, poo_landowner_kind, poo_landowner_category, poo_protecting_agency HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fema_nfhl_lomrs (static snapshot, FEMA NFHL, sourcing #1431)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T2_row_count',
  CASE WHEN n >= 9000 THEN 'pass' ELSE 'fail' END, n, 9000, 'Expected ~10,200 LOMR polygons'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL global_id/dfirm_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true)
      WHERE global_id IS NULL OR dfirm_id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate global_id rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT global_id, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true)
  GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T7_fips_and_bbox',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with malformed county_fips/state_fips or a bbox outside the US/territories or inverted'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}' OR state_fips <> SUBSTR(county_fips, 1, 2)
         OR min_lon > max_lon OR min_lat > max_lat
         OR center_lat NOT BETWEEN -15 AND 72 OR center_lon NOT BETWEEN -180 AND 180
         OR (min_lon IS NULL) <> (center_lat IS NULL));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nfhl_lomrs', 'T7_effective_dates',
  CASE WHEN n_future = 0 AND n_recent > 0 THEN 'pass' ELSE 'fail' END, n_recent, 1,
  'LOMRs effective 2020-2026 (must exist) and effective dates after 2027-01-01 (must be 0): ' || n_future
FROM (SELECT COUNT(*) FILTER (WHERE effective_date >= DATE '2020-01-01') AS n_recent,
             COUNT(*) FILTER (WHERE effective_date > DATE '2027-01-01') AS n_future
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nfhl_lomrs', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fema_firm_panels (static snapshot, FEMA NFHL, sourcing #1431)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T2_row_count',
  CASE WHEN n >= 150000 THEN 'pass' ELSE 'fail' END, n, 150000, 'Expected ~184,000 FIRM panels'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL global_id/dfirm_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true)
      WHERE global_id IS NULL OR dfirm_id IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate global_id rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT global_id, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true)
  GROUP BY ALL HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T7_fips_and_bbox',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with malformed county_fips/state_fips or a bbox outside the US/territories or inverted'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}' OR state_fips <> SUBSTR(county_fips, 1, 2)
         OR min_lon > max_lon OR min_lat > max_lat
         OR center_lat NOT BETWEEN -15 AND 72 OR center_lon NOT BETWEEN -180 AND 180
         OR (min_lon IS NULL) <> (center_lat IS NULL));

INSERT INTO dq_results
SELECT 'disasters', 'fema_firm_panels', 'T7_effective_dates',
  CASE WHEN n_future = 0 AND n_recent > 0 THEN 'pass' ELSE 'fail' END, n_recent, 1,
  'Panels effective 2020+ (must exist) and effective dates after 2027-01-01 (must be 0): ' || n_future
FROM (SELECT COUNT(*) FILTER (WHERE effective_date >= DATE '2020-01-01') AS n_recent,
             COUNT(*) FILTER (WHERE effective_date > DATE '2027-01-01') AS n_future
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_firm_panels', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fema_nri_by_county (static snapshot, composite NRI, new 15 Dec 2026)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true));

-- one row per county: 3,232 in the FEMA NRI layer (verified live 2026-12-15)
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T2_row_count',
  CASE WHEN n >= 3200 THEN 'pass' ELSE 'fail' END, n, 3200, 'Expected ~3232 county rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name <> 'type'));

-- nri_version is a real constant: the layer is a single-release snapshot
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'nri_version')));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true) WHERE county_fips IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
  GROUP BY county_fips HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with malformed county_fips or state_fips not its prefix'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
      WHERE county_fips NOT SIMILAR TO '[0-9]{5}' OR state_fips <> SUBSTR(county_fips, 1, 2));

-- every release is a single version: exactly one distinct, non-null nri_version
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_single_version',
  CASE WHEN n = 1 AND nulls = 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Distinct nri_version values (must be 1, none null)'
FROM (SELECT COUNT(DISTINCT nri_version) AS n, COUNT(*) FILTER (WHERE nri_version IS NULL) AS nulls FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true));

-- rating vocabulary: NRI 5-value scale plus Not Applicable / Insufficient Data / No Rating / Data Unavailable markers
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_rating_domain',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rating columns outside the NRI rating vocabulary'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
      WHERE risk_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating', 'Not Applicable', 'Data Unavailable')
         OR social_vulnerability_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating', 'Not Applicable', 'Data Unavailable')
         OR community_resilience_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating', 'Not Applicable', 'Data Unavailable')
         OR hurricane_risk_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating', 'Not Applicable', 'Data Unavailable')
         OR wildfire_risk_rating NOT IN ('Very Low', 'Relatively Low', 'Relatively Moderate', 'Relatively High', 'Very High', 'Insufficient Data', 'No Rating', 'Not Applicable', 'Data Unavailable'));

-- scores and percentiles are 0-100, EAL is non-negative
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Scores outside 0-100 or negative EAL'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
      WHERE risk_score NOT BETWEEN 0 AND 100 OR eal_score NOT BETWEEN 0 AND 100
         OR social_vulnerability_score NOT BETWEEN 0 AND 100 OR community_resilience_score NOT BETWEEN 0 AND 100
         OR eal_total < 0 OR earthquake_eal_total < 0 OR hurricane_eal_total < 0);

-- known facts (verified live 2026-12-15): San Francisco County is Very High composite and Very High earthquake
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_known_county',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'San Francisco (06075) risk_rating Very High and earthquake_risk_rating Very High'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
      WHERE county_fips = '06075' AND risk_rating = 'Very High' AND earthquake_risk_rating = 'Very High');

-- the composite EAL total should be at least each hazard's EAL (sanity on the per-hazard mapping)
INSERT INTO dq_results
SELECT 'disasters', 'fema_nri_by_county', 'T7_eal_composite_ge_hazard',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Counties where a hazard EAL exceeds the composite EAL total (1 USD tolerance)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/fema_nri_by_county', allow_moved_paths := true)
      WHERE earthquake_eal_total > eal_total + 1 OR hurricane_eal_total > eal_total + 1
         OR wildfire_eal_total > eal_total + 1 OR tornado_eal_total > eal_total + 1);

-- ---------------------------------------------------------------------------
-- TABLE: wildfire_occurrence_by_owner_year_fpa (USFS FPA FOD by owner, ops#2200)
-- ---------------------------------------------------------------------------

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Table has rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T2_row_count',
  CASE WHEN n = 33 THEN 'pass' ELSE 'fail' END, n, 33, 'Fire years 1992-2024 all loaded'
FROM (SELECT COUNT(DISTINCT fire_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true) WHERE fire_year BETWEEN 1992 AND 2024);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T4_all_null_cols',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No column is entirely null'
FROM (SELECT COUNT(*) AS n FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true)) WHERE null_percentage = 100);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'No null key values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true) WHERE fire_year IS NULL OR state_abbr IS NULL OR owner_descr IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T7_expected_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Years outside 40k-150k fires or 1.5M-12M acres nationally'
FROM (SELECT COUNT(*) AS bad FROM (SELECT fire_year, SUM(fire_count) AS f, SUM(fire_size_acres) AS a FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true) GROUP BY fire_year) WHERE f NOT BETWEEN 40000 AND 150000 OR a NOT BETWEEN 1500000 AND 12000000);

INSERT INTO dq_results
SELECT 'disasters', 'wildfire_occurrence_by_owner_year_fpa', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Unique (fire_year, state_abbr, owner_descr)'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/wildfire_occurrence_by_owner_year_fpa', allow_moved_paths := true) GROUP BY fire_year, state_abbr, owner_descr HAVING COUNT(*) > 1));


-- ─────────────────────────────────────────────────────────────
-- TABLE: usda_disaster_designations (static snapshot, new 19 Dec 2026)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END, n, 20000, 'Expected tens of thousands of county-designation rows across crop years 2014-2026'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips, designation_number or crop_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true)
      WHERE county_fips IS NULL OR designation_number IS NULL OR crop_year IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T7_fips_format',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with malformed (non-5-digit) county_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true) WHERE county_fips NOT SIMILAR TO '[0-9]{5}');

-- FSA publishes ~2% of rows with approval_date before begin_date (the begin date can be the
-- start of the growing-season loss, e.g. S6132), so this is a source trait, not a load error:
-- warn only when the share jumps well above that.
INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T7_date_order',
  CASE WHEN n < 5000 THEN 'pass' ELSE 'warn' END, n, 0, 'Rows with approval_date before begin_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true) WHERE approval_date < begin_date);

-- worked example from the sourcing request: S6288 approved 2026-06-08 covers 21 NJ counties
INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T7_known_value',
  CASE WHEN n = 21 THEN 'pass' ELSE 'warn' END, n, 21, 'S6288 New Jersey county rows (FSA may revise the file)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true) WHERE designation_number = 'S6288' AND state_fips = '34' AND approval_date = DATE '2026-06-08');

INSERT INTO dq_results
SELECT 'disasters', 'usda_disaster_designations', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Unique (designation_number, county_fips, crop_year)'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/usda_disaster_designations', allow_moved_paths := true) GROUP BY designation_number, county_fips, crop_year HAVING COUNT(*) > 1));


-- ─────────────────────────────────────────────────────────────
-- TABLE: nid_dams (static snapshot, new 23 Dec 2026)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T2_row_count',
  CASE WHEN n >= 90000 THEN 'pass' ELSE 'fail' END, n, 90000, 'NID national export held 92,675 rows on 2026-12-17'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

-- The source leaves dam_name blank on ~4,300 records and nid_id blank on 3, and other_structure_id is
-- legitimately null for main dams, so only the hazard class (always populated) is a not-null key here.
INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL hazard_potential_classification rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true)
      WHERE hazard_potential_classification IS NULL);

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T7_hazard_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose hazard class is not High/Significant/Low/Undetermined'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true)
      WHERE hazard_potential_classification NOT IN ('High', 'Significant', 'Low', 'Undetermined'));

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T7_coordinate_range',
  CASE WHEN n < 100 THEN 'pass' ELSE 'warn' END, n, 0, 'Rows with coordinates outside lat -15..72 / lon -180..180 (territories and Alaska included)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true)
      WHERE latitude IS NOT NULL AND (latitude NOT BETWEEN -15 AND 72 OR longitude NOT BETWEEN -180 AND 180));

-- worked example: Oroville Dam, CA00035, High hazard, 770 ft (NID file dated 2026-12-17)
INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T7_known_value',
  CASE WHEN n = 1 THEN 'pass' ELSE 'warn' END, n, 1, 'Oroville Dam CA00035 High hazard, 770 ft (NID may revise the record)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true)
      WHERE nid_id = 'CA00035' AND hazard_potential_classification = 'High' AND nid_height_ft = 770);

INSERT INTO dq_results
SELECT 'disasters', 'nid_dams', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Unique (nid_id, other_structure_id, dam_name)'
FROM (SELECT COUNT(*) AS n FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/disasters/nid_dams', allow_moved_paths := true) GROUP BY nid_id, other_structure_id, dam_name HAVING COUNT(*) > 1));
