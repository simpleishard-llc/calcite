#!/usr/bin/env bash
# release-rule.sh: a window with an unfinished load, with loads that never ran, with failures and no
# decision, with failures and a decision, a clean window, and catalog tables missing from public
# storage. Also the outcome block of run-pool.sh that writes the record the rule reads.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

export RELEASE_RUNS_DIR="$tmp/runs" GOVDATA_R2_SYNC_STATE_DIR="$tmp/state"
W=scheduled-daily-20270101-134400
echo '{"tables":{"s3://b/econ/gdp":{},"s3://b/crime/arrests_by_agency":{}}}' > "$tmp/catalog.json"
reset() { # fresh records; every catalog table published
  rm -rf "$tmp/runs" "$tmp/state"; mkdir -p "$tmp/runs/daily-outcome" "$tmp/runs/release-decision" "$tmp/state"
  echo 1 > "$tmp/state/.closure-verified-econ-gdp"; echo 1 > "$tmp/state/.closure-verified-crime-arrests_by_agency"
}
outcome() { printf '%s\n' "$@" > "$tmp/runs/daily-outcome/$W"; }
rule() { out="$("$HERE/release-rule.sh" "$tmp/catalog.json" 2>&1)"; rc=$?; }
held() { rule; [ "$rc" -eq 1 ] && grep -q "$1" <<<"$out" && ok "$2" || bad "$2: rc=$rc $out"; }
allowed() { rule; [ "$rc" -eq 0 ] && ok "$1" || bad "$1: rc=$rc $out"; }

reset; held "no daily window is recorded" "no recorded window: held"
reset; : > "$tmp/runs/daily-outcome/$W"; held "did not run every load" "unfinished window: held"
echo "known" > "$tmp/runs/release-decision/$W"; held "did not run every load" "unfinished window: a decision does not override"
reset; outcome drained; allowed "clean window: released"
reset; outcome drained "failed worker-fec-daily"; held "no release decision.*worker-fec-daily" "failures without a decision: held"
: > "$tmp/runs/release-decision/$W"; held "no release decision" "an empty decision file is not a decision"
echo "fec: 2028 files not published yet; data intact" > "$tmp/runs/release-decision/$W"; allowed "failures with a decision: released"
reset; outcome drained "failed worker-x-daily"; echo ok > "$tmp/runs/release-decision/scheduled-daily-20261231-134400"
held "no release decision" "a decision for another window does not count"
reset; outcome drained "unrun worker-sec_primary-daily"; held "did not run: worker-sec_primary-daily" "a deferred load: held"
reset; outcome drained; : > "$tmp/runs/daily-outcome/scheduled-daily-20270102-134400"
held "20270102.*did not run every load" "the newest window is the one judged"
reset; outcome drained; rm "$tmp/state/.closure-verified-econ-gdp"; held "not yet published to public storage: econ.gdp" "unpublished catalog table: held"

# run-pool.sh's outcome block, as written
block="$(sed -n '/^if \[ -n "${POOL_OUTCOME_FILE:-}" \]; then$/,/^fi$/p' "$HERE/run-pool.sh")"
[ -n "$block" ] || bad "outcome block not found in run-pool.sh"
got="$(set -u; failed_list=(worker-a); unrun_list=(worker-b); POOL_OUTCOME_FILE="$tmp/o"; eval "$block"; tr '\n' ',' < "$tmp/o")"
[ "$got" = "drained,failed worker-a,unrun worker-b," ] && ok "pool outcome lists failed and unrun loads" || bad "outcome: $got"
got="$(set -u; failed_list=(); unrun_list=(); POOL_OUTCOME_FILE="$tmp/o"; eval "$block"; tr '\n' ',' < "$tmp/o")"
[ "$got" = "drained," ] && ok "clean pool outcome" || bad "clean outcome: $got"
exit $fail
