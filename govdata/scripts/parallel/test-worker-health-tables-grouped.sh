#!/bin/bash
# govdata-ops#1769, #1774: every health table is listed in exactly one worker-health.sh group, so no
# run reaches one through the health-ungrouped catch-all.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"

python3 - "$HERE/worker-health.sh" "$HERE/../../src/main/resources/health/health-schema.yaml" <<'PY'
import re, sys
import yaml

script = open(sys.argv[1]).read()
grouped = [t for csv in re.findall(r'^\s*"health-[^|"$]+\|([^"$]+)"', script, re.M)
           for t in csv.split(',')]

doc = yaml.safe_load(open(sys.argv[2]))
tables = [t['name'] for key in ('partitionedTables', 'tables') for t in doc.get(key) or []]
if not grouped or not tables:
    sys.exit('FAIL found no groups in worker-health.sh or no tables in health-schema.yaml')

fail = 0
for name in tables:
    if grouped.count(name) != 1:
        print('FAIL %s is listed in %d worker-health.sh groups' % (name, grouped.count(name)))
        fail = 1
if not fail:
    print('ok   %d health tables each in one worker-health.sh group' % len(tables))
sys.exit(fail)
PY
