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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * No YAML resource may repeat a key in one mapping. The schema loader only warns and keeps the
 * last value, so the earlier one is silently ignored.
 */
@Tag("unit")
class YamlDuplicateKeysTest {

  @Test void noMappingRepeatsAKey() throws IOException, URISyntaxException {
    URL known = YamlDuplicateKeysTest.class.getResource("/disasters/disasters-schema.yaml");
    assertNotNull(known, "disasters schema is not on the classpath");
    Path root = Paths.get(known.toURI()).getParent().getParent();

    List<Path> files;
    try (Stream<Path> walk = Files.walk(root)) {
      files = walk.filter(p -> p.toString().endsWith(".yaml") || p.toString().endsWith(".yml"))
          .sorted()
          .collect(Collectors.toList());
    }
    assertFalse(files.isEmpty(), "no YAML resources found");

    LoaderOptions options = new LoaderOptions();
    options.setAllowDuplicateKeys(false);
    options.setMaxAliasesForCollections(500);
    options.setCodePointLimit(Integer.MAX_VALUE);

    List<String> failures = new ArrayList<>();
    for (Path file : files) {
      try (InputStream in = Files.newInputStream(file)) {
        for (Object document : new Yaml(options).loadAll(in)) {
          // loadAll is lazy: iterating is what parses each document
        }
      } catch (RuntimeException e) {
        failures.add(file + ": " + e.getMessage());
      }
    }
    assertEquals(new ArrayList<String>(), failures);
  }
}
