#!/bin/bash
# Guards the publication of never-published tables (govdata-ops#2687): a table with a MinIO pointer and no
# publish stamp is published before the first schema is drained, including tables of schemas walked later; a
# stamped table and a folder without a pointer are left to the normal flow. Runs the real sync-to-r2.sh in
# --dry-run against a stub rclone (no network, throwaway $HOME).
set -u
SCRIPT="${1:-$(cd "$(dirname "$0")" && pwd)/sync-to-r2.sh}"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/bin" "$T/home/.r2-sync-state"
cat > "$T/bin/rclone" <<'STUB'
#!/bin/bash
# The pointer reads put global flags before the subcommand.
while [[ "$1" == --* ]]; do shift 2; done
last="${@: -1}"
case "$1" in
  lsf)
    if [[ " $* " == *" -R "* ]]; then date -d '1 hour ago' '+%Y-%m-%d %H:%M:%S'; exit 0; fi
    if [[ " $* " == *" --files-only "* ]]; then
      [[ "$last" == */metadata/ ]] && echo v1.metadata.json
      exit 0
    fi
    if   [[ "$last" =~ ^[a-z0-9_]+:[A-Za-z0-9._-]+$ ]];        then printf 'first/\nlater/\n'
    elif [[ "$last" =~ ^[a-z0-9_]+:[A-Za-z0-9._-]+/first$ ]]; then printf 'old/\n'
    elif [[ "$last" =~ ^[a-z0-9_]+:[A-Za-z0-9._-]+/later$ ]]; then printf 'newtab/\nnohint/\n'
    fi
    exit 0 ;;
  cat)
    # cat <table>/metadata --files-from-raw - : every table but nohint has a pointer.
    cat > /dev/null
    [[ "$*" == */nohint/metadata* ]] || echo 1
    exit 0 ;;
  *) exit 0 ;;
esac
STUB
chmod +x "$T/bin/rclone"
echo 1 > "$T/home/.r2-sync-state/.closure-verified-first-old"
export PROD_AWS_ACCESS_KEY_ID=test PROD_AWS_SECRET_ACCESS_KEY=test PROD_AWS_ENDPOINT_OVERRIDE=http://127.0.0.1:1
export HOME="$T/home" PATH="$T/bin:$PATH"
export GOVDATA_R2_SYNC_PRIORITY_SCHEMAS=first
fail=0
ck() { if eval "$2"; then echo "ok   $1"; else echo "FAIL $1"; fail=1; fi; }
timeout 150 bash "$SCRIPT" --dry-run > "$T/p.log" 2>&1
new_line=$(grep -n -m1 "never published to R2, publishing now: newtab$" "$T/p.log" | cut -d: -f1)
slice_line=$(grep -n -m1 "\[first\] slice " "$T/p.log" | cut -d: -f1)
ck "the new table of a later schema is published"            '[ -n "$new_line" ]'
ck "it is published before the first schema's first slice"   '[ -n "$new_line" ] && [ -n "$slice_line" ] && [ "$new_line" -lt "$slice_line" ]'
ck "a stamped table is not treated as new"                   '! grep -q "never published.* old" "$T/p.log"'
ck "a folder without a pointer is not published"             '! grep -q "nohint. would publish" "$T/p.log"'
[ "$fail" -eq 0 ] || cat "$T/p.log"
exit $fail
