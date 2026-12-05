#!/usr/bin/env bash
# The R2 sync reads version-hint.text and metadata json by key: no listing of metadata/, an absent
# key is rc 4, and a failed read is a failure (never "no pointer"). Runs against a local
# `rclone serve s3`, tracing the requests rclone sends.
set -uo pipefail
command -v rclone >/dev/null || export PATH="$HOME/.local/bin:$PATH"
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
T=$(mktemp -d); SRV=""
trap '[ -z "$SRV" ] || kill "$SRV" 2>/dev/null; rm -rf "$T"' EXIT
# shellcheck disable=SC1091
source "$DIR/common.sh"
set +e
fail=0
ok() { if eval "$2"; then echo "ok   $1"; else echo "FAIL $1"; fail=1; fi; }
log_info() { :; }
log_error() { echo "$*" >> "$T/errors"; }

B="$T/root/bkt/s"
mkdir -p "$B/t/metadata" "$B/bad/metadata" "$B/nohint/metadata"
printf '7' > "$B/t/metadata/version-hint.text"
printf 'garbage' > "$B/bad/metadata/version-hint.text"
for i in 1 2 3; do echo "{}" > "$B/t/metadata/v$i.metadata.json"; done
PORT=$(( 20000 + $$ % 20000 ))
rclone serve s3 "$T/root" --addr "127.0.0.1:$PORT" >"$T/serve.log" 2>&1 &
SRV=$!
export RCLONE_CONFIG="$T/rclone.conf"
printf '[s]\ntype = s3\nprovider = Other\nendpoint = http://127.0.0.1:%s\nno_check_bucket = true\n[down]\ntype = s3\nprovider = Other\nendpoint = http://127.0.0.1:1\n' "$PORT" > "$RCLONE_CONFIG"
for _ in $(seq 50); do rclone lsf s:bkt >/dev/null 2>&1 && break; sleep 0.2; done

export RCLONE_DUMP=headers RCLONE_LOG_LEVEL=DEBUG RCLONE_LOG_FILE="$T/trace"
listed() { grep -qE 'GET /[^ ]*(list-type=|delimiter=)' "$T/trace"; }

: > "$T/trace"; v=$(r2_read_pointer 30 s:bkt/s/t 2>/dev/null); rc=$?
ok "pointer is read"                      '[ "$rc" -eq 0 ] && [ "$v" = 7 ]'
ok "the trace records the key request"    'grep -q "GET /bkt/s/t/metadata/version-hint.text" "$T/trace"'
ok "pointer read lists nothing"           '! listed'
: > "$T/trace"; r2_cat_object 30 s:bkt/s/t/metadata/v2.metadata.json >/dev/null 2>&1; rc=$?
ok "metadata json read lists nothing"     '[ "$rc" -eq 0 ] && ! listed'
: > "$T/trace"; r2_read_pointer 30 s:bkt/s/nohint >/dev/null 2>&1; rc=$?
ok "absent pointer is rc 4, no listing"   '[ "$rc" -eq 4 ] && ! listed'
r2_read_pointer 30 s:bkt/s/bad >/dev/null 2>&1; rc=$?
ok "a non-numeric pointer is a failure"   '[ "$rc" -eq 1 ]'
unset RCLONE_DUMP RCLONE_LOG_LEVEL RCLONE_LOG_FILE
out=$(r2_read_pointer 3 down:bkt/s/t 2>/dev/null); rc=$?
ok "an unreachable endpoint is a failure (rc=$rc)" '[ "$rc" -ne 0 ] && [ "$rc" -ne 4 ] && [ -z "$out" ]'

# row-drop guard: a published pointer that cannot be read holds, it is not a first publish
export GOVDATA_R2_SYNC_STATE_DIR="$T/state"
r2_read_pointer() { return 124; }
r2_pointer_guard s s bkt s t 7; rc=$?
ok "guard holds when the R2 pointer cannot be read" '[ "$rc" -ne 0 ] && grep -q "cannot read the R2 pointer" "$T/errors"'

# pointer capture: a failed read is reported, the other tables are still captured
sed -n '/^_capture_pins() {/,/^}/p' "$DIR/sync-to-r2.sh" > "$T/pins.sh"; source "$T/pins.sh"
_lsf() { printf 'a/\nbroken/\nnone/\nz/\n'; }
_is_excluded() { return 1; }
r2_read_pointer() { case "$2" in */broken) return 124 ;; */none) return 4 ;; *) echo 5 ;; esac; }
MINIO_REMOTE=s; BUCKETS=(bkt); : > "$T/errors"
pins=$(_capture_pins s); rc=$?
ok "capture fails when a pointer read fails"  '[ "$rc" -ne 0 ] && grep -q "s/broken" "$T/errors"'
ok "capture keeps the readable tables"        '[ "$pins" = "$(printf "a\t5\nz\t5")" ]'
exit $fail
