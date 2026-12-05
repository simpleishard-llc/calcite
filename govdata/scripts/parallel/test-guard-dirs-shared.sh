#!/usr/bin/env bash
# The run guards are host-wide: every checkout of the repository (the main tree and each linked
# worktree) resolves the same claim and writer-pid directories, so a run started from one checkout is
# refused by a holder started from another. Runs copies of the scripts in a temp repository with a
# linked worktree; no credentials, and every external command is stubbed.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

T="$(mktemp -d)"; HOLD=""
trap '[ -n "$HOLD" ] && kill $HOLD 2>/dev/null; rm -rf "$T"' EXIT
MAIN="$T/main"; WT="$T/fixes/one"
P="govdata/scripts/parallel"
mkdir -p "$MAIN/$P" "$T/bin" "$T/plain/$P"
cp "$HERE"/../*.sh "$MAIN/govdata/scripts/"
cp "$HERE"/*.sh "$HERE"/*.py "$MAIN/$P/"
echo "SELECT 1;" > "$MAIN/govdata/scripts/zzshared_dq.sql"
GIT() { env -i HOME="$T" PATH=/usr/bin:/bin git -c user.name=t -c user.email=t@example.invalid "$@"; }
GIT init -q "$MAIN" && GIT -C "$MAIN" add -A && GIT -C "$MAIN" commit -qm t \
  && GIT -C "$MAIN" worktree add -q "$WT" -b other || { echo "FAIL fixture repository"; exit 1; }
for c in aws psql gh curl duckdb rclone python3; do printf '#!/bin/sh\nexit 0\n' > "$T/bin/$c"; done
chmod +x "$T/bin/"*

# resolve <checkout> <expression> [env...] -> evaluates the expression with that checkout's common.sh
resolve() {
  local co=$1 expr=$2; shift 2
  env -i HOME="$T" PATH="$T/bin:/usr/bin:/bin" GOVDATA_TMPDIR="$T/tmp" "$@" \
    bash -c "source '$co/$P/common.sh' >/dev/null; $expr" 2>&1
}

for co in "$MAIN" "$WT"; do
  n=${co##*/}
  got=$(resolve "$co" shared_claim_dir)
  [ "$got" = "$MAIN/$P/runs/claims" ] && ok "$n: claims resolve to the main checkout" || bad "$n claims: $got"
  got=$(resolve "$co" "writer_pid_dir '$co/$P'")
  [ "$got" = "$MAIN/$P/runs/pids" ] && ok "$n: production writer pids resolve to the main checkout" || bad "$n pids: $got"
  got=$(resolve "$co" "writer_pid_dir '$co/$P'" GOVDATA_PARQUET_DIR=s3://zz-parquet-dq)
  [ "$got" = "$co/$P/runs/pids" ] && ok "$n: DQ-target pids stay in this checkout" || bad "$n dq pids: $got"
done
got=$(resolve "$WT" "pool_pid_dir '$WT/$P' ag:dq-rebuild geo:dq")
[ "$got" = "$WT/$P/runs/pids" ] && ok "an all-DQ pool queue stays in this checkout" || bad "dq pool: $got"
got=$(resolve "$WT" "pool_pid_dir '$WT/$P' ag:dq geo:2020")
[ "$got" = "$MAIN/$P/runs/pids" ] && ok "a pool queue with a production slot is host-wide" || bad "mixed pool: $got"
got=$(resolve "$WT" shared_claim_dir GIT_DIR="$T/nowhere" GIT_COMMON_DIR="$T/nowhere")
[ "$got" = "$MAIN/$P/runs/claims" ] && ok "inherited GIT_* variables do not redirect it" || bad "GIT_*: $got"
got=$(resolve "$WT" shared_claim_dir GOVDATA_CLAIM_DIR="$T/override")
[ "$got" = "$T/override" ] && ok "GOVDATA_CLAIM_DIR still overrides" || bad "override: $got"

# outside a git checkout there is no host-wide location to name: refuse, never use a private one
cp "$HERE"/common.sh "$T/plain/$P/"; cp "$HERE"/../*.sh "$T/plain/govdata/scripts/"
got=$(resolve "$T/plain" "set +e; shared_claim_dir; echo rc=\$?" GIT_CEILING_DIRECTORIES="$T")
[[ "$got" == *"rc=1"* && "$got" != *"/runs/claims"* ]] && ok "no git checkout: fails, names no directory" || bad "plain: $got"

run_dq() { # checkout -> $out, $rc
  out=$(env -i HOME="$T" PATH="$T/bin:/usr/bin:/bin" GOVDATA_TMPDIR="$T/tmp" \
    AWS_ACCESS_KEY_ID=x AWS_SECRET_ACCESS_KEY=y GOVDATA_CACHE_DIR="s3://zz-raw" \
    AWS_ENDPOINT_OVERRIDE=http://127.0.0.1:1 GOVDATA_DQ_RCLONE_REMOTE=zzremote \
    GOVDATA_DQ_BUCKET=zz-parquet-dq GOVDATA_DQ_TRACKER_BUCKET=zz-tracker-dq \
    timeout 60 bash "$1/$P/worker-dq-run.sh" zzshared --rebuild 2>&1 </dev/null); rc=$?
}
# a live holder that claimed from the main checkout
bash -c 'exec -a worker-dq-run.sh sleep 120' >/dev/null 2>&1 & HOLD=$!; sleep 0.3
resolve "$MAIN" "source '$MAIN/$P/schema-claim.sh'; claim_schema_years \"\$(shared_claim_dir)\" $HOLD \
  s3://zz-parquet-dq zzshared 0 9999 t worker-dq-run.sh" >/dev/null
run_dq "$WT"
[ $rc -eq 3 ] && [[ "$out" == *"worker-dq-run.sh pid $HOLD"* ]] \
  && ok "a DQ rebuild from a worktree is refused by a holder in the main checkout" || bad "rc=$rc $out"

# every script that registers or reads writer guards takes the directory from the resolver
stray=$(grep -nE '(SCRIPT_DIR[^ "]*/runs/(pids|claims))' \
  "$HERE"/{run-pool,worker,worker-edu,worker-patents,worker-lands,worker-health,worker-cyber,worker-dq-run,force-reprocess,fix-sec}.sh \
  "$HERE"/../orphan-file-cleanup.sh)
[ -z "$stray" ] && ok "no guard script builds a per-checkout pids or claims path" || bad "per-checkout path: $stray"

exit $fail
