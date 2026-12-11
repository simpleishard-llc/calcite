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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link OrphanCheckRotation}. */
@Tag("unit")
class OrphanCheckRotationTest {

  private static final List<String> TABLES = Arrays.asList("a/one", "a/two", "b/one", "b/two");

  @TempDir Path dir;

  @Test void firstRunKeepsDeclaredOrder() throws IOException {
    OrphanCheckRotation rotation = OrphanCheckRotation.load(dir.resolve("state.tsv"));
    assertEquals(TABLES, rotation.order(TABLES, Function.identity()));
  }

  @Test void boundedRunsCoverEveryTable() throws IOException {
    Path state = dir.resolve("state.tsv");
    Set<String> seen = new HashSet<>();
    long clock = 0;
    for (int run = 0; run < 2; run++) {
      OrphanCheckRotation rotation = OrphanCheckRotation.load(state);
      List<String> ordered = rotation.order(TABLES, Function.identity());
      for (String table : ordered.subList(0, 2)) {
        rotation.record(table, ++clock);
        seen.add(table);
      }
    }
    assertEquals(new HashSet<>(TABLES), seen);
    assertEquals(TABLES, OrphanCheckRotation.load(state).order(TABLES, Function.identity()));
  }

  @Test void tablesLeftOutOfARunKeepTheirEntriesAndNewTablesLead() throws IOException {
    Path state = dir.resolve("state.tsv");
    OrphanCheckRotation rotation = OrphanCheckRotation.load(state);
    rotation.record("a/one", 5);
    rotation.record("a/two", 1);
    OrphanCheckRotation.load(state).record("b/one", 3);
    List<String> expected = new ArrayList<>(Arrays.asList("b/two", "a/two", "b/one", "a/one"));
    assertEquals(expected, OrphanCheckRotation.load(state).order(TABLES, Function.identity()));
  }

  @Test void malformedStateIsRefused() throws IOException {
    Path state = dir.resolve("state.tsv");
    Files.write(state, Arrays.asList("a/one"), StandardCharsets.UTF_8);
    assertThrows(IllegalStateException.class, () -> OrphanCheckRotation.load(state));
  }
}
