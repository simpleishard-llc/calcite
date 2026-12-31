#!/usr/bin/env bash
# fetch-submissions-bulk.sh against a local HTTP server that cuts the connection (never sec.gov):
# resume with Range/If-Range, a file replaced mid-download, refusals during a resume, the checks
# before the old zip is replaced, and no partial file left behind.
set -uo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TMPDIR=/var/tmp  # scratch stays off /tmp, which the launch scripts refuse
work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT
mkdir "$work/tmp" "$work/bin"; : > "$work/jar"
# stub java: the User-Agent is resolved by the jar (see test-fetch-sec-user-agent.sh)
printf '#!/usr/bin/env bash\necho "test-agent test@example.org"\n' > "$work/bin/java"; chmod +x "$work/bin/java"
export PATH="$work/bin:$PATH" GOVDATA_JAR="$work/jar" GOVDATA_TMPDIR="$work/tmp"
export SUBMISSIONS_FETCH_PAUSE_SECS=0 SUBMISSIONS_FETCH_ATTEMPTS=3
python3 -I - "$work" <<'PY'
import os, sys, zipfile
for name in ("v1", "v2"):
    with zipfile.ZipFile(os.path.join(sys.argv[1], name), "w") as z:
        z.writestr(name + ".json", os.urandom(200000))
open(os.path.join(sys.argv[1], "bad"), "wb").write(os.urandom(200000))
PY
# server.py <work> <step>...: one step per request (the last repeats), "file:action". action: full,
# cut (half of what was asked for, then close), drop (close with no response), or an HTTP status. Range is honoured when If-Range
# matches the file's ETag. It exits with its timeout.
cat > "$work/server.py" <<'PY'
import os, sys
from http.server import BaseHTTPRequestHandler, HTTPServer
work, steps = sys.argv[1], sys.argv[2:]
class H(BaseHTTPRequestHandler):
    def do_GET(self):
        name, action = (steps.pop(0) if len(steps) > 1 else steps[0]).split(":")
        with open(os.path.join(work, "req"), "a") as log:
            log.write("%s|%s|%s\n" % (self.headers.get("Range"), self.headers.get("If-Range"),
                                      self.headers.get("If-None-Match")))
        etag = '"%s"' % name
        if action == "drop":
            self.close_connection = True; return
        if action.isdigit() or self.headers.get("If-None-Match") == etag:
            self.send_response(int(action) if action.isdigit() else 304)
            self.send_header("Content-Length", "0"); self.end_headers(); return
        with open(os.path.join(work, name), "rb") as f:
            data = f.read()
        start = 0
        rng = self.headers.get("Range")
        if rng and self.headers.get("If-Range") == etag:
            start = int(rng[len("bytes="):-1])
        self.send_response(206 if start else 200)
        if start: self.send_header("Content-Range", "bytes %d-%d/%d" % (start, len(data) - 1, len(data)))
        body = data[start:]
        self.send_header("ETag", etag)
        self.send_header("Content-Length", str(len(body))); self.end_headers()
        self.wfile.write(body[:len(body) // 2] if action == "cut" else body)
        self.close_connection = True
    def log_message(self, *a): pass
s = HTTPServer(("127.0.0.1", 0), H)
with open(os.path.join(work, "port"), "w") as f:
    f.write(str(s.server_port))
s.serve_forever()
PY
fail=0
BLOCK="$work/tmp/calcite-ratelimit-sec.gov.blocked"
check() { if eval "$2"; then echo "PASS $1"; else echo "FAIL $1"; cat "$work/err" "$work/req"; fail=1; fi; }
# fetch <step>...: a fresh server and an out dir holding the old zip "old"
fetch() {
  rm -rf "$work/out" "$work/req" "$work/port" "$BLOCK"; mkdir "$work/out"; : > "$work/req"
  printf old > "$work/out/submissions.zip"; echo '"v0"' > "$work/out/submissions.etag"
  timeout 20 python3 -I "$work/server.py" "$work" "$@" &
  while [ ! -s "$work/port" ]; do sleep 0.1; done
  SUBMISSIONS_URL="http://127.0.0.1:$(cat "$work/port")/s.zip" \
    timeout 30 bash "$here/fetch-submissions-bulk.sh" "$work/out" >/dev/null 2>"$work/err"
  rc=$?
}
reqs() { wc -l < "$work/req"; }
kept() { [ "$(cat "$work/out/submissions.zip")" = old ] && [ "$(cat "$work/out/submissions.etag")" = '"v0"' ]; }
got() { cmp -s "$work/$1" "$work/out/submissions.zip" && [ "$(cat "$work/out/submissions.etag")" = "\"$1\"" ]; }
clean() { [ "$(ls "$work/out" | tr '\n' ' ')" = "submissions.etag submissions.zip " ]; }

fetch v1:full
check "full download replaces the old zip" '[ $rc -eq 0 ] && got v1 && clean && [ $(reqs) -eq 1 ]'
fetch v1:cut v1:cut v1:full
check "two cuts are resumed to the whole file" '[ $rc -eq 0 ] && got v1 && clean && [ $(reqs) -eq 3 ]'
check "resume sends Range and If-Range, no If-None-Match" 'sed -n 2p "$work/req" | grep -q "^bytes=[1-9][0-9]*-|\"v1\"|None$"'
fetch v1:cut v2:full
check "a file replaced mid-download is taken whole, not appended" '[ $rc -eq 0 ] && got v2 && clean'
fetch v1:cut
check "every attempt cut: fails, old zip kept, no .part" '[ $rc -eq 1 ] && kept && clean && [ $(reqs) -eq 3 ]'
fetch v1:cut v1:403
check "403 on resume stops with the cool-down" '[ $rc -eq 75 ] && kept && clean && [ $(reqs) -eq 2 ] && [ -f "$BLOCK" ]'
fetch v1:429
check "429 is not retried" '[ $rc -eq 75 ] && kept && clean && [ $(reqs) -eq 1 ]'
fetch v0:full
check "unchanged ETag is a 304, nothing downloaded" '[ $rc -eq 0 ] && kept && clean && [ $(reqs) -eq 1 ]'
fetch bad:full
check "an unreadable zip does not replace the old one" '[ $rc -eq 1 ] && kept && clean && grep -q "zip directory" "$work/err"'
fetch v1:drop
check "no response: retried, then fails" '[ $rc -eq 1 ] && kept && clean && [ $(grep -c "broke off" "$work/err") -eq 3 ]'
exit $fail
