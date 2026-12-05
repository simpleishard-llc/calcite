#!/bin/bash
# Regression test: a budget file that is empty, partial or gone at the moment the pool reads it must
# not exit the pool, and every writer must replace the file by rename so a reader never sees it
# truncated. Uses the REAL functions from run-pool.sh (extracted, run under the pool's shell
# options).   Usage: test-pool-budget-read.sh [run-pool.sh path]
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="${1:-$HERE/run-pool.sh}"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
fail=0; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT

extract() { awk -v fn="$1" '$0 ~ "^"fn"\\(\\) \\{" {p=1} p {print} p && /^}/ {exit}' "$SRC"; }
{ echo 'set -euo pipefail'
  echo 'log_info() { :; }'
  extract write_budget_file; extract read_budget_value; extract refresh_budget; } > "$T/fns.sh"
for fn in write_budget_file read_budget_value refresh_budget; do
  grep -q "^$fn()" "$T/fns.sh" || { echo "FAIL: could not extract $fn from $SRC"; exit 1; }
done

# check <name> <file contents, or "absent"> <expected "reserve workers budget">
check() {
  rm -f "$T/pool-budget.conf"
  [ "$2" = absent ] || printf '%b' "$2" > "$T/pool-budget.conf"
  local got
  got=$(bash -c 'source "$1/fns.sh"; BUDGET_FILE="$1/pool-budget.conf"
    OS_RESERVE_MB=1500; MAX_WORKERS=9; total_mem_mb=10000; budget_mb=8500
    refresh_budget
    echo "$OS_RESERVE_MB $MAX_WORKERS $budget_mb"' _ "$T" 2>&1)
  local rc=$?
  if [ "$rc" = 0 ] && [ "$got" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: exit=$rc got='$got' (wanted '$3')"; fail=1; fi
}

check "valid file is applied"            'RESERVE_MB=2000\nMAX_WORKERS=4\n' "2000 4 8000"
check "empty file keeps current values"  ''                                 "1500 9 8500"
check "only the first line written"      'RESERVE_MB=2000\n'                "2000 9 8000"
check "only the cap present"             'MAX_WORKERS=4\n'                  "1500 4 8500"
check "non-numeric values are ignored"   'RESERVE_MB=x\nMAX_WORKERS=\n'     "1500 9 8500"
check "absent file keeps current values" absent                             "1500 9 8500"

# the file disappearing between the existence test and the read must not fail the read
if bash -c 'source "$1/fns.sh"; BUDGET_FILE="$1/gone"; v=$(read_budget_value MAX_WORKERS); [ -z "$v" ]' _ "$T"; then
  echo "ok   reading a vanished file returns nothing and succeeds"
else echo "FAIL reading a vanished file"; fail=1; fi

direct=$(grep -nE '> *"\$(POOL_)?BUDGET_FILE"' "$SRC" "$HERE/../x-schema.sh" "$HERE/../vss-local.sh")
if [ -z "$direct" ]; then echo "ok   no writer truncates the budget file in place"
else echo "FAIL in-place writes:"; echo "$direct"; fail=1; fi
exit $fail
