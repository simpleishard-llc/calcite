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
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * DataProvider for {@code econ.commerce_control_list}: the Commerce Control List, Supplement No. 1
 * to Part 774 of the Export Administration Regulations (15 CFR), one row per ECCN.
 *
 * <p>The eCFR versioner API serves a point-in-time copy only, with the date in the path, so the
 * configured {@code source.url} is the versions listing for the appendix; its
 * {@code meta.latest_issue_date} selects the XML to read. Both endpoints answer 406 unless the
 * request permits compression.
 *
 * <p>An entry starts at a heading paragraph that begins with an ECCN and runs to the next entry,
 * the EAR99 paragraph closing a category, or a category, product group, part or annex heading.
 * Category-level notes that sit outside any entry are not carried. A heading this parser does not
 * recognise, a repeated ECCN or an implausibly small entry count fails the run.
 */
public class CommerceControlListProvider implements CachingDataProvider {

  private static final String VERSIONS_PATH = "/versions/title-15.json?";

  private static final String PUBLIC_URL = "https://www.ecfr.gov/current/title-15/part-774/"
      + "appendix-Supplement%20No.%201%20to%20Part%20774";

  /** The list has carried more than 600 entries since eCFR point-in-time copies began. */
  private static final int MIN_ENTRIES = 500;

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern ECCN = Pattern.compile("^([0-9][A-E][0-9]{3})(?![0-9])\\s*(.*)$");
  private static final Pattern CATEGORY = Pattern.compile("^Category (\\d)\\s*—\\s*(.+)$");
  private static final Pattern PART = Pattern.compile("^Part \\d\\s*—\\s*(.+)$");
  /** Product group, annex and Category 5 Part 2 subdivision headings. */
  private static final Pattern DIVISION = Pattern.compile("^(?:[A-E]\\.\\s|Annex\\b|I{1,3}\\.\\s).*");

  private static final Pattern STA_HEADER =
      Pattern.compile("(?i)^Special Conditions for (STA\\b|Strategic Trade Authorization).*");
  private static final Pattern REQUIREMENTS_HEADER = Pattern.compile("(?i)^License Requirements:?$");
  private static final Pattern EXCEPTIONS_HEADER =
      Pattern.compile("(?i)^(List Based License Exceptions\\b.*|License Exceptions:?$)");
  private static final Pattern ITEMS_LIST_HEADER = Pattern.compile("(?i)^List of Items Controlled:?$");
  private static final Pattern RELATED_CONTROLS = Pattern.compile("(?i)^Related Controls?\\b:?\\s*(.*)$");
  private static final Pattern RELATED_DEFINITIONS =
      Pattern.compile("(?i)^Related Definitions?\\b:?\\s*(.*)$");
  private static final Pattern ITEMS = Pattern.compile("^Items\\b:?\\s*(.*)$");
  /** The header paragraph of the entries that run the first item on from it. */
  private static final Pattern ITEMS_LIST_RUN_ON =
      Pattern.compile("^List of Items Controlled\\s+(a\\.\\s.*)$");
  /** First lettered item, which opens the items of an entry that prints no "Items:" label. */
  private static final Pattern FIRST_ITEM = Pattern.compile("^a\\.[\\s0-9].*");
  private static final Pattern REASON = Pattern.compile("^Reasons? for Control:\\s*(.+)$");

  private static final Map<String, String> PRODUCT_GROUPS;

  static {
    Map<String, String> m = new HashMap<String, String>();
    m.put("A", "End Items, Equipment, Accessories, Attachments, Parts, Components, and Systems");
    m.put("B", "Test, Inspection and Production Equipment");
    m.put("C", "Materials");
    m.put("D", "Software");
    m.put("E", "Technology");
    PRODUCT_GROUPS = Collections.unmodifiableMap(m);
  }

  /** Part of an entry the parser is reading. */
  private enum Section {
    PREAMBLE, REQUIREMENTS, EXCEPTIONS, ITEMS_LIST, RELATED_CONTROLS, RELATED_DEFINITIONS, ITEMS
  }

  /** One entry being accumulated. */
  private static final class Entry {
    private final String eccn;
    private final String categoryName;
    private final String heading;
    private final Map<Section, StringBuilder> sections = new HashMap<Section, StringBuilder>();
    private final Set<String> reasons = new LinkedHashSet<String>();
    private final StringBuilder chart = new StringBuilder();
    private final StringBuilder fullText = new StringBuilder();
    private Section section = Section.PREAMBLE;

    private Entry(String eccn, String categoryName, String heading, String headingLine) {
      this.eccn = eccn;
      this.categoryName = categoryName;
      this.heading = heading;
      fullText.append(headingLine);
    }

    private void append(String line) {
      if (line.isEmpty()) {
        return;
      }
      StringBuilder sb = sections.get(section);
      if (sb == null) {
        sb = new StringBuilder();
        sections.put(section, sb);
      }
      sb.append(sb.length() > 0 ? "\n" : "").append(line);
    }

    private String text(Section s) {
      StringBuilder sb = sections.get(s);
      return sb == null ? null : sb.toString();
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    final String versionsUrl = config.getSource() != null ? config.getSource().getUrl() : null;
    if (versionsUrl == null || !versionsUrl.contains(VERSIONS_PATH)) {
      throw new IOException("CCL: source.url must be the eCFR title 15 versions listing, got "
          + versionsUrl);
    }
    final Map<String, String> headers = new HashMap<String, String>();
    if (config.getSource().getHeaders() != null) {
      headers.putAll(config.getSource().getHeaders());
    }
    headers.put("Accept-Encoding", "gzip");
    JsonNode meta;
    try (InputStream in = download(versionsUrl, headers)) {
      meta = MAPPER.readTree(in).path("meta");
    }
    String issueDate = requiredDate(meta, "latest_issue_date");
    String amendmentDate = requiredDate(meta, "latest_amendment_date");
    final String xmlUrl = versionsUrl.replace(VERSIONS_PATH, "/full/" + issueDate + "/title-15.xml?");
    try (InputStream xml = rawCache.openStream(xmlUrl, () -> download(xmlUrl, headers))) {
      return parse(xml, amendmentDate, MIN_ENTRIES).iterator();
    }
  }

  private static InputStream download(String url, Map<String, String> headers) throws IOException {
    File file = StagingDirectory.newTempFile("ccl-", ".gz");
    ZipDownloadUtils.downloadToFile(url, headers, file);
    // storage-provider-guard: local staging file for the download, not warehouse storage
    return new GZIPInputStream(Files.newInputStream(file.toPath(), StandardOpenOption.DELETE_ON_CLOSE));
  }

  private static String requiredDate(JsonNode meta, String field) throws IOException {
    String v = meta.path(field).asText("");
    if (!v.matches("\\d{4}-\\d{2}-\\d{2}")) {
      throw new IOException("CCL: versions listing has no meta." + field + ": " + meta);
    }
    return v;
  }

  /** Parses the appendix XML into one row per ECCN. */
  static List<Map<String, Object>> parse(InputStream xml, String lastAmendedDate,
      int minEntries) throws IOException {
    Element root;
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      root = factory.newDocumentBuilder().parse(xml).getDocumentElement();
    } catch (ParserConfigurationException | SAXException e) {
      throw new IOException("CCL: cannot parse the appendix XML", e);
    }
    List<Entry> entries = new ArrayList<Entry>();
    Entry current = null;
    String categoryName = null;
    String categoryBase = null;
    for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (!(n instanceof Element)) {
        continue;
      }
      Element e = (Element) n;
      String tag = e.getTagName();
      String line = render(e);
      if ("HD1".equals(tag) && !STA_HEADER.matcher(line).matches()) {
        Matcher category = CATEGORY.matcher(line);
        Matcher part = PART.matcher(line);
        if (category.matches()) {
          categoryBase = category.group(2);
          categoryName = categoryBase;
        } else if (part.matches()) {
          categoryName = categoryBase + ": " + part.group(1);
        } else if (!DIVISION.matcher(line).matches()) {
          throw new IOException("CCL: unrecognised heading '" + line + "'; the layout changed");
        }
        current = null;
        continue;
      }
      if ("HD3".equals(tag) || "CITA".equals(tag) || "EDNOTE".equals(tag)
          || "FP-2".equals(tag) && line.startsWith("EAR99")) {
        current = null;
        continue;
      }
      Matcher heading = ECCN.matcher(line);
      if (heading.matches()
          && ("FP-2".equals(tag) || "FP-1".equals(tag) && startsBold(e, heading.group(1)))) {
        if (categoryName == null) {
          throw new IOException("CCL: entry " + heading.group(1) + " precedes any category");
        }
        current = new Entry(heading.group(1), categoryName, heading.group(2), line);
        entries.add(current);
        continue;
      }
      if (current != null && !line.isEmpty()) {
        current.fullText.append('\n').append(line);
        read(current, e, line);
      }
    }
    if (entries.size() < minEntries) {
      throw new IOException("CCL: only " + entries.size() + " entries parsed (expected at least "
          + minEntries + "); the layout changed");
    }
    return rows(entries, lastAmendedDate);
  }

  /** Files one body paragraph of an entry under its section. */
  private static void read(Entry entry, Element e, String line) {
    String tag = e.getTagName();
    // FP-2 is included for the one "Reason for Control" paragraph published with heading markup.
    // Some entries publish the labels of their item list as ordinary paragraphs.
    boolean inList = entry.section == Section.ITEMS_LIST
        || entry.section == Section.RELATED_CONTROLS
        || entry.section == Section.RELATED_DEFINITIONS;
    boolean label = tag.startsWith("FP") || "HD1".equals(tag) || "P".equals(tag) && inList;
    if (label) {
      if (REQUIREMENTS_HEADER.matcher(line).matches()) {
        entry.section = Section.REQUIREMENTS;
        return;
      }
      if (EXCEPTIONS_HEADER.matcher(line).matches()) {
        entry.section = Section.EXCEPTIONS;
        return;
      }
      if (STA_HEADER.matcher(line).matches()) {
        entry.section = Section.EXCEPTIONS;
        entry.append(line);
        return;
      }
      if (ITEMS_LIST_HEADER.matcher(line).matches()) {
        entry.section = Section.ITEMS_LIST;
        return;
      }
      Matcher runOn = ITEMS_LIST_RUN_ON.matcher(line);
      if (runOn.matches()) {
        entry.section = Section.ITEMS;
        entry.append(runOn.group(1));
        return;
      }
      if (entry.section != Section.ITEMS) {
        Matcher m = RELATED_CONTROLS.matcher(line);
        if (m.matches()) {
          entry.section = Section.RELATED_CONTROLS;
          entry.append(m.group(1));
          return;
        }
        m = RELATED_DEFINITIONS.matcher(line);
        if (m.matches()) {
          entry.section = Section.RELATED_DEFINITIONS;
          entry.append(m.group(1));
          return;
        }
        m = ITEMS.matcher(line);
        if (m.matches()) {
          entry.section = Section.ITEMS;
          entry.append(m.group(1));
          return;
        }
      }
    }
    if (inList && FIRST_ITEM.matcher(line).matches()) {
      entry.section = Section.ITEMS;
    }
    if (entry.section == Section.REQUIREMENTS) {
      Matcher reason = REASON.matcher(line);
      if (reason.matches()) {
        entry.reasons.add(reason.group(1).trim());
      }
      NodeList bodies = e.getElementsByTagName("TBODY");
      for (int i = 0; i < bodies.getLength(); i++) {
        NodeList trs = ((Element) bodies.item(i)).getElementsByTagName("TR");
        for (int j = 0; j < trs.getLength(); j++) {
          String row = renderRow((Element) trs.item(j), ": ");
          if (!row.isEmpty()) {
            entry.chart.append(entry.chart.length() > 0 ? " | " : "").append(row);
          }
        }
      }
    }
    entry.append(line);
  }

  private static List<Map<String, Object>> rows(List<Entry> entries, String lastAmendedDate)
      throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>(entries.size());
    Set<String> seen = new LinkedHashSet<String>();
    for (Entry e : entries) {
      if (!seen.add(e.eccn)) {
        throw new IOException("CCL: ECCN " + e.eccn + " appears twice; the layout changed");
      }
      String group = e.eccn.substring(1, 2);
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("eccn", e.eccn);
      row.put("category_number", Integer.valueOf(e.eccn.substring(0, 1)));
      row.put("category_name", e.categoryName);
      row.put("product_group", group);
      row.put("product_group_name", PRODUCT_GROUPS.get(group));
      row.put("heading", e.heading);
      row.put("reason_for_control", e.reasons.isEmpty() ? null : String.join("; ", e.reasons));
      row.put("country_chart_controls", e.chart.length() == 0 ? null : e.chart.toString());
      row.put("license_requirements", e.text(Section.REQUIREMENTS));
      row.put("license_exceptions", e.text(Section.EXCEPTIONS));
      row.put("related_controls", e.text(Section.RELATED_CONTROLS));
      row.put("related_definitions", e.text(Section.RELATED_DEFINITIONS));
      row.put("items_controlled", e.text(Section.ITEMS));
      row.put("full_text", e.fullText.toString());
      row.put("last_amended_date", lastAmendedDate);
      row.put("source_url", PUBLIC_URL);
      out.add(row);
    }
    return out;
  }

  private static boolean startsBold(Element e, String eccn) {
    NodeList bold = e.getElementsByTagName("B");
    return bold.getLength() > 0 && render((Element) bold.item(0)).startsWith(eccn);
  }

  /** Text of one body element on as few lines as it has table rows. */
  static String render(Element e) {
    if ("img".equals(e.getTagName())) {
      return "[figure not reproduced: see source_url]";
    }
    NodeList trs = e.getElementsByTagName("TR");
    if (trs.getLength() == 0) {
      StringBuilder sb = new StringBuilder();
      collect(e, sb);
      return collapse(sb);
    }
    StringBuilder table = new StringBuilder();
    for (int i = 0; i < trs.getLength(); i++) {
      String row = renderRow((Element) trs.item(i), " | ");
      if (!row.isEmpty()) {
        table.append(table.length() > 0 ? "\n" : "").append(row);
      }
    }
    return table.toString();
  }

  private static String renderRow(Element tr, String separator) {
    StringBuilder row = new StringBuilder();
    for (Node n = tr.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element) {
        StringBuilder cell = new StringBuilder();
        collect(n, cell);
        String text = collapse(cell);
        if (!text.isEmpty()) {
          row.append(row.length() > 0 ? separator : "").append(text);
        }
      }
    }
    return row.toString();
  }

  private static void collect(Node node, StringBuilder sb) {
    for (Node n = node.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n.getNodeType() == Node.TEXT_NODE) {
        sb.append(n.getNodeValue());
      } else if (n instanceof Element) {
        String tag = ((Element) n).getTagName();
        boolean block = "P".equals(tag) || "HED".equals(tag) || "br".equals(tag)
            || "LI".equals(tag) || "DIV".equals(tag);
        if (block) {
          sb.append(' ');
        }
        collect(n, sb);
        if (block) {
          sb.append(' ');
        }
      }
    }
  }

  private static String collapse(CharSequence s) {
    return s.toString().replaceAll("[\\s ]+", " ").trim();
  }
}
