#!/usr/bin/env bash
# sec-cooldown.sh replaces the cool-down marker whole: a concurrent reader never sees it empty or
# partial, and no temporary file is left beside it.
set -uo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT
export GOVDATA_TMPDIR="$work"
# shellcheck source=sec-cooldown.sh
. "$here/sec-cooldown.sh"
sec_cooldown_init
fail=0
sec_cooldown_block ""
( while [ ! -e "$work/done" ]; do sec_cooldown_block ""; done ) &
writer=$!
bad=0
for _ in $(seq 3000); do
  v=""; IFS= read -r v < "$SEC_BLOCK_FILE"
  [[ "$v" =~ ^[0-9]{13}$ ]] || bad=$((bad + 1))
done
: > "$work/done"; wait "$writer"
if [ "$bad" -eq 0 ]; then echo "PASS reader always sees a whole marker"; else echo "FAIL $bad of 3000 reads saw a partial marker"; fail=1; fi
left=$(compgen -G "$SEC_BLOCK_FILE.*")
if [ -z "$left" ]; then echo "PASS no temporary file left"; else echo "FAIL left: $left"; fail=1; fi
exit $fail
