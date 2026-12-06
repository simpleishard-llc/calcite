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
# A worker refuses to start when a configured staging or temp directory resolves under /tmp.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
fail=0
ok() { echo "PASS $1"; }
bad() { echo "FAIL $1"; fail=1; }

T="$(TMPDIR=/var/tmp mktemp -d)"; trap 'rm -rf "$T"' EXIT
ln -s /tmp "$T/link"

check() { # value -> output in $out, rc in $rc
  out="$(env -i PATH=/usr/bin:/bin D="$1" bash -c '. "$0"; refuse_tmp_dirs D; echo RAN' \
    "$HERE/tmp-guard.sh" 2>&1)"; rc=$?
}

for v in /tmp /tmp/etl-raw-cache /tmp/not/yet/made "$T/link/cache" /var/../tmp/x; do
  check "$v"
  [ $rc -ne 0 ] && [[ "$out" == *"FATAL: D=$v"* && "$out" != *RAN* ]] \
    && ok "refuses $v" || bad "$v: rc=$rc $out"
done
for v in "" /var/tmp/govdata/etl-raw-cache "$T/tmp" /tmpfoo; do
  check "$v"
  [ $rc -eq 0 ] && [ "$out" = RAN ] && ok "accepts '$v'" || bad "'$v': rc=$rc $out"
done

# The pool's own environment loader refuses a raw cache under /tmp.
out="$(env -i HOME="$T" PATH=/usr/bin:/bin GOVDATA_TMPDIR="$T/gt" ETL_LOCAL_RAW_CACHE=/tmp/etl-raw-cache \
  bash -c '. "$0"; load_env; echo RAN' "$HERE/parallel/common.sh" 2>&1)"; rc=$?
[ $rc -ne 0 ] && [[ "$out" == *"FATAL: ETL_LOCAL_RAW_CACHE=/tmp/etl-raw-cache"* && "$out" != *RAN* ]] \
  && ok "load_env refuses a raw cache under /tmp" || bad "load_env: rc=$rc $out"

out="$(env -i HOME="$T" PATH=/usr/bin:/bin GOVDATA_TMPDIR=/tmp/gt \
  bash -c '. "$0"; echo RAN' "$HERE/parallel/common.sh" 2>&1)"; rc=$?
[ $rc -ne 0 ] && [[ "$out" == *"FATAL: GOVDATA_TMPDIR=/tmp/gt"* && "$out" != *RAN* ]] \
  && ok "common.sh refuses a temp dir under /tmp" || bad "common.sh: rc=$rc $out"

exit $fail
