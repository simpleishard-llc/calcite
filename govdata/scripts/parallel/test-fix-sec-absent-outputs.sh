#!/usr/bin/env bash
# A (filing, table) pair marked absent in the tracker is not a gap; the filing's other pairs are.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$HERE/fix-sec-lib.sh"
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT

gaps() { # $1 = absent pairs file
  { echo "CREATE TEMP TABLE gaps AS SELECT * FROM (VALUES ('A1','financial_line_items'),"
    echo "  ('A1','filing_metadata'), ('A2','financial_line_items')) v(acc, tbl);"
    fix_sec_drop_absent_sql "$1"
    echo "SELECT acc||'|'||tbl FROM gaps ORDER BY 1;"; } | duckdb -noheader -list  -bail
}
printf 'A1|financial_line_items\n' > "$tmp/absent.txt"
[ "$(gaps "$tmp/absent.txt")" = "$(printf 'A1|filing_metadata\nA2|financial_line_items')" ] \
  && ok "only the marked pair is dropped" || bad "wrong pairs after absent filter"
: > "$tmp/none.txt"
out=$(gaps "$tmp/none.txt") && [ "$(printf '%s\n' "$out" | wc -l | tr -d ' ')" = 3 ] \
  && ok "no markers drops nothing" || bad "empty marker list changed the gaps"
exit $fail
