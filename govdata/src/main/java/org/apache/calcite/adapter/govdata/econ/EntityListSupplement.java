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

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * The Entity List as printed in Supplement No. 4 to Part 744 of the Export Administration
 * Regulations (15 CFR), used to find the Federal Register documents behind a listing whose date or
 * citation the Consolidated Screening List leaves blank.
 *
 * <p>A listing matches an entry when the entry begins with the listed name and contains one of the
 * listing's street addresses. Several matching entries count as one only when they carry the same
 * citations; otherwise, and for a listing with no street address, nothing is derived.
 *
 * <p>The supplement cites the page an entry is printed on. The Federal Register API gives the
 * document that holds that page, whose start-page citation and effective date are the values the
 * Consolidated Screening List publishes. A failed request or an unreadable supplement fails the
 * run.
 */
final class EntityListSupplement {

  private static final Logger LOGGER = LoggerFactory.getLogger(EntityListSupplement.class);

  private static final String APPENDIX =
      "part=744&appendix=Supplement%20No.%204%20to%20Part%20744";

  static final String VERSIONS_URL =
      "https://www.ecfr.gov/api/versioner/v1/versions/title-15.json?" + APPENDIX;

  /** The supplement has carried more than 3,000 rows since the Entity List reached that size. */
  private static final int MIN_ENTRIES = 3000;

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** One citation of the supplement's last column, for example "91 FR 76149, 11/25/26". */
  private static final Pattern CITATION = Pattern.compile(
      "(\\d+) FR (?:FR )?(\\d+)(?: preview citation details)?[.,\\s]+"
          + "(\\d{1,2})/(\\d{1,2})/(\\d{4}|\\d{2})");
  private static final Pattern PUNCTUATION_ONLY = Pattern.compile("[\\s.,]*");
  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
  /** What may follow the name in an entry, other than the address itself. */
  private static final Pattern AFTER_NAME = Pattern.compile("^\\s*(?:$|[,.;:(]|[af]\\.k\\.a).*");

  /** Opens a URL; the response is read once and closed by the caller. */
  interface Fetcher {
    InputStream open(String url) throws IOException;
  }

  /** A page cited by the supplement, with the publication date it prints. */
  static final class Citation {
    final int volume;
    final int page;
    final String published;

    Citation(int volume, int page, String published) {
      this.volume = volume;
      this.page = page;
      this.published = published;
    }

    @Override public String toString() {
      return volume + " FR " + page + " " + published;
    }
  }

  /** A Federal Register document of the Bureau of Industry and Security. */
  private static final class Document {
    private final int volume;
    private final int startPage;
    private final int endPage;
    private final String citation;
    private final String effectiveOn;

    private Document(JsonNode n) {
      volume = n.path("volume").asInt();
      startPage = n.path("start_page").asInt();
      endPage = n.path("end_page").asInt();
      citation = n.path("citation").asText("");
      effectiveOn = n.path("effective_on").asText("");
    }
  }

  /** One row of the supplement table. */
  private static final class Entry {
    private final String text;
    private final List<String> words = new ArrayList<String>();
    /** End offset in {@link #text} of each element of {@link #words}. */
    private final List<Integer> ends = new ArrayList<Integer>();
    /** Citations in publication order; empty when the cell cannot be read in full. */
    private final List<Citation> citations;

    private Entry(String entityCell, String citationCell) {
      text = fold(entityCell);
      Matcher m = WORD.matcher(text);
      while (m.find()) {
        words.add(m.group());
        ends.add(m.end());
      }
      citations = citations(citationCell);
    }
  }

  /** Values derived for one listing; either may be null. */
  static final class Derived {
    final String notice;
    final String startDate;

    private Derived(String notice, String startDate) {
      this.notice = notice;
      this.startDate = startDate;
    }
  }

  private final Fetcher fetcher;
  private final Map<String, List<Entry>> entriesByFirstWord = new HashMap<String, List<Entry>>();
  private final Map<String, List<Document>> documentsByDate = new HashMap<String, List<Document>>();

  private EntityListSupplement(Fetcher fetcher, List<Entry> entries) {
    this.fetcher = fetcher;
    for (Entry e : entries) {
      if (e.words.isEmpty()) {
        continue;
      }
      List<Entry> list = entriesByFirstWord.get(e.words.get(0));
      if (list == null) {
        list = new ArrayList<Entry>();
        entriesByFirstWord.put(e.words.get(0), list);
      }
      list.add(e);
    }
  }

  /** Reads the current text of the supplement. */
  static EntityListSupplement load(Fetcher fetcher) throws IOException {
    return load(fetcher, MIN_ENTRIES);
  }

  static EntityListSupplement load(Fetcher fetcher, int minEntries) throws IOException {
    String issueDate;
    try (InputStream in = fetcher.open(VERSIONS_URL)) {
      issueDate = MAPPER.readTree(in).path("meta").path("latest_issue_date").asText("");
    }
    if (!issueDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
      throw new IOException("Entity List: versions listing has no meta.latest_issue_date");
    }
    String xmlUrl = "https://www.ecfr.gov/api/versioner/v1/full/" + issueDate
        + "/title-15.xml?" + APPENDIX;
    try (InputStream xml = fetcher.open(xmlUrl)) {
      return new EntityListSupplement(fetcher, parse(xml, minEntries));
    }
  }

  /** Downloads over HTTP; eCFR answers 406 unless the request permits compression. */
  static InputStream download(String url) throws IOException {
    Map<String, String> headers = new HashMap<String, String>();
    headers.put("User-Agent", "calcite-govdata");
    headers.put("Accept-Encoding", "gzip");
    File file = StagingDirectory.newTempFile("entity-list-", ".download");
    ZipDownloadUtils.downloadToFile(url, headers, file);
    // storage-provider-guard: local staging file for the download, not warehouse storage
    InputStream in = Files.newInputStream(file.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
    return gunzipIfCompressed(new BufferedInputStream(in));
  }

  private static InputStream gunzipIfCompressed(InputStream in) throws IOException {
    in.mark(2);
    int b0 = in.read();
    int b1 = in.read();
    in.reset();
    return b0 == 0x1f && b1 == 0x8b ? new GZIPInputStream(in) : in;
  }

  private static List<Entry> parse(InputStream xml, int minEntries) throws IOException {
    Element root;
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      root = factory.newDocumentBuilder().parse(xml).getDocumentElement();
    } catch (ParserConfigurationException | SAXException e) {
      throw new IOException("Entity List: cannot parse the supplement XML", e);
    }
    List<Entry> entries = new ArrayList<Entry>();
    NodeList bodies = root.getElementsByTagName("TBODY");
    for (int i = 0; i < bodies.getLength(); i++) {
      NodeList rows = ((Element) bodies.item(i)).getElementsByTagName("TR");
      for (int j = 0; j < rows.getLength(); j++) {
        NodeList cells = ((Element) rows.item(j)).getElementsByTagName("TD");
        if (cells.getLength() != 5) {
          throw new IOException("Entity List: a row has " + cells.getLength()
              + " cells, expected 5; the layout changed");
        }
        entries.add(new Entry(cellText(cells.item(1)), cellText(cells.item(4))));
      }
    }
    if (entries.size() < minEntries) {
      throw new IOException("Entity List: only " + entries.size()
          + " rows parsed (expected at least " + minEntries + "); the layout changed");
    }
    return entries;
  }

  private static String cellText(Node cell) {
    StringBuilder sb = new StringBuilder();
    collect(cell, sb);
    return sb.toString().replaceAll("[\\s ]+", " ").trim();
  }

  private static void collect(Node node, StringBuilder sb) {
    for (Node n = node.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n.getNodeType() == Node.TEXT_NODE) {
        sb.append(n.getNodeValue());
      } else if (n instanceof Element) {
        if ("br".equals(((Element) n).getTagName())) {
          sb.append(' ');
        }
        collect(n, sb);
      }
    }
  }

  static List<Citation> citations(String cell) {
    List<Citation> out = new ArrayList<Citation>();
    StringBuffer rest = new StringBuffer();
    Matcher m = CITATION.matcher(cell);
    while (m.find()) {
      int year = Integer.parseInt(m.group(5));
      if (year < 100) {
        // The Entity List dates from 1997.
        year += year >= 90 ? 1900 : 2000;
      }
      out.add(
          new Citation(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
              String.format(Locale.ROOT, "%04d-%02d-%02d", year,
                  Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)))));
      m.appendReplacement(rest, "");
    }
    m.appendTail(rest);
    if (!PUNCTUATION_ONLY.matcher(rest).matches()) {
      return Collections.emptyList();
    }
    Collections.sort(out, Comparator.comparing((Citation c) -> c.published));
    return out;
  }

  private static String fold(String s) {
    return Normalizer.normalize(s, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
  }

  private static List<String> words(String s) {
    List<String> out = new ArrayList<String>();
    Matcher m = WORD.matcher(fold(s));
    while (m.find()) {
      out.add(m.group());
    }
    return out;
  }

  /**
   * Returns the citations of the entry for a listing, or an empty list when no entry, or more than
   * one with different citations, matches.
   */
  List<Citation> match(String name, List<String> streets) {
    List<String> nameWords = words(name);
    List<List<String>> streetWords = new ArrayList<List<String>>();
    for (String street : streets) {
      List<String> w = words(street);
      if (!w.isEmpty()) {
        streetWords.add(w);
      }
    }
    if (nameWords.isEmpty() || streetWords.isEmpty()) {
      return Collections.emptyList();
    }
    String trailing = trailingPunctuation(fold(name).trim());
    List<Entry> candidates = entriesByFirstWord.get(nameWords.get(0));
    if (candidates == null) {
      return Collections.emptyList();
    }
    Map<String, List<Citation>> found = new HashMap<String, List<Citation>>();
    for (Entry e : candidates) {
      if (beginsWithName(e, nameWords, trailing, streetWords) && containsAny(e.words, streetWords)) {
        found.put(e.citations.toString(), e.citations);
      }
    }
    return found.size() == 1
        ? found.values().iterator().next()
        : Collections.<Citation>emptyList();
  }

  /** What a name prints after its last word, for example the parenthesis closing an acronym. */
  private static String trailingPunctuation(String name) {
    int end = name.length();
    while (end > 0 && !Character.isLetterOrDigit(name.charAt(end - 1))) {
      end--;
    }
    return name.substring(end);
  }

  private static boolean beginsWithName(Entry e, List<String> name, String trailing,
      List<List<String>> streets) {
    int n = name.size();
    if (e.words.size() < n || !e.words.subList(0, n).equals(name)) {
      return false;
    }
    String rest = e.text.substring(e.ends.get(n - 1));
    if (rest.startsWith(trailing)) {
      rest = rest.substring(trailing.length());
    }
    if (AFTER_NAME.matcher(rest).matches()) {
      return true;
    }
    // Some entries run the address on from the name with no punctuation. A longer name sharing
    // the address ("Abris-Technology" for "Abris") must not match.
    if (!rest.startsWith(" ")) {
      return false;
    }
    for (List<String> street : streets) {
      if (n + street.size() <= e.words.size()
          && e.words.subList(n, n + street.size()).equals(street)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsAny(List<String> words, List<List<String>> streets) {
    for (List<String> street : streets) {
      if (Collections.indexOfSubList(words, street) >= 0) {
        return true;
      }
    }
    return false;
  }

  /**
   * Derives the document-start citations and the effective date of the earliest document for a
   * listing. The citation string is null unless every cited page resolves; the date is null unless
   * every page of the earliest publication date resolves to a document with an effective date.
   */
  Derived derive(String name, List<String> streets) throws IOException {
    List<Citation> citations = match(name, streets);
    if (citations.isEmpty()) {
      LOGGER.info("Entity List: no single supplement entry for '{}'", name);
      return new Derived(null, null);
    }
    String first = citations.get(0).published;
    Set<String> notice = new LinkedHashSet<String>();
    boolean noticeComplete = true;
    String startDate = null;
    boolean startDateKnown = true;
    for (Citation c : citations) {
      Document d = resolve(c);
      if (d == null) {
        LOGGER.info("Entity List: no single Federal Register document holds {} ('{}')", c, name);
        noticeComplete = false;
      } else {
        notice.add(d.citation);
      }
      if (c.published.equals(first)) {
        if (d == null || d.effectiveOn.isEmpty()) {
          startDateKnown = false;
        } else if (startDate == null || d.effectiveOn.compareTo(startDate) < 0) {
          startDate = d.effectiveOn;
        }
      }
    }
    return new Derived(noticeComplete ? String.join(", ", notice) : null,
        startDateKnown ? startDate : null);
  }

  private Document resolve(Citation c) throws IOException {
    List<Document> documents = documentsByDate.get(c.published);
    if (documents == null) {
      documents = documents(c.published);
      documentsByDate.put(c.published, documents);
    }
    Document found = null;
    for (Document d : documents) {
      if (d.volume == c.volume && d.startPage <= c.page && c.page <= d.endPage) {
        if (found != null) {
          return null;
        }
        found = d;
      }
    }
    return found == null || found.citation.isEmpty() ? null : found;
  }

  static String documentsUrl(String date) {
    StringBuilder url = new StringBuilder("https://www.federalregister.gov/api/v1/documents.json"
        + "?per_page=100&conditions%5Bpublication_date%5D%5Bis%5D=")
        .append(date)
        .append("&conditions%5Bagencies%5D%5B%5D=industry-and-security-bureau");
    for (String field : new String[] {"citation", "volume", "start_page", "end_page",
        "effective_on"}) {
      url.append("&fields%5B%5D=").append(field);
    }
    return url.toString();
  }

  private List<Document> documents(String date) throws IOException {
    JsonNode root;
    try (InputStream in = fetcher.open(documentsUrl(date))) {
      root = MAPPER.readTree(in);
    }
    // A date with no documents answers with a zero count and no results array.
    if (!root.path("count").isInt() || root.hasNonNull("next_page_url")
        || root.path("count").asInt() != root.path("results").size()) {
      throw new IOException("Entity List: unexpected Federal Register response for " + date);
    }
    List<Document> out = new ArrayList<Document>();
    for (JsonNode n : root.path("results")) {
      out.add(new Document(n));
    }
    return out;
  }
}
