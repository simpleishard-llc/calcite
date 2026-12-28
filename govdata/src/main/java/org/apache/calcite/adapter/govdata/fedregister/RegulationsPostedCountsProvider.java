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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * The number of comments posted on Regulations.gov for each document that Federal Register
 * documents of one publication month point to, as a cross-check for
 * {@code fr_comment_counts.comments_count}.
 *
 * <p>The Federal Register API lists the month's documents with a Regulations.gov document id (one
 * request per 1,000). The call returns the whole month, because the month's partition is replaced,
 * but asks Regulations.gov only about documents whose count can have changed, which
 * {@code regulations_comment_headers} tells ({@link CommentActivity}):
 *
 * <ul>
 *   <li>A document already published keeps its row, with the time it was counted, unless its
 *       docket has had a comment posted or modified since.</li>
 *   <li>A document posted since the headers begin, in a docket without a single comment, has a
 *       count of zero as of the headers.</li>
 *   <li>Any other document is counted: {@code /comments} filtered by {@code commentOnId} (page
 *       size 5) for {@code meta.totalElements}.</li>
 * </ul>
 *
 * <p>The document's {@code objectId} and dates come from the {@code /documents} list, 250 a
 * request, when that takes fewer requests than one {@code /documents/{id}} each. A document
 * Regulations.gov does not know (HTTP 404) yields no row; any other failure fails the month.
 *
 * <p>{@code regulations_comment_headers} must precede this table in the schema, so that a run
 * reads the headers it has just published. A DQ run samples both tables, so it counts every
 * document it samples.
 */
public class RegulationsPostedCountsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(RegulationsPostedCountsProvider.class);
  static final String TABLE = "regulations_document_posted_counts";
  private static final String FR_URL = "https://www.federalregister.gov/api/v1/documents.json"
      + "?fields[]=regulations_dot_gov_info&fields[]=publication_date&per_page=1000"
      + "&conditions[publication_date][gte]=";
  /** Documents between progress lines; at the throttle's pace this is a few minutes. */
  private static final int PROGRESS_EVERY = 25;
  /** Documents to read from which asking how long the document list is can pay for itself. */
  static final int LIST_FROM = 10;

  /** What a document's row is made from. */
  enum Action { KEEP, ZERO_IF_NEW, COUNT }

  /** Read once per run: the headers do not change while this table is built. */
  private CommentActivity activity;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    HttpSourceConfig source = config.getSource();
    YearMonth month =
        YearMonth.of(Integer.parseInt(required(variables, "year")),
        Integer.parseInt(required(variables, "month")));
    int docLimit = 0;
    String limit = source.getParameters() == null ? null
        : source.getParameters().get("dq_document_limit");
    if (limit != null && "true".equalsIgnoreCase(System.getProperty("GOVDATA_DQ",
        System.getenv("GOVDATA_DQ")))) {
      docLimit = Integer.parseInt(limit.trim());
    }
    RegulationsGovClient client =
        new RegulationsGovClient(config, variables, "RegulationsPostedCountsProvider");
    Map<String, LocalDate> documents = federalRegisterDocuments(month, source.getRateLimit());
    if (documents.isEmpty()) {
      return Collections.<Map<String, Object>>emptyList().iterator();
    }
    Map<String, Map<String, Object>> published = new HashMap<String, Map<String, Object>>();
    CommentActivity known = null;
    if (docLimit == 0) {
      PublishedTables tables = PublishedTables.of(config);
      known = activity(tables);
      for (Map<String, Object> row
          : tables.query(TABLE, "SELECT regulations_gov_document_id, docket_id, document_type, "
              + "comment_start_date, comment_end_date, posted_comments_count, posted_counted_at "
              + "FROM %s WHERE year = " + month.getYear() + " AND month = "
              + month.getMonthValue())) {
        published.put((String) row.get("regulations_gov_document_id"), row);
      }
    }
    return new RowIterator(VariableResolver.substitute(source.getUrl(), variables), month,
        documents, published, known, client, docLimit);
  }

  private synchronized CommentActivity activity(PublishedTables tables) throws IOException {
    if (activity == null) {
      activity =
          CommentActivity.read(tables, YearMonth.now(RegulationsCommentHeadersProvider.EASTERN));
    }
    return activity;
  }

  private static String required(Map<String, String> variables, String name) {
    String v = variables.get(name);
    if (v == null || v.isEmpty()) {
      throw new GovDataException("RegulationsPostedCountsProvider: dimension '" + name
          + "' is required but was not supplied");
    }
    return v;
  }

  /** Each distinct Regulations.gov document the month points to, with a publication date. */
  private static Map<String, LocalDate> federalRegisterDocuments(YearMonth month,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    Map<String, LocalDate> documents = new LinkedHashMap<String, LocalDate>();
    String url = FR_URL + month.atDay(1) + "&conditions[publication_date][lte]="
        + month.atEndOfMonth();
    for (int page = 1; page <= 10; page++) {
      JsonNode root =
          RegulationsGovClient.read(url + "&page=" + page, new LinkedHashMap<String, String>(),
          rateLimit, false);
      int count = root.path("count").asInt(-1);
      if (count < 0 || count >= 10000) {
        throw new GovDataException("Federal Register month " + month + " reports count " + count
            + "; cannot page it");
      }
      for (JsonNode d : root.path("results")) {
        JsonNode id = d.path("regulations_dot_gov_info").path("document_id");
        if (id.isTextual() && !documents.containsKey(id.asText())) {
          documents.put(id.asText(), LocalDate.parse(d.path("publication_date").asText()));
        }
      }
      if (page * 1000 >= count) {
        break;
      }
    }
    return documents;
  }

  /**
   * What {@code documentId}'s row is made from.
   *
   * @param published the document's published row, or null
   * @param activity the comments of every docket, or null when they are only sampled
   */
  static Action actionFor(String documentId, Map<String, Object> published,
      CommentActivity activity) {
    if (activity == null) {
      return Action.COUNT;
    }
    String docket = RegulationsGovClient.docketOf(documentId);
    if (published != null) {
      Instant countedAt = Instant.parse((String) published.get("posted_counted_at"));
      return activity.changedSince(docket, countedAt) ? Action.COUNT : Action.KEEP;
    }
    return activity.hasComments(docket) ? Action.COUNT : Action.ZERO_IF_NEW;
  }

  /** Whether the headers cover every day a document posted at {@code postedDate} took comments. */
  static boolean postedSinceHeadersBegin(String postedDate) {
    return postedDate != null
        && !Instant.parse(postedDate).isBefore(
            CommentActivity.FIRST_MONTH.atDay(1)
                .atStartOfDay(RegulationsCommentHeadersProvider.EASTERN).toInstant());
  }

  /** Returns the month's rows, asking Regulations.gov as it goes. */
  static final class RowIterator implements Iterator<Map<String, Object>> {
    private final RegulationsGovReader client;
    private final String baseUrl;
    private final YearMonth month;
    private final Map<String, Map<String, Object>> published;
    private final CommentActivity activity;
    private final Deque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private final Deque<String> toRead = new ArrayDeque<String>();
    private final Map<String, JsonNode> listed = new HashMap<String, JsonNode>();
    private final int total;
    private int read;

    RowIterator(String baseUrl, YearMonth month, Map<String, LocalDate> documents,
        Map<String, Map<String, Object>> published, CommentActivity activity,
        RegulationsGovReader client, int docLimit) throws IOException {
      this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
      this.month = month;
      this.published = published;
      this.activity = activity;
      this.client = client;
      LocalDate first = null;
      LocalDate last = null;
      for (Map.Entry<String, LocalDate> e : documents.entrySet()) {
        if (docLimit > 0 && toRead.size() >= docLimit) {
          break;
        }
        Map<String, Object> row = published.get(e.getKey());
        if (actionFor(e.getKey(), row, activity) == Action.KEEP) {
          pending.add(row);
          continue;
        }
        toRead.add(e.getKey());
        LocalDate date = e.getValue();
        first = first == null || date.isBefore(first) ? date : first;
        last = last == null || date.isAfter(last) ? date : last;
      }
      this.total = toRead.size();
      LOGGER.info("Regulations.gov posted counts {}: {} documents, {} unchanged, {} to read",
          month, documents.size(), pending.size(), total);
      if (total >= LIST_FROM) {
        // An agency posts a document within a day of its publication; one posted at another time
        // is not in this list and is read on its own.
        list(first.minusDays(1), last.plusDays(1));
      }
    }

    /** Lists the documents posted in a range, unless that takes more requests than it saves. */
    private void list(LocalDate from, LocalDate to) throws IOException {
      String url = baseUrl + "/documents?filter%5BpostedDate%5D%5Bge%5D=" + from
          + "&filter%5BpostedDate%5D%5Ble%5D=" + to + "&sort=postedDate&page%5Bsize%5D="
          + RegulationsCommentHeadersProvider.PAGE_SIZE + "&page%5Bnumber%5D=";
      int pages = 1;
      for (int page = 1; page <= pages; page++) {
        JsonNode root = client.get(url + page, false);
        for (JsonNode item : RegulationsGovClient.data(root, url + page)) {
          listed.put(item.path("id").asText(), item.path("attributes"));
        }
        if (page == 1) {
          long matching = RegulationsGovClient.total(root, url + page);
          long needed = (matching + RegulationsCommentHeadersProvider.PAGE_SIZE - 1)
              / RegulationsCommentHeadersProvider.PAGE_SIZE;
          if (needed > total) {
            return;
          }
          pages = (int) Math.min(needed, RegulationsCommentHeadersProvider.MAX_PAGES);
        }
      }
    }

    @Override public boolean hasNext() {
      try {
        while (pending.isEmpty()) {
          if (toRead.isEmpty()) {
            return false;
          }
          read++;
          Map<String, Object> row = rowFor(toRead.poll());
          if (read % PROGRESS_EVERY == 0) {
            LOGGER.info("Regulations.gov posted counts {}: read {} of {} documents", month, read,
                total);
          }
          if (row != null) {
            pending.add(row);
          }
        }
        return true;
      } catch (IOException e) {
        throw new GovDataException("Regulations.gov posted-count read failed", e);
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return pending.poll();
    }

    private Map<String, Object> rowFor(String documentId) throws IOException {
      JsonNode attrs = listed.get(documentId);
      if (attrs == null) {
        JsonNode doc = client.get(baseUrl + "/documents/" + documentId, true);
        if (doc == null) {
          return null;
        }
        attrs = doc.path("data").path("attributes");
      }
      long count;
      Instant countedAt;
      if (actionFor(documentId, published.get(documentId), activity) == Action.ZERO_IF_NEW
          && postedSinceHeadersBegin(attrs.path("postedDate").asText(null))) {
        count = 0;
        countedAt = activity.asOf();
      } else {
        String objectId = attrs.path("objectId").asText(null);
        if (objectId == null) {
          throw new GovDataException("Regulations.gov document " + documentId
              + " has no objectId");
        }
        String url = baseUrl + "/comments?filter%5BcommentOnId%5D=" + objectId
            + "&page%5Bsize%5D=5";
        count = RegulationsGovClient.total(client.get(url, false), url);
        countedAt = Instant.now();
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("regulations_gov_document_id", documentId);
      row.put("docket_id", RegulationsGovClient.docketOf(documentId));
      row.put("document_type", attrs.path("documentType").asText(null));
      row.put("comment_start_date", attrs.path("commentStartDate").asText(null));
      row.put("comment_end_date", attrs.path("commentEndDate").asText(null));
      row.put("posted_comments_count", count);
      row.put("posted_counted_at", countedAt.toString());
      return row;
    }
  }
}
