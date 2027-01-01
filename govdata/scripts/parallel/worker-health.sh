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
  echo "Usage: $0 <daily|historical|once|YYYY|YYYY-YYYY> [--force]" >&2
  exit 1
fi

FORCE=${FORCE:-false}
for arg in "${@:2}"; do
  [ "$arg" = "--force" ] && FORCE=true
done
export FORCE

WORKER_ID="worker-health-${MODE}"
MODEL_DIR="$SCRIPT_DIR/runs/$WORKER_ID/models"
mkdir -p "$MODEL_DIR"

# Self-contained schema+year conflict guard, same pattern worker.sh uses: this script is
# run directly (not only through run-pool.sh), so it registers its own PID per schema and
# calls check_schema_year_conflict itself rather than relying on the pool's admission
# check, which never runs for a direct invocation.
PID_DIR="$(writer_pid_dir "$SCRIPT_DIR")"
mkdir -p "$PID_DIR"
read -r _self_start_year _self_end_year <<< "$(_year_range_from_mode "$MODE" "health")"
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
  if ! check_schema_year_conflict "$PID_DIR" "health" "$_self_start_year" "$_self_end_year"; then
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

# ── helpers ──────────────────────────────────────────────────────────────────

run_health_model() {
  local model_name=$1 table_csv=$2
  shift 2
  local extra_operands="${1:-}"

  local enabled_tables
  table_csv="$(drop_tables_unknown_to_jar health "$table_csv")" || return 1
  enabled_tables="$(filter_enabled_tables "$table_csv")"
  if [ -z "$enabled_tables" ]; then
    log_info "$WORKER_ID: skipping $model_name — no runnable tables (unknown to the jar, or not in GOVDATA_TABLES=${GOVDATA_TABLES:-})"
    return 0
  fi

  local model_file="$MODEL_DIR/${model_name}.json"
  local extra_json=""
  [ -n "$extra_operands" ] && extra_json=",
      ${extra_operands}"

  # Use HEALTH_PARQUET_DIR if set; fall back to GOVDATA_PARQUET_DIR/health
  local parquet_dir="${HEALTH_PARQUET_DIR:-${GOVDATA_PARQUET_DIR}/health}"
  local cache_dir="${HEALTH_CACHE_DIR:-${GOVDATA_CACHE_DIR}/health}"

  cat > "$model_file" <<ENDJSON
{
  "version": "1.0",
  "defaultSchema": "health",
  "schemas": [{
    "name": "health",
    "type": "custom",
    "factory": "org.apache.calcite.adapter.govdata.GovDataSchemaFactory",
    "operand": {
      "dataSource": "health",
      "directory": "${parquet_dir}",
      "cacheDirectory": "${cache_dir}",
      "autoDownload": true,
      "ignoreReleaseWindow": true,
      "enabledTables": [${enabled_tables}]${extra_json},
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

# One group's failure leaves the others to run: each model runs in a subshell, and the worker exits
# with the last failing status once every group has had its turn.
FAILED_GROUPS=()
FAILED_STATUS=0
run_health_group() {
  local status
  set +e
  ( set -e; run_health_model "$@" )
  status=$?
  set -e
  if [ "$status" -ne 0 ]; then
    log_info "$WORKER_ID: ERROR — $1 failed (exit $status); continuing with the next group"
    FAILED_GROUPS+=("$1")
    FAILED_STATUS=$status
  fi
}

# ── modes ─────────────────────────────────────────────────────────────────────
#
# Only two modes, matching every other govdata worker: `historical` and `daily`.
# They differ ONLY in the year demarcation they export — `historical` backfills up to
# INCREMENTAL_YEAR-1, `daily` runs the current year onward. Per-table refresh cadence
# (which monthly/weekly tables actually re-fetch on a given run) is NOT the worker's job:
# it was originally gated entirely by each table's `freshness:` / `releaseWindow:` config in
# health-schema.yaml (EtlPipeline's release-window gate) — but every slot type now sets the
# engine's `ignoreReleaseWindow` operand unconditionally (see run_health_model above), so a
# launch always runs regardless of day-of-week; freshness: hash-skip still applies.

INCREMENTAL_YEAR=${GOVDATA_INCREMENTAL_START_YEAR:-$(pipeline_date %Y)}

# Groups are declared as data, not as a sequence of calls, so the coverage check below can read
# the exact membership this script assigns without a second list to drift out of step. Grouping
# itself stays hand-curated because it encodes real constraints — failure isolation, and the
# per-source rate limits noted on the daily-only groups — that the schema does not express.
#
# Each entry is "<model name>|<comma-separated tables>".
#
# Split in two by whether the member tables actually have a `year` column (health-schema.yaml).
# A bare-year/range MODE (below) is invoked once PER YEAR in run-pool.sh's historical sweep
# (_year_schemas loop) — fine for YEAR_MODE_GROUPS, which genuinely have something new to fetch
# each year, but for ONCE_MODE_GROUPS (freshness-gated snapshots with no year dimension at all)
# every one of those per-year invocations does the identical fetch+write+commit, redundantly.
# Confirmed live 2026-09-30: 5 concurrent worker-health-<year> processes all racing to write and
# prune the same fda_ndc_products Iceberg table at once (simpleishard-llc/govdata-ops#836). ag, disasters,
# housing, transport, environment, fiscal, census and banking already avoid this exact trap via
# their own `hcy_enqueue "$_s" once` slot in run-pool.sh; ONCE_MODE_GROUPS + the `once` MODE below
# give health the same treatment instead of inventing a new mechanism.
YEAR_MODE_GROUPS=(
  "health-who|who_gho_indicators"
  # FDA patent-term-extension review periods (federalregister.gov API + notice text, one request per notice) — own group: a distinct source from openFDA, year-windowed by publication year.
  "health-fda-patent-review|fda_patent_review_periods"
  "health-cdc-year|cdc_mortality,cdc_brfss"
  "health-medicaid-year|medicaid_drug_utilization"
  # SSA OASDI county beneficiary data — own group since it's a distinct source (ssa.gov) from
  # every group above, and its (state x year) dimension cross-product (50 states x ~21 years)
  # is worth isolating for failure/rate-limit reasons the way CDC WONDER is above.
  "health-ssa|ssa_oasdi_county"
  # NCHS life tables (ftp.cdc.gov NVSR workbooks): one request per published report.
  "health-nchs-life|life_table_national,life_table_state,life_table_state_decennial"
  # CMS ACA marketplace files (QHP landscape workbooks, OEP county zips) — own group since it is a
  # distinct source from every group above and the workbooks are 55-115 MB each.
  "health-aca|aca_qhp_county_premiums,aca_rate_review_products,aca_oep_county_plan_selections"
  # VA VBA weekly claims workload — own group: one source (benefits.va.gov weekly workbooks), fiscal-year dimension.
  "health-va-claims|va_claims_workload"
  # AHRQ MEPS-IC state tables (meps.ahrq.gov HTML, one request per table and year) — a closed
  # archive: the year dimension is capped by maxYear, so a later window has no years to fetch.
  "health-meps|meps_ic_employer_coverage"
  # CMS Part C reporting public use files (cms.gov zips, one per contract year) — a closed
  # archive capped by maxYear, like MEPS above.
  "health-ma-determinations|medicare_advantage_determinations"
  # FDA tobacco retailer compliance-check inspections (timp-ccid.fda.gov fiscal-year zips) — own group: a
  # distinct source (fda.gov), one request per fiscal year, ongoing (the current fiscal year is rewritten).
  "health-fda-tobacco|fda_tobacco_retailer_inspections"
  # CMS Open Payments detail (download.cms.gov, one CSV per program year). Its `year` dimension is a
  # yearRange (dataLag 1), so it belongs here: a ONCE group never runs for a year-range worker, and a
  # force-reprocess by year range reported success without touching it (govdata-ops#2581).
  "health-cms-open-payments|cms_open_payments"
  # CPSC NEISS injury cases (cpsc.gov yearly TSV files via a headed browser session) — own group: a
  # distinct source behind Akamai, one 60-90MB file per year, rewritten for the newest closed year.
  "health-neiss|neiss_injuries"
)

ONCE_MODE_GROUPS=(
  "health-fda|fda_ndc_products,fda_drug_approvals,fda_drug_submissions,fda_approval_review_times,fda_drug_recalls,fda_adverse_events,fda_device_recalls,fda_drug_shortages"
  "health-trials|clinical_trials,clinical_trial_conditions,clinical_trial_interventions"
  "health-cdc-once|cdc_covid_vaccinations"
  "health-cms-medicaid|cms_hospital_quality,cms_open_payments_provider_profiles,cms_open_payments_profile_id_mapping,cms_pos_facilities,cms_nursing_home,cms_nursing_home_deficiencies,cms_pos_termination_history,hospital_cost_report_financials"
  "health-rxnorm|rxnorm_drugs"
  "health-hrsa|ahrf_physician_supply,ahrf_physician_specialty,hrsa_hpsa_designations"
  "health-nhe|nhe_national,nhe_summary"
  # CMS effectuated enrollment (data.cms.gov data-api) — hash-gated snapshots with no year
  # dimension, so they belong here, not in a per-year group.
  "health-aca-once|aca_effectuated_enrollment_monthly,aca_effectuated_enrollment_annual"
  # CMS Medicaid/CHIP Performance Indicator enrollment (data.medicaid.gov datastore) — hash-gated, no year dimension.
  "health-medicaid-enrollment-once|medicaid_chip_enrollment_monthly,medicaid_expenditures_by_state_quarter,medicaid_enrollment_by_eligibility_group"
  # HHS OCR HIPAA breach portal — own group: a single JSF-session source (ocrportal.hhs.gov), full snapshot, no year dimension.
  "health-hhs-ocr|hhs_ocr_breaches"
  # ACF Child Welfare Outcomes data site (AFCARS foster care by state) — own group: one source, ETag-gated, years come from the pages.
  "health-child-welfare|foster_care_state_annual"
  # MSHA Open Government Data health samples (arlweb.msha.gov zips) — own group: one source, ETag-gated full snapshots, no year dimension.
  "health-msha|msha_coal_dust_samples,msha_mnm_health_samples"
  # CMS Rural Health Transformation Program awards (cms.gov press release HTML) — own group: one
  # source, a fixed fiscal_year list that no worker year window selects.
  "health-rhtp|rhtp_state_awards"
  # Wayback Machine captures of FDA's drug shortage export (web.archive.org, 1 request/sec) — own
  # group: a distinct provider from openFDA, over a fixed capture list.
  "health-fda-shortage-history|fda_drug_shortages_history"
  # CDC NCHHSTP AtlasPlus STI surveillance — own group: one source, ~225 paced POSTs per monthly
  # full re-read (county requests take ~12s each), no year dimension.
  "health-cdc-atlas|cdc_sti_surveillance"
  # CMS Payroll-Based Journal daily nurse staffing — own group, listed last: every quarterly release
  # since 2017 in one multi-GB pass, with no year dimension to narrow it.
  "health-pbj|cms_pbj_nurse_staffing"
)

# A requested table (GOVDATA_TABLES, set by force-reprocess.sh --tables) that this script assigns to a group
# the current MODE does not run would otherwise be skipped silently and the pool would report success
# (govdata-ops#2581: cms_open_payments sat in a ONCE group and a year-range reprocess did nothing).
# Exit $SLOT_NOT_APPLICABLE_EXIT instead: run-pool.sh counts it as a skipped slot, not a failure, so a
# force-reprocess.sh call (which starts a historical and a daily slot) is not failed by the slot that
# cannot reach the table; its as_of check still fails the run when no slot loaded the table.
# Args: MODE label, then the group entries this MODE does NOT run.
require_requested_tables_reachable() {
  local mode="$1"; shift
  [ -n "${GOVDATA_TABLES:-}" ] || return 0
  local tbl entry bad=0
  for tbl in ${GOVDATA_TABLES//,/ }; do
    for entry in "$@"; do
      case ",${entry#*|}," in
        *",${tbl},"*)
          log_info "$WORKER_ID: requested table $tbl belongs to group ${entry%%|*}, which mode '$mode' does not run"
          bad=1
          ;;
      esac
    done
  done
  [ "$bad" -eq 0 ] || exit "$SLOT_NOT_APPLICABLE_EXIT"
}

run_year_health_tables() {
  local entry
  for entry in "${YEAR_MODE_GROUPS[@]}"; do
    run_health_group "${entry%%|*}" "${entry#*|}"
  done
}

run_once_health_tables() {
  local entry
  for entry in "${ONCE_MODE_GROUPS[@]}"; do
    run_health_group "${entry%%|*}" "${entry#*|}"
  done
}

# Run every grouped table, year-scoped and snapshot alike. Called from `historical` (a single
# full-sweep invocation, so nothing here repeats) and `daily` (each snapshot's own freshness:
# gate makes a same-day re-check cheap) — never from a bare-year/range MODE, which calls
# run_year_health_tables alone so ONCE_MODE_GROUPS isn't redone on every year of the sweep.
run_all_health_tables() {
  run_year_health_tables
  run_once_health_tables
}

# Daily-only: the 9 CDC WONDER tables, the 4 data.cdc.gov Socrata county/state tables and the
# County Health Rankings annual file are all single raw artifacts (dimensions: type: [<name>]
# only — no year axis), refreshed in place and gated by freshness. There is nothing for a
# historical run to backfill — running them there would just re-pull the same current snapshot
# daily already handles, redundantly (and, for the WONDER group, burn through its
# 15s-per-request budget for no new data). Same rationale as cyber_threat being daily-only in
# worker-cyber.sh.
DAILY_ONLY_GROUPS=(
  "health-cdc-geo|cdc_county_overdose_deaths,cdc_county_injury_mortality,cdc_state_injury_mortality,cdc_state_vital_provisional,cdc_maternal_mortality_provisional,cdc_teen_birth_rates_county,cdc_yrbss_mental_health,nchs_state_preterm_births,nchs_state_low_birthweight,cdc_places_county,cdc_state_drug_overdose_deaths,cdc_drug_overdose_deaths_by_drug,cdc_opioid_dispensing_rates_state,cdc_opioid_dispensing_rates_county,cdc_ari_activity_state,cdc_ili_activity_state_archive,cdc_resp_net_rates,cdc_nis_child_vaccination_coverage,cdc_covid_death_rates_state,cdc_covid_deaths_weekly_state,nchs_death_rates_life_expectancy"
  # County Health Rankings' 13MB annual CSV, isolated so its one long download cannot stall the
  # Socrata group above.
  "health-chr|chr_premature_death,chr_premature_death_trends,chr_medicare_preventive_care_trends"
  # OECD SDMX API (sdmx.oecd.org) — one keyless CSV snapshot of all countries; own group, distinct provider.
  "health-oecd|oecd_health_expenditure"
  # CDC WONDER XML API tables — isolated from health-cdc-geo because WONDER enforces a strict
  # 15-second minimum between requests (HTTP 429 otherwise), unlike data.cdc.gov Socrata.
  "health-wonder|cdc_wonder_cancer_incidence,cdc_wonder_cancer_incidence_by_site,cdc_wonder_std_morbidity,cdc_wonder_tb,cdc_wonder_natality,cdc_wonder_cause_of_death,cdc_wonder_cause_of_death_2018_2024,cdc_wonder_multiple_cause_of_death,cdc_wonder_multiple_cause_of_death_2018_2024,cdc_wonder_vaers,cdc_wonder_deaths_by_icd10_code,cdc_wonder_deaths_by_113_cause,cdc_wonder_deaths_by_pregnancy_category,cdc_wonder_deaths_by_race_sex,cdc_wonder_drug_overdose_deaths_by_drug_class,cdc_wonder_deaths_by_113_cause_age"
  # HIFLD ArcGIS VA facility roster — single static snapshot, own group since it's a distinct
  # provider (ArcGIS FeatureServer) from every group above.
  "health-va|va_medical_facilities"
  # VA Access to Care wait times: live scheduling-system query (state x specialty). The history
  # table appends one dated partition per daily run, so both belong to daily only.
  "health-va-wait|va_access_to_care_wait_times,va_access_to_care_wait_times_history"
  # data.cdc.gov weekly notifiable-disease counts and annual school vaccination coverage — each a
  # full current snapshot with no year dimension.
  "health-cdc-surveillance|cdc_nndss_weekly,cdc_school_vaccination_coverage"
  # CMS Medicare Geographic Variation PUF — one combined multi-year CSV, no year dimension
  # (see the table's own comment), so it's a snapshot re-fetched/overwritten like the group above.
  "health-medicare-geo|medicare_geographic_variation"
)

run_daily_only_health_tables() {
  local entry
  for entry in "${DAILY_ONLY_GROUPS[@]}"; do
    run_health_group "${entry%%|*}" "${entry#*|}"
  done
}

# Catch every schema table this script does not explicitly group.
#
# Health names its tables by hand — grouping encodes rate limits and failure isolation the schema
# cannot express — but that hand-maintained membership is exactly how chr_premature_death and
# cms_nursing_home were each added to the schema, given columns and DQ checks, and then never run
# by anything: absent from every group, the enabledTables gate scoped them out and the pool
# reported success. Housing cannot have that bug because it derives its list from the schema.
#
# So membership is now checked against the schema on every launch. An ungrouped table is run
# rather than skipped, routed by the same rule worker.sh uses for the split-aware schemas — a
# `year` dimension means year-addressable (so it belongs to a historical backfill too), no year
# dimension means a snapshot that only daily needs. The warning names it so it can be given a
# proper group; running it in a catch-all is the safe default, not the intended end state.
run_ungrouped_health_tables() {
  local kind="$1" unassigned
  unassigned="$(unassigned_schema_tables health "$kind" "${YEAR_MODE_GROUPS[@]}" \
    "${ONCE_MODE_GROUPS[@]}" "${DAILY_ONLY_GROUPS[@]}")" || return 1

  [ -n "$unassigned" ] || return 0
  log_info "$WORKER_ID: WARNING — health-schema.yaml declares tables in no worker group: ${unassigned}. Running them in health-ungrouped; assign them to a group in worker-health.sh."
  run_health_group "health-ungrouped" "$unassigned"
}

require_requested_tables_exist health || exit 1

case "$MODE" in

  historical)
    # Full 2010..current-1 backfill in one shot — ALL_MODE_GROUPS' old behavior, unchanged:
    # every group runs exactly once regardless of year-partitioning, since this invocation
    # itself only happens once.
    export GOVDATA_UNTIL_DATE="$((INCREMENTAL_YEAR - 1))-12-31"
    export GOVDATA_END_YEAR=$((INCREMENTAL_YEAR - 1))
    run_all_health_tables
    run_ungrouped_health_tables year
    ;;

  [0-9][0-9][0-9][0-9]|[0-9][0-9][0-9][0-9]-[0-9][0-9][0-9][0-9])
    # A bare year (2025) or range (2020-2023) narrows the backfill to that span so health
    # advances with the year-major front. YEAR_MODE_GROUPS only — ONCE_MODE_GROUPS has nothing
    # year-specific to do and is covered by its own `once` slot (run-pool.sh's
    # `hcy_enqueue health once`), not by every year of this sweep.
    export GOVDATA_START_YEAR="${MODE%-*}"
    INCREMENTAL_YEAR=$(( ${MODE#*-} + 1 ))
    export GOVDATA_UNTIL_DATE="$((INCREMENTAL_YEAR - 1))-12-31"
    export GOVDATA_END_YEAR=$((INCREMENTAL_YEAR - 1))
    require_requested_tables_reachable "$MODE" "${ONCE_MODE_GROUPS[@]}" "${DAILY_ONLY_GROUPS[@]}"
    run_year_health_tables
    # Only year-addressable strays here: a snapshot table has nothing for a backfill to do, and
    # daily picks it up below on its own pass.
    run_ungrouped_health_tables year
    ;;

  once)
    # ONCE_MODE_GROUPS only — the historical sweep's single non-year-scoped pass. Matches
    # ag/disasters/housing/transport/environment/fiscal/census/banking's own `:once` slot.
    require_requested_tables_reachable once "${YEAR_MODE_GROUPS[@]}" "${DAILY_ONLY_GROUPS[@]}"
    run_once_health_tables
    ;;

  daily)
    export GOVDATA_START_YEAR="${INCREMENTAL_YEAR}"
    run_all_health_tables
    # CMS publishes a year's last quarters during the following year, so the daily run reaches
    # back one year for State Drug Utilization Data.
    GOVDATA_START_YEAR=$((INCREMENTAL_YEAR - 1)) \
      run_health_group "health-medicaid-prior-year" "medicaid_drug_utilization"
    run_daily_only_health_tables
    run_ungrouped_health_tables all
    ;;

  *)
    echo "Unknown mode: $MODE. Valid modes: daily, historical, once, a year (2025), or a range (2020-2023)" >&2
    exit 1
    ;;
esac

if [ "${#FAILED_GROUPS[@]}" -gt 0 ]; then
  log_info "$WORKER_ID: ERROR — failed groups: ${FAILED_GROUPS[*]}"
  exit "$FAILED_STATUS"
fi

log_info "$WORKER_ID complete"
