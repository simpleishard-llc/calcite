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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * When each table was last checked by {@link IcebergOrphanCleanup}, kept in a file of
 * {@code schema/table<TAB>epochMillis} lines, so a run bounded by a wall-clock cap starts with the
 * tables checked longest ago and successive runs cover every table.
 *
 * <p>The file is replaced atomically on every record, so a run killed at any point leaves a complete
 * file. Entries for tables outside the current run are kept.
 */
final class OrphanCheckRotation {

  private final Path file;
  private final Map<String, Long> checkedAt = new TreeMap<>();

  private OrphanCheckRotation(Path file) {
    this.file = file;
  }

  /** Reads the state file; a file that does not exist yet means no table has been checked. */
  static OrphanCheckRotation load(Path file) throws IOException {
    OrphanCheckRotation rotation = new OrphanCheckRotation(file);
    if (!Files.exists(file)) {
      return rotation;
    }
    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
      int tab = line.indexOf('\t');
      if (tab <= 0) {
        throw new IllegalStateException("malformed line in " + file + ": " + line);
      }
      rotation.checkedAt.put(line.substring(0, tab), Long.parseLong(line.substring(tab + 1)));
    }
    return rotation;
  }

  /** Never-checked items first, then oldest check first; ties keep the given order. */
  <T> List<T> order(List<T> items, Function<T, String> key) {
    List<T> ordered = new ArrayList<>(items);
    ordered.sort(
        Comparator.comparingLong(item -> checkedAt.getOrDefault(key.apply(item), Long.MIN_VALUE)));
    return ordered;
  }

  /** Records that the table was checked at {@code millis} and persists the state. */
  void record(String key, long millis) throws IOException {
    checkedAt.put(key, millis);
    List<String> lines = new ArrayList<>(checkedAt.size());
    for (Map.Entry<String, Long> entry : checkedAt.entrySet()) {
      lines.add(entry.getKey() + '\t' + entry.getValue());
    }
    Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
    Files.write(temporary, lines, StandardCharsets.UTF_8);
    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
        StandardCopyOption.REPLACE_EXISTING);
  }
}
