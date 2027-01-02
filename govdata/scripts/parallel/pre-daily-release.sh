#!/usr/bin/env bash
#
# pre-daily-release.sh — the pre-daily push, CI gate, jar build, seed and release, in two phases.
#
#   Phase 1 (default, window start): push main, CI gate, build and stage the jar, so the daily ETL
#     runs the code merged since the last window. No seed, no release: a seed rebuild fails whenever
#     a merged schema change adds a table that has no data yet (the seed catalog is discovered from
#     the lake), and a slow gate must not hold the ETL back for that. The ETL does not need the seed.
#   Phase 2 (--release, run by run-scheduled.sh after the daily pool, fill and x-schema have
#     finished): the seed check and rebuild, the push, the CI gate, the engine release and a staged
#     jar for the next window. The release happens once, here, never per PR.
#
#   1. commit   nothing is committed here. Fixes reach main through fix-branch.sh (after DQ);
#               tracked changes still uncommitted in the shared tree are somebody's edit in
#               progress, so they are reported and left out of the release and the jar.
#   2. push     origin main (kenstott/calcite), only as a fast-forward.
#   2b. seed    (phase 2 only) build-seed.sh --check says whether a schema MODEL changed since the committed DuckDB
#               seed (exit 10: no, and nothing below happens). If so: build a jar from HEAD,
#               regenerate the seed with it, commit the seed files and push, so the release and
#               the jar below carry the new seed. A failed seed rebuild is reported and the
#               release continues on the committed seed; the failed build's full output is kept
#               in runs/pre-daily-seed-<timestamp>.log. Seed generation uses the jar phase 1
#               staged when that jar is built from HEAD, else a jar built from HEAD. The tables
#               build-seed.sh reports as FAILED (for example no data yet) are logged by name.
#   2c. CI gate the release and the staged jar ship only code whose CI is green. A code commit is
#               one that is not an auto-generated seed or coverage-metadata commit and that changes
#               some path main.yml does not ignore on push (its push paths-ignore, read from
#               origin/main). The gate judges what was pushed (a commit made locally after the push
#               has no run and is never waited for, and a code commit not on origin/main is
#               refused): the newest commit that differs from origin/main only in ignored paths and
#               has a "CI" workflow run (main.yml) on kenstott/calcite. That run must be completed
#               with conclusion success. A run
#               still queued or in progress is waited for (CI_WAIT_SECS, default 3 h; a head with
#               no run yet gets CI_NONE_GRACE_SECS, default 5 min). A run that failed only while
#               resolving a dependency or plugin, or only because jobs never got a runner (cancelled
#               with no steps) or were stopped at their timeout-minutes, is rerun once (failed jobs)
#               and waited for again, with a fresh CI_WAIT_SECS. A poll that hits a
#               transport error or a GitHub rate limit is retried within the same wait budget (an exhausted
#               hourly limit is waited out to its reset time). A cancelled, failed or missing
#               run, a timeout, or a run that cannot be read, is not green: nothing is released or
#               staged, the reason (sha, run state, URL) is logged and the script exits 1, so the
#               window continues on the jar already staged. The log then says the shared jar is
#               stale and by how many code commits, and the exit status is 3. The seed rebuild and its push above
#               are not gated. --dry-run prints the decision and never waits. If origin/main moved
#               during the seed rebuild with ignored paths only, it is merged and the seed pushed;
#               if it moved with anything else, nothing is released.
#   3. release  (phase 2 only) engine-v<next patch> on kenstott/calcite when code changed since the last tag
#               AND we're about to build a fresh jar for this head_sha (step 4's own gate) —
#               a release always accompanies the build it corresponds to, not a wall-clock timer.
#               The release is cut only when release-rule.sh allows it (daily finished, failures
#               decided, catalog tables published). Otherwise its reasons are logged, no tag or
#               release is made, the jar is still staged, and the exit status is 4.
#   4. build    shadowJar from a clean checkout of HEAD, staged over the shared sih-govdata.jar
#               by atomic rename (JVMs that already loaded classes from the old file keep them).
#
# Usage: pre-daily-release.sh [--dry-run] [--build-only | --release]
#   --dry-run     print what would be pushed, released and built; change nothing
#   --build-only  stage a jar from a pushed, CI-green head: no push, no seed, no release
#   --release     phase 2: seed, push, CI gate, release, stage a jar for the next window
# Env: STAGE_DIR overrides the directory the jar is staged into (default govdata/build/libs).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GOVDATA_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
REPO_ROOT="$(cd "$GOVDATA_ROOT/.." && pwd)"
FORK="kenstott/calcite"
STAGE_DIR="${STAGE_DIR:-$GOVDATA_ROOT/build/libs}"
# Paths whose changes need a new engine release.
RELEASE_PATHS=(govdata/src file/src core/src linq4j/src askamerica-engine/src driver-base/src)

DRY_RUN=false
BUILD_ONLY=false
RELEASE_PHASE=false
for arg in "$@"; do
  case "$arg" in
    --dry-run) DRY_RUN=true ;;
    --build-only) BUILD_ONLY=true ;;
    --release) RELEASE_PHASE=true ;;
    *) echo "Usage: $0 [--dry-run] [--build-only | --release]" >&2; exit 2 ;;
  esac
done
if $BUILD_ONLY && $RELEASE_PHASE; then
  echo "--build-only and --release are mutually exclusive" >&2; exit 2
fi

ts() { date '+%Y-%m-%d %H:%M:%S'; }
log() { echo "[$(ts)] pre-daily-release: $*"; }

# build_jar <sha> <out>: shadowJar from a clean checkout of <sha>, validated, copied to <out>.
# Returns non-zero (after reporting) on any failure; the checkout is always removed.
build_jar() {
  local sha="$1" out="$2" wt built rc=0
  wt="$(mktemp -d "${GOVDATA_TMPDIR:-/var/tmp/govdata}/pre-daily-build.XXXXXX")"
  git worktree add --detach --quiet "$wt" "$sha" || { rm -rf "$wt"; return 1; }
  log "building shadowJar from $sha in $wt"
  # --no-daemon: a daemon started from a shell in another mount namespace (one that predates the
  # /var/tmp/govdata mount) is reused by default and cannot chdir into a checkout under that path
  # ("could not setcwd()"), which failed the whole build. A one-shot build has no such state.
  if ! (cd "$wt" && ./gradlew --no-daemon :govdata:shadowJar --console=plain -q); then
    log "ERROR: the shadowJar build failed"; rc=1
  else
    built="$(find "$wt/govdata/build/libs" -maxdepth 1 -name 'sih-govdata-*-SNAPSHOT.jar' | head -1)"
    if [ -z "$built" ]; then
      log "ERROR: the build produced no sih-govdata-*-SNAPSHOT.jar"; rc=1
    elif ! unzip -tq "$built" >/dev/null; then
      log "ERROR: $built is not a valid jar"; rc=1
    elif ! cp "$built" "$out" || ! cmp -s "$built" "$out"; then
      log "ERROR: the copy of the build at $out differs from the build"; rc=1
    fi
  fi
  git -C "$REPO_ROOT" worktree remove --force "$wt" >/dev/null 2>&1 || rm -rf "$wt"
  return "$rc"
}

CI_WORKFLOW="main.yml"
# Subjects of commits that carry no code of their own.
GENERATED_SUBJECTS='^(chore\(govdata\): rebuild the DuckDB seed for changed schema models|chore\(govdata\): refresh observed-coverage metadata)'

# load_ignored_paths: sets IGNORED_PATHSPECS to git exclude pathspecs for the paths the CI workflow
# on origin/main ignores on push. Non-zero (after reporting) when they cannot be read, or use a
# pattern whose meaning in a git glob pathspec differs from GitHub's.
IGNORED_PATHSPECS=()
load_ignored_paths() {
  local workflow patterns pattern
  workflow="$(git show "origin/main:.github/workflows/$CI_WORKFLOW")" || return 1
  patterns="$(python3 -I -c '
import re, sys, yaml
doc = yaml.load(sys.stdin.read(), Loader=yaml.BaseLoader)
for pattern in doc["on"]["push"].get("paths-ignore", []):
    unsupported = re.search(r"[?+\[\]!\\]", pattern) or any(
        "**" in part and part != "**" for part in pattern.split("/"))
    if unsupported:
        sys.exit("unsupported paths-ignore pattern: " + pattern)
    print(pattern)
' <<<"$workflow")" || return 1
  IGNORED_PATHSPECS=()
  while IFS= read -r pattern; do
    [ -z "$pattern" ] || IGNORED_PATHSPECS+=(":(top,exclude,glob)$pattern")
  done <<<"$patterns"
}

# same_code <a> <b>: 0 when the two trees differ in ignored paths only.
same_code() { git diff --quiet --no-renames "$1" "$2" -- ':(top)' "${IGNORED_PATHSPECS[@]}"; }

# is_code_commit <sha> <subject>: 0 when the commit is not generated and changes (against its first
# parent) some path CI does not ignore.
is_code_commit() {
  local base
  ! grep -qE "$GENERATED_SUBJECTS" <<<"$2" || return 1
  base="$(git rev-parse --verify --quiet "$1^1")" || base="$(git hash-object -t tree /dev/null)"
  ! same_code "$base" "$1"
}

# push_seed_commit: pushes main. When origin/main moved in ignored paths only since main branched
# from it, merges it first (a merge keeps every local sha) and sets head_sha to the result.
# Non-zero, after saying why, when the seed commit did not reach origin.
push_seed_commit() {
  local attempt base
  for attempt in 1 2 3; do
    if git push origin main; then
      log "pushed the seed commit"
      return 0
    fi
    git fetch --quiet origin main || { log "ERROR: origin cannot be fetched after the failed push"; return 1; }
    if git merge-base --is-ancestor origin/main main; then
      log "ERROR: the push failed although origin/main has not moved"
      return 1
    fi
    load_ignored_paths || { log "ERROR: the paths CI ignores could not be read"; return 1; }
    base="$(git merge-base origin/main main)" || return 1
    if ! same_code "$base" origin/main; then
      log "ERROR: origin/main moved during the seed rebuild with changes outside the paths CI ignores; not merging them under this seed"
      return 1
    fi
    log "origin/main moved in CI-ignored paths only; merging it and pushing again (attempt $attempt)"
    if ! git merge --no-edit --quiet origin/main; then
      ! git rev-parse -q --verify MERGE_HEAD >/dev/null || git merge --abort
      log "ERROR: origin/main does not merge cleanly into main"
      return 1
    fi
    head_sha="$(git rev-parse HEAD)"
  done
  log "ERROR: origin/main kept moving; gave up after 3 attempts"
  return 1
}

cd "$REPO_ROOT"
exec 9>"$(git rev-parse --git-common-dir)/pre-daily-release.lock"
flock -n 9 || { log "ERROR: another pre-daily-release is running"; exit 1; }

branch="$(git symbolic-ref --short HEAD)"
[ "$branch" = main ] || { log "ERROR: $REPO_ROOT is on '$branch', not main"; exit 1; }
head_sha="$(git rev-parse HEAD)"

# ── 1. commit ────────────────────────────────────────────────────────────────
dirty="$(git status --porcelain --untracked-files=no)"
if [ -n "$dirty" ]; then
  log "WARNING: uncommitted tracked changes are left out of this release and jar:"
  echo "$dirty" | sed 's/^/    /'
fi

# ── 2. push ──────────────────────────────────────────────────────────────────
release_ok=true
if $BUILD_ONLY; then
  release_ok=false
  log "--build-only: skipping push and release"
else
  git fetch --quiet origin main --tags
  if git merge-base --is-ancestor origin/main main; then
    ahead="$(git rev-list --count origin/main..main)"
    if [ "$ahead" -gt 0 ]; then
      if $DRY_RUN; then
        log "would push $ahead commit(s) to origin main"
      else
        log "pushing $ahead commit(s) to origin main"
        git push origin main
        [ "$(git rev-parse origin/main)" = "$head_sha" ] \
          || { log "ERROR: origin/main is not at $head_sha after the push"; exit 1; }
      fi
    else
      log "origin/main is up to date"
    fi
  else
    # origin/main has commits main lacks (pushed from elsewhere): fold them in with a merge
    # commit, which keeps every local sha, so worktree branches rebase onto it unchanged.
    if $DRY_RUN; then
      log "would merge origin/main ($(git rev-list --count main..origin/main) commit(s)) into main, then push"
    elif git merge --no-edit --quiet origin/main; then
      log "merged origin/main into main; pushing"
      git push origin main
      head_sha="$(git rev-parse HEAD)"
      [ "$(git rev-parse origin/main)" = "$head_sha" ] \
        || { log "ERROR: origin/main is not at $head_sha after the push"; exit 1; }
    else
      git merge --abort
      release_ok=false
      log "ERROR: origin/main does not merge cleanly into main; not pushing and not releasing"
    fi
  fi
fi

# ── 2b. seed ─────────────────────────────────────────────────────────────────
# build-seed.sh owns the question "did a schema model change since the committed seed?" (exit 10:
# no). Generated observedCoverage metadata and comments do not count, so on most days nothing here
# builds, commits or releases anything.
SEED_DIR_REL="govdata/src/main/resources/duckdb/seed"
SEED_NOT_NEEDED=10
# The output of a failed seed build stays here; a successful build's output is removed.
SEED_LOG_DIR="$GOVDATA_ROOT/scripts/parallel/runs"
if $BUILD_ONLY; then
  log "--build-only: skipping the seed check"
elif ! $RELEASE_PHASE; then
  log "phase 1: seed and release are left to the end-of-daily --release run"
else
  seed_rc=0
  seed_note="$("$GOVDATA_ROOT/scripts/build-seed.sh" --check 2>&1)" || seed_rc=$?
  if [ "$seed_rc" -eq "$SEED_NOT_NEEDED" ]; then
    log "INFO: seed not rebuilt: $(tail -1 <<<"$seed_note")"
  elif [ "$seed_rc" -ne 0 ]; then
    log "ERROR: the seed check failed (rc=$seed_rc); continuing on the committed seed:"
    echo "$seed_note" | sed 's/^/    /'
  elif $DRY_RUN; then
    log "would rebuild the seed:"
    echo "$seed_note" | sed 's/^/    /'
  else
    log "seed rebuild needed:"
    echo "$seed_note" | sed 's/^/    /'
    mkdir -p "$STAGE_DIR"
    seed_jar="$STAGE_DIR/sih-govdata-seedgen.$$.jar"
    seed_jar_own=true
    if [ -f "$STAGE_DIR/sih-govdata.jar" ] && [ -f "$STAGE_DIR/sih-govdata.jar.commit" ] \
       && [ "$(cat "$STAGE_DIR/sih-govdata.jar.commit")" = "$head_sha" ]; then
      seed_jar="$STAGE_DIR/sih-govdata.jar"; seed_jar_own=false
      log "generating the seed with the jar staged for $head_sha"
    fi
    seed_failed=false
    mkdir -p "$SEED_LOG_DIR"
    seed_out="$SEED_LOG_DIR/pre-daily-seed-$(date +%Y%m%d-%H%M%S).log"
    if $seed_jar_own && ! build_jar "$head_sha" "$seed_jar"; then
      log "ERROR: no jar to generate the seed with; continuing on the committed seed"
    elif ! { MODEL_VERIFY_JAR="$seed_jar" timeout 7200 "$GOVDATA_ROOT/scripts/build-seed.sh" >"$seed_out" 2>&1; seed_build_rc=$?; \
             tail -n 40 "$seed_out" | sed 's/^/    /'; [ "$seed_build_rc" -eq 0 ]; }; then
      log "ERROR: build-seed.sh failed (rc=$seed_build_rc); continuing on the committed seed"
      seed_failed=true
      log "full seed build output kept at $seed_out"
      failed_tables="$(grep -E '(FAILED|UNREADABLE) [A-Za-z0-9_]+\.[A-Za-z0-9_]+' "$seed_out" | sed 's/^/    /' || true)"
      [ -z "$failed_tables" ] || { log "tables the seed could not be built for (no data yet, or other):"; echo "$failed_tables"; }
    elif { unreadable_tables="$(grep -E 'UNREADABLE [A-Za-z0-9_]+\.[A-Za-z0-9_]+' "$seed_out" | sed 's/^/    /' || true)"; \
           [ -z "$unreadable_tables" ] || { log "seed published WITHOUT these declared tables (kept out of search until a later seed):"; echo "$unreadable_tables"; }; \
           [ -z "$(git status --porcelain -- "$SEED_DIR_REL")" ]; }; then
      log "INFO: the rebuilt seed is identical to the committed one; nothing to commit"
    else
      git add -A -- "$SEED_DIR_REL"
      git commit -q -m "chore(govdata): rebuild the DuckDB seed for changed schema models" \
        -m "Auto-generated by pre-daily-release.sh via build-seed.sh." -- "$SEED_DIR_REL"
      head_sha="$(git rev-parse HEAD)"
      log "committed the rebuilt seed as $head_sha"
      if $release_ok && ! push_seed_commit; then
        release_ok=false
        log "ERROR: the seed commit was not pushed; not releasing"
      fi
    fi
    $seed_failed || rm -f "$seed_out"
    ! $seed_jar_own || rm -f "$seed_jar"
  fi
fi

# ── 2c. CI gate ──────────────────────────────────────────────────────────────
# Exit status when the CI gate refuses; the scheduler alerts on it (1 stays the generic failure).
EXIT_CI_GATE=3
# A run on main can wait for the one already in progress, so the budget covers two runs.
CI_WAIT_SECS="${CI_WAIT_SECS:-10800}"
CI_NONE_GRACE_SECS="${CI_NONE_GRACE_SECS:-300}"
CI_POLL_SECS="${CI_POLL_SECS:-60}"
CI_RERUN_START_SECS="${CI_RERUN_START_SECS:-300}"
CI_RERUN_SETTLE_SECS="${CI_RERUN_SETTLE_SECS:-30}"

# ci_query <sha>: prints "<status>\t<conclusion>\t<url>" for the newest CI run of <sha>
# ("none" when it has no run); non-zero with the reason on stdout when it cannot be read: 2 for a
# transport error and 3 for a GitHub rate limit (no verdict, retry), 1 for any other failure.
CI_TRANSPORT_ERR='network is unreachable|error connecting to|no route to host|could not resolve|no such host|temporary failure in name resolution|unexpected EOF|connection (reset|refused|timed out)|i/o timeout|timeout|timed out|TLS handshake|HTTP 5[0-9][0-9]|50[0-4] |status stale since|status not in the cache yet'
CI_RATE_LIMIT_ERR='API rate limit (already )?exceeded|secondary rate limit|HTTP 429'
ci_query() {
  local runs
  if ! runs="$(gh run list --repo "$FORK" --workflow "$CI_WORKFLOW" --commit "$1" \
                 --limit 20 --json status,conclusion,url,createdAt 2>&1)"; then
    echo "CI for $1 could not be read: $runs"
    grep -qiE "$CI_RATE_LIMIT_ERR" <<<"$runs" && return 3
    grep -qiE "$CI_TRANSPORT_ERR" <<<"$runs" && return 2
    return 1
  fi
  python3 -I -c '
import json, sys
runs = json.loads(sys.stdin.read())
if not runs:
    print("none\t\t")
else:
    r = max(runs, key=lambda x: x["createdAt"])
    print("%s\t%s\t%s" % (r["status"], r["conclusion"], r["url"]))
' <<<"$runs" 2>&1 || { echo "CI for $1 could not be parsed"; return 1; }
}

# ci_rate_limit_wait: prints the seconds to wait before the next poll after a rate-limit error.
# An exhausted core limit is waited out to its reset time (reading rate_limit is not counted against
# the limit). Otherwise (a secondary limit, a reset already passed or nearer than one poll, or
# rate_limit unreadable) no longer wait is known and the poll interval applies.
ci_rate_limit_wait() {
  local core wait
  if core="$(gh api rate_limit --jq '.resources.core | "\(.remaining) \(.reset)"' 2>/dev/null)" \
     && [[ "$core" =~ ^0\ ([0-9]+)$ ]]; then
    wait=$(( BASH_REMATCH[1] - $(date +%s) + 1 ))
    if [ "$wait" -gt "$CI_POLL_SECS" ]; then echo "$wait"; return 0; fi
  fi
  echo "$CI_POLL_SECS"
}

# ci_setup_failure <run-url>: 0 when the run's failed jobs died resolving a build dependency or
# plugin (before any code compiled), which says nothing about the code under test. The pattern is
# matched over the failed logs of all jobs, so a run with one setup failure and one real failure
# is rerun once and then refuses on the second red; that is intended.
ci_setup_failure() {
  local id="${1##*/}" log
  [[ "$id" =~ ^[0-9]+$ ]] || return 1
  log="$(gh run view "$id" --repo "$FORK" --log-failed 2>/dev/null)" || return 1
  grep -qE "could not resolve plugin artifact|Could not resolve [a-zA-Z0-9_.:-]+:[a-zA-Z0-9_.:-]+" <<<"$log"
}

# ci_stalled <run-url> <sha> <run-conclusion>: 0 when no job of the run that did not succeed or get
# skipped reached a verdict on the code, printing why. Such a job was either cancelled before its
# first step (GitHub could not hand it to a runner) or was stopped after running for its whole
# timeout-minutes in <sha>'s workflow (a hung step). A run whose conclusion is not "failure" counts
# only if a job timed out, so a run cancelled by a person or a newer push is left alone. A job
# cancelled sooner than its timeout, or any failed job, makes this non-zero.
ci_stalled() {
  local id="${1##*/}" jobs workflow
  [[ "$id" =~ ^[0-9]+$ ]] || return 1
  if ! jobs="$(gh run view "$id" --repo "$FORK" --json jobs 2>&1)"; then
    log "ERROR: CI gate: the jobs of $1 could not be read: ${jobs//$'\n'/ }" >&2
    return 1
  fi
  if ! workflow="$(git show "$2:.github/workflows/$CI_WORKFLOW" 2>&1)"; then
    log "ERROR: CI gate: the workflow of $2 could not be read: ${workflow//$'\n'/ }" >&2
    return 1
  fi
  python3 -I -c '
import json, sys, yaml
from datetime import datetime
workflow = yaml.load(sys.argv[1], Loader=yaml.BaseLoader)
limits = {j.get("name", key): int(j["timeout-minutes"]) * 60
          for key, j in workflow["jobs"].items() if "timeout-minutes" in j}
def at(stamp):
    return datetime.strptime(stamp, "%Y-%m-%dT%H:%M:%SZ")
never, timed_out = [], []
for job in json.loads(sys.stdin.read())["jobs"]:
    if job["conclusion"] in ("success", "skipped"):
        continue
    if job["conclusion"] not in ("cancelled", "timed_out"):
        sys.exit(1)
    if not job["steps"]:
        never.append(job["name"])
    elif (job["name"] in limits
          and (at(job["completedAt"]) - at(job["startedAt"])).total_seconds() >= limits[job["name"]]):
        timed_out.append(job["name"])
    else:
        sys.exit(1)
if not timed_out and (not never or sys.argv[2] != "failure"):
    sys.exit(1)
why = []
if never:
    why.append("jobs cancelled before any step ran (no runner)")
if timed_out:
    why.append("jobs stopped at their timeout: " + ", ".join(timed_out))
print("had " + "; ".join(why))
' "$workflow" "$3" <<<"$jobs"
}

# ci_query_covering <head>: ci_query over the commits whose run covers <head>: those that differ
# from it in ignored paths only, newest first, until one has a run. GitHub starts a run on the tip
# of a push, which may be a results-only commit, and none for a push of results-only commits.
# Appends the judged sha as a fourth field (<head> when no covering commit has a run). Each commit
# looked up costs a gh call, so the gate searches only until it knows which commit has the run.
ci_query_covering() {
  local sha state rc
  while read -r sha; do
    same_code "$sha" "$1" || continue
    state="$(ci_query "$sha")" && rc=0 || rc=$?
    if [ "$rc" -ne 0 ]; then echo "$state"; return "$rc"; fi
    if [ "${state%%$'\t'*}" != none ]; then printf '%s\t%s\n' "$state" "$sha"; return 0; fi
  done < <(git rev-list --topo-order -n 50 "$1")
  printf 'none\t\t\t%s\n' "$1"
}

# ci_gate: 0 when CI is completed/success for the code on origin/main; otherwise 1. Sets ci_reason.
# A generated commit changes paths CI watches, so its run is the one that counts (the code commit
# may have no run at all: a seed push replaces its pending run through the workflow's concurrency
# group). A run that is still queued or in progress is waited for, up to CI_WAIT_SECS; code
# with no run yet gets CI_NONE_GRACE_SECS for GitHub to start one. --dry-run never waits.
ci_gate() {
  local code_sha subject head state qrc pause run_status run_conclusion run_url run_sha waited=0 rerun_done=false rerun_pending=false rerun_waited=0 rerun_why="" limit="$CI_WAIT_SECS" grace="$CI_NONE_GRACE_SECS"
  local found_sha="" searched=0
  code_sha=""
  if ! load_ignored_paths; then
    ci_reason="the paths $CI_WORKFLOW ignores could not be read from origin/main"; return 1
  fi
  # Walk back until a code commit is found: automated commits (said-and-checked, coverage refresh)
  # land at ~65 a day, so any fixed count can be exhausted before the newest code commit is reached.
  # git log is lazy, so the walk costs only the commits actually inspected.
  while IFS=$'\t' read -r sha subject; do
    searched=$((searched+1))
    if is_code_commit "$sha" "$subject"; then code_sha="$sha"; break; fi
  done < <(git log --topo-order --format='%H%x09%s' main)
  if [ -z "$code_sha" ]; then
    ci_reason="no code commit in the whole history of main ($searched commits searched)"; return 1
  fi
  log "CI gate: newest code commit $code_sha is $((searched-1)) commit(s) behind the tip of main"
  # Judge what was pushed: a generated commit made locally after the push has no run and never
  # will. The code commit itself must be on origin/main, else it has not been pushed.
  if ! git merge-base --is-ancestor "$code_sha" origin/main; then
    ci_reason="code commit $code_sha is not on origin/main (not pushed), so no CI run can cover it"; return 1
  fi
  head="$(git rev-parse origin/main)"
  if $DRY_RUN; then limit=0; grace=0; fi
  while :; do
    if [ -z "$found_sha" ]; then
      state="$(ci_query_covering "$head")" && qrc=0 || qrc=$?
    else
      state="$(ci_query "$found_sha")" && qrc=0 || qrc=$?
      [ "$qrc" -ne 0 ] || state+=$'\t'"$found_sha"
    fi
    if [ "$qrc" -eq 2 ]; then
      # A transport error is not a CI result: retry on the poll interval until the wait budget is spent.
      if [ "$waited" -ge "$limit" ]; then
        ci_reason="$state (transport error persisted for ${waited}s)"; return 1
      fi
      log "CI gate: transport error reading CI for $head, retrying in ${CI_POLL_SECS}s (${waited}s waited): ${state//$'\n'/ }"
      sleep "$CI_POLL_SECS"; waited=$((waited + CI_POLL_SECS)); continue
    fi
    if [ "$qrc" -eq 3 ]; then
      # A rate limit is not a CI result either: wait for it to lift, unless that is beyond the budget.
      pause="$(ci_rate_limit_wait)"
      if [ "$waited" -ge "$limit" ] || [ "$pause" -gt $(( limit - waited + CI_POLL_SECS )) ]; then
        ci_reason="$state (rate limit: next poll in ${pause}s is beyond the wait budget, ${waited}s of ${limit}s waited)"
        return 1
      fi
      log "CI gate: rate limit reading CI for $head, retrying in ${pause}s (${waited}s waited): ${state//$'\n'/ }"
      sleep "$pause"; waited=$((waited + pause)); continue
    fi
    if [ "$qrc" -ne 0 ]; then ci_reason="$state"; return 1; fi
    # cut, not read: read collapses consecutive tabs, and conclusion is empty while a run is live
    run_status="$(cut -f1 <<<"$state")"; run_conclusion="$(cut -f2 <<<"$state")"
    run_url="$(cut -f3 <<<"$state")"; run_sha="$(cut -f4 <<<"$state")"
    [ "$run_status" = none ] || found_sha="$run_sha"
    case "$run_status" in
      completed)
        if [ "$run_conclusion" = success ]; then
          ci_reason="CI green for $run_sha, covering code commit $code_sha ($run_url)"; return 0
        fi
        # Right after a rerun GitHub may still report the old attempt as completed/failure; wait
        # (bounded) for the run to leave completed before judging it.
        if $rerun_pending; then
          if [ "$rerun_waited" -lt "$CI_RERUN_START_SECS" ]; then
            log "CI gate: $run_sha still reports the failed attempt after the rerun; waiting ${CI_POLL_SECS}s (${rerun_waited}s since rerun)"
            sleep "$CI_POLL_SECS"; waited=$((waited + CI_POLL_SECS)); rerun_waited=$((rerun_waited + CI_POLL_SECS)); continue
          fi
          ci_reason="CI rerun for $run_sha (code commit $code_sha) did not start within ${CI_RERUN_START_SECS}s; run still completed/${run_conclusion:-none} $run_url"
          return 1
        fi
        # A run that failed without any code under test failing (dependency resolution, jobs that
        # never got a runner, or jobs stopped at their timeout) is rerun once (failed jobs only) and
        # waited for again; any other failure, or a second one, refuses.
        rerun_why=""
        if ! $DRY_RUN && ! $rerun_done; then
          case "$run_conclusion" in
            failure|cancelled|timed_out)
              if [ "$run_conclusion" = failure ] && ci_setup_failure "$run_url"; then
                rerun_why="failed resolving dependencies (no code compiled)"
              else
                rerun_why="$(ci_stalled "$run_url" "$run_sha" "$run_conclusion")" || rerun_why=""
              fi ;;
          esac
        fi
        if [ -n "$rerun_why" ]; then
          if gh run rerun "${run_url##*/}" --failed --repo "$FORK" >/dev/null 2>&1; then
            # The rerun starts its own wait: the first attempt may have spent most of the budget.
            rerun_done=true; rerun_pending=true
            log "CI gate: $run_sha $rerun_why; reran the failed jobs once $run_url"
            sleep "$CI_RERUN_SETTLE_SECS"; waited=$CI_RERUN_SETTLE_SECS; rerun_waited=$CI_RERUN_SETTLE_SECS; continue
          fi
          log "ERROR: CI gate: gh run rerun failed for $run_url; not waiting for a rerun"
        fi
        ci_reason="CI not green for $run_sha (code commit $code_sha): status=completed conclusion=${run_conclusion:-none} $run_url"
        return 1 ;;
      none)
        if [ "$waited" -ge "$grace" ]; then
          ci_reason="no $CI_WORKFLOW run for $run_sha (code commit $code_sha)"; return 1
        fi ;;
      *)
        rerun_pending=false
        if [ "$waited" -ge "$limit" ]; then
          ci_reason="CI not green for $run_sha (code commit $code_sha): status=$run_status conclusion=${run_conclusion:-none} after waiting ${waited}s $run_url"
          return 1
        fi ;;
    esac
    log "CI gate: $run_sha status=$run_status; waiting ${CI_POLL_SECS}s (${waited}s waited)"
    sleep "$CI_POLL_SECS"; waited=$((waited + CI_POLL_SECS))
  done
}

ci_ok=true
ci_reason=""
if ci_gate; then
  log "CI gate: $ci_reason"
else
  ci_ok=false
  release_ok=false
  log "ERROR: CI gate: $ci_reason; not releasing and not staging a new jar"
  staged_sha=""
  [ -f "$STAGE_DIR/sih-govdata.jar.commit" ] && staged_sha="$(cat "$STAGE_DIR/sih-govdata.jar.commit")"
  if [ -n "$staged_sha" ] && git cat-file -e "$staged_sha^{commit}" 2>/dev/null; then
    stale=0
    while IFS=$'\t' read -r sha subj; do
      ! is_code_commit "$sha" "$subj" || stale=$((stale + 1))
    done < <(git log --format='%H%x09%s' "$staged_sha..main")
    log "ERROR: the shared jar is STALE: built from $staged_sha, $stale code commit(s) behind main"
  else
    log "ERROR: the shared jar is STALE: its build commit is unknown (stamp: ${staged_sha:-none})"
  fi
fi

# ── 3. release ───────────────────────────────────────────────────────────────
# Phase 2 only. Phase 1 has usually staged the jar for this head already, so the release is not
# tied to a fresh build; the RELEASE_PATHS diff against the last tag is what makes it happen once
# (after the tag exists, nothing release-relevant differs) and only when engine code changed.
stamp="$STAGE_DIR/sih-govdata.jar.commit"
dest="$STAGE_DIR/sih-govdata.jar"
will_build=true
[ -f "$dest" ] && [ -f "$stamp" ] && [ "$(cat "$stamp")" = "$head_sha" ] && will_build=false

# Exit status when the release rule holds the release back.
EXIT_RELEASE_HELD=4
release_held=false

# release_rule_met: 0 when release-rule.sh allows a release of $head_sha; its output is logged.
release_rule_met() {
  local catalog out rc=0
  catalog="$(mktemp "${GOVDATA_TMPDIR:-/var/tmp/govdata}/release-catalog.XXXXXX")"
  git show "$head_sha:$SEED_DIR_REL/iceberg-schema-cache.json" > "$catalog" \
    || { rm -f "$catalog"; log "ERROR: release rule: the seed catalog of $head_sha cannot be read"; return 1; }
  out="$("$SCRIPT_DIR/release-rule.sh" "$catalog" 2>&1)" || rc=$?
  rm -f "$catalog"
  [ -z "$out" ] || while IFS= read -r line; do log "release rule: $line"; done <<<"$out"
  return "$rc"
}

if ! $RELEASE_PHASE; then
  log "phase 1: no release; the release is cut by the end-of-daily --release run"
elif $release_ok; then
  last_tag="$(git tag -l 'engine-v*' --sort=-v:refname | head -1)"
  [ -n "$last_tag" ] || { log "ERROR: no engine-v* tag to release after"; exit 1; }
  if git diff --quiet "$last_tag" HEAD -- "${RELEASE_PATHS[@]}"; then
    log "no engine code changed since $last_tag; no release"
  elif ! release_rule_met; then
    release_held=true
    log "ERROR: not releasing: the release rule is not met (reasons above)"
  else
    ver="${last_tag#engine-v}"
    next="${ver%.*}.$(( ${ver##*.} + 1 ))"
    if $DRY_RUN; then
      log "would release engine-v$next (code changed since $last_tag)"
    else
      log "releasing engine-v$next on $FORK (code changed since $last_tag)"
      git tag "engine-v$next" "$head_sha" && git push origin "engine-v$next"
      gh release create "engine-v$next" --repo "$FORK" --verify-tag --draft \
        --title "AskAmerica Engine v$next" --generate-notes
    fi
  fi
fi

# ── pinned jar copies ────────────────────────────────────────────────────────
# Pinned copies (scripts/pin-jar.sh) stay while any process references them, and for a day
# after they were made; older unused ones are removed.
snap_dir="$GOVDATA_ROOT/.jars"
if [ -d "$snap_dir" ] && ! $DRY_RUN; then
  in_use="$(cat /proc/[0-9]*/environ /proc/[0-9]*/cmdline 2>/dev/null | tr '\0' '\n' \
            | grep -aoE "$snap_dir/[^ :]+\.jar" | sort -u || true)"
  while IFS= read -r old_jar; do
    if ! grep -qxF "$old_jar" <<<"$in_use"; then
      log "removing unused pinned jar $(basename "$old_jar")"
      rm -f "$old_jar"
    fi
  # The trailing slash matters: .jars is a symlink to the large disk, and find does not descend into
  # a symlink named as its start. Without it this matched nothing and 79 GB of pinned copies piled up
  # for 18 days (2026-09-26 to 2026-10-15).
  done < <(find "$snap_dir/" -maxdepth 1 -name '*.jar' -mmin +1440)
fi

# ── private jars ─────────────────────────────────────────────────────────────
# Runners build private jars (sih-govdata-<topic>.jar) to test a fix and to run a remediation from.
# One is deleted once it is a day old, no live process uses it and no open ops issue names it
# (scripts/clean-private-jars.py). If the issue list cannot be read nothing is deleted, and that is
# logged: a jar a job still needs is worth more than the disk it takes.
if ! $DRY_RUN; then
  jar_rc=0
  jar_out="$(python3 "$GOVDATA_ROOT/scripts/clean-private-jars.py" --delete 2>&1)" || jar_rc=$?
  while IFS= read -r line; do log "private jars: $line"; done <<<"$jar_out"
  [ "$jar_rc" -eq 0 ] || log "WARNING: clean-private-jars.py exited $jar_rc; private jars were not cleaned"
fi

# ── 4. build ─────────────────────────────────────────────────────────────────
# stamp/dest/will_build are computed above, ahead of step 3, so the release step can gate on
# the same "are we building fresh for this head_sha" signal.

if ! $ci_ok; then
  if $DRY_RUN; then
    log "would not release or stage a new jar (CI gate)"
    exit 0
  fi
  exit "$EXIT_CI_GATE"
fi
final_rc=0
! $release_held || final_rc="$EXIT_RELEASE_HELD"
if ! $will_build; then
  log "the staged jar is already built from $head_sha"
  exit "$final_rc"
fi
if $DRY_RUN; then
  log "would build shadowJar from $head_sha and stage it at $dest"
  exit "$final_rc"
fi

mkdir -p "$STAGE_DIR"
tmp="$dest.new.$$"
build_jar "$head_sha" "$tmp" || { rm -f "$tmp"; exit 1; }
mv -f "$tmp" "$dest"
echo "$head_sha" > "$stamp"
log "staged $dest from $head_sha ($(du -h "$dest" | cut -f1))"
exit "$final_rc"
