#!/usr/bin/env bash
# run_window: the Wikidata dump download is launched only after the daily pool has ended, before the
# historical fill and before the daily window's embedding, and never by a historical window.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

step() { echo "$1" >> "$tmp/calls"; }
ts() { echo "T"; }
fmt_epoch() { echo "T"; }
private_log() { :; }
log_error() { :; }
mark_daily_busy() { :; }
clear_daily_busy() { :; }
record_historical_conclusion() { :; }
prepare_sec_submissions_bulk() { :; }
prepare_sec_submissions_bulk_daily() { :; }
run_pre_daily_release_phase1() { :; }
run_pre_daily_release_phase2() { :; }
run_x_schema_if_needed() { :; }
run_continuous_embedding_if_historical_done() { :; }
run_orphan_dryrun_check() { :; }
run_daily_window_embedding() { step embed; }
run_wikidata_dump_fetch() { step fetch; }
eval "$(sed -n '/^run_window() {/,/^}/p' "$HERE/run-scheduled.sh")"

SCRIPT_DIR="$tmp"
printf '#!/usr/bin/env bash\necho "pool ${@: -1}" >> "%s/calls"\necho "${POOL_OUTCOME_FILE:+records}" >> "%s/outcome-env"\n[ -z "${POOL_OUTCOME_FILE:-}" ] || echo drained > "$POOL_OUTCOME_FILE"\nexit "$(cat "%s/rc")"\n' "$tmp" "$tmp" "$tmp" \
  > "$tmp/run-pool.sh"
chmod +x "$tmp/run-pool.sh"
LOG_DIR="$tmp" TIMEOUT_CMD=timeout WINDOW_SECS=3600 WEEKEND_WINDOW_SECS=3600
POOL_MAX_WORKERS=1 POOL_STALL_SECS=3600 MAX_POOL_RESTARTS=1 RESTART_DELAY=0 FORCE=false

run() { : > "$tmp/calls"; echo "$1" > "$tmp/rc"; shift; run_window "$@" >/dev/null; tr '\n' ',' < "$tmp/calls"; }

got="$(run 0 daily historical)"
[[ "$got" == "pool daily,fetch,pool historical,"* ]] \
  && ok "daily finished early: fetch after the daily pool, before the fill" || bad "calls: $got"
got="$(run 124 daily historical)"
[ "$got" = "pool daily,fetch,embed," ] \
  && ok "daily cut off by the window: fetch after the pool" || bad "calls: $got"
got="$(run 0 historical)"
[ "$got" = "pool historical," ] \
  && ok "a historical window launches no fetch" || bad "calls: $got"
# only the daily pool records the outcome release-rule.sh reads; the fill mode leaves it alone
rm -rf "$tmp/daily-outcome"; : > "$tmp/outcome-env"; run 0 daily historical >/dev/null
[ "$(tr '\n' ',' < "$tmp/outcome-env")" = "records,," ] && [ "$(cat "$tmp"/daily-outcome/*)" = drained ] \
  && ok "the daily pool records its outcome, the fill does not" || bad "outcome: $(tr '\n' ',' < "$tmp/outcome-env")"
exit $fail
