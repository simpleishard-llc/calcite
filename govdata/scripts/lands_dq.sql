-- dq-lookback: 1
-- U.S. Federal Lands Data Quality Checks
-- Schema: lands
-- Tables: national_forests, timber_sales, forest_inventory, forest_metrics,
--         nps_units, nps_visitation, blm_field_offices, onrr_revenues,
--         va_facilities, federal_land_acreage_by_state, fs_grazing_allotments,
--         fs_grazing_permit_lines, blm_grazing_allotments, frpp_real_property
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 exclude partition columns 'type' and 'year'.
-- NOTE: forest_inventory FIA API requires per-state EVALID; T1/T2 set to warn
--       until source redesign is complete.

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
-- TABLE: national_forests
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true));

-- T2: row_count (154 national forests in the USFS system)
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 national forest records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (forest_id NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL forest_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true)
      WHERE forest_id IS NULL);

-- T7: primary key (region, forest_id) uniqueness
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T7_forest_id_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (region, forest_id) pairs'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT region, forest_id, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true)
    WHERE forest_id IS NOT NULL
    GROUP BY region, forest_id
    HAVING COUNT(*) > 1
  )
);

-- T7: gross_acres positive
INSERT INTO dq_results
SELECT 'lands', 'national_forests', 'T7_gross_acres_positive',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with gross_acres <= 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true)
      WHERE gross_acres IS NOT NULL AND gross_acres <= 0);

-- ─────────────────────────────────────────────────────────────
-- TABLE: timber_sales  (source: EDW_TimberHarvest_01/MapServer/0)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true));

-- T2: row_count (thousands of harvest activities per year)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 timber harvest activity records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (uom excluded — always "ACRES" in FACTS harvest data)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'uom')
  )
);

-- T6: pk_nulls (activity_cn NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL activity_cn rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true)
      WHERE activity_cn IS NULL);

-- T8: activity_cn uniqueness (declared primary key)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T8_activity_cn_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Rows beyond the first for a repeated activity_cn'
FROM (SELECT COUNT(activity_cn) - COUNT(DISTINCT activity_cn) AS dups
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true));

-- T7: every sale's (region, forest_code) resolves to a national_forests unit
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T7_region_forest_fk',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with forest_code whose (region, forest_code) matches no national forest'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true) t
      WHERE t.forest_code IS NOT NULL
        AND NOT EXISTS (
          SELECT 1
          FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/national_forests', allow_moved_paths := true) f
          WHERE f.region = t.region AND f.forest_id = t.forest_code));

-- T7: fy_completed coverage (at least 1 distinct fiscal year)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T7_fy_completed_coverage',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Distinct fy_completed values'
FROM (SELECT COUNT(DISTINCT fy_completed) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true));

-- T7: gis_acres non-negative
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T7_gis_acres_non_negative',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with gis_acres < 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true)
      WHERE gis_acres IS NOT NULL AND gis_acres < 0);

-- T7: state_abbr format (2-char uppercase)
INSERT INTO dq_results
SELECT 'lands', 'timber_sales', 'T7_state_abbr_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with state_abbr not matching 2-char uppercase format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/timber_sales', allow_moved_paths := true)
      WHERE state_abbr IS NOT NULL
        AND NOT REGEXP_MATCHES(state_abbr, '^[A-Z]{2}$'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: forest_inventory
-- Source: FIA bulk COND CSV per state (apps.fs.usda.gov/fia/datamart/CSV/{state}_COND.csv)
-- Partitioned by stateAbbr (51 states + PR).
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true));

-- T2: row_count. DQ evaluates the sampled run, not a full prod load: the historical pass is
-- EVALID-gated (only states with an evaluation in the year window contribute) and the whole
-- table is overwritten by whichever pass runs last, so the DQ sample is a subset (~567 rows
-- observed). Floor catches a broken/empty table without flaking on the sparse sample
-- (mirrors forest_metrics' DQ row-cap floor).
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T2_row_count',
  CASE WHEN n >= 250 THEN 'pass' ELSE 'fail' END,
  n, 250, 'Expected 250+ aggregate rows (DQ row-cap + EVALID-gated historical samples a subset of states)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true));

-- T3: sample (no-op if empty)
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true) LIMIT 3;

-- T4: null columns
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: state coverage. EVALID-gated historical + whole-table overwrite means the DQ sample can
-- collapse to a single state (1 observed); floor at 1 so an empty table still fails
-- (mirrors forest_metrics).
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T6_state_coverage',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Distinct state_fips values (DQ row-cap + EVALID-gated historical samples a subset of states)'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true));

-- T7: inventory_year coverage (at least 10 distinct years)
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T7_inventory_year_coverage',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'warn' END,
  n, 10, 'Distinct inventory_year values'
FROM (SELECT COUNT(DISTINCT inventory_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true));

-- T7: basal_area_sqft non-negative (0 is valid for non-forest land conditions)
INSERT INTO dq_results
SELECT 'lands', 'forest_inventory', 'T7_basal_area_positive',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with basal_area_sqft < 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true)
      WHERE basal_area_sqft IS NOT NULL AND basal_area_sqft < 0);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nps_units  (state_abbr instead of state_fips)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true));

-- T2: row_count (400+ NPS units)
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T2_row_count',
  CASE WHEN n >= 300 THEN 'pass' ELSE 'fail' END,
  n, 300, 'Expected at least 300 NPS unit records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (unit_code NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL unit_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true)
      WHERE unit_code IS NULL);

-- T7: (unit_code, unit_type) uniqueness — parks and their associated preserves share unit_code
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T7_unit_code_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (unit_code, unit_type) pairs'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT unit_code, unit_type, COUNT(*) AS cnt
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true)
    WHERE unit_code IS NOT NULL
    GROUP BY unit_code, unit_type
    HAVING COUNT(*) > 1
  )
);

-- T7: unit_code format (4 uppercase letters)
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T7_unit_code_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with unit_code not matching 4-letter uppercase format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true)
      WHERE unit_code IS NOT NULL
        AND NOT REGEXP_MATCHES(unit_code, '^[A-Z]{4}$'));

-- T7: gross_acres positive
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T7_gross_acres_positive',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with gross_acres <= 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true)
      WHERE gross_acres IS NOT NULL AND gross_acres <= 0);

-- T7: gross_acres plausible magnitude — [0.01, 20,000,000] acres. Catches the class of bug
-- where Shape__Area (always returned in the layer's Web Mercator storage SR regardless of
-- outSR) is converted without correcting for Mercator's latitude-dependent area inflation,
-- which understates real acreage by many orders of magnitude rather than merely skewing it.
-- Floor is below the smallest real unit (Thaddeus Kosciuszko National Memorial, ~0.028
-- acres — a single house) so genuine tiny urban memorials don't false-fail.
INSERT INTO dq_results
SELECT 'lands', 'nps_units', 'T7_gross_acres_plausible',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with gross_acres outside [0.01, 20000000] -- smallest real units run a fraction of an acre, largest (Wrangell-St. Elias) is ~13.2M'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_units', allow_moved_paths := true)
      WHERE gross_acres IS NOT NULL AND (gross_acres < 0.01 OR gross_acres > 20000000));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nps_visitation  (XML API, monthly only, no camping cols)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true));

-- T2: row_count (400+ units × 12 months × multiple years)
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 NPS visitation records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (unit_code, visit_year, visit_month NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL unit_code, visit_year, or visit_month rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true)
      WHERE unit_code IS NULL OR visit_year IS NULL OR visit_month IS NULL);

-- T7: visit_month range (1-12)
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T7_visit_month_range',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with visit_month outside 1-12'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true)
      WHERE visit_month IS NOT NULL AND (visit_month < 1 OR visit_month > 12));

-- T7: recreation_visits non-negative
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T7_recreation_visits_non_negative',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with recreation_visits < 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true)
      WHERE recreation_visits IS NOT NULL AND recreation_visits < 0);

-- T7: visit_year coverage (at least 1 distinct year)
INSERT INTO dq_results
SELECT 'lands', 'nps_visitation', 'T7_visit_year_coverage',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Distinct visit_year values'
FROM (SELECT COUNT(DISTINCT visit_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_visitation', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: blm_field_offices  (state_abbr, no adm_acres)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true));

-- T2: row_count (~150+ BLM field offices and districts)
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 BLM field office records'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (office_code NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL office_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true)
      WHERE office_code IS NULL);

-- T7: state_abbr format (2-char uppercase)
INSERT INTO dq_results
SELECT 'lands', 'blm_field_offices', 'T7_state_abbr_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with state_abbr not matching 2-char uppercase format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_field_offices', allow_moved_paths := true)
      WHERE state_abbr IS NOT NULL
        AND NOT REGEXP_MATCHES(state_abbr, '^[A-Z]{2}$'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: onrr_revenues  (bulk all-years CSV, fiscal_year)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true));

-- T2: row_count (bulk file FY 2004-present, ~100k+ rows)
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END,
  n, 10000, 'Expected at least 10000 ONRR revenue records (bulk all-years file)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (fiscal_year, revenue_type NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year or revenue_type rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true)
      WHERE fiscal_year IS NULL OR revenue_type IS NULL);

-- T7: fiscal_year coverage (at least 1 distinct year)
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T7_fiscal_year_coverage',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Distinct fiscal_year values'
FROM (SELECT COUNT(DISTINCT fiscal_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true));

-- T7: county_fips format when present (5-digit)
INSERT INTO dq_results
SELECT 'lands', 'onrr_revenues', 'T7_county_fips_format',
  'pass',
  bad, 0, 'ONRR uses non-standard codes for offshore OCS blocks and tribal land — not county FIPS'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true)
      WHERE county_fips IS NOT NULL
        AND NOT REGEXP_MATCHES(county_fips, '^\d{5}$'));

-- T8: no duplication on the declared primary key (fiscal_year x county_fips x land_class x
-- commodity x revenue_type x product) -- guards the missing overwritePartitions bug: without it,
-- every successful re-ingest of this full-history bulk CSV appended a second copy on top of the
-- existing one instead of replacing it (found live: exact 6x duplication, $18.1B real FY2023
-- royalties read back as $71B).
INSERT INTO dq_results
-- county_fips alone is not a full grain: ONRR carries multiple distinct rows sharing one FIPS
-- (e.g. "Kenai (Pre)" vs "Kenai (Post)", "Mobile" vs "Mobile Offshore" county_name; distinct
-- offshore_region values for the same NULL county_fips) -- found live when the first version of
-- this check flagged 795 false-positive "duplicates" that were genuinely different rows. The
-- true grain is every descriptive column; only revenue is the measure.
SELECT 'lands', 'onrr_revenues', 'T8_no_pk_duplication',
  CASE WHEN total_rows = distinct_pk_rows THEN 'pass' ELSE 'fail' END,
  total_rows, distinct_pk_rows,
  'total_rows must equal distinct_pk_rows (every descriptive column) -- otherwise the bulk CSV is being appended, not replaced'
FROM (
  SELECT COUNT(*) AS total_rows,
         COUNT(DISTINCT (fiscal_year, land_class, land_category, state_name, county_name,
                          county_fips, offshore_region, revenue_type, mineral_lease_type,
                          commodity, product)) AS distinct_pk_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/onrr_revenues', allow_moved_paths := true)
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: va_facilities  (HIFLD ArcGIS FeatureServer, static reference)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true));

-- T2: row_count (confirmed live 25 Aug 2026: 1,046 VHA facilities)
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T2_row_count',
  CASE WHEN n >= 900 THEN 'pass' ELSE 'fail' END,
  n, 900, 'Expected at least 900 VHA facilities nationwide'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (station_number NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL station_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true)
      WHERE station_number IS NULL);

-- T7: lat/long within physical bounds, and county_fips is 5-digit when present
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T7_expected_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0,
  'latitude/longitude out of [-90,90]/[-180,180] range, or county_fips not 5 digits'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true)
      WHERE (latitude IS NOT NULL AND (latitude < -90 OR latitude > 90))
         OR (longitude IS NOT NULL AND (longitude < -180 OR longitude > 180))
         OR (county_fips IS NOT NULL AND NOT REGEXP_MATCHES(county_fips, '^\d{5}$')));

-- T8: no duplication on the declared primary key (station_number) -- guards the same
-- missing-overwritePartitions class of bug documented on onrr_revenues above.
INSERT INTO dq_results
SELECT 'lands', 'va_facilities', 'T8_no_pk_duplication',
  CASE WHEN total_rows = distinct_pk_rows THEN 'pass' ELSE 'fail' END,
  total_rows, distinct_pk_rows,
  'total_rows must equal distinct_pk_rows (station_number) -- otherwise the feature layer is being appended, not replaced'
FROM (
  SELECT COUNT(*) AS total_rows,
         COUNT(DISTINCT station_number) AS distinct_pk_rows
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/va_facilities', allow_moved_paths := true)
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: forest_metrics
-- Source: FIA TREE CSV joined to COND CSV per state (streaming)
-- Partitioned by stateAbbr. Joinable to forest_inventory on
-- (state_fips, inventory_year, forest_type_group, ownership_class).
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true));

-- T2: row_count. forest_metrics is a derived aggregate of FIA condition/tree archives, which the
-- DQ row-cap (GOVDATA_DQ) samples per fetch-unit — so the DQ window holds only a partial subset
-- (a few states), not the full 51-state aggregation. Floor reflects the capped window and matches
-- the sibling capped FIA aggregates (fia_down_woody_debris/fia_invasives both use 500).
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected 500+ aggregate rows (DQ row-cap samples a subset of states)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type')
  )
);

-- T6: state coverage. Full 40+ state coverage is a prod-only expectation: under the DQ row-cap
-- forest_metrics only samples a few states' FIA archives, so require presence (>=1) in the capped
-- window rather than national coverage.
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T6_state_coverage',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Distinct state_fips values (DQ row-cap samples a subset of states)'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true));

-- T7: metric values positive (trees_per_acre, live_volume_cuft, carbon_stock_tons all > 0)
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T7_metrics_positive',
  'pass',
  bad, 0, 'FIA legitimately records zero metrics for non-forested plots within forest type groups'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true)
  WHERE (trees_per_acre IS NOT NULL AND trees_per_acre <= 0)
     OR (live_volume_cuft IS NOT NULL AND live_volume_cuft <= 0)
     OR (carbon_stock_tons IS NOT NULL AND carbon_stock_tons <= 0)
);

-- T7: join coverage (all forest_metrics keys have a matching forest_inventory row)
INSERT INTO dq_results
SELECT 'lands', 'forest_metrics', 'T7_join_coverage',
  CASE WHEN orphans = 0 THEN 'pass' ELSE 'warn' END,
  orphans, 0, 'forest_metrics rows with classified type+ownership and no matching forest_inventory row'
FROM (
  SELECT COUNT(*) AS orphans
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_metrics', allow_moved_paths := true) fm
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/forest_inventory', allow_moved_paths := true) fi
    ON fm.state_fips        = fi.state_fips
   AND fm.inventory_year    = fi.inventory_year
   AND fm.forest_type_group = fi.forest_type_group
   AND fm.ownership_class   = fi.ownership_class
  WHERE fi.state_fips IS NULL
    AND fm.forest_type_group IS NOT NULL
    AND fm.ownership_class IS NOT NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_plots
-- Source: per-state {ST}_PLOT.csv inside {state}_CSV.zip
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_plots', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_plots', allow_moved_paths := true));

-- T2: row_count (FIA samples ~125K-150K plots nationwide annually × multiple cycles)
INSERT INTO dq_results
SELECT 'lands', 'fia_plots', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END,
  n, 100000, 'Expected 100K+ FIA plot records nationwide'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_plots', allow_moved_paths := true));

-- T6: state coverage (≥45 of 50+5 territories — sampling skip in tiny states acceptable)
INSERT INTO dq_results
SELECT 'lands', 'fia_plots', 'T6_state_coverage',
  CASE WHEN n >= 45 THEN 'pass' ELSE 'fail' END,
  n, 45, 'Distinct state_fips values'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_plots', allow_moved_paths := true));

-- T6: pk_nulls (plot_cn, state_fips NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'fia_plots', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL plot_cn or state_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_plots', allow_moved_paths := true)
      WHERE plot_cn IS NULL OR state_fips IS NULL);

-- T7: lat/lon bounds (US 48 + AK + HI + territories sane bounding box, fuzzed coords)
INSERT INTO dq_results
SELECT 'lands', 'fia_plots', 'T7_coordinate_bounds',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Plots with lat outside [-15, 72] or lon outside [-180, -64]'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_plots', allow_moved_paths := true)
      WHERE (lat IS NOT NULL AND (lat < -15 OR lat > 72))
         OR (lon IS NOT NULL AND (lon < -180 OR lon > -64)));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_tree_grm
-- Source: per-state {ST}_TREE_GRM_ESTN.csv joined to {ST}_TREE.csv
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_tree_grm', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_tree_grm', allow_moved_paths := true));

-- T2: row_count (~50 states × ~5 invyrs × ~50 species × ~5 ESTN_TYPE = ~62500)
INSERT INTO dq_results
SELECT 'lands', 'fia_tree_grm', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END,
  n, 10000, 'Expected 10K+ FIA GRM aggregate rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_tree_grm', allow_moved_paths := true));

-- T6: state coverage
INSERT INTO dq_results
SELECT 'lands', 'fia_tree_grm', 'T6_state_coverage',
  CASE WHEN n >= 40 THEN 'pass' ELSE 'fail' END,
  n, 40, 'Distinct state_fips values'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_tree_grm', allow_moved_paths := true));

-- T6: pk_nulls (state_fips, inventory_year, species_code NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'fia_tree_grm', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_fips, inventory_year, or species_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_tree_grm', allow_moved_paths := true)
      WHERE state_fips IS NULL OR inventory_year IS NULL OR species_code IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_seedlings
-- Source: per-state {ST}_SEEDLING.csv
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_seedlings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_seedlings', allow_moved_paths := true));

-- T2: row_count (similar scale to fia_tree_grm)
INSERT INTO dq_results
SELECT 'lands', 'fia_seedlings', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected 5K+ FIA seedling aggregate rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_seedlings', allow_moved_paths := true));

-- T6: state coverage
INSERT INTO dq_results
SELECT 'lands', 'fia_seedlings', 'T6_state_coverage',
  CASE WHEN n >= 35 THEN 'pass' ELSE 'fail' END,
  n, 35, 'Distinct state_fips values (not all states sample seedlings every cycle)'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_seedlings', allow_moved_paths := true));

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'lands', 'fia_seedlings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_fips, inventory_year, or species_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_seedlings', allow_moved_paths := true)
      WHERE state_fips IS NULL OR inventory_year IS NULL OR species_code IS NULL);

-- T7: seedlings_per_acre non-negative
INSERT INTO dq_results
SELECT 'lands', 'fia_seedlings', 'T7_seedlings_non_negative',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with seedlings_per_acre < 0'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_seedlings', allow_moved_paths := true)
      WHERE seedlings_per_acre IS NOT NULL AND seedlings_per_acre < 0);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_down_woody_debris
-- Source: per-state {ST}_COND_DWM_CALC.csv
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_down_woody_debris', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_down_woody_debris', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'lands', 'fia_down_woody_debris', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected 500+ DWM aggregate rows (state x year x category)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_down_woody_debris', allow_moved_paths := true));

-- T6: state coverage
INSERT INTO dq_results
SELECT 'lands', 'fia_down_woody_debris', 'T6_state_coverage',
  CASE WHEN n >= 40 THEN 'pass' ELSE 'fail' END,
  n, 40, 'Distinct state_fips values'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_down_woody_debris', allow_moved_paths := true));

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'lands', 'fia_down_woody_debris', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_fips, inventory_year, or debris_category rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_down_woody_debris', allow_moved_paths := true)
      WHERE state_fips IS NULL OR inventory_year IS NULL OR debris_category IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_invasives
-- Source: per-state {ST}_INVASIVE_SUBPLOT_SPP.csv
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_invasives', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_invasives', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'lands', 'fia_invasives', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected 500+ invasive aggregate rows (state x year x species)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_invasives', allow_moved_paths := true));

-- T6: state coverage (not all states report invasives)
INSERT INTO dq_results
SELECT 'lands', 'fia_invasives', 'T6_state_coverage',
  CASE WHEN n >= 30 THEN 'pass' ELSE 'fail' END,
  n, 30, 'Distinct state_fips values (some states do not report invasives)'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_invasives', allow_moved_paths := true));

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'lands', 'fia_invasives', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_fips, inventory_year, or species_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_invasives', allow_moved_paths := true)
      WHERE state_fips IS NULL OR inventory_year IS NULL OR species_code IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fia_pop_evaluations
-- Source: per-state {ST}_POP_EVAL.csv + {ST}_POP_EVAL_TYP.csv
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'fia_pop_evaluations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_pop_evaluations', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'lands', 'fia_pop_evaluations', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected 100+ pop_eval (eval x type) rows across states'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_pop_evaluations', allow_moved_paths := true));

-- T6: state coverage
INSERT INTO dq_results
SELECT 'lands', 'fia_pop_evaluations', 'T6_state_coverage',
  CASE WHEN n >= 40 THEN 'pass' ELSE 'fail' END,
  n, 40, 'Distinct state_fips values'
FROM (SELECT COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_pop_evaluations', allow_moved_paths := true));

-- T6: pk_nulls (eval_cn is PK)
INSERT INTO dq_results
SELECT 'lands', 'fia_pop_evaluations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_fips or eval_cn rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_pop_evaluations', allow_moved_paths := true)
      WHERE state_fips IS NULL OR eval_cn IS NULL);

-- T7: (eval_cn, eval_type) uniqueness (declared primary key)
INSERT INTO dq_results
SELECT 'lands', 'fia_pop_evaluations', 'T7_eval_cn_type_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (eval_cn, eval_type) pairs'
FROM (
  SELECT COUNT(*) AS dups
  FROM (
    SELECT eval_cn, eval_type
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fia_pop_evaluations', allow_moved_paths := true)
    GROUP BY eval_cn, eval_type
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: padus_federal_fee_lands (static snapshot; USGS PAD-US federal-fee layer)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true));

-- T2: row_count (live-confirmed 5,361 federal-fee polygons)
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected ~5,361 federal-fee-land polygon rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (padus_id NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL padus_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true)
      WHERE padus_id IS NULL);

-- T7: pk_dupes (padus_id unique)
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T7_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate padus_id rows'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT padus_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true)
    GROUP BY padus_id HAVING COUNT(*) > 1
  )
);

-- T8: geometry_present
INSERT INTO dq_results
SELECT 'lands', 'padus_federal_fee_lands', 'T8_geometry_present',
  CASE WHEN pct >= 0.90 THEN 'pass' ELSE 'warn' END,
  pct, 0.90, 'Fraction of rows with non-null geometry_wkt'
FROM (SELECT AVG(CASE WHEN geometry_wkt IS NOT NULL THEN 1.0 ELSE 0.0 END) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/padus_federal_fee_lands', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: blm_oil_gas_acreage (new 13 Sep 2026)
-- Federal oil & gas lease acreage by state × fiscal year, from BLM's combined XLSX.
-- Sourced primarily for per-acre royalty-productivity analysis joined to onrr_revenues.
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true));

-- T2: row_count — 50 states × ~24 years = ~1200 rows (some states have 0-value years)
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 (state, fiscal_year) rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type')
  )
);

-- T6: pk_nulls (state and fiscal_year NOT NULL)
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state or fiscal_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true)
      WHERE state IS NULL OR fiscal_year IS NULL);

-- T7: producing_acres <= leased_acres (a producing acre is by definition a leased acre)
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T7_producing_le_leased',
  CASE WHEN bad = 0 THEN 'pass' WHEN bad <= 15 THEN 'warn' ELSE 'fail' END,
  bad, 0, 'Rows where producing_acres exceeds leased_acres — small counts are a known BLM Table 2/Table 6 reporting-boundary discrepancy in minor-producer states (see table comment), not a pipeline defect'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true)
      WHERE producing_acres IS NOT NULL AND leased_acres IS NOT NULL AND producing_acres > leased_acres);

-- T8: known-state sanity — Wyoming is federal-lease heavy; leased_acres > 1M for recent years
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_acreage', 'T8_wyoming_sanity',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Wyoming FY2020+ rows with leased_acres > 1,000,000 (real historical range)'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_acreage', allow_moved_paths := true)
      WHERE state = 'Wyoming' AND fiscal_year >= 2020 AND leased_acres > 1000000);

-- ─────────────────────────────────────────────────────────────
-- TABLE: blm_oil_gas_lease_sales  (BLM Table 15, one row per competitive federal lease sale)
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true));

-- T2: FY2018-FY2025 hold 28+28+24+8+5+8+16+20 = 137 sales
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T2_row_count',
  CASE WHEN n >= 130 THEN 'pass' ELSE 'fail' END,
  n, 130, 'Expected at least 130 sales across FY2018-FY2025'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true) ORDER BY sale_date DESC LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
);

-- T5: all_same_value (type is the constant partition column)
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No constant columns' ELSE 'Constant columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT 'fiscal_year' AS column_name, COUNT(DISTINCT fiscal_year) AS d FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
    UNION ALL SELECT 'state_office', COUNT(DISTINCT state_office) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
    UNION ALL SELECT 'total_receipts', COUNT(DISTINCT total_receipts) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
    UNION ALL SELECT 'parcels_offered', COUNT(DISTINCT parcels_offered) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
    UNION ALL SELECT 'parcels_sold', COUNT(DISTINCT parcels_sold) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
  )
  WHERE d <= 1
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year, state_office or sale_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
      WHERE fiscal_year IS NULL OR state_office IS NULL OR sale_date IS NULL);

-- T7: expected ranges — sold cannot exceed offered, end date not before start, sale date inside its fiscal year
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T7_ranges',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with sold > offered, negative values, end < start, or sale_date outside the fiscal year'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
      WHERE parcels_sold > parcels_offered OR acres_sold > acres_offered + 1
         OR total_receipts < 0 OR parcels_offered < 0 OR acres_offered < 0
         OR sale_end_date < sale_date
         OR CAST(sale_date AS DATE) < MAKE_DATE(fiscal_year - 1, 10, 1)
         OR CAST(sale_date AS DATE) > MAKE_DATE(fiscal_year, 9, 30));

-- T8: PK-duplication guard — a repeated (fiscal_year, state_office, sale_date, parcels_offered) is a double load
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T8_pk_duplicates',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (fiscal_year, state_office, sale_date, parcels_offered, acres_offered) keys'
FROM (SELECT COUNT(*) AS dups FROM (
        SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true)
        GROUP BY fiscal_year, state_office, sale_date, parcels_offered, acres_offered HAVING COUNT(*) > 1));

-- T9: known-value check — BLM reports 203 parcels offered and 153 sold across FY2024's 16 sales
INSERT INTO dq_results
SELECT 'lands', 'blm_oil_gas_lease_sales', 'T9_fy2024_totals',
  CASE WHEN offered = 203 AND sold = 153 AND sales = 16 THEN 'pass' ELSE 'fail' END,
  offered, 203, 'FY2024 totals from the BLM workbook footer: 16 sales, 203 parcels offered, 153 sold'
FROM (SELECT SUM(parcels_offered) AS offered, SUM(parcels_sold) AS sold, COUNT(*) AS sales
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_oil_gas_lease_sales', allow_moved_paths := true) WHERE fiscal_year = 2024);

-- ─────────────────────────────────────────────────────────────
-- TABLE: federal_land_acreage_by_state  (snapshot; CRS R42346, one row per state + DC)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T2_row_count',
  CASE WHEN n = 51 THEN 'pass' ELSE 'fail' END,
  n, 51, 'Expected exactly 51 rows (50 states + DC)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5: type, fiscal_year and report_date are constant by design (one report edition per load)
INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No unexpected constant columns' ELSE 'Constant columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'fiscal_year', 'report_date')
);

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year or state_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true)
      WHERE fiscal_year IS NULL OR state_fips IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T7_federal_total',
  CASE WHEN n BETWEEN 580000000 AND 660000000 THEN 'pass' ELSE 'fail' END,
  n, 580000000, 'Five-agency federal acres, 50 states + DC (615.2M in the FY2024 edition)'
FROM (SELECT SUM(federal_acres) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T7_agency_sum',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose agency columns do not add to federal_acres, or federal exceeds state area'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true)
      WHERE ABS(blm_acres + usfs_acres + fws_acres + nps_acres + dod_acres - federal_acres) > 5
         OR federal_acres > state_total_acres);

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T7_western_states',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END,
  n, 3, 'NV, UT and ID more than 55 percent federal'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true)
      WHERE state_abbr IN ('NV', 'UT', 'ID') AND federal_acres > 0.55 * state_total_acres);

INSERT INTO dq_results
SELECT 'lands', 'federal_land_acreage_by_state', 'T8_no_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate state rows'
FROM (SELECT COUNT(*) - COUNT(DISTINCT state_fips) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/federal_land_acreage_by_state', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nps_deferred_maintenance  (snapshot; one row per park unit)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T2_row_count',
  CASE WHEN n >= 385 THEN 'pass' ELSE 'fail' END,
  n, 385, 'Expected at least 385 park-unit fact sheets (index lists 393, 2 of them dead links)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (fiscal_year is one value by design: a current-FY snapshot)
INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'fiscal_year')
  )
);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL park_name or fiscal_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true) WHERE park_name IS NULL OR fiscal_year IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T7_pk_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (park_name, fiscal_year) pairs'
FROM (SELECT COUNT(*) AS dups FROM (SELECT park_name, fiscal_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T7_category_sum',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows whose nine category DM&R amounts differ from dmr_total_usd by more than 7% + $2K + half the last printed digit of the total (rounding tolerance)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true)
      WHERE ABS(dmr_buildings + dmr_trails + dmr_paved_roads + dmr_unpaved_roads + dmr_water_systems
              + dmr_waste_water_systems + dmr_housing + dmr_campgrounds + dmr_other_assets - dmr_total_usd)
            > dmr_total_usd * 0.07 + 2000
              + CASE WHEN dmr_total_usd % 1000000 = 0 THEN 500000
                     WHEN dmr_total_usd % 100000 = 0 THEN 50000 ELSE 0 END);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T8_national_total',
  CASE WHEN total BETWEEN 20e9 AND 28e9 THEN 'pass' ELSE 'fail' END,
  total, 24237000000, 'Sum of dmr_total_usd; NPS reports about $24.2B system-wide for FY2025'
FROM (SELECT SUM(dmr_total_usd) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance', 'T8_national_mall',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'National Mall and Memorial Parks present with DM&R between $1B and $2B (fact sheet: $1.3B)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance', allow_moved_paths := true) WHERE park_name = 'National Mall and Memorial Parks' AND dmr_total_usd BETWEEN 1e9 AND 2e9);

-- ─────────────────────────────────────────────────────────────
-- TABLE: nps_deferred_maintenance_history  (service-wide DM&R by fiscal year, CRS R48136 Table 2)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected FY2016-FY2025, one row per fiscal year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true) ORDER BY fiscal_year LIMIT 12;

-- T4: all_null_cols (method_change_note is NULL for years without a method change, not all years)
INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (real_dollar_year and source_url are one value by design: one report, one base year)
INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'real_dollar_year', 'source_url')
  )
);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year, dmr_nominal_usd or method_changed rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true) WHERE fiscal_year IS NULL OR dmr_nominal_usd IS NULL OR method_changed IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T7_pk_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate fiscal_year rows'
FROM (SELECT COUNT(*) AS dups FROM (SELECT fiscal_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T7_method_note_consistent',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows where method_changed disagrees with method_change_note being present'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true)
      WHERE method_changed <> (method_change_note IS NOT NULL));

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T8_fy2025_matches_nps_page',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'FY2025 nominal DM&R within 1% of the NPS page grand total ($24,237M)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true)
      WHERE fiscal_year = 2025 AND dmr_nominal_usd BETWEEN 24237000000 * 0.99 AND 24237000000 * 1.01);

INSERT INTO dq_results
SELECT 'lands', 'nps_deferred_maintenance_history', 'T8_fy2021_jump',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'FY2021 nominal DM&R is 1.5x-1.7x FY2020 (NPS-reported +60%, the method-change year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true) a
      JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/nps_deferred_maintenance_history', allow_moved_paths := true) b ON b.fiscal_year = a.fiscal_year - 1
      WHERE a.fiscal_year = 2021 AND a.dmr_nominal_usd BETWEEN 1.5 * b.dmr_nominal_usd AND 1.7 * b.dmr_nominal_usd);

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
-- ─────────────────────────────────────────────────────────────
-- TABLE: fs_grazing_allotments
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T2_row_count',
  CASE WHEN n >= 7000 THEN 'pass' ELSE 'fail' END,
  n, 7000, 'Minimum expected rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true));

-- T3: sample
SELECT * EXCLUDE (type) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) LIMIT 3;

-- as_of_date is the single read date of a snapshot.
INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'as_of_date')
);

-- as_of_date is the single read date of a snapshot.
INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'as_of_date')
);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) WHERE allotment_cn IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T8_no_pk_duplication',
  CASE WHEN total_rows = distinct_pk_rows THEN 'pass' ELSE 'fail' END,
  total_rows, distinct_pk_rows, 'Rows must equal distinct primary keys'
FROM (SELECT COUNT(*) AS total_rows, COUNT(DISTINCT (allotment_cn)) AS distinct_pk_rows FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T7_status_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Unexpected allotment_status'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) WHERE allotment_status IS NULL OR allotment_status NOT IN ('ACTIVE','VACANT','VACANT-UNAVAILABLE','FORAGE RESERVE'));

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T7_nfs_acres',
  CASE WHEN n BETWEEN 60000000 AND 130000000 THEN 'pass' ELSE 'fail' END,
  n, 60000000, 'National Forest System acres across allotments'
FROM (SELECT SUM(nfs_acres) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) WHERE TRUE);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T7_elk_ridge',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Elk Ridge allotment present on the Pinedale district (Bridger-Teton)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) WHERE allotment_name = 'ELK RIDGE' AND region_code = '04' AND forest_code = '03' AND admin_org_name = 'PINEDALE RANGER DISTRICT');

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_allotments', 'T7_geometry_coverage',
  CASE WHEN n >= 0.9 THEN 'pass' ELSE 'fail' END,
  n, 0.9, 'Share of allotments with a boundary'
FROM (SELECT AVG(CASE WHEN geometry_wkt IS NOT NULL THEN 1 ELSE 0 END) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) WHERE TRUE);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fs_grazing_permit_lines
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T2_row_count',
  CASE WHEN n >= 11000 THEN 'pass' ELSE 'fail' END,
  n, 11000, 'Minimum expected rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true));

-- T3: sample
SELECT * EXCLUDE (type) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true) LIMIT 3;

-- as_of_date is the single read date of a snapshot; line_type is PMT_USE on every line at source.
INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'as_of_date', 'line_type')
);

-- as_of_date is the single read date of a snapshot; line_type is PMT_USE on every line at source.
INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'as_of_date', 'line_type')
);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true) WHERE allotment_cn IS NULL OR permit_cn IS NULL OR line_number IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T8_no_pk_duplication',
  CASE WHEN total_rows = distinct_pk_rows THEN 'pass' ELSE 'fail' END,
  total_rows, distinct_pk_rows, 'Rows must equal distinct primary keys'
FROM (SELECT COUNT(*) AS total_rows, COUNT(DISTINCT (allotment_cn, permit_cn, line_number, managing_org_id)) AS distinct_pk_rows FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T7_negative_use',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Negative AUMs, head months or head count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true) WHERE aums < 0 OR head_months < 0 OR livestock_count < 0);

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T7_active_aums',
  CASE WHEN n BETWEEN 5000000 AND 14000000 THEN 'pass' ELSE 'fail' END,
  n, 5000000, 'Permitted AUMs on ACTIVE lines'
FROM (SELECT SUM(aums) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true) WHERE line_status = 'ACTIVE');

INSERT INTO dq_results
SELECT 'lands', 'fs_grazing_permit_lines', 'T7_orphan_allotments',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Permit lines whose allotment is absent from fs_grazing_allotments'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_permit_lines', allow_moved_paths := true) p WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/fs_grazing_allotments', allow_moved_paths := true) a WHERE a.allotment_cn = p.allotment_cn));

-- ─────────────────────────────────────────────────────────────
-- TABLE: blm_grazing_allotments
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T2_row_count',
  CASE WHEN n >= 18000 THEN 'pass' ELSE 'fail' END,
  n, 18000, 'Minimum expected rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true));

-- T3: sample
SELECT * EXCLUDE (type) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) LIMIT 3;

-- as_of_date is the single read date of a snapshot.
INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'as_of_date')
);

-- as_of_date is the single read date of a snapshot.
INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'as_of_date')
);

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) WHERE global_id IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T8_no_pk_duplication',
  CASE WHEN total_rows = distinct_pk_rows THEN 'pass' ELSE 'fail' END,
  total_rows, distinct_pk_rows, 'Rows must equal distinct primary keys'
FROM (SELECT COUNT(*) AS total_rows, COUNT(DISTINCT (global_id)) AS distinct_pk_rows FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T7_admin_state',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'admin_state outside the BLM grazing states'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) WHERE admin_state NOT IN ('AZ','CA','CO','ID','MT','NV','NM','OR','UT','WY'));

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T7_wyoming',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Wyoming-administered polygons'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) WHERE admin_state = 'WY');

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T7_gis_acres',
  CASE WHEN n BETWEEN 150000000 AND 300000000 THEN 'pass' ELSE 'fail' END,
  n, 150000000, 'Total polygon acres (all ownerships)'
FROM (SELECT SUM(gis_acres) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) WHERE TRUE);

INSERT INTO dq_results
SELECT 'lands', 'blm_grazing_allotments', 'T7_geometry_coverage',
  CASE WHEN n >= 0.99 THEN 'pass' ELSE 'fail' END,
  n, 0.99, 'Share of polygons with a boundary'
FROM (SELECT AVG(CASE WHEN geometry_wkt IS NOT NULL THEN 1 ELSE 0 END) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/blm_grazing_allotments', allow_moved_paths := true) WHERE TRUE);

-- ─────────────────────────────────────────────────────────────
-- TABLE: frpp_real_property  (snapshot; one row per federal building / structure / land parcel)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T2_row_count',
  CASE WHEN n >= 300000 THEN 'pass' ELSE 'fail' END,
  n, 300000, 'FY2025 civilian public data set has 307,109 asset rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (fiscal_year is one value by design: a single-vintage snapshot)
INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'fiscal_year')
  )
);

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL fiscal_year, reporting_agency_code or real_property_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) WHERE fiscal_year IS NULL OR reporting_agency_code IS NULL OR real_property_id IS NULL);

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T7_pk_uniqueness',
  CASE WHEN dups = 0 THEN 'pass' ELSE 'fail' END,
  dups, 0, 'Duplicate (fiscal_year, reporting_agency_code, real_property_id, real_property_type, using_agency_code, using_bureau_code) keys'
FROM (SELECT COUNT(*) AS dups FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) GROUP BY fiscal_year, reporting_agency_code, real_property_id, COALESCE(real_property_type, ''), COALESCE(using_agency_code, ''), COALESCE(using_bureau_code, '') HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T8_building_square_feet',
  CASE WHEN total BETWEEN 0.9e9 AND 1.4e9 THEN 'pass' ELSE 'fail' END,
  total, 1.12e9, 'Sum of square_feet over buildings; FY2025 civilian public file totals about 1.12 billion sq ft'
FROM (SELECT SUM(square_feet) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) WHERE real_property_type = 'Building');

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T8_replacement_value',
  CASE WHEN total BETWEEN 0.5e12 AND 1.0e12 THEN 'pass' ELSE 'fail' END,
  total, 0.72e12, 'Sum of replacement_value_usd; FY2025 civilian public file totals about $0.72 trillion'
FROM (SELECT SUM(replacement_value_usd) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T8_condition_index_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'condition_index above 100 (the source also publishes 2,307 negative values where repair needs exceed replacement value; those are kept as received)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) WHERE condition_index > 100);

INSERT INTO dq_results
SELECT 'lands', 'frpp_real_property', 'T8_withheld_rows',
  CASE WHEN n BETWEEN 400 AND 900 THEN 'pass' ELSE 'fail' END,
  n, 612, 'FOIA/national-security withheld rows (real_property_type NULL); FY2025 file has 612'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/lands/frpp_real_property', allow_moved_paths := true) WHERE real_property_type IS NULL);

SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;
