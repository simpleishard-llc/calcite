-- dq-lookback: 1
-- U.S. Housing Data Quality Checks
-- Schema: housing
-- Tables: house_price_index, nmdb_outstanding_mortgages, building_permits, fair_market_rents, income_limits, homeless_shelter_census
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 exclude partition columns ('type','year' for all; also 'state' for the HUD tables).
-- fair_market_rents/income_limits are disabled when HUD_TOKEN is absent, so their
-- checks fail-fast (0 rows) in that configuration — expected, not a data defect.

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
-- TABLE: house_price_index (FHFA snapshot; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'house_price_index', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'house_price_index', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 index observation rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'house_price_index', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'house_price_index', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'house_price_index', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL place_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/house_price_index', allow_moved_paths := true) WHERE place_id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: county_house_price_index (FHFA annual county HPI snapshot; partition col: type)
-- ~106K county-year rows expected (3,000+ counties, 1975-latest).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 county-year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips or data_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true)
  WHERE county_fips IS NULL OR data_year IS NULL);

-- T7: HPI is a positive index; annual change beyond +/-100% would indicate a units mix-up
-- (percent vs fraction) rather than a real county move.
INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with hpi<=0 or |annual_change_pct|>100 or year outside 1975-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true)
  WHERE hpi <= 0 OR ABS(annual_change_pct) > 100 OR data_year < 1975 OR data_year > 2100);

-- T8: (county_fips, data_year) must be unique.
INSERT INTO dq_results
SELECT 'housing', 'county_house_price_index', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (county_fips, data_year) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips, data_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/county_house_price_index', allow_moved_paths := true)
  GROUP BY county_fips, data_year HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: zip_house_price_index (FHFA annual HPI snapshot; partition col: type)
-- ~690K ZIP-year rows expected (about 19,000 ZIPs, 1975-latest).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T2_row_count',
  CASE WHEN n >= 500000 THEN 'pass' ELSE 'fail' END, n, 500000, 'Expected >=500000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL zip5 or data_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true)
  WHERE zip5 IS NULL OR data_year IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with hpi<=0 or |annual_change_pct|>500 or year outside 1975-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true)
  WHERE hpi <= 0 OR ABS(annual_change_pct) > 500 OR data_year < 1975 OR data_year > 2100);

INSERT INTO dq_results
SELECT 'housing', 'zip_house_price_index', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (zip5, data_year) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT zip5, data_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/zip_house_price_index', allow_moved_paths := true)
  GROUP BY zip5, data_year HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: nmdb_outstanding_mortgages (FHFA NMDB outstanding mortgage statistics; partition col: type)
-- ~545K rows expected (5 geography levels, 4 markets, 37 series, 2013Q1-latest quarter).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T2_row_count',
  CASE WHEN n >= 500000 THEN 'pass' ELSE 'fail' END, n, 500000, 'Expected >=500000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

-- suppressed is 0 on every published row today (a real constant; 1 marks a suppressed cell), so it is excluded.
INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'suppressed')));

INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key column rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true)
  WHERE geo_level IS NULL OR geo_id IS NULL OR market IS NULL OR period IS NULL OR series_id IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with PCT_* outside 0-100, AVE_INTRATE outside 0-20, or year outside 2013-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true)
  WHERE (series_id LIKE 'PCT\_%' ESCAPE '\' AND (value_loan_weighted < 0 OR value_loan_weighted > 100.5
          OR value_upb_weighted < 0 OR value_upb_weighted > 100.5))
     OR (series_id = 'AVE_INTRATE' AND (value_loan_weighted < 0 OR value_loan_weighted > 20))
     OR data_year < 2013 OR data_year > 2100);

-- T7b: the five interest-rate bands partition All Mortgages, so national PCT_INTRATE_* must sum to ~100.
INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T7b_rate_bands_sum',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'National/All Mortgages quarters whose five rate bands do not sum to 100 +/- 1'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT period, SUM(value_loan_weighted) AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true)
  WHERE geo_level = 'National' AND market = 'All Mortgages' AND series_id LIKE 'PCT\_INTRATE\_%' ESCAPE '\'
  GROUP BY period HAVING ABS(SUM(value_loan_weighted) - 100) > 1));

INSERT INTO dq_results
SELECT 'housing', 'nmdb_outstanding_mortgages', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (geo_level, geo_id, market, period, series_id) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT geo_level, geo_id, market, period, series_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/nmdb_outstanding_mortgages', allow_moved_paths := true)
  GROUP BY geo_level, geo_id, market, period, series_id HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: tract_house_price_index (FHFA annual HPI snapshot; partition col: type)
-- ~2.18M tract-year rows expected (about 64,000 tracts, 1975-latest).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T2_row_count',
  CASE WHEN n >= 2000000 THEN 'pass' ELSE 'fail' END, n, 2000000, 'Expected >=2000000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL tract_geoid or data_year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true)
  WHERE tract_geoid IS NULL OR data_year IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with hpi<=0 or |annual_change_pct|>500 or year outside 1975-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true)
  WHERE hpi <= 0 OR ABS(annual_change_pct) > 500 OR data_year < 1975 OR data_year > 2100);

INSERT INTO dq_results
SELECT 'housing', 'tract_house_price_index', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (tract_geoid, data_year) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT tract_geoid, data_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/tract_house_price_index', allow_moved_paths := true)
  GROUP BY tract_geoid, data_year HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: homeless_shelter_census (NYC DHS Daily Report; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true));

-- ~4,721 distinct calendar dates expected across the historical (2013-08-21 to
-- 2021-02-28) and current (2021-03-01 onward) resources, a clean non-overlapping
-- boundary; 4,000 leaves headroom for a dqRowLimit-style partial DQ fetch without
-- false-failing.
INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T2_row_count',
  CASE WHEN n >= 4000 THEN 'pass' ELSE 'fail' END, n, 4000, 'Expected >=4000 daily census rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL date_of_census rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true) WHERE date_of_census IS NULL);

-- Citywide DHS census has run in the tens-of-thousands since 2013; a sane sanity
-- band catches a unit mix-up (e.g. thousands vs individuals) without false-failing
-- on real long-run growth (2013 ~50K -> 2026 ~84K, both confirmed live).
INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T7_value_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with total_individuals_in_shelter outside [10000, 250000]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true)
  WHERE total_individuals_in_shelter IS NOT NULL
    AND (total_individuals_in_shelter < 10000 OR total_individuals_in_shelter > 250000));

INSERT INTO dq_results
SELECT 'housing', 'homeless_shelter_census', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate date_of_census rows (historical/current overlap not dropped)'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT date_of_census, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeless_shelter_census', allow_moved_paths := true)
  GROUP BY date_of_census HAVING COUNT(*) > 1
));

-- ─────────────────────────────────────────────────────────────
-- TABLE: hud_pit_counts_by_coc (HUD PIT counts, CoC grain, long format; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true));

-- Long-format melt of ~390 CoCs x up to ~1,300 metric columns across 19 years (2007-2025);
-- 2,000,000 leaves headroom below the ~2.6M full estimate for a dqRowLimit-style partial fetch.
INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T2_row_count',
  CASE WHEN n >= 2000000 THEN 'pass' ELSE 'fail' END, n, 2000000, 'Expected >=2,000,000 melted rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    -- coc_category is null pre-2024 by design (not published before 2024), so excluded here
    -- rather than flagged as a regression.
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'coc_category')));

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/coc_number/metric_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true)
  WHERE year IS NULL OR coc_number IS NULL OR metric_name IS NULL);

-- National PIT overall-homeless total has run ~550K-650K in recent years; 1,000,000 gives
-- headroom above the national 'TOTAL' row (the largest single count in the table) without
-- masking a units mix-up (e.g. a rate mistakenly written as a raw count).
INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T7_value_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with count outside [0, 1000000]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true)
  WHERE count < 0 OR count > 1000000);

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_coc', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, coc_number, metric_name) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, coc_number, metric_name, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_coc', allow_moved_paths := true)
  GROUP BY year, coc_number, metric_name HAVING COUNT(*) > 1
));

-- ─────────────────────────────────────────────────────────────
-- TABLE: hud_pit_counts_by_state (HUD PIT counts, state grain, long format; partition col: type)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true));

-- ~55-60 states/territories (+ the national 'Total' row) x up to ~1,300 metric columns across
-- 18 years; 300,000 leaves headroom below the ~394K full estimate.
INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T2_row_count',
  CASE WHEN n >= 300000 THEN 'pass' ELSE 'fail' END, n, 300000, 'Expected >=300,000 melted rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year/state_abbr/metric_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true)
  WHERE year IS NULL OR state_abbr IS NULL OR metric_name IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T7_value_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with count outside [0, 1000000]'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true)
  WHERE count < 0 OR count > 1000000);

INSERT INTO dq_results
SELECT 'housing', 'hud_pit_counts_by_state', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, state_abbr, metric_name) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, state_abbr, metric_name, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_pit_counts_by_state', allow_moved_paths := true)
  GROUP BY year, state_abbr, metric_name HAVING COUNT(*) > 1
));

-- ─────────────────────────────────────────────────────────────
-- TABLE: building_permits (Census BPS; partition cols: type, year)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'building_permits', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'building_permits', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 county-year permit rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'building_permits', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'building_permits', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'building_permits', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL county_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits', allow_moved_paths := true) WHERE county_fips IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: building_permits_place (Census BPS place grain; partition cols: type, year)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true));

-- ~20,000 places per year across the four regional files; one year clears 15,000
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T2_row_count',
  CASE WHEN n >= 15000 THEN 'pass' ELSE 'fail' END, n, 15000, 'Expected >=15000 place-year permit rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      -- footnote_code and central_city are populated only on the minority of rows Census flags
      AND column_name NOT IN ('type', 'year', 'footnote_code', 'central_city')));

-- Every row must be locatable. place_geoid is deliberately NULL on MCD-reported and
-- unincorporated rows (the majority nationally), so requiring it would fail on correct data —
-- what must always hold is that the row carries a county and some identity.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with no county_fips or no identity'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true)
      WHERE county_fips IS NULL OR jurisdiction_type IS NULL);

-- T7: all four Census regions present — the table is assembled from four separate regional
-- files, so a silently-404ing or mis-encoded region path would drop a quarter of the country
-- while every other check still passed.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_region_coverage',
  CASE WHEN n = 4 THEN 'pass' ELSE 'fail' END, n, 4, 'Distinct region_code values (expect all 4)'
FROM (SELECT COUNT(DISTINCT region_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true));

-- T7: place grain is genuinely finer than the county table it complements
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_place_grain',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END, n, 10000, 'Distinct place_geoid values'
FROM (SELECT COUNT(DISTINCT place_geoid) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true));

-- T7: the documented key really is unique. place_geoid alone is NOT a key — a jurisdiction
-- straddling a county line is reported once per county part, MCD-reported rows share the 00000
-- place code, and the 99990 unincorporated sentinel recurs once per county. A duplicate here
-- means either the grain changed upstream or a region file was ingested twice.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_key_unique',
  CASE WHEN dupes = 0 THEN 'pass' ELSE 'fail' END, dupes, 0,
  'Duplicate (state_fips, place_fips, mcd_fips, county_fips, year) rows'
FROM (SELECT COUNT(*) AS dupes FROM (
  SELECT state_fips, place_fips, mcd_fips, county_fips, year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true)
  GROUP BY state_fips, place_fips, mcd_fips, county_fips, year HAVING COUNT(*) > 1));

-- T7: a synthesised GEOID must never appear. place_geoid is emitted only for a real place code,
-- so a 00000/99990 suffix here means the sentinel guard regressed and joins would silently merge
-- every township in a county into one nonexistent place.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_no_sentinel_geoid',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'place_geoid built from a 00000/99990 sentinel'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true)
      WHERE place_geoid IS NOT NULL AND (place_geoid LIKE '%00000' OR place_geoid LIKE '%99990'));

-- T7: MCD-reported rows are the majority nationally; their absence means the MCD identity was
-- dropped and those jurisdictions silently lost their only join key.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_mcd_identity',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Rows carrying an mcd_geoid'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true)
      WHERE mcd_geoid IS NOT NULL);

-- T7: the unincorporated sentinel is present and is a minority of rows — all-true or all-false
-- both mean the 99990 flag stopped tracking the data
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_unincorporated_flag',
  CASE WHEN n_true > 0 AND n_true < n_all THEN 'pass' ELSE 'fail' END, n_true, 1,
  'Rows flagged is_unincorporated_area (expect a nonzero minority)'
FROM (SELECT COUNT(*) FILTER (WHERE is_unincorporated_area) AS n_true, COUNT(*) AS n_all
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true));

-- T7: months_reported must sit in its documented 0-12 domain; anything else means the
-- positional field mapping has drifted against a future file layout
INSERT INTO dq_results
SELECT 'housing', 'building_permits_place', 'T7_months_reported_domain',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'months_reported outside 0-12'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_place', allow_moved_paths := true)
      WHERE months_reported IS NOT NULL AND (months_reported < 0 OR months_reported > 12));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fair_market_rents (HUD; partition cols: type, year, state)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 county-year FMR rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL hud_area_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true) WHERE hud_area_code IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'fair_market_rents', 'T7_current_fiscal_year',
  CASE WHEN newest >= expected THEN 'pass' ELSE 'fail' END, newest, expected,
  'Newest FMR year must reach the federal fiscal year in effect (starts October 1)'
FROM (SELECT MAX(CAST(year AS INTEGER)) AS newest,
             year(current_date + INTERVAL 3 MONTH) AS expected
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/fair_market_rents', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: income_limits (HUD; partition cols: type, year, state)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Expected >=100 state-year income-limit rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL state_fips rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true) WHERE state_fips IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'income_limits', 'T7_state_abbr_case',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'state_abbr rows that are not upper-case'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits', allow_moved_paths := true) WHERE state_abbr <> upper(state_abbr));

-- ─────────────────────────────────────────────────────────────
-- TABLE: income_limits_county (HUD; partition cols: type, year, state)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'income_limits_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'income_limits_county', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 area-year income-limit rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'income_limits_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'income_limits_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'income_limits_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL hud_area_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/income_limits_county', allow_moved_paths := true) WHERE hud_area_code IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: hmda_lar (CFPB HMDA loan-level CSV; partition cols: type, year, state)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'hmda_lar', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'hmda_lar', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 loan-level rows (dqRowLimit caps each year x state at 200000)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'hmda_lar', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'state')));

INSERT INTO dq_results
SELECT 'housing', 'hmda_lar', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'state')));

-- No single-column PK (grain is the CFPB record order within a year x state file).
-- census_tract is the column this table exists to carry, so a NOT NULL check on it
-- stands in for T6 — a NULL here silently defeats the whole reason hmda_lar exists.
INSERT INTO dq_results
SELECT 'housing', 'hmda_lar', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'NULL census_tract rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_lar', allow_moved_paths := true) WHERE census_tract IS NULL);

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
-- ============================================================================
-- T1/T2 — tables previously absent from this file entirely.
-- A table with no checks emits no dq rows, which reads as healthy rather than as
-- untested; that is how four zero-row geo tables went unnoticed. Existence +
-- row_count only — deliberately minimal, to be deepened per table.
-- ============================================================================

CREATE TEMP TABLE dq_existence_counts (tbl VARCHAR, n BIGINT);
INSERT INTO dq_existence_counts SELECT 'hmda_applicant_demographics' AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_applicant_demographics', allow_moved_paths := true) LIMIT 1)) AS n;
INSERT INTO dq_existence_counts SELECT 'hmda_loans'                 , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hmda_loans', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts SELECT 'hud_subsidized_county'      , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_subsidized_county', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts SELECT 'hud_subsidized_housing'     , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hud_subsidized_housing', allow_moved_paths := true) LIMIT 1));
INSERT INTO dq_existence_counts SELECT 'opportunity_zones'          , (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/opportunity_zones', allow_moved_paths := true) LIMIT 1));

INSERT INTO dq_results
SELECT 'housing', tbl, 'existence',
       CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
       n, 1,
       CASE WHEN n > 0 THEN 'readable' ELSE 'NO ROWS — table unreadable or never written' END
FROM dq_existence_counts;


SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;

-- ─────────────────────────────────────────────────────────────
-- TABLE: cfpb_mortgage_performance (CFPB Mortgage Performance Trends snapshot; partition col: type)
-- national + 51 states + ~310 metros + 33 nonmetro remainders + ~509 counties, 2008-01 onward (~219+ months) = ~200k rows.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T2_row_count',
  CASE WHEN n >= 150000 THEN 'pass' ELSE 'fail' END, n, 150000, 'Expected >=150000 geography x month rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true) WHERE geo_level = 'county' AND geo_fips = '01073' ORDER BY month LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T3_levels_present',
  CASE WHEN n = 5 THEN 'pass' ELSE 'fail' END, n, 5, 'Distinct geo_level values (national, state, metro, nonmetro, county)'
FROM (SELECT COUNT(DISTINCT geo_level) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true));

-- state_abbr is populated only for county rows, so it is legitimately null for the other levels
-- (not fully null overall); no exclusion needed for T4.
INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL geo_level, geo_fips or month rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true)
  WHERE geo_level IS NULL OR geo_fips IS NULL OR month IS NULL);

-- T7: values are percents of mortgages (0-100). The national 90+ rate peaked near 8% in 2010
-- and sits near 0.5-1% now; a counts/fractions mix-up shows as a range failure. County FIPS must
-- be 5 digits and state FIPS 2 digits (quote-stripping), months must start at 2008-01.
INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with a pct outside [0,100], bad FIPS length, or month before 2008-01'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true)
  WHERE pct_30_89_delinquent < 0 OR pct_30_89_delinquent > 100
    OR pct_90_plus_delinquent < 0 OR pct_90_plus_delinquent > 100
    OR (geo_level = 'county' AND LENGTH(geo_fips) <> 5)
    OR (geo_level = 'state' AND LENGTH(geo_fips) <> 2)
    OR month < '2008-01');

-- T8: (geo_level, geo_fips, month) must be unique (the two bucket files must merge, not duplicate).
INSERT INTO dq_results
SELECT 'housing', 'cfpb_mortgage_performance', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (geo_level, geo_fips, month) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT geo_level, geo_fips, month FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/cfpb_mortgage_performance', allow_moved_paths := true)
  GROUP BY geo_level, geo_fips, month HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: hvs_homeownership_by_age (Census HVS Table 12 snapshot; partition col: type)
-- 18 age groups x 1982-latest (~44 years) = ~790 rows expected.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T2_row_count',
  CASE WHEN n >= 750 THEN 'pass' ELSE 'fail' END, n, 750, 'Expected >=750 year x age-group rows (1982 onward)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true) WHERE age_group = '30_34' ORDER BY data_year LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL data_year or age_group rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true)
  WHERE data_year IS NULL OR age_group IS NULL);

-- T7: rates are percentages in (0,100]; owner + renter must equal total; the national
-- 1982 rate is ~64.8% and 30-34 in 1982 is ~57%, so a units mix-up shows as a range failure.
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with rate outside (0,100], owner>total, or year outside 1982-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true)
  WHERE homeownership_rate_pct <= 0 OR homeownership_rate_pct > 100
    OR households_owner_thousands > households_total_thousands
    OR data_year < 1982 OR data_year > 2100);

-- T8: (data_year, age_group) must be unique (revised columns must replace, not duplicate).
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_age', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (data_year, age_group) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT data_year, age_group FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_age', allow_moved_paths := true)
  GROUP BY data_year, age_group HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: homeowners_insurance_cost_state (Census ACS 1-year PUMS; state x survey year)
-- 51 rows per year (50 states + DC); no 2020 survey year.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T2_row_count',
  CASE WHEN n >= 51 THEN 'pass' ELSE 'fail' END, n, 51, 'At least one year of 51 states'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true) ORDER BY year, state_fips LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type'));

-- year is excluded: a scoped or first run may hold a single survey year.
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year'));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or measure rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true)
  WHERE year IS NULL OR state_fips IS NULL OR owner_households IS NULL OR households_with_premium IS NULL
    OR mean_annual_premium_usd IS NULL OR median_annual_premium_usd IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows outside state/year/cost/count domains'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true)
  WHERE NOT regexp_full_match(state_fips, '[0-9]{2}')
    OR year < 2007 OR year = 2020
    OR mean_annual_premium_usd NOT BETWEEN 200 AND 10000
    OR p25_annual_premium_usd > median_annual_premium_usd
    OR median_annual_premium_usd > p75_annual_premium_usd
    OR households_with_premium > owner_households
    OR households_with_premium < owner_households * 0.4
    OR sample_households_with_premium < 300);

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T7_states_per_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Survey years without exactly 51 states'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true)
  GROUP BY year HAVING COUNT(DISTINCT state_fips) <> 51));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_cost_state', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, state_fips) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, state_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_cost_state', allow_moved_paths := true)
  GROUP BY year, state_fips HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: hvs_homeownership_by_state (Census HVS Tables 3, 15 and B-3; partition col: type)
-- Quarterly 2005Q1 onward x 51 (>=4,400) plus annual 1984 onward x 52 (>=2,180).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T2_row_count',
  CASE WHEN n >= 6600 THEN 'pass' ELSE 'fail' END, n, 6600, 'Expected >=6600 state x period rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true) WHERE state_fips = '11' ORDER BY data_year DESC, period LIMIT 8;

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year'));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'geo_level'));

-- geo_level (42 national rows among 6,600) is counted exactly: approx_unique can read it as 1.
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T5_geo_levels',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'Distinct geo_level values (state, national)'
FROM (SELECT COUNT(DISTINCT geo_level) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL state_name, data_year or period rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  WHERE state_name IS NULL OR data_year IS NULL OR period IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with rate outside [20,95], margin outside (0,15], bad period/quarter pairing or missing state_fips'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  WHERE homeownership_rate_pct < 20 OR homeownership_rate_pct > 95
    OR margin_of_error_pct <= 0 OR margin_of_error_pct > 15
    OR (period = 'annual') <> (quarter IS NULL)
    OR (period <> 'annual' AND period <> 'Q' || quarter)
    OR (geo_level = 'state') <> (state_fips IS NOT NULL)
    OR data_year < 1984 OR data_year > 2100);

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T7_margin_coverage',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'State rows lacking a margin where Census publishes one (all quarterly; annual 2008+ except 2022)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  WHERE geo_level = 'state' AND margin_of_error_pct IS NULL
    AND (period <> 'annual' OR (data_year >= 2008 AND data_year <> 2022)));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T7_states_per_period',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Periods without exactly 51 state rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT data_year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  WHERE geo_level = 'state' GROUP BY data_year, period HAVING COUNT(*) <> 51));

-- Published figures: DC 1984 annual 37.3; Alabama 2025 Q1 72.6 +/- 2.8.
INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T7_published_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'Known published estimates present with their values'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  WHERE (state_fips = '11' AND data_year = 1984 AND period = 'annual' AND ROUND(homeownership_rate_pct, 1) = 37.3)
    OR (state_fips = '01' AND data_year = 2025 AND period = 'Q1' AND ROUND(homeownership_rate_pct, 1) = 72.6
      AND ROUND(margin_of_error_pct, 1) = 2.8));

INSERT INTO dq_results
SELECT 'housing', 'hvs_homeownership_by_state', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (state_name, data_year, period) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT state_name, data_year, period FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/hvs_homeownership_by_state', allow_moved_paths := true)
  GROUP BY state_name, data_year, period HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: soc_parking_type (Census Characteristics of New Housing, parking_cust.xls; partition col: type)
-- 4 categories x 5 regions x 1971-2025 (55 years) = 1,100 rows expected.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T2_row_count',
  CASE WHEN n >= 1100 THEN 'pass' ELSE 'fail' END, n, 1100, 'Expected >=1,100 category x region x year rows (1971 onward)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true) WHERE house_category = 'all' AND region = 'united_states' ORDER BY data_year DESC LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL data_year, house_category, region or houses_total_thousands rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true)
  WHERE data_year IS NULL OR house_category IS NULL OR region IS NULL OR houses_total_thousands IS NULL);

-- T7: national all-category 2025 must be ~1,005 thousand houses with 9% no garage or carport
-- (the published figure); percents in [0,100]; the four regions must sum to the national
-- total within rounding (4 x 0.5 thousand), which catches a shifted column or block.
INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with percent outside [0,100], year outside 1971-2100, 2025 national all-category not 1005k / 9% no garage, or regions not summing to the US total'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true)
    WHERE data_year < 1971 OR data_year > 2100
      OR pct_garage_1_car NOT BETWEEN 0 AND 100 OR pct_garage_2_car NOT BETWEEN 0 AND 100
      OR pct_carport NOT BETWEEN 0 AND 100 OR pct_no_garage_or_carport NOT BETWEEN 0 AND 100)
  + (SELECT CASE WHEN COUNT(*) = 0 THEN 1 ELSE 0 END FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true) WHERE house_category = 'all' AND region = 'united_states'
        AND data_year = 2025 AND houses_total_thousands = 1005 AND pct_no_garage_or_carport = 9)
  + (SELECT COUNT(*) FROM (
      SELECT u.data_year, u.house_category FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true) u
      JOIN (SELECT data_year, house_category, SUM(houses_total_thousands) AS s FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true)
            WHERE region <> 'united_states' GROUP BY data_year, house_category) r
        ON u.data_year = r.data_year AND u.house_category = r.house_category
      WHERE u.region = 'united_states' AND ABS(u.houses_total_thousands - r.s) > 3)) AS n);

-- T8: (data_year, house_category, region) must be unique.
INSERT INTO dq_results
SELECT 'housing', 'soc_parking_type', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (data_year, house_category, region) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT data_year, house_category, region FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_parking_type', allow_moved_paths := true)
  GROUP BY data_year, house_category, region HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: homeowners_insurance_zip (Treasury FIO 2018-2022 snapshot; partition col: type)
-- One-time release: 25,593 ZIP Codes x 5 years = 127,965 rows.
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T2_row_count',
  CASE WHEN n >= 127000 THEN 'pass' ELSE 'fail' END, n, 127000, 'Expected 127,965 ZIP x year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true) ORDER BY zip, data_year LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or measure rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true)
  WHERE zip IS NULL OR data_year IS NULL OR policy_count_decile IS NULL OR claim_frequency IS NULL OR claim_severity_usd IS NULL OR paid_loss_ratio IS NULL OR premium_per_policy_usd IS NULL);

-- T7: ZIP format, year and decile domains, positive premium, and policy-count rates within [0,1].
-- claim_severity_usd, paid_loss_ratio and claim_frequency are legitimately negative or large
-- in the published file (recoveries, very small ZIP books) and are not range-checked per row.
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows outside zip/year/decile/premium/rate domains'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true)
  WHERE NOT regexp_full_match(zip, '[0-9]{5}')
    OR data_year NOT BETWEEN 2018 AND 2022
    OR policy_count_decile NOT BETWEEN 1 AND 10
    OR premium_per_policy_usd <= 0 OR premium_per_policy_usd > 100000
    OR nonrenewal_rate NOT BETWEEN 0 AND 1
    OR nonpayment_cancellation_rate NOT BETWEEN 0 AND 1
    OR other_cancellation_rate NOT BETWEEN 0 AND 1);

-- T7a: the three renewal/cancellation rates are null for Texas ZIP Codes (not reported) and
-- present everywhere else.
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T7_texas_unreported_rates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Texas rows with a rate, or other rows missing one'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT nonrenewal_rate, nonpayment_cancellation_rate, other_cancellation_rate,
    (zip LIKE '733%' OR zip LIKE '885%' OR SUBSTRING(zip, 1, 3) BETWEEN '750' AND '799') AS is_tx
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true))
  WHERE (is_tx AND COALESCE(nonrenewal_rate, nonpayment_cancellation_rate, other_cancellation_rate) IS NOT NULL)
    OR (NOT is_tx AND (nonrenewal_rate IS NULL OR nonpayment_cancellation_rate IS NULL
      OR other_cancellation_rate IS NULL)));

-- T7b: the national median ZIP premium is about 1,500 USD; a column mix-up moves it far off.
INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T7_median_premium',
  CASE WHEN n BETWEEN 1000 AND 2500 THEN 'pass' ELSE 'fail' END, n, 1500, 'Median ZIP premium per policy (USD)'
FROM (SELECT CAST(MEDIAN(premium_per_policy_usd) AS BIGINT) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'homeowners_insurance_zip', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (zip, data_year) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT zip, data_year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/homeowners_insurance_zip', allow_moved_paths := true)
  GROUP BY zip, data_year HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: naic_homeowners_by_state (NAIC Market Share Report line 04 state totals; partition col: type)
-- Data years 2021 and 2025; 57 areas each (50 states, DC, 5 territories, Canada, Aggregate Other Alien).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T2_row_count',
  CASE WHEN n >= 114 THEN 'pass' ELSE 'fail' END, n, 114, 'Expected 57 areas x 2 editions'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) ORDER BY data_year, area_name LIMIT 5;

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));

-- source_url holds one value per edition, so a two-edition table has no single-value column.
INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or premium rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) WHERE data_year IS NULL OR area_name IS NULL OR geo_level IS NULL OR direct_premiums_written IS NULL OR direct_premiums_earned IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows outside year, level, premium or ratio domains'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) WHERE data_year NOT IN (2021, 2025) OR geo_level NOT IN ('state', 'territory', 'other') OR (geo_level = 'state' AND (direct_premiums_written <= 0 OR direct_loss_ratio IS NULL OR direct_loss_ratio NOT BETWEEN 0 AND 1000)) OR (geo_level = 'state' AND (state_abbr IS NULL OR NOT regexp_full_match(state_fips, '[0-9]{2}'))));

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T7_derived_losses',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'direct_losses_incurred differs from earned x ratio'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) WHERE direct_loss_ratio IS NOT NULL AND abs(direct_losses_incurred - direct_premiums_earned * direct_loss_ratio / 100.0) > 1.0);

-- The report's own countrywide homeowners total is 181,352.5 million earned (2025) and 114,037.9 million (2021).
INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T7_countrywide_total',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Editions whose area sum is >0.5% off the printed countrywide total'
FROM (SELECT COUNT(*) AS n FROM (SELECT data_year, SUM(direct_premiums_earned) AS e FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) GROUP BY data_year) WHERE (data_year = 2025 AND abs(e / 181352500000.0 - 1) > 0.005) OR (data_year = 2021 AND abs(e / 114037900000.0 - 1) > 0.005));

-- Winter Storm Uri: Texas homeowners direct loss ratio was above 100 in 2021 and well below in 2025.
INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T7_texas_uri',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END, n, 2, 'Texas 2021 and 2025 ratios on the expected side'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) WHERE state_abbr = 'TX' AND ((data_year = 2021 AND direct_loss_ratio > 100) OR (data_year = 2025 AND direct_loss_ratio < 60)));

INSERT INTO dq_results
SELECT 'housing', 'naic_homeowners_by_state', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (data_year, area_name) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT data_year, area_name FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/naic_homeowners_by_state', allow_moved_paths := true) GROUP BY data_year, area_name HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: soc_new_single_family_houses (Census Survey of Construction microdata)
-- One row per sampled house; ~25,000 rows per data year (up to ~37,000 before 2008).
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T2_row_count',
  CASE WHEN n >= 45000 THEN 'pass' ELSE 'fail' END, n, 45000, 'Expected >=45000 rows (two or more annual files)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true) ORDER BY year DESC, record_number LIMIT 5;

-- in_metro_area was dropped from the files after 2016, so a recent-year window is all null.
INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'in_metro_area')));

-- in_metro_area was dropped from the files after 2016, so a recent-year window is all null.
INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'in_metro_area')));

INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL year, record_number, census_division or weight'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true)
  WHERE year IS NULL OR record_number IS NULL OR census_division IS NULL OR weight IS NULL);

INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows outside the documented ranges'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true)
  WHERE census_division_code NOT BETWEEN 1 AND 9 OR weight NOT BETWEEN 1 AND 5000
    OR year < 1999 OR year > 2100 OR floor_area_sqft NOT BETWEEN 200 AND 20000
    OR bedrooms NOT BETWEEN 2 AND 5);

-- Weighted single-family completions run 0.4-1.7 million a year; a dropped weight or a
-- mis-parsed date column moves a year far outside that.
INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T7_weighted_completions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years whose weighted completions fall outside 350k-1.8M'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true) GROUP BY year
  HAVING COALESCE(SUM(CASE WHEN completion_year = year THEN weight END), 0) NOT BETWEEN 350000 AND 1800000));

-- Heat pump, forced-air furnace and electric fuel each hold a large share of every year's
-- starts; a swapped code table shows up here.
INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T7_heating_shares',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years whose heating shares of starts are implausible'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year,
    SUM(CASE WHEN heating_system = 'heat_pump' THEN weight ELSE 0 END) * 100.0
      / SUM(CASE WHEN heating_system IS NOT NULL THEN weight END) AS heat_pump_pct,
    SUM(CASE WHEN heating_system = 'forced_air_furnace' THEN weight ELSE 0 END) * 100.0
      / SUM(CASE WHEN heating_system IS NOT NULL THEN weight END) AS forced_air_pct,
    SUM(CASE WHEN heating_fuel = 'electricity' THEN weight ELSE 0 END) * 100.0
      / SUM(CASE WHEN heating_fuel IS NOT NULL THEN weight END) AS electric_pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true) WHERE start_year = year GROUP BY year)
  WHERE heat_pump_pct NOT BETWEEN 15 AND 70 OR forced_air_pct NOT BETWEEN 30 AND 80
    OR electric_pct NOT BETWEEN 18 AND 75);

INSERT INTO dq_results
SELECT 'housing', 'soc_new_single_family_houses', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, record_number) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, record_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/soc_new_single_family_houses', allow_moved_paths := true)
  GROUP BY year, record_number HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: building_permits_monthly (Census BPS county monthly + year-to-date; partition cols: type, period_code, basis_code)
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true));

-- ~3,100 counties per file; one month x two bases clears 6,000
INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T2_row_count',
  CASE WHEN n >= 6000 THEN 'pass' ELSE 'fail' END, n, 6000, 'Expected >=6000 county-month-basis rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));

INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true)
  WHERE county_fips IS NULL OR survey_year IS NULL OR survey_month IS NULL OR basis IS NULL);

-- A year-to-date row can never be below the same county's single-month row for that month,
-- and basis must be one of the two published series.
INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T7_ytd_ge_month',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'County-months where ytd units < month units, or basis not month/ytd'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT m.county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true) m
  JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true) y
    ON y.county_fips = m.county_fips AND y.survey_year = m.survey_year AND y.survey_month = m.survey_month
   AND y.basis = 'ytd'
  WHERE m.basis = 'month'
    AND (y.units_1unit_units + y.units_2unit_units + y.units_34unit_units + y.units_5plus_units)
      < (m.units_1unit_units + m.units_2unit_units + m.units_34unit_units + m.units_5plus_units)
  UNION ALL
  SELECT county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true) WHERE basis NOT IN ('month', 'ytd')));

INSERT INTO dq_results
SELECT 'housing', 'building_permits_monthly', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (survey_year, survey_month, basis, county_fips) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT survey_year, survey_month, basis, county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/housing/building_permits_monthly', allow_moved_paths := true)
  GROUP BY survey_year, survey_month, basis, county_fips HAVING COUNT(*) > 1));
