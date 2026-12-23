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
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.Deque;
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
 * request per 1,000). Each distinct Regulations.gov document then costs two Regulations.gov
 * requests: {@code /documents/{id}} for its {@code objectId} and {@code /comments} filtered by
 * {@code commentOnId} (page size 5) for {@code meta.totalElements}. A document Regulations.gov
 * does not know (HTTP 404) yields no row; any other failure fails the month.
 */
public class RegulationsPostedCountsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(RegulationsPostedCountsProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  /** Documents between progress lines; at the throttle's pace this is a few minutes. */
  private static final int PROGRESS_EVERY = 25;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    HttpSourceConfig source = config.getSource();
    int year = Integer.parseInt(required(variables, "year"));
    int month = Integer.parseInt(required(variables, "month"));
    Map<String, String> headers = new LinkedHashMap<String, String>();
    headers.put("Accept", "application/json");
    for (Map.Entry<String, String> e : source.getHeaders().entrySet()) {
      String value = VariableResolver.substitute(e.getValue(), variables);
      if (value.contains("${") || value.isEmpty()) {
        throw new GovDataException("RegulationsPostedCountsProvider: header " + e.getKey()
            + " is unresolved; set API_DATA_GOV");
      }
      headers.put(e.getKey(), value);
    }
    String baseUrl = VariableResolver.substitute(source.getUrl(), variables);
    int docLimit = 0;
    String limit = source.getParameters() == null ? null
        : source.getParameters().get("dq_document_limit");
    if (limit != null && "true".equalsIgnoreCase(System.getProperty("GOVDATA_DQ",
        System.getenv("GOVDATA_DQ")))) {
      docLimit = Integer.parseInt(limit.trim());
    }
    long intervalMs = RegulationsGovThrottle.intervalMs(source.getParameters(),
        "RegulationsPostedCountsProvider");
    return new RowIterator(baseUrl, YearMonth.of(year, month), headers, source.getRateLimit(),
        docLimit, intervalMs);
  }

  private static String required(Map<String, String> variables, String name) {
    String v = variables.get(name);
    if (v == null || v.isEmpty()) {
      throw new GovDataException("RegulationsPostedCountsProvider: dimension '" + name
          + "' is required but was not supplied");
    }
    return v;
  }

  /** Reads the Federal Register listing, then each distinct document's posted count lazily. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private static final String FR_URL = "https://www.federalregister.gov/api/v1/documents.json"
        + "?fields[]=regulations_dot_gov_info&per_page=1000&conditions[publication_date][gte]=";
    private final Map<String, String> headers;
    private final HttpSourceConfig.RateLimitConfig rateLimit;
    private final String baseUrl;
    private final Deque<String> documentIds = new ArrayDeque<String>();
    private final Deque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private final int docLimit;
    private final long intervalMs;
    private final YearMonth month;
    private final int total;
    private int read;

    RowIterator(String baseUrl, YearMonth month, Map<String, String> headers,
        HttpSourceConfig.RateLimitConfig rateLimit, int docLimit, long intervalMs)
        throws IOException {
      this.intervalMs = intervalMs;
      this.month = month;
      this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
      this.headers = headers;
      this.rateLimit = rateLimit;
      this.docLimit = docLimit;
      java.util.Set<String> distinct = new java.util.LinkedHashSet<String>();
      String url = FR_URL + month.atDay(1) + "&conditions[publication_date][lte]="
          + month.atEndOfMonth();
      int count = -1;
      for (int page = 1; page <= 10; page++) {
        JsonNode root = get(url + "&page=" + page, new LinkedHashMap<String, String>(), false);
        count = root.path("count").asInt(-1);
        if (count < 0 || count >= 10000) {
          throw new GovDataException("Federal Register month " + month + " reports count " + count
              + "; cannot page it");
        }
        for (JsonNode d : root.path("results")) {
          JsonNode id = d.path("regulations_dot_gov_info").path("document_id");
          if (id.isTextual()) {
            distinct.add(id.asText());
          }
        }
        if (page * 1000 >= count) {
          break;
        }
      }
      documentIds.addAll(distinct);
      this.total = distinct.size();
      LOGGER.info("Regulations.gov posted counts {}: {} documents to read at one request every {} ms",
          month, total, intervalMs);
    }

    @Override public boolean hasNext() {
      try {
        while (pending.isEmpty()) {
          if (documentIds.isEmpty() || (docLimit > 0 && read >= docLimit)) {
            return false;
          }
          read++;
          Map<String, Object> row = rowFor(documentIds.poll());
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
      JsonNode doc = get(baseUrl + "/documents/" + documentId, headers, true);
      if (doc == null) {
        return null;
      }
      JsonNode attrs = doc.path("data").path("attributes");
      String objectId = attrs.path("objectId").asText(null);
      if (objectId == null) {
        throw new GovDataException("Regulations.gov document " + documentId + " has no objectId");
      }
      JsonNode list = get(baseUrl + "/comments?filter%5BcommentOnId%5D=" + objectId
          + "&page%5Bsize%5D=5", headers, true);
      JsonNode total = list == null ? null : list.path("meta").get("totalElements");
      if (total == null || !total.isInt()) {
        throw new GovDataException("Regulations.gov comments of " + documentId
            + " have no totalElements");
      }
      int sequenceStart = documentId.lastIndexOf('-');
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("regulations_gov_document_id", documentId);
      row.put("docket_id", documentId.substring(0, sequenceStart));
      row.put("document_type", attrs.path("documentType").asText(null));
      row.put("comment_start_date", attrs.path("commentStartDate").asText(null));
      row.put("comment_end_date", attrs.path("commentEndDate").asText(null));
      row.put("posted_comments_count", total.asLong());
      row.put("posted_counted_at", Instant.now().toString());
      return row;
    }

    /** Returns the parsed body; null for HTTP 404 when {@code allowMissing}. */
    private JsonNode get(String url, Map<String, String> hdrs, boolean allowMissing)
        throws IOException {
      if (hdrs == headers) {
        RegulationsGovThrottle.await(intervalMs);
      }
      SharedHttpClient.Response conn;
      try {
        conn = RetryableHttp.openWithRetry(url, hdrs, rateLimit, true);
      } catch (RetryableHttp.HttpStatusException e) {
        if (allowMissing && e.getStatus() == 404) {
          return null;
        }
        throw e;
      }
      try (InputStream in = conn.getInputStream()) {
        return MAPPER.readTree(in);
      } finally {
        conn.disconnect();
      }
    }
  }
}
