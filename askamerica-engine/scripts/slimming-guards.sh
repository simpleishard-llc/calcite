#!/usr/bin/env bash
# Slimming guards for the engine jar (distribution.md): lock in the read-only slimming so a
# transitive dependency can't silently reintroduce bloat. Fails rather than ship a regressed
# asset. Run by the release workflow and by the pull-request jar build.
#
# Usage: slimming-guards.sh <askamerica-engine.jar>
set -euo pipefail
JAR=${1:?usage: slimming-guards.sh <engine jar>}
fail=0
entries=$(unzip -l "$JAR" | awk '{print $4}')
# Tier-2a: AWS SDK v1 codegen JSON must be stripped (flat models/*.json only).
n=$(echo "$entries" | grep -cE '^models/.*-(intermediate|model)\.json$' || true)
[ "$n" -eq 0 ] || { echo "FAIL: $n AWS codegen JSON entries under models/"; fail=1; }
# Tier-1: orphaned ML resources must be stripped.
for pat in 'models/all-MiniLM' 'native/lib/'; do
  c=$(echo "$entries" | grep -cE "^${pat}" || true)
  [ "$c" -eq 0 ] || { echo "FAIL: orphan '$pat' present ($c)"; fail=1; }
done
# ASKAM-007: no embedder in the engine jar; semantic search is served by the data server.
c=$(echo "$entries" | grep -cE '^ai/onnxruntime/|^models/snowflake-arctic-embed-xs/|\.onnx$' || true)
[ "$c" -eq 0 ] || { echo "FAIL: $c embedder entries (ONNX Runtime or a model) in the engine jar"; fail=1; }
# Tier-3: Arrow Gandiva must be stripped (reached only via reflective .arrow path).
for pat in 'gandiva_jni/' 'org/apache/arrow/gandiva/'; do
  c=$(echo "$entries" | grep -cE "^${pat}" || true)
  [ "$c" -eq 0 ] || { echo "FAIL: gandiva '$pat' present ($c)"; fail=1; }
done
# ASKAM-008/009: a thin engine. Nothing that opens the store is in the jar: no govdata
# beyond the three shared classes, no file adapter beyond the four JDK-only helpers
# (VariableResolver, PeriodFormat, SecretRedaction, ResponseText), no hadoop, iceberg, aws, parquet, arrow.
stack=$(echo "$entries" | grep -E '^org/apache/hadoop/|^org/apache/iceberg/|^software/amazon/|^com/amazonaws/|^org/apache/parquet/|^org/apache/arrow/|^org/apache/calcite/adapter/driver/|^org/apache/calcite/adapter/file/|^org/apache/calcite/adapter/govdata/.*\.class$' \
    | grep -vE '^org/apache/calcite/adapter/govdata/(R2CredentialProvider|GovDataCatalog|YamlUtils)(\$[^/]*)?\.class$|^org/apache/calcite/adapter/file/etl/((VariableResolver|PeriodFormat|SecretRedaction|ResponseText)[^/]*\.class)?$|^org/apache/calcite/adapter/file/$' || true)
if [ -n "$stack" ]; then
  echo "FAIL: $(echo "$stack" | wc -l) entries of the data stack in the engine jar:"
  echo "$stack"
  fail=1
fi
# The catalog the tools describe: the schema YAMLs must be in the jar.
y=$(echo "$entries" | grep -cE -- '-schema\.yaml$' || true)
[ "$y" -ge 20 ] || { echo "FAIL: only $y schema YAMLs in the jar; search_catalog would be empty"; fail=1; }
# Logging binding: slf4j-reload4j and log4j-slf4j-impl both ship
# org/slf4j/impl/StaticLoggerBinder.class, so which backend SLF4J 1.7 binds to is decided
# by jar merge order. Bound to reload4j — which nothing in this jar configures — every
# govdata and file log statement is discarded, and a cold start that spends minutes
# rebuilding Iceberg views presents as a hung MCP server with an empty log. Assert the
# binding rather than trusting the ordering.
# Assert the merged StaticLoggerBinder is log4j2's copy by the factory it names. Checking
# for the absence of reload4j's classes is not enough: they arrive embedded in a
# dependency and survive both a module exclude and a shadow dependency exclude, so the
# only reliable signal is which factory the surviving binder actually points at.
if ! unzip -p "$JAR" org/slf4j/impl/StaticLoggerBinder.class \
     | grep -qa 'org/apache/logging/slf4j/Log4jLoggerFactory'; then
  echo "FAIL: SLF4J StaticLoggerBinder does not bind to log4j2 — adapter logs would be"
  echo "      discarded and a slow cold start would present as a hung server."
  fail=1
fi
n=$(echo "$entries" | grep -cE '^org/apache/logging/slf4j/Log4jLoggerFactory\.class$' || true)
[ "$n" -eq 1 ] || { echo "FAIL: log4j2 SLF4J binding missing from jar"; fail=1; }
# log4j2.xml must not point an appender at stdout — that is the MCP JSON-RPC channel.
if unzip -p "$JAR" log4j2.xml | grep -q 'target="SYSTEM_OUT"'; then
  echo "FAIL: log4j2.xml Console appender targets SYSTEM_OUT (corrupts MCP stdio)"
  fail=1
fi
# Size ceiling — catches a bloat regression (436 MB at 0.109.1; about 336 MB once
# ONNX Runtime and the embedding model were taken out, ASKAM-007).
sz=$(stat -c%s "$JAR"); ceil=$((400*1024*1024))
echo "JAR size: $((sz/1024/1024)) MB (ceiling $((ceil/1024/1024)) MB)"
[ "$sz" -le "$ceil" ] || { echo "FAIL: jar exceeds size ceiling"; fail=1; }
[ "$fail" -eq 0 ] && echo "All slimming guards passed." || exit 1
