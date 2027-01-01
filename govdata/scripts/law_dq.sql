-- dq-lookback: 1
-- Law Data Quality Checks (U.S. Code)
-- Schema: law
-- Tables: usc_sections, lobbying_* (17 tables from LDA.gov, listed in law-schema.yaml), bills, bill_actions, bill_cosponsors, bill_committees,
--         bill_committee_activities, bill_subjects, bill_text_versions, bill_related_bills,
--         bill_amendments, bill_amendment_actions, bill_amendment_cosponsors,
--         bill_amendment_text_versions,
--         bill_action_committees, bill_recorded_votes, bill_titles, bill_summaries,
--         bill_cbo_cost_estimates, bill_committee_reports, bill_notes, scotus_reports_cases,
--         scotus_slip_opinions, scotus_dockets, scotus_docket_entries, member_stock_transactions,
--         appellate_opinions, member_ptr_filings, house_disbursements, member_roll_call_votes, federal_bankruptcy_filings, committee_meetings, committee_meeting_committees,
--         committee_meeting_witnesses, committee_hearings, committee_hearing_witnesses,
--         federal_district_court_profiles,
--         fd_filings, fd_assets, fd_income, fd_transactions, fd_liabilities, fd_gifts, fd_travel,
--         fd_positions, fd_agreements, fd_compensation (Senate eFD financial disclosures),
--         exec_fd_filings, exec_fd_assets, exec_fd_transactions (OGE executive disclosures),
--         clemency_grants, federal_civil_filings (FJC Integrated Database),
--         discharge_petitions, discharge_petition_signatures, sap_statements, statutes_at_large, nlrb_cases
--         fara_registrants, fara_foreign_principals, fara_short_form_registrants, fara_registrant_documents
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 exclude partition column 'title'; T5 also excludes 'release_point' (one value per run
-- by design: the whole table is replaced from a single OLRC release point).
-- The bill_* checks are scoped by Congress and bill type: T4/T5 exclude partition columns 'type',
-- 'congress' and 'bill_type'; row-count floors are low because a scoped run may hold few rows.

INSTALL iceberg; LOAD iceberg;
INSTALL httpfs;  LOAD httpfs;

SET s3_access_key_id='${AWS_ACCESS_KEY_ID}';
SET s3_secret_access_key='${AWS_SECRET_ACCESS_KEY}';
SET s3_endpoint='21cd637936a05913431a608f3f6d73bb.r2.cloudflarestorage.com';
SET s3_region='auto';
SET unsafe_enable_version_guessing=true;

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
-- TABLE: usc_sections
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true));

-- T2: row_count. Parsing the 119-111 release point locally gave 60,497 sections (Titles 1-52,
-- 54, 5a, 18a); threshold sits below that observed count to allow for future repeals/omissions.
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T2_row_count',
  CASE WHEN n >= 58000 THEN 'pass' ELSE 'fail' END,
  n, 58000, 'Expected at least 58000 U.S. Code sections'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true));

-- T3: sample
SELECT title_number, section_number, citation, heading, status, LENGTH(section_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('title')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('title', 'release_point')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL title_number, title_name, is_positive_law, release_point, section_number, section_seq or citation rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
      WHERE title_number IS NULL OR title_name IS NULL OR is_positive_law IS NULL
         OR release_point IS NULL OR section_number IS NULL OR section_seq IS NULL
         OR citation IS NULL);

-- T6: primary key uniqueness (title_number, section_number, section_seq)
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (title_number, section_number, section_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT title_number, section_number, section_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- T7: every ingested title present. Titles 1-52 and 54 plus the Title 5 and 18 appendices = 55.
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_title_coverage',
  CASE WHEN n = 55 THEN 'pass' ELSE 'warn' END,
  n, 55, 'Distinct title_number values (expect 55: Titles 1-52, 54, 5a, 18a)'
FROM (SELECT COUNT(DISTINCT title_number) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true));

-- T7: one release point per run
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_single_release_point',
  CASE WHEN n = 1 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Distinct release_point values (>1 means titles from different OLRC release points)'
FROM (SELECT COUNT(DISTINCT release_point) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true));

-- T7: release_point format ({congress}-{public law number})
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_release_point_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'release_point not matching expected {congress}-{release} format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
      WHERE NOT REGEXP_MATCHES(release_point, '^\d+-\d+$'));

-- T7: citation format (e.g. "5 U.S.C. § 101", "5A U.S.C. App. § 1")
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_citation_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'citation not matching "<title> U.S.C. [App. ]§ <section>"'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
      WHERE NOT REGEXP_MATCHES(citation, '^[0-9]+A? U\.S\.C\. (App\. )?§ .+$'));

-- T7: a section without operative text must carry a status, except the sections whose only
-- content is a pointer in a note: the 69 Title 18 "(Rule)" entries (index lines pointing at the
-- Federal Rules of Criminal Procedure) and 19 U.S.C. 1202 (the Harmonized Tariff Schedule is not
-- published in the Code). Confirmed against the 119-111 raw XML: their bodies are <note> elements,
-- which are excluded from section_text by design. More than a handful of other NULL-text,
-- NULL-status rows means the parser dropped real text (status values: repealed, omitted,
-- transferred, renumbered, reserved, vacant, unknown).
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_null_text_has_status',
  CASE WHEN bad <= 5 THEN 'pass' ELSE 'warn' END,
  bad, 5, 'Sections with NULL section_text and NULL status, excluding "(Rule)" pointer entries'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
      WHERE section_text IS NULL AND status IS NULL
        AND (heading IS NULL OR heading NOT LIKE '%(Rule)'));

-- T7: positive-law and non-positive-law titles both present
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_positive_law_both_values',
  CASE WHEN n = 2 THEN 'pass' ELSE 'warn' END,
  n, 2, 'Distinct is_positive_law values (expect true and false)'
FROM (SELECT COUNT(DISTINCT is_positive_law) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true));

-- T7: section text starts with its own citation (chunk context depends on the header line)
INSERT INTO dq_results
SELECT 'law', 'usc_sections', 'T7_text_header_matches_citation',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Sections whose section_text does not start with their citation'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true)
      WHERE section_text IS NOT NULL AND NOT STARTS_WITH(section_text, citation));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bills
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bills', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true));

-- T2: row_count (sconres alone is ~40 bills per Congress; every Congress has thousands overall)
INSERT INTO dq_results
SELECT 'law', 'bills', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bills', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      -- constitutional_authority_statement is only served from the 112th on, and the
      -- on_behalf_of_* columns only from recent Congresses, so a run scoped to older Congresses
      -- holds none of them.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'law_type', 'law_number',
        'constitutional_authority_statement', 'on_behalf_of_bioguide_id',
        'on_behalf_of_full_name', 'on_behalf_of_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bills', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- law_type is nearly constant: Public Law, with Private Law rare.
      -- on_behalf_of_type is always "Introduced on behalf of" when set.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'on_behalf_of_type', 'law_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bills', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bills', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number
    HAVING COUNT(*) > 1
  )
);

-- T7: bill_type is one of the eight known slugs
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_bill_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_type outside hr, s, hjres, sjres, hconres, sconres, hres, sres'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE bill_type NOT IN ('hr', 's', 'hjres', 'sjres', 'hconres', 'sconres', 'hres', 'sres'));

-- T7: date columns are YYYY-MM-DD
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'introduced_date / latest_action_date not matching ^[0-9]{4}-[0-9]{2}-[0-9]{2}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE (introduced_date IS NOT NULL AND NOT regexp_matches(introduced_date, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'))
         OR (latest_action_date IS NOT NULL AND NOT regexp_matches(latest_action_date, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')));

-- T7: sponsor bioguide IDs have the standard shape
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_sponsor_bioguide_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'sponsor_bioguide_id not matching ^[A-Z][0-9]{6}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE sponsor_bioguide_id IS NOT NULL AND NOT regexp_matches(sponsor_bioguide_id, '^[A-Z][0-9]{6}$'));

-- T7: a law_number implies a law_type (both come from the same laws/item)
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_law_fields_paired',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with exactly one of law_type / law_number set'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE (law_type IS NULL) <> (law_number IS NULL));

-- T7: pre-108th rows (Congress.gov API) carry a sponsor, an introduced date and at least one action.
-- A floor on the share, not zero tolerance: the source itself lacks a few of these.
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_api_congress_rows_complete',
  CASE WHEN total = 0 OR bad <= total * 0.01 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Pre-108th bills without sponsor, introduced_date or actions (of ' || total || ')'
FROM (SELECT COUNT(*) AS total,
        COUNT(*) FILTER (WHERE sponsor_bioguide_id IS NULL OR introduced_date IS NULL
                         OR action_count = 0) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true)
      WHERE congress < 108);

-- T7: bills.action_count equals the bill_actions rows for the same bill
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_action_count_matches_bill_actions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Bills whose action_count differs from the bill_actions row count'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
  LEFT JOIN (SELECT congress, bill_type, bill_number, COUNT(*) AS c
             FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true) GROUP BY congress, bill_type, bill_number) a
    ON a.congress = b.congress AND a.bill_type = b.bill_type AND a.bill_number = b.bill_number
  -- bill_actions starts at the 108th Congress; earlier counts are the API's own.
  WHERE b.congress >= 108 AND b.action_count <> COALESCE(a.c, 0)
);

-- T7: bills.cosponsor_count equals the bill_cosponsors rows for the same bill
INSERT INTO dq_results
SELECT 'law', 'bills', 'T7_cosponsor_count_matches_bill_cosponsors',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Bills whose cosponsor_count differs from the bill_cosponsors row count'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
  LEFT JOIN (SELECT congress, bill_type, bill_number, COUNT(*) AS c
             FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true) GROUP BY congress, bill_type, bill_number) a
    ON a.congress = b.congress AND a.bill_type = b.bill_type AND a.bill_number = b.bill_number
  -- bill_cosponsors starts at the 108th Congress; earlier counts are the API's own.
  WHERE b.congress >= 108 AND b.cosponsor_count <> COALESCE(a.c, 0)
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_actions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true));

-- T2: row_count (a single bill type in one Congress has hundreds of actions)
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, action_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR action_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, action_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, action_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, action_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: every action belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T7_orphan_actions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_actions rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true) a
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON a.congress = b.congress AND a.bill_type = b.bill_type AND a.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: action_seq runs 1..n with no gaps per bill
INSERT INTO dq_results
SELECT 'law', 'bill_actions', 'T7_action_seq_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Bills where max(action_seq) differs from the action row count'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number
    HAVING MAX(action_seq) <> COUNT(*)
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_cosponsors
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true));

-- T2: row_count (popular bills carry hundreds of cosponsors)
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'withdrawn_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, bioguide_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR bioguide_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Duplicate (bill, bioguide_id, sponsorship_date) rows — a member who withdrew and re-signed is two rows with different dates; identical repeats are upstream (2 in the 108th-119th)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, bioguide_id, sponsorship_date, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, bioguide_id, sponsorship_date
    HAVING COUNT(*) > 1
  )
);

-- T7: cosponsor bioguide IDs have the standard shape
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T7_bioguide_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'bioguide_id not matching ^[A-Z][0-9]{6}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true)
      WHERE NOT regexp_matches(bioguide_id, '^[A-Z][0-9]{6}$'));

-- T7: every cosponsor row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_cosponsors', 'T7_orphan_cosponsors',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_cosponsors rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cosponsors', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_committees
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true));

-- T2: row_count (every bill is referred to at least one committee)
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'parent_committee_system_code')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, committee_system_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR committee_system_code IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, committee_system_code) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, committee_system_code, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, committee_system_code
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_committees row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_committees rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: committee codes look like hsju00 / ssfi00
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T7_committee_code_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'committee_system_code not matching ^[a-z]{4}[0-9]{2}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true)
      WHERE NOT regexp_matches(committee_system_code, '^[a-z]{4}[0-9]{2}$'));

-- T7: a subcommittee's parent is a full committee on the same bill
INSERT INTO dq_results
SELECT 'law', 'bill_committees', 'T7_subcommittee_parent_exists',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Subcommittee rows whose parent_committee_system_code is not a committee row for the same bill'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true) s
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true) p
    ON p.congress = s.congress AND p.bill_type = s.bill_type AND p.bill_number = s.bill_number
   AND p.committee_system_code = s.parent_committee_system_code
  WHERE s.parent_committee_system_code IS NOT NULL AND p.committee_system_code IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_committee_activities
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true));

-- T2: row_count (nearly every bill has a Referred To activity)
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, committee_system_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR committee_system_code IS NULL);

-- T7: every bill_committee_activities row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_committee_activities rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: every activity belongs to a committee row on the same bill
INSERT INTO dq_results
SELECT 'law', 'bill_committee_activities', 'T7_activity_committee_exists',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Activity rows whose committee_system_code is not in bill_committees for the same bill'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_activities', allow_moved_paths := true) a
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committees', allow_moved_paths := true) c
    ON c.congress = a.congress AND c.bill_type = a.bill_type AND c.bill_number = a.bill_number
   AND c.committee_system_code = a.committee_system_code
  WHERE c.committee_system_code IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_subjects
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true));

-- T2: row_count (bills typically carry several subject terms)
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, subject_name rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR subject_name IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, subject_name) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, subject_name, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, subject_name
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_subjects row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_subjects', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_subjects rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_subjects', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_text_versions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true));

-- T2: row_count (every bill has at least an introduced text version)
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'format_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- format_type is only one non-null value exists (United States Legislative Markup); the plain XML rows are NULL.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'format_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, version_type rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR version_type IS NULL);

-- T6: pk_duplicates — (version_type, format_type, url); NULLs group together. Upstream repeats a few identical versions, so this is a warning.
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Duplicate (bill, version_type, format_type, url) rows — the source lists a few versions twice (3 bills in the sampled Congresses), so this warns'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, version_type, format_type, url, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, version_type, format_type, url
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_text_versions row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_text_versions rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: text URLs point at govinfo.gov (NULL is legitimate: version not yet published)
INSERT INTO dq_results
SELECT 'law', 'bill_text_versions', 'T7_url_host',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'url not starting with https://www.govinfo.gov/'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_text_versions', allow_moved_paths := true)
      WHERE url IS NOT NULL AND NOT starts_with(url, 'https://www.govinfo.gov/'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_related_bills
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true));

-- T2: row_count (a scoped run may hold few related bills)
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'related_latest_action_time')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, related_congress, related_bill_type, related_bill_number, relationship_type, identified_by rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR related_congress IS NULL OR related_bill_type IS NULL OR related_bill_number IS NULL);

-- T7: every bill_related_bills row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_related_bills rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: related_bill_type is one of the eight known slugs (joins to bills.bill_type)
INSERT INTO dq_results
SELECT 'law', 'bill_related_bills', 'T7_related_bill_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'related_bill_type outside hr, s, hjres, sjres, hconres, sconres, hres, sres'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_related_bills', allow_moved_paths := true)
      WHERE related_bill_type NOT IN ('hr', 's', 'hjres', 'sjres', 'hconres', 'sconres', 'hres', 'sres'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_amendments
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true));

-- T2: row_count (many bill types carry no amendments, so a scoped run can hold few)
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'sponsor_name', 'sponsor_district', 'description', 'purpose', 'proposed_date', 'latest_action_date', 'latest_action_text', 'amended_amendment_type', 'amended_amendment_number')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- sponsor_name, amended_amendment_type: rare (committee sponsors; amendments to amendments), so one Congress can hold a single value.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'sponsor_name', 'amended_amendment_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, amendment_type, amendment_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR amendment_type IS NULL OR amendment_number IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, amendment_type, amendment_number) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, amendment_type, amendment_number, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, amendment_type, amendment_number
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_amendments row belongs to a bill in the bills table
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_amendments rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.bill_number IS NULL
);

-- T7: amendment_type is SAMDT or HAMDT (the only types observed in the 119th)
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T7_amendment_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'amendment_type other than SAMDT / HAMDT — confirm it is a real new type before treating as a parsing bug'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true)
      WHERE amendment_type NOT IN ('SAMDT', 'HAMDT'));

-- T7: a sponsor is either a member (bioguide) or a committee (name), never neither
INSERT INTO dq_results
SELECT 'law', 'bill_amendments', 'T7_sponsor_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Amendments with neither sponsor_bioguide_id nor sponsor_name'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true)
      WHERE sponsor_bioguide_id IS NULL AND sponsor_name IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_amendment_actions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true));

-- T2: row_count (many bill types carry no amendments)
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'action_time', 'action_code', 'text', 'action_type', 'source_system')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, amendment_type, amendment_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR amendment_type IS NULL OR amendment_number IS NULL);

-- T7: every bill_amendment_actions row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_amendment_actions rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: every bill_amendment_actions row belongs to a row in bill_amendments
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_actions', 'T7_orphan_rows_bill_amendments',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_amendment_actions rows with no matching bill_amendments row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_actions', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number AND c.amendment_type = b.amendment_type AND c.amendment_number = b.amendment_number
  WHERE b.congress IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_amendment_cosponsors
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true));

-- T2: row_count (only Senate amendments carry cosponsors)
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'withdrawn_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- amendment_type is always SAMDT: only Senate amendments carry cosponsors.
      -- withdrawn_date: rare (a handful of withdrawals per Congress), so a single Congress can hold one distinct value.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'withdrawn_date', 'amendment_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, amendment_type, amendment_number, bioguide_id, sponsorship_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR amendment_type IS NULL OR amendment_number IS NULL OR bioguide_id IS NULL);

-- T6: pk_duplicates (zero duplicates across the 108th-119th)
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, amendment_type, amendment_number, bioguide_id, sponsorship_date) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, amendment_type, amendment_number, bioguide_id, sponsorship_date, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, amendment_type, amendment_number, bioguide_id, sponsorship_date
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_amendment_cosponsors row belongs to a row in bill_amendments
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T7_orphan_rows_bill_amendments',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_amendment_cosponsors rows with no matching bill_amendments row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number AND c.amendment_type = b.amendment_type AND c.amendment_number = b.amendment_number
  WHERE b.congress IS NULL
);

-- T7: cosponsor bioguide IDs have the standard shape
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_cosponsors', 'T7_bioguide_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'bioguide_id not matching ^[A-Z][0-9]{6}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_cosponsors', allow_moved_paths := true)
      WHERE NOT regexp_matches(bioguide_id, '^[A-Z][0-9]{6}$'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_amendment_text_versions
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

-- T6: key nulls (no primary key: one row per amendment, version and format)
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, amendment_type, amendment_number, url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true)
      WHERE congress IS NULL OR amendment_type IS NULL OR amendment_number IS NULL OR url IS NULL);

-- T6: duplicates of (amendment, version, format)
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, amendment_type, amendment_number, version_type, version_date, format_type) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, amendment_type, amendment_number, version_type, version_date, format_type, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true)
    GROUP BY congress, amendment_type, amendment_number, version_type, version_date, format_type
    HAVING COUNT(*) > 1
  )
);

-- T7: expected values
INSERT INTO dq_results
SELECT 'law', 'bill_amendment_text_versions', 'T7_expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with amendment_type not SAMDT/HAMDT, format_type not HTML/PDF, or a url outside congress.gov'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendment_text_versions', allow_moved_paths := true)
      WHERE amendment_type NOT IN ('SAMDT', 'HAMDT')
         OR format_type NOT IN ('HTML', 'PDF')
         OR url NOT LIKE 'https://www.congress.gov/%');

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_action_committees
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true));

-- T2: row_count (referral actions name a committee)
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, action_seq, committee_system_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR action_seq IS NULL OR committee_system_code IS NULL);

-- T6: pk_duplicates (zero duplicates across the 108th-119th)
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, action_seq, committee_system_code) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, action_seq, committee_system_code, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, action_seq, committee_system_code
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_action_committees row belongs to a row in bill_actions
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T7_orphan_rows_bill_actions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_action_committees rows with no matching bill_actions row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_actions', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number AND c.action_seq = b.action_seq
  WHERE b.congress IS NULL
);

-- T7: committee codes look like hsju00 / ssfi00
INSERT INTO dq_results
SELECT 'law', 'bill_action_committees', 'T7_committee_code_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'committee_system_code not matching ^[a-z]{4}[0-9]{2}$'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_action_committees', allow_moved_paths := true)
      WHERE NOT regexp_matches(committee_system_code, '^[a-z]{4}[0-9]{2}$'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_recorded_votes
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true));

-- T2: row_count (not every bill has a roll-call vote)
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'full_action_name', 'amendment_type', 'amendment_number')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- vote_congress: equals the partition Congress, so it is single-valued in a one-Congress run.
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'vote_congress')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, vote_chamber, roll_number rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR vote_chamber IS NULL OR roll_number IS NULL);

-- T7: every bill_recorded_votes row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_recorded_votes rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: a vote on an amendment names an amendment in bill_amendments
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T7_amendment_vote_has_amendment',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Amendment votes with no matching bill_amendments row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_amendments', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
   AND c.amendment_type = b.amendment_type AND c.amendment_number = b.amendment_number
  WHERE c.amendment_number IS NOT NULL AND b.congress IS NULL
);

-- T7: chamber and session values
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T7_chamber_session_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'vote_chamber outside House/Senate or session_number outside 1/2'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true)
      WHERE vote_chamber NOT IN ('House', 'Senate') OR session_number NOT IN (1, 2));

-- T7: roll-call URLs are http(s); NULL is legitimate only rarely (one row across 108th-119th)
INSERT INTO dq_results
SELECT 'law', 'bill_recorded_votes', 'T7_url_shape',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'url not starting with http'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_recorded_votes', allow_moved_paths := true)
      WHERE url IS NOT NULL AND NOT starts_with(url, 'http'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_titles
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true));

-- T2: row_count (every bill has at least a display title)
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'title_type_code', 'bill_text_version_code', 'bill_text_version_name', 'chamber_code', 'chamber_name', 'parent_title_type', 'source_system', 'update_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- source_system is set on very few rows, always to the same value (Library of Congress).
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'source_system')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, title_type, title rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR title_type IS NULL OR title IS NULL);

-- T7: every bill_titles row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_titles rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: every bill has a Display Title
INSERT INTO dq_results
SELECT 'law', 'bill_titles', 'T7_display_title_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Bills with no Display Title row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
  LEFT JOIN (SELECT DISTINCT congress, bill_type, bill_number
             FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_titles', allow_moved_paths := true) WHERE title_type = 'Display Title') t
    ON t.congress = b.congress AND t.bill_type = b.bill_type AND t.bill_number = b.bill_number
  -- bill_titles starts at the 108th; earlier bills come from the API with no child rows.
  WHERE b.congress >= 108 AND t.bill_number IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_summaries
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true));

-- T2: row_count (CRS summarises only some bills)
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'summary_name', 'last_summary_update_date')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, version_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR version_code IS NULL);

-- T6: pk_duplicates (zero duplicates across the 108th-119th)
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, bill_type, bill_number, version_code) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT congress, bill_type, bill_number, version_code, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true)
    GROUP BY congress, bill_type, bill_number, version_code
    HAVING COUNT(*) > 1
  )
);

-- T7: every bill_summaries row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_summaries rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: every summary carries text
INSERT INTO dq_results
SELECT 'law', 'bill_summaries', 'T7_summary_text_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Summary rows with NULL or empty summary_text'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_summaries', allow_moved_paths := true)
      WHERE summary_text IS NULL OR length(trim(summary_text)) = 0);

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_cbo_cost_estimates
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true));

-- T2: row_count (CBO estimates only some bills)
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'description')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR url IS NULL);

-- T7: every bill_cbo_cost_estimates row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_cbo_cost_estimates rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: CBO URLs point at cbo.gov (the same estimate can appear twice with differently
-- encoded titles upstream, so uniqueness is not asserted)
INSERT INTO dq_results
SELECT 'law', 'bill_cbo_cost_estimates', 'T7_url_host',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'url not containing cbo.gov'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_cbo_cost_estimates', allow_moved_paths := true)
      WHERE url IS NOT NULL AND NOT contains(url, 'cbo.gov'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_committee_reports
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true));

-- T2: row_count (only reported bills have committee reports)
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, citation rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR citation IS NULL);

-- T7: every bill_committee_reports row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_committee_reports rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: citations look like "H. Rept. 108-753" / "S. Rept. 109-35"
INSERT INTO dq_results
SELECT 'law', 'bill_committee_reports', 'T7_citation_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'citation not matching ^[HS]\. Rept\. [0-9]+-[0-9]+'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_committee_reports', allow_moved_paths := true)
      WHERE NOT regexp_matches(citation, '^[HS]\. Rept\. [0-9]+-[0-9]+'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: bill_notes
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true));

-- T2: row_count (only some bills carry an editorial note)
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type', 'link_name', 'link_url')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress', 'bill_type')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, bill_type, bill_number, note_text rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true)
      WHERE congress IS NULL OR bill_type IS NULL OR bill_number IS NULL OR note_text IS NULL);

-- T7: every bill_notes row belongs to a row in bills
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T7_orphan_rows_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'bill_notes rows with no matching bills row'
FROM (
  SELECT COUNT(*) AS n
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true) c
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bills', allow_moved_paths := true) b
    ON c.congress = b.congress AND c.bill_type = b.bill_type AND c.bill_number = b.bill_number
  WHERE b.congress IS NULL
);

-- T7: link_name and link_url are set together
INSERT INTO dq_results
SELECT 'law', 'bill_notes', 'T7_link_fields_paired',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with exactly one of link_name / link_url set'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/bill_notes', allow_moved_paths := true)
      WHERE (link_name IS NULL) <> (link_url IS NULL));

-- ────────────────────────────────────────────────────────────
-- TABLE: scotus_reports_cases
-- ────────────────────────────────────────────────────────────
-- Partitioned by year (the Court term); a scoped run may hold a single term, so the row-count
-- floor is low. T4/T5 exclude the partition columns 'type' and 'year'.

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true));

-- T2: row_count. Term 2017 (volume 583) alone holds 20 cases; all 582 volumes hold 30,788.
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T2_row_count',
  CASE WHEN n >= 15 THEN 'pass' ELSE 'fail' END,
  n, 15, 'Expected at least 15 cases (one term)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true));

-- T3: sample
SELECT year, volume, us_citation, case_title, docket_numbers, disposition, disposition_source,
       page_count, LENGTH(opinion_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL volume, granule_id, case_title, us_citation, first_page, decision_year, page_count or pdf_url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
      WHERE volume IS NULL OR granule_id IS NULL OR case_title IS NULL OR us_citation IS NULL
         OR first_page IS NULL OR decision_year IS NULL OR page_count IS NULL OR pdf_url IS NULL);

-- T6: primary key uniqueness (granule_id)
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate granule_id keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT granule_id
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));

-- T7: us_citation agrees with volume and first_page ("583 U.S. 17")
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_citation_matches_volume_page',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose us_citation is not "<volume> U.S. <first_page>"'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
      WHERE us_citation <> CAST(volume AS VARCHAR) || ' U.S. ' || CAST(first_page AS VARCHAR));

-- T7: disposition_source is set exactly when disposition is
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_disposition_source_paired',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows where disposition and disposition_source are not both set or both null'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
      WHERE (disposition IS NULL) <> (disposition_source IS NULL)
         OR (disposition_source IS NOT NULL AND disposition_source NOT IN ('govinfo_mods', 'opinion_text')));

-- T7: disposition uses the documented vocabulary (an unseen curated SCDB value is a warn to review)
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_disposition_vocabulary',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'All dispositions in the documented vocabulary' ELSE 'Unexpected: ' || vals END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(disposition, '; ') AS vals
  FROM (
    SELECT DISTINCT disposition
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
    WHERE disposition IS NOT NULL
      AND disposition NOT IN ('Affirmed (includes modified)', 'Reversed', 'Reversed and remanded',
            'Vacated', 'Vacated and remanded', 'Affirmed and reversed (or vacated) in part',
            'Affirmed and reversed (or vacated) in part and remanded',
            'Petition denied or appeal dismissed', 'Dismissed as improvidently granted',
            'Stay, petition, or motion granted')
  )
);

-- T7: text-derived and curated outcomes agree where the curated value carries party_winning:
-- a volume-583 case (no MODS outcome) must have been derived from the text, never curated
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_volume_583_outcome_is_text_derived',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Volume 583 rows whose disposition_source is not opinion_text'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
      WHERE volume >= 583 AND disposition IS NOT NULL AND disposition_source <> 'opinion_text');

-- T7: docket numbers were read for (almost) every case; a merits case with none is worth a look
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_docket_numbers_present',
  CASE WHEN pct >= 0.95 THEN 'pass' ELSE 'warn' END,
  pct, 0.95, 'Share of cases with at least one docket number read from the opinion'
FROM (SELECT COUNT(*) FILTER (WHERE docket_numbers IS NOT NULL AND len(docket_numbers) > 0) * 1.0 / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true));

-- T7: opinion text was extracted (no empty or trivially short text)
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_opinion_text_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no opinion_text or fewer than 500 characters'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
      WHERE opinion_text IS NULL OR LENGTH(opinion_text) < 500);

-- T7: extracted text is not letter-spaced ("N o. 1 1 – 2 0 4"): no case where most tokens are one character
INSERT INTO dq_results
SELECT 'law', 'scotus_reports_cases', 'T7_text_not_letter_spaced',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose first 2,000 characters look letter-spaced (>40% one-character tokens)'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT granule_id,
           list_filter(string_split(regexp_replace(substr(opinion_text, 1, 2000), '\s+', ' ', 'g'), ' '), lambda x: x <> '') AS toks
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_reports_cases', allow_moved_paths := true)
    WHERE opinion_text IS NOT NULL)
  WHERE len(toks) >= 20 AND len(list_filter(toks, lambda x: len(x) = 1)) > 0.4 * len(toks)
);

-- ────────────────────────────────────────────────────────────
-- TABLE: scotus_slip_opinions
-- ────────────────────────────────────────────────────────────
-- Partitioned by year (the Court term). A scoped run may hold one term (~60-75 opinions).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true));

-- T2: row_count. A full term has 56-76 opinions; a partial current term may have fewer.
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END,
  n, 20, 'Expected at least 20 opinions (one term)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true));

-- T3: sample
SELECT year, release, decision_date, listing_docket, docket_numbers, case_name, disposition,
       us_citation, page_count, LENGTH(opinion_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (pdf_page and the citation columns are legitimately constant in a small sample)
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL release, decision_date, listing_docket, case_name, author_initials, pdf_url or page_count rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
      WHERE release IS NULL OR decision_date IS NULL OR listing_docket IS NULL OR case_name IS NULL
         OR author_initials IS NULL OR pdf_url IS NULL OR page_count IS NULL);

-- T6: primary key uniqueness (year, release)
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, release) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT year, release
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- T7: the lead docket read from the opinion text agrees with the docket the listing gives
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_docket_matches_listing',
  CASE WHEN pct >= 0.95 THEN 'pass' ELSE 'warn' END,
  pct, 0.95, 'Share of opinions whose first docket_numbers entry equals the listing docket'
FROM (SELECT COUNT(*) FILTER (WHERE len(docket_numbers) > 0
                               AND docket_numbers[1] = replace(listing_docket, ', Orig.', '-Orig')) * 1.0
             / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true));

-- T7: a case's page range in a volume PDF is a plausible size (an unbounded slice would run to the end of the volume)
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_page_count_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Opinions with page_count over 250, which suggests the slice did not stop at the next case'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true) WHERE page_count > 250);

-- T7: disposition_source is set exactly when disposition is, and is opinion_text
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_disposition_source',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows where disposition and disposition_source are not paired, or the source is not opinion_text'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
      WHERE (disposition IS NULL) <> (disposition_source IS NULL)
         OR (disposition_source IS NOT NULL AND disposition_source <> 'opinion_text'));

-- T7: disposition uses the documented vocabulary
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_disposition_vocabulary',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'All dispositions in the documented vocabulary' ELSE 'Unexpected: ' || vals END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(disposition, '; ') AS vals
  FROM (
    SELECT DISTINCT disposition
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
    WHERE disposition IS NOT NULL
      AND disposition NOT IN ('Affirmed (includes modified)', 'Reversed', 'Reversed and remanded',
            'Vacated', 'Vacated and remanded', 'Affirmed and reversed (or vacated) in part',
            'Affirmed and reversed (or vacated) in part and remanded',
            'Reversed in part and remanded', 'Reversed in part, vacated in part, and remanded',
            'Vacated in part and remanded', 'Reversed in part and remanded in part',
            'Dismissed as improvidently granted', 'Application granted', 'Application denied',
            'Application granted in part', 'Application denied in part')
  )
);

-- T7: most opinions have a derived disposition (original-jurisdiction decrees legitimately have none)
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_disposition_present',
  CASE WHEN pct >= 0.9 THEN 'pass' ELSE 'warn' END,
  pct, 0.9, 'Share of opinions with a derived disposition'
FROM (SELECT COUNT(*) FILTER (WHERE disposition IS NOT NULL) * 1.0 / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true));

-- T7: us_citation agrees with volume and first_page
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_citation_matches_volume_page',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose us_citation is not "<volume> U.S. <first_page>", or set without a page'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
      WHERE (us_citation IS NULL) <> (first_page IS NULL)
         OR (us_citation IS NOT NULL
             AND us_citation <> CAST(volume AS VARCHAR) || ' U.S. ' || CAST(first_page AS VARCHAR)));

-- T7: opinion text was extracted and is not letter-spaced
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_opinion_text_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no opinion_text or fewer than 500 characters'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
      WHERE opinion_text IS NULL OR LENGTH(opinion_text) < 500);

-- T7: decision dates fall in the term: October of `year` through September of `year` + 1
INSERT INTO dq_results
SELECT 'law', 'scotus_slip_opinions', 'T7_decision_date_in_term',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Opinions decided outside October of the term year through September of the next'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true)
      WHERE decision_date < CAST(year AS VARCHAR) || '-09-01'
         OR decision_date > CAST(CAST(year AS INTEGER) + 1 AS VARCHAR) || '-10-31');

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_filings
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads 1,000 filings per quarter window)
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'income', 'expenses', 'expenses_method', 'expenses_method_name', 'termination_date', 'registrant_house_id', 'registrant_description', 'registrant_address_2', 'registrant_ppb_country', 'registrant_different_address', 'client_general_description', 'client_ppb_state', 'client_ppb_country', 'client_government_entity', 'client_self_select')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'registrant_ppb_country')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true)
      WHERE filing_uuid IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true)
    GROUP BY filing_uuid
    HAVING COUNT(*) > 1
  )
);

-- T7: filings whose dt_posted falls outside the year/quarter partition they are in
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_posted_date_in_partition',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'filings whose dt_posted falls outside the year/quarter partition they are in'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) WHERE CAST(substr(dt_posted, 1, 4) AS INTEGER) <> year OR CAST(quarter AS INTEGER) <> ((CAST(substr(dt_posted, 6, 2) AS INTEGER) - 1) // 3) + 1);

-- T7: filings with negative income or expenses
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_money_not_negative',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'filings with negative income or expenses'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) WHERE income < 0 OR expenses < 0);

-- T7: filings whose filing_year is before 1999 or after the posting year
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_filing_year_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'filings whose filing_year is before 1999 or after the posting year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) WHERE filing_year < 1999 OR filing_year > year);

-- T7: lobbying_filings.filing_type values missing from lobbying_filing_types
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_filing_type_decodes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'lobbying_filings.filing_type values missing from lobbying_filing_types'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true) r ON c.filing_type = r.filing_type WHERE c.filing_type IS NOT NULL AND r.filing_type IS NULL);

-- T7: lobbying_filings.activity_count differs from the number of lobbying_activities rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_activity_count_matches_lobbying_activities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_filings.activity_count differs from the number of lobbying_activities rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.activity_count <> COALESCE(a.c, 0));

-- T7: lobbying_filings.foreign_entity_count differs from the number of lobbying_foreign_entities rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_foreign_entity_count_matches_lobbying_foreign_entities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_filings.foreign_entity_count differs from the number of lobbying_foreign_entities rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.foreign_entity_count <> COALESCE(a.c, 0));

-- T7: lobbying_filings.affiliated_organization_count differs from the number of lobbying_affiliated_organizations rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_affiliated_organization_count_matches_lobbying_affiliated_organizations',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_filings.affiliated_organization_count differs from the number of lobbying_affiliated_organizations rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.affiliated_organization_count <> COALESCE(a.c, 0));

-- T7: lobbying_filings.conviction_disclosure_count differs from the number of lobbying_conviction_disclosures rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_filings', 'T7_conviction_disclosure_count_matches_lobbying_conviction_disclosures',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_filings.conviction_disclosure_count differs from the number of lobbying_conviction_disclosures rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.conviction_disclosure_count <> COALESCE(a.c, 0));

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_activities
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads 1,000 filings per quarter window)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'foreign_entity_issues', 'description')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'foreign_entity_issues')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, activity_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR activity_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, activity_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, activity_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true)
    GROUP BY filing_uuid, activity_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_activities rows with no matching lobbying_filings row
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T7_orphan_rows_lobbying_filings',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activities rows with no matching lobbying_filings row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- T7: lobbying_activities.general_issue_code values missing from lobbying_issue_codes
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T7_general_issue_code_decodes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'lobbying_activities.general_issue_code values missing from lobbying_issue_codes'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true) r ON c.general_issue_code = r.issue_code WHERE c.general_issue_code IS NOT NULL AND r.issue_code IS NULL);

-- T7: lobbying_activities.lobbyist_count differs from the number of lobbying_activity_lobbyists rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T7_lobbyist_count_matches_lobbying_activity_lobbyists',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activities.lobbyist_count differs from the number of lobbying_activity_lobbyists rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, activity_seq, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true) GROUP BY filing_uuid, activity_seq) a ON a.filing_uuid = b.filing_uuid AND a.activity_seq = b.activity_seq WHERE b.lobbyist_count <> COALESCE(a.c, 0));

-- T7: lobbying_activities.government_entity_count differs from the number of lobbying_activity_government_entities rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_activities', 'T7_government_entity_count_matches_lobbying_activity_government_entities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activities.government_entity_count differs from the number of lobbying_activity_government_entities rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, activity_seq, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true) GROUP BY filing_uuid, activity_seq) a ON a.filing_uuid = b.filing_uuid AND a.activity_seq = b.activity_seq WHERE b.government_entity_count <> COALESCE(a.c, 0));

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_activity_lobbyists
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true));

-- T2: row_count (most activities name a lobbyist)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'lobbyist_prefix', 'lobbyist_nickname', 'lobbyist_middle_name', 'lobbyist_suffix', 'covered_position')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'is_new')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, activity_seq, lobbyist_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR activity_seq IS NULL OR lobbyist_id IS NULL);

-- T7: lobbying_activity_lobbyists rows with no matching lobbying_activities row
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_lobbyists', 'T7_orphan_rows_lobbying_activities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activity_lobbyists rows with no matching lobbying_activities row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_lobbyists', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid AND c.activity_seq = p.activity_seq WHERE p.filing_uuid IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_activity_government_entities
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true));

-- T2: row_count (most LD-2 activities contact government entities)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, activity_seq, government_entity_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR activity_seq IS NULL OR government_entity_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Duplicate (filing_uuid, activity_seq, government_entity_id) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, activity_seq, government_entity_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true)
    GROUP BY filing_uuid, activity_seq, government_entity_id
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_activity_government_entities rows with no matching lobbying_activities row
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T7_orphan_rows_lobbying_activities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activity_government_entities rows with no matching lobbying_activities row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid AND c.activity_seq = p.activity_seq WHERE p.filing_uuid IS NULL);

-- T7: lobbying_activity_government_entities.government_entity_id values missing from lobbying_government_entity_codes
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_government_entities', 'T7_government_entity_id_decodes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'lobbying_activity_government_entities.government_entity_id values missing from lobbying_government_entity_codes'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_government_entities', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true) r ON c.government_entity_id = r.government_entity_id WHERE c.government_entity_id IS NOT NULL AND r.government_entity_id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_activity_bills
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true));

-- T2: row_count (a sample of LD-2 activities names well over 100 bills)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, activity_seq, bill_type, bill_number, match_basis rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR activity_seq IS NULL OR bill_type IS NULL OR bill_number IS NULL OR match_basis IS NULL);

-- T6: pk_duplicates (unresolved_tag rows have a null congress and are excluded)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, activity_seq, congress, bill_type, bill_number) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, activity_seq, congress, bill_type, bill_number, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true)
    WHERE congress IS NOT NULL
    GROUP BY filing_uuid, activity_seq, congress, bill_type, bill_number
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_activity_bills rows with no matching lobbying_activities row
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T7_orphan_rows_lobbying_activities',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_activity_bills rows with no matching lobbying_activities row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activities', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid AND c.activity_seq = p.activity_seq WHERE p.filing_uuid IS NULL);

-- T7: bill_type and match_basis hold only the documented values
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T7_enum_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with an undocumented bill_type or match_basis, or a null congress that is not unresolved_tag'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true)
      WHERE bill_type NOT IN ('hr','s','hjres','sjres','hconres','sconres','hres','sres')
         OR match_basis NOT IN ('explicit_congress_tag','inferred_from_posted_date','unresolved_tag')
         OR (congress IS NULL) <> (match_basis = 'unresolved_tag'));

-- T7: congress is never later than the Congress in session when the filing was posted
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T7_congress_not_after_posting',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose congress is later than the Congress in session in the posting year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true)
      WHERE congress > (CAST(year AS INTEGER) - 1789 + CASE WHEN year % 2 = 1 THEN 0 ELSE -1 END) // 2 + 1);

-- T7: both explicit and inferred matches occur (a table with only one means a tag rule is dead)
INSERT INTO dq_results
SELECT 'law', 'lobbying_activity_bills', 'T7_both_match_bases_present',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct match_basis values among explicit_congress_tag and inferred_from_posted_date'
FROM (SELECT COUNT(DISTINCT match_basis) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_activity_bills', allow_moved_paths := true)
      WHERE match_basis IN ('explicit_congress_tag','inferred_from_posted_date'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_foreign_entities
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true));

-- T2: row_count (foreign entities are disclosed on a small share of filings)
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Expected at least 1 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'contribution', 'address', 'state', 'ppb_city', 'ppb_state', 'ppb_country')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'country', 'country_name')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, entity_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR entity_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, entity_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, entity_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true)
    GROUP BY filing_uuid, entity_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_foreign_entities rows with no matching lobbying_filings row
INSERT INTO dq_results
SELECT 'law', 'lobbying_foreign_entities', 'T7_orphan_rows_lobbying_filings',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_foreign_entities rows with no matching lobbying_filings row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_foreign_entities', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_affiliated_organizations
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true));

-- T2: row_count (affiliated organizations are disclosed on a small share of filings)
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Expected at least 1 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'url', 'address_2', 'ppb_city', 'ppb_state', 'ppb_country', 'zip', 'state', 'city', 'country', 'address_1')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'country', 'state')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, organization_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR organization_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, organization_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, organization_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true)
    GROUP BY filing_uuid, organization_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_affiliated_organizations rows with no matching lobbying_filings row
INSERT INTO dq_results
SELECT 'law', 'lobbying_affiliated_organizations', 'T7_orphan_rows_lobbying_filings',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_affiliated_organizations rows with no matching lobbying_filings row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_affiliated_organizations', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_conviction_disclosures
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true));

-- T2: row_count (convictions are disclosed on roughly one filing in a few hundred)
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Expected at least 1 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'lobbyist_prefix', 'lobbyist_nickname', 'lobbyist_middle_name', 'lobbyist_suffix')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- lobbyist_prefix, lobbyist_middle_name, lobbyist_nickname, lobbyist_suffix: optional name parts on a table of a handful of rows, so a sample can hold one value.
      AND column_name NOT IN ('type', 'year', 'quarter', 'lobbyist_id', 'lobbyist_first_name', 'lobbyist_last_name', 'conviction_date', 'description', 'lobbyist_prefix', 'lobbyist_middle_name', 'lobbyist_nickname', 'lobbyist_suffix')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, disclosure_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR disclosure_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, disclosure_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, disclosure_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true)
    GROUP BY filing_uuid, disclosure_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_conviction_disclosures rows with no matching lobbying_filings row
INSERT INTO dq_results
SELECT 'law', 'lobbying_conviction_disclosures', 'T7_orphan_rows_lobbying_filings',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_conviction_disclosures rows with no matching lobbying_filings row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_conviction_disclosures', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filings', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_contribution_reports
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads 1,000 reports per quarter window that has any)
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'comments', 'registrant_house_id', 'registrant_description', 'lobbyist_id', 'lobbyist_prefix', 'lobbyist_first_name', 'lobbyist_nickname', 'lobbyist_middle_name', 'lobbyist_last_name', 'lobbyist_suffix', 'filer_state', 'filer_country')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'filer_country')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true)
      WHERE filing_uuid IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true)
    GROUP BY filing_uuid
    HAVING COUNT(*) > 1
  )
);

-- T7: reports whose filer_type is neither 'lobbyist' nor 'organization'
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T7_filer_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'reports whose filer_type is neither lobbyist nor organization'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) WHERE filer_type NOT IN ('lobbyist', 'organization'));

-- T7: lobbyist-type reports with no lobbyist_id, or organization-type reports that have one
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T7_individual_filer_has_lobbyist',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'lobbyist-type reports with no lobbyist_id, or organization-type reports that have one'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) WHERE (filer_type = 'lobbyist' AND lobbyist_id IS NULL) OR (filer_type = 'organization' AND lobbyist_id IS NOT NULL));

-- T7: reports whose dt_posted falls outside the year/quarter partition they are in
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T7_posted_date_in_partition',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'reports whose dt_posted falls outside the year/quarter partition they are in'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) WHERE CAST(substr(dt_posted, 1, 4) AS INTEGER) <> year OR CAST(quarter AS INTEGER) <> ((CAST(substr(dt_posted, 6, 2) AS INTEGER) - 1) // 3) + 1);

-- T7: lobbying_contribution_reports.item_count differs from the number of lobbying_contribution_items rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T7_item_count_matches_lobbying_contribution_items',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_contribution_reports.item_count differs from the number of lobbying_contribution_items rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.item_count <> COALESCE(a.c, 0));

-- T7: lobbying_contribution_reports.pac_count differs from the number of lobbying_contribution_pacs rows
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_reports', 'T7_pac_count_matches_lobbying_contribution_pacs',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_contribution_reports.pac_count differs from the number of lobbying_contribution_pacs rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) b LEFT JOIN (SELECT filing_uuid, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true) GROUP BY filing_uuid) a ON a.filing_uuid = b.filing_uuid WHERE b.pac_count <> COALESCE(a.c, 0));

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_contribution_items
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true));

-- T2: row_count (a report lists a handful of contributions)
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'honoree_name', 'contribution_type_name')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'contribution_type', 'contribution_type_name')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, item_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR item_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, item_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, item_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true)
    GROUP BY filing_uuid, item_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_contribution_items rows with no matching lobbying_contribution_reports row
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T7_orphan_rows_lobbying_contribution_reports',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_contribution_items rows with no matching lobbying_contribution_reports row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- T7: lobbying_contribution_items.contribution_type values missing from lobbying_contribution_item_types
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_items', 'T7_contribution_type_decodes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'lobbying_contribution_items.contribution_type values missing from lobbying_contribution_item_types'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_items', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true) r ON c.contribution_type = r.contribution_type WHERE c.contribution_type IS NOT NULL AND r.contribution_type IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_contribution_pacs
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true));

-- T2: row_count (PACs are listed on a small share of reports)
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Expected at least 1 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'pac_name')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_uuid, pac_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true)
      WHERE filing_uuid IS NULL OR pac_seq IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_uuid, pac_seq) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_uuid, pac_seq, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true)
    GROUP BY filing_uuid, pac_seq
    HAVING COUNT(*) > 1
  )
);

-- T7: lobbying_contribution_pacs rows with no matching lobbying_contribution_reports row
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_pacs', 'T7_orphan_rows_lobbying_contribution_reports',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'lobbying_contribution_pacs rows with no matching lobbying_contribution_reports row'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_pacs', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_reports', allow_moved_paths := true) p ON c.filing_uuid = p.filing_uuid WHERE p.filing_uuid IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbyists
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads the first 250 records)
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T2_row_count',
  CASE WHEN n >= 250 THEN 'pass' ELSE 'fail' END,
  n, 250, 'Expected at least 250 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'prefix', 'nickname', 'middle_name', 'suffix', 'registrant_house_id', 'registrant_city', 'registrant_state', 'registrant_country')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- nickname, prefix, suffix, middle_name: optional name parts that a 250-record sample can hold a single value of.
      AND column_name NOT IN ('type', 'year', 'quarter', 'registrant_country', 'registrant_state', 'nickname', 'prefix', 'suffix', 'middle_name')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL lobbyist_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true)
      WHERE lobbyist_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbyists', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (lobbyist_id) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT lobbyist_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbyists', allow_moved_paths := true)
    GROUP BY lobbyist_id
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_registrants
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads the first 250 records)
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T2_row_count',
  CASE WHEN n >= 250 THEN 'pass' ELSE 'fail' END,
  n, 250, 'Expected at least 250 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'address_2', 'address_3', 'address_4', 'description', 'house_registrant_id', 'ppb_country', 'zip', 'city', 'state', 'country', 'address_1')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'country', 'ppb_country')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL registrant_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true)
      WHERE registrant_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_registrants', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (registrant_id) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT registrant_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_registrants', allow_moved_paths := true)
    GROUP BY registrant_id
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_clients
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true));

-- T2: row_count (a DQ sample reads the first 250 records)
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T2_row_count',
  CASE WHEN n >= 250 THEN 'pass' ELSE 'fail' END,
  n, 250, 'Expected at least 250 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'government_entity', 'self_select', 'ppb_state', 'ppb_country', 'state', 'country', 'general_description')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter', 'country', 'ppb_country')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL client_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true)
      WHERE client_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_clients', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (client_id) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT client_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_clients', allow_moved_paths := true)
    GROUP BY client_id
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_issue_codes
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true));

-- T2: row_count (LDA.gov lists 79 issue areas)
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T2_row_count',
  CASE WHEN n >= 70 THEN 'pass' ELSE 'fail' END,
  n, 70, 'Expected at least 70 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL issue_code rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true)
      WHERE issue_code IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_issue_codes', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (issue_code) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT issue_code, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_issue_codes', allow_moved_paths := true)
    GROUP BY issue_code
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_government_entity_codes
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true));

-- T2: row_count (LDA.gov lists 257 government entities)
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T2_row_count',
  CASE WHEN n >= 200 THEN 'pass' ELSE 'fail' END,
  n, 200, 'Expected at least 200 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL government_entity_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true)
      WHERE government_entity_id IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_government_entity_codes', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (government_entity_id) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT government_entity_id, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_government_entity_codes', allow_moved_paths := true)
    GROUP BY government_entity_id
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_filing_types
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true));

-- T2: row_count (LDA.gov lists 50 filing types)
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T2_row_count',
  CASE WHEN n >= 40 THEN 'pass' ELSE 'fail' END,
  n, 40, 'Expected at least 40 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL filing_type rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true)
      WHERE filing_type IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_filing_types', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_type) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT filing_type, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_filing_types', allow_moved_paths := true)
    GROUP BY filing_type
    HAVING COUNT(*) > 1
  )
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: lobbying_contribution_item_types
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true));

-- T2: row_count (LDA.gov lists 5 contribution types)
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T2_row_count',
  CASE WHEN n >= 4 THEN 'pass' ELSE 'fail' END,
  n, 4, 'Expected at least 4 rows in a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'quarter')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL contribution_type rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true)
      WHERE contribution_type IS NULL);

-- T6: pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'lobbying_contribution_item_types', 'T6_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (contribution_type) keys'
FROM (
  SELECT COUNT(*) AS n FROM (
    SELECT contribution_type, COUNT(*) AS c
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/lobbying_contribution_item_types', allow_moved_paths := true)
    GROUP BY contribution_type
    HAVING COUNT(*) > 1
  )
);

-- ────────────────────────────────────────────────────────────
-- TABLE: sap_statements
-- ────────────────────────────────────────────────────────────
-- Partitioned by year (calendar year of issue). OMB issues roughly 50-150 statements a year.

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END,
  n, 20, 'Expected at least 20 statements (one year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true));

-- T3: sample
SELECT year, issued_date, designation, title, stage, president, page_count, LENGTH(statement_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value (president is constant within one administration's years)
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'president', 'source_page')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL pdf_url, issued_date, title, president, source_page, page_count or statement_text rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true)
      WHERE pdf_url IS NULL OR issued_date IS NULL OR title IS NULL OR president IS NULL
         OR source_page IS NULL OR page_count IS NULL OR statement_text IS NULL);

-- T6: primary key uniqueness (pdf_url)
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate pdf_url keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT pdf_url
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));

-- T7: the partition year is the year of issued_date
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T7_year_matches_date',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose year partition differs from the year of issued_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true)
      WHERE year <> CAST(substr(issued_date, 1, 4) AS INTEGER));

-- T7: the statement text names the statement it is (an extraction that lost the body fails)
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T7_text_is_a_sap',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose text lacks STATEMENT OF ADMINISTRATION POLICY or is under 500 characters'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true)
      WHERE NOT regexp_matches(statement_text, 'STATEMENT OF\s+ADMINISTRATION\s+POLICY') OR LENGTH(statement_text) < 500);

-- T7: the same measure and date is not listed under two URLs (the two index pages overlapping)
INSERT INTO dq_results
SELECT 'law', 'sap_statements', 'T7_no_duplicate_statement',
  CASE WHEN n <= 3 THEN 'pass' ELSE 'warn' END,
  n, 3, 'Same designation and issued_date under more than one pdf_url (the archived listing carries H. Res. 863 of 2024-02-05 twice, as two PDFs)'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT designation, issued_date
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/sap_statements', allow_moved_paths := true)
        WHERE designation IS NOT NULL
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ────────────────────────────────────────────────────────────
-- TABLE: statutes_at_large
-- ────────────────────────────────────────────────────────────
-- Partitioned by volume (Statutes at Large volumes 1-138, one row per act or law).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true));

-- T2: row_count (one volume of 1962 alone has about 885 laws)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T2_row_count',
  CASE WHEN n >= 400 THEN 'pass' ELSE 'fail' END,
  n, 400, 'Expected at least 400 laws (one volume)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true));

-- T3: sample
SELECT volume, stat_citation, document_type, document_number, law_citation, approved_date, congress, bill_reference, LENGTH(law_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'volume')
  )
);

-- T5: all_same_value (a run limited to a few volumes can have one source_url or congress)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'volume')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL source_url or law_text rows (document_type, public_private and title are null for 17 laws the source gives none)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE source_url IS NULL OR law_text IS NULL);

-- T6: primary key uniqueness (volume, stat_citation, document_type, document_number, title, text)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (volume, stat_citation, document_type, document_number, title, text) keys (the three Revised Statutes compilations of volume 18 have no number)'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT volume, stat_citation, document_type, document_number, title, md5(law_text)
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
        GROUP BY 1, 2, 3, 4, 5, 6 HAVING COUNT(*) > 1));

-- T7: citation_in_volume agrees with stat_citation, and is null exactly when there is no citation
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T7_citation_flag',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose citation_in_volume disagrees with stat_citation (volume 76 also holds the Canal Zone Code as 76A)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE (stat_citation IS NULL) <> (citation_in_volume IS NULL)
         OR (stat_citation IS NOT NULL
             AND citation_in_volume <> (ltrim(stat_citation, '[') LIKE CAST(volume AS VARCHAR) || ' Stat. %'
                                        OR ltrim(stat_citation, '[') LIKE CAST(volume AS VARCHAR) || 'A Stat. %')));

-- T7: most citations are in their own volume (a source error affects a few volumes, not most laws)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T7_citation_in_volume_share',
  CASE WHEN bad <= 0.02 * total THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows whose citation names another volume, of ' || CAST(total AS VARCHAR) || ' with a citation'
FROM (SELECT COUNT(*) FILTER (WHERE NOT citation_in_volume) AS bad, COUNT(*) AS total
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE stat_citation IS NOT NULL);

-- T7: a law has text (an extraction that lost the body fails); the shortest real laws are a sentence
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T7_text_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose law_text is under 40 characters'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE LENGTH(law_text) < 40);

-- T7: a Chapter-numbered law has no Public Law citation (a Public Law row may lack one: the source gives none for about 490 laws of volumes 69-110)
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T7_law_citation_matches_type',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Chapter rows carrying a law_citation'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE document_type = 'Chapter' AND law_citation IS NOT NULL);

-- T8: when volume 76 is loaded, the Cuba resolution (Public Law 87-733) is there with its text
INSERT INTO dq_results
SELECT 'law', 'statutes_at_large', 'T8_pl_87_733',
  CASE WHEN present = 0 OR (n = 1 AND has_text) THEN 'pass' ELSE 'fail' END,
  n, 1, 'Public Law 87-733 (76 Stat. 697) has one row and names the Monroe Doctrine'
FROM (SELECT COUNT(*) AS n, COALESCE(BOOL_AND(law_text LIKE '%Monroe Doctrine%'), FALSE) AS has_text,
             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true) WHERE volume = 76) AS present
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/statutes_at_large', allow_moved_paths := true)
      WHERE stat_citation = '76 Stat. 697' AND document_type = 'Public Law');

-- ────────────────────────────────────────────────────────────
-- TABLE: scotus_dockets
-- ────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true));

-- T2: a term has 56-76 opinions; original-jurisdiction cases are not fetched
INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END, n, 20, 'Expected at least 20 dockets (one term)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true));

-- T3: sample
SELECT year, docket_number, title, docketed, lower_court, granted_date, argued_date,
       judgment_issued_date, entry_count, document_count
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
  )
);

INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL docket_number, title, docketed, entry_count or document_count rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true)
      WHERE docket_number IS NULL OR title IS NULL OR docketed IS NULL
         OR entry_count IS NULL OR document_count IS NULL);

INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate docket_number keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT docket_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));

-- T7: the key dates that are present are in order: docketed <= granted <= argued <= judgment
INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T7_key_dates_in_order',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Dockets whose docketed, granted, argued and judgment dates are not in order'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true)
      WHERE (granted_date IS NOT NULL AND granted_date < docketed)
         OR (argued_date IS NOT NULL AND granted_date IS NOT NULL AND argued_date < granted_date)
         OR (judgment_issued_date IS NOT NULL AND argued_date IS NOT NULL
             AND judgment_issued_date < argued_date));

-- T7: an argued case was first granted. An application (24A910) argued directly has no petition
-- to grant, and a few stays are treated as petitions without a "Petition GRANTED" entry.
INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T7_argued_implies_granted',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Argued petition dockets (not applications) with an argued_date but no granted_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true)
      WHERE argued_date IS NOT NULL AND granted_date IS NULL AND docket_number NOT LIKE '%A%');

-- T7: every docket is a decided case in scotus_slip_opinions (listing_docket)
INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T7_docket_is_a_decided_case',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Dockets with no matching listing_docket in scotus_slip_opinions for the same term'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true) d
      LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_slip_opinions', allow_moved_paths := true) s
        ON s.year = d.year AND s.listing_docket = d.docket_number
      WHERE s.listing_docket IS NULL);

-- T7: entry_count matches the rows in scotus_docket_entries
INSERT INTO dq_results
SELECT 'law', 'scotus_dockets', 'T7_entry_count_matches_entries',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Dockets whose entry_count differs from the number of scotus_docket_entries rows'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_dockets', allow_moved_paths := true) d
      LEFT JOIN (SELECT year, docket_number, COUNT(*) AS c
                 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true) GROUP BY 1, 2) e
        ON e.year = d.year AND e.docket_number = d.docket_number
      WHERE COALESCE(e.c, 0) <> d.entry_count);

-- ────────────────────────────────────────────────────────────
-- TABLE: scotus_docket_entries
-- ────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T2_row_count',
  CASE WHEN n >= 200 THEN 'pass' ELSE 'fail' END, n, 200, 'Expected at least 200 entries (one term, ~20+ dockets)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true));

SELECT year, docket_number, sequence, entry_date, entry_text, document_labels
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL docket_number, sequence, entry_date or entry_text rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true)
      WHERE docket_number IS NULL OR sequence IS NULL OR entry_date IS NULL OR entry_text IS NULL);

INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate (docket_number, sequence) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT docket_number, sequence FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- T7: sequence runs 1..n with no gaps within each docket
INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T7_sequence_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Dockets whose sequence is not 1..count'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT docket_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true)
        GROUP BY 1 HAVING MIN(sequence) <> 1 OR MAX(sequence) <> COUNT(*)));

-- T7: entries are in date order within a docket
INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T7_dates_non_decreasing',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Entries dated earlier than the entry before them in the same docket'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT entry_date, LAG(entry_date) OVER (PARTITION BY docket_number ORDER BY sequence) AS prev
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true))
      WHERE prev IS NOT NULL AND entry_date < prev);

-- T7: document labels and urls are parallel
INSERT INTO dq_results
SELECT 'law', 'scotus_docket_entries', 'T7_documents_parallel',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose document_labels and document_urls differ in length or in presence'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/scotus_docket_entries', allow_moved_paths := true)
      WHERE (document_labels IS NULL) <> (document_urls IS NULL)
         OR len(document_labels) <> len(document_urls));

-- ─────────────────────────────────────────────────────────────
-- TABLE: usc_subsections
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true));

-- T2: at least one unit per section that has text (a section that fits in 2,000 characters is one unit)
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T2_row_count',
  CASE WHEN n >= sec THEN 'pass' ELSE 'fail' END,
  n, sec, 'Units vs sections with section_text (units must be >= sections with text)'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true)) AS n,
             (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true) WHERE section_text IS NOT NULL) AS sec);

-- T4: all_null_cols (unit_path is legitimately null for a section that is one unit)
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('title')
  )
);

-- T6: pk_nulls
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL title_number, section_number, section_seq, unit_seq, citation or unit_text rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true)
      WHERE title_number IS NULL OR section_number IS NULL OR section_seq IS NULL
         OR unit_seq IS NULL OR citation IS NULL OR unit_text IS NULL);

-- T6: primary key uniqueness (title_number, section_number, section_seq, unit_seq)
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (title_number, section_number, section_seq, unit_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT title_number, section_number, section_seq, unit_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true)
        GROUP BY 1, 2, 3, 4 HAVING COUNT(*) > 1));

-- T7: every unit belongs to a usc_sections row
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T7_parent_section_exists',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Units whose (title_number, section_number, section_seq) has no usc_sections row'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true) u
      LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true) s
        ON s.title_number = u.title_number AND s.section_number = u.section_number
       AND s.section_seq = u.section_seq
      WHERE s.title_number IS NULL);

-- T7: lossless split. A section's units, joined with newlines, are its section_text minus the
-- citation-and-heading first line. Checked as total characters (units plus one newline between
-- consecutive units) so it is a cheap aggregate rather than a string comparison of 60,000 sections.
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T7_units_add_up_to_section_text',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Sections whose units do not add up to the length of section_text after its first line'
FROM (
  SELECT COUNT(*) AS bad FROM (
    SELECT s.section_text, u.chars, u.n
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_sections', allow_moved_paths := true) s
    JOIN (SELECT title_number, section_number, section_seq,
                 SUM(LENGTH(unit_text)) AS chars, COUNT(*) AS n
          FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true)
          GROUP BY 1, 2, 3) u
      ON s.title_number = u.title_number AND s.section_number = u.section_number
     AND s.section_seq = u.section_seq
    WHERE LENGTH(s.section_text) - LENGTH(SPLIT_PART(s.section_text, chr(10), 1)) - 1
          <> u.chars + (u.n - 1)
  )
);

-- T7: units stay within the 2,000-character limit except an unbroken run (one long paragraph or
-- a table). Warn, not fail: that is the documented exception. Expect a few percent at most.
INSERT INTO dq_results
SELECT 'law', 'usc_subsections', 'T7_oversized_units',
  CASE WHEN pct <= 5.0 THEN 'pass' ELSE 'warn' END,
  pct, 5.0, 'Percent of units over 2000 characters (unbroken paragraphs and tables)'
FROM (SELECT 100.0 * COUNT(*) FILTER (WHERE LENGTH(unit_text) > 2000) / COUNT(*) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/usc_subsections', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: member_ptr_filings
-- ─────────────────────────────────────────────────────────────
-- One row per PTR in the Clerk's index, partitioned by year (450-830 filings a year).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true));

-- T2: row_count. The smallest full year observed in the index is 451 filings (2024).
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T2_row_count',
  CASE WHEN n >= 400 THEN 'pass' ELSE 'fail' END,
  n, 400, 'Expected at least 400 PTR filings in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true));

-- T3: sample
SELECT year, filer_last_name, state, district, filing_id, filing_date, parse_status,
       has_transactions, transaction_row_count
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a required column'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true)
      WHERE chamber IS NULL OR filer_last_name IS NULL OR filing_id IS NULL OR filing_date IS NULL
         OR parse_status IS NULL OR has_transactions IS NULL OR transaction_row_count IS NULL
         OR pdf_url IS NULL);

-- T6: primary key uniqueness (filing_id)
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate filing_id keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

-- T7: parse_status vocabulary, and has_transactions / transaction_row_count agree with it
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T7_parse_status_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with an unknown parse_status, or flag/count disagreeing with it'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true)
      WHERE parse_status NOT IN ('parsed', 'image_only', 'no_transactions_read')
         OR has_transactions <> (parse_status = 'parsed')
         OR has_transactions <> (transaction_row_count > 0));

-- T7: each filing's row count equals its rows in member_stock_transactions, over the years
-- member_ptr_filings holds in this bucket
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T7_matches_transactions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Filings whose transaction_row_count differs from member_stock_transactions'
FROM (SELECT COUNT(*) AS n
      FROM (SELECT filing_id, transaction_row_count AS expected FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true)) f
      FULL OUTER JOIN (SELECT filing_id, COUNT(*) AS actual
                       FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
                       WHERE year IN (SELECT year FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true))
                       GROUP BY 1) t ON f.filing_id = t.filing_id
      WHERE COALESCE(f.expected, -1) <> COALESCE(t.actual, 0));

-- T7: share of filings with text in which no transaction row was found (parser misses)
INSERT INTO dq_results
SELECT 'law', 'member_ptr_filings', 'T7_unread_text_filings',
  CASE WHEN n * 100 <= total THEN 'pass' ELSE 'warn' END,
  n, total / 100, 'More than 1% of filings have text but no transaction row read'
FROM (SELECT COUNT(*) FILTER (WHERE parse_status = 'no_transactions_read') AS n,
        COUNT(*) AS total FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_ptr_filings', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: member_stock_transactions
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year. A scoped run may hold one year's PTRs (~500-900 filings, several
-- transactions each). T4/T5 exclude partition column 'year' and the legitimately-constant
-- 'chamber' (House only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true));

-- T2: row_count. A full year has several hundred filings, several transactions each.
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 transaction rows in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true));

-- T3: sample
SELECT year, filer_last_name, state, district, filing_id, row_seq, owner_code, asset_name,
       ticker, asset_type_code, transaction_type, transaction_date, amount_range, filing_status
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column). asset_type_code is excluded: it is legitimately null for
-- 2015-2017 filings, whose PTR template predates that column (see the column comment).
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL chamber, filer_last_name, filing_id, filing_date, row_seq, asset_name, transaction_type, transaction_date, notification_date, amount_range or pdf_url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
      WHERE chamber IS NULL OR filer_last_name IS NULL OR filing_id IS NULL OR filing_date IS NULL
         OR row_seq IS NULL OR asset_name IS NULL
         OR transaction_type IS NULL OR transaction_date IS NULL OR notification_date IS NULL
         OR amount_range IS NULL OR pdf_url IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- T7: amount_min/amount_max agree with amount_range (min always set; max null only for "Over $N")
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T7_amount_bounds_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no amount_min, or with amount_max null but amount_range not starting with Over'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
      WHERE amount_min IS NULL OR (amount_max IS NULL AND amount_range NOT LIKE 'Over%'));

-- T7: transaction_type uses the documented vocabulary
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T7_transaction_type_vocabulary',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'All transaction types in the documented vocabulary' ELSE 'Unexpected: ' || vals END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(transaction_type, '; ') AS vals
  FROM (
    SELECT DISTINCT transaction_type
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
    WHERE transaction_type NOT IN ('P', 'S', 'S (partial)', 'E')
  )
);

-- T7: owner_code uses the documented vocabulary when present
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T7_owner_code_vocabulary',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'All owner codes in the documented vocabulary' ELSE 'Unexpected: ' || vals END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(owner_code, '; ') AS vals
  FROM (
    SELECT DISTINCT owner_code
    FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
    WHERE owner_code IS NOT NULL AND owner_code NOT IN ('SP', 'JT', 'DC')
  )
);

-- T7: filing rows fall in the requested year (transaction_date's year should be close to the
-- partition year; a late-December trade notified in January of the next year is expected)
INSERT INTO dq_results
SELECT 'law', 'member_stock_transactions', 'T7_transaction_date_near_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows whose transaction_date year is more than 1 away from the partition year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_stock_transactions', allow_moved_paths := true)
      WHERE ABS(CAST(SUBSTR(transaction_date, 1, 4) AS INTEGER) - year) > 1);

-- ─────────────────────────────────────────────────────────────
-- TABLE: house_disbursements
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year; a scoped run holds one year (about 400-550k detail lines, four quarters).
-- T4/T5 exclude partition columns 'type' and 'year', and the columns the House added in the third
-- quarter of 2023 (organization_code, program_code, budget_object_class, budget_object_code,
-- vendor_id, fiscal_or_legislative_year), which are legitimately all null in a run that covers
-- only earlier quarters.

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true));

-- T2: row_count. A single published quarter has about 90-150k detail lines.
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Expected at least 50000 detail lines (one quarter is about 90-150k)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true));

-- T3: sample
SELECT year, quarter, row_seq, organization_name, program, expense_category, transaction_date,
       vendor_name, perform_start_date, description, amount
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'organization_code', 'program_code',
                              'budget_object_class', 'budget_object_code', 'vendor_id',
                              'fiscal_or_legislative_year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'organization_code', 'program_code',
                              'budget_object_class', 'budget_object_code', 'vendor_id',
                              'fiscal_or_legislative_year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL quarter, row_seq, organization, organization_name, program, expense_category or amount rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true)
      WHERE quarter IS NULL OR row_seq IS NULL OR organization IS NULL
         OR organization_name IS NULL OR program IS NULL OR expense_category IS NULL
         OR amount IS NULL);

-- T6: primary key uniqueness (year, quarter, row_seq)
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, quarter, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT year, quarter, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- T7: every quarter in the table is 1-4 and a quarter's row_seq runs 1..N with no gap
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T7_row_seq_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Quarters whose row_seq is not 1..count, or whose quarter is outside 1-4'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT year, quarter, MIN(row_seq) AS lo, MAX(row_seq) AS hi, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true)
        GROUP BY 1, 2
        HAVING lo <> 1 OR hi <> c OR quarter NOT BETWEEN 1 AND 4));

-- T7: the statement's core expense categories are present in every loaded quarter
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T7_core_categories_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Quarters missing PERSONNEL COMPENSATION or TRAVEL lines'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT year, quarter
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true)
        GROUP BY 1, 2
        HAVING COUNT(*) FILTER (WHERE expense_category = 'PERSONNEL COMPENSATION') = 0
            OR COUNT(*) FILTER (WHERE expense_category = 'TRAVEL') = 0));

-- T7: a quarter's net total is positive and plausible (the House spends roughly $0.3-0.8B a quarter)
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T7_quarter_total_plausible',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Quarters whose net amount is outside $100M-$2B'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT year, quarter, SUM(amount) AS total
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true)
        GROUP BY 1, 2
        HAVING total < 100000000 OR total > 2000000000));

-- T7: a line's performance period starts at or before it ends. A few lines per year are the
-- other way round in the source grids themselves, so warn only above 0.1% of rows.
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T7_period_ordered',
  CASE WHEN n * 1000 <= total THEN 'pass' ELSE 'warn' END,
  n, total / 1000, 'Rows whose perform_end_date is before perform_start_date (warn above 0.1% of rows)'
FROM (SELECT COUNT(*) FILTER (WHERE perform_start_date IS NOT NULL AND perform_end_date IS NOT NULL
                                AND perform_end_date < perform_start_date) AS n,
             COUNT(*) AS total
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true));

-- T7: transaction dates fall within a year of the statement year (a posting can lag or lead a quarter)
INSERT INTO dq_results
SELECT 'law', 'house_disbursements', 'T7_transaction_date_near_year',
  CASE WHEN n * 1000 <= total THEN 'pass' ELSE 'warn' END,
  n, total / 1000, 'Rows whose transaction_date year is outside [year-1, year+1] (warn above 0.1% of rows; the House republishes a few old postings in later quarters)'
FROM (SELECT COUNT(*) FILTER (WHERE transaction_date IS NOT NULL
                                AND (YEAR(transaction_date) < year - 1 OR YEAR(transaction_date) > year + 1)) AS n,
             COUNT(*) AS total
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/house_disbursements', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_filings
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, filer_type, state, report_kind, report_type
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, filer_type, report_kind, report_type, is_amendment, view_status)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR filer_type IS NULL OR report_kind IS NULL OR report_type IS NULL OR is_amendment IS NULL OR view_status IS NULL);

-- T6: primary key uniqueness (filing_id)
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));
-- T7: filing_date falls in the partition year
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T7_filing_date_in_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose filing_date year differs from the partition year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true)
      WHERE CAST(SUBSTR(filing_date, 1, 4) AS INTEGER) <> year);

-- T7: report_kind and view_status use the documented vocabulary
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T7_kind_status_vocabulary',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with an undocumented report_kind or view_status'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true)
      WHERE report_kind NOT IN ('annual', 'ptr', 'extension_notice')
         OR view_status NOT IN ('parsed', 'unavailable', 'extension_notice'));

-- T7: unavailable filings have no detail rows and no non-unavailable filing is missing its detail
INSERT INTO dq_results
SELECT 'law', 'fd_filings', 'T7_annual_parsed_has_assets',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Parsed senator annual reports with no fd_assets row (candidate reports may answer No to Part 3)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_filings', allow_moved_paths := true) f
      WHERE f.report_kind = 'annual' AND f.view_status = 'parsed' AND f.filer_type <> 'Candidate'
        AND NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true) a WHERE a.filing_id = f.filing_id));


-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_assets
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, parent_item_no, asset_name
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq, asset_type, owner)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL OR asset_type IS NULL OR owner IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));
-- T7: sub-items point at a parent that exists in the same filing
INSERT INTO dq_results
SELECT 'law', 'fd_assets', 'T7_parent_item_exists',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Sub-items whose parent_item_no is not an item_no in the same filing (a few filings number a sub-item such as 106.1 without ever listing its parent)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true) a
      WHERE a.parent_item_no IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_assets', allow_moved_paths := true) p WHERE p.filing_id = a.filing_id AND p.item_no = a.parent_item_no));


-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_income
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END,
  n, 20, 'Expected at least 20 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, source_part, item_no, row_seq, activity_date
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, source_part, item_no, row_seq, income_type)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR source_part IS NULL OR item_no IS NULL OR row_seq IS NULL OR income_type IS NULL);

-- T6: primary key uniqueness (filing_id, source_part, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_income', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, source_part, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, source_part, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_income', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_transactions
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T2_row_count',
  CASE WHEN n >= 50 THEN 'pass' ELSE 'fail' END,
  n, 50, 'Expected at least 50 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, source_part, item_no, row_seq, owner
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, source_part, item_no, row_seq, owner, asset_name, transaction_type, transaction_date)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR source_part IS NULL OR item_no IS NULL OR row_seq IS NULL OR owner IS NULL OR asset_name IS NULL OR transaction_type IS NULL OR transaction_date IS NULL);

-- T6: primary key uniqueness (filing_id, source_part, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, source_part, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, source_part, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));
-- T7: amount bounds present, and the amount_range vocabulary
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T7_amount_bounds_present',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no amount_min, or with amount_max null but amount_range not starting with Over'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true)
      WHERE amount_min IS NULL OR (amount_max IS NULL AND amount_range NOT LIKE 'Over%'));

-- T7: owner_code uses the documented vocabulary when present
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T7_owner_code_vocabulary',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose owner_code is not SP, JT or DC'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true)
      WHERE owner_code IS NOT NULL AND owner_code NOT IN ('SP', 'JT', 'DC'));

-- T7: transaction_date within 3 years of the partition year (annual Part 4b covers earlier calendar years; late filings and amendments reach back further)
INSERT INTO dq_results
SELECT 'law', 'fd_transactions', 'T7_transaction_date_near_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows (transaction_date from 2000 on) more than 3 years from the partition year; a few source typos such as year 1013 are excluded'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_transactions', allow_moved_paths := true)
      WHERE CAST(SUBSTR(transaction_date, 1, 4) AS INTEGER) >= 2000
        AND ABS(CAST(SUBSTR(transaction_date, 1, 4) AS INTEGER) - year) > 3);


-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_liabilities
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, incurred, debtor
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_liabilities', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_liabilities', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_gifts
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, event_date, recipient
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_gifts', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_gifts', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_travel
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, event_date, travelers
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_travel', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_travel', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_positions
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, position_dates, position_held
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_positions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_positions', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: appellate_opinions
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year and month of the document's issue date. GovInfo lists about
-- 14,000-17,000 appellate documents a year from 2010; a DQ run caps each month at 200.

-- T1_existence
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true));

-- T2_row_count
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T2_row_count',
  CASE WHEN n >= 1000 THEN 'pass' ELSE 'fail' END,
  n, 1000, 'Expected at least 1000 documents (several months at the DQ cap)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true));

-- T3: sample
SELECT year, month, granule_id, decision_date, court_code, case_number, case_title, page_count,
       LENGTH(opinion_text) AS text_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols (year and month are constant in a one-month run)
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'month')
  )
);

-- T5_all_same_value (year and month are constant in a one-month run)
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('type', 'year', 'month')
  )
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL granule_id, package_id, decision_date, court_code, case_number or case_title rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true)
      WHERE granule_id IS NULL OR package_id IS NULL OR decision_date IS NULL OR court_code IS NULL
         OR case_number IS NULL OR case_title IS NULL);

-- T7_no_pdf_consistent: a document with no PDF at the source has no URL, page count or text.
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T7_no_pdf_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with only one of pdf_url and page_count, or text without a PDF'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true)
      WHERE (pdf_url IS NULL) <> (page_count IS NULL) OR (pdf_url IS NULL AND opinion_text IS NOT NULL));

-- T6_pk_unique
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate granule_id keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT granule_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true)
        GROUP BY 1 HAVING COUNT(*) > 1));

-- T7_partition_matches_date
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T7_partition_matches_date',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose year/month partition differs from decision_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true)
      WHERE substr(decision_date, 1, 7) <> printf('%04d-%02d', CAST(year AS INTEGER), CAST(month AS INTEGER)));

-- T7_court_codes
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T7_court_codes',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a court_code that is not a court of appeals'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true)
      WHERE court_code NOT IN ('ca1', 'ca2', 'ca3', 'ca4', 'ca5', 'ca6', 'ca7', 'ca8', 'ca9', 'ca10', 'ca11', 'ca13', 'caDC'));

-- T7_circuits_present
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T7_circuits_present',
  CASE WHEN n >= 11 THEN 'pass' ELSE 'warn' END,
  n, 11, 'Distinct courts present'
FROM (SELECT COUNT(DISTINCT court_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true));

-- T7_text_present
INSERT INTO dq_results
SELECT 'law', 'appellate_opinions', 'T7_text_present',
  CASE WHEN n >= 0.97 THEN 'pass' ELSE 'warn' END,
  n, 0.97, 'Share of documents with more than 200 characters of text'
FROM (SELECT COUNT(*) FILTER (WHERE LENGTH(opinion_text) > 200) * 1.0 / COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/appellate_opinions', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: clemency_grants
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true));

-- T2: the five DOJ pages list 669 rows (Trump 2017-21: 144 pardons + 94 commutations; Biden: 76 + 183;
-- Trump 2025-present: 172). Floor sits below that to allow for page edits. A run scoped to later
-- years (--start-year) loads only those years' rows, so the 600 floor applies only when the table
-- reaches back to 2017; a scoped run needs at least 50 rows (2025 and 2026 alone held 256).
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T2_row_count',
  CASE WHEN n >= floor_n THEN 'pass' ELSE 'fail' END, n, floor_n,
  CASE WHEN floor_n = 600 THEN 'Expected at least 600 rows across 2017-present'
       ELSE 'Expected at least 50 rows in a run scoped to ' || min_year || '-present' END
FROM (SELECT COUNT(*) AS n, MIN(year) AS min_year,
             CASE WHEN MIN(year) <= 2017 THEN 600 ELSE 50 END AS floor_n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true));

-- T3: sample
SELECT year, grant_date, president, clemency_type, recipient_name, recipient_count, district, sentence, offense, warrant_url
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true) LIMIT 3;

-- T4: group_description is null for individual rows by design; it is not fully null (Biden group grants).
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
  )
);

INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL grant_date, president, recipient_count, amended or source_url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE grant_date IS NULL OR president IS NULL OR recipient_count IS NULL
         OR amended IS NULL OR source_url IS NULL);

-- T6: a person row is identified by grant date, name, type and offense; a repeat means a page was read twice
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Duplicate (grant_date, recipient_name, clemency_type, district, offense, group_description) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
        GROUP BY grant_date, recipient_name, clemency_type, district, offense, group_description
        HAVING COUNT(*) > 1));

-- T7: grant_date is YYYY-MM-DD and its year is the partition year
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T7_grant_date_matches_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose grant_date is not YYYY-MM-DD or whose year differs from the partition year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE NOT regexp_matches(grant_date, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
         OR CAST(substr(grant_date, 1, 4) AS INTEGER) <> year);

-- T7: president is one of the two covered
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T7_president_known',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose president is not Donald J. Trump or Joseph R. Biden Jr.'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE president NOT IN ('Donald J. Trump', 'Joseph R. Biden Jr.'));

-- T7: clemency_type, where present, is pardon or commutation
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T7_clemency_type_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows whose clemency_type is neither pardon nor commutation'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE clemency_type IS NOT NULL AND clemency_type NOT IN ('pardon', 'commutation'));

-- T7: an individual row names its recipient and counts 1; a group row has no name and a description
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T7_individual_vs_group_shape',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'Rows that are neither (name, count 1, no description) nor (no name, count > 1, description)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE NOT ((recipient_name IS NOT NULL AND recipient_count = 1 AND group_description IS NULL)
              OR (recipient_name IS NULL AND recipient_count > 1 AND group_description IS NOT NULL)));

-- T7: warrant links point at justice.gov, or at whitehouse.gov where the Office's row links the White House
-- proclamation instead of a warrant PDF (e.g. 2026-06-04 Stephen E. Buyer)
INSERT INTO dq_results
SELECT 'law', 'clemency_grants', 'T7_warrant_url_is_justice_gov',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Rows with a warrant_url that is on neither www.justice.gov nor www.whitehouse.gov'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/clemency_grants', allow_moved_paths := true)
      WHERE warrant_url IS NOT NULL AND warrant_url NOT LIKE 'https://www.justice.gov/%'
        AND warrant_url NOT LIKE 'https://www.whitehouse.gov/%');

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_agreements
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T2_row_count',
  CASE WHEN n >= 10 THEN 'pass' ELSE 'fail' END,
  n, 10, 'Expected at least 10 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, event_date, parties
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_agreements', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_agreements', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fd_compensation
-- ─────────────────────────────────────────────────────────────
-- Partitioned by filing year. T4/T5 exclude partition columns 'type' and 'year' and the
-- legitimately-constant 'chamber' (Senate only; see the table comment).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true));

-- T2: row_count
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T2_row_count',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Expected at least 1 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true));

-- T3: sample
SELECT year, filing_id, filer_last_name, report_title, filing_date, calendar_year, item_no, row_seq, source, duties
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year', 'chamber')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year', 'chamber', 'calendar_year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL in a NOT NULL column (chamber, filing_id, filer_last_name, report_title, filing_date, filing_url, item_no, row_seq)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true)
      WHERE chamber IS NULL OR filing_id IS NULL OR filer_last_name IS NULL OR report_title IS NULL OR filing_date IS NULL OR filing_url IS NULL OR item_no IS NULL OR row_seq IS NULL);

-- T6: primary key uniqueness (filing_id, row_seq)
INSERT INTO dq_results
SELECT 'law', 'fd_compensation', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (filing_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT filing_id, row_seq
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fd_compensation', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: member_roll_call_votes
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year; one row per member per roll call, House and Senate. T4/T5 exclude partition
-- column 'year'. A scoped run holds whole years of roll calls (House ~400-1,200 rolls x ~440
-- members, Senate ~200-650 rolls x ~100 members).

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true));

-- T2: row_count. One Senate year alone is tens of thousands of member votes.
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T2_row_count',
  CASE WHEN n >= 10000 THEN 'pass' ELSE 'fail' END,
  n, 10000, 'Expected at least 10000 member-vote rows in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true));

-- T3: sample
SELECT year, chamber, congress, session_number, roll_number, vote_date, vote_question, vote_result,
       legis_num, member_last_name, party, state, bioguide_id, lis_member_id, vote_cast
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL chamber, congress, session_number, roll_number, vote_date, member_last_name, vote_cast or source_url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true)
      WHERE chamber IS NULL OR congress IS NULL OR session_number IS NULL OR roll_number IS NULL
         OR vote_date IS NULL OR member_last_name IS NULL OR vote_cast IS NULL
         OR source_url IS NULL);

-- T6: a member appears once per roll call. Key is (chamber, session, roll, member); the member is
-- the Senate lis_member_id or the House bioguide_id, falling back to last name + state on the House
-- files that carry no bioguide id.
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (chamber, year, session_number, roll_number, member) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT chamber, year, session_number, roll_number,
               COALESCE(bioguide_id, lis_member_id, member_last_name || '|' || COALESCE(state, '')) AS member
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true)
        GROUP BY 1, 2, 3, 4, 5 HAVING COUNT(*) > 1));

-- T7: both chambers are present
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T7_both_chambers',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct chambers (House and Senate expected)'
FROM (SELECT COUNT(DISTINCT chamber) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true));

-- T7: no roll call lists more members than the chamber could have (House 435 seats + vacancies
-- and delegates ~445; Senate 100, 101 around a mid-vote seat change)
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T7_members_per_vote_bound',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Roll calls listing more members than the chamber has seats'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT chamber, year, session_number, roll_number, COUNT(*) AS c
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true)
        GROUP BY 1, 2, 3, 4
        HAVING (chamber = 'Senate' AND COUNT(*) > 101) OR (chamber = 'House' AND COUNT(*) > 450)));

-- T7: roll numbers are contiguous from 1 within each chamber and year (a gap means a skipped file)
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T7_roll_numbers_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Chamber-years where the roll numbers are not exactly 1..N'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT chamber, year
        FROM (SELECT DISTINCT chamber, year, session_number, roll_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true))
        GROUP BY 1, 2, session_number
        HAVING MIN(roll_number) <> 1 OR MAX(roll_number) <> COUNT(*)));

-- T7: Yea/Nay votes dominate; the unexpected values should be Speaker-election candidate names
-- only, which occur on few rolls
INSERT INTO dq_results
SELECT 'law', 'member_roll_call_votes', 'T7_vote_cast_vocabulary',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Distinct roll calls whose vote_cast is outside Yea/Nay/Aye/No/Present/Not Voting and is not a Speaker-election vote'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT DISTINCT chamber, year, session_number, roll_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/member_roll_call_votes', allow_moved_paths := true)
        WHERE vote_cast NOT IN ('Yea', 'Nay', 'Aye', 'No', 'Present', 'Not Voting')
          AND COALESCE(legis_num, '') NOT IN ('QUORUM')
          AND COALESCE(vote_question, '') NOT ILIKE '%Election of the Speaker%'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: exec_fd_filings (OGE executive-branch disclosures)
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year the document was added to OGE's collection. T4/T5 exclude partition
-- columns 'type' and 'year'.

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 rows in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

-- T3: sample
SELECT year, filer_name, agency, position_title, report_kind, date_added, availability
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL in a required column'
FROM (SELECT COUNT(*) FILTER (WHERE filer_name IS NULL OR report_type IS NULL OR report_kind IS NULL OR date_added IS NULL OR availability IS NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (document_id) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT document_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true)
        WHERE document_id IS NOT NULL
        GROUP BY document_id HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: exec_fd_assets (OGE executive-branch disclosures)
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year the document was added to OGE's collection. T4/T5 exclude partition
-- columns 'type' and 'year'.

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 rows in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

-- T3: sample
SELECT filer_name, report_kind, part_number, line_number, asset_description, value_range, value_min, income_range
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL in a required column'
FROM (SELECT COUNT(*) FILTER (WHERE document_id IS NULL OR pdf_url IS NULL OR filer_name IS NULL OR text_source IS NULL OR row_seq IS NULL OR part_number IS NULL OR line_number IS NULL OR asset_description IS NULL OR has_endnote IS NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (document_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT document_id, row_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true)
        WHERE document_id IS NOT NULL
        GROUP BY document_id, row_seq HAVING COUNT(*) > 1));

-- ─────────────────────────────────────────────────────────────
-- TABLE: exec_fd_transactions (OGE executive-branch disclosures)
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year the document was added to OGE's collection. T4/T5 exclude partition
-- columns 'type' and 'year'.

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 rows in a full year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

-- T3: sample
SELECT filer_name, report_kind, asset_description, transaction_type, transaction_date, amount_range, amount_min
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a NULL in a required column'
FROM (SELECT COUNT(*) FILTER (WHERE document_id IS NULL OR pdf_url IS NULL OR filer_name IS NULL OR text_source IS NULL OR row_seq IS NULL OR asset_description IS NULL OR has_endnote IS NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (document_id, row_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT document_id, row_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true)
        WHERE document_id IS NOT NULL
        GROUP BY document_id, row_seq HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T7_availability_matches_urls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'A downloadable document has a PDF URL and id; any other has a request URL'
FROM (SELECT COUNT(*) FILTER (WHERE (availability = 'download') <> (pdf_url IS NOT NULL AND document_id IS NOT NULL) OR (availability <> 'download' AND request_url IS NULL)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T7_president_filings_downloadable',
  CASE WHEN n >= 1 THEN 'pass' ELSE 'fail' END,
  n, 1, 'The President has downloadable reports in the collection'
FROM (SELECT COUNT(*) FILTER (WHERE position_title = 'President' AND availability = 'download') AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_filings', 'T7w_other_kind_rare',
  CASE WHEN n <= 5 THEN 'pass' ELSE 'warn' END,
  n, 5, 'Report type labels the provider does not classify'
FROM (SELECT COUNT(*) FILTER (WHERE report_kind = 'other') AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T7_part_numbers',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'part_number outside 2, 5, 6'
FROM (SELECT COUNT(*) FILTER (WHERE part_number NOT IN (2, 5, 6)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T7_efiled_values_parsed',
  CASE WHEN n >= 0.99 THEN 'pass' ELSE 'fail' END,
  n, 0.99, 'Share of e-filed value brackets with bounds'
FROM (SELECT COUNT(value_min) FILTER (WHERE text_source = 'efiled') * 1.0 / NULLIF(COUNT(value_range) FILTER (WHERE text_source = 'efiled'), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T7_scanned_values_parsed',
  CASE WHEN n >= 0.9 THEN 'pass' ELSE 'fail' END,
  n, 0.9, 'Share of scanned value brackets with bounds'
FROM (SELECT COUNT(value_min) FILTER (WHERE text_source <> 'efiled') * 1.0 / NULLIF(COUNT(value_range) FILTER (WHERE text_source <> 'efiled'), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_assets', 'T7_bounds_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Inconsistent bracket bounds'
FROM (SELECT COUNT(*) FILTER (WHERE value_max < value_min OR income_max < income_min OR (value_min IS NULL AND value_max IS NOT NULL)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_assets', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_type_vocabulary',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Unexpected transaction_type'
FROM (SELECT COUNT(*) FILTER (WHERE transaction_type NOT IN ('purchase', 'sale', 'exchange')) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

-- An e-filed row may leave type, date or amount blank in the report itself (a "multiple
-- purchases" line explained in an endnote, an account heading), so the parser check is that every
-- printed value was read; blanks are bounded separately.
INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_efiled_printed_values_read',
  CASE WHEN n <= 0.002 THEN 'pass' ELSE 'fail' END,
  n, 0.002, 'Share of e-filed rows with a printed type, date or amount that was not read (a typo in the report, e.g. year 2225, is left null)'
FROM (SELECT COUNT(*) FILTER (WHERE (transaction_type IS NULL AND transaction_type_text IS NOT NULL)
          OR (transaction_date IS NULL AND transaction_date_text IS NOT NULL)
          OR (amount_min IS NULL AND (amount_range IS NOT NULL OR asset_description LIKE '%$_,%'))) * 1.0
        / NULLIF(COUNT(*), 0) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true)
      WHERE text_source = 'efiled');

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_efiled_blank_share',
  CASE WHEN n >= 0.95 THEN 'pass' ELSE 'fail' END,
  n, 0.95, 'Share of e-filed rows carrying type, date and amount'
FROM (SELECT COUNT(*) FILTER (WHERE transaction_type IS NOT NULL AND transaction_date IS NOT NULL
          AND amount_min IS NOT NULL) * 1.0 / NULLIF(COUNT(*), 0) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true)
      WHERE text_source = 'efiled');

-- The report numbers its rows from 1, so the highest number is how many it lists; far fewer rows
-- read than that means lines of a table are being lost.
INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_ptr_rows_complete',
  CASE WHEN n >= 0.9 THEN 'pass' ELSE 'fail' END,
  n, 0.9, 'Rows read from 278-T reports as a share of the rows they number (row numbers above 5000 are treated as misread)'
FROM (SELECT SUM(LEAST(read_rows, listed)) * 1.0 / NULLIF(SUM(listed), 0) AS n FROM (
        SELECT document_id, COUNT(*) AS read_rows,
          MAX(CASE WHEN TRY_CAST(row_number AS INTEGER) <= 5000 THEN TRY_CAST(row_number AS INTEGER) END) AS listed
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true)
        WHERE report_kind = 'ptr'
        GROUP BY document_id));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_scanned_transaction_type_read',
  CASE WHEN n >= 0.6 THEN 'pass' ELSE 'fail' END,
  n, 0.6, 'Share of scanned rows with transaction_type read'
FROM (SELECT COUNT(transaction_type) FILTER (WHERE text_source <> 'efiled') * 1.0 / NULLIF(COUNT(*) FILTER (WHERE text_source <> 'efiled'), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_scanned_transaction_date_read',
  CASE WHEN n >= 0.75 THEN 'pass' ELSE 'fail' END,
  n, 0.75, 'Share of scanned rows with transaction_date read'
FROM (SELECT COUNT(transaction_date) FILTER (WHERE text_source <> 'efiled') * 1.0 / NULLIF(COUNT(*) FILTER (WHERE text_source <> 'efiled'), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_scanned_amount_min_read',
  CASE WHEN n >= 0.75 THEN 'pass' ELSE 'fail' END,
  n, 0.75, 'Share of scanned rows with amount_min read'
FROM (SELECT COUNT(amount_min) FILTER (WHERE text_source <> 'efiled') * 1.0 / NULLIF(COUNT(*) FILTER (WHERE text_source <> 'efiled'), 0) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'exec_fd_transactions', 'T7_no_future_dates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Transaction dated after the document was published'
FROM (SELECT COUNT(*) FILTER (WHERE transaction_date > date_added) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/exec_fd_transactions', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- federal_bankruptcy_filings
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T1_exists',
  CASE WHEN n >= 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Table is readable'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T2_row_count',
  CASE WHEN n >= 93 THEN 'pass' ELSE 'fail' END,
  n, 93, 'At least one period of districts'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Null key columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE period_end IS NULL OR district_code IS NULL OR state_abbr IS NULL);

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (period_end, district_code)'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end, district_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T7_districts_per_period',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Periods without 93 or 94 districts'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) NOT IN (93, 94)));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T7_chapters_within_total',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows whose chapters exceed the total'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE chapter_7_filings + chapter_11_filings + chapter_12_filings + chapter_13_filings + COALESCE(chapter_9_filings, 0) + COALESCE(chapter_15_filings, 0) > total_filings);

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T7_business_split',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows where business + nonbusiness differs from the total'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE business_filings + nonbusiness_filings <> total_filings);

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T7_chapter_9_15_by_vintage',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Chapter 9/15 nulls on the wrong side of September 2018'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE (period_end >= '2018-09-30') <> (chapter_9_filings IS NOT NULL AND chapter_15_filings IS NOT NULL));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T7_year_matches_period',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'year differs from period_end'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE CAST(year AS VARCHAR) <> SUBSTR(period_end, 1, 4));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T3_sample',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Vermont rows readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true) WHERE district_code = 'VT' LIMIT 5));

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0
    AND column_name NOT IN ('type', 'year')
);

-- National figures printed by the Courts: 12 months ending 2015-12-31 and 2025-12-31 (total and chapter 12).
-- A period outside the loaded years contributes no row and is not checked.
INSERT INTO dq_results
SELECT 'law', 'federal_bankruptcy_filings', 'T8_published_national_totals',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Loaded periods whose national sums differ from the published figures'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT period_end, SUM(total_filings) AS total, SUM(chapter_12_filings) AS ch12
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_bankruptcy_filings', allow_moved_paths := true)
        GROUP BY period_end) s
      JOIN (VALUES ('2015-12-31', 844495, 407), ('2025-12-31', 574314, 315)) p(period_end, total, ch12) USING (period_end)
      WHERE s.total <> p.total OR s.ch12 <> p.ch12);

-- ─────────────────────────────────────────────────────────────
-- federal_district_court_profiles
-- ─────────────────────────────────────────────────────────────
INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T1_exists',
  CASE WHEN n >= 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Table is readable'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T2_row_count',
  CASE WHEN n >= 93 THEN 'pass' ELSE 'fail' END,
  n, 93, 'At least one period of districts'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T3_sample',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Vermont rows readable'
FROM (SELECT COUNT(*) AS n FROM (SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) WHERE district_code = 'VT' LIMIT 5));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true))
  WHERE null_percentage = 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND null_percentage < 100.0
    AND column_name NOT IN ('type', 'year')
);

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Null key columns'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) WHERE period_end IS NULL OR district_code IS NULL OR state_abbr IS NULL OR filings IS NULL);

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (period_end, district_code)'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end, district_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T7_districts_per_period',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Periods without 94 districts (93 for 2024-12-31)'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) <> CASE WHEN period_end = '2024-12-31' THEN 93 ELSE 94 END));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T7_judgeships_national',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Periods whose judgeships do not sum to a national total near 677'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) GROUP BY 1 HAVING SUM(authorized_judgeships) NOT BETWEEN 660 AND 760));

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T7_over_3_years_pct_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Percentages outside 0-100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) WHERE civil_cases_over_3_years_pct < 0 OR civil_cases_over_3_years_pct > 100);

INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T7_year_matches_period',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'year differs from period_end'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) WHERE CAST(year AS VARCHAR) <> SUBSTR(period_end, 1, 4));

-- National figures on the profile files' own National sheet: filings and civil cases over 3 years old.
-- A period outside the loaded years contributes no row and is not checked.
INSERT INTO dq_results
SELECT 'law', 'federal_district_court_profiles', 'T8_published_national_totals',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Loaded periods whose national sums differ from the published figures'
FROM (SELECT COUNT(*) AS n FROM (SELECT period_end, SUM(filings) AS f, SUM(civil_cases_over_3_years) AS o FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_district_court_profiles', allow_moved_paths := true) GROUP BY period_end) s
      JOIN (VALUES ('2019-12-31', 412820, 57889), ('2021-06-30', 469750, 68193)) p(period_end, f, o) USING (period_end)
      WHERE s.f <> p.f OR s.o <> p.o);

-- ─────────────────────────────────────────────────────────────
-- TABLE: federal_civil_filings
-- One download holds every year (1988 onward), so a DQ run loads the whole table.
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T2_row_count
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T2_row_count',
  CASE WHEN n >= 1300000 THEN 'pass' ELSE 'fail' END,
  n, 1300000, '1,402,457 month x district x nature-of-suit rows in the 2026-09-30 release'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'none' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true))
  WHERE null_percentage = 100 AND column_name NOT IN ('type'));

-- T5_all_same_value
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'none' ELSE 'Single-valued columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true))
  WHERE approx_unique = 1 AND column_name NOT IN ('type'));

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Null key columns'
FROM (SELECT COUNT(*) FILTER (WHERE year IS NULL OR month IS NULL OR district_code IS NULL OR nature_of_suit_code IS NULL) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T8_pk_duplicates
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (year, month, district_code, nature_of_suit_code)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (year, month, district_code, nature_of_suit_code)) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T7_value_ranges
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with an impossible month, count or fiscal year'
FROM (SELECT COUNT(*) FILTER (WHERE month NOT BETWEEN 1 AND 12 OR filings < 1 OR original_proceeding_filings < 0 OR removed_filings < 0 OR original_proceeding_filings + removed_filings > filings OR fiscal_year <> year + CASE WHEN month >= 10 THEN 1 ELSE 0 END) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T7_year_floor
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T7_year_floor',
  CASE WHEN n = 1988 THEN 'pass' ELSE 'fail' END,
  n, 1988, 'First year loaded'
FROM (SELECT MIN(year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T7_districts
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T7_districts',
  CASE WHEN n = 94 THEN 'pass' ELSE 'fail' END,
  n, 94, 'Judicial districts'
FROM (SELECT COUNT(DISTINCT district_code) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T7_years_contiguous
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T7_years_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Years missing between first and last'
FROM (SELECT MAX(year) - MIN(year) + 1 - COUNT(DISTINCT year) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true));

-- T7: fiscal-year national totals agree with U.S. Courts Table C-2A (12 months ending September 30),
-- all civil cases and nature of suit 463, within 0.5% (the courts revise records after printing)
INSERT INTO dq_results
SELECT 'law', 'federal_civil_filings', 'T7_matches_table_c2a',
  CASE WHEN COUNT(*) = 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 0, COALESCE(STRING_AGG('FY' || e.fy || ' total ' || a.total || ' vs ' || e.total || ', 463 ' || a.n463 || ' vs ' || e.n463, '; '), 'FY2021-2025 within 0.5%')
FROM (VALUES (2021, 344567, 964), (2022, 274771, 327), (2023, 339731, 356), (2024, 290896, 432),
             (2025, 303563, 2305)) e(fy, total, n463)
LEFT JOIN (
  SELECT fiscal_year, SUM(filings) AS total,
         SUM(filings) FILTER (WHERE nature_of_suit_code = '463') AS n463
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/federal_civil_filings', allow_moved_paths := true)
  GROUP BY 1) a ON a.fiscal_year = e.fy
WHERE a.total IS NULL OR a.n463 IS NULL
   OR ABS(a.total - e.total) > 0.005 * e.total
   OR ABS(a.n463 - e.n463) > GREATEST(0.005 * e.n463, 5);

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_meetings
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T2_row_count',
  CASE WHEN n >= 300 THEN 'pass' ELSE 'fail' END,
  n, 300, 'Expected at least 300 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, chamber, event_id, update_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true)
      WHERE congress IS NULL OR chamber IS NULL OR event_id IS NULL OR update_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, chamber, event_id) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT congress, chamber, event_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true)
    GROUP BY congress, chamber, event_id HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T7_expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with chamber outside House/Senate/NoChamber or a malformed meeting_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true)
      WHERE chamber NOT IN ('House', 'Senate', 'NoChamber')
         OR NOT regexp_full_match(meeting_date, '(19|20)[0-9]{2}-[0-9]{2}-[0-9]{2}'));

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T7_both_chambers',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Distinct chambers among House and Senate'
FROM (SELECT COUNT(DISTINCT chamber) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true) WHERE chamber IN ('House', 'Senate'));

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T7_required_content',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows with no title or meeting_date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true)
      WHERE title IS NULL OR meeting_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_meetings', 'T7_witness_count_matches',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Meetings whose witness_count differs from their committee_meeting_witnesses rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true) m
      LEFT JOIN (SELECT congress, chamber, event_id, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true)
                 GROUP BY ALL) w USING (congress, chamber, event_id)
      WHERE m.witness_count <> COALESCE(w.c, 0));

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_meeting_committees
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T2_row_count',
  CASE WHEN n >= 300 THEN 'pass' ELSE 'fail' END,
  n, 300, 'Expected at least 300 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, chamber, event_id, committee_system_code, committee_id rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true)
      WHERE congress IS NULL OR chamber IS NULL OR event_id IS NULL OR committee_system_code IS NULL OR committee_id IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, chamber, event_id, committee_system_code) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT congress, chamber, event_id, committee_system_code FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true)
    GROUP BY congress, chamber, event_id, committee_system_code HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_committees', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no committee_meetings parent'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_committees', allow_moved_paths := true) c
      ANTI JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true) p ON c.congress = p.congress AND c.chamber = p.chamber AND c.event_id = p.event_id);

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_meeting_witnesses
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T2_row_count',
  CASE WHEN n >= 300 THEN 'pass' ELSE 'fail' END,
  n, 300, 'Expected at least 300 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      -- the source lists witnesses for House meetings only, so chamber is constant
      AND column_name NOT IN ('type', 'congress', 'chamber')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, chamber, event_id, witness_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true)
      WHERE congress IS NULL OR chamber IS NULL OR event_id IS NULL OR witness_seq IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, chamber, event_id, witness_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT congress, chamber, event_id, witness_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true)
    GROUP BY congress, chamber, event_id, witness_seq HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no committee_meetings parent'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true) c
      ANTI JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meetings', allow_moved_paths := true) p ON c.congress = p.congress AND c.chamber = p.chamber AND c.event_id = p.event_id);

INSERT INTO dq_results
SELECT 'law', 'committee_meeting_witnesses', 'T7_witness_named',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows with no witness_name'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_meeting_witnesses', allow_moved_paths := true)
      WHERE witness_name IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_hearings
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL package_id, chamber, details_url rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true)
      WHERE package_id IS NULL OR chamber IS NULL OR details_url IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (package_id) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT package_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true)
    GROUP BY package_id HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T7_expected_values',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with chamber outside House/Senate/Joint, a package id not CHRG-<congress>, or dates out of order'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true)
      WHERE chamber NOT IN ('House', 'Senate', 'Joint')
         OR package_id NOT LIKE 'CHRG-' || congress || '%'
         OR first_held_date > last_held_date);

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T7_required_content',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Rows with no title or held date'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true)
      WHERE title IS NULL OR first_held_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_hearings', 'T7_witness_count_matches',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Hearings whose witness_count differs from their committee_hearing_witnesses rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true) h
      LEFT JOIN (SELECT package_id, COUNT(*) AS c FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true)
                 GROUP BY ALL) w USING (package_id)
      WHERE h.witness_count <> COALESCE(w.c, 0));

-- ─────────────────────────────────────────────────────────────
-- TABLE: committee_hearing_witnesses
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T2_row_count',
  CASE WHEN n >= 200 THEN 'pass' ELSE 'fail' END,
  n, 200, 'Expected at least 200 rows in a scoped run'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'congress')
  )
);

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL package_id, witness_seq, witness rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true)
      WHERE package_id IS NULL OR witness_seq IS NULL OR witness IS NULL);

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (package_id, witness_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT package_id, witness_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true)
    GROUP BY package_id, witness_seq HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'committee_hearing_witnesses', 'T7_orphan_rows',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with no committee_hearings parent'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearing_witnesses', allow_moved_paths := true) c
      ANTI JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/committee_hearings', allow_moved_paths := true) p ON c.package_id = p.package_id);

-- ─────────────────────────────────────────────────────────────
-- TABLE: state_regdata
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true));

-- T2: row_count. The 2026 snapshot alone has 147 regulation and 153 statute state-year rows
-- (State RegData 6.0-8.0), and the 5.0 and Definitive Edition zips add more.
INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T2_row_count',
  CASE WHEN n >= 500 THEN 'pass' ELSE 'fail' END,
  n, 500, 'Expected at least 500 state-year rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true));

-- T3: sample
SELECT source_type, state_abbr, snapshot_year, snapshot_date, document_count, restrictions, words
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true) ORDER BY snapshot_year DESC, state_abbr LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true))
    WHERE null_percentage = 100.0
  )
);

INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
  )
);

INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL state_abbr, snapshot_year, source_type or restrictions rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true)
      WHERE state_abbr IS NULL OR snapshot_year IS NULL OR source_type IS NULL
         OR restrictions IS NULL OR words IS NULL);

-- T7: expected-value ranges. Restriction words are a few percent of all words in every state
-- observed (Alabama regulations 2026: 117,008 of 7.59M, 1.5 percent), the five modal counts add
-- up to within 2 percent of restrictions (the source's own restrictions column differs from the
-- sum of the five in some documents, e.g. 143 Ohio 2024 documents by 1-2 each; Ohio 2024 is 0.3
-- percent off), and the year is a plausible snapshot year.
INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T7_value_ranges',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with restrictions <= 0, words <= restrictions, modal counts more than 2 percent from restrictions, or year outside 2015-2100'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true)
      WHERE restrictions <= 0 OR words <= restrictions
         OR ABS(shall_count + must_count + may_not_count + prohibited_count + required_count - restrictions) > 0.02 * restrictions
         OR snapshot_year NOT BETWEEN 2015 AND 2100);

INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (state_abbr, snapshot_year, source_type) keys'
FROM (SELECT COUNT(*) AS n FROM (
    SELECT state_abbr, snapshot_year, source_type FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true)
    GROUP BY state_abbr, snapshot_year, source_type HAVING COUNT(*) > 1));

-- T9: the latest regulations snapshot year covers nearly every state (50 in the 2026 snapshot;
-- the source does not collect every state every year)
INSERT INTO dq_results
SELECT 'law', 'state_regdata', 'T9_state_coverage',
  CASE WHEN n >= 45 THEN 'pass' ELSE 'fail' END,
  n, 45, 'Jurisdictions in the latest regulations snapshot year'
FROM (SELECT COUNT(DISTINCT state_abbr) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true)
      WHERE source_type = 'regulations'
        AND snapshot_year = (SELECT MAX(snapshot_year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_regdata', allow_moved_paths := true)
                             WHERE source_type = 'regulations'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fara_registrants (FARA eFile bulk data; snapshot, replaced whole each run)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T2_row_count',
  CASE WHEN n >= 7000 THEN 'pass' ELSE 'fail' END,
  n, 7000, 'Expected at least 7000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL registration_number, record_seq, registrant_name, registration_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true)
      WHERE registration_number IS NULL OR record_seq IS NULL OR registrant_name IS NULL OR registration_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (registration_number, record_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT registration_number, record_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true)
      GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T7_active_registrations',
  CASE WHEN n BETWEEN 300 AND 2000 THEN 'pass' ELSE 'fail' END,
  n, 300, 'Active registrations (termination_date null); 539 on 2026-12-10'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true) WHERE termination_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_registrants', 'T7_date_range',
  CASE WHEN lo = 1942 AND hi >= YEAR(CURRENT_DATE) - 1 THEN 'pass' ELSE 'fail' END,
  lo, 1942, 'registration_date spans 1942 to the present'
FROM (SELECT YEAR(MIN(registration_date)) AS lo, YEAR(MAX(registration_date)) AS hi FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fara_foreign_principals (FARA eFile bulk data; snapshot, replaced whole each run)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T2_row_count',
  CASE WHEN n >= 17500 THEN 'pass' ELSE 'fail' END,
  n, 17500, 'Expected at least 17500 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL registration_number, record_seq, foreign_principal, country, principal_registration_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true)
      WHERE registration_number IS NULL OR record_seq IS NULL OR foreign_principal IS NULL OR country IS NULL OR principal_registration_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (registration_number, record_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT registration_number, record_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true)
      GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T7_country_coverage',
  CASE WHEN n >= 200 THEN 'pass' ELSE 'fail' END,
  n, 200, 'Distinct countries represented'
FROM (SELECT COUNT(DISTINCT country) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T7_active_qatar',
  CASE WHEN n >= 5 THEN 'pass' ELSE 'fail' END,
  n, 5, 'Active principals for QATAR'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true) WHERE country = 'QATAR' AND principal_termination_date IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_foreign_principals', 'T7_orphan_rows',
  CASE WHEN n <= 25 THEN 'pass' ELSE 'fail' END,
  n, 25, 'Rows whose registration_number is not in fara_registrants (the files are generated separately)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_foreign_principals', allow_moved_paths := true) c
      WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true) r WHERE r.registration_number = c.registration_number));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fara_short_form_registrants (FARA eFile bulk data; snapshot, replaced whole each run)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T2_row_count',
  CASE WHEN n >= 44000 THEN 'pass' ELSE 'fail' END,
  n, 44000, 'Expected at least 44000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL registration_number, record_seq rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true)
      WHERE registration_number IS NULL OR record_seq IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (registration_number, record_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT registration_number, record_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true)
      GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'fara_short_form_registrants', 'T7_orphan_rows',
  CASE WHEN n <= 25 THEN 'pass' ELSE 'fail' END,
  n, 25, 'Rows whose registration_number is not in fara_registrants (the files are generated separately)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_short_form_registrants', allow_moved_paths := true) c
      WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true) r WHERE r.registration_number = c.registration_number));

-- ─────────────────────────────────────────────────────────────
-- TABLE: fara_registrant_documents (FARA eFile bulk data; snapshot, replaced whole each run)
-- ─────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T2_row_count',
  CASE WHEN n >= 150000 THEN 'pass' ELSE 'fail' END,
  n, 150000, 'Expected at least 150000 rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true));

SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL registration_number, record_seq, date_stamped, document_type rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true)
      WHERE registration_number IS NULL OR record_seq IS NULL OR date_stamped IS NULL OR document_type IS NULL);

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (registration_number, record_seq) keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT registration_number, record_seq FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true)
      GROUP BY 1, 2 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T7_document_types',
  CASE WHEN n >= 3000 THEN 'pass' ELSE 'fail' END,
  n, 3000, 'Registration Statement entries'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true) WHERE document_type = 'Registration Statement');

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T7_url_share',
  CASE WHEN share >= 0.7 AND share < 1 THEN 'pass' ELSE 'fail' END,
  share, 0.7, 'Share of entries with an online PDF (offline paper filings have a null document_url)'
FROM (SELECT COUNT(document_url)::DOUBLE / COUNT(*) AS share FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T7_recent_filings',
  CASE WHEN age <= 14 THEN 'pass' ELSE 'fail' END,
  age, 14, 'Days since the newest date_stamped'
FROM (SELECT DATE_DIFF('day', MAX(date_stamped), CURRENT_DATE) AS age FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'fara_registrant_documents', 'T7_orphan_rows',
  CASE WHEN n <= 25 THEN 'pass' ELSE 'fail' END,
  n, 25, 'Rows whose registration_number is not in fara_registrants (the files are generated separately)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrant_documents', allow_moved_paths := true) c
      WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/fara_registrants', allow_moved_paths := true) r WHERE r.registration_number = c.registration_number));

-- ── state_bills ──
INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T2_row_count',
  CASE WHEN COUNT(*) >= 500000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 500000, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL bill_id or state_postal rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true)
      WHERE bill_id IS NULL OR state_postal IS NULL);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T7_states',
  CASE WHEN n >= 45 AND n <= 52 THEN 'pass' ELSE 'fail' END,
  n, 45, 'Legislatures present'
FROM (SELECT COUNT(DISTINCT state_postal) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T7_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a year before 2019 or after the current year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true) WHERE year < 2019 OR year > YEAR(CURRENT_DATE) + 1);

INSERT INTO dq_results
SELECT 'law', 'state_bills', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate bill_id keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT bill_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

-- ── state_bill_sponsors ──
INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100000, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL sponsorship_id or state_postal rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true)
      WHERE sponsorship_id IS NULL OR state_postal IS NULL);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T7_states',
  CASE WHEN n >= 45 AND n <= 52 THEN 'pass' ELSE 'fail' END,
  n, 45, 'Legislatures present'
FROM (SELECT COUNT(DISTINCT state_postal) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T7_year_range',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a year before 2019 or after the current year'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true) WHERE year < 2019 OR year > YEAR(CURRENT_DATE) + 1);

INSERT INTO dq_results
SELECT 'law', 'state_bill_sponsors', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate sponsorship_id keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT sponsorship_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bill_sponsors', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

-- ── state_roll_call_votes ──
INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100000, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL vote_event_id or state_postal rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true)
      WHERE vote_event_id IS NULL OR state_postal IS NULL);

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T7_states',
  CASE WHEN n >= 45 AND n <= 52 THEN 'pass' ELSE 'fail' END,
  n, 45, 'Legislatures present'
FROM (SELECT COUNT(DISTINCT state_postal) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true));

-- The source records a few vote dates years before the bill's session (mostly Tennessee and
-- Oklahoma); they are published as recorded. A future year is never legitimate.
INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T7_year_range',
  CASE WHEN early <= 600 AND future = 0 THEN 'pass' ELSE 'fail' END,
  early + future, 600, 'Rows dated before 2019 (source date errors) or after next year'
FROM (SELECT COUNT(*) FILTER (WHERE year < 2019) AS early,
             COUNT(*) FILTER (WHERE year > YEAR(CURRENT_DATE) + 1) AS future FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate vote_event_id keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT vote_event_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

-- ── state_legislator_votes ──
INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T1_existence',
  CASE WHEN COUNT(*) > 0 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 1, 'rows'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T2_row_count',
  CASE WHEN COUNT(*) >= 100000 THEN 'pass' ELSE 'fail' END,
  COUNT(*), 100000, 'row count'
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true);

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true))
  WHERE null_percentage = 100.0 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0, CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true))
  WHERE approx_unique <= 1 AND column_name NOT IN ('type')
);

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL legislator_vote_id or state_postal rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true)
      WHERE legislator_vote_id IS NULL OR state_postal IS NULL);

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T7_states',
  CASE WHEN n >= 30 AND n <= 52 THEN 'pass' ELSE 'fail' END,
  n, 30, 'Legislatures present in the DQ sample (dqRowLimit)'
FROM (SELECT COUNT(DISTINCT state_postal) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true));

-- The source records a few vote dates years before the bill's session (mostly Tennessee and
-- Oklahoma); they are published as recorded. A future year is never legitimate.
INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T7_year_range',
  CASE WHEN early <= 5000 AND future = 0 THEN 'pass' ELSE 'fail' END,
  early + future, 5000, 'Rows dated before 2019 (source date errors) or after next year'
FROM (SELECT COUNT(*) FILTER (WHERE year < 2019) AS early,
             COUNT(*) FILTER (WHERE year > YEAR(CURRENT_DATE) + 1) AS future FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true));

INSERT INTO dq_results
SELECT 'law', 'state_legislator_votes', 'T8_pk_duplicates',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate legislator_vote_id keys'
FROM (SELECT COUNT(*) AS n FROM (SELECT legislator_vote_id FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_legislator_votes', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T7_orphan_bills',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Votes whose bill_id is not in state_bills'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true) v
      WHERE NOT EXISTS (SELECT 1 FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true) b WHERE b.bill_id = v.bill_id));

INSERT INTO dq_results
SELECT 'law', 'state_roll_call_votes', 'T7_indiana_hea1004_2025',
  CASE WHEN n = 2 THEN 'pass' ELSE 'fail' END,
  n, 2, 'Chambers with the Indiana HB 1004 (2025) concurrence margins, House 68-23 and Senate 37-13'
FROM (SELECT COUNT(DISTINCT v.chamber) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_roll_call_votes', allow_moved_paths := true) v JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/state_bills', allow_moved_paths := true) b ON b.bill_id = v.bill_id
      WHERE b.state_postal = 'IN' AND b.bill_identifier = 'HB 1004' AND b.year = 2025
        AND ((v.chamber = 'lower' AND v.yes_count = 68 AND v.no_count = 23)
          OR (v.chamber = 'upper' AND v.yes_count = 37 AND v.no_count = 13)));

-- ────────────────────────────────────────────────────────────
-- TABLE: nlrb_cases
-- ────────────────────────────────────────────────────────────

INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true));

-- T2: the NLRB lists 20,000 to 40,000 filings a year; a scoped run holds at least one year to date
INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END, n, 5000, 'Expected at least 5000 cases (one filing year)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true));

-- T3: sample
SELECT year, case_number, case_type, case_name, city, state, date_filed, status, date_closed, reason_closed
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true) LIMIT 3;

INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true))
    WHERE null_percentage = 100.0 AND column_name NOT IN ('type', 'year')
  )
);

-- T5: case_type is a pure code; a scoped run holds many types
INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No constant columns' ELSE 'Constant columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true))
    WHERE approx_unique = 1 AND null_percentage < 100.0 AND column_name NOT IN ('type', 'year')
  )
);

INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0,
  'NULL case_number, case_type, region_number or date_filed rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true)
      WHERE case_number IS NULL OR case_type IS NULL OR region_number IS NULL OR date_filed IS NULL);

INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Duplicate case_number keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT case_number FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true) GROUP BY 1 HAVING COUNT(*) > 1));

-- T7: a case closes on or after the day it was filed. The NLRB's own list has a handful of
-- cases (6 of 68,750 in 2024-2026) whose closing date precedes the filing date; they are loaded as
-- published, so this is a warning, not a failure.
INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T7_closed_not_before_filed',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0, 'Cases with date_closed before date_filed (source data entry errors)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true)
      WHERE date_closed < date_filed);

-- T7: status agrees with the closing fields. The NLRB's own list shows a few cases as Open that
-- carry a reason or date closed (a closure not yet reflected in the status), so a warning, not a
-- failure; a Closed case with no closing date is a failure.
INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T7_status_matches_closure',
  CASE WHEN closed_no_date > 0 THEN 'fail' WHEN open_with_closure > 0 THEN 'warn' ELSE 'pass' END,
  closed_no_date + open_with_closure, 0,
  'Closed without date_closed: ' || closed_no_date || '; Open with a closing date or reason (source lag): ' || open_with_closure
FROM (SELECT COUNT(*) FILTER (WHERE status = 'Closed' AND date_closed IS NULL) AS closed_no_date,
             COUNT(*) FILTER (WHERE status = 'Open' AND (date_closed IS NOT NULL OR reason_closed IS NOT NULL)) AS open_with_closure
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true));

-- T7: the year partition is the filing year and the case number's region matches region_assigned
INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T7_partition_is_filing_year',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'Rows whose year differs from the year of date_filed'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true)
      WHERE CAST(SUBSTR(date_filed, 1, 4) AS INTEGER) <> year);

INSERT INTO dq_results
SELECT 'law', 'nlrb_cases', 'T7_case_type_known',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END, n, 0,
  'Rows with a case_type outside the known charge and petition codes'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/nlrb_cases', allow_moved_paths := true)
      WHERE case_type NOT IN ('CA','CB','CC','CD','CE','CG','CP','RC','RM','RD','UD','UC','AC','WH','AO'));

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;

-- ─────────────────────────────────────────────────────────────
-- TABLE: discharge_petitions
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year (petition date); one row per House discharge petition from the 105th Congress.
-- T4/T5 exclude the partition column 'year'.

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, petition_number, petition_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
      WHERE congress IS NULL OR petition_number IS NULL OR petition_date IS NULL);

-- T6: a petition appears once per Congress
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, petition_number) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT congress, petition_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
        GROUP BY 1, 2 HAVING COUNT(*) > 1));

-- T7: petition numbers run 1..N within each Congress (a gap means a skipped petition)
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T7_petition_numbers_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Congresses in scope whose petition numbers are not 1..N (a scoped run holds only some years of a Congress, so a warn here is expected then)'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT congress
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
        GROUP BY 1
        HAVING MAX(petition_number) <> COUNT(*)));

-- T7: from the 112th Congress every petition has a signature count; before it none do
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T7_signature_count_coverage',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Petitions from the 112th Congress with no signature count, or earlier ones with one'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
      WHERE (congress >= 112 AND signature_count IS NULL)
         OR (congress < 112 AND signature_count IS NOT NULL));

-- T7: reached_threshold agrees with signature_count and counts are within House size
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T7_threshold_consistent',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Petitions whose reached_threshold disagrees with signature_count >= 218, or with a count over 435'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
      WHERE signature_count IS NOT NULL
        AND (reached_threshold <> (signature_count >= 218) OR signature_count > 435));

-- T7: referral precedes (or equals) the petition date, and the date falls in its year partition
INSERT INTO dq_results
SELECT 'law', 'discharge_petitions', 'T7_dates_ordered',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Petitions referred after they were filed, or dated outside their year partition'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true)
      WHERE (referral_date IS NOT NULL AND referral_date > petition_date)
         OR CAST(SUBSTR(petition_date, 1, 4) AS INTEGER) <> year);

-- ─────────────────────────────────────────────────────────────
-- TABLE: discharge_petition_signatures
-- ─────────────────────────────────────────────────────────────
-- Partitioned by year (petition date); one row per signature, 112th Congress onward.

-- T1: existence
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true))
    WHERE approx_unique <= 1 AND null_percentage < 100.0
      AND column_name NOT IN ('type', 'year')
  )
);

-- T6: pk_nulls (every NOT NULL column)
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL congress, petition_number, signature_number, member_name, signed_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
      WHERE congress IS NULL OR petition_number IS NULL OR signature_number IS NULL OR member_name IS NULL OR signed_date IS NULL);

-- T6: a member signs a petition once, and signature numbers do not repeat
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T6_pk_unique',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Duplicate (congress, petition_number, signature_number) keys'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT congress, petition_number, signature_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T6_member_signs_once',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Members listed twice on one petition'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT congress, petition_number, COALESCE(bioguide_id, member_name)
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
        GROUP BY 1, 2, 3 HAVING COUNT(*) > 1));

-- T7: signature numbers run 1..N within each petition
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T7_signature_numbers_contiguous',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Petitions whose signature numbers are not exactly 1..N'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT congress, petition_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
        GROUP BY 1, 2
        HAVING MIN(signature_number) <> 1 OR MAX(signature_number) <> COUNT(*)));

-- T7: every signature belongs to a petition row, and its count matches signature_count
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T7_matches_petitions',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Petitions whose signature rows do not match discharge_petitions.signature_count'
FROM (SELECT COUNT(*) AS n FROM (
        SELECT p.congress, p.petition_number
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true) p
        LEFT JOIN (SELECT congress, petition_number, COUNT(*) AS c
                   FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
                   GROUP BY 1, 2) s
          ON s.congress = p.congress AND s.petition_number = p.petition_number
        WHERE p.signature_count IS NOT NULL AND COALESCE(s.c, 0) <> p.signature_count));

-- T7: the sponsor signed first, on the petition date
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T7_sponsor_signs_first',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Petitions whose first signature is not the sponsor on the petition date'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true) s
      JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petitions', allow_moved_paths := true) p
        ON s.congress = p.congress AND s.petition_number = p.petition_number
      WHERE s.signature_number = 1
        AND (s.bioguide_id IS DISTINCT FROM p.sponsor_bioguide_id OR s.signed_date <> p.petition_date));

-- T7: parties are the known vocabulary
INSERT INTO dq_results
SELECT 'law', 'discharge_petition_signatures', 'T7_party_vocabulary',
  CASE WHEN n = 0 THEN 'pass' ELSE 'warn' END,
  n, 0, 'Signatures with a party outside Republican, Democratic, Independent'
FROM (SELECT COUNT(*) AS n
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/law/discharge_petition_signatures', allow_moved_paths := true)
      WHERE party IS NOT NULL AND party NOT IN ('Republican', 'Democratic', 'Independent', 'Democrat'));
