#!/bin/bash
# govdata-ops#1774: a failing worker-health.sh group does not stop the groups after it, and the
# worker still exits with the failure. Runs the real worker script with the ETL launch, env loading
# and jar lookup replaced.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
RESOURCES="$(cd "$HERE/../../src/main/resources" && pwd)"
fail=0
ok()  { echo "ok   $1"; }
bad() { echo "FAIL $1"; fail=1; }

export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
SANDBOX="$(mktemp -d)"
trap 'rm -rf "$SANDBOX"' EXIT
cp "$HERE/worker-health.sh" "$SANDBOX/"
cat > "$SANDBOX/common.sh" <<STUB
source "$HERE/common.sh"
SCRIPT_DIR="$SANDBOX"
GOVDATA_ROOT="$HERE/../.."
load_env() { export GOVDATA_PARQUET_DIR=s3://test-dq GOVDATA_CACHE_DIR=s3://test-raw API_DATA_GOV=x; }
check_schema_year_conflict() { return 0; }
log_info() { echo "\$*"; }
schema_tables() {
  python3 - "$RESOURCES/\$(schema_yaml_resource "\$1")" <<'PY'
import sys, yaml
doc = yaml.safe_load(open(sys.argv[1]))
print(",".join(t["name"] for k in ("partitionedTables", "tables") for t in doc.get(k) or []))
PY
}
run_etl() {
  basename "\$1" .json >> "\$RUN_LOG"
  [ "\$(basename "\$1" .json)" != "\${FAIL_MODEL:-}" ] || return 2
}
STUB

export RUN_LOG="$SANDBOX/models.log"
run() {
  : > "$RUN_LOG"
  FAIL_MODEL="$1" AWS_ACCESS_KEY_ID=k bash "$SANDBOX/worker-health.sh" daily \
    > "$SANDBOX/out.log" 2>&1
}

run "" || bad "daily without a failure: worker failed: $(tail -3 "$SANDBOX/out.log")"
all="$(cat "$RUN_LOG")"
[ "$(wc -l < "$RUN_LOG")" -gt 1 ] && ok "daily launches every group" || bad "daily launched: $all"

first="$(head -1 "$RUN_LOG")"
run "$first"
rc=$?
[ "$rc" -eq 2 ] && ok "a failed group sets the worker exit code" || bad "exit code $rc, expected 2"
[ "$(cat "$RUN_LOG")" = "$all" ] && ok "groups after a failed one still run" \
  || bad "after $first failed, launched: $(tr '\n' ' ' < "$RUN_LOG")"
grep -q "failed groups: $first" "$SANDBOX/out.log" && ok "the failed group is named" \
  || bad "log does not name $first: $(tail -3 "$SANDBOX/out.log")"
exit $fail
