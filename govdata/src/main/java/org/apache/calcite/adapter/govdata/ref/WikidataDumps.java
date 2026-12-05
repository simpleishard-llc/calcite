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
// storage-provider-guard:ignore-file -- the dump staging directory is a local disk by design (govdata-ops#1611)
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.VariableResolver;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The local staging directory of Wikidata JSON dumps, filled by
 * {@code govdata/scripts/fetch-wikidata-dump.sh}. A dump appears there under its final name only
 * after its checksum matched.
 */
final class WikidataDumps {

  private static final Pattern DUMP_NAME = Pattern.compile("wikidata-(\\d{8})-all\\.json\\.gz");

  private WikidataDumps() {
  }

  /** The staging directory named by the schema's {@code dumpDir} setting. */
  static Path directory(String setting) {
    String resolved = setting == null ? "" : VariableResolver.resolveEnvVars(setting).trim();
    if (resolved.isEmpty() || resolved.contains("${")) {
      throw new IllegalStateException(
          "Wikidata dumpDir is not set (WIKIDATA_DUMP_DIR); value: " + setting);
    }
    return Paths.get(resolved);
  }

  /** Path of the dump of the given date. */
  static Path dump(Path directory, String date) {
    return directory.resolve("wikidata-" + date + "-all.json.gz");
  }

  /** Date (YYYYMMDD) of the newest complete dump in the directory. */
  static String newestDate(Path directory) {
    String newest = null;
    try (DirectoryStream<Path> files = Files.newDirectoryStream(directory)) {
      for (Path file : files) {
        Matcher m = DUMP_NAME.matcher(String.valueOf(file.getFileName()));
        if (m.matches() && (newest == null || m.group(1).compareTo(newest) > 0)) {
          newest = m.group(1);
        }
      }
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read Wikidata dump directory " + directory, e);
    }
    if (newest == null) {
      throw new IllegalStateException("No complete Wikidata dump in " + directory
          + "; run govdata/scripts/fetch-wikidata-dump.sh " + directory);
    }
    return newest;
  }
}
