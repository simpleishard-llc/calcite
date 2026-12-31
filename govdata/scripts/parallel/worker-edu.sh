#!/usr/bin/env bash
#
# Licensed to the Apache Software Foundation (ASF) under one or more
# contributor license agreements.  See the NOTICE file distributed with
# this work for additional information regarding copyright ownership.
# The ASF licenses this file to you under the Apache License, Version 2.0
# (the "License"); you may not use this file except in compliance with
# the License.  You may obtain a copy of the License at
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"
load_env

MODE="${1:-}"
if [ -z "$MODE" ]; then
  echo "Usage: $0 <historical|daily> [--force]" >&2
  exit 1
fi

FORCE=${FORCE:-false}
for arg in "${@:2}"; do
  [ "$arg" = "--force" ] && FORCE=true
done
export FORCE

WORKER_ID="worker-edu-${MODE}"
MODEL_DIR="$SCRIPT_DIR/runs/$WORKER_ID/models"
mkdir -p "$MODEL_DIR"

# Self-contained schema+year conflict guard, same pattern worker.sh uses: this script is
# run directly (not only through run-pool.sh), so it registers its own PID per schema and
# calls check_schema_year_conflict itself rather than relying on the pool's admission
# check, which never runs for a direct invocation.
PID_DIR="$(writer_pid_dir "$SCRIPT_DIR")"
mkdir -p "$PID_DIR"
read -r _self_start_year _self_end_year <<< "$(_year_range_from_mode "$MODE" "edu")"
# Check the suffixed (pool-launched) form first, same fix as worker.sh (#744): a
# pool-launched invocation always has a freshly-written suffixed pid file, but the plain
# ${WORKER_ID}.pid path can be a stale leftover from an unrelated earlier invocation and
# must not be checked first.
_existing_worker_pid=""
_existing_pid_file=$(ls -t "$PID_DIR/${WORKER_ID}".*.pid 2>/dev/null | head -1) || true
[ -n "$_existing_pid_file" ] || { [ -f "$PID_DIR/${WORKER_ID}.pid" ] && _existing_pid_file="$PID_DIR/${WORKER_ID}.pid"; }
[ -n "$_existing_pid_file" ] && [ -f "$_existing_pid_file" ] \
  && _existing_worker_pid=$(head -1 "$_existing_pid_file" 2>/dev/null | tr -d '[:space:]')
_is_pool_launched=false
if [ -n "$_existing_worker_pid" ] && kill -0 "$_existing_worker_pid" 2>/dev/null; then
  _is_pool_launched=true
fi
# Skip conflict check if this is a pool-launched worker (pool already checked at admission time)
if [ "$_is_pool_launched" = false ]; then
  if ! check_schema_year_conflict "$PID_DIR" "edu" "$_self_start_year" "$_self_end_year"; then
    exit 1
  fi
fi
if [ -z "$_existing_worker_pid" ] || ! kill -0 "$_existing_worker_pid" 2>/dev/null; then
  echo $$ > "$PID_DIR/${WORKER_ID}.pid"
  touch "$PID_DIR/${WORKER_ID}.foreground"
  rm -f "$PID_DIR/${WORKER_ID}.exit"
  _worker_cleanup_self_registration() {
    echo $? > "$PID_DIR/${WORKER_ID}.exit" 2>/dev/null
    rm -f "$PID_DIR/${WORKER_ID}.foreground" 2>/dev/null
  }
  trap _worker_cleanup_self_registration EXIT
fi

EDU_SCHEMA_YAML="$GOVDATA_ROOT/src/main/resources/edu/edu-schema.yaml"

# ── helpers ──────────────────────────────────────────────────────────────────
# table_in_window reads releaseWindow: from edu-schema.yaml via check-release-window.py

run_edu_model() {
  local model_name=$1 enabled_tables=$2 start_year=$3 end_year=${4:-}

  # Every group funnels through here, so GOVDATA_TABLES (--tables) is applied once: a group
  # with none of the requested tables is skipped, not run.
  enabled_tables="$(drop_tables_unknown_to_jar edu "$(echo "$enabled_tables" | tr -d '" ')")" || return 1
  enabled_tables="$(filter_enabled_tables "$enabled_tables")"
  if [ -z "$enabled_tables" ]; then
    log_info "$WORKER_ID: skipping $model_name — no tables to run (GOVDATA_TABLES=${GOVDATA_TABLES:-})"
    return 0
  fi

  local model_file="$MODEL_DIR/${model_name}.json"
  local parquet_dir="${EDU_PARQUET_DIR:-${GOVDATA_PARQUET_DIR}}"
  local cache_dir="${EDU_CACHE_DIR:-${GOVDATA_CACHE_DIR}/edu}"
  local end_year_json=""
  [ -n "$end_year" ] && end_year_json=",
      \"endYear\": ${end_year}"

  cat > "$model_file" <<ENDJSON
{
  "version": "1.0",
  "defaultSchema": "edu",
  "schemas": [{
    "name": "edu",
    "type": "custom",
    "factory": "org.apache.calcite.adapter.govdata.GovDataSchemaFactory",
    "operand": {
      "dataSource": "edu",
      "directory": "${parquet_dir}",
      "cacheDirectory": "${cache_dir}",
      "autoDownload": true,
      "ignoreReleaseWindow": true,
      "startYear": ${start_year}${end_year_json},
      "enabledTables": [${enabled_tables}],
      "s3Config": {
        "accessKeyId": "${AWS_ACCESS_KEY_ID:-}",
        "secretAccessKey": "\${AWS_SECRET_ACCESS_KEY}",
        "endpoint": "${AWS_ENDPOINT_OVERRIDE:-}",
        "region": "${AWS_REGION:-us-east-1}"
      }
    }
  }]
}
ENDJSON

  log_info "$WORKER_ID: running $model_name"
  run_etl "$model_file" "$WORKER_ID"
}

# Catch every schema table none of the cadence functions above cover — see
# unassigned_schema_tables in common.sh (the same protection worker-health.sh/worker-lands.sh
# have; a table added to edu-schema.yaml without a matching run_edu_model call here would
# otherwise never be dispatched by anything, with no error). Checked on every full backfill.
run_ungrouped_edu_tables() {
  local start="$1" end="$2" unassigned _t quoted=""
  unassigned="$(unassigned_schema_tables edu all \
    "k12|ccd_districts,ccd_schools,ccd_school_enrollment_race" \
    "assessments|naep_scores,naep_achievement_levels,crdc_schools,district_assessments" \
    "ipeds|ipeds_institutions,ipeds_completions,ipeds_financials,ipeds_financial_aid,ipeds_net_price_by_income,ipeds_tuition,ipeds_fall_enrollment,ipeds_retention,ipeds_admissions,ipeds_12month_enrollment,ipeds_12month_dual_enrollment,ipeds_12month_distance_enrollment,ipeds_12month_instructional_activity" \
    "libraries|library_outlets" \
    "pss|private_schools" \
    "f33|f33_district_finance" \
    "idea|district_special_ed_counts" \
    "crdc-el|district_el_enrollment" \
    "crdc-discipline|crdc_discipline" \
    "edfacts-ca|edfacts_chronic_absenteeism" \
    "homeless|homeless_students" \
    "scorecard|college_scorecard,college_scorecard_programs,college_scorecard_latest" \
    "fsa|fsa_pslf_discharge_summary,fsa_loan_portfolio_status,fsa_loan_delinquency,fsa_repayment_plan_portfolio,fsa_nonpayment_rates,fsa_title_iv_loan_volume" \
    "sevis|sevis_student_counts" \
    "college-going|state_college_going_rates,immediate_college_enrollment" \
    "teacher-staffing|teacher_shortage_areas,spp_staffing_indicators" \
    "teacher-salaries|teacher_salaries" \
    "wage-index|district_wage_index")" || return 1

  [ -n "$unassigned" ] || return 0
  IFS=',' read -ra _un <<< "$unassigned"
  for _t in "${_un[@]}"; do
    [ -n "$_t" ] && quoted="${quoted}\"${_t}\","
  done
  log_info "$WORKER_ID: WARNING — edu-schema.yaml declares tables in no worker cadence: ${unassigned}. Assign them to a cadence in worker-edu.sh."
  run_edu_model "edu-ungrouped" "${quoted%,}" "$start" "$end"
}

# ── modes ─────────────────────────────────────────────────────────────────────

INCREMENTAL_YEAR=${GOVDATA_INCREMENTAL_START_YEAR:-$(pipeline_date %Y)}

# Edu's only modes are the universal historical/daily that the pool and run-all-dq
# drive every schema with. Edu has no true daily source, so it maps that vocabulary
# onto its data cadences (full backfill / current annual / current biennial), each
# factored into a function so 'daily' can compose the annual + biennial cadences.

run_historical_cadence() {
  local START END
  START=${GOVDATA_START_YEAR:-2010}
  END=$((INCREMENTAL_YEAR - 1))
  # No release-window checks — initial always runs the full historical load.

  run_edu_model "edu-initial-k12" \
    '"ccd_districts", "ccd_schools", "ccd_school_enrollment_race"' "$START" "$END"

  run_edu_model "edu-initial-assessments" \
    '"naep_scores", "naep_achievement_levels", "crdc_schools", "district_assessments"' "$START" "$END"

  run_edu_model "edu-initial-ipeds" \
    '"ipeds_institutions", "ipeds_completions", "ipeds_financials", "ipeds_financial_aid", "ipeds_net_price_by_income", "ipeds_tuition", "ipeds_fall_enrollment", "ipeds_retention", "ipeds_admissions", "ipeds_12month_enrollment", "ipeds_12month_dual_enrollment", "ipeds_12month_distance_enrollment", "ipeds_12month_instructional_activity"' "$START" "$END"

  run_edu_model "edu-initial-libraries" \
    '"library_outlets"' "$START" "$END"

  run_edu_model "edu-initial-pss" \
    '"private_schools"' "$START" "$END"

  run_edu_model "edu-initial-f33" \
    '"f33_district_finance"' "$START" "$END"

  run_edu_model "edu-initial-idea" \
    '"district_special_ed_counts"' "$START" "$END"
  run_edu_model "edu-initial-crdc-el" \
    '"district_el_enrollment"' "$START" "$END"
  run_edu_model "edu-initial-crdc-discipline" \
    '"crdc_discipline"' "$START" "$END"
  run_edu_model "edu-initial-edfacts-ca" \
    '"edfacts_chronic_absenteeism"' "$START" "$END"
  run_edu_model "edu-initial-homeless" \
    '"homeless_students"' "$START" "$END"

  if [ -n "${API_DATA_GOV:-}" ]; then
    run_edu_model "edu-initial-scorecard" \
      '"college_scorecard", "college_scorecard_programs", "college_scorecard_latest"' "$START" "$END"
  else
    log_info "$WORKER_ID: API_DATA_GOV not set — skipping college_scorecard tables"
  fi

  # fsa_pslf_discharge_summary has no year dimension (dataset_type: snapshot, a single
  # fixed-URL workbook re-fetched wholesale each run) — start/end are unused by this table
  # but run_edu_model always takes them.
  run_edu_model "edu-initial-fsa" \
    '"fsa_pslf_discharge_summary","fsa_loan_portfolio_status","fsa_loan_delinquency","fsa_repayment_plan_portfolio","fsa_nonpayment_rates"' "$START" "$END"
  run_edu_model "edu-initial-fsa-volume" '"fsa_title_iv_loan_volume"' "$START" "$END"

  # sevis_student_counts: snapshot of DHS's monthly SEVIS feed, no year dimension (same as fsa).
  run_edu_model "edu-initial-sevis" '"sevis_student_counts"' "$START" "$END"

  run_edu_model "edu-initial-college-going" \
    '"state_college_going_rates", "immediate_college_enrollment"' "$START" "$END"

  # teacher_shortage_areas is year-partitioned (TSA school years from 1990); spp_staffing_indicators
  # is a snapshot (start/end unused for it).
  run_edu_model "edu-initial-teacher-staffing" \
    '"teacher_shortage_areas", "spp_staffing_indicators"' "$START" "$END"

  # teacher_salaries: NCES Digest table 211.60 editions 2017-2022, a frozen snapshot with no year
  # dimension (NCES stopped publishing the table after the 2022 edition).
  run_edu_model "edu-initial-teacher-salaries" '"teacher_salaries"' "$START" "$END"

  # district_wage_index: NCES CWIFT 2015-2022, a frozen snapshot (the index ended with 2022).
  run_edu_model "edu-initial-wage-index" '"district_wage_index"' "$START" "$END"

  run_ungrouped_edu_tables "$START" "$END"
}

run_annual_cadence() {
  local START=$INCREMENTAL_YEAR
  export GOVDATA_START_YEAR="${INCREMENTAL_YEAR}"
  # Each sub-run is gated independently — unrelated sources don't block each other.

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "ccd_districts"; then
    run_edu_model "edu-annual-k12" \
      '"ccd_districts", "ccd_schools", "ccd_school_enrollment_race"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "college_scorecard"; then
    if [ -n "${API_DATA_GOV:-}" ]; then
      run_edu_model "edu-annual-scorecard" \
        '"college_scorecard", "college_scorecard_programs"' "$START"
    else
      log_info "$WORKER_ID: API_DATA_GOV not set — skipping college_scorecard tables"
    fi
  fi

  # college_scorecard_latest: no releaseWindow (the publisher updates latest.* on no fixed
  # calendar); freshness: hash writes only when the values changed.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "college_scorecard_latest"; then
    if [ -n "${API_DATA_GOV:-}" ]; then
      run_edu_model "edu-annual-scorecard-latest" '"college_scorecard_latest"' "$START"
    else
      log_info "$WORKER_ID: API_DATA_GOV not set — skipping college_scorecard_latest"
    fi
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "ipeds_institutions"; then
    run_edu_model "edu-annual-ipeds-core" \
      '"ipeds_institutions", "ipeds_completions", "ipeds_tuition", "ipeds_fall_enrollment", "ipeds_retention", "ipeds_admissions", "ipeds_12month_enrollment", "ipeds_12month_dual_enrollment", "ipeds_12month_distance_enrollment", "ipeds_12month_instructional_activity"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "ipeds_financials"; then
    run_edu_model "edu-annual-ipeds-finance" \
      '"ipeds_financials"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "ipeds_financial_aid"; then
    run_edu_model "edu-annual-ipeds-financial-aid" \
      '"ipeds_financial_aid", "ipeds_net_price_by_income"' "$START"
  fi

  # library_outlets' year dimension is a plain bounded range on GOVDATA_START_YEAR/END_YEAR
  # (same demarc as everything else), not a yearRange — re-verifying the whole range here
  # (gated to its releaseWindow) is how it picks up a revised current year.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "library_outlets"; then
    run_edu_model "edu-annual-libraries" \
      '"library_outlets"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "f33_district_finance"; then
    run_edu_model "edu-annual-f33" \
      '"f33_district_finance"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "district_special_ed_counts"; then
    run_edu_model "edu-annual-idea" \
      '"district_special_ed_counts"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "edfacts_chronic_absenteeism"; then
    run_edu_model "edu-annual-edfacts-ca" \
      '"edfacts_chronic_absenteeism"' "$START"
  fi

  # teacher_shortage_areas: states revise their designations through the year, so the daily
  # cadence re-fetches INCREMENTAL_YEAR onward (overwritePartitions replaces each year).
  # spp_staffing_indicators: snapshot + etag, a cheap no-op until NCES republishes.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "teacher_shortage_areas"; then
    run_edu_model "edu-annual-teacher-staffing" \
      '"teacher_shortage_areas", "spp_staffing_indicators"' "$START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "homeless_students"; then
    run_edu_model "edu-annual-homeless" \
      '"homeless_students"' "$START"
  fi

  # fsa_pslf_discharge_summary: no releaseWindow (freshness: etag skips the re-fetch itself
  # when FSA hasn't republished) — table_in_window returns true unconditionally for a table
  # with no releaseWindow declared, so this runs every daily cadence, cheaply.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "fsa_pslf_discharge_summary"; then
    run_edu_model "edu-annual-fsa" \
      '"fsa_pslf_discharge_summary"' "$START"
  fi

  # fsa_loan_portfolio_status / fsa_loan_delinquency: same snapshot + etag pattern as above.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "fsa_loan_portfolio_status"; then
    run_edu_model "edu-annual-fsa-loans" \
      '"fsa_loan_portfolio_status","fsa_loan_delinquency","fsa_repayment_plan_portfolio","fsa_nonpayment_rates"' "$START"
  fi

  # teacher_salaries: frozen snapshot (last NCES edition is 2022); freshness: etag skips it
  # once loaded.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "teacher_salaries"; then
    run_edu_model "edu-annual-teacher-salaries" '"teacher_salaries"' "$START"
  fi

  # district_wage_index: frozen snapshot (the index ended with 2022); freshness: etag skips it
  # once loaded.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "district_wage_index"; then
    run_edu_model "edu-annual-wage-index" '"district_wage_index"' "$START"
  fi

  # fsa_title_iv_loan_volume: quarterly workbooks; lookbackPeriods widens back over the quarters
  # FSA restates, and freshness: last_modified skips the unchanged ones.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "fsa_title_iv_loan_volume"; then
    run_edu_model "edu-annual-fsa-volume" '"fsa_title_iv_loan_volume"' "$START"
  fi

  # sevis_student_counts: DHS republishes the feed monthly; freshness: etag skips an unchanged
  # page and the daily cadence picks up the new month.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "sevis_student_counts"; then
    run_edu_model "edu-annual-sevis" \
      '"sevis_student_counts"' "$START"
  fi
}

run_biennial_cadence() {
  # naep_scores and crdc_schools both have dataLag:2 — effectiveEnd = N-2.
  # START must be ≤ effectiveEnd or yearRange is empty and nothing is fetched.
  local BIENNIAL_START=$(( INCREMENTAL_YEAR - 2 ))
  export GOVDATA_START_YEAR="${INCREMENTAL_YEAR}"
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "naep_scores"; then
    run_edu_model "edu-biennial-naep" \
      '"naep_scores", "naep_achievement_levels"' "$BIENNIAL_START"
  fi

  # district_assessments' yearRange is capped at maxYear:2021 in edu-schema.yaml, so this
  # call fetches nothing once the biennial start passes the cap; bump the cap when a newer
  # district file is published.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "district_assessments"; then
    run_edu_model "edu-biennial-district-assessments" \
      '"district_assessments"' "$BIENNIAL_START"
  fi

  # CRDC file tables: a collection publishes about two years after its school year, so the
  # start reaches back to the newest one (yearRange capped at maxYear in edu-schema.yaml).
  # It is set in the environment because the YAML's ${GOVDATA_START_YEAR} wins over the model.
  local CRDC_START=$(( INCREMENTAL_YEAR - 3 ))
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "district_el_enrollment"; then
    GOVDATA_START_YEAR="$CRDC_START" run_edu_model "edu-biennial-crdc-el" \
      '"district_el_enrollment"' "$CRDC_START"
  fi
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "crdc_discipline"; then
    GOVDATA_START_YEAR="$CRDC_START" run_edu_model "edu-biennial-crdc-discipline" \
      '"crdc_discipline"' "$CRDC_START"
  fi

  # state_college_going_rates: even falls only, dataLag:2. immediate_college_enrollment: a
  # snapshot of the newest Digest table, written only when its rows change.
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "state_college_going_rates"; then
    run_edu_model "edu-biennial-college-going" \
      '"state_college_going_rates", "immediate_college_enrollment"' "$BIENNIAL_START"
  fi

  # private_schools: PSS is biennial (yearRange capped at maxYear:2024 in edu-schema.yaml;
  # bump the cap when the next survey publishes).
  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "private_schools"; then
    run_edu_model "edu-biennial-pss" \
      '"private_schools"' "$BIENNIAL_START"
  fi

  if $FORCE || table_in_window "$EDU_SCHEMA_YAML" "crdc_schools"; then
    GOVDATA_START_YEAR="$CRDC_START" run_edu_model "edu-biennial-crdc" \
      '"crdc_schools"' "$CRDC_START"
  fi
}

require_requested_tables_exist edu || exit 1

case "$MODE" in

  # historical → full backfill load over GOVDATA_START_YEAR..INCREMENTAL_YEAR-1 (all tables)
  # daily      → current-year annual cadence + current-cycle biennial cadence
  historical|[0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9]-[0-9][0-9][0-9][0-9])
    # A bare year (2025) or range (2020-2023) narrows the backfill to that span so edu
    # advances with the year-major front; plain 'historical' = full 2010..current-1 backfill.
    if [ "$MODE" != "historical" ]; then
      export GOVDATA_START_YEAR="${MODE%-*}"
      INCREMENTAL_YEAR=$(( ${MODE#*-} + 1 ))
    fi
    run_historical_cadence
    ;;

  daily)
    run_annual_cadence
    run_biennial_cadence
    ;;

  *)
    echo "Unknown mode: $MODE. Valid modes: historical, daily, a year (2025), or a range (2020-2023)" >&2
    exit 1
    ;;
esac

log_info "$WORKER_ID complete"
