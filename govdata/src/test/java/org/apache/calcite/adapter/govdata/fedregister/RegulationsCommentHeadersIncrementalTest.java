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

import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager;
import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager.ColumnDef;

import org.apache.iceberg.DataFiles;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Table;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How {@link RegulationsCommentHeadersProvider} brings a published month up to date. */
@Tag("unit")
class RegulationsCommentHeadersIncrementalTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final YearMonth MONTH = YearMonth.of(2026, 12);
  private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

  /** A Regulations.gov that holds comments of one day and pages, sorts and counts like the API. */
  private static final class Api implements RegulationsGovReader {
    final Map<String, ObjectNode> comments = new LinkedHashMap<>();
    final List<String> requests = new ArrayList<>();

    void put(String object, String modified, String title) {
      ObjectNode item = MAPPER.createObjectNode();
      item.put("id", "EPA-2026-0001-" + object);
      ObjectNode a = item.putObject("attributes");
      a.put("objectId", object);
      a.put("postedDate", "2026-12-01T05:00:00Z");
      a.put("lastModifiedDate", modified);
      a.put("title", title);
      comments.put(object, item);
    }

    @Override public JsonNode get(String url, boolean allowMissing) {
      requests.add(url);
      String query = URLDecoder.decode(url, java.nio.charset.StandardCharsets.UTF_8);
      List<ObjectNode> all = new ArrayList<>();
      if (query.contains("filter[postedDate][ge]=" + DAY)) {
        all.addAll(comments.values());
      }
      Comparator<ObjectNode> order =
          Comparator.comparing(n -> n.path("attributes").path("lastModifiedDate").asText());
      all.sort(query.contains("sort=-") ? order.reversed() : order);
      int page = Integer.parseInt(query.substring(query.lastIndexOf('=') + 1));
      ObjectNode root = MAPPER.createObjectNode();
      ArrayNode data = root.putArray("data");
      int end = Math.min(all.size(), page * 250);
      for (int i = (page - 1) * 250; i < end; i++) {
        data.add(all.get(i));
      }
      root.putObject("meta").put("totalElements", all.size())
          .put("hasNextPage", end < all.size());
      return root;
    }
  }

  private static final class Published implements RegulationsCommentHeadersProvider.PublishedDays {
    final Map<String, Map<String, Object>> rows = new LinkedHashMap<>();
    boolean closed;

    Published(Api api) {
      for (JsonNode item : api.comments.values()) {
        Map<String, Object> row = RegulationsCommentHeadersProvider.rowOf(item);
        rows.put((String) row.get("object_id"), row);
      }
    }

    @Override public Map<String, Map<String, Object>> of(LocalDate day) {
      return day.equals(DAY) ? new LinkedHashMap<>(rows) : new LinkedHashMap<>();
    }

    @Override public void close() {
      closed = true;
    }
  }

  private static Api apiWith(int comments) {
    Api api = new Api();
    for (int i = 0; i < comments; i++) {
      api.put(String.valueOf(i),
          String.format("2026-12-01T%02d:%02d:%02dZ", i / 3600, i / 60 % 60, i % 60), "t" + i);
    }
    return api;
  }

  /** The titles read for the day, by object id, with every object id required to appear once. */
  private static Map<String, String> read(Api api, Published published) {
    api.requests.clear();
    Map<String, String> titles = new TreeMap<>();
    RegulationsCommentHeadersProvider.RowIterator it =
        new RegulationsCommentHeadersProvider.RowIterator("https://x/comments", MONTH, DAY, api,
        published, 0);
    while (it.hasNext()) {
      Map<String, Object> row = it.next();
      assertFalse(titles.containsKey((String) row.get("object_id")), "duplicate row");
      titles.put((String) row.get("object_id"), (String) row.get("title"));
    }
    assertTrue(published.closed);
    return titles;
  }

  @Test void unchangedDayCostsOneRequest() {
    Api api = apiWith(1000);
    assertEquals(1000, read(api, new Published(api)).size());
    assertEquals(1, api.requests.size());
  }

  @Test void addedAndEditedCommentsAreMergedIntoThePublishedDay() {
    Api api = apiWith(1000);
    Published published = new Published(api);
    api.put("new", "2026-12-02T10:00:00Z", "added");
    api.put("5", "2026-12-02T11:00:00Z", "edited");
    Map<String, String> titles = read(api, published);
    assertEquals(1001, titles.size());
    assertEquals("added", titles.get("new"));
    assertEquals("edited", titles.get("5"));
    assertEquals(1, api.requests.size());
  }

  @Test void changesLongerThanAPageAreAllRead() {
    Api api = apiWith(1000);
    Published published = new Published(api);
    for (int i = 0; i < 600; i++) {
      api.put("n" + i, "2026-12-02T10:00:00Z", "added");
    }
    assertEquals(1600, read(api, published).size());
    assertEquals(3, api.requests.size());
  }

  @Test void removedCommentListsTheDayInFull() {
    Api api = apiWith(1000);
    Published published = new Published(api);
    api.comments.remove("7");
    Map<String, String> titles = read(api, published);
    assertEquals(999, titles.size());
    assertFalse(titles.containsKey("7"));
  }

  @Test void removalHiddenByAnAdditionIsStillFound() {
    Api api = apiWith(1000);
    Published published = new Published(api);
    api.comments.remove("7");
    api.put("new", "2026-12-02T10:00:00Z", "added");
    Map<String, String> titles = read(api, published);
    assertEquals(1000, titles.size());
    assertFalse(titles.containsKey("7"));
  }

  @Test void unpublishedDayIsListedInFull() {
    Api api = apiWith(600);
    assertEquals(600, read(api, new Published(new Api())).size());
    assertEquals(3, api.requests.size());
  }

  @Test void twoCommentsWithOneCommentIdAreBothKept() {
    Api api = apiWith(1);
    api.put("other", "2026-12-01T10:00:00Z", "same id");
    api.comments.get("other").put("id", "EPA-2026-0001-0");
    assertEquals(2, read(api, new Published(new Api())).size());
  }

  /** The published month is read from a real Iceberg table, a day being an Eastern day. */
  @Test void readsThePublishedDayFromIceberg(@TempDir Path warehouse) throws Exception {
    PublishedTables tables = new PublishedTables(warehouse.toString(), null);
    try (RegulationsCommentHeadersProvider.PublishedDays none =
        RegulationsCommentHeadersProvider.PublishedMonth.open(tables, MONTH)) {
      assertTrue(none.of(DAY).isEmpty());
    }
    String columns = "comment_id,docket_id,agency_id,object_id,document_type,posted_date,"
        + "last_modified_date,title";
    List<ColumnDef> defs = new ArrayList<>();
    for (String c : columns.split(",")) {
      defs.add(new ColumnDef(c, "VARCHAR"));
    }
    defs.addAll(
        Arrays.asList(new ColumnDef("withdrawn", "BOOLEAN"), new ColumnDef("year", "INTEGER"),
        new ColumnDef("month", "INTEGER")));
    IcebergCatalogManager.clearCache();
    Table table =
        IcebergCatalogManager.createTableFromColumns(
        IcebergCatalogManager.hadoopCatalogConfig(warehouse.toString(), null),
        RegulationsCommentHeadersProvider.TABLE, defs, Collections.<String>emptyList());
    Path dataDir =
        Files.createDirectories(
            warehouse.resolve(RegulationsCommentHeadersProvider.TABLE).resolve("data"));
    Path file = dataDir.resolve("rows.parquet");
    StringBuilder ids = new StringBuilder("{");
    for (org.apache.iceberg.types.Types.NestedField f : table.schema().columns()) {
      ids.append(ids.length() > 1 ? "," : "").append(f.name()).append(":").append(f.fieldId());
    }
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      stmt.execute("COPY (SELECT 'A-1-' || o AS comment_id, d AS docket_id, 'A' AS agency_id, "
          + "o AS object_id, 'Public Submission' AS document_type, p AS posted_date, "
          + "m AS last_modified_date, 't' AS title, false AS withdrawn, 2026::INTEGER AS year, "
          + "mo::INTEGER AS month FROM (VALUES "
          + "('1','A-1','2026-12-01T05:00:00Z','2026-12-01T09:00:00Z',12),"
          + "('2','A-1','2026-12-02T04:59:59Z','2026-12-03T09:00:00Z',12),"
          + "('3','A-1','2026-12-02T05:00:00Z','2026-12-02T09:00:00Z',12),"
          + "('4','A-2','2026-11-30T05:00:00Z','2026-11-30T09:00:00Z',11)) t(o,d,p,m,mo)) TO '"
          + file + "' (FORMAT parquet, FIELD_IDS " + ids + "})");
    }
    table.newAppend()
        .appendFile(DataFiles.builder(PartitionSpec.unpartitioned())
            .withPath(file.toString().replace('\\', '/'))
            .withFileSizeInBytes(Files.size(file)).withRecordCount(4).build())
        .commit();

    try (RegulationsCommentHeadersProvider.PublishedDays days =
        RegulationsCommentHeadersProvider.PublishedMonth.open(tables, MONTH)) {
      assertEquals(new java.util.HashSet<>(Arrays.asList("1", "2")), days.of(DAY).keySet());
      assertEquals(Boolean.FALSE, days.of(DAY).get("1").get("withdrawn"));
      assertEquals(Collections.singleton("3"), days.of(DAY.plusDays(1)).keySet());
    }
    List<Map<String, Object>> newest =
        tables.query(RegulationsCommentHeadersProvider.TABLE,
        "SELECT docket_id, MAX(last_modified_date) AS newest FROM %s GROUP BY docket_id "
            + "ORDER BY docket_id");
    assertEquals("2026-12-03T09:00:00Z", newest.get(0).get("newest"));
    assertEquals(2, newest.size());
  }
}
