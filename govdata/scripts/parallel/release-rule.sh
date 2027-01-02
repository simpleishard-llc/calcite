#!/usr/bin/env bash
#
# release-rule.sh <catalog.json> — may a release be cut now? Exit 0: yes. Exit 1: no, and every
# reason is printed. Exit 2: usage. Read-only; no R2 requests.
#
#   1. The newest daily window ran every load to its end. run-scheduled.sh creates
#      runs/daily-outcome/<window> empty at the start of a daily window, and run-pool.sh writes it
#      once the daily queue has drained: "drained", then "failed <worker>" per failed load and
#      "unrun <worker>" per load that never ran. No "drained" line, or any "unrun" line: no release,
#      and no decision overrides that.
#   2. Failed loads need an explicit decision: a non-empty runs/release-decision/<window> saying why
#      each failure is understood and left its stored data intact. Then rerun
#      pre-daily-release.sh --release.
#   3. Every table of <catalog.json> (the seed's iceberg-schema-cache.json) is readable in public
#      storage: sync-to-r2.sh has published its pointer (.closure-verified-<schema>-<table>).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RUNS_DIR="${RELEASE_RUNS_DIR:-$SCRIPT_DIR/runs}"
STATE_DIR="${GOVDATA_R2_SYNC_STATE_DIR:-$HOME/.r2-sync-state}"

[ $# -eq 1 ] || { echo "Usage: $0 <catalog.json>" >&2; exit 2; }
catalog="$1"
held=0
hold() { echo "$*"; held=1; }

window=""
for f in "$RUNS_DIR"/daily-outcome/scheduled-daily-*; do
  [ -f "$f" ] && window="${f##*/}"   # the glob sorts by name, and names sort by start time
done
if [ -z "$window" ]; then
  hold "no daily window is recorded in $RUNS_DIR/daily-outcome"
else
  outcome="$RUNS_DIR/daily-outcome/$window"
  if ! grep -qx drained "$outcome"; then
    hold "$window: the daily did not run every load to its end"
  else
    unrun="$(sed -n 's/^unrun //p' "$outcome" | tr '\n' ' ')"
    failed="$(sed -n 's/^failed //p' "$outcome" | tr '\n' ' ')"
    [ -z "$unrun" ] || hold "$window: loads that did not run: $unrun"
    decision="$RUNS_DIR/release-decision/$window"
    if [ -n "$failed" ]; then
      if [ -s "$decision" ]; then
        echo "$window: failed loads ($failed) released by decision $decision: $(tr '\n' ' ' < "$decision")"
      else
        hold "$window: failed loads with no release decision ($decision): $failed"
      fi
    fi
  fi
fi

tables="$(jq -r '.tables | keys[]' "$catalog")" || { echo "the catalog $catalog cannot be read"; exit 1; }
[ -n "$tables" ] || { echo "the catalog $catalog lists no table"; exit 1; }
unpublished=""
while IFS= read -r path; do
  rel="${path#*://*/}"   # <schema>/<table>
  [[ "$rel" =~ ^[^/]+/[^/]+$ ]] || { hold "unrecognized table location in the catalog: $path"; continue; }
  [ -s "$STATE_DIR/.closure-verified-${rel%/*}-${rel#*/}" ] || unpublished+=" ${rel/\//.}"
done <<< "$tables"
[ -z "$unpublished" ] || hold "catalog tables not yet published to public storage:$unpublished"

exit "$held"
