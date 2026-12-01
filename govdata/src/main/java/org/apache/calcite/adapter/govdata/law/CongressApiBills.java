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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * The {@code bills} rows of the Congresses older than the GovInfo Bill Status bulk data, read from
 * the Congress.gov API.
 *
 * <p>The bills of one (Congress, bill type) are listed at
 * {@code /v3/bill/{congress}/{type}} (250 per page) and each is then read at
 * {@code /v3/bill/{congress}/{type}/{number}}, which carries every column of {@code bills}. Each
 * detail response is cached under the bill number and its {@code updateDateIncludingText}, so a
 * restarted run reads only what it has not read.
 *
 * <p>The listing is paged by offset, so a record the source touches while it is being paged can
 * move between pages. The crawl therefore fails unless the distinct bill numbers it listed equal
 * the count the API reports.
 */
final class CongressApiBills {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Page size of the bill listing; 250 is the API maximum. */
  static final int PAGE_SIZE = 250;

  private CongressApiBills() {
  }

  static Iterator<Map<String, Object>> fetch(String apiUrl, String congress, String billType,
      Map<String, String> headers, HttpSourceConfig.RateLimitConfig rateLimit,
      StorageProvider sp, String cacheBaseDir, int recordLimit) throws IOException {
    String listUrl = apiUrl + "/" + congress + "/" + billType;
    Map<String, String> bills = new LinkedHashMap<String, String>();
    String next = listUrl + "?format=json&limit=" + PAGE_SIZE;
    int expected = -1;
    while (next != null) {
      JsonNode page = MAPPER.readTree(get(next, headers, rateLimit));
      JsonNode list = page.get("bills");
      JsonNode count = page.path("pagination").get("count");
      if (list == null || !list.isArray() || count == null) {
        throw new GovDataException("Listing " + next + " has no bills array or pagination.count");
      }
      expected = count.asInt();
      for (JsonNode item : list) {
        bills.put(required(item, "number", next), required(item, "updateDateIncludingText", next));
      }
      JsonNode link = page.path("pagination").get("next");
      next = link == null || link.isNull() ? null : link.asText();
    }
    if (expected < 1 || bills.size() != expected) {
      throw new GovDataException("Listing " + listUrl + " returned " + bills.size()
          + " distinct bills but reports " + expected);
    }

    final Deque<Map.Entry<String, String>> pending =
        new ArrayDeque<Map.Entry<String, String>>(bills.entrySet());
    while (recordLimit > 0 && pending.size() > recordLimit) {
      pending.removeLast();
    }
    return new Iterator<Map<String, Object>>() {
      @Override public boolean hasNext() {
        return !pending.isEmpty();
      }

      @Override public Map<String, Object> next() {
        Map.Entry<String, String> bill = pending.poll();
        if (bill == null) {
          throw new NoSuchElementException();
        }
        String number = bill.getKey();
        String path = sp.resolvePath(cacheBaseDir, "congress_bill/congress=" + congress
            + "/bill_type=" + billType + "/number=" + number + "/update="
            + bill.getValue().replaceAll("[^0-9A-Za-z]", "") + ".json");
        try {
          if (sp.exists(path)) {
            try (InputStream in = sp.openInputStream(path)) {
              return row(congress, number, MAPPER.readTree(in));
            }
          }
          byte[] body = get(listUrl + "/" + number + "?format=json", headers, rateLimit);
          // Cache only a response that maps to a row.
          Map<String, Object> row = row(congress, number, MAPPER.readTree(body));
          sp.writeFile(path, body);
          return row;
        } catch (IOException e) {
          throw new GovDataException("Congress.gov bill " + congress + "/" + billType + "/"
              + number + " could not be read", e);
        }
      }
    };
  }

  /** The {@code bills} row of one {@code /v3/bill/{congress}/{type}/{number}} response. */
  static Map<String, Object> row(String congress, String number, JsonNode response) {
    String what = "bill " + congress + "/" + number;
    JsonNode bill = response.get("bill");
    if (bill == null || !bill.isObject()) {
      throw new GovDataException("Response for " + what + " has no bill object");
    }
    if (!congress.equals(required(bill, "congress", what))
        || !number.equals(required(bill, "number", what))) {
      throw new GovDataException("Response for " + what + " describes another bill");
    }
    // The first listed sponsor, law and on-behalf-of member, as for the bulk-data rows.
    JsonNode sponsor = bill.path("sponsors").path(0);
    JsonNode law = bill.path("laws").path(0);
    JsonNode action = bill.path("latestAction");
    JsonNode onBehalf = bill.path("onBehalfOfSponsor").path(0);

    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("congress", Integer.valueOf(congress));
    row.put("bill_number", Integer.valueOf(number));
    row.put("origin_chamber", text(bill, "originChamber"));
    row.put("introduced_date", text(bill, "introducedDate"));
    row.put("title", text(bill, "title"));
    row.put("policy_area", text(bill.path("policyArea"), "name"));
    row.put("sponsor_bioguide_id", text(sponsor, "bioguideId"));
    row.put("sponsor_full_name", text(sponsor, "fullName"));
    row.put("sponsor_party", text(sponsor, "party"));
    row.put("sponsor_state", text(sponsor, "state"));
    row.put("sponsor_district", text(sponsor, "district"));
    row.put("latest_action_date", text(action, "actionDate"));
    row.put("latest_action_text", text(action, "text"));
    row.put("law_type", text(law, "type"));
    row.put("law_number", text(law, "number"));
    row.put("update_date", text(bill, "updateDate"));
    row.put("legislation_url", text(bill, "legislationUrl"));
    row.put("latest_action_time", text(action, "actionTime"));
    row.put("update_date_including_text", text(bill, "updateDateIncludingText"));
    row.put("constitutional_authority_statement",
        text(bill, "constitutionalAuthorityStatementText"));
    row.put("on_behalf_of_bioguide_id", text(onBehalf, "bioguideId"));
    row.put("on_behalf_of_full_name", text(onBehalf, "fullName"));
    row.put("on_behalf_of_type", text(onBehalf, "type"));
    row.put("sponsor_is_by_request",
        CongressBillStatusProvider.parseYesNo(text(sponsor, "isByRequest")));
    // The API omits the actions / cosponsors block of a bill that has none.
    row.put("action_count", count(bill, "actions", "count", what));
    row.put("cosponsor_count",
        count(bill, "cosponsors", "countIncludingWithdrawnCosponsors", what));
    return row;
  }

  private static Integer count(JsonNode bill, String block, String field, String what) {
    JsonNode node = bill.get(block);
    if (node == null) {
      return Integer.valueOf(0);
    }
    return Integer.valueOf(required(node, field, what + " " + block));
  }

  private static String required(JsonNode node, String field, String what) {
    String value = text(node, field);
    if (value == null) {
      throw new GovDataException(what + " has no " + field);
    }
    return value;
  }

  /** The field as text; null when the source omits it or sends it empty. */
  private static String text(JsonNode node, String field) {
    JsonNode v = node.get(field);
    if (v == null || v.isNull()) {
      return null;
    }
    String s = v.asText().trim();
    return s.isEmpty() ? null : s;
  }

  private static byte[] get(String url, Map<String, String> headers,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    SharedHttpClient.Response conn = RetryableHttp.openWithRetry(url, headers, rateLimit, true);
    try (InputStream in = conn.getInputStream()) {
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) > 0) {
        buf.write(chunk, 0, n);
      }
      return buf.toByteArray();
    } finally {
      conn.disconnect();
    }
  }
}
