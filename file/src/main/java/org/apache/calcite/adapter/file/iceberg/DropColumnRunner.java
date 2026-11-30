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
package org.apache.calcite.adapter.file.iceberg;

import org.apache.iceberg.FileScanTask;
import org.apache.iceberg.Metrics;
import org.apache.iceberg.MetricsConfig;
import org.apache.iceberg.PartitionField;
import org.apache.iceberg.Table;
import org.apache.iceberg.TableProperties;
import org.apache.iceberg.io.CloseableIterable;
import org.apache.iceberg.mapping.MappingUtil;
import org.apache.iceberg.mapping.NameMapping;
import org.apache.iceberg.parquet.ParquetUtil;
import org.apache.iceberg.types.Types;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Removes a column that holds no values from an Iceberg table, as a metadata-only schema change.
 *
 * <p>{@code IcebergMaterializationWriter} never removes a column that a table has and the schema
 * config no longer declares, so a column taken out of a config stays in the live table until it is
 * dropped here. No data file is rewritten or deleted.
 *
 * <p>The drop is refused unless the footer of every live data file shows that the column is either
 * absent from the file or null in every row. A partition source column is refused.
 *
 * <p>Usage (reports only, unless {@code --execute} is given):
 * <pre>{@code
 * java -cp sih-govdata.jar org.apache.calcite.adapter.file.iceberg.DropColumnRunner \
 *   --warehouse s3://bucket/econ \
 *   --table ita_data \
 *   --column some_column \
 *   [--execute]
 * }</pre>
 */
public final class DropColumnRunner {

  private static final Logger LOGGER = LoggerFactory.getLogger(DropColumnRunner.class);

  private DropColumnRunner() {
  }

  public static void main(String[] args) throws IOException {
    String warehouse = null;
    String tableName = null;
    String column = null;
    boolean execute = false;

    for (int i = 0; i < args.length; i++) {
      switch (args[i]) {
      case "--warehouse":
        warehouse = args[++i];
        break;
      case "--table":
        tableName = args[++i];
        break;
      case "--column":
        column = args[++i];
        break;
      case "--execute":
        execute = true;
        break;
      default:
        throw new IllegalArgumentException("Unknown argument: " + args[i]);
      }
    }

    if (warehouse == null || tableName == null || column == null) {
      throw new IllegalArgumentException("Usage: DropColumnRunner --warehouse <s3 path> "
          + "--table <name> --column <name> [--execute]");
    }

    Map<String, String> hadoopConfig = s3Config();
    Map<String, Object> catalogConfig = new HashMap<String, Object>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", warehouse);
    catalogConfig.put("hadoopConfig", hadoopConfig);
    Table table = IcebergCatalogManager.loadTable(catalogConfig, tableName);

    if (dropEmptyColumn(table, column, execute)) {
      IcebergSchemaCache.unpublish(table.location(), hadoopConfig);
    }
  }

  /**
   * Drops {@code column} from {@code table} if no live data file holds a value in it.
   *
   * @param table the table to change
   * @param column name of a top-level primitive column
   * @param execute false to check and report without committing
   * @return true when the drop was committed
   * @throws IllegalArgumentException if the table has no such column, or it is nested or a
   *     partition source column
   * @throws IllegalStateException if a data file holds a value in the column, or its footer does
   *     not record the column's null count
   */
  static boolean dropEmptyColumn(Table table, String column, boolean execute) throws IOException {
    final IOException[] failure = new IOException[1];
    final boolean[] committed = new boolean[1];
    // Writers commit under this lock, so no data file can be added between the check and the drop.
    CrossProcessCommitLock.runExclusive(table.location(), () -> {
      table.refresh();
      try {
        int files = verifyEmpty(table, column);
        LOGGER.info("Column '{}' of {} holds no value in any of {} live data files", column,
            table.location(), files);
      } catch (IOException e) {
        failure[0] = e;
        return;
      }
      if (!execute) {
        LOGGER.info("Report only: pass --execute to drop column '{}'", column);
        return;
      }
      table.updateSchema().deleteColumn(column).commit();
      committed[0] = true;
      LOGGER.info("Dropped column '{}' from {}", column, table.location());
    });
    if (failure[0] != null) {
      throw failure[0];
    }
    return committed[0];
  }

  private static int verifyEmpty(Table table, String column) throws IOException {
    Types.NestedField field = table.schema().asStruct().field(column);
    if (field == null) {
      throw new IllegalArgumentException(
          "Table " + table.location() + " has no column '" + column + "'");
    }
    if (!field.type().isPrimitiveType()) {
      throw new IllegalArgumentException("Column '" + column + "' is not a primitive column");
    }
    for (PartitionField partitionField : table.spec().fields()) {
      if (partitionField.sourceId() == field.fieldId()) {
        throw new IllegalArgumentException("Column '" + column + "' is a partition column");
      }
    }

    NameMapping nameMapping = MappingUtil.create(table.schema());
    MetricsConfig counts = MetricsConfig.fromProperties(
        Collections.singletonMap(TableProperties.DEFAULT_WRITE_METRICS_MODE, "counts"));
    int files = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().planFiles()) {
      for (FileScanTask task : tasks) {
        String path = task.file().path().toString();
        Metrics metrics =
            ParquetUtil.fileMetrics(table.io().newInputFile(path), counts, nameMapping);
        files++;
        Long values = metrics.valueCounts().get(field.fieldId());
        if (values == null) {
          continue;
        }
        Long nulls = metrics.nullValueCounts().get(field.fieldId());
        if (nulls == null) {
          throw new IllegalStateException(
              "No null count for column '" + column + "' in " + path + "; not dropping it");
        }
        if (!nulls.equals(values)) {
          throw new IllegalStateException("Column '" + column + "' holds "
              + (values - nulls) + " value(s) in " + path + "; not dropping it");
        }
      }
    }
    return files;
  }

  private static Map<String, String> s3Config() {
    Map<String, String> config = new HashMap<String, String>();
    config.put("fs.s3a.access.key", requireEnv("AWS_ACCESS_KEY_ID"));
    config.put("fs.s3a.secret.key", requireEnv("AWS_SECRET_ACCESS_KEY"));
    config.put("fs.s3a.endpoint", requireEnv("AWS_ENDPOINT_OVERRIDE"));
    config.put("fs.s3a.path.style.access", "true");
    return config;
  }

  private static String requireEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isEmpty()) {
      throw new IllegalStateException(name + " is not set");
    }
    return value;
  }
}
