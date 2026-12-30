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

import org.apache.iceberg.Table;

import java.util.HashMap;
import java.util.Map;

/**
 * Moves the rows of data files that have no partition value for a column into the partitions the
 * rows' own values name, replacing the files in one snapshot.
 *
 * <p>For a file written with a null partition tuple whose rows do carry the value (so scans return
 * them, but a scan pruned on the partition misses them) and whose source cannot be reloaded. The
 * sibling {@link IcebergPartitionDeleteRunner} {@code --null-partition} would delete such a file;
 * this keeps the rows.
 *
 * <p>Dry run by default. Refuses when the column is null in any row, when a target partition
 * already holds rows (unless {@code --allow-append}), and when the rewritten row count differs
 * from the source. Prints the snapshot to roll back to.
 *
 * <pre>
 *   IcebergPartitionMoveRunner --warehouse s3://bucket/ref --table sec_company_tickers
 *       --column as_of [--allow-append] [--execute]
 * </pre>
 * S3 credentials come from {@code AWS_ACCESS_KEY_ID}, {@code AWS_SECRET_ACCESS_KEY} and
 * {@code AWS_ENDPOINT_OVERRIDE}.
 */
public final class IcebergPartitionMoveRunner {

  private IcebergPartitionMoveRunner() {
  }

  public static void main(String[] args) throws Exception {
    String warehouse = null;
    String tableName = null;
    String column = null;
    boolean execute = false;
    boolean allowAppend = false;
    for (int i = 0; i < args.length; i++) {
      String a = args[i];
      if ("--warehouse".equals(a) && i + 1 < args.length) {
        warehouse = args[++i];
      } else if ("--table".equals(a) && i + 1 < args.length) {
        tableName = args[++i];
      } else if ("--column".equals(a) && i + 1 < args.length) {
        column = args[++i];
      } else if ("--allow-append".equals(a)) {
        allowAppend = true;
      } else if ("--execute".equals(a)) {
        execute = true;
      } else {
        usage();
        System.exit(2);
        return;
      }
    }
    if (warehouse == null || tableName == null || column == null) {
      usage();
      System.exit(2);
      return;
    }
    Map<String, String> s3Config = new HashMap<String, String>();
    s3Config.put("accessKeyId", System.getenv("AWS_ACCESS_KEY_ID"));
    s3Config.put("secretAccessKey", System.getenv("AWS_SECRET_ACCESS_KEY"));
    s3Config.put("endpoint", System.getenv("AWS_ENDPOINT_OVERRIDE"));
    String base = warehouse.endsWith("/")
        ? warehouse.substring(0, warehouse.length() - 1) : warehouse;

    Table table = S3FileIOTables.loadWritable(base + "/" + tableName, s3Config);
    System.out.println(execute ? "MODE: EXECUTE" : "MODE: DRY RUN (pass --execute to move)");
    try {
      IcebergTableWriter.PartitionMoveReport r =
          new IcebergTableWriter(table, null).movePartitionlessFiles(column, execute, allowAppend);
      System.out.printf("%s: %d file(s), %,d rows without a %s partition%n",
          tableName, r.sourceFiles.size(), r.sourceRows, column);
      for (Map.Entry<String, Long> e : r.rowsByTargetPartition.entrySet()) {
        System.out.printf("  -> %s : %,d rows%n", e.getKey(), e.getValue());
      }
      if (r.committedSnapshotId != null) {
        System.out.println("Committed snapshot " + r.committedSnapshotId
            + "; roll back to snapshot " + r.rollbackSnapshotId);
      }
    } catch (IllegalStateException e) {
      System.out.println("REFUSED: " + e.getMessage());
      System.exit(1);
    }
  }

  private static void usage() {
    System.out.println("Usage: IcebergPartitionMoveRunner --warehouse <path> --table <t> "
        + "--column <partition column> [--allow-append] [--execute]");
  }
}
