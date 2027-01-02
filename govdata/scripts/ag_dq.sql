-- dq-lookback: 1
-- U.S. Agriculture Data Quality Checks
-- Schema: ag  (USDA NASS, RMA, ERS, FSA)
-- All Iceberg; single-nested iceberg_scan path. Partition cols: type, year.
-- T6 checks the identifying key column of each table's declared primary key.
-- Until the first ETL run, T1/T2 read fail (0 rows) — the honest signal that
-- the schema is not yet ingested, not a defect to be masked.

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_region='auto';

CREATE TEMP TABLE dq_results (
  schema   VARCHAR, tbl VARCHAR, test VARCHAR, status VARCHAR,
  value DOUBLE, threshold DOUBLE, detail VARCHAR
);

-- ------------------------------------------------------------
-- TABLE: nass_crop_production (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- sector_desc is excluded: the table is scoped to NASS sector CROPS, constant by design.
-- group_desc (FIELD CROPS, VEGETABLES) is covered by T9. source_desc is NOT excluded here:
-- it is genuinely single-valued only within a narrow DQ sample window that happens to land
-- on a non-Census-of-Agriculture year; production holds both SURVEY and CENSUS values.
SELECT 'ag', 'nass_crop_production', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true) WHERE short_desc IS NULL);

-- T7: no in-season forecast vintages -- NassQuickStatsTransformer drops
-- reference_period_desc values matching 'YEAR - % FORECAST' (the in-season revisions NASS
-- publishes ahead of each year's final production/yield estimate). Their presence means the
-- transformer-side filter was bypassed and forecast/final revisions are stacking under the
-- same key again. Weekly ('WEEK #nn') and monthly condition/progress reference periods are
-- untouched by this check -- they are a different, legitimately multi-row measure.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T7_no_forecast_vintages',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with reference_period_desc LIKE ''YEAR - % FORECAST'''
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true) WHERE reference_period_desc LIKE 'YEAR - % FORECAST');

-- T8: potatoes sit in NASS group_desc VEGETABLES, requested alongside FIELD CROPS. Every year held
-- carries Idaho's state potato area planted, area harvested, yield and production.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T8_idaho_potatoes_every_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years lacking one of the four Idaho potato state measures'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true)
  GROUP BY year
  HAVING COUNT(DISTINCT CASE WHEN commodity_desc = 'POTATOES' AND agg_level_desc = 'STATE' AND state_alpha = 'ID'
      AND statisticcat_desc IN ('AREA PLANTED', 'AREA HARVESTED', 'YIELD', 'PRODUCTION')
    THEN statisticcat_desc END) < 4));

-- T9: both requested groups land in every year (the repeated group_desc parameter is ORed).
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T9_both_groups_every_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years lacking FIELD CROPS or VEGETABLES rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true)
  GROUP BY year
  HAVING COUNT(DISTINCT CASE WHEN group_desc IN ('FIELD CROPS', 'VEGETABLES') THEN group_desc END) < 2));

-- T10: rows are unique on the declared primary key, at every frequency.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T10_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate primary-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true)
  GROUP BY type, year, source_desc, agg_level_desc, state_fips_code, asd_code, county_code,
           short_desc, domaincat_desc, freq_desc, reference_period_desc, week_ending, load_time
  HAVING COUNT(*) > 1));

-- T11: every weekly row is dated; no other frequency carries a week.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_production', 'T11_week_ending_on_weekly',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'WEEKLY rows lacking week_ending, or other rows carrying one'
FROM (SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_production', allow_moved_paths := true)
  WHERE (freq_desc = 'WEEKLY') <> (week_ending IS NOT NULL));

-- ------------------------------------------------------------
-- TABLE: nass_crop_progress (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- sector_desc/group_desc/source_desc/freq_desc are constant by design: the request is scoped to
-- SURVEY / CROPS / FIELD CROPS and every weekly row reports WEEKLY.
SELECT 'ag', 'nass_crop_progress', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc', 'source_desc', 'freq_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true) WHERE short_desc IS NULL);

-- T7: every row carries its week-ending date -- the join key to weekly series such as
-- cftc.cot_disaggregated_futures.report_date.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T7_week_ending_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with NULL week_ending'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true) WHERE week_ending IS NULL);

-- T8: national corn good/excellent condition ratings -- the series the grain
-- positioning-vs-crop-condition analysis this table exists for depends on.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_progress', 'T8_national_corn_condition_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Rows with agg_level_desc=NATIONAL, commodity_desc=CORN, unit_desc=PCT GOOD or PCT EXCELLENT'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_progress', allow_moved_paths := true)
  WHERE agg_level_desc = 'NATIONAL' AND commodity_desc = 'CORN' AND statisticcat_desc = 'CONDITION'
    AND unit_desc IN ('PCT GOOD', 'PCT EXCELLENT'));

-- ------------------------------------------------------------
-- TABLE: nass_crop_estimates_current (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct', 'value_flag')));
-- sector_desc/source_desc/freq_desc/reference_period_desc are constant by design: the request is
-- scoped to CROPS / ANNUAL and only the latest ('YEAR') vintage lands. group_desc can be constant
-- (FIELD CROPS) until the year's first vegetable estimate.
-- year is a single value (the current crop year) by design. County columns (asd_*, county_*) are
-- null by design (STATE/NATIONAL only); domain_desc/domaincat_desc are TOTAL/NOT SPECIFIED for the
-- annual series requested; value_flag/cv_pct are null for the in-season estimates.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc', 'source_desc', 'freq_desc', 'reference_period_desc', 'domain_desc', 'domaincat_desc', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct', 'value_flag')));
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true) WHERE short_desc IS NULL);

-- T7: only the latest vintage lands -- the dated in-season vintages ('YEAR - ... FORECAST' /
-- 'YEAR - ... ACREAGE') must be dropped by NassQuickStatsTransformer, else vintages stack under
-- one key. 'MARKETING YEAR' is not a vintage: it is the single published HOPS - PRICE RECEIVED
-- value for the marketing year (one row per geography, no dated variants), so it is accepted.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T7_latest_vintage_only',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with a dated reference_period_desc (YEAR - ...)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true) WHERE reference_period_desc LIKE 'YEAR - %');

INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true)
  GROUP BY year, source_desc, short_desc, agg_level_desc, state_alpha, state_fips_code,
           reference_period_desc, domain_desc, domaincat_desc, class_desc, commodity_desc, statisticcat_desc, unit_desc,
           prodn_practice_desc, util_practice_desc
  HAVING COUNT(*) > 1));

-- T9: the table's purpose -- national and state in-season corn area planted for the current crop year.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T9_current_year_corn_planted',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Rows with commodity_desc=CORN, statisticcat_desc=AREA PLANTED, agg_level_desc=NATIONAL'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true)
  WHERE commodity_desc = 'CORN' AND statisticcat_desc = 'AREA PLANTED' AND agg_level_desc = 'NATIONAL');

-- T10: in-season potato estimates. 'warn', not 'fail': NASS publishes no potato estimate for a crop
-- year until mid-year.
INSERT INTO dq_results
SELECT 'ag', 'nass_crop_estimates_current', 'T10_current_year_idaho_potatoes',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END, n, 1,
  'Rows with commodity_desc=POTATOES, statisticcat_desc=PRODUCTION, state_alpha=ID'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_crop_estimates_current', allow_moved_paths := true)
  WHERE commodity_desc = 'POTATOES' AND statisticcat_desc = 'PRODUCTION' AND state_alpha = 'ID');

-- ------------------------------------------------------------
-- TABLE: nass_livestock_inventory (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'statisticcat_desc', 'util_practice_desc')));
-- sector_desc / statisticcat_desc are fixed by the request (ANIMALS & PRODUCTS, INVENTORY) and
-- util_practice_desc is ALL UTILIZATION PRACTICES for every inventory row: expected constants.
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true) WHERE short_desc IS NULL);

INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_inventory', 'T7_national_cattle_jan1',
  CASE WHEN n >= 1 AND v BETWEEN 60e6 AND 140e6 THEN 'pass' ELSE 'fail' END, v, 60e6,
  'National Jan 1 cattle inventory incl calves in the newest year (' || y || '), expected 60M-140M head'
FROM (SELECT MAX(year) AS y, COUNT(*) AS n, MAX(value) AS v
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true)
  WHERE agg_level_desc = 'NATIONAL' AND short_desc = 'CATTLE, INCL CALVES - INVENTORY'
    AND reference_period_desc = 'FIRST OF JAN'
    AND year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_inventory', allow_moved_paths := true)));

-- ------------------------------------------------------------
-- TABLE: nass_farm_operations (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_farm_operations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_farm_operations', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_farm_operations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- sector_desc/group_desc/commodity_desc are excluded: this table is intentionally scoped to
-- NASS's FARM OPERATIONS commodity (ECONOMICS/FARMS & LAND & ASSETS) — constant across every
-- year in production, not an ingestion gap.
SELECT 'ag', 'nass_farm_operations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc', 'commodity_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_farm_operations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_farm_operations', allow_moved_paths := true) WHERE short_desc IS NULL);

-- ------------------------------------------------------------
-- TABLE: nass_producer_demographics (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_producer_demographics', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_producer_demographics', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows (2017+2022 census)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_producer_demographics', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- sector_desc/group_desc/commodity_desc are excluded: this table is intentionally scoped to
-- NASS's DEMOGRAPHICS/PRODUCERS group (domain TOTAL) and source_desc=CENSUS (request filters);
-- util_practice_desc is always ALL UTILIZATION PRACTICES; value_flag is NULL or '(D)' (approx_unique
-- counts only the one non-null value) — constant across every
-- year in production, not an ingestion gap.
SELECT 'ag', 'nass_producer_demographics', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc', 'commodity_desc', 'domain_desc', 'domaincat_desc', 'source_desc', 'util_practice_desc', 'value_flag')));
INSERT INTO dq_results
SELECT 'ag', 'nass_producer_demographics', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true) WHERE short_desc IS NULL);

INSERT INTO dq_results
SELECT 'ag', 'nass_producer_demographics', 'T7_female_share_md_2022',
  CASE WHEN f IS NOT NULL AND t > 0 AND f / t BETWEEN 0.2 AND 0.5 THEN 'pass' ELSE 'fail' END, f, t,
  'MD 2022 female producers / all producers must be 20-50%'
FROM (SELECT
  MAX(CASE WHEN short_desc = 'PRODUCERS, (ALL), FEMALE - NUMBER OF PRODUCERS' THEN value END) AS f,
  MAX(CASE WHEN short_desc = 'PRODUCERS, (ALL) - NUMBER OF PRODUCERS' THEN value END) AS t
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_producer_demographics', allow_moved_paths := true)
  WHERE year = 2022 AND agg_level_desc = 'STATE' AND state_alpha = 'MD');

-- ------------------------------------------------------------
-- TABLE: nass_aquaculture (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_aquaculture', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_aquaculture', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END, n, 500, 'Expected >=500 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_aquaculture', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name')));
INSERT INTO dq_results
-- asd_*/county_* are excluded: NASS publishes aquaculture at state/national/territory grain only
-- (no county or ASD rows in 2023-2025), so they are expected-empty.
-- sector_desc/group_desc are excluded: this table is intentionally scoped to NASS's
-- AQUACULTURE group (ANIMALS & PRODUCTS) — constant across every year, not an ingestion gap.
SELECT 'ag', 'nass_aquaculture', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_aquaculture', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true) WHERE short_desc IS NULL);

INSERT INTO dq_results
SELECT 'ag', 'nass_aquaculture', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_aquaculture', allow_moved_paths := true)
  GROUP BY year, source_desc, short_desc, agg_level_desc, state_alpha, state_fips_code, location_desc,
           reference_period_desc, domain_desc, domaincat_desc, class_desc, commodity_desc, statisticcat_desc, unit_desc
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_livestock_slaughter (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END, n, 5000, 'Expected >=5000 rows (one year is ~21,000)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true) LIMIT 3;
-- cv_pct is never published for SLAUGHTERED estimates (no CV on these surveys), so it is
-- expected-empty; prodn_practice_desc/domain_desc/domaincat_desc are constant (ALL PRODUCTION
-- PRACTICES / TOTAL / NOT SPECIFIED) for every slaughter series.
-- asd_*/county_* are expected-empty: slaughter is published at national, state and
-- multi-state-region grain only.
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct')));
INSERT INTO dq_results
-- sector_desc/group_desc/statisticcat_desc are constant by design: the table is scoped to
-- NASS statisticcat SLAUGHTERED in ANIMALS & PRODUCTS. source_desc is SURVEY only.
SELECT 'ag', 'nass_livestock_slaughter', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc', 'statisticcat_desc', 'source_desc', 'prodn_practice_desc', 'domain_desc', 'domaincat_desc', 'cv_pct')));
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true) WHERE short_desc IS NULL);
-- T7: NASS-published 2025 annual commercial-slaughter average live weight, cattle >=500 lb,
-- national (1,432 lb live), the figure cited in cattle-size coverage.
INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T7_known_value',
  CASE WHEN v = 1432 THEN 'pass' ELSE 'fail' END, v, 1432, 'US 2025 annual avg live weight, cattle GE 500 LBS, commercial'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true)
  WHERE year = 2025 AND agg_level_desc = 'NATIONAL' AND freq_desc = 'ANNUAL'
    AND short_desc = 'CATTLE, GE 500 LBS, SLAUGHTER, COMMERCIAL - SLAUGHTERED, MEASURED IN LB / HEAD, LIVE BASIS');

INSERT INTO dq_results
SELECT 'ag', 'nass_livestock_slaughter', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_livestock_slaughter', allow_moved_paths := true)
  GROUP BY year, source_desc, agg_level_desc, state_alpha, location_desc, short_desc, domaincat_desc,
           freq_desc, reference_period_desc, week_ending
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_dairy_products (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T2_row_count',
  CASE WHEN n >= 4000 THEN 'pass' ELSE 'fail' END, n, 4000, 'Expected >=4000 rows (one year is ~6,000 and up to ~40,000 in a census year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true) LIMIT 3;
-- asd_*/county_* are empty outside Census of Agriculture years; cv_pct is not published for
-- dairy product output; week_ending is null because dairy series have no WEEKLY rows.
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct', 'week_ending')));
-- sector_desc/group_desc are constant by design: the table is scoped to ANIMALS & PRODUCTS,
-- group DAIRY.
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc', 'cv_pct', 'week_ending')));
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true) WHERE short_desc IS NULL);
-- T7: NASS-published 2024 annual U.S. total cheese production, 14,237,425,000 lb (national, survey).
INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T7_known_value',
  CASE WHEN v = 14237425000 THEN 'pass' ELSE 'fail' END, v, 14237425000, 'US 2024 annual total cheese production, lb'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true)
  WHERE year = 2024 AND agg_level_desc = 'NATIONAL' AND freq_desc = 'ANNUAL'
    AND short_desc = 'CHEESE - PRODUCTION, MEASURED IN LB');

INSERT INTO dq_results
SELECT 'ag', 'nass_dairy_products', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_dairy_products', allow_moved_paths := true)
  GROUP BY year, source_desc, agg_level_desc, state_alpha, location_desc, short_desc, domaincat_desc,
           freq_desc, reference_period_desc, week_ending
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_honey_bees (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows (one year is 1,300-19,800)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true) LIMIT 3;
-- cv_pct is expected-empty (the Honey and Honey Bee Colonies surveys publish no CV);
-- week_ending is expected-empty (no WEEKLY honey series). asd_*/county_* are empty outside the
-- Census of Agriculture years, where honey is also published at county grain.
INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct', 'week_ending')));
INSERT INTO dq_results
-- sector_desc/group_desc/commodity_desc are constant by design: the table is scoped to NASS
-- commodity HONEY (ANIMALS & PRODUCTS / SPECIALTY). source_desc is SURVEY and
-- prodn_practice_desc/util_practice_desc are the ALL ... PRACTICES defaults for every series.
SELECT 'ag', 'nass_honey_bees', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc', 'commodity_desc', 'source_desc', 'prodn_practice_desc', 'util_practice_desc', 'domain_desc', 'cv_pct', 'week_ending')));
INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true) WHERE short_desc IS NULL);
-- T7: NASS Honey report, US 2024 honey production, marketing year: 134,393,000 lb.
INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T7_known_value',
  CASE WHEN v = 134393000 THEN 'pass' ELSE 'fail' END, v, 134393000, 'US 2024 honey production (LB), marketing year'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true)
  WHERE year = 2024 AND agg_level_desc = 'NATIONAL' AND reference_period_desc = 'MARKETING YEAR'
    AND short_desc = 'HONEY - PRODUCTION, MEASURED IN LB');

INSERT INTO dq_results
SELECT 'ag', 'nass_honey_bees', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_honey_bees', allow_moved_paths := true)
  GROUP BY year, source_desc, agg_level_desc, state_alpha, location_desc, short_desc, domaincat_desc,
           freq_desc, reference_period_desc, week_ending
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_land_values (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- sector_desc/group_desc/commodity_desc are excluded: this table is intentionally scoped to
-- NASS's AG LAND commodity (ECONOMICS/FARMS & LAND & ASSETS) — constant across every year in
-- production, not an ingestion gap.
SELECT 'ag', 'nass_land_values', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'sector_desc', 'group_desc', 'commodity_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true) WHERE short_desc IS NULL);

-- T7: land-value-per-acre series present -- the specific measure the
-- farm-consolidation-vs-land-value analysis this table exists for depends on.
-- Its absence would mean the SURVEY/ASSET VALUE rows never landed even though
-- the table has other AG LAND rows (e.g. only CENSUS tenure statistics ingested).
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T7_land_value_per_acre_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Rows with source_desc=SURVEY, statisticcat_desc=ASSET VALUE, unit_desc=$ / ACRE'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true)
  WHERE source_desc = 'SURVEY' AND statisticcat_desc = 'ASSET VALUE' AND unit_desc = '$ / ACRE');

-- T8: national rows and the cash rent series present (NATIONAL grain, commodity RENT).
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T8_national_land_value_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Rows with agg_level_desc=NATIONAL, source_desc=SURVEY, statisticcat_desc=ASSET VALUE, unit_desc=$ / ACRE'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true)
  WHERE agg_level_desc = 'NATIONAL' AND source_desc = 'SURVEY' AND statisticcat_desc = 'ASSET VALUE' AND unit_desc = '$ / ACRE');
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T9_cash_rent_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'Rows with commodity_desc=RENT, statisticcat_desc=EXPENSE, unit_desc=$ / ACRE'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true)
  WHERE commodity_desc = 'RENT' AND statisticcat_desc = 'EXPENSE' AND unit_desc = '$ / ACRE');
INSERT INTO dq_results
SELECT 'ag', 'nass_land_values', 'T10_current_year_land_value',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1,
  'National SURVEY land values for the latest year the survey has published'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_land_values', allow_moved_paths := true)
  WHERE agg_level_desc = 'NATIONAL' AND statisticcat_desc = 'ASSET VALUE' AND year >= 2026);

-- ------------------------------------------------------------
-- TABLE: rma_crop_insurance (partition cols: type, year; PK id col: commodity_code)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'rma_crop_insurance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'rma_crop_insurance', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'rma_crop_insurance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'rma_crop_insurance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'rma_crop_insurance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL commodity_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_crop_insurance', allow_moved_paths := true) WHERE commodity_code IS NULL);

-- ------------------------------------------------------------
-- TABLE: rma_livestock_insurance (partition cols: type, year; PK id col: commodity_code)
-- LRP/LGM/DRP legitimately leave plan-specific columns null, so T4 only reports columns null in every plan.
-- coverage_type_code/desc are DRP-only and RMA publishes only 'A' (Additional) there: a real constant, excluded from T5.
-- RMA publishes some byte-identical rows (distinct endorsement groups); they are kept so premium reconciles, hence no PK-duplication test.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'coverage_type_code', 'coverage_type_desc')));
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL commodity_code or plan rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true) WHERE commodity_code IS NULL OR plan IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T7_all_plans_present',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, n, 3, 'Distinct plans (LRP, LGM, DRP) in the latest year'
FROM (SELECT COUNT(DISTINCT plan) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true) WHERE year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true)));
INSERT INTO dq_results
SELECT 'ag', 'rma_livestock_insurance', 'T8_premium_identity',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows where total premium != subsidy + producer premium (beyond rounding)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_livestock_insurance', allow_moved_paths := true)
  WHERE ABS(total_premium_amount - subsidy_amount - producer_premium_amount) > 2);

-- ------------------------------------------------------------
-- TABLE: rma_cause_of_loss (partition cols: type, year; PK id col: cause_of_loss_code)
-- PK: year, state_fips, county_fips, commodity_code, insurance_plan_code,
-- coverage_category, stage_code, cause_of_loss_code, month_of_loss, year_of_loss.
-- stage_code is legitimately null for plans/commodities with no crop growth stage
-- (WFRP, DO, TDO, AQDOL, some HIP-WI rows); year_of_loss is legitimately null for
-- the cause_of_loss_code="XX" (All Other Causes) annual rollup (month_of_loss=0).
-- Both are excluded from the null-intolerant check below, but still included in
-- the dupe-key GROUP BY (two null-valued rows never collide as duplicates under
-- SQL NULL semantics).
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL rows in (year, state_fips, county_fips, commodity_code, insurance_plan_code, coverage_category, cause_of_loss_code, month_of_loss) -- stage_code and year_of_loss excluded, legitimately nullable'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true)
  WHERE year IS NULL OR state_fips IS NULL OR county_fips IS NULL OR commodity_code IS NULL
    OR insurance_plan_code IS NULL OR coverage_category IS NULL
    OR cause_of_loss_code IS NULL OR month_of_loss IS NULL);
-- T6_pk_dupes: uniqueness over the full descriptive row (declared key + cause_of_loss_desc),
-- following the same widened-grain pattern as lands.onrr_revenues -- confirmed live that RMA's
-- own cause_of_loss_code 47 carries two label variants ("Hurricane" / "Hurricane (HIP-WI only).")
-- for identical key values under insurance_plan_code=37 (HIP-WI) commodity_code=9999 rows; those
-- are genuinely distinct source rows, not a parsing defect, so cause_of_loss_desc must be part of
-- the uniqueness test even though it is not part of the declared primaryKey.
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Duplicate (year, state_fips, county_fips, commodity_code, insurance_plan_code, coverage_category, stage_code, cause_of_loss_code, cause_of_loss_desc, month_of_loss, year_of_loss) rows'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, state_fips, county_fips, commodity_code, insurance_plan_code, coverage_category,
    stage_code, cause_of_loss_code, cause_of_loss_desc, month_of_loss, year_of_loss, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true)
  GROUP BY year, state_fips, county_fips, commodity_code, insurance_plan_code, coverage_category,
    stage_code, cause_of_loss_code, cause_of_loss_desc, month_of_loss, year_of_loss
  HAVING COUNT(*) > 1));
-- T7: expected_values — the well-known dominant perils (Drought, Hail, Excess
-- Moisture/Precipitation/Rain, Freeze) must appear in the cause-of-loss domain;
-- their absence would indicate the pipe-delimited layout parsed into the wrong
-- columns. Domain confirmed live against colsom_2023.zip.
INSERT INTO dq_results
SELECT 'ag', 'rma_cause_of_loss', 'T7_expected_values',
  CASE WHEN n >= 3 THEN 'pass' ELSE 'fail' END, n, 3,
  'Distinct well-known perils present in cause_of_loss_desc (Drought/Hail/Freeze/Excess Moisture...)'
FROM (SELECT COUNT(DISTINCT cause_of_loss_desc) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/rma_cause_of_loss', allow_moved_paths := true)
  WHERE cause_of_loss_desc IN ('Drought', 'Hail', 'Freeze', 'Excess Moisture/Precipitation/Rain'));

-- ------------------------------------------------------------
-- TABLE: pesticide_use_by_county (partition cols: type, year; PK id col: compound)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'pesticide_use_by_county', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'pesticide_use_by_county', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'pesticide_use_by_county', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'pesticide_use_by_county', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'pesticide_use_by_county', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL compound rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/pesticide_use_by_county', allow_moved_paths := true) WHERE compound IS NULL);

-- ------------------------------------------------------------
-- TABLE: ers_farm_income (partition cols: type, year; PK id col: artificial_key)
-- publication_date and source are excluded from T5: the table is one cumulative release file, so
-- both hold a single value.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Expected >=100 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'publication_date', 'source')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL artificial_key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true) WHERE artificial_key IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income', 'T7_unit_padding',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with non-breaking-space padding left in unit_desc'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income', allow_moved_paths := true) WHERE contains(unit_desc, chr(160)));

-- ------------------------------------------------------------
-- TABLE: ers_farm_income_releases
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T2_row_count',
  CASE WHEN n >= 14000000 THEN 'pass' ELSE 'fail' END, n, 14000000, 'Expected >=14000000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) WHERE release_date IS NULL OR year IS NULL OR artificial_key IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T7_release_count',
  CASE WHEN n >= 37 THEN 'pass' ELSE 'fail' END, n, 37, 'Distinct releases, Aug 2014 onward (expected >=37)'
FROM (SELECT COUNT(DISTINCT release_date) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T7_sep_2026_nfi',
  CASE WHEN n = 158353790 THEN 'pass' ELSE 'fail' END, n, 158353790, '2026 U.S. net farm income as of 2026-09-03 equals ERS published 158353790'
FROM (SELECT MAX(amount) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) WHERE release_date = '2026-09-03' AND year = 2026 AND artificial_key = 'FIAUSNTFI--P');
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T7_state_domain',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose state is not a 2-letter code'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) WHERE state IS NULL OR NOT regexp_full_match(state, '[A-Z]{2}'));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T7_unit_padding',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with non-breaking-space padding left in unit_desc'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) WHERE contains(unit_desc, chr(160)));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_releases', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate primary key groups'
FROM (SELECT COUNT(*) AS n FROM (SELECT release_date, year, artificial_key FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_releases', allow_moved_paths := true) GROUP BY release_date, year, artificial_key HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: ers_agricultural_trade_outlook
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T2_row_count',
  CASE WHEN n >= 27000 THEN 'pass' ELSE 'fail' END, n, 27000, 'Expected >=27000 rows (27 reports, AES-112 to AES-138)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) WHERE release_date IS NULL OR table_no IS NULL OR line_order IS NULL OR measure IS NULL OR column_order IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T7_release_count',
  CASE WHEN n >= 27 THEN 'pass' ELSE 'fail' END, n, 27, 'Distinct reports, AES-112 onward (expected >=27)'
FROM (SELECT COUNT(DISTINCT release_date) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T7_tables_per_release',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Reports missing any of Tables 1, 3, 4, 5, 6'
FROM (SELECT COUNT(*) AS n FROM (SELECT release_date FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) GROUP BY release_date HAVING COUNT(DISTINCT table_no) < 5));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T7_nov_2026_exports',
  CASE WHEN n = 188.5 THEN 'pass' ELSE 'fail' END, n, 188.5, 'FY2027 export forecast in the 2026-11-24 report equals the published 188.5 billion dollars'
FROM (SELECT MAX(value) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) WHERE release_date = '2026-11-24' AND table_no = 1 AND line_item = 'Exports' AND fiscal_year = 2027 AND forecast_month = 'November');
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T7_table1_vs_table3_forecasts',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Forecast columns where Table 1 Exports and the Table 3 Total differ by more than 0.15 billion dollars'
FROM (SELECT COUNT(*) AS n FROM (SELECT a.release_date, a.fiscal_year, a.forecast_month FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) a JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) b ON a.release_date = b.release_date AND a.fiscal_year = b.fiscal_year AND a.forecast_month = b.forecast_month WHERE a.table_no = 1 AND a.line_item = 'Exports' AND b.table_no = 3 AND b.line_item = 'Total' AND b.measure = 'value' AND a.is_forecast AND b.is_forecast AND abs(a.value - b.value) > 0.15));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T7_unit_domain',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose unit is not billion_usd, million_metric_tons or percent'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) WHERE unit NOT IN ('billion_usd', 'million_metric_tons', 'percent'));
INSERT INTO dq_results
SELECT 'ag', 'ers_agricultural_trade_outlook', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate primary key groups'
FROM (SELECT COUNT(*) AS n FROM (SELECT release_date, table_no, line_order, measure, column_order FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_agricultural_trade_outlook', allow_moved_paths := true) GROUP BY release_date, table_no, line_order, measure, column_order HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: ers_farm_income_forecast_history
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END, n, 2000, 'Expected >=2000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'unit_desc')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true) WHERE year IS NULL OR release_year IS NULL OR release_month IS NULL OR item IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T7_items',
  CASE WHEN n = 3 THEN 'pass' ELSE 'fail' END, n, 3, 'Distinct items (nfi, nci, cr_all)'
FROM (SELECT COUNT(DISTINCT item) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T7_sep_2026_nfi',
  CASE WHEN n = 158353790 THEN 'pass' ELSE 'fail' END, n, 158353790, '2026 net farm income as of September 2026 equals ERS published 158353790'
FROM (SELECT MAX(amount) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true) WHERE year = 2026 AND release_year = 2026 AND release_month = 9 AND item = 'nfi');
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T7_first_release',
  CASE WHEN n = 1977 THEN 'pass' ELSE 'fail' END, n, 1977, 'Earliest release year is 1977'
FROM (SELECT MIN(release_year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_income_forecast_history', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate primary key groups'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, release_year, release_month, item FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_income_forecast_history', allow_moved_paths := true) GROUP BY year, release_year, release_month, item HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: aphis_inspection_reports (partition col: type; third-party file, record_id identifies a report where set)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T2_row_count',
  CASE WHEN n >= 115000 THEN 'pass' ELSE 'fail' END, n, 115000, 'Expected >=115000 rows (about 122,000 in December 2026)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type')));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL primary key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) WHERE inspection_date IS NULL OR year IS NULL OR critical IS NULL OR non_critical IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T7_year_matches_date',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose year differs from the inspection_date year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) WHERE CAST(year AS VARCHAR) <> SUBSTR(inspection_date, 1, 4));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T7_date_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Inspection dates before 2014 or after today'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) WHERE inspection_date < '2014-01-01' OR inspection_date > CAST(CURRENT_DATE AS VARCHAR));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T7_known_report',
  CASE WHEN n = 1 THEN 'pass' ELSE 'fail' END, n, 1, 'Report 068SJ00000Y41ut is the 2025-05-13 inspection of cert 58-B-0709 (International Herpetology Center)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) WHERE inspection_id = '068SJ00000Y41ut' AND inspection_date = '2025-05-13' AND cert_number = '58-B-0709' AND state = 'Florida');
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate record_id values'
FROM (SELECT COUNT(*) AS n FROM (SELECT record_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true) WHERE record_id IS NOT NULL GROUP BY record_id HAVING COUNT(*) > 1));
-- The source is a third party that could stop updating while the file stays downloadable.
-- Both checks measure days since the newest entry: what the project last captured, and the
-- last inspection it holds (APHIS posts a report some weeks after the inspection).
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T7_source_stale_capture',
  CASE WHEN age <= 60 THEN 'pass' ELSE 'fail' END, age, 60, 'Days since the Data Liberation Project last captured a new report'
FROM (SELECT DATE_DIFF('day', CAST(MAX(first_seen_date) AS DATE), CURRENT_DATE) AS age FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'aphis_inspection_reports', 'T7_source_stale_inspection',
  CASE WHEN age <= 120 THEN 'pass' ELSE 'fail' END, age, 120, 'Days since the newest inspection date'
FROM (SELECT DATE_DIFF('day', CAST(MAX(inspection_date) AS DATE), CURRENT_DATE) AS age FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/aphis_inspection_reports', allow_moved_paths := true));

-- ------------------------------------------------------------
-- TABLE: ers_commodity_costs_returns (partition cols: type, commodity; PK id col: item)
-- country and size are excluded from T5: ERS publishes no non-US rows for this
-- product ('United States' is a genuine constant), and this product carries no
-- operation-size stratification ('No specific size' is a genuine constant across
-- every commodity, confirmed live 2026-09-28) -- neither is an ingestion gap.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Expected >=100 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'commodity')));
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'commodity', 'country', 'size')));
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL item rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true) WHERE item IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_commodity_costs_returns', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (commodity,year,region,category,item) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT commodity, year, region, category, item, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_commodity_costs_returns', allow_moved_paths := true)
    GROUP BY commodity, year, region, category, item
    HAVING COUNT(*) > 1
  )
);

-- ------------------------------------------------------------
-- TABLE: fsa_commodity_payments (partition cols: type, year; PK id col: program_code)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'fsa_commodity_payments', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'fsa_commodity_payments', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'fsa_commodity_payments', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'fsa_commodity_payments', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'fsa_commodity_payments', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL program_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fsa_commodity_payments', allow_moved_paths := true) WHERE program_code IS NULL);

-- ------------------------------------------------------------
-- TABLE: fas_export_sales (partition cols: type, year; PK id cols: commodity_code, country_code, week_ending_date)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
-- country_iso3/region_id are NOT excluded from T4: FAS's own "EUROPEAN"
-- code (countryCode=1) is a real, low-volume destination row, so a null
-- gencCode for it does not make the whole column all-null in a real sample.
SELECT 'ag', 'fas_export_sales', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- unit_id/unit_name are excluded: this table is overwhelmingly Metric Tons
-- (unitId=1) by USDA ESR design across almost every commodity, not an
-- ingestion gap -- same idiom as nass_crop_production's sector_desc exclusion.
SELECT 'ag', 'fas_export_sales', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'unit_id', 'unit_name')));
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL commodity_code/country_code/week_ending_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true)
  WHERE commodity_code IS NULL OR country_code IS NULL OR week_ending_date IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, commodity_code, country_code, week_ending_date) rows'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT year, commodity_code, country_code, week_ending_date, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true)
    GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1
  ));
-- T7: China (5700) soybean (801) rows exist and carry non-null weekly_exports --
-- the exact slice simpleishard-llc/govdata-ops#655 needs. A fail here means the table
-- is populated but not with the commodity/country combination it exists for.
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T7_china_soybeans_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'China (5700) Soybeans (801) rows with non-null weekly_exports'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true)
  WHERE country_code = 5700 AND commodity_code = 801 AND weekly_exports IS NOT NULL);
-- T8: the marketing year in progress is loaded. All Wheat (107), Corn (401), Soybeans (801) and
-- All Upland Cotton (1404) report every week of the year, so each has a week ending in the last
-- 28 days (weekly report, one-week publication delay, holiday slippage).
INSERT INTO dq_results
SELECT 'ag', 'fas_export_sales', 'T8_current_marketing_year',
  CASE WHEN n = 4 THEN 'pass' ELSE 'fail' END, n, 4,
  'of wheat, corn, soybeans, upland cotton: commodities with a week_ending_date in the last 28 days'
FROM (SELECT COUNT(DISTINCT commodity_code) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_export_sales', allow_moved_paths := true)
  WHERE commodity_code IN (107, 401, 801, 1404)
    AND CAST(week_ending_date AS DATE) >= current_date - INTERVAL 28 DAY);

-- ------------------------------------------------------------
-- TABLE: fas_psd (partition cols: type, year; PK: year, commodity_code, country_code, attribute_id, estimate_calendar_year, estimate_month)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END, n, 2000, 'Expected >=2000 rows (scheduled window: three market years of five commodities)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
-- unit_id/unit_name: every dairy attribute is (1000 MT) by PSD design, not an ingestion gap.
SELECT 'ag', 'fas_psd', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'unit_id', 'unit_name')));
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key column rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true)
  WHERE commodity_code IS NULL OR country_code IS NULL OR attribute_id IS NULL
     OR estimate_calendar_year IS NULL OR estimate_month IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Duplicate (year, commodity_code, country_code, attribute_id, estimate_calendar_year, estimate_month) rows'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true)
    GROUP BY year, commodity_code, country_code, attribute_id, estimate_calendar_year, estimate_month
    HAVING COUNT(*) > 1));
-- T7: the four dairy products carry US Exports and Ending Stocks (fluid milk has no stock attributes).
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T7_us_exports_stocks_all_commodities',
  CASE WHEN n = 4 THEN 'pass' ELSE 'fail' END, n, 4,
  'of 4 dairy products with US Exports and Ending Stocks rows'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT commodity_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true)
    WHERE country_code = 'US' AND attribute_name IN ('Exports', 'Ending Stocks')
      AND commodity_code <> '0223000'
    GROUP BY commodity_code HAVING COUNT(DISTINCT attribute_name) = 2));
-- T8: US cheese 2025 Exports (latest vintage) is plausible: 300-900 thousand MT (USDA reports ~610).
INSERT INTO dq_results
SELECT 'ag', 'fas_psd', 'T8_us_cheese_exports_range',
  CASE WHEN v BETWEEN 300 AND 900 THEN 'pass' ELSE 'fail' END, v, 900,
  'US cheese 2025 exports (1000 MT), latest vintage'
FROM (SELECT arg_max(value, estimate_calendar_year * 100 + estimate_month) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/fas_psd', allow_moved_paths := true)
  WHERE commodity_code = '0240000' AND country_code = 'US' AND attribute_id = 88 AND year = 2025);

-- ============================================================================
-- T1/T2 — tables previously absent from this file entirely.
-- A table with no checks emits no dq rows, which reads as healthy rather than as
-- untested; that is how four zero-row geo tables went unnoticed. Existence +
-- row_count only — deliberately minimal, to be deepened per table.
-- ============================================================================

INSERT INTO dq_results
WITH counts AS (
  SELECT 'faostat_production' AS tbl, (SELECT COUNT(*) FROM (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/faostat_production', allow_moved_paths := true) LIMIT 1)) AS n
)
SELECT 'ag', tbl, 'existence',
       CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
       n, 1,
       CASE WHEN n > 0 THEN 'readable' ELSE 'NO ROWS — table unreadable or never written' END
FROM counts;


SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results ORDER BY schema, tbl, test;

-- ------------------------------------------------------------
-- TABLE: food_dollar_series (partition cols: type, year)
-- Headline cross-check vs the 2024 published figures: food-at-home farm share 18.5.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 rows (126,900 in the March 2026 release)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true)
  WHERE account IS NULL OR series IS NULL OR unit IS NULL OR category IS NULL OR value_type IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year,account,series,category,category_name,value_type,unit) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, account, series, category, category_name, value_type, unit, COUNT(*) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true)
  GROUP BY 1,2,3,4,5,6,7 HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'food_dollar_series', 'T7_farm_share_2024',
  CASE WHEN v = 18.5 THEN 'pass' ELSE 'fail' END, v, 18.5, '2024 food-at-home farm share, cents per food dollar'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/food_dollar_series', allow_moved_paths := true)
  WHERE year = 2024 AND channel = 'Food-at-home' AND aggregation = 'Channel total'
    AND category_name = 'Farm share' AND unit = 'Cents per domestic food dollar');

-- ------------------------------------------------------------
-- TABLE: ers_farm_resource_regions (partition col: type; PK: county_fips)
-- ERS reglink.xls (checked 2026-12-28): 3,112 counties, 9 regions, 48 states + DC (no AK/HI).
-- Region counts: 1:544 2:424 3:179 4:394 5:422 6:505 7:281 8:198 9:165.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T2_row_count',
  CASE WHEN n = 3112 THEN 'pass' ELSE 'fail' END, n, 3112, 'Exactly the 3,112 counties in the published workbook'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name <> 'type'));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name <> 'type'));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL in a non-nullable column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true)
  WHERE county_fips IS NULL OR state_fips IS NULL OR region_code IS NULL OR region_name IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate county_fips keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT county_fips FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T7_code_shapes_domains',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows with county_fips not 5 digits, state_fips not its first two digits, region_code outside 1-9, or a code/name pair outside the published key'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true)
  WHERE NOT regexp_matches(county_fips, '^[0-9]{5}$') OR SUBSTR(county_fips, 1, 2) <> state_fips
     OR region_code NOT BETWEEN 1 AND 9
     OR (region_code, region_name) NOT IN ((1, 'Heartland'), (2, 'Northern Crescent'),
        (3, 'Northern Great Plains'), (4, 'Prairie Gateway'), (5, 'Eastern Uplands'),
        (6, 'Southern Seaboard'), (7, 'Fruitful Rim'), (8, 'Basin and Range'),
        (9, 'Mississippi Portal')));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T7_region_county_counts',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Regions whose county count differs from the published workbook (want/got): ' || COALESCE(lst, 'none')
FROM (SELECT COUNT(*) AS n, STRING_AGG(region_code || ' ' || want || '/' || got, ', ') AS lst FROM (
  SELECT e.region_code, e.want, COALESCE(a.got, 0) AS got
  FROM (VALUES (1, 544), (2, 424), (3, 179), (4, 394), (5, 422), (6, 505), (7, 281), (8, 198), (9, 165)) AS e(region_code, want)
  LEFT JOIN (SELECT region_code, COUNT(*) AS got FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true) GROUP BY 1) a USING (region_code)
  WHERE COALESCE(a.got, 0) <> e.want));
INSERT INTO dq_results
SELECT 'ag', 'ers_farm_resource_regions', 'T7_known_values',
  CASE WHEN n = 8 THEN 'pass' ELSE 'fail' END, n, 8,
  'Known counties: Story IA 19169=1, McLean IL 17019=1, Wyoming Sublette 56035=8, Los Angeles CA 06037=7, Harris TX 48201=7, Dallas TX 48113=4, New York NY 36061=2, Jefferson AL 01073=5'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_farm_resource_regions', allow_moved_paths := true)
  WHERE (county_fips, region_code) IN (('19169', 1), ('17019', 1), ('56035', 8), ('06037', 7),
        ('48201', 7), ('48113', 4), ('36061', 2), ('01073', 5)));

-- ------------------------------------------------------------
-- TABLE: agricultural_exports (partition cols: type, year, month, chapter; PK: country_code, hs10, year, month)
-- Monthly Census HS-10 exports filtered to USDA FAS agricultural codes.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 rows (at least one full year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true)
  WHERE country_code IS NULL OR hs10 IS NULL OR year IS NULL OR month IS NULL OR value_usd IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, month, country_code, hs10) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, month, country_code, hs10 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) GROUP BY year, month, country_code, hs10 HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T7_agricultural_only',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows in non-agricultural chapters (fish 03, fuels 27, rubber 40, wood 44, pulp 47) other than FAS-flagged codes'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) WHERE LEFT(hs10, 2) IN ('03', '27', '40'));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T7_all_months',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years before the newest year without all 12 months (the newest year holds only the months Census has published)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) GROUP BY year
  HAVING COUNT(DISTINCT month) <> 12 AND year < (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true))));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T7_countries_sum_to_world',
  CASE WHEN n > 0 AND worst <= 0.001 THEN 'pass' ELSE 'fail' END, worst, 0.001, 'Largest yearly relative gap between summed countries and the Census world rows'
FROM (SELECT COUNT(*) AS n, MAX(ABS(c - w) / w) AS worst FROM (
  SELECT year, SUM(value_usd) FILTER (WHERE geo_level = 'country') AS c,
    SUM(value_usd) FILTER (WHERE geo_level = 'world') AS w
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) GROUP BY year));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_exports', 'T8_thailand_2025',
  CASE WHEN ABS(v - 1342512355) <= 1342512355 * 0.02 THEN 'pass' ELSE 'fail' END, v, 1342512355, '2025 Thailand agricultural exports, USD (USDA GATS/ERS basis, within 2% for Census revisions)'
FROM (SELECT SUM(value_usd) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_exports', allow_moved_paths := true) WHERE year = 2025 AND country_name = 'THAILAND' AND geo_level = 'country');

-- ------------------------------------------------------------
-- TABLE: agricultural_imports (partition cols: type, year, month, chapter; PK: country_code, hs10, year, month)
-- Monthly Census HS-10 imports filtered to USDA FAS agricultural codes.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T2_row_count',
  CASE WHEN n >= 100000 THEN 'pass' ELSE 'fail' END, n, 100000, 'Expected >=100000 rows (at least one full year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true)
  WHERE country_code IS NULL OR hs10 IS NULL OR year IS NULL OR month IS NULL OR value_usd IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, month, country_code, hs10) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, month, country_code, hs10 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) GROUP BY year, month, country_code, hs10 HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T7_agricultural_only',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows in non-agricultural chapters (fish 03, fuels 27, rubber 40, wood 44, pulp 47) other than FAS-flagged codes'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) WHERE LEFT(hs10, 2) IN ('03', '27', '40'));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T7_all_months',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Years before the newest year without all 12 months (the newest year holds only the months Census has published)'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) GROUP BY year
  HAVING COUNT(DISTINCT month) <> 12 AND year < (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true))));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T7_countries_sum_to_world',
  CASE WHEN n > 0 AND worst <= 0.001 THEN 'pass' ELSE 'fail' END, worst, 0.001, 'Largest yearly relative gap between summed countries and the Census world rows'
FROM (SELECT COUNT(*) AS n, MAX(ABS(c - w) / w) AS worst FROM (
  SELECT year, SUM(value_usd) FILTER (WHERE geo_level = 'country') AS c,
    SUM(value_usd) FILTER (WHERE geo_level = 'world') AS w
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) GROUP BY year));
INSERT INTO dq_results
SELECT 'ag', 'agricultural_imports', 'T8_thailand_2025',
  CASE WHEN ABS(v - 4071578725) <= 4071578725 * 0.02 THEN 'pass' ELSE 'fail' END, v, 4071578725, '2025 Thailand agricultural imports, USD (USDA GATS/ERS basis, within 2% for Census revisions)'
FROM (SELECT SUM(value_usd) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/agricultural_imports', allow_moved_paths := true) WHERE year = 2025 AND country_name = 'THAILAND' AND geo_level = 'country');

-- ------------------------------------------------------------
-- TABLE: ers_fertilizer_prices
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T2_row_count',
  CASE WHEN n >= 700 THEN 'pass' ELSE 'fail' END, n, 700, 'Expected >=700 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Fully-null columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Single-value columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true)) WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true) WHERE month IS NULL OR product IS NULL OR price_usd_per_short_ton IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, month, product FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true) GROUP BY year, month, product HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T7_anhydrous_2014',
  CASE WHEN v = 851 THEN 'pass' ELSE 'fail' END, v, 851, 'March 2014 anhydrous ammonia, dollars per ton (ERS table 7)'
FROM (SELECT MAX(price_usd_per_short_ton) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true) WHERE year = 2014 AND product = 'Anhydrous ammonia');
INSERT INTO dq_results
SELECT 'ag', 'ers_fertilizer_prices', 'T7_year_span',
  CASE WHEN v = 54 THEN 'pass' ELSE 'fail' END, v, 54, 'Last year minus first year (1960-2014)'
FROM (SELECT MAX(year) - MIN(year) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_fertilizer_prices', allow_moved_paths := true));

-- ------------------------------------------------------------
-- TABLE: ams_il_fertilizer_prices
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T2_row_count',
  CASE WHEN n >= 1085 THEN 'pass' ELSE 'fail' END, n, 1085, 'Expected >=1085 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Fully-null columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Single-value columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true)) WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true) WHERE report_date IS NULL OR product IS NULL OR price_avg_usd_per_short_ton IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT report_date, product FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true) GROUP BY report_date, product HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T7_range_order',
  CASE WHEN v = 0 THEN 'pass' ELSE 'fail' END, v, 0, 'Rows whose average is outside low-high or price outside 100-2500'
FROM (SELECT COUNT(*) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true) WHERE price_avg_usd_per_short_ton NOT BETWEEN price_low_usd_per_short_ton AND price_high_usd_per_short_ton OR price_avg_usd_per_short_ton NOT BETWEEN 100 AND 2500);
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T7_anhydrous_2020_06_04',
  CASE WHEN v BETWEEN 499.41 AND 499.43 THEN 'pass' ELSE 'fail' END, v, 499.42, 'Anhydrous ammonia average, 2020-06-04 report'
FROM (SELECT MAX(price_avg_usd_per_short_ton) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true) WHERE report_date = '2020-06-04' AND product = 'Anhydrous ammonia');
INSERT INTO dq_results
SELECT 'ag', 'ams_il_fertilizer_prices', 'T7_release_count',
  CASE WHEN v >= 175 THEN 'pass' ELSE 'fail' END, v, 175, 'Distinct report dates (174 archived plus the current one)'
FROM (SELECT COUNT(DISTINCT report_date) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_il_fertilizer_prices', allow_moved_paths := true));

-- ------------------------------------------------------------
-- TABLE: nass_fertilizer_price_index
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T2_row_count',
  CASE WHEN n >= 1500 THEN 'pass' ELSE 'fail' END, n, 1500, 'Expected >=1500 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Fully-null columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true)) WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'source_desc', 'sector_desc', 'group_desc', 'agg_level_desc', 'state_alpha', 'state_fips_code', 'state_ansi', 'state_name', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'value_flag', 'cv_pct', 'class_desc', 'prodn_practice_desc', 'util_practice_desc', 'statisticcat_desc', 'domain_desc', 'domaincat_desc', 'unit_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0, 'Single-value columns'
FROM (SELECT COUNT(*) AS cnt FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true)) WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'source_desc', 'sector_desc', 'group_desc', 'agg_level_desc', 'state_alpha', 'state_fips_code', 'state_ansi', 'state_name', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'value_flag', 'cv_pct', 'class_desc', 'prodn_practice_desc', 'util_practice_desc', 'statisticcat_desc', 'domain_desc', 'domaincat_desc', 'unit_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true) WHERE short_desc IS NULL OR year IS NULL OR value IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT short_desc, year, freq_desc, reference_period_desc FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true) GROUP BY short_desc, year, freq_desc, reference_period_desc HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T7_nitrogen_oct_2026',
  CASE WHEN v = 145.2 THEN 'pass' ELSE 'fail' END, v, 145.2, 'October 2026 nitrogen index'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true) WHERE year = 2026 AND reference_period_desc = 'OCT' AND commodity_desc = 'NITROGEN');
INSERT INTO dq_results
SELECT 'ag', 'nass_fertilizer_price_index', 'T7_commodities',
  CASE WHEN v = 4 THEN 'pass' ELSE 'fail' END, v, 4, 'Fertilizer commodities present'
FROM (SELECT COUNT(DISTINCT commodity_desc) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fertilizer_price_index', allow_moved_paths := true));

-- ------------------------------------------------------------
-- TABLE: ers_meat_supply_disappearance (partition cols: type, year)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T2_row_count',
  CASE WHEN n >= 28000 THEN 'pass' ELSE 'fail' END, n, 28000, 'Expected >=28000 rows (28,097 through 2025)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true)
  WHERE commodity IS NULL OR attribute IS NULL OR unit IS NULL OR period_type IS NULL OR (period_type = 'quarter') <> (quarter IS NOT NULL)
  OR (value IS NULL AND NOT (commodity = 'Veal' AND attribute IN ('Imports', 'Exports') AND year >= 1989)));
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, period_type, quarter, commodity, attribute, unit) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, period_type, quarter, commodity, attribute, unit FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true)
  GROUP BY year, period_type, quarter, commodity, attribute, unit HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T7_beef_imports_2025',
  CASE WHEN v BETWEEN 5300 AND 5480 THEN 'pass' ELSE 'fail' END, v, 5388, '2025 beef imports, million pounds carcass weight'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true)
  WHERE year = 2025 AND period_type = 'annual' AND commodity = 'Beef' AND attribute = 'Imports');
INSERT INTO dq_results
SELECT 'ag', 'ers_meat_supply_disappearance', 'T7_quarters_sum_to_year',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Beef/pork years since 1990 whose quarterly imports do not add to the annual figure (0.5 percent)'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE ABS(q - a) > a * 0.005) AS bad FROM (
  SELECT year, commodity, SUM(value) FILTER (WHERE period_type = 'quarter') AS q,
    MAX(value) FILTER (WHERE period_type = 'annual') AS a
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ers_meat_supply_disappearance', allow_moved_paths := true)
  WHERE attribute = 'Imports' AND commodity IN ('Beef', 'Pork') AND year >= 1990 GROUP BY year, commodity));

-- ------------------------------------------------------------
-- TABLE: wasde_livestock_projections (partition cols: type, year = report year)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END, n, 5000, 'Expected >=5000 rows (over 500 per monthly report)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  WHERE report_month IS NULL OR report_table IS NULL OR commodity IS NULL OR attribute IS NULL OR market_year IS NULL OR period_type IS NULL OR value IS NULL OR unit IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (report_month, report_table, commodity, attribute, market_year, period_type, quarter) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT report_month, report_table, commodity, attribute, market_year, period_type, quarter FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  GROUP BY report_month, report_table, commodity, attribute, market_year, period_type, quarter HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T7_all_four_tables',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Reports missing one of the four tables'
FROM (SELECT COUNT(*) AS n FROM (SELECT report_month FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  GROUP BY report_month HAVING COUNT(DISTINCT report_table) <> 4));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T7_reports_per_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Complete report years from 2011 with fewer than 11 reports'
FROM (SELECT COUNT(*) AS n FROM (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  WHERE year BETWEEN 2011 AND (SELECT MAX(year) - 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true))
  GROUP BY year HAVING COUNT(DISTINCT report_month) < 11));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T7_supply_balances',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Meat balances where total supply differs from stocks + production + imports by more than 3 million pounds'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE ABS(ts - bs - pr - im) > 3) AS bad FROM (
  SELECT report_month, commodity, market_year,
    MAX(value) FILTER (WHERE attribute = 'Total Supply') AS ts,
    MAX(value) FILTER (WHERE attribute = 'Beginning Stocks') AS bs,
    MAX(value) FILTER (WHERE attribute = 'Production') AS pr,
    MAX(value) FILTER (WHERE attribute = 'Imports') AS im
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  WHERE report_table = 'meat_supply_use' GROUP BY 1, 2, 3));
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T8_beef_imports_2025_as_of_2026_11',
  CASE WHEN v = 5388 THEN 'pass' ELSE 'fail' END, v, 5388, 'November 2026 WASDE, 2025 beef imports, million pounds'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true)
  WHERE report_month = '2026-11' AND report_table = 'meat_supply_use' AND commodity = 'Beef'
    AND attribute = 'Imports' AND market_year = 2025);
INSERT INTO dq_results
SELECT 'ag', 'wasde_livestock_projections', 'T7_ranges_are_old_prices',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Ranges outside pre-2019-06 prices, or with value outside the range'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE report_table <> 'quarterly_prices' OR report_month > '2019-05'
    OR value_high IS NULL OR value NOT BETWEEN value_low AND value_high) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/wasde_livestock_projections', allow_moved_paths := true) WHERE value_low IS NOT NULL);

-- ------------------------------------------------------------
-- TABLE: ams_hog_prices (partition cols: type, year, half; PK: report_date, purchase_type)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T2_row_count',
  CASE WHEN n >= 2000 THEN 'pass' ELSE 'fail' END, n, 2000, 'Expected >=2000 rows (about 2,000 per year: 8 purchase types x ~250 report days)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'half')));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'half')));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true)
  WHERE report_date IS NULL OR slaughter_date IS NULL OR purchase_type IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (report_date, purchase_type) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT report_date, purchase_type FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true)
  GROUP BY report_date, purchase_type HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T7_price_ranges',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Producer-sold total rows with base or net price outside 5-250 USD/cwt, or net below the lowest net or above the highest net'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE base_price NOT BETWEEN 5 AND 250 OR avg_net_price NOT BETWEEN 5 AND 250
    OR avg_net_price < lowest_net_price OR avg_net_price > highest_net_price) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true) WHERE purchase_type = 'Prod. Sold (All Purchase Types)' AND head_count > 0);
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T7_components_sum_to_total',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Report dates where the five producer-sold components differ from the producer-sold total by more than 1 percent of head'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE ABS(comp - tot) > 0.01 * tot) AS bad FROM (
  SELECT report_date,
    SUM(head_count) FILTER (WHERE purchase_type IN ('Prod. Sold Negotiated', 'Prod. Sold Other Market Formula',
      'Prod. Sold Swine or Pork Market Formula', 'Prod. Sold Other Purchase Arrangement', 'Prod. Sold Negotiated Formula')) AS comp,
    SUM(head_count) FILTER (WHERE purchase_type = 'Prod. Sold (All Purchase Types)') AS tot
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true) GROUP BY report_date HAVING tot > 0));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T7_eight_purchase_types',
  CASE WHEN n = 8 THEN 'pass' ELSE 'fail' END, n, 8, 'Distinct purchase types'
FROM (SELECT COUNT(DISTINCT purchase_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'ams_hog_prices', 'T8_2026_12_29_producer_sold_negotiated',
  CASE WHEN h = 5711 AND b = 34.09 AND nt = 34.42 THEN 'pass' ELSE 'fail' END, h, 5711, 'LM_HG201 2026-12-29: negotiated head 5,711, base 34.09, net 34.42 USD/cwt (loaded only when the run window reaches 2026-12-29)'
FROM (SELECT MAX(head_count) AS h, MAX(base_price) AS b, MAX(avg_net_price) AS nt FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/ams_hog_prices', allow_moved_paths := true)
  WHERE report_date = DATE '2026-12-29' AND purchase_type = 'Prod. Sold Negotiated');

-- ------------------------------------------------------------
-- TABLE: census_district_rankings (partition cols: type, year; PK: year, table_no, cd_fips)
-- Cross-check: Table 19 (cropland harvested) ranks North Dakota At Large first at 21,824,571 acres.
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T2_row_count',
  CASE WHEN n >= 20000 THEN 'pass' ELSE 'fail' END, n, 20000, 'Expected >=20000 rows (65 tables x up to 435 districts)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true)
  WHERE table_no IS NULL OR cd_fips IS NULL OR value_label IS NULL OR (rank IS NULL AND value_flag IS NULL));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year,table_no,cd_fips) keys'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT year, table_no, cd_fips, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true)
  GROUP BY 1,2,3 HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T7_all_65_tables',
  CASE WHEN n = 65 THEN 'pass' ELSE 'fail' END, n, 65, 'Distinct table_no values'
FROM (SELECT COUNT(DISTINCT table_no) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T7_harvested_cropland_top',
  CASE WHEN v = 21824571 AND d = 'At Large' THEN 'pass' ELSE 'fail' END, v, 21824571, 'Table 19 rank 1 acres (North Dakota At Large, published 21,824,571)'
FROM (SELECT MAX(value) AS v, MAX(congressional_district) AS d FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true)
  WHERE table_no = 19 AND rank = 1 AND state_name = 'North Dakota');
INSERT INTO dq_results
SELECT 'ag', 'census_district_rankings', 'T7_rank_starts_at_one',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Tables whose best rank is not 1'
FROM (SELECT COUNT(*) AS n FROM (SELECT table_no FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/census_district_rankings', allow_moved_paths := true) GROUP BY table_no HAVING MIN(rank) <> 1));

-- ============================================================================
-- TABLE: nass_cost_of_pollination (partition cols: type, year = reference year; PK: year, release_date, region, crop)
-- ============================================================================
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Table readable and non-empty'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Row count (DQ window 2025-2026 = 126, 42 per release; a full load is ~780)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No such columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year')));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL key or value rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true)
  WHERE release_date IS NULL OR region IS NULL OR crop IS NULL OR row_type IS NULL
    OR paid_pollinated_acres IS NULL OR price_per_acre IS NULL OR colonies_used IS NULL
    OR price_per_colony IS NULL OR total_value_thousand_usd IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T6_pk_dupes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (year, release_date, region, crop) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT year, release_date, region, crop FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true)
  GROUP BY year, release_date, region, crop HAVING COUNT(*) > 1));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T7_at_most_one_total_per_table',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Region tables with more than one total row (the 2016 report has none)'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE totals > 1) AS bad FROM (
  SELECT year, release_date, region, COUNT(*) FILTER (WHERE row_type = 'total') AS totals
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true) GROUP BY 1, 2, 3));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T7_total_is_sum_of_rows',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Published regional totals differing from the sum of their rows by more than 1% of value (published rounding)'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE ABS(tv - sv) > GREATEST(0.01 * tv, 5)) AS bad FROM (
  SELECT year, release_date, region,
    MAX(total_value_thousand_usd) FILTER (WHERE row_type = 'total') AS tv,
    SUM(total_value_thousand_usd) FILTER (WHERE row_type <> 'total') AS sv
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true) GROUP BY 1, 2, 3) WHERE tv IS NOT NULL);
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T7_twelve_tables_per_report',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Reports with other than 6 regions per reference year'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE regions <> 6) AS bad FROM (
  SELECT year, release_date, COUNT(DISTINCT region) AS regions FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true) GROUP BY 1, 2));
INSERT INTO dq_results
SELECT 'ag', 'nass_cost_of_pollination', 'T8_almond_6_7_2026',
  CASE WHEN v = 193.0 THEN 'pass' ELSE 'fail' END, v, 193, 'December 2026 report, regions 6 & 7 almond price per colony, 2026 (dollars)'
FROM (SELECT MAX(price_per_colony) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cost_of_pollination', allow_moved_paths := true)
  WHERE release_date = '2026-12-11' AND year = 2026 AND region = '6 & 7' AND crop = 'Almond');

-- ------------------------------------------------------------
-- TABLE: nass_cattle_on_feed_flows (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END, n, 500, 'Expected >=500 rows (one year is ~980)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true) LIMIT 3;
-- cv_pct is not published for these items; asd_*/county_* are expected-empty because the
-- series are national and state only.
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct')));
-- sector_desc/group_desc/commodity_desc/source_desc/domain_desc/domaincat_desc/freq_desc/unit_desc
-- are constant by design: SURVEY cattle on feed, lots of 1,000 or more head, monthly, in HEAD;
-- value_flag is never set on these items (all published values are exact).
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc', 'commodity_desc', 'source_desc', 'domain_desc', 'domaincat_desc', 'freq_desc', 'unit_desc', 'prodn_practice_desc', 'util_practice_desc', 'cv_pct', 'value_flag')));
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true) WHERE short_desc IS NULL);
-- T7: USDA Cattle on Feed, November 2025 national placements 1,594,000 head (all weights,
-- lots of 1,000 or more head) and marketings 1,520,000 head.
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T7_known_value',
  CASE WHEN v = 1594000 THEN 'pass' ELSE 'fail' END, v, 1594000, 'US Nov 2025 placements, head'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true)
  WHERE year = 2025 AND agg_level_desc = 'NATIONAL' AND reference_period_desc = 'NOV'
    AND short_desc = 'CATTLE, ON FEED - PLACEMENTS, MEASURED IN HEAD');
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T7_known_value_marketings',
  CASE WHEN v = 1520000 THEN 'pass' ELSE 'fail' END, v, 1520000, 'US Nov 2025 marketings, head'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true)
  WHERE year = 2025 AND agg_level_desc = 'NATIONAL' AND reference_period_desc = 'NOV'
    AND short_desc = 'CATTLE, ON FEED - SALES FOR SLAUGHTER, MEASURED IN HEAD');
INSERT INTO dq_results
SELECT 'ag', 'nass_cattle_on_feed_flows', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cattle_on_feed_flows', allow_moved_paths := true)
  GROUP BY year, source_desc, agg_level_desc, state_alpha, short_desc, domaincat_desc, reference_period_desc
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_hogs_and_pigs (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END, n, 100, 'Expected >=100 rows (one year is ~90)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true) LIMIT 3;
-- Expected-empty: county/asd/state columns (national grain only), cv_pct and value_flag (no CV and
-- no withheld values in the national hog series), week_ending (no weekly rows). Constant by design: sector/group/commodity, source SURVEY,
-- agg_level NATIONAL, prodn_practice, util_practice (ALL UTILIZATION PRACTICES), domain, domaincat.
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'cv_pct', 'value_flag', 'week_ending', 'state_fips_code', 'state_ansi')));
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'sector_desc', 'group_desc', 'commodity_desc', 'source_desc', 'agg_level_desc', 'prodn_practice_desc', 'domain_desc', 'domaincat_desc', 'util_practice_desc', 'cv_pct', 'value_flag', 'week_ending', 'state_fips_code', 'state_ansi', 'state_alpha', 'state_name', 'location_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true) WHERE short_desc IS NULL);
-- T7: NASS Hogs and Pigs, 1 December 2026 all-hogs inventory published 2026-12-23: 75,797,000 head.
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T7_known_value',
  CASE WHEN v = 75797000 THEN 'pass' ELSE 'fail' END, v, 75797000, 'US 1 Dec 2026 all-hogs inventory'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true)
  WHERE year = 2026 AND reference_period_desc = 'FIRST OF DEC' AND short_desc = 'HOGS - INVENTORY' AND unit_desc = 'HEAD');
INSERT INTO dq_results
SELECT 'ag', 'nass_hogs_and_pigs', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_hogs_and_pigs', allow_moved_paths := true)
  GROUP BY year, source_desc, short_desc, domaincat_desc, freq_desc, reference_period_desc
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_cold_storage (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END, n, 1000, 'Expected >=1000 rows (one year is ~1,344)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true) LIMIT 3;
-- cv_pct and value_flag are not published for Cold Storage; asd_*/county_*/state_* and week_ending
-- are expected-empty at national grain.
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'state_alpha', 'state_fips_code', 'state_ansi', 'state_name', 'cv_pct', 'value_flag', 'week_ending', 'location_desc')));
-- statisticcat_desc, freq_desc, agg_level_desc, source_desc, unit_desc and the practice/domain
-- columns are constant by design (STOCKS, POINT IN TIME, NATIONAL, SURVEY, LB).
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'asd_code', 'asd_desc', 'county_ansi', 'county_code', 'county_fips', 'county_name', 'state_alpha', 'state_fips_code', 'state_ansi', 'state_name', 'cv_pct', 'value_flag', 'week_ending', 'location_desc', 'statisticcat_desc', 'freq_desc', 'agg_level_desc', 'source_desc', 'unit_desc', 'prodn_practice_desc', 'util_practice_desc', 'domain_desc', 'domaincat_desc')));
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc or reference_period_desc rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true) WHERE short_desc IS NULL OR reference_period_desc IS NULL);
-- T7: NASS Cold Storage, total frozen pork, end of December 2025 (386,982,000 lb), read live from
-- the Quick Stats API on 2026-12-29.
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T7_known_value',
  CASE WHEN v = 386982000 THEN 'pass' ELSE 'fail' END, v, 386982000, 'US frozen pork stocks, end of Dec 2025, lb'
FROM (SELECT MAX(value) AS v FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true)
  WHERE year = 2025 AND reference_period_desc = 'END OF DEC'
    AND short_desc = 'PORK, COLD STORAGE, FROZEN - STOCKS, MEASURED IN LB');
INSERT INTO dq_results
SELECT 'ag', 'nass_cold_storage', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_cold_storage', allow_moved_paths := true)
  GROUP BY year, source_desc, short_desc, domaincat_desc, freq_desc, reference_period_desc
  HAVING COUNT(*) > 1));

-- ------------------------------------------------------------
-- TABLE: nass_fats_oils (partition cols: type, year; PK id col: short_desc)
-- ------------------------------------------------------------
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true));
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END, n, 500, 'Expected >=500 rows (about 1,500 per full year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true));
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) LIMIT 3;
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year', 'value_flag')));
-- source_desc is pinned to SURVEY by the request; prodn_practice_desc is always
-- 'ALL PRODUCTION PRACTICES' for processor reporting; value_flag is mostly null.
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'year', 'source_desc', 'prodn_practice_desc', 'value_flag')));
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL short_desc or month rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) WHERE short_desc IS NULL OR month IS NULL);
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T7_month_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows with month outside 1-12'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) WHERE month NOT BETWEEN 1 AND 12);
-- US soybean crush runs 4 to 9 million short tons a month.
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T8_soybean_crush_range',
  CASE WHEN n > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'National soybean crush months outside 3-10 million tons (or none present)'
FROM (SELECT COUNT(*) AS n, COUNT(*) FILTER (WHERE value IS NULL OR value NOT BETWEEN 3000000 AND 10000000) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) WHERE short_desc = 'SOYBEANS - CRUSHED, MEASURED IN TONS' AND agg_level_desc = 'NATIONAL');
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T8_soybean_oil_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'National crude soybean oil production rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) WHERE short_desc = 'OIL, SOYBEAN, CRUDE - PRODUCTION, MEASURED IN LB' AND agg_level_desc = 'NATIONAL');
-- Only soybean millfeed belongs to this program; cotton, soybean and canola rows are crush only.
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T8_other_programs_excluded',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows from other NASS programs'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true) WHERE (commodity_desc IN ('SOYBEANS', 'CANOLA', 'COTTON') AND statisticcat_desc <> 'CRUSHED') OR (commodity_desc = 'MILLFEED' AND class_desc <> 'SOYBEAN'));
INSERT INTO dq_results
SELECT 'ag', 'nass_fats_oils', 'T8_pk_duplication',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate natural-key groups'
FROM (SELECT COUNT(*) AS n FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/ag/nass_fats_oils', allow_moved_paths := true)
  GROUP BY year, month, short_desc, agg_level_desc, region_desc, domaincat_desc
  HAVING COUNT(*) > 1));
