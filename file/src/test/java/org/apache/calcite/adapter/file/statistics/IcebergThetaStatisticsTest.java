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
package org.apache.calcite.adapter.file.statistics;

import org.apache.datasketches.theta.UpdateSketch;

import org.apache.hadoop.conf.Configuration;

import org.apache.iceberg.BlobMetadata;
import org.apache.iceberg.DataFiles;
import org.apache.iceberg.GenericBlobMetadata;
import org.apache.iceberg.GenericStatisticsFile;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Snapshot;
import org.apache.iceberg.StatisticsFile;
import org.apache.iceberg.Table;
import org.apache.iceberg.hadoop.HadoopTables;
import org.apache.iceberg.puffin.Blob;
import org.apache.iceberg.puffin.Puffin;
import org.apache.iceberg.puffin.PuffinWriter;
import org.apache.iceberg.puffin.StandardBlobTypes;
import org.apache.iceberg.types.Types;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link IcebergThetaStatistics}. */
@Tag("unit")
class IcebergThetaStatisticsTest {

  @TempDir File dir;

  @Test void listsOneSketchBlobHoweverManyPartitions() {
    Table table = newTable();
    IcebergThetaStatistics stats = new IcebergThetaStatistics();
    for (int p = 0; p < 50; p++) {
      stats.addRow("part=p" + p, row("p" + p, "v" + p));
    }
    stats.commit(table, statsPath(table));

    // One sketch blob plus one cardinality per column.
    assertEquals(3, blobs(table).size());
    assertEquals(Long.valueOf(50), IcebergThetaStatistics.readNdv(table).get("val"));
    assertTrue(IcebergThetaStatistics.hasCarryForwardStatistics(table));
  }

  @Test void highCardinalityPartitionStaysWithinSketchLimitAndKeepsEstimate() {
    Table table = newTable();
    IcebergThetaStatistics stats = new IcebergThetaStatistics();
    for (int i = 0; i < 50000; i++) {
      stats.addRow("part=a", row("a", "v" + i));
    }
    stats.commit(table, statsPath(table));

    long ndv = IcebergThetaStatistics.readNdv(table).get("val");
    assertTrue(Math.abs(ndv - 50000) < 50000 * 0.15, "estimate " + ndv);

    // A second run that leaves part=a untouched carries it forward through decode and shrink.
    IcebergThetaStatistics next = new IcebergThetaStatistics();
    next.addRow("part=b", row("b", "x"));
    next.commit(table, statsPath(table));
    long carried = IcebergThetaStatistics.readNdv(table).get("val");
    assertTrue(Math.abs(carried - 50001) < 50001 * 0.15, "estimate " + carried);
  }

  @Test void carriesUntouchedPartitionsAndReplacesRewrittenOnes() {
    Table table = newTable();
    IcebergThetaStatistics first = new IcebergThetaStatistics();
    first.addRow("part=a", row("a", "1"));
    first.addRow("part=b", row("b", "2"));
    first.addRow("part=b", row("b", "3"));
    first.commit(table, statsPath(table));

    IcebergThetaStatistics second = new IcebergThetaStatistics();
    second.addRow("part=b", row("b", "4"));
    second.commit(table, statsPath(table));

    assertEquals(Long.valueOf(2), IcebergThetaStatistics.readNdv(table).get("val"));
    assertEquals(3, blobs(table).size());
  }

  @Test void upgradesAFileHoldingOneBlobPerPartition() throws Exception {
    Table table = newTable();
    writeBlobPerPartition(table, "part=a", "1");

    assertTrue(IcebergThetaStatistics.hasCarryForwardStatistics(table));

    IcebergThetaStatistics next = new IcebergThetaStatistics();
    next.addRow("part=b", row("b", "2"));
    next.commit(table, statsPath(table));

    assertEquals(Long.valueOf(2), IcebergThetaStatistics.readNdv(table).get("val"));
    assertEquals(3, blobs(table).size());
  }

  private Table newTable() {
    Schema schema =
        new Schema(Types.NestedField.required(1, "part", Types.StringType.get()),
            Types.NestedField.optional(2, "val", Types.StringType.get()));
    PartitionSpec spec = PartitionSpec.builderFor(schema).identity("part").build();
    Table table =
        new HadoopTables(new Configuration())
            .create(schema, spec, new File(dir, UUID.randomUUID().toString()).toURI().toString());
    // Statistics attach to a snapshot; the data file itself is never opened.
    table.newAppend()
        .appendFile(
            DataFiles.builder(spec)
                .withPath(table.location() + "/data/a.parquet")
                .withPartitionPath("part=a")
                .withFileSizeInBytes(1)
                .withRecordCount(1)
                .build())
        .commit();
    return table;
  }

  private static void writeBlobPerPartition(Table table, String partition, String value)
      throws Exception {
    Snapshot snapshot = table.currentSnapshot();
    String path = statsPath(table);
    UpdateSketch sketch = UpdateSketch.builder().build();
    sketch.update(value);
    Map<String, String> props = new LinkedHashMap<String, String>();
    props.put("ndv", "1");
    props.put("calcite.partition", partition);
    List<BlobMetadata> written = new ArrayList<BlobMetadata>();
    long fileSize;
    long footerSize;
    try (PuffinWriter writer = Puffin.write(table.io().newOutputFile(path)).build()) {
      writer.add(
          new Blob(StandardBlobTypes.APACHE_DATASKETCHES_THETA_V1, Collections.singletonList(2),
              snapshot.snapshotId(), snapshot.sequenceNumber(),
              ByteBuffer.wrap(sketch.compact().toByteArray()), null, props));
      writer.finish();
      for (org.apache.iceberg.puffin.BlobMetadata pm : writer.writtenBlobsMetadata()) {
        written.add(GenericBlobMetadata.from(pm));
      }
      fileSize = writer.fileSize();
      footerSize = writer.footerSize();
    }
    table.updateStatistics()
        .setStatistics(snapshot.snapshotId(),
            new GenericStatisticsFile(snapshot.snapshotId(), path, fileSize, footerSize, written))
        .commit();
  }

  private static List<BlobMetadata> blobs(Table table) {
    List<BlobMetadata> out = new ArrayList<BlobMetadata>();
    for (StatisticsFile file : table.statisticsFiles()) {
      out.addAll(file.blobMetadata());
    }
    return out;
  }

  private static String statsPath(Table table) {
    return table.location() + "/metadata/stats-" + UUID.randomUUID() + ".puffin";
  }

  private static Map<String, Object> row(String part, String val) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("part", part);
    row.put("val", val);
    return row;
  }
}
