/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.etl;

import org.apache.calcite.adapter.file.iceberg.S3FileIOTables;

import org.apache.iceberg.Table;
import org.apache.iceberg.types.Types;

import java.util.HashMap;
import java.util.Map;

/**
 * Removes one column from an Iceberg table's schema, metadata only: no data file is read or
 * rewritten. Refuses to run unless the column is entirely null, so no values are lost.
 *
 * <p>The ETL writer never drops a column on its own (a stale-jar writer must not remove a column
 * another writer added), so a column removed from a schema YAML needs this explicit step.
 *
 * <pre>
 *   IcebergDropColumnRunner --table s3://bucket/schema/table --column name [--execute]
 * </pre>
 * Without {@code --execute} it only reports. S3 credentials come from {@code AWS_ACCESS_KEY_ID},
 * {@code AWS_SECRET_ACCESS_KEY} and {@code AWS_ENDPOINT_OVERRIDE}.
 */
public final class IcebergDropColumnRunner {
  private IcebergDropColumnRunner() {
  }

  public static void main(String[] args) throws Exception {
    String tablePath = null;
    String column = null;
    boolean execute = false;
    for (int i = 0; i < args.length; i++) {
      if ("--table".equals(args[i]) && i + 1 < args.length) {
        tablePath = args[++i];
      } else if ("--column".equals(args[i]) && i + 1 < args.length) {
        column = args[++i];
      } else if ("--execute".equals(args[i])) {
        execute = true;
      } else {
        usage();
        System.exit(2);
      }
    }
    if (tablePath == null || column == null) {
      usage();
      System.exit(2);
    }
    Map<String, String> s3 = new HashMap<String, String>();
    s3.put("accessKeyId", System.getenv("AWS_ACCESS_KEY_ID"));
    s3.put("secretAccessKey", System.getenv("AWS_SECRET_ACCESS_KEY"));
    s3.put("endpoint", System.getenv("AWS_ENDPOINT_OVERRIDE"));

    Table table = S3FileIOTables.loadWritable(tablePath, s3);
    Types.NestedField field = table.schema().findField(column);
    if (field == null) {
      System.err.println("Column " + column + " is not in " + tablePath + "; nothing to drop");
      System.exit(1);
    }
    long nonNull = nonNullCount(table, field);
    System.out.println("Table " + tablePath + ": column " + column + " (id " + field.fieldId()
        + ") non-null values in current snapshot: " + nonNull);
    if (nonNull != 0) {
      System.err.println("Refusing: column holds data");
      System.exit(1);
    }
    if (!execute) {
      System.out.println("DRY RUN: pass --execute to drop the column (metadata only)");
      return;
    }
    table.updateSchema().deleteColumn(column).commit();
    table.refresh();
    System.out.println("Dropped " + column + "; schema now " + table.schema().columns().size()
        + " fields, snapshot " + (table.currentSnapshot() == null ? "none"
        : table.currentSnapshot().snapshotId()));
  }

  /** Counts non-null values from per-file column stats; fails if stats are missing. */
  private static long nonNullCount(Table table, Types.NestedField field) throws Exception {
    long total = 0;
    try (org.apache.iceberg.io.CloseableIterable<org.apache.iceberg.FileScanTask> tasks =
        table.newScan().includeColumnStats().planFiles()) {
      for (org.apache.iceberg.FileScanTask task : tasks) {
        org.apache.iceberg.DataFile f = task.file();
        Long values = f.valueCounts() == null ? null : f.valueCounts().get(field.fieldId());
        Long nulls = f.nullValueCounts() == null ? null : f.nullValueCounts().get(field.fieldId());
        if (values == null || nulls == null) {
          throw new IllegalStateException("No column stats for " + f.path()
              + "; cannot prove the column is empty");
        }
        total += values - nulls;
      }
    }
    return total;
  }

  private static void usage() {
    System.err.println("Usage: IcebergDropColumnRunner --table s3://bucket/schema/table "
        + "--column name [--execute]");
  }
}
