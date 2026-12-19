#!/usr/bin/env bash
# Pair accounting for fix-sec.sh. A pair is "acc|table"; every file holds one pair per line.

# fix_sec_split_attempted <gap_pairs> <attempted_pairs>
# Prints the number of gap pairs that were attempted by an earlier pass and are still absent
# from their table. The gap list is built from the tables themselves, so every pair in it is
# absent; the attempted-list never removes one.
fix_sec_attempted_absent() {
  comm -12 <(sort -u "$1") <(sort -u "$2") | wc -l | tr -d ' '
}

# fix_sec_outcome <offered_pairs> <gap_pairs_after_pass>
# Prints "<materialized> <still_absent>": offered pairs whose table now holds a row, and offered
# pairs the table still lacks. Both are read from the table enumeration, never from the tracker.
fix_sec_outcome() {
  _still=$(comm -12 <(sort -u "$1") <(sort -u "$2") | wc -l | tr -d ' ')
  _offered=$(sort -u "$1" | wc -l | tr -d ' ')
  echo "$((_offered - _still)) $_still"
}

# fix_sec_cooldown_ended <worker_exit_code> <worker_log>
# Returns 0 when a worker round ended on the sec.gov host cool-down: the worker deferred (exit 75,
# #1084), or its log carries the cool-down text ("Host cool-down", "no sec.gov requests from this
# host until"). The cool-down message reads "HTTP 403/429" and never the bare "HTTP 429", so the
# rate-limit grep alone does not see it (#1113).
fix_sec_cooldown_ended() {
  [ "${1:-0}" -eq 75 ] && return 0
  [ -n "${2:-}" ] && [ -f "$2" ] \
    && grep -aqE "Host cool-down|no sec\.gov requests from this host until" "$2"
}

# fix_sec_absent_query <tracker_schema>
# Prints the tracker query listing "acc|table" pairs a conversion established the filing's document
# cannot produce (the ETL's _absent_<output> markers, SecFilingCache).
fix_sec_absent_query() {
  printf '%s' "SELECT split_part(split_part(source_key, '__year=', 1), '=', 2), CASE table_name"
  printf '%s' " WHEN '_absent_facts' THEN 'financial_line_items'"
  printf '%s' " WHEN '_absent_contexts' THEN 'filing_contexts'"
  printf '%s' " WHEN '_absent_relationships' THEN 'xbrl_relationships'"
  printf '%s' " WHEN '_absent_mda' THEN 'mda_sections' END"
  printf '%s' " FROM $1.pipeline_tracker WHERE phase = 'staging' AND state = 'complete'"
  printf '%s\n' " AND table_name IN ('_absent_facts', '_absent_contexts', '_absent_relationships', '_absent_mda')"
}

# fix_sec_all_listed <comma_separated_names> <newline_separated_allowed>
# Succeeds when the list is non-empty and every name in it is allowed.
fix_sec_all_listed() {
  local name
  local -a names
  [ -n "$1" ] || return 1
  IFS=',' read -ra names <<< "$1"
  for name in "${names[@]}"; do
    grep -qxF -- "$name" <<< "$2" || return 1
  done
}

# fix_sec_attempted_query <tracker_schema> <table[,table...]>
# Prints the tracker query listing "acc|table" pairs already given their one pass. Used only for
# optional tables, where a filing with no such text writes no row and would otherwise stay a gap.
fix_sec_attempted_query() {
  printf '%s' "SELECT accession, tbl FROM $1.fix_sec_attempted WHERE tbl IN ('${2//,/\',\'}')"
}

# fix_sec_drop_absent_sql <absent_pairs>
# Prints the duckdb statements removing those pairs from the gaps(acc, tbl) table.
fix_sec_drop_absent_sql() {
  echo "CREATE TEMP TABLE absent AS SELECT * FROM read_csv('$1', delim = '|', header = false, auto_detect = false,"
  echo "  columns = {'acc': 'VARCHAR', 'tbl': 'VARCHAR'});"
  echo "DELETE FROM gaps WHERE EXISTS"
  echo "  (SELECT 1 FROM absent a WHERE a.acc = gaps.acc AND a.tbl = gaps.tbl);"
}
