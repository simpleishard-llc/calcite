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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The monthly Open States public PostgreSQL dump
 * ({@code data.openstates.org/postgres/monthly/<yyyy-MM>-public.pgdump}, CC0): downloaded once per
 * month into the staging directory, and read table by table with {@code pg_restore}, which writes a
 * custom-format dump's rows as COPY text without a database server.
 *
 * <p>All state-legislature tables of one run share the download and the extracted table files.
 *
 * <p>storage-provider-guard:ignore-file - every file here is a local scratch artifact in the staging
 * directory (the downloaded dump and its extracted tables), read by the external pg_restore and by
 * DuckDB; none of it is warehouse or cache storage.
 */
final class OpenStatesDump {

  private static final Logger LOGGER = LoggerFactory.getLogger(OpenStatesDump.class);

  static final String URL_PREFIX = "https://data.openstates.org/postgres/monthly/";
  private static final String FILE_PREFIX = "openstates-";
  private static final String FILE_SUFFIX = ".pgdump";

  /** COPY text file and column names of one extracted table. */
  static final class Table {
    final File file;
    final List<String> columns;

    Table(File file, List<String> columns) {
      this.file = file;
      this.columns = columns;
    }
  }

  /** Extracted tables of this process, keyed by {@code <month>/<table>}. */
  private static final Map<String, Table> EXTRACTED = new HashMap<String, Table>();

  private static File extractDirectory;

  private OpenStatesDump() {
  }

  static String url(String month) {
    return URL_PREFIX + month + "-public.pgdump";
  }

  /** Extracts {@code table} of the dump of {@code month}. */
  static synchronized Table table(String month, String table, String pgRestore)
      throws IOException {
    String key = month + "/" + table;
    Table cached = EXTRACTED.get(key);
    if (cached != null) {
      return cached;
    }
    File dump = download(month);
    if (extractDirectory == null) {
      extractDirectory = StagingDirectory.newTempDirectory("openstates-tables-").toFile();
      extractDirectory.deleteOnExit();
    }
    File out = new File(extractDirectory, month + "-" + table + ".copy");
    out.deleteOnExit();
    File errors = new File(extractDirectory, month + "-" + table + ".err");
    errors.deleteOnExit();
    ProcessBuilder pb =
        new ProcessBuilder(pgRestore, "--data-only", "--table=" + table, "--file=-",
            dump.getAbsolutePath());
    pb.redirectError(errors);
    Process process = pb.start();
    List<String> columns;
    boolean completed = false;
    try {
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
           BufferedWriter writer =
               Files.newBufferedWriter(out.toPath(), StandardCharsets.UTF_8)) {
        columns = copyRows(reader, writer, table);
      }
      int exit = waitFor(process);
      if (exit != 0) {
        throw new IOException("Open States dump: " + pgRestore + " exited " + exit + " reading "
            + table + ": " + new String(Files.readAllBytes(errors.toPath()),
                StandardCharsets.UTF_8));
      }
      completed = true;
    } finally {
      if (!completed) {
        process.destroy();
      }
    }
    LOGGER.info("Open States dump {}: extracted {} ({} bytes)", month, table, out.length());
    Table result = new Table(out, columns);
    EXTRACTED.put(key, result);
    return result;
  }

  private static int waitFor(Process process) throws IOException {
    try {
      return process.waitFor();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Open States dump: interrupted waiting for pg_restore", e);
    }
  }

  /**
   * Copies the rows of the {@code COPY public.<table> (...) FROM stdin;} section of
   * pg_restore's script output to {@code writer} and returns the section's column names. The
   * section must be present and closed by {@code \.}; the rest of the output is drained.
   */
  static List<String> copyRows(BufferedReader reader, BufferedWriter writer, String table)
      throws IOException {
    String start = "COPY public." + table + " (";
    String line;
    List<String> columns = null;
    while ((line = reader.readLine()) != null) {
      if (line.startsWith(start)) {
        String list = line.substring(start.length(), line.lastIndexOf(')'));
        columns = new ArrayList<String>(Arrays.asList(list.replace("\"", "").split(", ")));
        break;
      }
    }
    if (columns == null) {
      throw new IOException("Open States dump: no COPY section for table " + table);
    }
    boolean closed = false;
    while ((line = reader.readLine()) != null) {
      if (line.equals("\\.")) {
        closed = true;
        break;
      }
      writer.write(line);
      writer.write('\n');
    }
    if (!closed) {
      throw new IOException("Open States dump: truncated COPY section for table " + table);
    }
    while (reader.readLine() != null) {
      // drain so pg_restore can exit
    }
    return columns;
  }

  /**
   * The local copy of the dump of {@code month}. A file already staged is reused when its size is
   * the published one; earlier months are removed.
   */
  private static File download(String month) throws IOException {
    File staging = StagingDirectory.get();
    File target = new File(staging, FILE_PREFIX + month + FILE_SUFFIX);
    long published = publishedSize(month);
    if (published < 0) {
      throw new IOException("Open States dump: " + url(month) + " is not published");
    }
    if (target.isFile() && target.length() == published) {
      return target;
    }
    File[] staged = staging.listFiles();
    if (staged == null) {
      throw new IOException("Open States dump: cannot list " + staging);
    }
    for (File f : staged) {
      String name = f.getName();
      if (name.startsWith(FILE_PREFIX) && name.endsWith(FILE_SUFFIX)) {
        Files.delete(f.toPath());
      }
    }
    File partial = StagingDirectory.newTempFile(FILE_PREFIX, ".part");
    partial.deleteOnExit();
    LOGGER.info("Open States dump: downloading {} ({} bytes)", url(month), published);
    try (InputStream in = ResumableHttpStream.open("state legislature tables",
        "Apache-Calcite-GovData/1.0", url(month), 5_000L)) {
      Files.copy(in, partial.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
    if (partial.length() != published) {
      throw new IOException("Open States dump: downloaded " + partial.length() + " bytes of "
          + published + " from " + url(month));
    }
    Files.move(partial.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
    return target;
  }

  /**
   * Content length of the dump of {@code month}, or -1 when it is not published (the bucket answers
   * 403 or 404 for a missing object). Any other answer fails.
   */
  static long publishedSize(String month) throws IOException {
    HttpURLConnection conn =
        (HttpURLConnection) URI.create(url(month)).toURL().openConnection();
    conn.setRequestMethod("HEAD");
    conn.setConnectTimeout(30_000);
    conn.setReadTimeout(60_000);
    try {
      NetworkOutageWait.connect(conn);
      int status = conn.getResponseCode();
      if (status == HttpURLConnection.HTTP_FORBIDDEN
          || status == HttpURLConnection.HTTP_NOT_FOUND) {
        return -1;
      }
      if (status != HttpURLConnection.HTTP_OK) {
        throw new IOException("Open States dump: HTTP " + status + " from " + url(month));
      }
      long length = conn.getContentLengthLong();
      if (length <= 0) {
        throw new IOException("Open States dump: no Content-Length from " + url(month));
      }
      return length;
    } finally {
      conn.disconnect();
    }
  }
}
