#!/usr/bin/env bash
# A schema write lock taken between the pool's admission check and the worker's own check: the REAL
# run-pool.sh and the REAL worker.sh refusal, run in a scratch copy of the scripts. The refused slot
# is re-queued, held while the lock is live, marked historically complete only after a run that did
# its work, and counted neither Done nor Failed for the refusal.
# Usage: test-pool-schema-lock-requeue.sh [scripts/parallel directory under test]
set -u
HERE="$(cd "${1:-$(dirname "${BASH_SOURCE[0]}")}" && pwd)"
SRC_ROOT="$(cd "$HERE/../.." && pwd)"
fail=0
ok() { echo "ok   $1"; }
bad() { echo "FAIL $1"; fail=1; }

export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
T=$(mktemp -d)
holder=""
trap '[ -n "$holder" ] && kill "$holder" 2>/dev/null; rm -rf "$T"' EXIT

P="$T/govdata/scripts/parallel"
mkdir -p "$P/runs/historical-complete" "$T/tmp"
git init -q "$T"  # the run guards locate the main checkout through git
cp "$SRC_ROOT"/scripts/*.sh "$T/govdata/scripts/"
cp "$HERE"/*.sh "$P/"
ln -s "$SRC_ROOT/src" "$T/govdata/src"
# The pool fingerprints its completion markers from the schema YAML inside its jar.
(cd "$SRC_ROOT/src/main/resources" && python3 -m zipfile -c "$T/fake.jar" econ)
printf 'pswpin 0\npswpout 0\n' > "$T/vmstat"
mv "$P/worker.sh" "$P/worker-real.sh"

# Every other econ slot already has a (bare) completion marker, so econ:2014 is the whole queue.
for token in $(seq 2000 2013) $(seq 2015 2040) once historical; do echo "$token"; done \
  > "$P/runs/historical-complete/econ.done"

# The first launch of econ:2014 takes the lock after the pool admitted it, then runs the real
# worker.sh, which refuses. The holder lives until the pool has held the re-queued slot. A later
# launch stands for a run that did its work.
cat > "$P/worker.sh" <<'STUB'
#!/usr/bin/env bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
marker="$SCRIPT_DIR/runs/historical-complete/econ.done"
if [ ! -f "$T/locked-once" ]; then
  touch "$T/locked-once"
  bash -c 'exec -a lock-holder-stub sleep 600' >/dev/null 2>&1 9>&- &
  echo $! > "$T/holder.pid"
  source "$SCRIPT_DIR/common.sh" >/dev/null 2>&1
  acquire_schema_lock "$(schema_lock_dir "$SCRIPT_DIR/runs/pids")" "$(cat "$T/holder.pid")" lock-holder-stub econ
  exec bash "$SCRIPT_DIR/worker-real.sh" "$@"
fi
grep -q '^2014' "$marker" 2>/dev/null && touch "$T/marked-before-real-run"
echo "$1:$2" >> "$T/real-runs"
exit 0
STUB

export T
env -u GOVDATA_PARQUET_DIR -u GOVDATA_DQ -u GOVDATA_LOCK_DIR -u GOVDATA_SCHEMA_LOCK_OWNER \
  -u GOVDATA_HISTORICAL_COMPLETE_DIR -u GOVDATA_HISTORICAL_IGNORE_MARKERS \
  GOVDATA_JAR="$T/fake.jar" GOVDATA_JAR_SNAP_DIR="$T/jars" GOVDATA_TMPDIR="$T/tmp" \
  VMSTAT_FILE="$T/vmstat" SWAP_PRESSURE_PCT=101 SWAP_HARD_PCT=101 \
  timeout 180 bash "$P/run-pool.sh" -r 0 --schema econ historical > "$T/pool.out" 2>&1 &
pool=$!
released=false
while kill -0 "$pool" 2>/dev/null; do
  holder=$(cat "$T/holder.pid" 2>/dev/null)
  if ! $released && grep -q 'HOLDING worker-econ-2014' "$T/pool.out"; then
    kill "$holder" && released=true
  fi
  sleep 1
done
wait "$pool"; rc=$?
out=$(cat "$T/pool.out")

[ "$rc" -eq 0 ] && ok "pool completes with exit 0" || bad "pool exit $rc"
[[ "$out" == *"worker-econ-2014 NOT RUN: schema write-locked"*"re-queued econ:2014"* ]] \
  && ok "refused slot is re-queued" || bad "no re-queue line"
$released && ok "re-queued slot is held while the lock is live" || bad "re-queued slot not held"
[ "$(grep -c '^econ:2014$' "$T/real-runs" 2>/dev/null)" = 1 ] \
  && ok "slot runs once after the lock is released" || bad "econ:2014 real runs: $(cat "$T/real-runs" 2>/dev/null)"
[ ! -e "$T/marked-before-real-run" ] \
  && ok "no completion marker from the refused launch" || bad "marked complete before it ran"
grep -q '^2014 ' "$P/runs/historical-complete/econ.done" 2>/dev/null \
  && ok "marked complete after the real run" || bad "not marked after the real run"
[ "$(grep -c 'worker-econ-2014 finished OK' <<< "$out")" = 1 ] \
  && ok "logged finished OK only for the real run" || bad "finished OK count"
[[ "$out" == *"Done: 1  Failed: 0  Deferred: 0"* ]] \
  && ok "the refusal is counted neither done nor failed" || bad "summary: $(grep '^Total:' <<< "$out")"

[ "$fail" -eq 0 ] || grep -E 'econ-2014|^Total' <<< "$out" | tail -30
exit $fail
