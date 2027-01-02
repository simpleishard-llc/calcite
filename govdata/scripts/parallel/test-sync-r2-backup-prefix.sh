#!/bin/bash
# The whole-bucket R2 walks (sync, catch-up, staleness check, verify) leave the _backup/ prefix alone
# (govdata-ops#2770). Runs the real scripts against a stub rclone that records every call; no network,
# throwaway $HOME.
set -u
D="$(cd "$(dirname "$0")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/bin" "$T/home"
cat > "$T/bin/rclone" <<'STUB'
#!/bin/bash
echo "$*" >> "$STUB_LOG"
[[ " $* " == *" lsf "* ]] || exit 0
last="${@: -1}"
if [[ " $* " == *" -R "* ]]; then echo "2026-10-01 00:00:00"; exit 0; fi
if [[ "$last" == */metadata/ ]]; then echo v1.metadata.json; exit 0; fi
if   [[ "$last" =~ ^[a-z0-9_]+:[A-Za-z0-9._-]+/?$ ]]; then printf '_backup/\ncrime/\n'
elif [[ "$last" =~ /(crime|_backup)$ ]];               then printf 'removals/\n'
fi
exit 0
STUB
chmod +x "$T/bin/rclone"
export PROD_AWS_ACCESS_KEY_ID=test PROD_AWS_SECRET_ACCESS_KEY=test PROD_AWS_ENDPOINT_OVERRIDE=http://127.0.0.1:1
export HOME="$T/home" PATH="$T/bin:$PATH"
fail=0
ck() { if eval "$2"; then echo "ok   $1"; else echo "FAIL $1"; fail=1; fi; }

for s in sync-to-r2.sh catchup-sync-r2.sh check-r2-sync-staleness.sh verify-r2-sync.sh; do
  export STUB_LOG="$T/$s.calls"; : > "$STUB_LOG"
  timeout 150 bash "$D/$s" > "$T/$s.out" 2>&1
  ck "$s walks the published schema"   'grep -q "crime" "$STUB_LOG" "$T/$s.out"'
  ck "$s makes no call into _backup"   '! grep -q "_backup" "$STUB_LOG"'
  ck "$s reports nothing about _backup" '! grep -q "\[_backup\|── _backup" "$T/$s.out"'
done
exit $fail
