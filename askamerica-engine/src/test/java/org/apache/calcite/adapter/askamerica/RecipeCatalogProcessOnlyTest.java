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
package org.apache.calcite.adapter.askamerica;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A recipe describes a method. It must not cite an earlier run of a question, because those
 * notes carry the question's results and hand the caller the answer.
 */
@Tag("unit")
class RecipeCatalogProcessOnlyTest {

  private static final Pattern RUN_CITATION =
      Pattern.compile("\\bmeasured\\s+(directly|live|here|in this|twice|again|on\\s+\\d|\\d{4}-|q\\d)"
          + "|\\bmeasured case\\b|\\bharness\\b|\\bunaided\\b|\\beveryman\\b|\\bpersonas?\\b"
          + "|\\bconnector(-equipped)? run\\b|\\baskamerica (run|arm)\\b"
          + "|\\b(expert|baseline|first|second) arm\\b|\\bthe expert\\b"
          + "|\\branked (it |ranked )?(first|second|last|above|below|behind)\\b"
          + "|\\bq\\d{1,3}\\b|\\bnews q\\d|\\b(daily|comparative|this|\\d{4}-\\d\\d-\\d\\d)[ -]eval\\b"
          + "|\\bthe answer (graded|confirmed|read only)\\b",
          Pattern.CASE_INSENSITIVE);

  private static JsonNode recipes() throws Exception {
    try (InputStream in = RecipeCatalog.class.getResourceAsStream("/recipes.json")) {
      return new ObjectMapper().readTree(in).path("recipes");
    }
  }

  @Test void noRecipeCitesAnEarlierRun() throws Exception {
    List<String> found = new ArrayList<>();
    JsonNode recipes = recipes();
    assertFalse(recipes.isEmpty());
    for (JsonNode recipe : recipes) {
      for (String field : new String[] {"title", "body"}) {
        String text = recipe.path(field).asText();
        Matcher m = RUN_CITATION.matcher(text);
        while (m.find()) {
          found.add(recipe.path("id").asText() + " " + field + ": ..."
              + text.substring(Math.max(0, m.start() - 40), Math.min(text.length(), m.end() + 60)));
        }
      }
    }
    assertEquals(List.of(), found, "recipes hold process only; move run evidence out of the file");
  }

  @Test void thePatternCatchesAnEvidenceNoteAndPassesMethodText() {
    assertTrue(RUN_CITATION.matcher("Measured 2026-01-02 (q12): the run found 26%.").find());
    assertTrue(RUN_CITATION.matcher("The unaided analyst was ranked first.").find());
    assertFalse(RUN_CITATION.matcher("Report each value with N, ranked by |r|.").find());
    assertFalse(RUN_CITATION.matcher("Compare the measured lag with the estimate.").find());
  }
}
