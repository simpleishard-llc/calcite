#!/usr/bin/env bash
# Years a slot writes, as seen by the schema+year conflict guard: a slot reaching the current year
# also writes the lookback years below it, except for the SEC schemas, which declare no lookback.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$HERE/common.sh" >/dev/null 2>&1
fail=0
cy=$(pipeline_date %Y); py=$((cy - 1))

expect() {
  local got
  got=$(_year_range_from_mode "$1" "$2")
  if [ "$got" = "$3" ]; then echo "PASS $2:$1 -> $3"; else echo "FAIL $2:$1 -> '$got', want '$3'"; fail=1; fi
}

expect daily econ "0 9999"
expect "$py" econ "$py $py"
expect "2018-$py" econ "2018 $py"
expect "$cy" econ "0 $cy"
expect "$py-$cy" econ "0 $cy"
expect "$cy" sec_primary "$cy $cy"
expect "$cy" sec "$cy $cy"

if grep -q '^[[:space:]]*lookbackPeriods:' "$HERE"/../../src/main/resources/sec/*.yaml; then
  echo "FAIL a SEC table declares lookbackPeriods: _year_range_from_mode must widen SEC slots"; fail=1
else
  echo "PASS no SEC table declares lookbackPeriods"
fi
exit $fail
