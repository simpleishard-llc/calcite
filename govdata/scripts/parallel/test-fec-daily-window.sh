#!/bin/bash
# govdata-ops#1763: the fec daily window starts one year before the incremental year, so the cycle
# that just ended is inside it during the following year. Runs the real worker.sh with env loading
# and the ETL launch replaced.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
fail=0

export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
SANDBOX="$(mktemp -d)"
trap 'rm -rf "$SANDBOX"' EXIT
cp "$HERE/worker.sh" "$SANDBOX"/
cat > "$SANDBOX/common.sh" <<STUB
source "$HERE/common.sh"
SCRIPT_DIR="$SANDBOX"
GOVDATA_ROOT="$HERE/../.."
load_env() { export GOVDATA_DQ=true GOVDATA_PARQUET_DIR=s3://test-dq GOVDATA_CACHE_DIR=s3://test-raw; }
tracker_operand_json() { echo '"trackerStub": true'; }
log_info() { :; }
run_etl_inline() { echo "\${GOVDATA_START_YEAR:-}:\${GOVDATA_END_YEAR:-}" > "$SANDBOX/window"; }
STUB

# expect <label> <incremental year> <mode> <start:end>
expect() {
  local label=$1 year=$2 mode=$3 want=$4 got
  rm -f "$SANDBOX/window"
  if ! env -u GOVDATA_START_YEAR -u GOVDATA_END_YEAR GOVDATA_INCREMENTAL_START_YEAR="$year" \
      bash "$SANDBOX/worker.sh" fec "$mode" > "$SANDBOX/out.log" 2>&1; then
    echo "FAIL $label: worker failed: $(tail -3 "$SANDBOX/out.log")"; fail=1; return
  fi
  got="$(cat "$SANDBOX/window")"
  if [ "$got" = "$want" ]; then echo "ok   $label"; else echo "FAIL $label: window '$got'"; fail=1; fi
}

expect "daily, odd year"  2027 daily     "2026:"
expect "daily, even year" 2028 daily     "2027:"
expect "single year"      2027 2026      "2026:2026"
expect "historical"       2027 historical "2010:"
exit $fail
