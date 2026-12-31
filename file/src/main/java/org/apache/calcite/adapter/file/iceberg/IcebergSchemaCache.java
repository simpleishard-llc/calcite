/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
// storage-provider-guard:ignore-file
// This file reads and writes only the LOCAL keyed cache file, a machine-local artifact.
package org.apache.calcite.adapter.file.iceberg;

import org.apache.iceberg.Schema;
import org.apache.iceberg.SchemaParser;
import org.apache.iceberg.Snapshot;
import org.apache.iceberg.Table;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keyed, durable cache of per-table Iceberg SCHEMA — column names, types, nullability, and
 * comments — so enumerating a catalog costs no object-store round trips.
 *
 * <h2>Why this exists</h2>
 *
 * <p>Measured on 24 schemas / 325 Iceberg tables against MinIO: enumerating the catalog cost
 * ~9.3s, and instrumentation attributed ALL 325 per-table Iceberg loads to a single call site —
 * {@code DuckDBJdbcSchema.refreshStaleIcebergViewIfNeeded}, which calls
 * {@code fsTable.getRowType(...).getFieldCount()} to detect view drift. Every other consumer then
 * hits the in-process memo. So one cache, serving {@link IcebergTable#getRowType}, removes the
 * whole cost.
 *
 * <h2>What is cached, and what deliberately is not</h2>
 *
 * <ul>
 *   <li><b>Row type and comments — cached.</b> The stored artifact is the Iceberg schema as
 *       {@link SchemaParser} JSON, which round-trips exactly: nested types, decimal precision,
 *       required/optional, and per-field {@code doc}. Nothing is re-derived or approximated, so a
 *       cache hit produces byte-for-byte the same {@code RelDataType} as a live read. Table-level
 *       and property-based column comments ride along, because they come from the same
 *       object-store read and would otherwise re-trigger it on their own.</li>
 *   <li><b>Statistics — NOT cached.</b> Row counts grow with every daily ingest and feed the
 *       planner; a stale cardinality produces bad join orders. {@code getStatistic()} keeps
 *       reading live, and is not on the catalog path anyway.</li>
 * </ul>
 *
 * <h2>Validity — the cache shipped with the JAR</h2>
 *
 * <p>The only cache that is served is the one the JAR ships, installed by {@link #installBundled}:
 * it was built by the seed build from the live tables. Nothing is read from the object store to
 * validate or refresh it, so a connection that installed no bundled cache misses every lookup and
 * reads live. A table added after the seed was built has no entry and reads live too.
 *
 * <p>Lookups are a hash hit — the file is parsed once per JVM.
 */
public final class IcebergSchemaCache {

  private static final Logger LOGGER = LoggerFactory.getLogger(IcebergSchemaCache.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Cache file name, written under the cache directory and shipped in the seed. */
  public static final String FILE_NAME = "iceberg-schema-cache.json";

  /** Set false via {@code iceberg.schema.cache.enabled=false} to bypass entirely. */
  private static final boolean ENABLED =
      !"false".equalsIgnoreCase(System.getProperty("iceberg.schema.cache.enabled"));

  private static final Map<String, TableSchema> ENTRIES = new ConcurrentHashMap<>();
  private static volatile boolean loaded;
  /** True once this JVM has installed the JAR's cache; only then does {@link #lookup} serve. */
  private static volatile boolean bundledInstalled;

  private IcebergSchemaCache() {
  }

  /**
   * One table's cached schema. Public fields are the on-disk JSON contract.
   */
  public static final class TableSchema {
    /** Table root path, e.g. {@code s3://bucket/schema/table}. The cache key. */
    public String path;
    /** Iceberg schema as {@link SchemaParser} JSON — lossless, including per-field doc. */
    public String schemaJson;
    /** Iceberg table property {@code comment}, or null when the table has none. */
    public String tableComment;
    /** Iceberg table property {@code column.comments} (a JSON map), or null. */
    public String columnCommentsJson;
    /**
     * Row count as of {@link #statsSnapshotId}, or null when never recorded. Trusted the same
     * way {@link #schemaJson} already is (see {@link #lookup}) -- once loaded, used as-is, no
     * live snapshot re-check per lookup; refreshed only via {@link #invalidate} or a reseed.
     */
    public Double rowCount;
    /** The Iceberg snapshot ID {@link #rowCount} was computed from, or null. Diagnostic only --
     * lookup() does not compare it against the table's current snapshot. */
    public Long statsSnapshotId;
    /** Per-column distinct-value count (lower-cased column name -&gt; NDV), or null when never
     * recorded. Same trust model as {@link #rowCount} -- see {@link #lookupNdv}. */
    public Map<String, Long> ndv;

    public TableSchema() {
    }
  }

  /** On-disk document: the keyed table entries, nothing else. */
  public static final class Document {
    public Map<String, TableSchema> tables = new LinkedHashMap<>();
  }

  // ---------------------------------------------------------------------------------------------
  // Local file
  // ---------------------------------------------------------------------------------------------

  /**
   * Resolves the cache directory: the system property {@code iceberg.metadata.cache.directory},
   * which is required. There is no default (REQ-1992): the process that hosts the adapter names a
   * directory it owns, since the cache holds the schemas of the tables it reads. The directory
   * name still says "metadata" for backward compatibility with existing on-disk artifacts.
   */
  static File cacheDir() {
    String configured = System.getProperty("iceberg.metadata.cache.directory");
    if (configured == null || configured.isEmpty()) {
      throw new IllegalStateException("The system property iceberg.metadata.cache.directory is "
          + "not set: the Iceberg schema cache has no default directory. Set it to a directory "
          + "this process owns.");
    }
    File dir = new File(configured);
    if (!dir.exists()) {
      dir.mkdirs();
    }
    return dir;
  }

  static File cacheFile() {
    return new File(cacheDir(), FILE_NAME);
  }

  /** Parses the cache file once per JVM. An absent or unreadable file leaves the cache empty. */
  private static void ensureLoaded() {
    if (loaded) {
      return;
    }
    synchronized (IcebergSchemaCache.class) {
      if (loaded) {
        return;
      }
      loaded = true;
      File f = cacheFile();
      if (!f.isFile()) {
        return;
      }
      try {
        Document doc = MAPPER.readValue(f, Document.class);
        if (doc.tables != null) {
          ENTRIES.putAll(doc.tables);
        }
        LOGGER.info("Iceberg schema cache loaded: {} tables from {}",
            ENTRIES.size(), f.getAbsolutePath());
      } catch (IOException e) {
        // A corrupt cache must never fail a connection — fall through to the live path.
        ENTRIES.clear();
        LOGGER.warn("Ignoring unreadable Iceberg schema cache {}: {}", f, e.getMessage());
      }
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Lookup / record — the read path
  // ---------------------------------------------------------------------------------------------

  /**
   * Returns the cached schema for a table root, or null on a miss. Every lookup misses until
   * {@link #installBundled} has installed the JAR's cache, so a caller can treat null as
   * "read it live".
   *
   * @param tablePath table root, e.g. {@code s3://bucket/schema/table}
   */
  public static TableSchema lookup(String tablePath) {
    if (!ENABLED || !bundledInstalled || tablePath == null) {
      return null;
    }
    ensureLoaded();
    return ENTRIES.get(tablePath);
  }

  /**
   * Records a table's live-read schema in memory. Persisting is explicit — see {@link #save} — so
   * an ordinary connection pays nothing beyond a map write, and only seed generation writes a file.
   *
   * @param tablePath table root; ignored when null
   * @param schema the Iceberg schema just read
   * @param properties the Iceberg table properties just read (may be null)
   */
  public static void record(String tablePath, Schema schema, Map<String, String> properties) {
    if (!ENABLED || tablePath == null || schema == null) {
      return;
    }
    ensureLoaded();
    TableSchema entry = new TableSchema();
    entry.path = tablePath;
    entry.schemaJson = SchemaParser.toJson(schema);
    if (properties != null) {
      entry.tableComment = properties.get("comment");
      entry.columnCommentsJson = properties.get("column.comments");
    }
    ENTRIES.put(tablePath, entry);
  }

  /**
   * Row count previously recorded for this table via {@link #recordStatistics}, or null if
   * none has been recorded yet.
   *
   * <p>Does not require an installed bundled cache: a row count recorded by this JVM from a
   * live read is reused across the per-query schema-tree rebuilds that otherwise discard
   * {@code IcebergTable}'s own instance-level {@code cachedRowCount} field every time.
   *
   * @param tablePath table root; returns null when null
   */
  public static Double lookupRowCount(String tablePath) {
    if (!ENABLED || tablePath == null) {
      return null;
    }
    ensureLoaded();
    TableSchema entry = ENTRIES.get(tablePath);
    return entry != null ? entry.rowCount : null;
  }

  /**
   * Per-column NDV map previously recorded for this table via {@link #recordNdv}, or null if
   * none has been recorded yet. Available on the same terms as
   * {@link #lookupRowCount}.
   *
   * @param tablePath table root; returns null when null
   */
  public static Map<String, Long> lookupNdv(String tablePath) {
    if (!ENABLED || tablePath == null) {
      return null;
    }
    ensureLoaded();
    TableSchema entry = ENTRIES.get(tablePath);
    return entry != null ? entry.ndv : null;
  }

  /**
   * Records a table's live-computed per-column NDV map in memory, merging into an existing
   * entry when present. Mirrors {@link #recordStatistics}: added because
   * {@code IcebergTable.publishedNdv()}'s own instance field is exactly as useless across the
   * per-query schema-tree rebuilds as {@code cachedRowCount} was before that fix -- confirmed
   * live (2026-09-18) via a publish_report call that timed out inside
   * {@code IcebergTable.getDistinctRowCount()} -&gt; {@code publishedNdv()} -&gt; a fresh
   * {@code loadIcebergTable()} on every rebuild, for the cost-based planner's per-GROUP-BY-column
   * cardinality estimate.
   *
   * @param tablePath table root; ignored when null
   * @param ndv the computed NDV map (lower-cased column name -&gt; distinct count)
   */
  public static void recordNdv(String tablePath, Map<String, Long> ndv) {
    if (!ENABLED || tablePath == null) {
      return;
    }
    ensureLoaded();
    TableSchema entry = ENTRIES.get(tablePath);
    if (entry == null) {
      entry = new TableSchema();
      entry.path = tablePath;
      ENTRIES.put(tablePath, entry);
    }
    entry.ndv = ndv;
  }

  /**
   * Records a table's live-computed row count in memory, merging into an existing entry when
   * present (creating a schema-less one otherwise, so recording order between this and
   * {@link #record} never matters). Persisting is explicit -- see {@link #save} -- so an
   * ordinary connection pays nothing beyond a map write, and only seed generation writes a file.
   *
   * <p>Added to close the one gap {@link #record} left: table/column comments and schema were
   * already cached this way, but row count -- what {@code CountStarStatisticsRule} and
   * {@code DuckDBIcebergCountStarRule} both need -- was not, so every fresh per-query schema-tree
   * rebuild (a new {@code IcebergTable} instance, whose own {@code cachedRowCount} field is
   * useless across rebuilds) re-ran a full Iceberg manifest walk for row count alone, even for
   * tables never referenced by that query. Confirmed live (2026-09-18): a trivial single-table
   * query touched hundreds of unrelated tables' row counts this way.
   *
   * @param tablePath table root; ignored when null
   * @param snapshotId the Iceberg snapshot ID {@code rowCount} was computed from
   * @param rowCount the computed row count
   */
  public static void recordStatistics(String tablePath, long snapshotId, double rowCount) {
    if (!ENABLED || tablePath == null) {
      return;
    }
    ensureLoaded();
    TableSchema entry = ENTRIES.get(tablePath);
    if (entry == null) {
      entry = new TableSchema();
      entry.path = tablePath;
      ENTRIES.put(tablePath, entry);
    }
    entry.rowCount = rowCount;
    entry.statsSnapshotId = snapshotId;
  }

  /** Snapshot summary key holding the table's total row count; maintained by every commit. */
  static final String TOTAL_RECORDS = "total-records";

  /**
   * Row count of the table's current snapshot, read from the snapshot summary's
   * {@value #TOTAL_RECORDS}. No manifest or data file is opened: the summary is part of the table
   * metadata the caller already holds.
   *
   * @param tablePath table root, for the error message
   * @param table loaded Iceberg table
   * @return the row count, or 0 for a table with no snapshot
   * @throws IllegalStateException when the snapshot's summary carries no usable total-records
   */
  static double snapshotRowCount(String tablePath, Table table) {
    Snapshot snapshot = table.currentSnapshot();
    if (snapshot == null) {
      return 0.0;
    }
    Map<String, String> summary = snapshot.summary();
    String total = summary == null ? null : summary.get(TOTAL_RECORDS);
    if (total == null) {
      throw new IllegalStateException("Iceberg snapshot " + snapshot.snapshotId() + " of "
          + tablePath + " has no '" + TOTAL_RECORDS + "' in its summary; the row count cannot be "
          + "read without walking data files, which is never done");
    }
    try {
      return Double.parseDouble(total);
    } catch (NumberFormatException e) {
      throw new IllegalStateException("Iceberg snapshot " + snapshot.snapshotId() + " of "
          + tablePath + " has a non-numeric '" + TOTAL_RECORDS + "': " + total, e);
    }
  }

  /**
   * Records, from table metadata alone, the statistics the planner needs for this table: the row
   * count from the snapshot summary and the per-column NDV the table's Puffin statistics file
   * publishes for the current snapshot (blob properties in the table metadata, no payload read).
   *
   * <p>NDV is recorded as an empty map when the table publishes none, so a lookup can tell
   * "described, nothing published" from "never described" and does not go back to the object store.
   * NDV is never computed from data.
   *
   * @param tablePath table root
   * @param table loaded Iceberg table
   * @return the recorded row count
   */
  public static double recordSnapshotStatistics(String tablePath, Table table) {
    double rowCount = snapshotRowCount(tablePath, table);
    Snapshot snapshot = table.currentSnapshot();
    recordStatistics(tablePath, snapshot == null ? -1L : snapshot.snapshotId(), rowCount);
    recordNdv(tablePath,
        org.apache.calcite.adapter.file.statistics.IcebergThetaStatistics.readNdv(table));
    return rowCount;
  }

  /**
   * Lists what is wrong with the cache relative to the tables a model declares: for each
   * {@code schema/table} either no entry, or an entry without a row count or the snapshot it was
   * read at. Empty means complete. Used by seed generation, which must fail rather than ship a
   * cache a runtime would have to fill from the object store.
   *
   * @param declared declared tables as {@code schema/table}
   * @return one problem description per incomplete table
   */
  public static List<String> incompleteTables(Collection<String> declared) {
    ensureLoaded();
    List<String> problems = new ArrayList<String>();
    for (String d : declared) {
      TableSchema found = null;
      for (Map.Entry<String, TableSchema> e : ENTRIES.entrySet()) {
        // A local warehouse's table location on Windows is separated by backslashes.
        if (e.getKey().replace('\\', '/').endsWith("/" + d)) {
          found = e.getValue();
          break;
        }
      }
      if (found == null) {
        problems.add(d + ": no entry in the schema cache");
      } else if (found.rowCount == null || found.statsSnapshotId == null) {
        problems.add(d + ": entry has no row count / statsSnapshotId");
      }
    }
    return problems;
  }

  /**
   * Drops a single table's cached schema, forcing the next {@link #lookup} to miss and the
   * caller to fall back to a live read. Used when a caller has independent proof the cached
   * entry is stale — e.g. DuckDB itself reports a bound view's column list no longer matches
   * live reality — see {@code EtagRetryConnection}'s view-type-drift repair.
   *
   * @param tablePath table root, e.g. {@code s3://bucket/schema/table}; ignored when null
   */
  public static void invalidate(String tablePath) {
    if (tablePath != null) {
      ENTRIES.remove(tablePath);
    }
  }

  /** System property that makes seed generation ignore the JAR's own cache and read live. */
  public static final String REBUILD_PROPERTY = "iceberg.schema.cache.rebuild";

  /** Number of entries currently held — used by seed generation to report what it materialized. */
  public static int size() {
    ensureLoaded();
    return ENTRIES.size();
  }

  /**
   * Writes the cache file atomically.
   *
   * @return true when the file was written
   */
  public static boolean save() {
    ensureLoaded();
    File target = cacheFile();
    try {
      Document doc = new Document();
      doc.tables.putAll(ENTRIES);
      File tmp = File.createTempFile("schemacache", ".tmp", cacheDir());
      MAPPER.writerWithDefaultPrettyPrinter().writeValue(tmp, doc);
      replace(tmp, target);
      LOGGER.info("Iceberg schema cache written: {} tables -> {}",
          ENTRIES.size(), target.getAbsolutePath());
      return true;
    // fallback-guard: allow save() returns false on IOException, the same distinguishable boolean success/failure contract
    } catch (IOException e) {
      LOGGER.warn("Could not write Iceberg schema cache {}: {}", target, e.getMessage());
      return false;
    }
  }

  /**
   * Installs the cache shipped inside the JAR over whatever the cache directory holds, and serves
   * it from then on. Does nothing while {@link #REBUILD_PROPERTY} is set: a seed build creates the
   * cache again from the live tables, and an earlier one may describe tables that have since
   * changed or gone.
   *
   * @param bundled the resource stream; closed by the caller
   * @return true when the bundled cache is installed
   */
  public static boolean installBundled(InputStream bundled) {
    if (!ENABLED || bundled == null || Boolean.getBoolean(REBUILD_PROPERTY)) {
      return false;
    }
    File target = cacheFile();
    try {
      byte[] bytes = readFully(bundled);
      synchronized (IcebergSchemaCache.class) {
        if (!target.isFile()
            || !Arrays.equals(bytes, java.nio.file.Files.readAllBytes(target.toPath()))) {
          File tmp = File.createTempFile("schemacache", ".tmp", cacheDir());
          java.nio.file.Files.write(tmp.toPath(), bytes);
          replace(tmp, target);
          ENTRIES.clear();
          loaded = false;
          LOGGER.info("Installed bundled Iceberg schema cache -> {} ({} bytes)",
              target.getAbsolutePath(), bytes.length);
        }
        bundledInstalled = true;
      }
      return true;
    // fallback-guard: allow installBundled() returns false on failure, after which every lookup misses and reads live
    } catch (IOException e) {
      LOGGER.warn("Could not install bundled Iceberg schema cache: {}", e.getMessage());
      return false;
    }
  }

  /** Reads a stream fully into memory; the bundled cache is a bounded JAR resource. */
  private static byte[] readFully(InputStream in) throws IOException {
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  /** Drops all state — the maintenance flush, and the hook used by tests. */
  public static void invalidate() {
    ENTRIES.clear();
    loaded = false;
    bundledInstalled = false;
    File f = cacheFile();
    if (f.isFile() && !f.delete()) {
      LOGGER.warn("Could not delete Iceberg schema cache {}", f);
    }
  }

  private static void replace(File tmp, File target) throws IOException {
    try {
      java.nio.file.Files.move(tmp.toPath(), target.toPath(),
          java.nio.file.StandardCopyOption.REPLACE_EXISTING,
          java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      java.nio.file.Files.move(tmp.toPath(), target.toPath(),
          java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
  }
}
