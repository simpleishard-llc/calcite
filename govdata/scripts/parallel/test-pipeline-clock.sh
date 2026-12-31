#!/usr/bin/env bash
# The scripts and the Java side (PipelineClock) share one calendar, UTC: on a host behind UTC
# the evening of December 31 already belongs to the new year.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TZ=America/New_York
unset GOVDATA_INCREMENTAL_START_YEAR GOVDATA_START_YEAR GOVDATA_END_YEAR GOVDATA_TABLES
source "$HERE/common.sh" >/dev/null 2>&1
set +e
fail=0

# Pin the clock: every `date` call without its own -d reads $NOW (epoch seconds).
date() {
  local a
  for a in "$@"; do [ "$a" = "-d" ] && { command date "$@"; return; }; done
  command date -d "@$NOW" "$@"
}

expect() {
  if [ "$2" = "$3" ]; then echo "PASS $1 -> $3"; else echo "FAIL $1 -> '$2', want '$3'"; fail=1; fi
}

# 2026-12-31 18:59:59 and 19:00:00 Eastern: either side of the UTC New Year.
NOW=$(command date -u -d '2026-12-31 23:59:59' +%s)
expect "before: year" "$(pipeline_date %Y)" 2026
expect "before: month" "$(pipeline_date %m)" 12
expect "before: dq start year" "$(get_dq_start_year econ)" 2024
expect "before: slot 2026 range" "$(_year_range_from_mode 2026 econ)" "0 2026"

NOW=$(command date -u -d '2027-01-01 00:00:00' +%s)
expect "after: host still in old year" "$(date +%Y)" 2026
expect "after: year" "$(pipeline_date %Y)" 2027
expect "after: month" "$(pipeline_date %m)" 01
expect "after: dq start year" "$(get_dq_start_year econ)" 2025
expect "after: slot 2026 range" "$(_year_range_from_mode 2026 econ)" "2026 2026"
expect "after: slot 2027 range" "$(_year_range_from_mode 2027 econ)" "0 2027"

# Every year, month or quarter in the pipeline scripts goes through pipeline_date.
direct=$(git -C "$HERE" grep -nE '\$\(date \+.?%-?[Ym]\)' -- '*.sh' ':!test-*' ':!monitor-*')
expect "no host-zone calendar reads" "$direct" ""

# The release-window checker reads year and month from the same calendar.
got=$(python3 - "$HERE/check-release-window.py" <<'PY'
import datetime, importlib.util, sys

spec = importlib.util.spec_from_file_location("crw", sys.argv[1])
crw = importlib.util.module_from_spec(spec)
spec.loader.exec_module(crw)

class Clock(datetime.datetime):
    @classmethod
    def now(cls, tz=None):
        return datetime.datetime(2027, 1, 1, tzinfo=datetime.timezone.utc)

class HostDate(datetime.date):
    @classmethod
    def today(cls):
        return datetime.date(2026, 12, 31)

crw.datetime.datetime, crw.datetime.date = Clock, HostDate
# Odd year and January hold only for the UTC date; Thursday (4) only for the host's.
schema = {"tables": [{"name": "t", "releaseWindow":
                      {"yearParity": "odd", "months": [1], "dow": [4]}}]}
crw.yaml.safe_load = lambda _: schema
print(crw.check(sys.argv[1], "t", False))
PY
)
expect "release window after the UTC New Year" "$got" 0
exit $fail
