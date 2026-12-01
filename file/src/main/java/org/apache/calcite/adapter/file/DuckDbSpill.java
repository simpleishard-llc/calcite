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

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.UUID;

/**
 * Spill directories for DuckDB instances. DuckDB names its temporary files by block size and
 * sequence number only, so two instances given one {@code temp_directory}, in one process or in
 * two, overwrite each other's blocks: the queries fail with corrupt temporary file errors or the
 * process dies in native code. Every instance therefore gets a directory of its own.
 *
 * <p>A directory returned here does not exist yet. DuckDB creates it when it first spills and
 * removes it when the instance closes.
 */
public final class DuckDbSpill {

  /** Name prefix of every spill directory. */
  public static final String PREFIX = "duckdb-spill-";

  private DuckDbSpill() {
  }

  /** A spill directory for one instance, under the process's staging directory. */
  public static String newDirectory() {
    return newDirectory(StagingDirectory.get());
  }

  /** A spill directory for one instance, under {@code parent}, which is created if missing. */
  public static String newDirectory(File parent) {
    try {
      Files.createDirectories(parent.toPath());
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot create the spill parent directory " + parent, e);
    }
    return new File(parent, PREFIX + UUID.randomUUID()).getAbsolutePath();
  }

  /** Opens an in-memory DuckDB instance that spills to its own directory in the staging area. */
  public static Connection openInMemory() throws SQLException {
    return openInMemory(new Properties());
  }

  /** As {@link #openInMemory()}, with JDBC connection properties. */
  public static Connection openInMemory(Properties properties) throws SQLException {
    String directory = newDirectory();
    Connection conn = DriverManager.getConnection("jdbc:duckdb:", properties);
    boolean configured = false;
    try (Statement stmt = conn.createStatement()) {
      stmt.execute("SET temp_directory='" + directory.replace("'", "''") + "'");
      configured = true;
    } finally {
      if (!configured) {
        conn.close();
      }
    }
    return conn;
  }
}
