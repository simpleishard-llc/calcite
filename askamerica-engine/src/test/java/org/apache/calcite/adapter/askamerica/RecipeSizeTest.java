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

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A recipe a model must read in full loses its late steps when it grows too long, so each
 * body has a ceiling; a longer procedure is split into companion recipes by claim type.
 */
@Tag("unit")
class RecipeSizeTest {
  private static final int MAX_BODY_CHARS = 20_000;
  private static final String CORE = "fact-check-a-news-article";
  private static final String COMPANION_PREFIX = "fact-check-";

  private static JsonNode recipes() throws Exception {
    try (InputStream is = RecipeSizeTest.class.getResourceAsStream("/recipes.json")) {
      return new ObjectMapper().readTree(is).path("recipes");
    }
  }

  @Test void noRecipeBodyExceedsTheCeiling() throws Exception {
    for (JsonNode r : recipes()) {
      int len = r.path("body").asText().length();
      assertTrue(len <= MAX_BODY_CHARS,
          r.path("id").asText() + " body is " + len + " characters; the ceiling is "
          + MAX_BODY_CHARS + ". Split it into companion recipes by claim type.");
    }
  }

  @Test void theFactCheckRecipeNamesEveryCompanion() throws Exception {
    String core = RecipeCatalog.body(CORE);
    int companions = 0;
    for (JsonNode r : recipes()) {
      String id = r.path("id").asText();
      if (id.startsWith(COMPANION_PREFIX) && !id.equals(CORE)) {
        companions++;
        assertTrue(core.contains(id), CORE + " does not name its companion " + id);
      }
    }
    assertTrue(companions > 0);
  }
}
