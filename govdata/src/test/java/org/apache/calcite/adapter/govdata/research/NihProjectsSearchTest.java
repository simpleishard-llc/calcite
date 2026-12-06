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
package org.apache.calcite.adapter.govdata.research;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests complete reads of a projects result whose unsorted order differs on every request. */
@Tag("unit")
class NihProjectsSearchTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final List<Long> ids = new ArrayList<Long>();
  private final List<String> labels = new ArrayList<String>();
  private final Random random = new Random(7);

  private void serve(int count) {
    for (long i = 1; i <= count; i++) {
      ids.add(i);
    }
  }

  /** One page of the stub; {@code total} is what the page reports as {@code meta.total}. */
  private JsonNode page(String body, int total) throws IOException {
    JsonNode request = MAPPER.readTree(body);
    List<Long> match = new ArrayList<Long>(ids);
    Collections.shuffle(match, random);
    if ("appl_id".equals(request.path("sort_field").asText())) {
      Collections.sort(match);
      if ("desc".equals(request.path("sort_order").asText())) {
        Collections.reverse(match);
      }
    }
    int offset = request.path("offset").asInt();
    assertTrue(offset < NihProjectsSearch.MAX_REACHABLE_ROWS, "offset past the window: " + offset);
    int end = Math.min(match.size(), offset + request.path("limit").asInt());
    StringBuilder results = new StringBuilder();
    for (int i = offset; i < end; i++) {
      results.append(results.length() > 0 ? "," : "")
          .append("{\"appl_id\":").append(match.get(i)).append('}');
    }
    return MAPPER.readTree("{\"meta\":{\"total\":" + total + "},\"results\":[" + results + "]}");
  }

  private List<Long> fetch(NihProjectsSearch.PageReader reader) throws IOException {
    List<Long> found = new ArrayList<Long>();
    for (JsonNode r : NihProjectsSearch.fetchAll("2022", "NHLBI", reader, "", 2)) {
      found.add(r.get("appl_id").asLong());
    }
    return found;
  }

  @Test void readsEveryProjectAcrossPages() throws IOException {
    serve(1700);
    assertEquals(ids, fetch((body, label) -> page(body, ids.size())));
  }

  @Test void emptySliceHasNoProjects() throws IOException {
    assertTrue(fetch((body, label) -> page(body, 0)).isEmpty());
  }

  @Test void walksAgainUnderNewLabelsWhenTotalChangesBetweenPages() throws IOException {
    serve(900);
    List<Long> found = fetch((body, label) -> {
      labels.add(label);
      return page(body, "offset-500".equals(label) ? ids.size() + 1 : ids.size());
    });
    assertEquals(ids, found);
    assertEquals("[offset-0, offset-500, walk1-offset-0, walk1-offset-500]", labels.toString());
  }

  @Test void failsWhenTheWalkStaysShortOfTotal() {
    serve(900);
    IOException e = assertThrows(IOException.class,
        () -> fetch((body, label) -> page(body, ids.size() + 1)));
    assertTrue(e.getMessage().contains("900 distinct appl_ids, meta.total 901"), e.getMessage());
  }

  @Test void failsWhenAProjectRepeatsInPlaceOfAnother() {
    serve(900);
    ids.set(899, 1L);
    IOException e = assertThrows(IOException.class,
        () -> fetch((body, label) -> page(body, ids.size())));
    assertTrue(e.getMessage().contains("899 distinct appl_ids, meta.total 900"), e.getMessage());
  }

  @Test void readsASliceOverTheOffsetWindowFromBothEnds() throws IOException {
    serve(NihProjectsSearch.MAX_REACHABLE_ROWS + 772);
    List<Long> found = fetch((body, label) -> {
      labels.add(label);
      return page(body, ids.size());
    });
    assertEquals(ids, found);
    assertEquals("[desc-offset-0, desc-offset-500]",
        labels.subList(labels.size() - 2, labels.size()).toString());
  }

  @Test void walksAgainWhenTotalChangesBetweenTheTwoEnds() throws IOException {
    serve(NihProjectsSearch.MAX_REACHABLE_ROWS + 1);
    List<Long> found = fetch((body, label) -> {
      labels.add(label);
      return page(body, "desc-offset-0".equals(label) ? ids.size() + 1 : ids.size());
    });
    assertEquals(ids, found);
    assertTrue(labels.contains("walk1-desc-offset-0"), labels.toString());
  }

  @Test void failsWhenTheSliceExceedsBothWindows() {
    serve(600);
    IOException e = assertThrows(IOException.class,
        () -> fetch((body, label) -> page(body, NihProjectsSearch.MAX_SLICE_ROWS + 1)));
    assertTrue(e.getMessage().contains("reachable from both ends"), e.getMessage());
  }
}
