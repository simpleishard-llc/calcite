#!/usr/bin/env bash
# Prints the Critical findings of a grype JSON report, one per line: id, package, version, fix.
#
# Usage: print-critical-cves.sh <cve-report.json>
set -euo pipefail
REPORT=${1:?usage: print-critical-cves.sh <grype json report>}
echo "Critical findings in $REPORT:"
jq -r '.matches[] | select(.vulnerability.severity == "Critical")
    | "  \(.vulnerability.id)  \(.artifact.name) \(.artifact.version)  fixed in: \(.vulnerability.fix.versions | join(", "))"' \
  "$REPORT" | sort -u
