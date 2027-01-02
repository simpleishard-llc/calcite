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
package org.apache.calcite.adapter.govdata.etl;

import org.apache.calcite.adapter.file.iceberg.IcebergTableWriter;
import org.apache.calcite.adapter.file.iceberg.S3FileIOTables;

import org.apache.iceberg.DataFile;
import org.apache.iceberg.FileScanTask;
import org.apache.iceberg.MetricsConfig;
import org.apache.iceberg.Schema;
import org.apache.iceberg.SchemaParser;
import org.apache.iceberg.Table;
import org.apache.iceberg.io.CloseableIterable;
import org.apache.iceberg.io.FileIO;
import org.apache.iceberg.io.InputFile;
import org.apache.iceberg.io.OutputFile;
import org.apache.iceberg.parquet.ParquetUtil;
import org.apache.iceberg.relocated.com.google.common.base.Charsets;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Backs up the live files of an Iceberg table and adds chosen partitions of that backup back into
 * a table that was rebuilt under a newer schema.
 *
 * <p>A rebuild renumbers column field IDs when columns are inserted, so the old data files cannot
 * simply be registered in the new table: their embedded IDs would resolve to the wrong columns.
 * {@code addback} therefore rewrites the rows through the new table's own writer, matching by
 * column name, and commits every new file in one append under the table's commit lock.
 *
 * <p>{@code backup} copies exactly the files the table's current snapshot references (not the
 * directory listing, which also holds files superseded by compaction), plus {@code schema.json}
 * and {@code MANIFEST.tsv} (relative path, rows, bytes). It refuses a snapshot with delete files.
 *
 * <p>Both commands default to a dry run; pass {@code --execute} to write.
 *
 * <pre>
 *   IcebergBackupRestoreRunner backup  --table s3://b/health/t --backup s3://b/_backup/t [--execute]
 *   IcebergBackupRestoreRunner addback --table s3://b/health/t --backup s3://b/_backup/t
 *       --partition year=2018 --null-columns physician_npi,physician_middle_name [--execute]
 * </pre>
 * S3 credentials come from {@code AWS_ACCESS_KEY_ID}, {@code AWS_SECRET_ACCESS_KEY} and
 * {@code AWS_ENDPOINT_OVERRIDE}.
 */
public final class IcebergBackupRestoreRunner {

  private static final String SCHEMA_FILE = "schema.json";
  private static final String MANIFEST_FILE = "MANIFEST.tsv";
  private static final int COPY_BUFFER = 1 << 20;

  private IcebergBackupRestoreRunner() {
  }

  /** One backed-up data file as recorded in the manifest. */
  private static final class Entry {
    final String relativePath;
    final long rows;
    final long bytes;

    Entry(String relativePath, long rows, long bytes) {
      this.relativePath = relativePath;
      this.rows = rows;
      this.bytes = bytes;
    }
  }

  public static void main(String[] args) throws IOException {
    if (args.length == 0 || "--help".equals(args[0]) || "-h".equals(args[0])) {
      usage();
      return;
    }
    String command = args[0];
    String tablePath = null;
    String backup = null;
    String partition = null;
    Set<String> nullColumns = new HashSet<String>();
    boolean execute = false;
    for (int i = 1; i < args.length; i++) {
      String a = args[i];
      if ("--table".equals(a) && i + 1 < args.length) {
        tablePath = trimSlash(args[++i]);
      } else if ("--backup".equals(a) && i + 1 < args.length) {
        backup = trimSlash(args[++i]);
      } else if ("--partition".equals(a) && i + 1 < args.length) {
        partition = args[++i];
      } else if ("--null-columns".equals(a) && i + 1 < args.length) {
        for (String c : args[++i].split(",")) {
          if (!c.trim().isEmpty()) {
            nullColumns.add(c.trim());
          }
        }
      } else if ("--execute".equals(a)) {
        execute = true;
      } else {
        throw new IllegalArgumentException("Unknown argument: " + a);
      }
    }
    if (tablePath == null || backup == null) {
      usage();
      System.exit(2);
      return;
    }
    Map<String, String> s3 = new HashMap<String, String>();
    s3.put("accessKeyId", System.getenv("AWS_ACCESS_KEY_ID"));
    s3.put("secretAccessKey", System.getenv("AWS_SECRET_ACCESS_KEY"));
    s3.put("endpoint", System.getenv("AWS_ENDPOINT_OVERRIDE"));
    Table table = S3FileIOTables.loadWritable(tablePath, s3);

    System.out.println(execute ? "MODE: EXECUTE" : "MODE: DRY RUN (pass --execute to write)");
    if ("backup".equals(command)) {
      backup(table, backup, execute);
    } else if ("addback".equals(command)) {
      if (partition == null || nullColumns.isEmpty()) {
        throw new IllegalArgumentException("addback needs --partition col=value and --null-columns");
      }
      addBack(table, backup, partition, nullColumns, execute);
    } else {
      usage();
      System.exit(2);
    }
  }

  private static void backup(Table table, String backup, boolean execute) throws IOException {
    table.refresh();
    FileIO io = table.io();
    String dataRoot = table.location() + "/data/";
    List<Entry> entries = new ArrayList<Entry>();
    long totalRows = 0;
    long totalBytes = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().planFiles()) {
      for (FileScanTask task : tasks) {
        if (!task.deletes().isEmpty()) {
          throw new IllegalStateException("Snapshot has delete files for "
              + task.file().path() + "; a plain file copy would resurrect deleted rows");
        }
        String path = task.file().path().toString();
        int idx = path.indexOf("/data/");
        if (idx < 0) {
          throw new IllegalStateException("Data file outside " + dataRoot + ": " + path);
        }
        entries.add(new Entry(path.substring(idx + 6), task.file().recordCount(),
            task.file().fileSizeInBytes()));
        totalRows += task.file().recordCount();
        totalBytes += task.file().fileSizeInBytes();
      }
    }
    System.out.printf("Live files: %,d  rows: %,d  bytes: %,d%n", entries.size(), totalRows,
        totalBytes);
    if (!execute) {
      return;
    }
    for (Entry e : entries) {
      String dst = backup + "/data/" + e.relativePath;
      copy(io, table.location() + "/data/" + e.relativePath, dst);
      long written = io.newInputFile(dst).getLength();
      if (written != e.bytes) {
        throw new IllegalStateException("Copy of " + e.relativePath + " is " + written
            + " bytes, expected " + e.bytes);
      }
    }
    StringBuilder manifest = new StringBuilder();
    for (Entry e : entries) {
      manifest.append(e.relativePath).append('\t').append(e.rows).append('\t').append(e.bytes)
          .append('\n');
    }
    writeText(io, backup + "/" + MANIFEST_FILE, manifest.toString());
    writeText(io, backup + "/" + SCHEMA_FILE, SchemaParser.toJson(table.schema()));
    System.out.printf("Backup written: %,d files, %,d rows (footer-verified on read-back below)%n",
        entries.size(), totalRows);
    long footerRows = 0;
    for (Entry e : entries) {
      footerRows += footerRows(io, backup + "/data/" + e.relativePath);
    }
    if (footerRows != totalRows) {
      throw new IllegalStateException("Backup footers hold " + footerRows
          + " rows but the snapshot reports " + totalRows);
    }
    System.out.printf("Backup verified: footers hold %,d rows = snapshot rows%n", footerRows);
  }

  private static void addBack(Table table, String backup, String partition,
      Set<String> nullColumns, boolean execute) throws IOException {
    table.refresh();
    FileIO io = table.io();
    String[] kv = partition.split("=", 2);
    if (kv.length != 2) {
      throw new IllegalArgumentException("--partition must be col=value: " + partition);
    }
    String dirToken = "/" + kv[0] + "=" + kv[1] + "/";
    Schema sourceSchema = SchemaParser.fromJson(readText(io, backup + "/" + SCHEMA_FILE));

    List<Entry> selected = new ArrayList<Entry>();
    long selectedRows = 0;
    for (String line : readText(io, backup + "/" + MANIFEST_FILE).split("\n")) {
      if (line.isEmpty()) {
        continue;
      }
      String[] f = line.split("\t");
      if (("/" + f[0]).contains(dirToken)) {
        selected.add(new Entry(f[0], Long.parseLong(f[1]), Long.parseLong(f[2])));
        selectedRows += Long.parseLong(f[1]);
      }
    }
    if (selected.isEmpty()) {
      throw new IllegalStateException("No backed-up file matches " + partition);
    }
    long existing = rowsInPartition(table, kv[0], kv[1]);
    System.out.printf("Backup files for %s: %,d  rows: %,d; target already holds %,d such rows%n",
        partition, selected.size(), selectedRows, existing);
    if (existing != 0) {
      throw new IllegalStateException("Target already holds rows for " + partition
          + "; adding them again would duplicate them");
    }
    if (!execute) {
      return;
    }
    IcebergTableWriter writer = new IcebergTableWriter(table, null);
    List<DataFile> files = new ArrayList<DataFile>();
    long written = 0;
    for (Entry e : selected) {
      String src = backup + "/data/" + e.relativePath;
      if (footerRows(io, src) != e.rows) {
        throw new IllegalStateException(src + " footer rows differ from MANIFEST.tsv");
      }
      DataFile df = writer.copyRowsFromParquet(src, sourceSchema, nullColumns,
          partitionValues(e.relativePath));
      if (df == null || df.recordCount() != e.rows) {
        throw new IllegalStateException("Rewrite of " + src + " produced "
            + (df == null ? 0 : df.recordCount()) + " rows, expected " + e.rows);
      }
      files.add(df);
      written += df.recordCount();
    }
    if (written != selectedRows) {
      throw new IllegalStateException("Rewrote " + written + " rows, expected " + selectedRows);
    }
    writer.bulkCommitDataFiles(files);
    System.out.printf("Committed %,d files, %,d rows to %s%n", files.size(), written,
        table.location());
  }

  private static Map<String, String> partitionValues(String relativePath) {
    Map<String, String> values = new LinkedHashMap<String, String>();
    String[] parts = relativePath.split("/");
    for (int i = 0; i < parts.length - 1; i++) {
      String[] kv = parts[i].split("=", 2);
      if (kv.length == 2) {
        values.put(kv[0], kv[1]);
      }
    }
    return values;
  }

  private static long rowsInPartition(Table table, String column, String value)
      throws IOException {
    long rows = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().planFiles()) {
      for (FileScanTask task : tasks) {
        if (task.file().path().toString().contains("/" + column + "=" + value + "/")) {
          rows += task.file().recordCount();
        }
      }
    }
    return rows;
  }

  private static long footerRows(FileIO io, String path) {
    return ParquetUtil.fileMetrics(io.newInputFile(path), MetricsConfig.getDefault())
        .recordCount();
  }

  private static void copy(FileIO io, String from, String to) throws IOException {
    InputFile in = io.newInputFile(from);
    OutputFile out = io.newOutputFile(to);
    byte[] buf = new byte[COPY_BUFFER];
    try (InputStream is = in.newStream(); OutputStream os = out.createOrOverwrite()) {
      int n;
      while ((n = is.read(buf)) > 0) {
        os.write(buf, 0, n);
      }
    }
  }

  private static void writeText(FileIO io, String path, String text) throws IOException {
    try (OutputStream os = io.newOutputFile(path).createOrOverwrite()) {
      os.write(text.getBytes(Charsets.UTF_8));
    }
  }

  private static String readText(FileIO io, String path) throws IOException {
    InputFile in = io.newInputFile(path);
    byte[] data = new byte[(int) in.getLength()];
    try (InputStream is = in.newStream()) {
      int off = 0;
      while (off < data.length) {
        int n = is.read(data, off, data.length - off);
        if (n < 0) {
          throw new IOException("Short read of " + path);
        }
        off += n;
      }
    }
    return new String(ByteBuffer.wrap(data).array(), Charsets.UTF_8);
  }

  private static String trimSlash(String s) {
    return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
  }

  private static void usage() {
    System.out.println("Usage: IcebergBackupRestoreRunner backup  --table <path> --backup <path>"
        + " [--execute]");
    System.out.println("       IcebergBackupRestoreRunner addback --table <path> --backup <path>"
        + " --partition col=value --null-columns c1,c2 [--execute]");
  }
}
