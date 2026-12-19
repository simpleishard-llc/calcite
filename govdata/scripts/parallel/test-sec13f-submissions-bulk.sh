#!/bin/bash
# use_sec_submissions_bulk: a zip on disk is used without a fetch; without one it is fetched, and
# a failed fetch is the caller's failure.
set -u
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
ok() { echo "ok - $1"; }
bad() { echo "FAIL - $1"; fail=1; }

eval "$(sed -n '/^use_sec_submissions_bulk() {/,/^}/p' "$HERE/common.sh")"

cat > "$tmp/fetch" <<EOS
#!/bin/bash
echo x >> "$tmp/calls"
[ -e "$tmp/refused" ] && exit 75
mkdir -p "\$1"; : > "\$1/submissions.zip"
EOS
chmod +x "$tmp/fetch"
export SEC_SUBMISSIONS_FETCH="$tmp/fetch" SEC_SUBMISSIONS_BULK_DIR="$tmp/bulk"

: > "$tmp/refused"; unset SEC_BULK_SUBMISSIONS_ZIP
use_sec_submissions_bulk; rc=$?
[ "$rc" -eq 75 ] && [ -z "${SEC_BULK_SUBMISSIONS_ZIP:-}" ] && ok "failed fetch is returned" || bad "rc=$rc"

rm "$tmp/refused" "$tmp/calls"
use_sec_submissions_bulk && [ "$SEC_BULK_SUBMISSIONS_ZIP" = "$tmp/bulk/submissions.zip" ] \
  && ok "absent zip is fetched and exported" || bad "not fetched"

rm "$tmp/calls"; unset SEC_BULK_SUBMISSIONS_ZIP
use_sec_submissions_bulk && [ ! -e "$tmp/calls" ] && [ -n "${SEC_BULK_SUBMISSIONS_ZIP:-}" ] \
  && ok "zip on disk is used with no fetch" || bad "refetched"
exit $fail
