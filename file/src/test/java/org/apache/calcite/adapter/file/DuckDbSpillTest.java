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
package org.apache.calcite.adapter.file;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link DuckDbSpill}. */
@Tag("unit")
class DuckDbSpillTest {

  @Test void everyInstanceGetsItsOwnDirectory() throws SQLException {
    try (Connection first = DuckDbSpill.openInMemory();
         Connection second = DuckDbSpill.openInMemory()) {
      File one = new File(spillDirectory(first));
      File two = new File(spillDirectory(second));
      assertNotEquals(one, two);
      assertEquals(StagingDirectory.get().getAbsoluteFile(), one.getParentFile());
      assertTrue(one.getName().startsWith(DuckDbSpill.PREFIX));
    }
  }

  @Test void spillDirectoryIsCreatedOnSpillAndRemovedOnClose() throws SQLException {
    File directory;
    try (Connection conn = DuckDbSpill.openInMemory();
         Statement stmt = conn.createStatement()) {
      directory = new File(spillDirectory(conn));
      stmt.execute("SET threads=1");
      stmt.execute("SET memory_limit='100MB'");
      stmt.execute("CREATE TABLE t AS SELECT md5(i::VARCHAR) AS s FROM range(3000000) r(i)");
      stmt.execute("CREATE TABLE sorted AS SELECT s FROM t ORDER BY s");
      assertTrue(directory.isDirectory(), "expected a spill under a 100MB memory limit");
    }
    assertFalse(directory.exists());
  }

  @Test void etlSourcesOpenInMemoryInstancesOnlyThroughThisClass() throws IOException {
    final Pattern bare = Pattern.compile("getConnection\\(\\s*\"jdbc:duckdb:\"\\s*[,)]");
    final List<String> offenders = new ArrayList<String>();
    for (String root : new String[] {"../src/main/java", "../../govdata/src/main/java"}) {
      assertTrue(Files.isDirectory(Paths.get(root)), root);
      try (Stream<Path> sources = Files.walk(Paths.get(root))) {
        for (Path source : sources.filter(p -> p.toString().endsWith(".java"))
            .collect(Collectors.<Path>toList())) {
          String text = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
          if (!source.endsWith("DuckDbSpill.java") && bare.matcher(text).find()) {
            offenders.add(source.toString());
          }
        }
      }
    }
    assertEquals(Collections.<String>emptyList(), offenders,
        "open in-memory DuckDB instances with DuckDbSpill.openInMemory()");
  }

  private static String spillDirectory(Connection conn) throws SQLException {
    try (Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery("SELECT current_setting('temp_directory')")) {
      rs.next();
      return rs.getString(1);
    }
  }
}
