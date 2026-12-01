#!/bin/bash
# govdata-ops#1769: every health table with a year dimension is listed in a worker-health.sh
# YEAR_MODE_GROUPS entry, so none of them falls through to the health-ungrouped catch-all.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"

python3 - "$HERE/worker-health.sh" "$HERE/../../src/main/resources/health/health-schema.yaml" <<'PY'
import re, sys
import yaml

script = open(sys.argv[1]).read()
block = re.search(r'^YEAR_MODE_GROUPS=\(\n(.*?)^\)', script, re.S | re.M).group(1)
grouped = [t for csv in re.findall(r'^\s*"[^|"]+\|([^"]+)"', block, re.M) for t in csv.split(',')]

doc = yaml.safe_load(open(sys.argv[2]))
year_tables = [t['name'] for key in ('partitionedTables', 'tables') for t in doc.get(key) or []
               if 'year' in (t.get('dimensions') or {})]
if not year_tables:
    sys.exit('FAIL no year tables derived from health-schema.yaml')

fail = 0
for name in year_tables:
    if grouped.count(name) != 1:
        print('FAIL %s is listed %d times in YEAR_MODE_GROUPS' % (name, grouped.count(name)))
        fail = 1
for name in grouped:
    if name not in year_tables:
        print('FAIL %s is in YEAR_MODE_GROUPS but is not a year table in the schema' % name)
        fail = 1
if not fail:
    print('ok   %d health year tables each in one YEAR_MODE_GROUPS entry' % len(year_tables))
sys.exit(fail)
PY
