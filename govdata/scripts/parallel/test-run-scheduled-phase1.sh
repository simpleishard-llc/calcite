#!/usr/bin/env bash
# Phase 1 of the pre-daily release (start of a daily window): a failing pre-daily-release.sh or a
# refused CI gate (exit 3) is reported and the window goes on, under the runner's `set -e`.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }
mkdir -p "$tmp/scripts"
# The function and the daily-window call site, run as the runner runs them (set -euo pipefail, a
# plain call): "reached the pool" is only printed when neither of them ends the shell.
{
  echo 'set -euo pipefail'
  echo 'ts() { echo T; }'
  echo "log_error() { echo \"\$*\" >> '$tmp/errors'; }"
  echo "SCRIPT_DIR='$tmp/scripts'"
  sed -n '/^run_pre_daily_release_phase1() {/,/^}/p' "$HERE/run-scheduled.sh"
  echo "window() { local mode=daily window_log='$tmp/w.log'"
  sed -n '/^run_window() {/,/^}/p' "$HERE/run-scheduled.sh" \
    | sed -n '/# Daily windows start on the code merged/,/^  while true; do/p' | sed '$d'
  echo 'echo "reached the pool"; }'
  echo 'window'
} > "$tmp/harness.sh"
grep -q 'run_pre_daily_release_phase1 "$window_log"' "$tmp/harness.sh" \
  && ok "daily window calls phase 1" || bad "daily window does not call phase 1"

run() { # run <exit status of the stub>
  printf '#!/usr/bin/env bash\necho "args:$*"\nexit %s\n' "$1" > "$tmp/scripts/pre-daily-release.sh"
  chmod +x "$tmp/scripts/pre-daily-release.sh"
  : > "$tmp/errors"; : > "$tmp/w.log"
  out="$(bash "$tmp/harness.sh")"; rc=$?
}
reached() { [ "$rc" -eq 0 ] && grep -q "reached the pool" <<<"$out"; }

run 0
reached && [ ! -s "$tmp/errors" ] && grep -qx "args:" "$tmp/w.log" \
  && ok "success: phase 1 (no flag), nothing reported" || bad "success: rc=$rc $(cat "$tmp/errors")"
run 1
reached && grep -q "failed (exit 1)" "$tmp/errors" && grep -q "continuing on the jar already staged" "$tmp/w.log" \
  && ok "failure reported, window continues" || bad "failure: rc=$rc $(cat "$tmp/errors")"
run 128
reached && grep -q "failed (exit 128)" "$tmp/errors" \
  && ok "git fatal status reported, window continues" || bad "git fatal: rc=$rc $(cat "$tmp/errors")"
run 3
reached && grep -q "gate refused" "$tmp/errors" && [ "$(wc -l < "$tmp/errors")" -eq 1 ] \
  && ok "refused gate reported once, window continues" || bad "gate: rc=$rc $(cat "$tmp/errors")"
exit $fail
