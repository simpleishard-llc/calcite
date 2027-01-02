#!/usr/bin/env bash
# Tests pre-daily-release.sh's rerun-once CI gate in a scratch repository with a
# stubbed gh. A run whose failed jobs died resolving a plugin, never got a runner, or timed out, is rerun
# exactly once and waited for; any other failure, a second red, a failing rerun or log read, and --dry-run refuse without a rerun
# (or without a second one). A rerun that GitHub still reports as the old failed attempt is waited
# for, within a bound.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

FAILED='{"status":"completed","conclusion":"failure","url":"http://ci/runs/101","createdAt":"2026-11-18T00:00:00Z"}'
GREEN='{"status":"completed","conclusion":"success","url":"http://ci/runs/101","createdAt":"2026-11-18T00:00:00Z"}'
RUNNING='{"status":"in_progress","conclusion":"","url":"http://ci/runs/101","createdAt":"2026-11-18T00:00:00Z"}'
SETUP_LOG="Plugin [id: 'com.github.autostyle', version: '3.0'] was not found: could not resolve plugin artifact 'com.github.autostyle:com.github.autostyle.gradle.plugin:3.0'"

OK_JOB='{"name":"linux","conclusion":"success","steps":[{"name":"s"}]}'
SKIP_JOB='{"name":"skip","conclusion":"skipped","steps":[]}'
FAILED_JOB='{"name":"win","conclusion":"failure","steps":[{"name":"s"}]}'
NEVER_JOB='{"name":"mac","conclusion":"cancelled","steps":[]}'
STARTED_JOB='{"name":"mac","conclusion":"cancelled","steps":[{"name":"s"}]}'
# hung <minutes> [name]: an ErrorProne job cancelled after running that long
hung() { echo "{\"name\":\"${2:-ErrorProne (JDK 11, latest Guava)}\",\"conclusion\":\"cancelled\",\"steps\":[{\"name\":\"s\"}],\"startedAt\":\"2026-12-18T21:00:00Z\",\"completedAt\":\"$(date -u -d "2026-12-18T21:00:00Z + $1 minutes" +%Y-%m-%dT%H:%M:%SZ)\"}"; }
CANCELLED='{"status":"completed","conclusion":"cancelled","url":"http://ci/runs/101","createdAt":"2026-11-18T00:00:00Z"}'
jobs() { local IFS=,; echo "{\"jobs\":[$*]}" > "$tmp/jobs.json"; }

setup() { # fresh scratch repo + bare origin; gh answers run list from a queue of JSON files
  rm -rf "$tmp/w" "$tmp/origin.git" "$tmp/bin" "$tmp/q"
  git init -q --bare "$tmp/origin.git"
  mkdir -p "$tmp/w/govdata/scripts/parallel" "$tmp/w/govdata/src/main/java" "$tmp/bin" "$tmp/q"
  cd "$tmp/w"; git init -q -b main .; git config user.email t@t; git config user.name t
  cp "$HERE/pre-daily-release.sh" "$HERE/release-rule.sh" govdata/scripts/parallel/
  # a met release rule: a finished clean daily and a published catalog table
  export RELEASE_RUNS_DIR="$tmp/runs" GOVDATA_R2_SYNC_STATE_DIR="$tmp/state"
  rm -rf "$tmp/runs" "$tmp/state"; mkdir -p "$tmp/runs/daily-outcome" "$tmp/state" govdata/src/main/resources/duckdb/seed
  echo drained > "$tmp/runs/daily-outcome/scheduled-daily-20270101-000000"
  echo 1 > "$tmp/state/.closure-verified-econ-gdp"
  echo '{"tables":{"s3://b/econ/gdp":{}}}' > govdata/src/main/resources/duckdb/seed/iceberg-schema-cache.json
  mkdir -p .github/workflows; cp "$HERE/../../../.github/workflows/main.yml" .github/workflows/
  cat > gradlew <<G
#!/usr/bin/env bash
mkdir -p govdata/build/libs
python3 -c "import zipfile;zipfile.ZipFile('govdata/build/libs/sih-govdata-1-SNAPSHOT.jar','w').writestr('x','y')"
G
  chmod +x gradlew
  echo x > govdata/src/main/java/A.java
  git add -A; git commit -qm base; git remote add origin "$tmp/origin.git"; git push -q origin main
  git tag engine-v0.1.0; git push -q origin --tags
  : > "$tmp/gh.log"; rm -f "$tmp/rerun-fail" "$tmp/log-fail" "$tmp/net-fail" "$tmp/dns-fail" "$tmp/hard-fail" "$tmp/rate-fail" "$tmp/core-limit" "$tmp/stale-fail" "$tmp/miss-fail"
  echo "$SETUP_LOG" > "$tmp/failed.log"
  jobs "$FAILED_JOB"
  # run list pops the first queued file while more than one remains, then keeps returning the last
  cat > "$tmp/bin/gh" <<G
#!/usr/bin/env bash
echo "\$*" >> "$tmp/gh.log"
case "\${1:-} \${2:-}" in
  "run list")
    if [ -s "$tmp/net-fail" ]; then c=\$(cat "$tmp/net-fail"); echo \$((c-1)) > "$tmp/net-fail"; [ "\$c" -gt 0 ] && { echo "Get \"https://api.github.com/x\": dial tcp 140.82.114.5:443: connect: network is unreachable" >&2; exit 1; }; fi
    if [ -s "$tmp/dns-fail" ]; then c=\$(cat "$tmp/dns-fail"); echo \$((c-1)) > "$tmp/dns-fail"; [ "\$c" -gt 0 ] && { printf '%s\\n' "error connecting to api.github.com" "check your internet connection or https://githubstatus.com" >&2; exit 1; }; fi
    if [ -s "$tmp/rate-fail" ]; then c=\$(cat "$tmp/rate-fail"); echo \$((c-1)) > "$tmp/rate-fail"; [ "\$c" -gt 0 ] && { cat "$tmp/rate-msg" >&2; exit 1; }; fi
    if [ -s "$tmp/stale-fail" ]; then c=\$(cat "$tmp/stale-fail"); echo \$((c-1)) > "$tmp/stale-fail"; [ "\$c" -gt 0 ] && { echo "gh (status cache): status stale since 2026-12-04T22:10:00Z (older than 600s; is the poller running? see /x/poller.log)" >&2; exit 4; }; fi
    if [ -s "$tmp/miss-fail" ]; then c=\$(cat "$tmp/miss-fail"); echo \$((c-1)) > "$tmp/miss-fail"; [ "\$c" -gt 0 ] && { echo "status not in the cache yet (runs); the poller did not deliver it within 90s, see /x/poller.log" >&2; exit 1; }; fi
    [ -e "$tmp/hard-fail" ] && { echo "HTTP 401: Bad credentials" >&2; exit 1; }
    f=\$(ls "$tmp/q" | head -1); n=\$(ls "$tmp/q" | wc -l)
    cat "$tmp/q/\$f"; [ "\$n" -gt 1 ] && rm "$tmp/q/\$f"; exit 0 ;;
  "api rate_limit") [ -e "$tmp/core-limit" ] || { echo "HTTP 502" >&2; exit 1; }; read -r rem in_secs < "$tmp/core-limit"; echo "\$rem \$(( \$(date +%s) + in_secs ))" ;;
  "run view")
    case "\$*" in *"--json jobs"*) cat "$tmp/jobs.json"; exit 0 ;; esac
    [ -e "$tmp/log-fail" ] && { echo "HTTP 404: BlobNotFound" >&2; exit 1; }; cat "$tmp/failed.log" ;;
  "run rerun") [ -e "$tmp/rerun-fail" ] && { echo "HTTP 403" >&2; exit 1; }; exit 0 ;;
esac
G
  chmod +x "$tmp/bin/gh"
}
queue() { local i=0 j; rm -f "$tmp/q"/*; for j in "$@"; do i=$((i+1)); echo "[$j]" > "$tmp/q/$(printf %02d $i)"; done; }
run() { (cd "$tmp/w" && CI_WAIT_SECS="${WAIT:-20}" CI_NONE_GRACE_SECS=0 CI_POLL_SECS=1 CI_RERUN_SETTLE_SECS=1 CI_RERUN_START_SECS="${START:-3}" \
  PATH="$tmp/bin:$PATH" bash govdata/scripts/parallel/pre-daily-release.sh "$@") > "$tmp/out.log" 2>&1; echo $? > "$tmp/rc"; }
reruns() { grep -c "^run rerun" "$tmp/gh.log"; }
staged() { [ -e "$tmp/w/govdata/build/libs/sih-govdata.jar" ]; }

# 1. setup-only failure, rerun goes green: rerun exactly once, gate passes, jar staged
setup; queue "$FAILED" "$RUNNING" "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && [ "$(reruns)" -eq 1 ] && staged && grep -q "reran the failed jobs once" "$tmp/out.log" \
  && ok "setup failure: rerun once, green, staged" || bad "setup failure green: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -4 "$tmp/out.log")"

# 2. compile/test failure: not rerun, refuses
setup; echo "error: cannot find symbol" > "$tmp/failed.log"; queue "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && [ "$(reruns)" -eq 0 ] && ! staged && grep -q "CI not green" "$tmp/out.log" \
  && ok "code failure: no rerun, refused" || bad "code failure: rc=$(cat "$tmp/rc") reruns=$(reruns)"

# 3. second red after the one rerun: refuses, no second rerun
setup; queue "$FAILED" "$RUNNING" "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && [ "$(reruns)" -eq 1 ] && ! staged && grep -q "CI not green" "$tmp/out.log" \
  && ok "second red: refused after one rerun" || bad "second red: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -3 "$tmp/out.log")"

# 4. gh run rerun fails: refuses with the normal reason and an ERROR line
setup; touch "$tmp/rerun-fail"; queue "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && ! staged && grep -q "ERROR: CI gate: gh run rerun failed" "$tmp/out.log" && grep -q "CI not green" "$tmp/out.log" \
  && ok "rerun fails: logged and refused" || bad "rerun fails: rc=$(cat "$tmp/rc") $(tail -3 "$tmp/out.log")"

# 5. gh run view --log-failed fails: refuses, no rerun
setup; touch "$tmp/log-fail"; queue "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && [ "$(reruns)" -eq 0 ] && ! staged && grep -q "CI not green" "$tmp/out.log" \
  && ok "log read fails: no rerun, refused" || bad "log read fails: rc=$(cat "$tmp/rc") reruns=$(reruns)"

# 6. --dry-run never reruns
setup; queue "$FAILED"; run --dry-run
[ "$(reruns)" -eq 0 ] && ! staged && ok "--dry-run: no rerun" || bad "--dry-run: reruns=$(reruns)"

# 7. state race: GitHub still reports the old failed attempt for a while after the rerun, then runs and goes green
setup; queue "$FAILED" "$FAILED" "$FAILED" "$RUNNING" "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && [ "$(reruns)" -eq 1 ] && staged && grep -q "still reports the failed attempt" "$tmp/out.log" \
  && ok "stale attempt after rerun: gate waits, then green" || bad "stale attempt: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -5 "$tmp/out.log")"

# 8. the rerun never starts: bounded wait, then refuses with its own reason
setup; queue "$FAILED"; START=2 run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && [ "$(reruns)" -eq 1 ] && ! staged && grep -q "did not start within 2s" "$tmp/out.log" \
  && ok "rerun never starts: bounded wait, refused" || bad "rerun never starts: rc=$(cat "$tmp/rc") $(tail -3 "$tmp/out.log")"

# 9. two transport failures, then a green run: retried, gate passes
setup; echo 2 > "$tmp/net-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'transport error reading CI' "$tmp/out.log")" -eq 2 ] \
  && ok "transport errors retried, then green" || bad "transport retry: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 10. transport error that never clears: aborts only once the wait budget is spent
setup; echo 1000 > "$tmp/net-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && ! staged && grep -q "transport error persisted" "$tmp/out.log" \
  && ok "persistent transport error: refused after budget" || bad "persistent transport: rc=$(cat "$tmp/rc") $(tail -3 "$tmp/out.log")"

# 11. non-transport read error (auth) aborts at once, no retry
setup; touch "$tmp/hard-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -ne 0 ] && ! staged && ! grep -q "transport error reading CI" "$tmp/out.log" \
  && ok "non-transport error: no retry" || bad "hard error: rc=$(cat "$tmp/rc") $(tail -3 "$tmp/out.log")"

# 12. gh's own message for a failed host lookup is a transport error: retried, then green
setup; echo 2 > "$tmp/dns-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'transport error reading CI' "$tmp/out.log")" -eq 2 ] \
  && ok "gh connection error retried, then green" || bad "gh connection error: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

PRIMARY="HTTP 403: API rate limit exceeded for user ID 1. (https://api.github.com/repos/o/r/actions/workflows/main.yml)"
SECONDARY="HTTP 403: You have exceeded a secondary rate limit. (https://api.github.com/repos/o/r/actions/runs)"

# 13. exhausted core limit resetting inside the budget: one wait to the reset time, then green
setup; echo "$PRIMARY" > "$tmp/rate-msg"; echo 1 > "$tmp/rate-fail"; echo "0 4" > "$tmp/core-limit"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'rate limit reading CI' "$tmp/out.log")" -eq 1 ] && grep -qE 'retrying in [2-5]s' "$tmp/out.log" \
  && ok "rate limit: waited to reset, then green" || bad "rate limit reset: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 14. reset beyond the wait budget: refuses at once, saying so
setup; echo "$PRIMARY" > "$tmp/rate-msg"; echo 1000 > "$tmp/rate-fail"; echo "0 3600" > "$tmp/core-limit"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 3 ] && ! staged && ! grep -q "rate limit reading CI" "$tmp/out.log" && grep -q "is beyond the wait budget" "$tmp/out.log" \
  && ok "rate limit beyond budget: refused" || bad "rate limit beyond budget: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 15. secondary limit (quota left): retried on the poll interval, then green
setup; echo "$SECONDARY" > "$tmp/rate-msg"; echo 2 > "$tmp/rate-fail"; echo "4000 3600" > "$tmp/core-limit"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'rate limit reading CI.*retrying in 1s' "$tmp/out.log")" -eq 2 ] \
  && ok "secondary rate limit retried, then green" || bad "secondary rate limit: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 16. rate_limit itself unreadable and the limit never lifts: aborts only once the budget is spent
setup; echo "$PRIMARY" > "$tmp/rate-msg"; echo 1000 > "$tmp/rate-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 3 ] && ! staged && grep -q "20s of 20s waited" "$tmp/out.log" \
  && ok "persistent rate limit: refused after budget" || bad "persistent rate limit: rc=$(cat "$tmp/rc") $(tail -3 "$tmp/out.log")"

# 17. gh reporting stale status after an outage is a transport error: retried, then green
setup; echo 2 > "$tmp/stale-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'transport error reading CI' "$tmp/out.log")" -eq 2 ] \
  && ok "stale status cache retried, then green" || bad "stale cache: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 18. gh reporting status not delivered yet is retried the same way
setup; echo 2 > "$tmp/miss-fail"; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && [ "$(grep -c 'transport error reading CI' "$tmp/out.log")" -eq 2 ] \
  && ok "undelivered cache item retried, then green" || bad "undelivered item: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 19. jobs that never got a runner (no log to read): rerun once, green, staged
setup; touch "$tmp/log-fail"; jobs "$OK_JOB" "$SKIP_JOB" "$NEVER_JOB"; queue "$FAILED" "$RUNNING" "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && [ "$(reruns)" -eq 1 ] && staged && grep -q "no runner); reran the failed jobs once" "$tmp/out.log" \
  && ok "never-acquired job: rerun once, green, staged" || bad "never-acquired job: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -4 "$tmp/out.log")"

# 20. a job cancelled after it started is not rerun
setup; touch "$tmp/log-fail"; jobs "$OK_JOB" "$STARTED_JOB"; queue "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -eq 3 ] && [ "$(reruns)" -eq 0 ] && ! staged \
  && ok "job cancelled mid-run: no rerun, refused" || bad "job cancelled mid-run: rc=$(cat "$tmp/rc") reruns=$(reruns)"

# 21. a real failure beside a never-acquired job is not rerun
setup; echo "error: cannot find symbol" > "$tmp/failed.log"; jobs "$FAILED_JOB" "$NEVER_JOB"; queue "$FAILED"; run --build-only
[ "$(cat "$tmp/rc")" -eq 3 ] && [ "$(reruns)" -eq 0 ] && ! staged \
  && ok "real failure with never-acquired job: no rerun, refused" || bad "mixed failure: rc=$(cat "$tmp/rc") reruns=$(reruns)"

# 22. the rerun gets a fresh wait budget: both attempts together outlast one budget
setup; touch "$tmp/log-fail"; jobs "$NEVER_JOB"
queue "$RUNNING" "$RUNNING" "$RUNNING" "$RUNNING" "$FAILED" "$RUNNING" "$RUNNING" "$RUNNING" "$RUNNING" "$GREEN"; WAIT=7 run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && [ "$(reruns)" -eq 1 ] && staged \
  && ok "rerun has its own wait budget" || bad "rerun wait budget: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -4 "$tmp/out.log")"

# 23. 100 automated commits after the newest code commit do not hide it from the gate
setup; cd "$tmp/w"; echo y >> govdata/src/main/java/A.java; git commit -qam "fix(govdata): a code change"
for i in $(seq 1 100); do mkdir -p said-and-checked-results; echo "$i" > said-and-checked-results/r.txt; git add said-and-checked-results; git commit -qm "feat(said-and-checked): 2026-12-20, $i statements"; done
git push -q origin main; queue "$GREEN"; run --build-only
[ "$(cat "$tmp/rc")" -eq 0 ] && staged && grep -q "newest code commit .* is 100 commit(s) behind" "$tmp/out.log" \
  && ok "code commit 100 automated commits back is found" || bad "deep code commit: rc=$(cat "$tmp/rc") $(tail -5 "$tmp/out.log")"

# 24. a job stopped at its timeout beside a never-acquired job: rerun once, green, staged, for a
# run GitHub reports as failed or as cancelled
for first in "$FAILED" "$CANCELLED"; do
  setup; touch "$tmp/log-fail"; jobs "$OK_JOB" "$NEVER_JOB" "$(hung 31)"; queue "$first" "$RUNNING" "$GREEN"; run --build-only
  [ "$(cat "$tmp/rc")" -eq 0 ] && [ "$(reruns)" -eq 1 ] && staged && grep -q "stopped at their timeout: ErrorProne" "$tmp/out.log" \
    && ok "timed-out job: rerun once, green, staged" || bad "timed-out job: rc=$(cat "$tmp/rc") reruns=$(reruns) $(tail -4 "$tmp/out.log")"
done

# 25. cancelled sooner than the timeout, or an unknown job name: not rerun
for job in "$(hung 12)" "$(hung 400 "no such job")"; do
  setup; touch "$tmp/log-fail"; jobs "$OK_JOB" "$job"; queue "$CANCELLED"; run --build-only
  [ "$(cat "$tmp/rc")" -eq 3 ] && [ "$(reruns)" -eq 0 ] && ! staged \
    && ok "cancelled within timeout: no rerun, refused" || bad "cancelled within timeout: rc=$(cat "$tmp/rc") reruns=$(reruns)"
done

# 26. a cancelled run whose jobs only never started (cancelled by hand or by a newer push): not rerun
setup; touch "$tmp/log-fail"; jobs "$OK_JOB" "$NEVER_JOB"; queue "$CANCELLED"; run --build-only
[ "$(cat "$tmp/rc")" -eq 3 ] && [ "$(reruns)" -eq 0 ] && ! staged \
  && ok "cancelled run, nothing timed out: no rerun" || bad "cancelled never-ran: rc=$(cat "$tmp/rc") reruns=$(reruns)"

exit $fail
