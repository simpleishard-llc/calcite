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
package org.apache.calcite.adapter.govdata.sec;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which tables the end-of-run staged-file materialization leaves to their own pipeline. */
@Tag("unit")
class SecHttpSourcedTableTest {

  private static Map<String, Object> table(String sourceType) {
    Map<String, Object> table = new HashMap<String, Object>();
    if (sourceType != null) {
      Map<String, Object> source = new HashMap<String, Object>();
      source.put("type", sourceType);
      table.put("source", source);
    }
    return table;
  }

  @Test void httpSourceIsSkipped() {
    assertTrue(SecSchemaFactory.isHttpSourced(table("http")));
  }

  @Test void documentSourceAndNoSourceAreMaterialized() {
    assertFalse(SecSchemaFactory.isHttpSourced(table("document")));
    assertFalse(SecSchemaFactory.isHttpSourced(table(null)));
  }

  /**
   * The materialization loop lists a table's staged source files, so the tables it lets through
   * decide which storage listings happen. In the real SEC schema the HTTP-sourced tables must all
   * be excluded and every filing table must still pass.
   */
  @Test void realSchemaListsOnlyStagedTables() {
    List<String> listed = new ArrayList<String>();
    List<String> skipped = new ArrayList<String>();
    for (Map<String, Object> table : new SecSchemaFactory().loadPartitionedTablesFromYaml()) {
      String name = (String) table.get("name");
      (SecSchemaFactory.isHttpSourced(table) ? skipped : listed).add(name);
    }
    assertTrue(skipped.contains("enforcement_actions"), "skipped: " + skipped);
    assertTrue(skipped.contains("enforcement_annual_results"), "skipped: " + skipped);
    assertFalse(listed.contains("enforcement_actions"));
    assertFalse(listed.contains("enforcement_annual_results"));
    assertTrue(listed.contains("stock_prices"), "listed: " + listed);
    assertTrue(listed.contains("filing_metadata"), "listed: " + listed);
  }
}
