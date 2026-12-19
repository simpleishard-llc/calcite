#!/usr/bin/env bash
# An optional table (controls_sections) is audited only on request, reprocessed alone, and each
# filing gets one pass.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$HERE/common.sh"
source "$HERE/fix-sec-lib.sh"
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT

export GOVDATA_PARQUET_DIR="s3://x" GOVDATA_CACHE_DIR="s3://y"
tracker_operand_json() { printf '"tracker": "t"'; }
_sec_bulk_operand_pairs() { :; }

GOVDATA_TABLES=controls_sections \
  generate_sec_reprocess_model sec_primary "0000000001-20-000001" 2020 2020 "$tmp/scoped.json"
python3 -I -c 'import json,sys; o=json.load(open(sys.argv[1]))["schemas"][0]["operand"]
sys.exit(0 if o["enabledTables"]==["controls_sections"] else 1)' "$tmp/scoped.json" \
  && ok "GOVDATA_TABLES scopes the reprocess model" || bad "model not scoped"

(unset GOVDATA_TABLES
 generate_sec_reprocess_model sec_primary "0000000001-20-000001" 2020 2020 "$tmp/all.json")
python3 -I -c 'import json,sys; o=json.load(open(sys.argv[1]))["schemas"][0]["operand"]
sys.exit(1 if "enabledTables" in o else 0)' "$tmp/all.json" \
  && ok "unscoped model writes every table" || bad "unscoped model is scoped"

duckdb -noheader -list > "$tmp/left.txt" <<SQL
CREATE TEMP TABLE gaps AS SELECT * FROM (VALUES ('A1','controls_sections'),('A2','controls_sections')) v(acc, tbl);
COPY (SELECT 'A1', 'controls_sections') TO '$tmp/done.txt' (HEADER false, DELIMITER '|');
$(fix_sec_drop_absent_sql "$tmp/done.txt")
SELECT acc FROM gaps;
SQL
[ "$(tail -1 "$tmp/left.txt")" = A2 ] && ok "an attempted filing is not offered again" || bad "attempted filing offered"

grep -q '"10-Q:controls_sections,financial_statement_notes,risk_factor_sections"' "$HERE/fix-sec.sh" \
  && ok "the section tables are auditable" || bad "not in the optional matrix"

allowed=$'controls_sections\nfinancial_statement_notes'
fix_sec_all_listed "controls_sections,financial_statement_notes" "$allowed" \
  && ! fix_sec_all_listed "controls_sections,mda_sections" "$allowed" \
  && ! fix_sec_all_listed "" "$allowed" \
  && ok "a table list is optional only when every name is" || bad "table list check"

q=$(fix_sec_attempted_query s "a,b")
[[ "$q" == *"tbl IN ('a','b')" ]] && ok "attempted list covers each named table" || bad "attempted query: $q"
exit $fail
