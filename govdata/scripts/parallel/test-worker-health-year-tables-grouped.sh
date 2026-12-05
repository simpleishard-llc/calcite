#!/bin/bash
# govdata-ops#1769: every health table with a year dimension is listed in exactly one worker-health.sh
# group, so a backfill never runs one through the health-ungrouped catch-all.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"

python3 - "$HERE/worker-health.sh" "$HERE/../../src/main/resources/health/health-schema.yaml" <<'PY'
import re, sys
import yaml

script = open(sys.argv[1]).read()
grouped = [t for csv in re.findall(r'^\s*"health-[^|"$]+\|([^"$]+)"', script, re.M)
           for t in csv.split(',')]

doc = yaml.safe_load(open(sys.argv[2]))
year_tables = [t['name'] for key in ('partitionedTables', 'tables') for t in doc.get(key) or []
               if 'year' in (t.get('dimensions') or {})]
if not grouped or not year_tables:
    sys.exit('FAIL found no groups in worker-health.sh or no year tables in health-schema.yaml')

fail = 0
for name in year_tables:
    if grouped.count(name) != 1:
        print('FAIL %s is listed in %d worker-health.sh groups' % (name, grouped.count(name)))
        fail = 1
if not fail:
    print('ok   %d health year tables each in one worker-health.sh group' % len(year_tables))
sys.exit(fail)
PY
