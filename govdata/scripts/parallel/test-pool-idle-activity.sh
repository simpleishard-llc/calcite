#!/usr/bin/env bash
# run-pool.sh idle detection: which log content counts as worker activity, and the reported idle time.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
fail=0
ok()  { echo "ok   $1"; }
bad() { echo "FAIL $1"; fail=1; }

for fn in last_activity_line refresh_activity kill_and_requeue; do
  eval "$(awk -v f="$fn" '$0 ~ "^" f "\\(\\) \\{" {p=1} p {print} p && /^}/ {exit}' "$HERE/run-pool.sh")"
done
eval "$(grep -E '^ACTIVITY_WINDOW_BYTES=' "$HERE/run-pool.sh")"

SCRIPT_DIR="$tmp"
mkdir -p "$tmp/runs/w"
log="$tmp/runs/w/launch.log"
active_pids=(1); active_labels=(w); active_last_line=(""); active_last_time=(0)

app() { echo "12:00:00.$1 [main] INFO  x.Y - row $1" >> "$log"; }
gc()  { echo "[$1.000s][info][gc] GC($1) Pause Young 10M->5M(64M) 1.0ms" >> "$log"; }
# Poll once; succeeds if the poll counted as activity.
poll() { active_last_time[0]=0; refresh_activity; [ "${active_last_time[0]}" -ne 0 ]; }
gc_flood() { awk 'BEGIN { for (n = 0; n < 5000; n++) printf "[%d.000s][info][gc] GC(%d) Pause Young 10M->5M(64M) 1.0ms\n", n, n }' >> "$log"; }

: > "$log"
app 1; poll && ok "first line is activity" || bad "first line not seen"
printf '12:00:01.000 [main] WARN  o.a.pdfbox - table \0\0name\n' >> "$log"
poll && ok "line holding NUL bytes is activity" || bad "NUL line not seen"
for n in 2 3 4; do
  app "$n"
  poll && ok "growing after NUL bytes: row $n is activity" || bad "row $n after NUL looks idle"
done

gc 1; gc 2
poll && bad "GC lines counted as activity" || ok "GC lines are not activity"

app 5; poll || bad "row 5 not seen"
gc_flood
[ "$(wc -c < "$log")" -gt "$ACTIVITY_WINDOW_BYTES" ] || bad "log smaller than the window"
poll && bad "tail of only GC lines counted as activity" || ok "tail of only GC lines is not activity"
case "${active_last_line[0]}" in *"row 5") ok "last real line kept" ;; *) bad "last line: ${active_last_line[0]}" ;; esac

# A window that starts inside a long application line must not see its shifting remainder.
: > "$log"
{ printf '12:00:00.000 [main] INFO  x.Y - '; head -c "$ACTIVITY_WINDOW_BYTES" /dev/zero | tr '\0' 'a'
  printf ' WARN %s\n' "$(head -c 1000 /dev/zero | tr '\0' 'b')"; } >> "$log"
active_last_line=("previous")
gc 1; poll && bad "truncated first line counted as activity" || ok "truncated first line ignored"

log_info() { echo "$1" >> "$tmp/info"; }
_kill_worker_session() { :; }
remove_active() { :; }
now=$(date +%s)
active_starts=($(( now - 671 * 60 ))); active_last_time=($(( now - 61 * 60 ))); active_slots=(s:once)
active_timeout_secs=(3600); restart_count=0; total=0; queue=()
kill_and_requeue 0
grep -q "w idle 61m (limit 60m)" "$tmp/info" && ok "reports the idle time, not the uptime" || bad "message: $(cat "$tmp/info")"

exit "$fail"
