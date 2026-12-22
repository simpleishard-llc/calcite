#!/usr/bin/env bash
# prepare_sec_submissions_bulk (historical window): a failed submissions.zip fetch is retried with
# backoff and never lets the pool start without the zip; a successful retry exports the zip path.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

mkdir -p "$tmp/scripts/parallel" "$tmp/bulk"
SCRIPT_DIR="$tmp/scripts/parallel"
ts() { echo "T"; }
log_error() { echo "ERROR: $*" >> "$tmp/errors"; }
SUBMISSIONS_BULK_DIR="$tmp/bulk"
SUBMISSIONS_RETRY_MIN_SECS=1
SUBMISSIONS_RETRY_MAX_SECS=1
. "$HERE/../sec-cooldown.sh"
GOVDATA_TMPDIR="$tmp"; sec_cooldown_init
eval "$(sed -n '/^prepare_sec_submissions_bulk() {/,/^}/p' "$HERE/run-scheduled.sh")"

# fetch script: fails until the counter file reaches $tmp/succeed_after calls, then writes the zip
cat > "$tmp/scripts/fetch-submissions-bulk.sh" <<EOS
#!/usr/bin/env bash
n=\$(( \$(cat "$tmp/n" 2>/dev/null || echo 0) + 1 )); echo \$n > "$tmp/n"
if [ \$n -gt \$(cat "$tmp/succeed_after") ]; then : > "\$1/submissions.zip"; exit 0; fi
echo "curl: (6) Could not resolve host: www.sec.gov" >&2; exit 1
EOS
chmod +x "$tmp/scripts/fetch-submissions-bulk.sh"

# 1. never succeeds: returns 1 before the window ends, no zip exported, error reported
echo 1000 > "$tmp/succeed_after"; rm -f "$tmp/n"; : > "$tmp/errors"; : > "$tmp/w.log"
export SEC_BULK_SUBMISSIONS_ZIP=stale
prepare_sec_submissions_bulk "$tmp/w.log" $(( $(date +%s) + 4 )); rc=$?
[ "$rc" -eq 1 ] && ok "a failing fetch returns 1 (pool must not start)" || bad "rc=$rc"
[ -z "${SEC_BULK_SUBMISSIONS_ZIP:-}" ] && ok "no zip path exported after failure" || bad "zip var still set"
[ "$(cat "$tmp/n")" -ge 2 ] && ok "the fetch was retried ($(cat "$tmp/n") attempts)" || bad "not retried"
grep -q "pool not started" "$tmp/w.log" && grep -q "ERROR" "$tmp/errors" && ok "failure logged" || bad "failure not logged"

# 2. fails twice then succeeds: returns 0 and exports the zip
echo 2 > "$tmp/succeed_after"; rm -f "$tmp/n" "$tmp/bulk/submissions.zip"
prepare_sec_submissions_bulk "$tmp/w.log" $(( $(date +%s) + 60 )); rc=$?
[ "$rc" -eq 0 ] && [ "$SEC_BULK_SUBMISSIONS_ZIP" = "$tmp/bulk/submissions.zip" ] \
  && ok "retry succeeds and exports the zip" || bad "rc=$rc zip=${SEC_BULK_SUBMISSIONS_ZIP:-}"

# 4. historical with an existing zip: reused, the fetch script is not called
echo 0 > "$tmp/succeed_after"; rm -f "$tmp/n"; : > "$tmp/bulk/submissions.zip"; unset SEC_BULK_SUBMISSIONS_ZIP
: > "$tmp/w.log"
prepare_sec_submissions_bulk "$tmp/w.log" $(( $(date +%s) + 60 )); rc=$?
[ "$rc" -eq 0 ] && [ "$SEC_BULK_SUBMISSIONS_ZIP" = "$tmp/bulk/submissions.zip" ] && [ ! -e "$tmp/n" ] \
  && ok "existing zip reused with no fetch call" || bad "reuse: rc=$rc fetch calls=$(cat "$tmp/n" 2>/dev/null)"
grep -q "reused existing" "$tmp/w.log" && ok "reuse path logged" || bad "reuse not logged"

# 5. historical with no zip: fetches
rm -f "$tmp/n" "$tmp/bulk/submissions.zip"; unset SEC_BULK_SUBMISSIONS_ZIP; : > "$tmp/w.log"
prepare_sec_submissions_bulk "$tmp/w.log" $(( $(date +%s) + 60 )); rc=$?
[ "$rc" -eq 0 ] && [ "$(cat "$tmp/n")" -eq 1 ] && grep -q "fetched" "$tmp/w.log" \
  && ok "no zip on disk: fetched and logged" || bad "fetch path: rc=$rc"

# 6. daily: a fresh zip is reused with no fetch; a stale zip is refreshed, and kept when the refresh fails
eval "$(sed -n '/^prepare_sec_submissions_bulk_daily() {/,/^}/p' "$HERE/run-scheduled.sh")"
SUBMISSIONS_DAILY_MAX_AGE_MIN=720
echo 0 > "$tmp/succeed_after"; rm -f "$tmp/n"; : > "$tmp/bulk/submissions.zip"; unset SEC_BULK_SUBMISSIONS_ZIP; : > "$tmp/w.log"
prepare_sec_submissions_bulk_daily "$tmp/w.log"
[ "$SEC_BULK_SUBMISSIONS_ZIP" = "$tmp/bulk/submissions.zip" ] && [ ! -e "$tmp/n" ] \
  && ok "daily: fresh zip reused, no fetch" || bad "daily fresh: zip=${SEC_BULK_SUBMISSIONS_ZIP:-} fetches=$(cat "$tmp/n" 2>/dev/null)"
touch -d '2 days ago' "$tmp/bulk/submissions.zip"; rm -f "$tmp/n"; echo 1000 > "$tmp/succeed_after"; : > "$tmp/w.log"; : > "$tmp/errors"
unset SEC_BULK_SUBMISSIONS_ZIP
prepare_sec_submissions_bulk_daily "$tmp/w.log"
[ "$(cat "$tmp/n")" -eq 1 ] && [ "$SEC_BULK_SUBMISSIONS_ZIP" = "$tmp/bulk/submissions.zip" ] && grep -q "refresh rc=1" "$tmp/w.log" \
  && ok "daily: stale zip refreshed once; refresh failure keeps the old zip and is logged" || bad "daily stale: n=$(cat "$tmp/n")"
rm -f "$tmp/n" "$tmp/bulk/submissions.zip"; unset SEC_BULK_SUBMISSIONS_ZIP; : > "$tmp/w.log"
prepare_sec_submissions_bulk_daily "$tmp/w.log"
[ -z "${SEC_BULK_SUBMISSIONS_ZIP:-}" ] && grep -q "WARNING" "$tmp/errors" \
  && ok "daily: no zip and failed fetch exports nothing and reports it" || bad "daily none"
sed -n '/^    else$/,/^    fi$/p' "$HERE/run-scheduled.sh" | grep -q prepare_sec_submissions_bulk_daily \
  && ok "daily branch calls the daily preparation" || bad "daily branch does not call it"

# 3. the run_window call site must stop (not launch the pool) when preparation fails
grep -q 'prepare_sec_submissions_bulk "\$window_log" "\$window_end" || break' "$HERE/run-scheduled.sh" \
  && ok "run_window breaks out before run-pool.sh on failure" || bad "call site does not gate the pool"
exit $fail
