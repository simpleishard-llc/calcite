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
package org.apache.calcite.adapter.govdata.energy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EIA hosts refuse the loader's default User-Agent, so every EIA source must declare one. */
@Tag("unit")
class EiaUserAgentTest {

  @Test void everyEiaSourceDeclaresTheRuntimeUserAgent() throws IOException {
    Map<?, ?> schema;
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(1000);
    try (InputStream in = getClass().getResourceAsStream("/energy/energy-schema.yaml")) {
      schema = new Yaml(options).load(in);
    }
    int checked = 0;
    List<String> missing = new ArrayList<String>();
    for (Object entry : (List<?>) schema.get("partitionedTables")) {
      Map<?, ?> table = (Map<?, ?>) entry;
      Map<?, ?> source = (Map<?, ?>) table.get("source");
      if (source == null || source.get("url") == null) {
        continue;
      }
      String url = (String) source.get("url");
      String host = URI.create(url.substring(0, url.indexOf('/', "https://".length()))).getHost();
      if (!host.endsWith(".eia.gov")) {
        continue;
      }
      checked++;
      Map<?, ?> headers = (Map<?, ?>) source.get("headers");
      if (headers == null
          || !"Java/${java.specification.version}".equals(headers.get("User-Agent"))) {
        missing.add((String) table.get("name"));
      }
    }
    assertTrue(checked > 0, "no EIA sources found in the energy schema");
    assertEquals(new ArrayList<String>(), missing);
  }
}
