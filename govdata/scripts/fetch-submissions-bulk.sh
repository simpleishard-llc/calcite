#!/usr/bin/env bash
#
# fetch-submissions-bulk.sh <out_dir>
#
# Downloads SEC's nightly submissions.zip (about 1.6 GB, one JSON per filer) to
# out_dir/submissions.zip: the file sec.bulkSubmissionsZip (SEC_BULK_SUBMISSIONS_ZIP) points a worker
# at, so the per-filer data.sec.gov/submissions/CIK*.json fetches are answered locally. It is read in
# place, never unpacked.
#
# A conditional GET (ETag kept in out_dir/submissions.etag) skips the download when SEC's copy has
# not changed since the last fetch. A transfer that breaks off is resumed with Range and If-Range on
# the ETag, up to SUBMISSIONS_FETCH_ATTEMPTS requests, so a new nightly file is never joined to an
# old part; a 403 or 429 sets the cool-down and stops at once. The download replaces submissions.zip
# only when its size is the announced Content-Length and the zip directory can be read; otherwise
# the old file stays and nothing partial is left behind. The zip is regenerated nightly (about 00:15
# ET), so filings made after that are not in it; the ETL rechecks any miss live.
#
# Transient: delete out_dir when the run that used it is over.
set -euo pipefail

if [ $# -ne 1 ]; then
  echo "Usage: $0 <out_dir>" >&2
  exit 1
fi
OUT_DIR="$1"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
. "$SCRIPT_DIR/sec-cooldown.sh"
sec_cooldown_init
sec_cooldown_refuse fetch-submissions-bulk || exit "$SEC_COOLDOWN_EXIT"
sec_user_agent_init || exit 1
UA="$SEC_UA"
URL="${SUBMISSIONS_URL:-https://www.sec.gov/Archives/edgar/daily-index/bulkdata/submissions.zip}"  # override only for tests against a local server
ATTEMPTS="${SUBMISSIONS_FETCH_ATTEMPTS:-5}"
PAUSE_SECS="${SUBMISSIONS_FETCH_PAUSE_SECS:-30}"
mkdir -p "$OUT_DIR"
ZIP="$OUT_DIR/submissions.zip"
ETAG="$OUT_DIR/submissions.etag"
TMP="$ZIP.part"
BODY="$ZIP.chunk"
HDR="$ZIP.hdr"
rm -f "$TMP" "$BODY" "$HDR" "$ETAG.new"
trap 'rm -f "$TMP" "$BODY" "$HDR"' EXIT

# header <name>: that header's value in the last response of $HDR, or nothing.
header() {
  tr -d '\r' < "$HDR" | awk -v want="$1:" '
    /^HTTP\//{v=""} tolower($1)==want{sub(/^[^:]*:[ \t]*/, ""); v=$0} END{print v}'
}

size_of() { if [ -f "$1" ]; then stat -c %s "$1"; else echo 0; fi; }

echo "[fetch-submissions-bulk] $URL"
etag=""    # ETag of the bytes held in $TMP
total=""   # Content-Length of the whole file
complete=0
for (( attempt = 1; attempt <= ATTEMPTS; attempt++ )); do
  have=$(size_of "$TMP")
  args=()
  if [ "$have" -gt 0 ]; then
    args=(-H "Range: bytes=$have-" -H "If-Range: $etag")
  elif [ -f "$ZIP" ] && [ -f "$ETAG" ]; then
    args=(--etag-compare "$ETAG")
  fi
  rm -f "$BODY" "$HDR"
  rc=0
  # a transfer under 1 KB/s for two minutes is a dead one: fail it so that it is resumed
  code=$(curl -sS -L --connect-timeout 60 --speed-limit 1024 --speed-time 120 -A "$UA" -D "$HDR" -o "$BODY" -w '%{http_code}' \
    ${args[@]+"${args[@]}"} "$URL") || rc=$?
  [ -f "$HDR" ] || : > "$HDR"
  sec_cooldown_on_status fetch-submissions-bulk "$code" "$HDR" || exit "$SEC_COOLDOWN_EXIT"
  case "$code" in
    000) ;;  # no response: retried below
    304) echo "[fetch-submissions-bulk] unchanged since the last fetch: $ZIP"
         exit 0 ;;
    200) # the whole file: a first request, or If-Range found a newer one
         rm -f "$TMP"
         if [ -f "$BODY" ]; then mv -f "$BODY" "$TMP"; fi
         etag=$(header etag)
         total=$(header content-length)
         [ -n "$total" ] || { echo "[fetch-submissions-bulk] no Content-Length, the download cannot be checked" >&2; exit 1; }
         [ "$rc" -ne 0 ] || complete=1 ;;
    206) range=$(header content-range)
         if [ "$have" -eq 0 ] || [ "$range" != "bytes $have-$((total - 1))/$total" ] || [ "$(header etag)" != "$etag" ]; then
           echo "[fetch-submissions-bulk] resume answered with '$range' for another file or offset" >&2
           exit 1
         fi
         if [ -f "$BODY" ]; then cat "$BODY" >> "$TMP"; fi
         [ "$rc" -ne 0 ] || complete=1 ;;
    *)   echo "[fetch-submissions-bulk] unexpected HTTP $code" >&2; exit 1 ;;
  esac
  [ "$complete" -eq 0 ] || break
  echo "[fetch-submissions-bulk] attempt $attempt of $ATTEMPTS broke off (curl $rc) at $(size_of "$TMP") of ${total:-unknown} bytes" >&2
  # If-Range takes a strong validator only; without one the next request starts over
  case "$etag" in \"*) ;; *) rm -f "$TMP" ;; esac
  [ "$attempt" -eq "$ATTEMPTS" ] || sleep "$PAUSE_SECS"
done

[ "$complete" -eq 1 ] || { echo "[fetch-submissions-bulk] gave up after $ATTEMPTS attempts; $ZIP is left as it was" >&2; exit 1; }
[ "$(size_of "$TMP")" -eq "$total" ] \
  || { echo "[fetch-submissions-bulk] got $(size_of "$TMP") bytes, Content-Length was $total" >&2; exit 1; }
# zipfile reads the central directory on open, without unpacking anything
python3 -I -c 'import sys, zipfile; zipfile.ZipFile(sys.argv[1]).close()' "$TMP" \
  || { echo "[fetch-submissions-bulk] the zip directory cannot be read" >&2; exit 1; }
mv -f "$TMP" "$ZIP"
# an answer without an ETag leaves none to compare: the next fetch downloads again
if [ -n "$etag" ]; then printf '%s\n' "$etag" > "$ETAG"; else rm -f "$ETAG"; fi
echo "[fetch-submissions-bulk] wrote $ZIP ($(du -h "$ZIP" | cut -f1))"
