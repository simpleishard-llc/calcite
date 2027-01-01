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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.govdata.geo.CensusResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Response transformer for the detailed Asian group tables (ACS B02015 and B02018), which are
 * requested whole with {@code group(B02015)} / {@code group(B02018)}.
 *
 * <p>The Census Bureau inserted Afghan as a Central Asian group at line 29 in the 2024 vintage,
 * shifting every later line up by one (B02015 has 34 lines to 2023 and 35 from 2024; B02018 33 and
 * 34). This transformer rewrites a 2024-layout row to the 2022/2023 line numbering and moves the
 * new line to a separate {@code afghan} field, so that one column expression per group is correct
 * in every vintage. {@code afghan} is null for vintages that do not publish it.
 */
public class AcsAsianGroupsTransformer extends CensusResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  /** First line that moved: Afghan is inserted here from the 2024 vintage. */
  static final int AFGHAN_LINE = 29;
  /** Last line of each table in the 2022/2023 layout. */
  private static final int LAST_LINE_OLD = 34;
  private static final int LAST_LINE_OLD_B02018 = 33;
  /** Suffixes of the columns the group() request returns for each line. */
  private static final String[] SUFFIXES = {"E", "EA", "M", "MA"};

  @Override public String transform(String response, RequestContext context) {
    return remap(super.transform(response, context), context.getUrl());
  }

  /**
   * Rewrites each row of a JSON array of objects to the 2022/2023 line numbering.
   *
   * @param json rows already converted to objects
   * @param source request URL, for error messages
   */
  static String remap(String json, String source) {
    try {
      JsonNode root = MAPPER.readTree(json);
      if (!root.isArray()) {
        throw new IllegalStateException("acs asian groups: expected an array from " + source
            + " but got " + ResponseText.printable(json.substring(0, Math.min(200, json.length()))));
      }
      for (JsonNode row : root) {
        remapRow((ObjectNode) row, "B02015", LAST_LINE_OLD);
        remapRow((ObjectNode) row, "B02018", LAST_LINE_OLD_B02018);
      }
      return MAPPER.writeValueAsString((ArrayNode) root);
    } catch (java.io.IOException e) {
      throw new IllegalStateException("acs asian groups: unparsable response from " + source, e);
    }
  }

  private static String key(String table, int line, String suffix) {
    return String.format("%s_%03d%s", table, line, suffix);
  }

  private static void remapRow(ObjectNode row, String table, int lastLineOld) {
    // A table the request did not ask for is not in the row: leave it alone.
    if (!row.has(key(table, 1, "E"))) {
      return;
    }
    boolean newLayout = row.has(key(table, lastLineOld + 1, "E"));
    String afghan = "afghan_" + table;
    if (!newLayout) {
      row.putNull(afghan);
      return;
    }
    row.set(afghan, row.get(key(table, AFGHAN_LINE, "E")));
    for (String s : SUFFIXES) {
      for (int line = AFGHAN_LINE; line < lastLineOld + 1; line++) {
        row.set(key(table, line, s), row.get(key(table, line + 1, s)));
      }
      row.remove(key(table, lastLineOld + 1, s));
    }
  }
}
