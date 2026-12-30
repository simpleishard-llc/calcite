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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.fedregister.RegulationsPostedCountsProvider.Action;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which documents {@link RegulationsPostedCountsProvider} asks Regulations.gov about. */
@Tag("unit")
class RegulationsPostedCountsProviderTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final YearMonth MONTH = YearMonth.of(2026, 11);
  private static final String NEWEST = "2026-12-20T12:00:00Z";

  /** Docket A-1 had a comment at {@link #NEWEST}; B-1 an old one; no other docket has any. */
  private static CommentActivity activity() {
    Map<String, Instant> newest = new HashMap<>();
    newest.put("A-1", Instant.parse(NEWEST));
    newest.put("B-1", Instant.parse("2026-11-02T12:00:00Z"));
    return new CommentActivity(newest);
  }

  private static Map<String, Object> published(String id, long count, String countedAt) {
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("regulations_gov_document_id", id);
    row.put("posted_comments_count", count);
    row.put("posted_counted_at", countedAt);
    return row;
  }

  private static final class Api implements RegulationsGovReader {
    final Map<String, ObjectNode> documents = new LinkedHashMap<>();
    final Set<String> unlisted = new HashSet<>();
    final List<String> requests = new ArrayList<>();
    long listTotal = -1;

    void put(String id, String postedDate) {
      ObjectNode item = MAPPER.createObjectNode();
      item.put("id", id);
      item.putObject("attributes").put("objectId", "o" + id).put("documentType", "Notice")
          .put("postedDate", postedDate);
      documents.put(id, item);
    }

    @Override public JsonNode get(String url, boolean allowMissing) {
      requests.add(url);
      ObjectNode root = MAPPER.createObjectNode();
      if (url.contains("/comments?")) {
        root.putObject("meta").put("totalElements", 42);
      } else if (url.contains("/documents?")) {
        ArrayNode data = root.putArray("data");
        for (ObjectNode d : documents.values()) {
          if (!unlisted.contains(d.path("id").asText())) {
            data.add(d);
          }
        }
        root.putObject("meta").put("totalElements", listTotal < 0 ? data.size() : listTotal);
      } else {
        ObjectNode d = documents.get(url.substring(url.lastIndexOf('/') + 1));
        if (d == null) {
          assertTrue(allowMissing);
          return null;
        }
        root.set("data", d);
      }
      return root;
    }

    long count(String part) {
      return requests.stream().filter(r -> r.contains(part)).count();
    }
  }

  private static Map<String, Map<String, Object>> read(Api api, Set<String> ids,
      Map<String, Map<String, Object>> published, CommentActivity activity, int docLimit)
      throws IOException {
    Map<String, LocalDate> documents = new LinkedHashMap<>();
    for (String id : ids) {
      documents.put(id, LocalDate.of(2026, 11, 5));
    }
    Map<String, Map<String, Object>> rows = new LinkedHashMap<>();
    RegulationsPostedCountsProvider.RowIterator it =
        new RegulationsPostedCountsProvider.RowIterator("https://x/v4", MONTH, documents,
        published, activity, api, docLimit);
    while (it.hasNext()) {
      Map<String, Object> row = it.next();
      assertNull(rows.put((String) row.get("regulations_gov_document_id"), row));
    }
    return rows;
  }

  private static Set<String> ids(String... ids) {
    return new java.util.LinkedHashSet<>(java.util.Arrays.asList(ids));
  }

  @Test void keepsACountedDocumentUntilItsDocketChanges() {
    CommentActivity activity = activity();
    assertEquals(Action.KEEP,
        RegulationsPostedCountsProvider.actionFor("B-1-2",
        published("B-1-2", 3, "2026-12-01T00:00:00Z"), activity));
    assertEquals(Action.COUNT,
        RegulationsPostedCountsProvider.actionFor("A-1-2",
        published("A-1-2", 3, "2026-12-20T00:00:00Z"), activity));
    assertEquals(Action.KEEP,
        RegulationsPostedCountsProvider.actionFor("C-1-2",
        published("C-1-2", 0, "2026-12-01T00:00:00Z"), activity));
  }

  @Test void aCommentListedLateStillCountsAsNew() {
    CommentActivity activity = activity();
    Instant newest = Instant.parse(NEWEST);
    assertTrue(activity.changedSince("A-1", newest.plusSeconds(3600)));
    assertFalse(
        activity.changedSince("A-1", newest.plus(CommentActivity.LISTING_DELAY).plusSeconds(1)));
  }

  @Test void withoutHeadersEveryDocumentIsCounted() {
    assertEquals(Action.COUNT,
        RegulationsPostedCountsProvider.actionFor("C-1-2",
        published("C-1-2", 0, NEWEST), null));
  }

  @Test void unchangedMonthAsksNothing() throws IOException {
    Api api = new Api();
    Map<String, Map<String, Object>> held = new HashMap<>();
    held.put("B-1-2", published("B-1-2", 3, "2026-12-01T00:00:00Z"));
    Map<String, Map<String, Object>> rows = read(api, ids("B-1-2"), held, activity(), 0);
    assertSame(held.get("B-1-2"), rows.get("B-1-2"));
    assertEquals(0, api.requests.size());
  }

  @Test void newDocumentInADocketWithoutCommentsIsZeroAsOfTheHeaders() throws IOException {
    Api api = new Api();
    api.put("C-1-2", "2026-11-05T05:00:00Z");
    Map<String, Object> row =
        read(api, ids("C-1-2"), new HashMap<>(), activity(), 0).get("C-1-2");
    assertEquals(0L, row.get("posted_comments_count"));
    assertEquals(NEWEST, row.get("posted_counted_at"));
    assertEquals("C-1", row.get("docket_id"));
    assertEquals(0, api.count("/comments?"));
  }

  @Test void documentPostedBeforeTheHeadersBeginIsCounted() throws IOException {
    Api api = new Api();
    api.put("C-1-2", "2024-12-31T05:00:00Z");
    assertEquals(42L,
        read(api, ids("C-1-2"), new HashMap<>(), activity(), 0).get("C-1-2")
            .get("posted_comments_count"));
    assertTrue(RegulationsPostedCountsProvider.postedSinceHeadersBegin("2025-01-01T05:00:00Z"));
    assertFalse(RegulationsPostedCountsProvider.postedSinceHeadersBegin(null));
  }

  @Test void changedDocumentIsCountedAgain() throws IOException {
    Api api = new Api();
    api.put("A-1-2", "2026-11-05T05:00:00Z");
    Map<String, Map<String, Object>> held = new HashMap<>();
    held.put("A-1-2", published("A-1-2", 3, "2026-12-01T00:00:00Z"));
    assertEquals(42L,
        read(api, ids("A-1-2"), held, activity(), 0).get("A-1-2").get("posted_comments_count"));
  }

  @Test void manyDocumentsAreListedAndTheOnesMissingFromTheListReadAlone() throws IOException {
    Api api = new Api();
    Set<String> ids = new java.util.LinkedHashSet<>();
    for (int i = 0; i < 30; i++) {
      api.put("C-1-" + i, "2026-11-05T05:00:00Z");
      ids.add("C-1-" + i);
    }
    api.unlisted.add("C-1-7");
    assertEquals(30, read(api, ids, new HashMap<>(), activity(), 0).size());
    assertEquals(1, api.count("/documents?"));
    assertEquals(1, api.count("/documents/"));
  }

  @Test void aListLongerThanTheDocumentsIsNotReadThrough() throws IOException {
    Api api = new Api();
    Set<String> ids = new java.util.LinkedHashSet<>();
    for (int i = 0; i < 12; i++) {
      api.put("C-1-" + i, "2026-11-05T05:00:00Z");
      ids.add("C-1-" + i);
    }
    api.listTotal = 250 * 13;
    assertEquals(12, read(api, ids, new HashMap<>(), activity(), 0).size());
    assertEquals(1, api.count("/documents?"));
  }

  @Test void unknownDocumentHasNoRow() throws IOException {
    assertTrue(read(new Api(), ids("C-1-2"), new HashMap<>(), activity(), 0).isEmpty());
  }

  @Test void aSampleCountsEachSampledDocument() throws IOException {
    Api api = new Api();
    for (int i = 0; i < 5; i++) {
      api.put("C-1-" + i, "2026-11-05T05:00:00Z");
    }
    Map<String, Map<String, Object>> rows =
        read(api, api.documents.keySet(), new HashMap<>(), null, 3);
    assertEquals(3, rows.size());
    assertEquals(3, api.count("/comments?"));
  }

  @Test void aMissingHeaderMonthIsAnError() {
    Set<YearMonth> months = new HashSet<>();
    for (YearMonth m = CommentActivity.FIRST_MONTH; m.isBefore(MONTH); m = m.plusMonths(1)) {
      months.add(m);
    }
    CommentActivity.requireMonths(months, MONTH);
    months.remove(YearMonth.of(2025, 6));
    GovDataException e =
        assertThrows(GovDataException.class, () -> CommentActivity.requireMonths(months, MONTH));
    assertTrue(e.getMessage().contains("2025-06"));
  }
}
