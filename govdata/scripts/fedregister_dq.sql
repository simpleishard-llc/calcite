-- dq-lookback: 1
-- Federal Register Data Quality Checks
-- Schema: fedregister
-- Tables: oira_reviews_current, oira_reviews_archive, fr_documents, fr_document_text, fr_significance, fr_comment_counts, regulations_comment_headers,
-- regulations_document_posted_counts, presidential_documents
-- All tables are Iceberg; reads via iceberg_scan.
-- T4/T5 for fr_documents exclude partition columns 'year' and 'month'.
-- T4/T5 for fr_significance exclude partition column 'year' and nullable 'significant'
-- (the API leaves recent/undetermined documents unclassified — see table comment).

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
-- TABLE: fr_documents
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true));

-- T2: row_count (DQ scope 2024-2026 = ~2.5 years × ~25k docs/year = ~50k minimum)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T2_row_count',
  CASE WHEN n >= 50000 THEN 'pass' ELSE 'fail' END,
  n, 50000, 'Expected at least 50000 Federal Register documents (2024-2026 DQ scope)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('year', 'month')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('year', 'month')
  )
);

-- T6: pk_nulls (document_number, doc_type, publication_date NOT NULL)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL document_number, doc_type, or publication_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE document_number IS NULL OR doc_type IS NULL OR publication_date IS NULL);

-- T7: doc_type values (RULE, PRORULE, NOTICE, PRESDOC only)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_doc_type_values',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with doc_type outside known set (RULE, PRORULE, NOTICE, PRESDOC)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE doc_type IS NOT NULL AND doc_type NOT IN ('RULE', 'PRORULE', 'NOTICE', 'PRESDOC'));

-- T7: all four doc types present
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_doc_type_coverage',
  CASE WHEN n = 4 THEN 'pass' ELSE 'warn' END,
  n, 4, 'Distinct doc_type values (expect all 4: RULE, PRORULE, NOTICE, PRESDOC)'
FROM (SELECT COUNT(DISTINCT doc_type) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true));

-- T7: document_number format (YYYY-NNNNN, with a C1-/R1- style prefix on correction notices)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_document_number_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'document_number not matching expected YYYY-NNNNN format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE document_number IS NOT NULL
        AND NOT REGEXP_MATCHES(document_number, '^([A-Z]\d*-)?\d{4}-\d+$'));

-- T7: publication_date format (YYYY-MM-DD)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_publication_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'publication_date not matching YYYY-MM-DD format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE publication_date IS NOT NULL
        AND NOT REGEXP_MATCHES(publication_date, '^\d{4}-\d{2}-\d{2}$'));

-- T7: presidential documents carry a signing date. Correction notices have none, and a rare
-- document states no date in its heading or signature block.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_signing_date_populated',
  CASE WHEN pct >= 0.99 THEN 'pass' ELSE 'fail' END,
  pct, 0.99, 'Share of non-correction PRESDOC rows with a signing_date'
FROM (SELECT AVG(CASE WHEN signing_date IS NOT NULL THEN 1.0 ELSE 0.0 END) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE doc_type = 'PRESDOC' AND NOT REGEXP_MATCHES(document_number, '^C\d*-'));

-- T7: signing_date is a date, on PRESDOC rows only
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_signing_date_valid',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'signing_date malformed or set on a non-PRESDOC row'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE signing_date IS NOT NULL
        AND (doc_type <> 'PRESDOC'
          OR NOT REGEXP_MATCHES(signing_date, '^\d{4}-\d{2}-\d{2}$')));

-- T7: a document is signed before it is published. GPO prints a few headings with a mistyped
-- year, which are carried as published.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_documents', 'T7_signing_date_order',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'signing_date after publication_date'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true)
      WHERE signing_date > publication_date);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fr_document_text
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true));

-- T3: sample
SELECT document_number, length(summary) AS summary_len, length(body_text) AS body_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true) LIMIT 3;

-- T6: primary key not null and unique
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T6_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'NULL or duplicated document_number'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true) WHERE document_number IS NULL)
       + (SELECT COUNT(*) - COUNT(DISTINCT document_number) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true)) AS bad
);

-- T7: body text is present for most documents (rules, proposed rules, notices and presidential
-- documents all carry text; only a small remainder has no body element)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T7_body_populated',
  CASE WHEN pct >= 0.7 THEN 'pass' ELSE 'fail' END,
  pct, 0.7, 'Share of documents with non-null body_text'
FROM (SELECT AVG(CASE WHEN body_text IS NOT NULL AND length(body_text) > 0 THEN 1.0 ELSE 0.0 END) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true));

-- T7: body text is real text, not just markup residue or a heading
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T7_body_length',
  CASE WHEN med >= 1000 THEN 'pass' ELSE 'fail' END,
  med, 1000, 'Median body_text length among documents with a body'
FROM (SELECT MEDIAN(length(body_text)) AS med
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true) WHERE body_text IS NOT NULL);

-- T7: no leftover markup or section labels in extracted text. The text is parsed XML character
-- data, where angle brackets are legitimate content (<SADT, <insert name>), so markup is
-- recognised by the closing tags of GPO's text-structure elements.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T7_no_markup',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows whose summary/body_text contain GPO XML tags or start with a section label'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true)
      WHERE regexp_matches(coalesce(body_text, ''), '</(P|E|HD|SU|FP|FTREF|PRTPAGE)>')
         OR regexp_matches(coalesce(summary, ''), '</(P|E|HD|SU|FP|FTREF|PRTPAGE)>')
         OR regexp_matches(coalesce(summary, ''), '^(?i)SUMMARY:')
         OR regexp_matches(coalesce(body_text, ''), '^(?i)SUPPLEMENTARY INFORMATION:'));

-- T7: every text row joins to a fr_documents row
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T7_fk_document_number',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'fr_document_text.document_number values not found in fr_documents'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true) t
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true) d
    ON t.document_number = d.document_number
  WHERE d.document_number IS NULL
);

-- T7: every fr_documents row has a text row (same sources, same months)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_document_text', 'T7_covers_fr_documents',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'fr_documents.document_number values with no fr_document_text row'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true) d
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_document_text', allow_moved_paths := true) t
    ON t.document_number = d.document_number
  WHERE t.document_number IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: fr_significance
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true));

-- T2: row_count. Confirmed live (2026-09-06, historical=2025 full year + daily=2026
-- partial-to-date): 23690 rows for 2025 alone (~1975/month) + 17833 rows for 2026
-- year-to-date = 41523 total. Threshold set comfortably below that observed floor
-- (2025 alone already clears it) rather than reusing fr_documents' full 2024-2026
-- multi-year figure, which doesn't match this table's DQ scope.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T2_row_count',
  CASE WHEN n >= 25000 THEN 'pass' ELSE 'fail' END,
  n, 25000, 'Expected at least 25000 Federal Register documents (2025 full year + 2026 YTD)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true) LIMIT 3;

-- T4: all_null_cols
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, null_percentage
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true))
    WHERE null_percentage = 100.0
      AND column_name NOT IN ('year', 'month', 'significant')
  )
);

-- T5: all_same_value
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (
    SELECT column_name, approx_unique
    FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true))
    WHERE approx_unique <= 1
      AND column_name NOT IN ('year', 'month', 'significant')
  )
);

-- T6: pk_nulls (document_number, publication_date NOT NULL)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL document_number or publication_date rows'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true)
      WHERE document_number IS NULL OR publication_date IS NULL);

-- T7: document_number format (YYYY-NNNNN, with a C1-/R1- style prefix on correction notices)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_document_number_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'document_number not matching expected YYYY-NNNNN format'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true)
      WHERE document_number IS NOT NULL
        AND NOT REGEXP_MATCHES(document_number, '^([A-Z]\d*-)?\d{4}-\d+$'));

-- T7: at least some documents are flagged significant=true (sanity that the field is
-- actually being populated, not just always null/false)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_significant_true_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'warn' END,
  n, 1, 'Rows with significant = true (sanity check that OIRA flag is populated)'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true)
      WHERE significant = true);

-- T7: page fields populated. Every Federal Register document is printed on at least one page.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_page_fields_populated',
  CASE WHEN pct >= 0.99 THEN 'pass' ELSE 'fail' END,
  pct, 0.99, 'Share of documents with start_page, end_page and page_length all non-null'
FROM (SELECT AVG(CASE WHEN start_page IS NOT NULL AND end_page IS NOT NULL
                       AND page_length IS NOT NULL THEN 1.0 ELSE 0.0 END) AS pct
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true));

-- T7: page fields internally consistent
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_page_range_consistent',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Rows with start_page < 1, end_page < start_page, or page_length <> end_page - start_page + 1'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true)
      WHERE start_page < 1 OR end_page < start_page OR page_length <> end_page - start_page + 1);

-- T7: annual page total. Complete years run roughly 60k-120k pages, so MAX(end_page) of a
-- fully loaded past year outside 50k-150k means missing late-year months or bad page values.
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_annual_max_page',
  CASE WHEN checked > 0 AND bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Complete past years (12 months loaded) whose MAX(end_page) is outside 50000-150000'
FROM (
  SELECT COUNT(*) AS checked,
         COUNT(*) FILTER (WHERE max_page IS NULL OR max_page NOT BETWEEN 50000 AND 150000) AS bad
  FROM (SELECT year, MAX(end_page) AS max_page
        FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true)
        WHERE CAST(year AS INTEGER) < YEAR(CURRENT_DATE)
        GROUP BY year
        HAVING COUNT(DISTINCT month) = 12)
);

-- T8: primary key unique
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'Duplicated document_number rows'
FROM (SELECT COUNT(*) - COUNT(DISTINCT document_number) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true));

-- T7: fr_significance.document_number values are a subset of fr_documents.document_number
-- (join-key integrity between the two Federal Register tables)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_significance', 'T7_fk_document_number',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'fr_significance.document_number values not found in fr_documents'
FROM (
  SELECT COUNT(*) AS bad
  FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_significance', allow_moved_paths := true) s
  LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true) d
    ON s.document_number = d.document_number
  WHERE d.document_number IS NULL
);

-- ─────────────────────────────────────────────────────────────
-- TABLE: presidential_documents
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true));

-- T2: row_count (a President issues several hundred documents a year; DQ scope is a few months)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T2_row_count',
  CASE WHEN n >= 20 THEN 'pass' ELSE 'fail' END,
  n, 20, 'Row count in DQ scope'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true));

-- T3: sample
SELECT package_id, date_issued, category, location, title, length(body_text) AS body_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true) LIMIT 5;

-- T4: all-null columns (location, subjects, notes are legitimately absent on some documents but
-- never on all of them)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T4_all_null_cols',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Columns that are NULL in every row'
FROM (SELECT (COUNT(category) = 0)::INT + (COUNT(subcategory) = 0)::INT + (COUNT(location) = 0)::INT
             + (COUNT(president) = 0)::INT + (COUNT(pages) = 0)::INT + (COUNT(notes) = 0)::INT
             + (COUNT(subjects) = 0)::INT + (COUNT(names) = 0)::INT + (COUNT(details_link) = 0)::INT AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true));

-- T5: all-same-value (president is one value inside a single administration and DQ scope;
-- year and month are partition columns)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T5_all_same_value',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Columns with one distinct value across all rows (president excluded)'
FROM (SELECT (COUNT(DISTINCT category) = 1)::INT + (COUNT(DISTINCT title) = 1)::INT
             + (COUNT(DISTINCT body_text) = 1)::INT + (COUNT(DISTINCT date_issued) = 1)::INT AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true));

-- T6: primary key not null and unique
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T6_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'NULL or duplicated package_id'
FROM (
  SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true) WHERE package_id IS NULL)
       + (SELECT COUNT(*) - COUNT(DISTINCT package_id) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true)) AS bad
);

-- T7: package_id and date agree (DCPD-<year><sequence>, or DCPD-<year><INDEX NAME> for GPO's
-- Checklist/Digest/Nominations/Acts Approved index documents) and dates are well formed
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T7_id_and_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with a malformed package_id or date_issued, or a year that differs from the id'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true)
      WHERE NOT regexp_matches(package_id, '^DCPD-(\d{9}|\d{4}[A-Z]+(-[A-Z]+)?)$')
         OR NOT regexp_matches(date_issued, '^\d{4}-\d{2}-\d{2}$')
         OR substr(package_id, 6, 4) <> substr(date_issued, 1, 4));

-- T7: text is the real document, not a stub, and carries no markup residue
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T7_body_text',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows whose body_text is under 100 characters or contains HTML tags/entities'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true)
      WHERE length(body_text) < 100
         OR regexp_matches(body_text, '</?[a-zA-Z]+[ >/]')
         OR regexp_matches(body_text, '&#?[a-z0-9]+;'));

-- T7: remarks are the bulk of the compilation (guards against only instruments being loaded)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_documents', 'T7_remarks_present',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Documents whose title starts with Remarks, Statement or Interview'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_documents', allow_moved_paths := true)
      WHERE regexp_matches(title, '^(Remarks|Statement|Interview|The President.s News Conference)'));

-- ─────────────────────────────────────────────────────────────
-- TABLE: presidential_messages_to_congress
-- ─────────────────────────────────────────────────────────────

-- T1: existence
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true));

-- T2: row_count (a few presidential communications per month; DQ scope is a few months)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T2_row_count',
  CASE WHEN n >= 3 THEN 'pass' ELSE 'fail' END,
  n, 3, 'Row count in DQ scope'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true));

-- T3: sample
SELECT package_id, date_issued, congress, document_number, title, length(body_text) AS body_len
FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true) LIMIT 5;

-- T4: all-null columns
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T4_all_null_cols',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Columns that are NULL in every row'
FROM (SELECT (COUNT(session) = 0)::INT + (COUNT(su_doc_class_number) = 0)::INT + (COUNT(pages) = 0)::INT + (COUNT(details_link) = 0)::INT AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true));

-- T5: all-same-value (congress and session are constant inside a one-session DQ scope; year and month are partitions)
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T5_all_same_value',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Columns with one distinct value across all rows (congress, session excluded)'
FROM (SELECT (COUNT(DISTINCT title) = 1)::INT + (COUNT(DISTINCT body_text) = 1)::INT + (COUNT(DISTINCT date_issued) = 1)::INT + (COUNT(DISTINCT document_number) = 1)::INT AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true));

-- T6: primary key not null and unique
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T6_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'NULL or duplicated package_id'
FROM (SELECT (SELECT COUNT(*) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true) WHERE package_id IS NULL) + (SELECT COUNT(*) - COUNT(DISTINCT package_id) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true)) AS bad);

-- T7: package_id agrees with congress and document number; dates are well formed
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T7_id_and_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows whose package_id is not CDOC-<congress>hdoc<number> or whose date is malformed'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true) WHERE package_id <> 'CDOC-' || congress || 'hdoc' || document_number OR NOT regexp_matches(date_issued, '^\d{4}-\d{2}-\d{2}$'));

-- T7: text is the printed document, not GPO's HTML stub, and every row is a presidential communication
INSERT INTO dq_results
SELECT 'fedregister', 'presidential_messages_to_congress', 'T7_body_text',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows with body_text under 100 characters, the HTML stub, or no presidential cover line'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/presidential_messages_to_congress', allow_moved_paths := true) WHERE length(body_text) < 100 OR body_text LIKE '%TEXT NOT AVAILABLE%' OR body_text NOT LIKE '%THE PRESIDENT OF THE UNITED STATES%');

-- ─────────────────────────────────────────────────────────────
-- TABLE: fr_comment_counts
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true));

-- T2_row_count
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T2_row_count',
  CASE WHEN n >= 5000 THEN 'pass' ELSE 'fail' END,
  n, 5000, 'Expected at least 5000 documents matched to Regulations.gov'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) ORDER BY comments_count DESC NULLS LAST LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5_all_same_value (year is constant when the run covers a single year)
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * EXCLUDE (year) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true))
  WHERE approx_unique <= 1
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL document_number, regulations_gov_document_id or docket_id'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) WHERE document_number IS NULL OR regulations_gov_document_id IS NULL OR docket_id IS NULL);

-- T7_counts_non_negative
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T7_counts_non_negative',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a negative count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) WHERE comments_count < 0 OR supporting_documents_count < 0);

-- T7_counts_populated
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T7_counts_populated',
  CASE WHEN pct >= 0.9 THEN 'pass' ELSE 'fail' END,
  pct, 0.9, 'Share of rows with a comments_count'
FROM (SELECT AVG(CASE WHEN comments_count IS NOT NULL THEN 1.0 ELSE 0.0 END) AS pct FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true));

-- T7_proposed_rules_commented
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T7_proposed_rules_commented',
  CASE WHEN pct >= 0.3 THEN 'pass' ELSE 'fail' END,
  pct, 0.3, 'Share of Proposed Rule rows with at least one comment'
FROM (SELECT AVG(CASE WHEN comments_count > 0 THEN 1.0 ELSE 0.0 END) AS pct FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) WHERE type = 'Proposed Rule');

-- T7_docket_prefix
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T7_docket_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'docket_id that is not the prefix of regulations_gov_document_id'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) WHERE NOT starts_with(regulations_gov_document_id, docket_id || '-'));

-- T7_fk_document_number
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T7_fk_document_number',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'document_number values not found in fr_documents'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) c LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_documents', allow_moved_paths := true) d ON c.document_number = d.document_number WHERE d.document_number IS NULL);

-- T8_pk_unique
INSERT INTO dq_results
SELECT 'fedregister', 'fr_comment_counts', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Duplicated document_number'
FROM (SELECT COUNT(*) - COUNT(DISTINCT document_number) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true));

-- ─────────────────────────────────────────────────────────────
-- TABLE: regulations_comment_headers
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true));

-- T2_row_count (a DQ run reads a few days / documents only: dq_day_limit, dq_document_limit)
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T2_row_count',
  CASE WHEN n >= 100 THEN 'pass' ELSE 'fail' END,
  n, 100, 'Expected at least 100 rows from a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5_all_same_value (withdrawn is false for every posted comment in a short sample)
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * EXCLUDE (year, month, withdrawn, document_type) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true))
  WHERE approx_unique <= 1
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL comment_id, docket_id or object_id'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true) WHERE comment_id IS NULL OR docket_id IS NULL OR object_id IS NULL);

-- T8_pk_unique
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Duplicated object_id (comment_id is reused by agencies for distinct comments)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT object_id) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true));

-- T7_docket_prefix
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T7_docket_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'comment_id that does not start with its docket_id'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true) WHERE NOT starts_with(comment_id, docket_id || '-'));

-- T7_posted_in_partition_month (posted_date is midnight Eastern, so UTC date is the same day)
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T7_posted_in_partition_month',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows whose posted_date is not in their year/month partition'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true) WHERE substr(posted_date, 1, 7) <> year || '-' || lpad(CAST(month AS VARCHAR), 2, '0'));

-- T7_not_before_2025
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_comment_headers', 'T7_not_before_2025',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Rows posted before 2025 (no earlier backfill)'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_comment_headers', allow_moved_paths := true) WHERE posted_date < '2025-01-01');

-- ─────────────────────────────────────────────────────────────
-- TABLE: regulations_document_posted_counts
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END,
  n, 1, 'Row count from iceberg_scan'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true));

-- T2_row_count (a DQ run reads a few days / documents only: dq_day_limit, dq_document_limit)
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T2_row_count',
  CASE WHEN n >= 5 THEN 'pass' ELSE 'fail' END,
  n, 5, 'Expected at least 5 rows from a DQ sample'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true));

-- T3: sample
SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true) LIMIT 3;

-- T4_all_null_cols
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'fail' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No fully-null columns' ELSE 'Fully-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true))
  WHERE null_percentage = 100.0
);

-- T5_all_same_value ()
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T5_all_same_value',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END,
  cnt, 0,
  CASE WHEN cnt = 0 THEN 'No single-value columns' ELSE 'Single-value columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * EXCLUDE (year, month) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true))
  WHERE approx_unique <= 1
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'NULL regulations_gov_document_id'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true) WHERE regulations_gov_document_id IS NULL OR docket_id IS NULL OR posted_comments_count IS NULL);

-- T8_pk_unique
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'Duplicated regulations_gov_document_id'
FROM (SELECT COUNT(*) - COUNT(DISTINCT regulations_gov_document_id) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true));

-- T7_counts_non_negative
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T7_counts_non_negative',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END,
  n, 0, 'Rows with a negative count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true) WHERE posted_comments_count < 0);

-- T7_docket_prefix
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T7_docket_prefix',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END,
  bad, 0, 'docket_id that is not the prefix of regulations_gov_document_id'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true) WHERE NOT starts_with(regulations_gov_document_id, docket_id || '-'));

-- T7_fk_fr_comment_counts
INSERT INTO dq_results
SELECT 'fedregister', 'regulations_document_posted_counts', 'T7_fk_fr_comment_counts',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'warn' END,
  bad, 0, 'documents not found in fr_comment_counts'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/regulations_document_posted_counts', allow_moved_paths := true) p LEFT JOIN iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/fr_comment_counts', allow_moved_paths := true) f ON p.regulations_gov_document_id = f.regulations_gov_document_id WHERE f.regulations_gov_document_id IS NULL);

-- ─────────────────────────────────────────────────────────────
-- TABLE: oira_reviews_current
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true));

-- T4_all_null_cols (concluded-only columns are legitimately NULL for under-review rows)
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * EXCLUDE (review_file, date_published, small_entities_affected) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true))
  WHERE null_percentage >= 100
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL rin, stage or date_received'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true) WHERE rin IS NULL OR stage IS NULL OR date_received IS NULL);

-- T8_pk_unique
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Duplicated (rin, stage, date_received)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (rin, stage, date_received)) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true));

-- T7_date_format
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T7_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'date_received/date_completed not YYYY-MM-DD'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true)
      WHERE NOT regexp_matches(date_received, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
         OR (date_completed IS NOT NULL AND NOT regexp_matches(date_completed, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')));

-- ─────────────────────────────────────────────────────────────
-- TABLE: oira_reviews_archive
-- ─────────────────────────────────────────────────────────────

-- T1_existence
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T1_existence',
  CASE WHEN n > 0 THEN 'pass' ELSE 'fail' END, n, 1, 'Row count'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true));

-- T4_all_null_cols (concluded-only columns are legitimately NULL for under-review rows)
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T4_all_null_cols',
  CASE WHEN cnt = 0 THEN 'pass' ELSE 'warn' END, cnt, 0,
  CASE WHEN cnt = 0 THEN 'No all-null columns' ELSE 'All-null columns: ' || cols END
FROM (
  SELECT COUNT(*) AS cnt, STRING_AGG(column_name, ', ') AS cols
  FROM (SUMMARIZE SELECT * EXCLUDE (year, date_published, small_entities_affected) FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true))
  WHERE null_percentage >= 100
);

-- T6_pk_nulls
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T6_pk_nulls',
  CASE WHEN n = 0 THEN 'pass' ELSE 'fail' END, n, 0, 'NULL rin, stage or date_received'
FROM (SELECT COUNT(*) AS n FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true) WHERE rin IS NULL OR stage IS NULL OR date_received IS NULL);

-- T8_pk_unique
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T8_pk_unique',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Duplicated (rin, stage, date_received)'
FROM (SELECT COUNT(*) - COUNT(DISTINCT (rin, stage, date_received)) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true));

-- T7_date_format
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T7_date_format',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'date_received/date_completed not YYYY-MM-DD'
FROM (SELECT COUNT(*) AS bad FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true)
      WHERE NOT regexp_matches(date_received, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
         OR (date_completed IS NOT NULL AND NOT regexp_matches(date_completed, '^[0-9]{4}-[0-9]{2}-[0-9]{2}$')));

-- T7_under_review_open
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_current', 'T7_under_review_open',
  CASE WHEN bad = 0 AND n > 0 THEN 'pass' ELSE 'fail' END, bad, 0,
  'EO_RULES_UNDER_REVIEW rows with date_completed set (bad) / row count ' || n
FROM (SELECT COUNT(*) AS n, COUNT(date_completed) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_current', allow_moved_paths := true)
      WHERE review_file = 'EO_RULES_UNDER_REVIEW');

-- T7_concluded_complete
INSERT INTO dq_results
SELECT 'fedregister', 'oira_reviews_archive', 'T7_concluded_complete',
  CASE WHEN bad = 0 THEN 'pass' ELSE 'fail' END, bad, 0, 'Concluded reviews missing date_completed or decision'
FROM (SELECT COUNT(*) AS bad
      FROM iceberg_scan('s3://${GOVDATA_DQ_BUCKET}/fedregister/oira_reviews_archive', allow_moved_paths := true)
      WHERE date_completed IS NULL OR decision IS NULL);

-- ─────────────────────────────────────────────────────────────
-- Final results
-- ─────────────────────────────────────────────────────────────
SELECT schema, tbl, test, status, value, threshold, detail
FROM dq_results
ORDER BY schema, tbl, test;
