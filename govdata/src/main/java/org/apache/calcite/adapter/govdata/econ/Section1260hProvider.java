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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the Department of Defense Section 1260H "Chinese military companies" list from its
 * Federal Register notices. The configured source URL is the keyless Federal Register documents
 * API search for the Department's 1260H notices; the provider reads each notice's plain text and
 * emits one row per entity per notice: {@code LIST} for an entity on a full list, {@code ADD} for
 * an entity designated between lists, {@code REMOVE} for a delisting. The rows are replayed in
 * publication order to mark which entities are on the list now.
 *
 * <p>The notices use several layouts (a plain name list, a name list with an alias in
 * parentheses, a name followed by a rationale bullet, a two-name line). A notice whose layout
 * yields no entity, or an entity line that is not plausible, fails the run. A published notice
 * does not change, so its text is kept in the raw cache once it parses.
 */
public class Section1260hProvider implements CachingDataProvider {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final int MAX_BYTES = 16 * 1024 * 1024;
  private static final int MAX_ENTITY_CHARS = 300;
  private static final int MAX_SUBSIDIARY_CHARS = 3000;

  private static final Pattern PAGE_MARKER = Pattern.compile("^\\[\\[Page \\d+\\]\\]$");
  /**
   * Opening words of the notice's prose paragraphs. A name can be indented too (a subsidiary
   * printed under its parent), so indentation alone does not mark prose.
   */
  private static final Pattern PROSE_START = Pattern.compile(
      "^(?:The |Dated:|Reconsideration|Entities |Requests |This |Any |\\d+\\. |\\* )");
  private static final Pattern MODE_START =
      Pattern.compile("following (?:previously listed )?(entity|entities)");
  private static final Pattern ALIAS = Pattern.compile("^(.*?)\\s*\\(([^()]*)\\)\\.?$");
  private static final Pattern FOOTNOTE = Pattern.compile("^\\\\\\d+\\\\ .*");
  /** A final period that belongs to the name: "Co.", "Ltd.", "Inc.", "Corp.", "No.". */
  private static final Pattern ABBREVIATION_END =
      Pattern.compile("(?:^|[\\s,])(?:Co|Ltd|Inc|Corp|No)\\.$");
  private static final Pattern TWO_NAMES = Pattern.compile("(?<=Ltd\\.),\\s+(?=[A-Z0-9])");

  enum Mode { NONE, LIST, ADD, REMOVE }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource().getUrl();
    final HttpSourceConfig.RateLimitConfig rateLimit = config.getSource().getRateLimit();
    JsonNode results = MAPPER.readTree(download(url, rateLimit)).path("results");
    if (!results.isArray() || results.size() == 0) {
      throw new IllegalStateException("chinese_military_companies_1260h: no results from " + url);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (JsonNode doc : results) {
      final String title = doc.path("title").asText();
      if (!isListNotice(title)) {
        continue;
      }
      final String docNumber = doc.path("document_number").asText();
      final String published = doc.path("publication_date").asText();
      final String textUrl = doc.path("raw_text_url").asText();
      try (InputStream in = rawCache.openStream(textUrl, () -> {
        byte[] body = download(textUrl, rateLimit);
        parseNotice(title, docNumber, published, new String(body, StandardCharsets.UTF_8));
        return new ByteArrayInputStream(body);
      })) {
        rows.addAll(parseNotice(title, docNumber, published,
            new String(readCapped(in, textUrl), StandardCharsets.UTF_8)));
      }
    }
    if (rows.isEmpty()) {
      throw new IllegalStateException("chinese_military_companies_1260h: no notices in " + url);
    }
    markCurrent(rows);
    return rows.iterator();
  }

  /**
   * A notice that carries entities. The 2024-10-29 supplemental notice only reprints two
   * October 23 notices to fix their order and lists no entity, so it is not parsed; the order
   * fix is applied in {@link #markCurrent}.
   */
  static boolean isListNotice(String title) {
    return title.contains("Chinese Military Compan") && !title.contains("Supplemental Notice");
  }

  static List<Map<String, Object>> parseNotice(String title, String docNumber, String published,
      String text) {
    List<String> logical = logicalLines(text);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Mode mode = Mode.NONE;
    Map<String, Object> last = null;
    for (String line : logical) {
      boolean indented = Character.isWhitespace(line.charAt(0));
      String s = line.trim();
      if (s.startsWith("---") || FOOTNOTE.matcher(s).matches()) {
        continue;
      }
      if (s.startsWith("<bullet>")) {
        if (mode != Mode.NONE && last != null) {
          String body = s.substring("<bullet>".length()).trim();
          Object prior = last.get("rationale");
          last.put("rationale", prior == null ? body : prior + " " + body);
        }
        continue;
      }
      if (PROSE_START.matcher(s).find()) {
        Matcher m = MODE_START.matcher(s);
        if (indented && m.find()) {
          boolean plural = "entities".equals(m.group(1));
          mode = s.contains("removed") || s.contains("delist") ? Mode.REMOVE
              : plural ? Mode.LIST : Mode.ADD;
        } else {
          mode = Mode.NONE;
        }
        last = null;
        continue;
      }
      if (mode == Mode.NONE) {
        continue;
      }
      String[] names = s.contains(" (and ") ? new String[] {s} : TWO_NAMES.split(s);
      for (String name : names) {
        last = entityRow(title, docNumber, published, mode, name.trim());
        rows.add(last);
      }
    }
    if (rows.isEmpty()) {
      throw new IllegalStateException("chinese_military_companies_1260h: notice " + docNumber
          + " (" + title + ") has no extractable entity");
    }
    return rows;
  }

  private static Map<String, Object> entityRow(String title, String docNumber, String published,
      Mode mode, String text) {
    String head = text;
    String subsidiaries = null;
    int and = text.indexOf(" (and ");
    if (and > 0 && text.endsWith(")")) {
      String group = text.substring(and + 2, text.length() - 1);
      int colon = group.indexOf(": ");
      if (colon < 0 || group.length() > MAX_SUBSIDIARY_CHARS) {
        throw new IllegalStateException("chinese_military_companies_1260h: notice " + docNumber
            + " has an unrecognized affiliate group: " + group);
      }
      head = text.substring(0, and).trim();
      subsidiaries = group.substring(colon + 2).trim();
    }
    // A footnote number printed after the closing parenthesis, e.g. "(BGI)9".
    head = head.replaceAll("\\)\\d+$", ")");
    if (head.isEmpty() || head.length() > MAX_ENTITY_CHARS || head.contains("<")
        || head.contains("[[")) {
      throw new IllegalStateException("chinese_military_companies_1260h: notice " + docNumber
          + " has an implausible entity line: " + head);
    }
    String name = head;
    String shortName = null;
    Matcher m = ALIAS.matcher(head);
    if (m.matches() && !m.group(2).startsWith("formerly")) {
      name = m.group(1).trim();
      shortName = m.group(2).trim().replaceFirst("^also known as ", "");
    }
    if (name.endsWith(".") && !ABBREVIATION_END.matcher(name).find()) {
      name = name.substring(0, name.length() - 1);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("notice_document_number", docNumber);
    row.put("notice_publication_date", published);
    row.put("notice_title", title.replaceAll("\\s+", " ").trim());
    row.put("action", mode.name());
    row.put("entity_name", name);
    row.put("short_name", shortName);
    row.put("listed_subsidiaries", subsidiaries);
    row.put("rationale", null);
    return row;
  }

  /** Joins wrapped physical lines into logical lines and drops page markers and HTML. */
  static List<String> logicalLines(String text) {
    int start = text.indexOf("<pre>");
    int end = text.indexOf("</pre>");
    String body = text.substring(start < 0 ? 0 : start + 5, end < 0 ? text.length() : end);
    body = body.replaceAll("<a [^>]*>", "").replace("</a>", "").replaceAll("<span[^>]*>", "")
        .replace("</span>", "").replace("&#160;", " ").replace("&amp;", "&");
    List<String> out = new ArrayList<String>();
    StringBuilder acc = null;
    boolean pageBreak = false;
    for (String raw : body.split("\r?\n", -1)) {
      if (PAGE_MARKER.matcher(raw.trim()).matches()) {
        pageBreak = true;
        continue;
      }
      if (raw.trim().isEmpty()) {
        if (acc != null) {
          out.add(clean(acc.toString()));
          acc = null;
        }
        continue;
      }
      if (acc == null && pageBreak && !out.isEmpty()) {
        // A page break can fall inside a name or a sentence; reopen the line it interrupted when
        // that line has an open parenthesis, or this line continues in lower case.
        String prev = out.get(out.size() - 1);
        char first = raw.trim().charAt(0);
        if (unbalanced(prev)
            || (Character.isLowerCase(first) && !prev.matches(".*[.:;]$"))) {
          acc = new StringBuilder(out.remove(out.size() - 1));
        }
      }
      pageBreak = false;
      if (acc == null) {
        acc = new StringBuilder(raw);
      } else {
        String prev = acc.toString().replaceAll("\\s+$", "");
        acc.setLength(0);
        acc.append(prev).append(prev.endsWith("-") ? "" : " ").append(raw.trim());
      }
      String cur = acc.toString();
      boolean wrapped = raw.endsWith(" ") || (raw.endsWith("-") && !raw.trim().startsWith("---"))
          || unbalanced(cur);
      if (!wrapped) {
        out.add(clean(cur));
        acc = null;
      }
    }
    if (acc != null) {
      out.add(clean(acc.toString()));
    }
    return out;
  }

  private static String clean(String line) {
    return line.replaceAll("\\s+$", "").replaceAll("\\(([^()\\[\\]]*)\\]", "($1)");
  }

  private static boolean unbalanced(String s) {
    int depth = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '(') {
        depth++;
      } else if (c == ')' || c == ']') {
        // The 2025-01-07 notice prints "(SMIC Tianjin]"; a square bracket closes the group.
        depth--;
      }
    }
    return depth > 0;
  }

  /**
   * Replays the rows in publication order and sets {@code currently_listed}. A full list
   * replaces the set, an addition adds, a removal removes; the flag lands on the latest LIST or
   * ADD row of each entity left in the set. On one publication date removals are
   * applied before additions: the 2024-10-23 Hesai notices were published in the wrong order and
   * the Department's supplemental notice (2024-25167) states the removal comes first.
   */
  static void markCurrent(List<Map<String, Object>> rows) {
    List<Map<String, Object>> ordered = new ArrayList<Map<String, Object>>(rows);
    Collections.sort(ordered, new Comparator<Map<String, Object>>() {
      @Override public int compare(Map<String, Object> a, Map<String, Object> b) {
        int c = ((String) a.get("notice_publication_date"))
            .compareTo((String) b.get("notice_publication_date"));
        return c != 0 ? c : Integer.compare(rank(a), rank(b));
      }
    });
    Set<String> current = new HashSet<String>();
    String listNotice = null;
    for (Map<String, Object> r : ordered) {
      String action = (String) r.get("action");
      String key = normalize((String) r.get("entity_name"));
      String doc = (String) r.get("notice_document_number");
      if ("LIST".equals(action)) {
        if (!doc.equals(listNotice)) {
          current.clear();
          listNotice = doc;
        }
        current.add(key);
      } else if ("ADD".equals(action)) {
        current.add(key);
      } else {
        current.remove(key);
      }
    }
    // True only on the entity's latest listing row, so WHERE currently_listed names each listed
    // entity once even though older notices spell it differently.
    Set<String> marked = new HashSet<String>();
    for (Map<String, Object> r : rows) {
      r.put("currently_listed", Boolean.FALSE);
    }
    for (int i = ordered.size() - 1; i >= 0; i--) {
      Map<String, Object> r = ordered.get(i);
      String key = normalize((String) r.get("entity_name"));
      if (!"REMOVE".equals(r.get("action")) && current.contains(key) && marked.add(key)) {
        r.put("currently_listed", Boolean.TRUE);
      }
    }
  }

  private static int rank(Map<String, Object> r) {
    return "REMOVE".equals(r.get("action")) ? 0 : 1;
  }

  static String normalize(String name) {
    // Notices spell the same company "Co., Ltd." in one and "Company Limited" in another.
    return name.toLowerCase(Locale.ROOT).replaceAll("\\bcompany\\b", "co")
        .replaceAll("\\blimited\\b", "ltd").replaceAll("\\bcorporation\\b", "corp")
        .replaceAll("[^a-z0-9]", "");
  }

  private static byte[] download(String url, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    SharedHttpClient.Response response = RetryableHttp.openWithRetry(url, null, rateLimit, true);
    try (InputStream in = response.getInputStream()) {
      return readCapped(in, url);
    } finally {
      response.disconnect();
    }
  }

  private static byte[] readCapped(InputStream in, String url) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) > 0) {
      if (out.size() + n > MAX_BYTES) {
        throw new IOException("response from " + url + " exceeds " + MAX_BYTES + " bytes");
      }
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }
}
