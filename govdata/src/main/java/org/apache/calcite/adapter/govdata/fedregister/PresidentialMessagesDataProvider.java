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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CrossProcessRateLimiter;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.VariableResolver;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for {@code presidential_messages_to_congress}: the House Documents (govinfo
 * collection {@code CDOC}, document class {@code HDOC}) that are communications from the President
 * to Congress (war powers letters, veto messages, budget and treaty transmittals, notices of
 * emergencies), with the text of the printed document.
 *
 * <p>Per (year, month) it lists the CDOC packages issued in that month through
 * {@code api.govinfo.gov/published/{from}/{to}?collection=CDOC}, keeps the House Documents, reads
 * each one's metadata from {@code /packages/{id}/summary} and its printed PDF from the keyless
 * content host. A document is a presidential communication when its cover page carries the
 * line "THE PRESIDENT OF THE UNITED STATES" (the Clerk's "Communication from the President"
 * cover); the rest (agency reports, executive communications, committee prints) are not rows of
 * this table. govinfo's HTML rendition of these documents is usually the stub "[TEXT NOT
 * AVAILABLE REFER TO PDF]", so the text is read from the PDF.
 */
public class PresidentialMessagesDataProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(PresidentialMessagesDataProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String API = "https://api.govinfo.gov";
  private static final String CONTENT = "https://www.govinfo.gov/content/pkg/";
  private static final String DOC_CLASS = "HDOC";
  private static final String COVER_MARKER = "THE PRESIDENT OF THE UNITED STATES";
  private static final int LIST_PAGE_SIZE = 100;
  private static final int MAX_ATTEMPTS = 8;
  private static final long INITIAL_BACKOFF_MS = 2000;
  private static final long MAX_BACKOFF_MS = 120000;
  // api.data.gov allows 1,000 requests per hour per key: one call every 3.6 seconds.
  private static final long API_INTERVAL_MS = 3600L;
  private static final long CONTENT_INTERVAL_MS = 500L;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    int year = Integer.parseInt(variables.get("year"));
    int month = Integer.parseInt(variables.get("month"));

    String apiKey = VariableResolver.resolveEnvVars("${API_DATA_GOV:}");
    if (apiKey == null || apiKey.trim().isEmpty()) {
      throw new IOException("presidential_messages_to_congress: API_DATA_GOV is unset; the "
          + "govinfo API requires it.");
    }

    LocalDate from = LocalDate.of(year, month, 1);
    LocalDate to = from.plusMonths(1).minusDays(1);

    List<String> packageIds = listHouseDocuments(from, to, apiKey);
    List<String> confirm = listHouseDocuments(from, to, apiKey);
    if (!new LinkedHashSet<String>(packageIds).equals(new LinkedHashSet<String>(confirm))) {
      throw new IOException("presidential_messages_to_congress: two listings of " + from + " to "
          + to + " disagree (" + packageIds.size() + " vs " + confirm.size() + " packages); "
          + "refusing to build the month from an unstable listing");
    }
    LOGGER.info("presidential_messages_to_congress: {} House Documents issued {} to {}",
        packageIds.size(), from, to);

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String id : packageIds) {
      Map<String, Object> row = buildRow(id, apiKey, rawCache);
      if (row != null) {
        rows.add(row);
      }
    }
    return rows.iterator();
  }

  /** Lists the House Document package ids issued in the window, following offsetMark paging. */
  private List<String> listHouseDocuments(LocalDate from, LocalDate to, String apiKey)
      throws IOException {
    List<String> ids = new ArrayList<String>();
    int listed = 0;
    String offsetMark = "*";
    while (offsetMark != null) {
      String url = API + "/published/" + from + "/" + to + "?collection=CDOC&pageSize="
          + LIST_PAGE_SIZE + "&offsetMark=" + URLEncoder.encode(offsetMark, "UTF-8");
      JsonNode root;
      try (InputStream in = get(url, apiKey, API_INTERVAL_MS)) {
        root = MAPPER.readTree(in);
      }
      for (JsonNode pkg : root.path("packages")) {
        String id = text(pkg, "packageId");
        if (id == null) {
          throw new IOException("presidential_messages_to_congress: CDOC listing entry without "
              + "a packageId");
        }
        listed++;
        if (DOC_CLASS.equals(text(pkg, "docClass"))) {
          ids.add(id);
        }
      }
      JsonNode count = root.get("count");
      if (count == null || !count.canConvertToInt()) {
        throw new IOException("presidential_messages_to_congress: CDOC listing has no count: "
            + from + " to " + to);
      }
      int pageSize = root.path("packages").size();
      String next = text(root, "nextPage");
      if (next == null && listed != count.asInt()) {
        throw new IOException("presidential_messages_to_congress: CDOC listing " + from + " to "
            + to + " reports count=" + count.asInt() + " but returned " + listed + " packages");
      }
      if (pageSize == 0 && next != null) {
        throw new IOException("presidential_messages_to_congress: empty CDOC page with a "
            + "nextPage for " + from + " to " + to);
      }
      offsetMark = next == null ? null : queryParam(next, "offsetMark");
    }
    return ids;
  }

  /** The row for one House Document, or null when it is not a communication from the President. */
  private Map<String, Object> buildRow(String id, String apiKey, RawCache rawCache)
      throws IOException {
    String pdfUrl = CONTENT + id + "/pdf/" + id + ".pdf";
    byte[] pdf;
    try (InputStream in = rawCache.openStream(pdfUrl, () -> get(pdfUrl, null, CONTENT_INTERVAL_MS))) {
      pdf = readAll(in);
    }
    String cover;
    String body;
    try (PDDocument doc = PDDocument.load(pdf)) {
      PDFTextStripper first = new PDFTextStripper();
      first.setStartPage(1);
      first.setEndPage(1);
      cover = first.getText(doc);
      if (!cover.contains(COVER_MARKER)) {
        return null;
      }
      body = new PDFTextStripper().getText(doc);
    }
    body = cleanPdfText(body);
    if (body.length() < 100) {
      throw new IOException("presidential_messages_to_congress: no text extracted from " + id);
    }

    String summaryUrl = API + "/packages/" + id + "/summary";
    JsonNode s;
    try (InputStream in = rawCache.openStream(summaryUrl,
        () -> get(summaryUrl, apiKey, API_INTERVAL_MS))) {
      s = MAPPER.readTree(in);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("package_id", id);
    row.put("date_issued", text(s, "dateIssued"));
    row.put("title", text(s, "title"));
    row.put("congress", s.hasNonNull("congress") ? Integer.valueOf(s.get("congress").asInt()) : null);
    row.put("session", s.hasNonNull("session") ? Integer.valueOf(s.get("session").asInt()) : null);
    row.put("document_number", text(s, "documentNumber"));
    row.put("su_doc_class_number", text(s, "suDocClassNumber"));
    row.put("pages", s.hasNonNull("pages") ? Integer.valueOf(s.get("pages").asInt()) : null);
    row.put("details_link", text(s, "detailsLink"));
    row.put("body_text", body);
    return row;
  }

  /**
   * Drops GPO's per-page typesetting residue: the "VerDate ... Jkt ..." line and the vertical
   * margin stamp that PDF extraction spills one character per line.
   */
  private static String cleanPdfText(String raw) {
    List<String> lines = new ArrayList<String>();
    for (String line : raw.split("\r?\n")) {
      String t = line.trim();
      if (t.startsWith("VerDate ") || t.length() <= 2) {
        continue;
      }
      lines.add(t);
    }
    return String.join("\n", lines);
  }

  /** Paced GET with exponential backoff on the transient statuses; the key never reaches a log. */
  private InputStream get(String url, String apiKey, long intervalMs) throws IOException {
    String full = apiKey == null ? url
        : url + (url.contains("?") ? "&" : "?") + "api_key=" + apiKey;
    int[] retryable = {429, 500, 502, 503, 504};
    IOException lastError = null;
    long backoffMs = INITIAL_BACKOFF_MS;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      CrossProcessRateLimiter.acquire(URI.create(url).getHost(), intervalMs);
      HttpURLConnection conn = (HttpURLConnection) URI.create(full).toURL().openConnection();
      conn.setRequestMethod("GET");
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(60000);
      int status;
      try {
        NetworkOutageWait.connect(conn);
        status = conn.getResponseCode();
      } catch (IOException e) {
        lastError = e;
        status = -1;
      }
      if (status >= 200 && status < 300) {
        return conn.getInputStream();
      }
      boolean retry = status == -1;
      for (int code : retryable) {
        retry |= status == code;
      }
      if (!retry) {
        throw new IOException("govinfo HTTP " + status + " from " + url);
      }
      if (status != -1) {
        lastError = new IOException("govinfo HTTP " + status + " from " + url);
      }
      if (attempt < MAX_ATTEMPTS) {
        LOGGER.info("presidential_documents: retrying in {}ms (attempt {}/{}): HTTP {} {}",
            backoffMs, attempt + 1, MAX_ATTEMPTS, status, url);
        try {
          Thread.sleep(backoffMs);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new IOException("Interrupted during retry wait for " + url, lastError);
        }
        backoffMs = Math.min(backoffMs * 2, MAX_BACKOFF_MS);
      }
    }
    throw lastError;
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) > 0) {
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  private static String queryParam(String url, String name) throws IOException {
    String query = URI.create(url).getRawQuery();
    for (String kv : query.split("&")) {
      if (kv.startsWith(name + "=")) {
        return URLDecoder.decode(kv.substring(name.length() + 1), "UTF-8");
      }
    }
    throw new IOException("presidential_documents: no " + name + " in " + url);
  }

  private static String text(JsonNode node, String field) {
    JsonNode v = node.get(field);
    if (v == null || v.isNull()) {
      return null;
    }
    String s = v.asText();
    return s.trim().isEmpty() ? null : s;
  }
}
