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
package org.apache.calcite.adapter.govdata;

import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A year range that loads data ends at the calendar year, not at a typed-in one. A source that
 * publishes no further than some year declares that as {@code maxYear}, below the current year.
 */
@Tag("unit")
class TypedInYearTest {

  /** Ranges that end where the source itself ended: file name, then the whole trimmed line. */
  private static final List<String> SOURCE_ENDED =
      Collections.singletonList(
          // USDA FPA fire occurrence edition, 1992-2024
          "disasters-schema.yaml: end: 2024");

  /**
   * A year from 2024 on. An earlier end is a closed historical range, such as the years one
   * layout of a source file covers.
   */
  private static final String RECENT = "20(?:2[4-9]|[3-9]\\d)";

  /** {@code end:} of a schema dimension, as a literal or as the fallback of a variable. */
  private static final Pattern YAML_END =
      Pattern.compile("^\\s*(end|endYear)\\s*:\\s*\"?(\\$\\{[A-Z_0-9]+:)?" + RECENT + "\\b.*");

  private static final Pattern YAML_MAX_YEAR =
      Pattern.compile("^\\s*maxYear\\s*:\\s*\"?(20\\d\\d)\\b.*");

  private static final Pattern CODE_END =
      Pattern.compile("END_YEAR=\"?" + RECENT + "\\b"
          + "|\"endYear\"\\s*[:,]\\s*" + RECENT + "\\b"
          + "|\\bseq\\s+" + RECENT + "\\s+-1\\b"
          + "|\\brange\\(\\s*\\d{4}\\s*,\\s*" + RECENT + "\\s*\\)"
          + "|\\by(ear)?\\s*<=\\s*" + RECENT + "\\s*;");

  @Test void schemaRangesDoNotEndAtATypedInYear() throws IOException {
    List<String> found = new ArrayList<String>();
    for (File file : files(new File("../src/main/resources"), ".yaml")) {
      int coverageIndent = -1;
      int number = 0;
      for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
        number++;
        String trimmed = line.trim();
        int indent = line.length() - line.replaceFirst("^\\s+", "").length();
        // observedCoverage records what has been loaded; it limits nothing.
        if (coverageIndent >= 0) {
          if (trimmed.isEmpty() || indent > coverageIndent) {
            continue;
          }
          coverageIndent = -1;
        }
        if (trimmed.startsWith("observedCoverage:")) {
          coverageIndent = indent;
          continue;
        }
        Matcher maxYear = YAML_MAX_YEAR.matcher(line);
        boolean typedIn = YAML_END.matcher(line).matches()
            && !SOURCE_ENDED.contains(file.getName() + ": " + trimmed);
        if (typedIn
            || maxYear.matches()
            && Integer.parseInt(maxYear.group(1)) >= PipelineClock.currentYear()) {
          found.add(file.getPath() + ":" + number + ": " + trimmed);
        }
      }
    }
    assertEquals(Collections.<String>emptyList(), found);
  }

  @Test void scriptsAndJavaDoNotEndARangeAtATypedInYear() throws IOException {
    List<File> sources = new ArrayList<File>();
    sources.addAll(files(new File("../scripts"), ".sh", ".py"));
    sources.addAll(files(new File("../src/main/java"), ".java"));
    sources.addAll(files(new File("../src/main/resources/config"), ".json"));
    List<String> found = new ArrayList<String>();
    for (File file : sources) {
      int number = 0;
      for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
        number++;
        String trimmed = line.trim();
        if (trimmed.startsWith("#") || trimmed.startsWith("*") || trimmed.startsWith("//")
            || file.getName().startsWith("test-")) {
          continue;
        }
        if (CODE_END.matcher(line).find()) {
          found.add(file.getPath() + ":" + number + ": " + trimmed);
        }
      }
    }
    assertEquals(Collections.<String>emptyList(), found);
  }

  private static List<File> files(File root, String... suffixes) {
    List<File> found = new ArrayList<File>();
    File[] children = root.listFiles();
    assertTrue(children != null, "not a directory: " + root.getAbsolutePath());
    Arrays.sort(children);
    for (File child : children) {
      if (child.isDirectory()) {
        found.addAll(files(child, suffixes));
        continue;
      }
      for (String suffix : suffixes) {
        if (child.getName().endsWith(suffix)) {
          found.add(child);
        }
      }
    }
    return found;
  }
}
