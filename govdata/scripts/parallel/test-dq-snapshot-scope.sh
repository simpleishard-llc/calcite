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
# Every DQ statement calling iceberg_snapshots reads one table: the call fails on a table that was
# never built, so a statement spanning tables survives dq_scope.py and breaks a --tables run.
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
python3 - "$HERE" <<'PY'
import glob, os, sys
here = sys.argv[1]
sys.path.insert(0, here)
import dq_scope

bad = []
files = sorted(glob.glob(os.path.join(here, "..", "*_dq.sql")))
for path in files:
    with open(path, encoding="utf-8") as handle:
        for _, plain, code in dq_scope.statements(handle.read()):
            tables = set(dq_scope.ANY_PATH.findall(plain))
            if "iceberg_snapshots(" in code and len(tables) > 1:
                bad.append("%s: %s" % (os.path.basename(path), ", ".join(sorted(tables))))
for line in bad:
    print("FAIL iceberg_snapshots statement reads several tables: " + line)
if not files:
    print("FAIL no DQ scripts found")
if bad or not files:
    sys.exit(1)
print("PASS each iceberg_snapshots statement reads one table (%d DQ scripts)" % len(files))
PY
