-- dq-lookback: 2
-- Crime Data Quality Check
-- Sources: FBI Crime Data Explorer (CDE) + Bureau of Justice Statistics (BJS)
-- Run: source .env.prod && envsubst < scripts/crime_dq.sql | duckdb

INSTALL iceberg; LOAD iceberg;
INSTALL httpfs;  LOAD httpfs;

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_region='auto';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_url_style='path';

CREATE TEMP TABLE dq_results (
  schema    VARCHAR,
  tbl       VARCHAR,
  test      VARCHAR,
  status    VARCHAR,
  value     DOUBLE,
  threshold DOUBLE,
  detail    VARCHAR
);

-- ============================================================================
-- cde_agencies (~19,600 law enforcement agencies; partitioned by type/state_abbr)
-- No year dimension — T8 checks row count instead of year range.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T2_row_count',
  CASE WHEN COUNT(*) >= 19000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 19000, 'expected >= 19,000 agencies across 51 jurisdictions'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols (warn — expected source characteristics)
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'state_abbr')
) t;

-- T5: all_same_value (warn — partition columns expected constant per-partition scan)
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'state_abbr')
) t;

-- T6: pk_nulls (ori NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'ori IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true)
WHERE ori IS NULL;

-- T7: 51 distinct state_abbr values (50 states + DC)
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 51 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT state_abbr), 51, 'distinct state_abbr (50 states + DC)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true);

-- T8: worker coverage — no year dimension; row count serves as proxy
INSERT INTO dq_results
SELECT 'crime', 'cde_agencies', 'T8_worker_coverage',
  CASE WHEN COUNT(*) >= 19000 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 19000,
  'no year dim; row count >= 19000 confirms historical worker wrote agency registry'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true);

-- ============================================================================
-- cde_offenses (crime rates by state, offense, month; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true);

-- T2: row_count (51 states × 10 offenses × 12 months × 4+ years)
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T2_row_count',
  CASE WHEN COUNT(*) >= (COUNT(DISTINCT year) - 1) * 6120 + 510 THEN 'pass' ELSE 'fail' END,
  COUNT(*), (COUNT(DISTINCT year) - 1) * 6120 + 510,
  '6120 rows/complete year (51 states × 10 offenses × 12 months); latest year YTD (>=510 = 1 month)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, offense_code NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR offense_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true)
WHERE state_abbr IS NULL OR offense_code IS NULL;

-- T7: offense_code in known UCR set
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'offense_code outside known UCR set'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true)
WHERE offense_code NOT IN (
  'violent-crime','property-crime','homicide','aggravated-assault','rape',
  'robbery','burglary','larceny','motor-vehicle-theft','arson'
);

-- T8: worker coverage — historical: MIN(year) <= 2025; daily: MAX(year) >= 2026
INSERT INTO dq_results
SELECT 'crime', 'cde_offenses', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_offenses', allow_moved_paths := true);

-- ============================================================================
-- cde_police_employment (officers/1000 pop by state/year; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 50 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 50, '~51 states/year (>=50/year allows a missing state)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, year NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL;

-- T7: officers_per_1000 non-negative where not null
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'officers_per_1000 < 0'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true)
WHERE officers_per_1000 IS NOT NULL AND officers_per_1000 < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment', allow_moved_paths := true);

-- ============================================================================
-- cde_police_employment_by_agency (agency-year sworn-officer counts; new 14 Sep 2026)
-- ============================================================================
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'iceberg_scan row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'at least one agency-year row present in DQ slice'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true) LIMIT 3;

-- T4: no fully-null columns (county_name allowed NULL because FBI publishes NULL for some agencies)
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0,
  CASE WHEN COUNT(*) = 0 THEN 'no fully-null columns' ELSE 'fully-null: ' || STRING_AGG(column_name, ', ') END
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'ori IS NULL OR year IS NULL OR state_abbr IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true)
WHERE ori IS NULL OR year IS NULL OR state_abbr IS NULL;

-- T6: pk_dupes (ori,year unique)
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (ori, year) rows'
FROM (
  SELECT ori, year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true)
  GROUP BY ori, year HAVING COUNT(*) > 1
);

-- T7: officer counts plausibly non-negative and bounded
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T7_officer_counts_plausible',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'male_officers or female_officers negative or > 60000 (NYPD scale is upper bound)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true)
WHERE (male_officers IS NOT NULL AND (male_officers < 0 OR male_officers > 60000))
   OR (female_officers IS NOT NULL AND (female_officers < 0 OR female_officers > 60000));

-- T7: ori→cde_agencies join reachability. cde_agencies is the current roster, so agencies that have
-- closed since they reported do not join; in the latest year they are about 1%, in 1985 about 8%.
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T7_ori_join_coverage',
  CASE WHEN pct <= 3 THEN 'pass' WHEN pct <= 10 THEN 'warn' ELSE 'fail' END,
  pct, 3, 'percent of latest-year ORIs with no matching row in cde_agencies'
FROM (
  SELECT 100.0 * COUNT(*) FILTER (WHERE a.ori IS NULL) / COUNT(*) AS pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true) p
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true) a
    ON a.ori = p.ori
  WHERE p.year = (SELECT MAX(year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true))
);

-- T7: one name per agency across all years
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T7_one_name_per_ori',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'ORIs carrying more than one agency_name'
FROM (
  SELECT ori FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true)
  GROUP BY ori
  HAVING COUNT(DISTINCT agency_name) > 1 OR COUNT(agency_name) < COUNT(*)
);

-- T7: agencies on the roster carry the roster's full name, as cde_agencies does
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T7_roster_name_match',
  CASE WHEN pct <= 1 THEN 'pass' ELSE 'fail' END,
  pct, 1, 'percent of rows joining cde_agencies whose agency_name differs from it'
FROM (
  SELECT 100.0 * COUNT(*) FILTER (WHERE p.agency_name IS DISTINCT FROM TRIM(a.agency_name)) / COUNT(*) AS pct
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true) p
  JOIN (SELECT DISTINCT ori, agency_name
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_agencies', allow_moved_paths := true)) a
    ON a.ori = p.ori
);

-- T7: state coverage — every year holds all 50 states and DC (Nebraska arrives coded NB). The FBI
-- has no West Virginia police employee data for 2008 or 2014.
INSERT INTO dq_results
SELECT 'crime', 'cde_police_employment_by_agency', 'T7_states_per_year',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'years short of states, beyond West Virginia in 2008 and 2014'
FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_police_employment_by_agency', allow_moved_paths := true)
  GROUP BY year
  HAVING COUNT(DISTINCT state_abbr) < CASE WHEN year IN (2008, 2014) THEN 50 ELSE 51 END
);

-- ============================================================================
-- cde_hate_crime_incidents (FBI hate crime bulk file, one row per incident; all years)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T2_row_count',
  CASE WHEN COUNT(*) >= 270000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 270000, 'the file holds the whole history since 1991'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name <> 'type'
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name <> 'type'
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'NULL incident_id, year, state_abbr, ori or victim_types'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true)
WHERE incident_id IS NULL OR year IS NULL OR state_abbr IS NULL OR ori IS NULL OR victim_types IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year differs from incident_date, or an unmapped FBI state code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true)
WHERE year IS DISTINCT FROM EXTRACT(YEAR FROM incident_date) OR state_abbr IN ('NB', 'GM');

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = COUNT(DISTINCT incident_id) THEN 'pass' ELSE 'fail' END,
  COUNT(*) - COUNT(DISTINCT incident_id), 0, 'duplicate incident_id'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crime_incidents', 'T9_year_coverage',
  CASE WHEN MIN(year) = 1991 AND MAX(year) >= 2025 AND COUNT(DISTINCT year) = MAX(year) - 1990 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT year), 35, 'MIN=' || MIN(year) || ' MAX=' || MAX(year)
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crime_incidents', allow_moved_paths := true);

-- ============================================================================
-- cde_hate_crimes (bias/incident stats by state/year; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'bias/incident categories across 51 states × 4+ years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, year NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL;

-- T7: count non-negative
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'count < 0 (unexpected negative hate crime count)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true)
WHERE count < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true);

-- T9: the API serves no victim type; a victim_type row is a response stored before that
INSERT INTO dq_results
SELECT 'crime', 'cde_hate_crimes', 'T9_no_victim_type',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'category = victim_type (see cde_hate_crime_incidents)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_hate_crimes', allow_moved_paths := true)
WHERE category = 'victim_type';

-- ============================================================================
-- cde_use_of_force (use-of-force metrics by state/year; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'participation/incident breakdowns across 51 states × 4+ years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, year NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL;

-- T7: 51 distinct state_abbr values
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT state_abbr) >= 51 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT state_abbr), 51, 'distinct state_abbr (50 states + DC)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true);

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_use_of_force', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_use_of_force', allow_moved_paths := true);

-- ============================================================================
-- cde_reta (Return A agency monthly counts; partitioned by type/year)
-- Bulk-download replacement for cde_crime_agency's per-ORI fan-out.
-- DQ sample mode caps each year at dqRowLimit=25000 rows — thresholds are cap-aware.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true);

-- T2: row_count (cap-aware floor; DQ samples dqRowLimit=25000/year, prod ~313k/year)
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 10000,
  '>=10000 rows/year — cap-aware floor well under the 25000/year DQ sample cap'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true) LIMIT 3;

-- T4: month coverage — the month-unpivot transformer must emit all 12 months
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T4_month_coverage',
  CASE WHEN COUNT(DISTINCT month) = 12 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT month), 12, 'distinct month must be 1-12 (RetaMonthUnpivotTransformer)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true);

-- T5: pk_nulls (ori, year, month NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T5_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'ori IS NULL OR year IS NULL OR month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true)
WHERE ori IS NULL OR year IS NULL OR month IS NULL;

-- T6: month range valid (1-12)
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T6_month_range',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'month outside 1-12'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true)
WHERE CAST(month AS INT) < 1 OR CAST(month AS INT) > 12;

-- T7: worker coverage — historical: MIN(year) <= 2025
INSERT INTO dq_results
SELECT 'crime', 'cde_reta', 'T7_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 THEN 'pass' ELSE 'warn' END,
  MIN(CAST(year AS INT)), 2025,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_reta', allow_moved_paths := true);

-- ============================================================================
-- cde_arrests (arrests by state/offense/demographics; partitioned by type/year)
-- ============================================================================

-- T0: response metadata (cde_properties) must not be loaded as rows
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T0_no_metadata_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with section = cde_properties'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true)
WHERE section = 'cde_properties';

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10000, '51 states × age/sex/race breakdowns × 4+ years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true) LIMIT 3;

-- category is NULL for every arrest row: the response goes straight from section to label
-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year', 'category')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'category')
) t;

-- T6: pk_nulls (state_abbr, year NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL;

-- T7: arrest count non-negative
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'count < 0 (unexpected negative arrest count)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true)
WHERE count < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests', allow_moved_paths := true);

-- ============================================================================
-- cde_arrests_by_offense (arrestee demographics per offense; partitioned by type/year)
-- ============================================================================

-- T1_existence
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true);

-- T2_row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100000, '51 states x 48 offenses x ~60 demographic labels per year'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5_all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'NULL primary key, offense or count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL OR offense_code IS NULL OR offense IS NULL
   OR section IS NULL OR label IS NULL OR "count" IS NULL;

-- T7_expected_values
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT offense_code) = 48 AND COUNT(DISTINCT section) = 4 AND COUNT(DISTINCT state_abbr) = 51 AND MIN("count") >= 0 AND SUM(CASE WHEN offense_code IN ('158', '300') THEN "count" ELSE 0 END) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT offense_code), 48, '48 offense codes, 4 sections, 51 states, non-negative, marijuana and vagrancy arrests present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true);

-- T8_pk_duplicates
INSERT INTO dq_results
SELECT 'crime', 'cde_arrests_by_offense', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (state_abbr, year, offense_code, section, label)'
FROM (
  SELECT state_abbr, year, offense_code, section, label
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_arrests_by_offense', allow_moved_paths := true)
  GROUP BY ALL HAVING COUNT(*) > 1
) d;

-- ============================================================================
-- cde_nibrs_offenses (FBI CDE NIBRS human trafficking; partitioned by type/year)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T2_row_count',
  CASE WHEN COUNT(*) >= 2000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2000, '52 areas x 2 offense codes x 12 months x 2+ years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr / offense_code / year / month IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true)
WHERE state_abbr IS NULL OR offense_code IS NULL OR year IS NULL OR month IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (state_abbr, offense_code, month) rows'
FROM (
  SELECT state_abbr, offense_code, month
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true)
  GROUP BY state_abbr, offense_code, month HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'negative measure, coverage > 100, or unknown offense_code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true)
WHERE offenses < 0 OR clearances < 0 OR offense_rate < 0 OR clearance_rate < 0
   OR population_coverage_pct < 0 OR population_coverage_pct > 100
   OR offense_code NOT IN ('64A', '64B');

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T7_all_areas_both_offenses',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'years without all 52 areas (51 states + national) x 2 offense codes'
FROM (
  SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true)
  GROUP BY year HAVING COUNT(DISTINCT state_abbr || offense_code) <> 104
);

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offenses', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true);

-- ============================================================================
-- cde_nibrs_offense_breakdowns (FBI CDE NIBRS human trafficking; partitioned by type/year)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10000, 'state-years with records x about 200 labels'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr / offense_code / year / section / category / label IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true)
WHERE state_abbr IS NULL OR offense_code IS NULL OR year IS NULL OR section IS NULL OR category IS NULL OR label IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (state_abbr, offense_code, year, section, category, label) rows'
FROM (
  SELECT state_abbr, offense_code, year, section, category, label
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true)
  GROUP BY state_abbr, offense_code, year, section, category, label HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'negative count, unknown section, or unknown offense_code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true)
WHERE count < 0 OR section NOT IN ('victim', 'offender', 'offense')
   OR offense_code NOT IN ('64A', '64B');

-- national victim-by-sex records reconcile to the national monthly offense counts
INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T7_victims_match_offenses',
  CASE WHEN COUNT(*) > 0 AND COUNT(*) FILTER (WHERE ABS(v.n - o.n) > 0.01 * o.n) = 0
       THEN 'pass' ELSE 'warn' END,
  COUNT(*) FILTER (WHERE ABS(v.n - o.n) > 0.01 * o.n), 0,
  'national year + offense_code where victim sex total differs from offenses by over 1%'
FROM (
  SELECT CAST(year AS INT) AS y, offense_code, SUM(count) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true)
  WHERE state_abbr = 'national' AND section = 'victim' AND category = 'sex'
  GROUP BY 1, 2
) v
JOIN (
  SELECT CAST(year AS INT) AS y, offense_code, SUM(offenses) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offenses', allow_moved_paths := true)
  WHERE state_abbr = 'national'
  GROUP BY 1, 2
) o ON v.y = o.y AND v.offense_code = o.offense_code;

INSERT INTO dq_results
SELECT 'crime', 'cde_nibrs_offense_breakdowns', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_nibrs_offense_breakdowns', allow_moved_paths := true);

-- ============================================================================
-- cde_shr (Supplementary Homicide Reports; partitioned by type/year)
-- ============================================================================

-- T0: response metadata (cde_properties) must not be loaded as rows
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T0_no_metadata_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with section = cde_properties'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true)
WHERE section = 'cde_properties';

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T2_row_count',
  CASE WHEN COUNT(*) >= 2000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2000, 'victim/offender demographics × 51 states × 4+ years'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, year NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL;

-- T7: count non-negative
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'count < 0 (unexpected negative SHR count)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true)
WHERE count < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_shr', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr', allow_moved_paths := true);

-- ============================================================================
-- cde_shr_incidents (SHR master file, one row per record; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true);

-- T2: row_count (a complete master-file year carries well over 9,000 records)
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T2_row_count',
  CASE WHEN COUNT(*) >= 9000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 9000, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5_all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'NULL year, record_number, state_abbr, ori or month'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true)
WHERE year IS NULL OR record_number IS NULL OR state_abbr IS NULL OR ori IS NULL OR month IS NULL;

-- T7: expected values
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'month, victim_count, offender_count out of range or firearm_type inconsistent with firearm_used'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true)
WHERE month NOT BETWEEN 1 AND 12 OR victim_count < 1 OR offender_count < 1
  OR firearm_used <> (firearm_type IS NOT NULL);

-- T8: PK duplication guard
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T8_pk_duplicates',
  CASE WHEN COUNT(*) = COUNT(DISTINCT (year, record_number)) THEN 'pass' ELSE 'fail' END,
  COUNT(*) - COUNT(DISTINCT (year, record_number)), 0, 'duplicate (year, record_number)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true);

-- T9: handguns are the most common stated firearm type in every complete year
INSERT INTO dq_results
SELECT 'crime', 'cde_shr_incidents', 'T9_handgun_majority',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'years where handgun records do not exceed rifle plus shotgun records'
FROM (
  SELECT year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_shr_incidents', allow_moved_paths := true)
  GROUP BY year
  HAVING COUNT(*) FILTER (WHERE handgun_used)
      <= COUNT(*) FILTER (WHERE rifle_used) + COUNT(*) FILTER (WHERE shotgun_used)
) t;

-- ============================================================================
-- cde_leoka (Officers Killed/Assaulted; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 50 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 50, '~51 states/year (>=50/year allows a missing state)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'section')
) t;

-- T6: pk_nulls (year, section, category, label NOT NULL) and one row per key
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year, section, category or label IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true)
WHERE year IS NULL OR section IS NULL OR category IS NULL OR label IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T6_pk_duplicates',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'more than one row per (year, section, category, label)'
FROM (
  SELECT year, section, category, label
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true)
  GROUP BY year, section, category, label
  HAVING COUNT(*) > 1
) d;

-- T7: count non-negative
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'count < 0 (unexpected negative LEOKA count)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true)
WHERE count < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_leoka', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_leoka', allow_moved_paths := true);

-- ============================================================================
-- cde_trends (national rolling crime trend %; partitioned by type only)
-- No year dimension — T8 checks row count as proxy.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5, 'at least 5 offense trend rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- cde_trends is a single national snapshot: current_range and last_refresh_date are
    -- one value by design, not a data defect.
    AND column_name NOT IN ('type', 'year', 'current_range', 'last_refresh_date')
) t;

-- T6: pk_nulls (offense_name NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'offense_name IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true)
WHERE offense_name IS NULL;

-- T7: trend_pct non-null
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'trend_pct IS NULL (trend data missing)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true)
WHERE trend_pct IS NULL;

-- T8: worker coverage — no year dim; daily worker overwrites with fresh rolling data
INSERT INTO dq_results
SELECT 'crime', 'cde_trends', 'T8_worker_coverage',
  CASE WHEN COUNT(*) >= 5 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 5,
  'no year dim; row count >= 5 confirms at least one worker wrote national trend data'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_trends', allow_moved_paths := true);

-- ============================================================================
-- ice_detention_population_by_criminality (TRAC-compiled ICE/CBP detention
-- snapshots unpivoted by arresting_agency x criminality; partitioned by type only)
-- No year dimension — T8 checks row count as proxy.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true);

-- T2: row_count (155 source snapshots x 12 unpivoted rows each as of 2026-09-28;
-- >=1800 tolerates the source publishing additional snapshot dates over time)
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1800 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1800, 'at least 1800 rows (155 snapshots x 12 agency/criminality rows)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design. arresting_agency (3 values:
    -- ICE/CBP/Total) and criminality (4 values: Convicted Criminal/Pending Criminal
    -- Charges/Other Immigration Violator/All) are real, expected fixed category sets,
    -- not true single-value constants — excluded here as a design guard even though
    -- approx_unique would naturally exceed 1 for both.
    AND column_name NOT IN ('type', 'arresting_agency', 'criminality')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'snapshot_date IS NULL OR arresting_agency IS NULL OR criminality IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true)
WHERE snapshot_date IS NULL OR arresting_agency IS NULL OR criminality IS NULL;

-- T6: pk_dupes (snapshot_date, arresting_agency, criminality unique)
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (snapshot_date, arresting_agency, criminality) rows'
FROM (
  SELECT snapshot_date, arresting_agency, criminality
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true)
  GROUP BY snapshot_date, arresting_agency, criminality HAVING COUNT(*) > 1
);

-- T7: detained_population non-null
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'detained_population IS NULL (count missing for this agency/criminality)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true)
WHERE detained_population IS NULL;

-- T8: worker coverage — no year dim; daily worker overwrites with fresh snapshot data
INSERT INTO dq_results
SELECT 'crime', 'ice_detention_population_by_criminality', 'T8_worker_coverage',
  CASE WHEN COUNT(*) >= 1800 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 1800,
  'no year dim; row count >= 1800 confirms at least one worker wrote full snapshot history'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_population_by_criminality', allow_moved_paths := true);

-- ============================================================================
-- ice_detention_deaths (ICE death reports FY2018+ and the FY2004-2017 death list)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T2_row_count',
  CASE WHEN COUNT(*) >= 296 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 296, 'full published history'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null primary key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
WHERE death_date IS NULL OR detainee_name IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate primary key'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
  GROUP BY death_date, detainee_name HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T7_death_list_rows',
  CASE WHEN COUNT(*) = 172 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 172, 'the 2003-2017 list numbers its rows 1-172'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
WHERE source_series = 'death_list_fy2004_2017';

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T7_fy2020_reports',
  CASE WHEN COUNT(*) = 21 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 21, 'ICE death reports for FY2020'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
WHERE source_series = 'detainee_death_report' AND fiscal_year = 2020;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T7_age_range',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'age outside 0-105'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
WHERE age < 0 OR age > 105;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T7_facility_review_backlog',
  CASE WHEN COUNT(*) <= 15 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 15, 'death reports missing from crime/ice_death_report_facilities.json'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true)
WHERE facility_status = 'not_yet_reviewed';

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_deaths', 'T7_facility_join',
  CASE WHEN COUNT(*) <= 3 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 3, 'FY2019-2026 facility_key with no population row that year (ICE omits some facilities in some years)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_deaths', allow_moved_paths := true) d
WHERE d.facility_key IS NOT NULL AND d.fiscal_year BETWEEN 2019 AND 2026
  AND NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true) f
    WHERE f.facility_key = d.facility_key AND f.fiscal_year = d.fiscal_year);

-- ============================================================================
-- ice_detention_facility_population (ICE fiscal-year detention statistics)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1200 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1200, 'full published history'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null primary key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR facility_name IS NULL OR state IS NULL OR address IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate primary key'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true)
  GROUP BY fiscal_year, facility_name, state, address HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T7_fy2019_national_adp',
  CASE WHEN SUM(average_daily_population) BETWEEN 45000 AND 55000 THEN 'pass' ELSE 'fail' END,
  CAST(SUM(average_daily_population) AS BIGINT), 49142, 'FY2019 national ADP summed over facilities (ICE reported about 50,000)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true)
WHERE fiscal_year = 2019;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T7_stewart_fy2019',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'Stewart Detention Center FY2019 ADP about 1,911'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true)
WHERE fiscal_year = 2019 AND facility_name = 'STEWART DETENTION CENTER' AND average_daily_population BETWEEN 1900 AND 1920;

INSERT INTO dq_results
SELECT 'crime', 'ice_detention_facility_population', 'T8_worker_coverage',
  CASE WHEN COUNT(DISTINCT fiscal_year) >= 8 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT fiscal_year), 8, 'no year dim; FY2019-2026 present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_detention_facility_population', allow_moved_paths := true);

-- ============================================================================
-- ice_arrests_monthly (Deportation Data Project ICE arrests aggregated by month x AOR x
-- criminality x method; partitioned by type only). No year dimension — T8 checks coverage.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true);

-- T2: row_count (47 months x 26 AORs x 3 categories x up to 4 methods; >=5000 is a floor)
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'at least 5000 monthly rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'month_start, criminality or arrest_method IS NULL (area_of_responsibility is nullable: blank in source)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true)
WHERE month_start IS NULL OR criminality IS NULL OR arrest_method IS NULL;

-- T6: pk_dupes
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (month_start, area_of_responsibility, criminality, arrest_method) rows'
FROM (
  SELECT month_start, area_of_responsibility, criminality, arrest_method
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true)
  GROUP BY month_start, area_of_responsibility, criminality, arrest_method HAVING COUNT(*) > 1
);

-- T7: expected values — positive counts, only the three known criminality labels, and the
-- series reaches 2026 (the 2025-26 gap this table exists to close)
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'arrests <= 0, unknown criminality label, or no month in 2026'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true)
  WHERE arrests <= 0
     OR criminality NOT IN ('Convicted Criminal', 'Pending Criminal Charges',
                            'Other Immigration Violator')
  UNION ALL
  SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true) WHERE month_start >= DATE '2026-01-01')
);

-- T8: worker coverage — no year dim; the daily worker writes the full history
INSERT INTO dq_results
SELECT 'crime', 'ice_arrests_monthly', 'T8_worker_coverage',
  CASE WHEN COUNT(DISTINCT month_start) >= 40 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT month_start), 40,
  'no year dim; at least 40 distinct months confirms a worker wrote the full history'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ice_arrests_monthly', allow_moved_paths := true);

-- ============================================================================
-- cde_supplemental (stolen/recovered property values; partitioned by type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 400 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 400, '~561/year (51 states × ~11 property types)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: pk_nulls (state_abbr, year, property_type NOT NULL)
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state_abbr IS NULL OR year IS NULL OR property_type IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true)
WHERE state_abbr IS NULL OR year IS NULL OR property_type IS NULL;

-- T7: stolen_value non-negative where not null
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'stolen_value < 0'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true)
WHERE stolen_value IS NOT NULL AND stolen_value < 0;

-- T8: worker coverage
INSERT INTO dq_results
SELECT 'crime', 'cde_supplemental', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2025 AND MAX(CAST(year AS INT)) >= 2026 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2026,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | historical: MIN<=2025, daily: MAX>=2026'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cde_supplemental', allow_moved_paths := true);

-- ============================================================================
-- bjs_nibrs_estimates (6 SODA endpoints; partitioned by type/endpoint_id)
-- No year dimension — T8 checks endpoint count as proxy.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100, '6 SODA endpoints × multiple indicators'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'analysis_weight_name')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'NULL in a primary key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true)
WHERE endpoint_id IS NULL OR der_variable_name IS NULL OR estimate_type IS NULL
  OR permutation_number IS NULL OR time_series_start_year IS NULL;

-- T10: declared primary key is unique
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T10_pk_unique',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'primary key values carried by more than one row'
FROM (
  SELECT endpoint_id, der_variable_name, estimate_type, permutation_number, time_series_start_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true)
  GROUP BY ALL
  HAVING COUNT(*) > 1
) t;

-- T7: all 6 SODA endpoints present
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT endpoint_id) >= 6 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT endpoint_id), 6, 'distinct endpoint_id count (expect 6 SODA datasets)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true);

-- T8: worker coverage — no year dim; endpoint count confirms worker wrote all 6 sources
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T8_worker_coverage',
  CASE WHEN COUNT(DISTINCT endpoint_id) >= 6 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT endpoint_id), 6,
  'no year dim; 6 distinct endpoint_ids confirms full BJS NIBRS ingest by at least one worker'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true);

-- T9: estimate_unweighted is published for every non-zero estimate, of every estimate type
-- (the source omits it only where the estimate is zero)
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T9_unweighted_coverage',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'non-zero estimates with estimate_unweighted IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true)
WHERE estimate <> 0 AND estimate_unweighted IS NULL;

-- T11: an endpoint whose row count is a multiple of the SODA page size was cut off at a page
INSERT INTO dq_results
SELECT 'crime', 'bjs_nibrs_estimates', 'T11_page_truncation',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0,
  'endpoints with a row count that is a multiple of 50000: '
    || COALESCE(STRING_AGG(endpoint_id, ', '), 'none')
FROM (
  SELECT endpoint_id
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nibrs_estimates', allow_moved_paths := true)
  GROUP BY endpoint_id
  HAVING COUNT(*) % 50000 = 0
) t;

-- ============================================================================
-- bjs_ncvs_personal (NCVS personal victimization microdata; type/year)
-- 2-year publication lag — historical: MIN<=2022, daily confirmed by MAX>=2022
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T2_row_count',
  CASE WHEN COUNT(*) >= COUNT(DISTINCT year) * 200 THEN 'pass' ELSE 'fail' END,
  COUNT(*), COUNT(DISTINCT year) * 200, 'NCVS microdata; hundreds of rows/survey year (>=200/year)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: skipped — all columns declared nullable in bjs_ncvs_personal

-- T7: multiple distinct years present
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT year) >= 2 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT year), 2, 'distinct survey years (expect >= 2022)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true);

-- T8: worker coverage — NCVS 2-year lag: historical covers 2022+; MAX>=2022 sufficient
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2022 AND MAX(CAST(year AS INT)) >= 2022 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2022,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | NCVS 2yr lag: historical: MIN<=2022, MAX>=2022'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true);

-- T9: every row carries source fields; a year of all-null rows is a mis-read cached response
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal', 'T9_null_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with yearq IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal', allow_moved_paths := true)
WHERE yearq IS NULL;

-- ============================================================================
-- nopd_police_reports (NOPD Electronic Police Report, data.nola.gov; partitioned by type)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000000, '2010-2025 resources hold about 2.5 million report rows (offender x victim per report)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'item_number/year/occurred_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true)
WHERE item_number IS NULL OR year IS NULL OR occurred_date IS NULL;

-- year must agree with the resource: a resource holds its own year (a few late-filed rows
-- can fall in the prior year)
INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T7_year_range',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year outside 2009 to the current year'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true)
WHERE year < 2009 OR year > EXTRACT(year FROM current_date);

-- 2023 NOPD murders: the city reported 2023 as its deadliest recent year; report-level count
-- of homicide signal types must be in the hundreds, not tens or thousands
INSERT INTO dq_results
SELECT 'crime', 'nopd_police_reports', 'T7_2023_homicide_reports',
  CASE WHEN COUNT(DISTINCT item_number) BETWEEN 100 AND 400 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT item_number), 200, '2023 reports with a HOMICIDE signal, expected 100 to 400'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nopd_police_reports', allow_moved_paths := true)
WHERE year = 2023 AND signal_description LIKE 'HOMICIDE%';

-- ============================================================================
-- bjs_ncvs_personal_pop (NCVS personal population/demographics; type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'survey respondent demographic rows from 2022+'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: skipped — all columns declared nullable

-- T7: multiple distinct years present
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT year) >= 2 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT year), 2, 'distinct survey years (expect >= 2022)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true);

-- T8: worker coverage — NCVS 2-year lag
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2022 AND MAX(CAST(year AS INT)) >= 2022 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2022,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | NCVS 2yr lag: historical: MIN<=2022, MAX>=2022'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true);

-- T9: every row carries source fields; a year of all-null rows is a mis-read cached response
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_personal_pop', 'T9_null_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with yearq IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_personal_pop', allow_moved_paths := true)
WHERE yearq IS NULL;

-- ============================================================================
-- bjs_ncvs_household (NCVS household property crime victimization; type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'household victimization incidents from 2022+'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year', 'newcrime')
) t;

-- T6: skipped — all columns declared nullable

-- T7: multiple distinct years present
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT year) >= 2 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT year), 2, 'distinct survey years (expect >= 2022)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true);

-- T8: worker coverage — NCVS 2-year lag
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2022 AND MAX(CAST(year AS INT)) >= 2022 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2022,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | NCVS 2yr lag: historical: MIN<=2022, MAX>=2022'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true);

-- T9: every row carries source fields; a year of all-null rows is a mis-read cached response
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household', 'T9_null_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with yearq IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household', allow_moved_paths := true)
WHERE yearq IS NULL;

-- ============================================================================
-- bjs_ncvs_household_pop (NCVS household demographics denominator; type/year)
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true);

-- T2: row_count
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, 'household demographic rows from 2022+'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'year')
) t;

-- T6: skipped — all columns declared nullable

-- T7: multiple distinct years present
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T7_expected_values',
  CASE WHEN COUNT(DISTINCT year) >= 2 THEN 'pass' ELSE 'warn' END,
  COUNT(DISTINCT year), 2, 'distinct survey years (expect >= 2022)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true);

-- T8: worker coverage — NCVS 2-year lag
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T8_worker_coverage',
  CASE WHEN MIN(CAST(year AS INT)) <= 2022 AND MAX(CAST(year AS INT)) >= 2022 THEN 'pass' ELSE 'warn' END,
  MAX(CAST(year AS INT)), 2022,
  'MIN=' || MIN(year) || ' MAX=' || MAX(year) || ' | NCVS 2yr lag: historical: MIN<=2022, MAX>=2022'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true);

-- T9: every row carries source fields; a year of all-null rows is a mis-read cached response
INSERT INTO dq_results
SELECT 'crime', 'bjs_ncvs_household_pop', 'T9_null_rows',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows with yearq IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_ncvs_household_pop', allow_moved_paths := true)
WHERE yearq IS NULL;

-- ============================================================================
-- ussc_sentencing_counts (USSC federal sentencing counts; partitioned by type/year = fiscal year)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T2_row_count',
  CASE WHEN COUNT(*) >= 5000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 5000, 'offense x drug x citizenship x district per fiscal year; at least 5000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
    -- a run scoped to one fiscal year holds a single offense_scheme and year
    AND column_name NOT IN ('year', 'offense_scheme')
) t;

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year/offense_scheme/district_code/cases IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true)
WHERE year IS NULL OR offense_scheme IS NULL OR district_code IS NULL OR cases IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, offense_code, drug_code, citizenship_code, district_code) rows'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true)
  GROUP BY year, offense_scheme, offense_code, drug_code, citizenship_code, district_code
  HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T7_prison_le_cases',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'prison_cases > cases, or a mean outside 0 to 470 months'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true)
WHERE prison_cases > cases OR cases < 1
   OR (mean_prison_months IS NOT NULL AND (mean_prison_months <= 0 OR mean_prison_months > 470));

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T7_fy2024_total_cases',
  CASE WHEN SUM(cases) = 61678 THEN 'pass' ELSE 'fail' END,
  SUM(cases), 61678, 'FY2024 sentenced offenders = 61678 (opafy24nid_csv.zip record count)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true)
WHERE year = 2024;

INSERT INTO dq_results
SELECT 'crime', 'ussc_sentencing_counts', 'T7_fy2024_us_citizens',
  CASE WHEN SUM(cases) = 40038 THEN 'pass' ELSE 'fail' END,
  SUM(cases), 40038, 'FY2024 CITIZEN = 1 (U.S. Citizen) offenders = 40038'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/ussc_sentencing_counts', allow_moved_paths := true)
WHERE year = 2024 AND citizenship_code = 1;

-- ============================================================================
-- dhs_repatriations_by_year (OHSS Yearbook enforcement workbook; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T2_row_count',
  CASE WHEN COUNT(*) >= 130 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 130, 'FY1892-FY2023 is 132 fiscal years; at least 130'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true)
WHERE fiscal_year IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year) rows'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true)
  GROUP BY fiscal_year HAVING COUNT(*) > 1
);

-- T7: spot-check against the published OHSS Table 39 (FY2000: 188,470 removals, 1,675,880
-- enforcement returns, 1,864,340 total; FY2024 or later rows only add to the series)
INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2000 removals=188470 enforcement_returns=1675880 total=1864340'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true)
WHERE fiscal_year = 2000 AND removals = 188470 AND enforcement_returns = 1675880
  AND total_removals_and_returns = 1864340;

-- T7: the total is the sum of its three parts wherever the parts exist (rounded to tens)
INSERT INTO dq_results
SELECT 'crime', 'dhs_repatriations_by_year', 'T7_total_is_sum',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'total_removals_and_returns differs from the sum of its parts by more than 30'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_repatriations_by_year', allow_moved_paths := true)
WHERE removals IS NOT NULL
  AND ABS(total_removals_and_returns
          - (COALESCE(administrative_returns, 0) + COALESCE(enforcement_returns, 0) + removals)) > 30;

-- ============================================================================
-- dhs_removals_by_criminal_status (OHSS Yearbook enforcement workbook; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, '10 fiscal years x ~200 geographies is well over 1000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    -- geo_level is a 3-value category set (total/region/country), not a constant
    AND column_name NOT IN ('type', 'geo_level')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR geo_level IS NULL OR geography IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR geo_level IS NULL OR geography IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, geo_level, geography) rows'
FROM (
  SELECT fiscal_year, geo_level, geography
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true)
  GROUP BY fiscal_year, geo_level, geography HAVING COUNT(*) > 1
);

-- T7: spot-check against the OHSS removals-by-known-criminal-status sheet (FY2015 Total: 323,860
-- removals, 137,470 criminal, 186,390 non-criminal)
INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2015 total removals=323860 criminal=137470 non_criminal=186390'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true)
WHERE fiscal_year = 2015 AND geo_level = 'total' AND removals_total = 323860
  AND removals_criminal = 137470 AND removals_non_criminal = 186390;

-- ============================================================================
-- bjs_nps_prisoners (BJS prisoner counts; snapshot table partitioned by type only)
-- No year dimension: T8 checks the year span as proxy.
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T2_row_count',
  CASE WHEN COUNT(*) >= 7000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 7000, 'at least 7000 jurisdiction-year-sex rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null year, jurisdiction_name or sex'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true)
WHERE year IS NULL OR jurisdiction_name IS NULL OR sex IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, jurisdiction_name, sex) rows'
FROM (
  SELECT year, jurisdiction_name, sex
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true)
  GROUP BY year, jurisdiction_name, sex HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year before 1978, negative count, or state row without a code'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true)
WHERE year < 1978 OR year > 2100 OR jurisdiction_population < 0 OR admissions < 0 OR releases < 0
  OR (jurisdiction_level = 'state' AND length(state_abbr) <> 2);

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T7_new_york_2021',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'NY 2021: jurisdiction 30338, admissions 8612, releases 12411'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true)
WHERE year = 2021 AND state_abbr = 'NY' AND sex = 'Total'
  AND jurisdiction_population = 30338 AND admissions = 8612 AND releases = 12411;

INSERT INTO dq_results
SELECT 'crime', 'bjs_nps_prisoners', 'T8_year_span',
  CASE WHEN MIN(year) = 1978 AND MAX(year) >= 2021 THEN 'pass' ELSE 'fail' END,
  MAX(year), 2021, 'years 1978 to at least 2021'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_nps_prisoners', allow_moved_paths := true);

-- ============================================================================
-- bjs_prisoners_release (BJS prisoner counts; snapshot table partitioned by type only)
-- No year dimension: T8 checks the year span as proxy.
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T2_row_count',
  CASE WHEN COUNT(*) >= 450 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 450, 'at least 450 jurisdiction-year-sex rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null year, jurisdiction_name or sex'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true)
WHERE year IS NULL OR jurisdiction_name IS NULL OR sex IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, jurisdiction_name, sex) rows'
FROM (
  SELECT year, jurisdiction_name, sex
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true)
  GROUP BY year, jurisdiction_name, sex HAVING COUNT(*) > 1
) d;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year before 2021, negative count, or rate outside 0..5000'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true)
WHERE year < 2021 OR year > 2100 OR jurisdiction_population < 0
  OR imprisonment_rate < 0 OR imprisonment_rate > 5000;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T7_new_york_2023',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'NY 2023: jurisdiction 32583, rate 167'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true)
WHERE year = 2023 AND state_abbr = 'NY' AND sex = 'Total'
  AND jurisdiction_population = 32583 AND imprisonment_rate = 167;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T7_us_total_2023',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'US 2023: jurisdiction 1254224, rate 360'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true)
WHERE year = 2023 AND jurisdiction_level = 'us_total' AND sex = 'Total'
  AND jurisdiction_population = 1254224 AND imprisonment_rate = 360;

INSERT INTO dq_results
SELECT 'crime', 'bjs_prisoners_release', 'T8_year_span',
  CASE WHEN MIN(year) = 2021 AND MAX(year) >= 2023 THEN 'pass' ELSE 'fail' END,
  MAX(year), 2023, 'years 2021 to at least 2023'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/bjs_prisoners_release', allow_moved_paths := true);

-- ============================================================================
-- vera_county_jail_population (Vera Incarceration Trends county jail file; snapshot table partitioned by type only)
-- No year dimension: T8 checks row count as proxy.
-- ============================================================================

-- T1: existence
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true);

-- T2: row_count (98,583 county-years with a jail measure as of 2026-12-24)
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T2_row_count',
  CASE WHEN COUNT(*) >= 90000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 90000, 'at least 90000 county-year rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true);

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year IS NULL OR county_fips IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true)
WHERE year IS NULL OR county_fips IS NULL;

-- T6: pk_dupes (year, county_fips unique)
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, county_fips) rows'
FROM (
  SELECT year, county_fips
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true)
  GROUP BY year, county_fips HAVING COUNT(*) > 1
);

-- T7: expected values: years inside 1970..current year, non-negative populations,
-- FIPS five digits
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T7_expected_values',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year outside 1970..2100, negative jail_pop/capacity, or county_fips not 5 digits'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true)
WHERE year < 1970 OR year > 2100 OR total_jail_pop < 0 OR jail_rated_capacity < 0
  OR length(county_fips) <> 5;

-- T7: Wake County NC 2023 reference point (Vera: 1411.75 average jail population)
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T7_wake_2023',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'county_fips 37183, year 2023, total_jail_pop between 1400 and 1420'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true)
WHERE county_fips = '37183' AND year = 2023 AND total_jail_pop BETWEEN 1400 AND 1420;

-- T8: worker coverage: no year dim; row count confirms a full file was written
INSERT INTO dq_results
SELECT 'crime', 'vera_county_jail_population', 'T8_worker_coverage',
  CASE WHEN COUNT(*) >= 90000 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 90000,
  'no year dim; row count >= 90000 confirms the full county file was written'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/vera_county_jail_population', allow_moved_paths := true);

-- T7: the regions sum to the total (rounded to tens, so allow a small gap)
INSERT INTO dq_results
SELECT 'crime', 'dhs_removals_by_criminal_status', 'T7_regions_sum_to_total',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'fiscal years where the region rows differ from the total row by more than 100'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_removals_by_criminal_status', allow_moved_paths := true)
  GROUP BY fiscal_year
  HAVING ABS(SUM(CASE WHEN geo_level = 'region' THEN removals_total END)
             - SUM(CASE WHEN geo_level = 'total' THEN removals_total END)) > 100
);

-- ============================================================================
-- dhs_lpr_by_year (OHSS lawful permanent residents; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T2_row_count',
  CASE WHEN COUNT(*) >= 205 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 205, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true)
WHERE fiscal_year IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year) rows'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true)
  GROUP BY fiscal_year HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_year', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2023 lpr_count=1172910 (OHSS Yearbook Table 1)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_year', allow_moved_paths := true)
WHERE fiscal_year = 2023 AND lpr_count = 1172910;

-- ============================================================================
-- dhs_lpr_by_class_of_admission (OHSS lawful permanent residents; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T2_row_count',
  CASE WHEN COUNT(*) >= 600 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 600, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design; class_level is a small category set
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'class_level')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR admission_type IS NULL OR class_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR admission_type IS NULL OR class_code IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, admission_type, class_code) rows'
FROM (
  SELECT fiscal_year, admission_type, class_code
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true)
  GROUP BY fiscal_year, admission_type, class_code HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2023 total=1172910 (Table 6)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true)
WHERE fiscal_year = 2023 AND admission_type = 'total' AND class_code = 'total' AND lpr_count = 1172910;

-- cells are rounded to tens and some are withheld, so allow a small gap
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_class_of_admission', 'T7_majors_sum_to_total',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'groups where the major rows differ from the total row by more than 200'
FROM (
  SELECT fiscal_year, admission_type
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_class_of_admission', allow_moved_paths := true)
  GROUP BY fiscal_year, admission_type
  HAVING ABS(SUM(CASE WHEN class_level = 'major' THEN lpr_count END)
             - SUM(CASE WHEN class_level = 'total' THEN lpr_count END)) > 200
);

-- ============================================================================
-- dhs_lpr_by_country (OHSS lawful permanent residents; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T2_row_count',
  CASE WHEN COUNT(*) >= 3500 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 3500, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design; country_basis is a small category set
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type', 'country_basis')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR country_basis IS NULL OR geo_level IS NULL OR geography IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR country_basis IS NULL OR geo_level IS NULL OR geography IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, country_basis, geo_level, geography) rows'
FROM (
  SELECT fiscal_year, country_basis, geo_level, geography
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true)
  GROUP BY fiscal_year, country_basis, geo_level, geography HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2024 born in Afghanistan=50310 (Table 3)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true)
WHERE fiscal_year = 2024 AND country_basis = 'birth' AND geography = 'Afghanistan' AND lpr_count = 50310;

-- cells are rounded to tens and some are withheld, so allow a small gap
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_country', 'T7_regions_sum_to_total',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'groups where the region rows differ from the total row by more than 200'
FROM (
  SELECT fiscal_year, country_basis
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_country', allow_moved_paths := true)
  GROUP BY fiscal_year, country_basis
  HAVING ABS(SUM(CASE WHEN geo_level = 'region' THEN lpr_count END)
             - SUM(CASE WHEN geo_level = 'total' THEN lpr_count END)) > 200
);

-- ============================================================================
-- dhs_lpr_by_state (OHSS lawful permanent residents; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T2_row_count',
  CASE WHEN COUNT(*) >= 550 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 550, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR state_name IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR state_name IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, state_name) rows'
FROM (
  SELECT fiscal_year, state_name
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true)
  GROUP BY fiscal_year, state_name HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_by_state', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2024 California=217420 (Table 4)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_by_state', allow_moved_paths := true)
WHERE fiscal_year = 2024 AND state_abbr = 'CA' AND lpr_count = 217420;

-- ============================================================================
-- dhs_lpr_quarterly_by_class (OHSS lawful permanent residents; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T2_row_count',
  CASE WHEN COUNT(*) >= 600 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 600, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR admission_type IS NULL OR class_code IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR admission_type IS NULL OR class_code IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, admission_type, class_code) rows'
FROM (
  SELECT fiscal_year, admission_type, class_code
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true)
  GROUP BY fiscal_year, admission_type, class_code HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2025 total=1320080, Q1=356750 (quarterly report Table 1B)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true)
WHERE fiscal_year = 2025 AND admission_type = 'total' AND class_code = 'total' AND lpr_count = 1320080 AND quarter_1_count = 356750;

-- cells are rounded to tens and some are withheld, so allow a small gap
INSERT INTO dq_results
SELECT 'crime', 'dhs_lpr_quarterly_by_class', 'T7_majors_sum_to_total',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'groups where the major rows differ from the total row by more than 200'
FROM (
  SELECT fiscal_year, admission_type
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_lpr_quarterly_by_class', allow_moved_paths := true)
  GROUP BY fiscal_year, admission_type
  HAVING ABS(SUM(CASE WHEN class_level = 'major' THEN lpr_count END)
             - SUM(CASE WHEN class_level = 'total' THEN lpr_count END)) > 200
);

-- ============================================================================
-- dhs_refugee_arrivals_by_nationality (OHSS Yearbook Refugees Table 14; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T2_row_count',
  CASE WHEN COUNT(*) >= 800 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 800, 'published series length'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true))
  WHERE null_percentage = 100.0
) t;

-- type is a single-value partition column by design
INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true))
  WHERE approx_unique <= 1
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR geo_level IS NULL OR geography IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR geo_level IS NULL OR geography IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, geo_level, geography) rows'
FROM (
  SELECT fiscal_year, geo_level, geography
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true)
  GROUP BY fiscal_year, geo_level, geography HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T7_expected_values',
  CASE WHEN COUNT(*) = 2 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2, 'FY2024 Somalia=4790 and FY2024 total=100060 (Table 14)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true)
WHERE fiscal_year = 2024
  AND ((geo_level = 'country' AND geography = 'Somalia' AND refugee_arrivals = 4790)
    OR (geo_level = 'total' AND geography = 'Total' AND refugee_arrivals = 100060));

-- cells are rounded to tens, so allow a small gap between the region rows and the total
INSERT INTO dq_results
SELECT 'crime', 'dhs_refugee_arrivals_by_nationality', 'T7_regions_sum_to_total',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, 'years where the region rows differ from the total row by more than 200'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/dhs_refugee_arrivals_by_nationality', allow_moved_paths := true)
  GROUP BY fiscal_year
  HAVING ABS(SUM(CASE WHEN geo_level = 'region' THEN refugee_arrivals END)
             - SUM(CASE WHEN geo_level = 'total' THEN refugee_arrivals END)) > 200
);

-- ============================================================================
-- T8 worker coverage summary
-- ============================================================================
SELECT '=== WORKER COVERAGE (T8) ===' AS section;
SELECT tbl, status, detail
FROM dq_results
WHERE test = 'T8_worker_coverage'
ORDER BY tbl;

-- ============================================================================
-- Final verdict
-- ============================================================================
SELECT
  schema,
  CASE
    WHEN SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) > 0 THEN 'FAIL'
    WHEN SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) > 0 THEN 'WARN'
    ELSE 'PASS'
  END AS verdict,
  SUM(CASE WHEN status = 'fail' THEN 1 ELSE 0 END) AS fails,
  SUM(CASE WHEN status = 'warn' THEN 1 ELSE 0 END) AS warns,
  SUM(CASE WHEN status = 'pass' THEN 1 ELSE 0 END) AS passes
FROM dq_results
GROUP BY schema;

-- ============================================================================
-- cbp_encounters (CBP Nationwide Encounters, AOR files; partitioned by type only, no year dimension)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T2_row_count',
  CASE WHEN COUNT(*) >= 90000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 90000, 'FY2020 to the latest month is about 93,000 detail rows (two source files, 92,911 at first load)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'a key column IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR month IS NULL OR component IS NULL OR land_border_region IS NULL
  OR area_of_responsibility IS NULL OR demographic IS NULL OR citizenship IS NULL
  OR title_of_authority IS NULL OR encounter_type IS NULL OR encounter_count IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, month, component, land_border_region, area_of_responsibility, demographic, citizenship, title_of_authority, encounter_type) rows'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true)
  GROUP BY fiscal_year, month, component, land_border_region, area_of_responsibility,
           demographic, citizenship, title_of_authority, encounter_type
  HAVING COUNT(*) > 1
);

-- T7: spot-check against CBP's published nationwide encounter totals (FY2021: 1,956,519;
-- FY2023: 3,201,144, the "3.2 million" figure in CBP's FY2023 summary)
INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T7_expected_values',
  CASE WHEN COUNT(*) = 2 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 2, 'FY2021 total=1956519 and FY2023 total=3201144'
FROM (
  SELECT fiscal_year, SUM(encounter_count) AS total
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true)
  WHERE fiscal_year IN (2021, 2023)
  GROUP BY fiscal_year
  HAVING (fiscal_year = 2021 AND SUM(encounter_count) = 1956519)
      OR (fiscal_year = 2023 AND SUM(encounter_count) = 3201144)
);

-- T7: every fiscal year FY2020 through the last complete one has all 12 months
INSERT INTO dq_results
SELECT 'crime', 'cbp_encounters', 'T7_months_complete',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'complete fiscal years FY2020-FY2025 missing one of the 12 months'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/cbp_encounters', allow_moved_paths := true)
  WHERE fiscal_year BETWEEN 2020 AND 2025
  GROUP BY fiscal_year HAVING COUNT(DISTINCT month) < 12
);

-- ============================================================================
-- atf_trace_international (ATF firearms trace data abroad, Mexico/Canada/Caribbean/Central America; partitioned by type/year)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T2_row_count',
  CASE WHEN COUNT(*) >= 200 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 200, '2020-2025 x 4 regions; at least 200 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year/country/section/group/category IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true)
WHERE year IS NULL OR recovery_country IS NULL OR section IS NULL OR category_group IS NULL OR category IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, recovery_country, section, category_group, category) rows'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true)
  GROUP BY year, recovery_country, section, category_group, category HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T7_mexico_us_sourced_2022',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'Mexico 2022 U.S.-sourced subtotal = 17849 of 27444 traces (ATF Mexico 2020-2025 table)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true)
WHERE year = 2022 AND recovery_country = 'Mexico' AND section = 'source_country' AND category_group = 'U.S. Sourced Firearms' AND category = 'Subtotal' AND traces = 17849;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_international', 'T7_mexico_total_2025',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'Mexico 2025 total traces = 32144 (ATF Mexico 2020-2025 table)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_international', allow_moved_paths := true)
WHERE year = 2025 AND recovery_country = 'Mexico' AND section = 'source_country' AND category = 'Total' AND traces = 32144;


-- ============================================================================
-- atf_trace_state (ATF firearms trace data by recovery jurisdiction; partitioned by type/year)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, '54 jurisdictions x years; at least 1000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is a single-value partition column by design
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'year/recovery_state/section/category IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true)
WHERE year IS NULL OR recovery_state IS NULL OR section IS NULL OR category IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (year, recovery_state, section, category) rows'
FROM (
  SELECT 1
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true)
  GROUP BY year, recovery_state, section, category HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T7_alabama_total_2025',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'Alabama 2025 firearms recovered and traced = 12516 (ATF Alabama 2025 page)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true)
WHERE year = 2025 AND recovery_state = 'Alabama' AND section = 'total' AND traces = 12516;

INSERT INTO dq_results
SELECT 'crime', 'atf_trace_state', 'T7_alabama_source_georgia_2025',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'Alabama 2025 source state Georgia = 446 traces (ATF Alabama 2025 page)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/atf_trace_state', allow_moved_paths := true)
WHERE year = 2025 AND recovery_state = 'Alabama' AND section = 'source_state' AND category = 'Georgia' AND traces = 446;

-- ============================================================================
-- nics_checks_by_state_month (FBI NICS firearm background checks, snapshot PDF)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null primary key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
WHERE year IS NULL OR month IS NULL OR state_abbr IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate primary key'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
  GROUP BY year, month, state_abbr HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T2_row_count',
  CASE WHEN COUNT(*) >= 18535 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 18535, 'Nov 1998 to Nov 2026 for 55 jurisdictions; the FBI adds a month each month'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T7_national_nov_2026',
  CASE WHEN SUM(checks) BETWEEN 0.9 * 2636639 AND 2636639 THEN 'pass' ELSE 'fail' END,
  SUM(checks), 2636639, 'November 2026: state rows are 90-100% of the national month file (2,636,639); the FBI state file is lower and does not say why'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
WHERE year = 2026 AND month = 11;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T7_national_dec_2025',
  CASE WHEN SUM(checks) BETWEEN 0.9 * 2299168 AND 2299168 THEN 'pass' ELSE 'fail' END,
  SUM(checks), 2299168, 'December 2025: state rows are 90-100% of the national month file (2,299,168); the FBI state file is lower and does not say why'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
WHERE year = 2025 AND month = 12;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T7_month_range',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'month outside 1-12 or negative checks'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
WHERE month NOT BETWEEN 1 AND 12 OR checks < 0;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_month', 'T7_all_jurisdictions',
  CASE WHEN COUNT(DISTINCT state_abbr) = 55 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT state_abbr), 55, '50 states, DC, GU, MP, PR, VI'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true);

-- ============================================================================
-- nics_checks_by_state_type (FBI NICS firearm background checks, snapshot PDF)
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'null primary key column'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true)
WHERE year IS NULL OR state_abbr IS NULL OR transaction_type IS NULL OR firearm_type IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate primary key'
FROM (
  SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true)
  GROUP BY year, state_abbr, transaction_type, firearm_type HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T2_row_count',
  CASE WHEN COUNT(*) >= 14520 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 14520, '2016-2026, 55 jurisdictions, 24 columns'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T7_alabama_2026_total',
  CASE WHEN SUM(checks) = 444644 THEN 'pass' ELSE 'fail' END,
  SUM(checks), 444644, 'Alabama 2026 rows add up to the 444,644 the PDF prints'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true)
WHERE year = 2026 AND state_abbr = 'AL';

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T7_matches_monthly_table',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'state-years whose type rows do not add up to the monthly table (2016-2025 full years)'
FROM (
  SELECT state_abbr, year, SUM(checks) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true)
  WHERE year BETWEEN 2016 AND 2025 GROUP BY state_abbr, year
) a
JOIN (
  SELECT state_abbr, year, SUM(checks) AS c
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_month', allow_moved_paths := true)
  WHERE year BETWEEN 2016 AND 2025 GROUP BY state_abbr, year
) b USING (state_abbr, year)
WHERE a.c <> b.c;

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T7_kinds',
  CASE WHEN COUNT(DISTINCT transaction_type) = 10 AND COUNT(DISTINCT firearm_type) = 5 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT transaction_type), 10, '10 transaction types, 5 firearm_type values (handgun, long_gun, other, multiple, none)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'nics_checks_by_state_type', 'T7_negative',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'negative checks'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nics_checks_by_state_type', allow_moved_paths := true)
WHERE checks < 0;

-- eoir_asylum_applications_by_year (EOIR Adjudication Statistics; partitioned by type only)

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true))
  WHERE null_percentage = 100
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is the single-value partition column; one edition shares one data_generated date
    AND column_name NOT IN ('type', 'data_generated')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true)
WHERE fiscal_year IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year) rows'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true)
  GROUP BY fiscal_year HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2019 total filed near 217,505 (EOIR restates each edition)'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true)
WHERE fiscal_year = 2019 AND total_filed BETWEEN 200000 AND 235000;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_applications_by_year', 'T7_total_is_sum',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'total_filed = affirmative + defensive'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_applications_by_year', allow_moved_paths := true)
WHERE total_filed <> affirmative_filed + defensive_filed;

-- eoir_asylum_decisions_by_year (EOIR Adjudication Statistics; partitioned by type only)

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T2_row_count',
  CASE WHEN COUNT(*) >= 10 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 10, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true))
  WHERE null_percentage = 100
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is the single-value partition column; one edition shares one data_generated date
    AND column_name NOT IN ('type', 'data_generated')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true)
WHERE fiscal_year IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year) rows'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true)
  GROUP BY fiscal_year HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2019 grants near 18,865 and denials near 45,294'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true)
WHERE fiscal_year = 2019 AND grants BETWEEN 18000 AND 20000 AND denials BETWEEN 43000 AND 48000;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_year', 'T7_total_is_sum',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'total_decisions = sum of outcomes'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_year', allow_moved_paths := true)
WHERE total_decisions <> grants + denials + abandonment + not_adjudicated + withdrawn + admin_closure;

-- eoir_asylum_decisions_by_nationality (EOIR Adjudication Statistics; partitioned by type only)

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T2_row_count',
  CASE WHEN COUNT(*) >= 1000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1000, NULL
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true))
  WHERE null_percentage = 100
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true))
  WHERE approx_unique <= 1
    -- type is the single-value partition column
    AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'fiscal_year IS NULL OR nationality IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true)
WHERE fiscal_year IS NULL OR nationality IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T6_pk_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (fiscal_year, nationality) rows'
FROM (
  SELECT fiscal_year, nationality
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true)
  GROUP BY fiscal_year, nationality HAVING COUNT(*) > 1
);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T7_expected_values',
  CASE WHEN COUNT(*) = 1 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'FY2023 China grants=3481 denials=765 other=2127 total=6373'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true)
WHERE fiscal_year = 2023 AND nationality = 'CHINA' AND grants = 3481 AND denials = 765 AND other_outcomes = 2127 AND total_decisions = 6373;

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T7_total_is_sum',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'published total matches the published parts where all are present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true)
WHERE total_decisions <> grants + denials + other_outcomes + COALESCE(admin_closure, 0);

INSERT INTO dq_results
SELECT 'crime', 'eoir_asylum_decisions_by_nationality', 'T7_completed_years',
  CASE WHEN COUNT(*) = 6 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 6, 'FY2018, 2019, 2021-2024 each with at least 150 nationalities'
FROM (
  SELECT fiscal_year
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/eoir_asylum_decisions_by_nationality', allow_moved_paths := true)
  WHERE fiscal_year IN (2018, 2019, 2021, 2022, 2023, 2024)
  GROUP BY fiscal_year HAVING COUNT(*) >= 150
);
-- ============================================================================
-- nypd_subway_complaints
-- ============================================================================

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T2_row_count',
  CASE WHEN COUNT(*) >= 15000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 15000, 'expected >= 15000 rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true);

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T4_all_null_cols',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T5_all_same_value',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'warn' END,
  COUNT(*), 0, STRING_AGG(column_name, ', ')
FROM (
  SELECT column_name FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true))
  -- premises_type is the subway premises value or NULL by the table's source filter
  WHERE approx_unique <= 1 AND column_name NOT IN ('type', 'premises_type')
) t;

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T6_pk_nulls',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'complaint_id IS NULL OR report_date IS NULL'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE complaint_id IS NULL OR report_date IS NULL;

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T6_dupes',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'duplicate (complaint_id, latitude, longitude) rows'
FROM (
  SELECT complaint_id, latitude, longitude FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
  GROUP BY complaint_id, latitude, longitude HAVING COUNT(*) > 1
) t;

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T7_year_matches_report_date',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows whose year partition differs from report_date'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE CAST(year AS INTEGER) <> EXTRACT(YEAR FROM report_date);

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T7_subway_scope',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'rows that are neither subway premises nor Transit Police with withheld premises'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE NOT (COALESCE(premises_type = 'TRANSIT - NYC SUBWAY', FALSE) OR (premises_type IS NULL AND COALESCE(jurisdiction_code = 1, FALSE)));

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T7_no_null_sentinel',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'literal (null) strings left in text columns'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE station_name = '(null)' OR offense_description = '(null)' OR premises_type = '(null)';

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T7_complete_year_volume',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, 'complete report years with fewer than 5000 records'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE CAST(year AS INTEGER) IN (SELECT CAST(year AS INTEGER) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true) WHERE CAST(year AS INTEGER) < EXTRACT(YEAR FROM CURRENT_DATE) GROUP BY 1 HAVING COUNT(*) < 5000);

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T7_robbery_and_assault_present',
  CASE WHEN COUNT(DISTINCT offense_key_code) = 3 THEN 'pass' ELSE 'fail' END,
  COUNT(DISTINCT offense_key_code), 3, 'robbery (105), felony assault (106) and misdemeanor assault (344) present'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true)
WHERE offense_key_code IN (105, 106, 344);

INSERT INTO dq_results
SELECT 'crime', 'nypd_subway_complaints', 'T8_year_range',
  CASE WHEN MIN(CAST(year AS INTEGER)) BETWEEN 2006 AND EXTRACT(YEAR FROM CURRENT_DATE) - 2 THEN 'pass' ELSE 'fail' END,
  MIN(CAST(year AS INTEGER)), 2006, 'min year within 2006..current-2'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/crime/nypd_subway_complaints', allow_moved_paths := true);

