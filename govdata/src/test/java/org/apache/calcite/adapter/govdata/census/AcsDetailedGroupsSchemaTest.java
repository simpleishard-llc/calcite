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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Structural checks on the detailed Asian group tables (ACS B02015 and B02018) and the
 * congressional-district race table in census-schema.yaml. The Census API accepts at most 50
 * variables per request (B02015 and B02018 together need 67, hence two tables), every column
 * expression reads a field the request asks for, and every column is documented.
 */
@Tag("unit")
class AcsDetailedGroupsSchemaTest {

  private static final String[] TABLES = {
      "acs_asian_alone_groups", "acs_asian_any_groups", "acs_asian_alone_groups_cd",
      "acs_asian_any_groups_cd", "acs_race_ethnicity_cd"};

  private static JsonNode table(String name) throws Exception {
    try (InputStream in =
        AcsDetailedGroupsSchemaTest.class.getResourceAsStream("/census/census-schema.yaml")) {
      assertNotNull(in, "census-schema.yaml on the classpath");
      JsonNode root = new ObjectMapper(new YAMLFactory()).readTree(in);
      for (JsonNode t : root.get("partitionedTables")) {
        if (name.equals(t.get("name").asText())) {
          return t;
        }
      }
    }
    throw new AssertionError(name + " not declared");
  }

  private static Set<String> requestedFields(JsonNode t) {
    String url = t.get("source").get("url").asText();
    Matcher m = Pattern.compile("[?&]get=([^&]+)").matcher(url);
    assertTrue(m.find(), "get= parameter in " + url);
    return new HashSet<String>(Arrays.asList(m.group(1).split(",")));
  }

  /** A group(B02015) request returns every B02015_nnn cell, plus afghan_B02015 from the transformer. */
  private static boolean readsFromRequestedGroup(Set<String> requested, String field) {
    for (String r : requested) {
      if (r.startsWith("group(") && (field.startsWith(r.substring(6, 12) + "_")
          || field.equals("afghan_" + r.substring(6, 12)))) {
        return true;
      }
    }
    return false;
  }

  @Test void requestsStayUnderTheApiVariableLimit() throws Exception {
    for (String name : TABLES) {
      JsonNode t = table(name);
      int n = requestedFields(t).size();
      assertTrue(n <= 50, name + " requests " + n + " variables");
      String url = t.get("source").get("url").asText();
      assertTrue(url.contains("{env:CENSUS_API_KEY}"), name + ": " + url);
      if (name.endsWith("_cd")) {
        assertTrue(url.contains("for=congressional%20district:*&in=state:*"), name + ": " + url);
      } else {
        assertTrue(url.contains("for={geography}:*"), name + ": " + url);
      }
    }
  }

  @Test void everyExpressionReadsOnlyRequestedFieldsAndEveryFieldIsUsed() throws Exception {
    Pattern ref = Pattern.compile("src\\.\"([^\"]+)\"");
    for (String name : TABLES) {
      JsonNode t = table(name);
      Set<String> requested = requestedFields(t);
      Set<String> allowed = new HashSet<String>(requested);
      allowed.add("state");
      allowed.add("county");
      allowed.add("congressional district");
      Set<String> used = new HashSet<String>();
      used.add("NAME");  // read by the shared *name_column anchor, which the tree reader leaves unresolved
      for (JsonNode c : t.get("columns")) {
        JsonNode e = c.get("expression");
        if (e == null) {
          continue;
        }
        Matcher m = ref.matcher(e.asText());
        while (m.find()) {
          assertTrue(allowed.contains(m.group(1)) || readsFromRequestedGroup(requested, m.group(1)),
              name + "." + c.get("name").asText() + " reads " + m.group(1)
                  + " which the request does not fetch");
          used.add(m.group(1));
        }
      }
      for (String f : requested) {
        if (!f.startsWith("group(")) {
          assertTrue(used.contains(f), name + ": requested field " + f + " is used by no column");
        }
      }
    }
  }

  @Test void everyColumnIsDocumentedAndNamesAreUnique() throws Exception {
    for (String name : TABLES) {
      JsonNode t = table(name);
      Set<String> names = new HashSet<String>();
      for (JsonNode c : t.get("columns")) {
        if (c.get("name") == null) {
          continue;  // shared column anchors (*name_column ...) are not resolved by the tree reader
        }
        String col = c.get("name").asText();
        assertTrue(names.add(col), name + ": duplicate column " + col);
        if (c.get("expression") != null) {
          assertFalse(c.path("comment").asText().isEmpty(), name + "." + col + " has no comment");
        }
      }
      assertEquals(name, t.get("materialize").get("iceberg").get("tableName").asText());
      assertTrue(t.get("dimensions").get("year").get("minYear").asInt() >= 2023,
          name + ": the regional B02015/B02018 layout starts with vintage 2022");
    }
  }

  @Test void asianAloneGroupsAreTheB02015Cells() throws Exception {
    JsonNode t = table("acs_asian_alone_groups");
    for (JsonNode c : t.get("columns")) {
      if (c.get("name") != null && "filipino".equals(c.get("name").asText())) {
        assertEquals("TRY_CAST(src.\"B02015_012E\" AS BIGINT)", c.get("expression").asText());
        return;
      }
    }
    throw new AssertionError("filipino column missing");
  }
}
