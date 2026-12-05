#!/bin/bash
# #1148: a historical-complete marker must go stale when the schema's table set for that slot changes.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
fail=0; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
ok()  { echo "ok   $1"; }
bad() { echo "FAIL $1"; fail=1; }

# fake jar zipped from $RES; "stage" rebuilds it from the current YAMLs
SCRIPT_DIR="$T/govdata/scripts/parallel"; RES="$T/res"; mkdir -p "$SCRIPT_DIR" "$RES/zz"
YAML="$RES/zz/zz-schema.yaml"
export SCRIPT_DIR GOVDATA_HISTORICAL_COMPLETE_DIR="$T/state" GOVDATA_JAR="$T/pool.jar"
stage() { rm -f "$GOVDATA_JAR"; (cd "$RES" && python3 -m zipfile -c "$GOVDATA_JAR" ./*); }
log_info()  { :; }
log_error() { echo "ERR $*" >&2; }
schema_yaml_resource() { echo "$1/$1-schema.yaml"; }
source "$HERE/historical-year-complete.sh"

cat > "$YAML" <<'Y'
tables:
  - name: snap_a
  - name: yr_a
    dimensions:
      year: {}
Y
stage
queue=(); hcy_enqueue zz once;  [ "${#queue[@]}" = 1 ] && ok "no marker: once slot queued" || bad "no marker queued"
hcy_mark_complete zz once; hcy_mark_complete zz 2020
queue=(); hcy_enqueue zz once; hcy_enqueue zz 2020
[ "${#queue[@]}" = 0 ] && ok "marker present, table set unchanged: skipped" || bad "unchanged skipped"

# a table in the source YAML that the pool's jar does not carry changes nothing
cat >> "$YAML" <<'Y'
  - name: snap_b
Y
queue=(); hcy_enqueue zz once
[ "${#queue[@]}" = 0 ] && ok "table not in the jar: slot still complete" || bad "source-only table (${queue[*]})"

# new once table staged into the jar: once slot reruns, year slot does not
stage
queue=(); hcy_enqueue zz once; hcy_enqueue zz 2020
[ "${queue[*]}" = "zz:once" ] && ok "new once table: once slot reruns, year slot skipped" || bad "new once table (${queue[*]})"

# a table gains a year dimension: year slot reruns
cat >> "$YAML" <<'Y'
  - name: yr_b
    dimensions:
      year: {}
Y
stage
queue=(); hcy_enqueue zz 2020
[ "${queue[*]}" = "zz:2020" ] && ok "new year table: year slot reruns" || bad "new year table (${queue[*]})"

# re-marking replaces the stale line instead of stacking
hcy_mark_complete zz once
[ "$(grep -c '^once ' "$T/state/zz.done")" = 1 ] && ok "re-mark leaves one once line" || bad "re-mark stacked"
queue=(); hcy_enqueue zz once; [ "${#queue[@]}" = 0 ] && ok "re-marked once slot skipped" || bad "re-marked"

# legacy bare marker stays valid
printf 'once\n2019\n' > "$T/state/leg.done"; mkdir -p "$RES/leg"; cp "$YAML" "$RES/leg/leg-schema.yaml"; stage
queue=(); hcy_enqueue leg once; hcy_enqueue leg 2019; [ "${#queue[@]}" = 0 ] && ok "legacy bare markers stay valid" || bad "legacy"

# a slot run and marked under an older jar reruns once the jar carries a newer table
printf 'tables:\n  - name: yr_a\n    dimensions:\n      year: {}\n' > "$YAML"; stage
printf '  - name: yr_c\n    dimensions:\n      year: {}\n' >> "$YAML"
hcy_mark_complete zz 2021
stage
queue=(); hcy_enqueue zz 2021
[ "${queue[*]}" = "zz:2021" ] && ok "marked under the older jar: reruns under the newer one" || bad "older jar marker (${queue[*]})"

# no jar: nothing is marked
GOVDATA_JAR="$T/absent.jar" hcy_mark_complete zz 2022 2>/dev/null && bad "marked without a jar" || ok "no jar: not marked"
grep -q '^2022' "$T/state/zz.done" && bad "2022 line written without a jar" || ok "no jar: no marker line"

# #1349: every sec pool slot resolves to a bundled schema YAML that exists
eval "$(sed -n '/^schema_yaml_resource()/,/^}/p' "$HERE/common.sh")"
REAL="$HERE/../../src/main/resources"
for slot in sec_primary sec_secondary sec_13f sec_prices; do
  rel=$(schema_yaml_resource "$slot")
  [ -f "$REAL/$rel" ] && ok "$slot resolves to an existing YAML" || bad "$slot YAML missing"
done
rel=$(schema_yaml_resource sec_13f); RES="$T/real"; mkdir -p "$RES/$(dirname "$rel")"; cp "$REAL/$rel" "$RES/$rel"; stage
fp=$(hcy_fingerprint sec_13f 2025) && [ -n "$fp" ] && ok "sec_13f:2025 fingerprints" || bad "sec_13f fingerprint"

exit $fail
