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

import org.apache.calcite.adapter.file.partition.IncrementalTracker;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The S3 source watermark lists only the pattern's literal prefix, never the parent directory. */
@Tag("unit")
class IcebergMaterializerS3WatermarkPrefixTest {

  @Test void testPartitionPrefixPatternListsOnlyThatPrefix() throws Exception {
    final List<String> listed = new ArrayList<String>();
    StorageProvider provider = org.mockito.Mockito.mock(StorageProvider.class,
        invocation -> {
          if ("listFiles".equals(invocation.getMethod().getName())) {
            listed.add((String) invocation.getArguments()[0]);
            return Collections.emptyList();
          }
          return null;
        });
    IcebergMaterializer materializer =
        new IcebergMaterializer("/tmp/unused", provider, IncrementalTracker.NOOP);

    Method m = IcebergMaterializer.class.getDeclaredMethod("getS3SourceFileWatermark",
        String.class, String.class, int.class, int.class);
    m.setAccessible(true);
    long watermark =
        (long) m.invoke(materializer, "s3://bucket/sec/listing=*/*.parquet", ".parquet", 0, 0);

    assertEquals(0L, watermark);
    assertEquals(Collections.singletonList("s3://bucket/sec/listing="), listed);
  }
}
