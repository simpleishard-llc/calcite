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

import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the JSON the Office of Government Ethics' public disclosure search loads
 * ({@code extapps2.oge.gov/201/Presiden.nsf/API.xsp/v3/rest}): one entry per document, whose
 * {@code type} field is the document type wrapped in, or followed by, an HTML link.
 */
final class OgeDisclosureIndex {

  /** The link is the PDF itself. */
  static final String DOWNLOAD = "download";
  /** The document is released only on an OGE Form 201 request. */
  static final String REQUEST_FORM_201 = "request_form_201";
  /** The link points at the list of agency contacts to ask. */
  static final String AGENCY_CONTACT = "agency_contact";

  private static final Pattern LINK =
      Pattern.compile("<a\\s[^>]*href\\s*=\\s*'([^']*)'[^>]*>(.*?)</a>",
          Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final Pattern DOCUMENT_ID = Pattern.compile("/([0-9A-Fa-f]{32})/\\$FILE/");
  private static final Pattern REPORT_YEAR = Pattern.compile("\\((\\d{4})\\)");
  private static final Pattern AMENDMENT = Pattern.compile("\\(Amended[^)]*\\)");

  /** One document of the index. */
  static final class Entry {
    String documentId;
    String filerName;
    String agency;
    String positionTitle;
    String payLevel;
    String reportType;
    String reportKind;
    Integer reportYear;
    String dateAdded;
    String amendedDate;
    String availability;
    String pdfUrl;
    String requestUrl;
  }

  /** One page of the index and the number of entries the query matches in all. */
  static final class Page {
    final int matching;
    final List<Entry> entries;

    Page(int matching, List<Entry> entries) {
      this.matching = matching;
      this.entries = entries;
    }
  }

  private OgeDisclosureIndex() {
  }

  static Page parsePage(byte[] json) throws IOException {
    ObjectMapper mapper = new ObjectMapper();
    // The service emits raw control characters inside some of its strings.
    mapper.getFactory().enable(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS.mappedFeature());
    JsonNode root = mapper.readTree(json);
    JsonNode matching = root.get("recordsFiltered");
    JsonNode data = root.get("data");
    if (matching == null || data == null || !data.isArray()) {
      throw new GovDataException(
          "OGE disclosure index: response has no recordsFiltered/data fields");
    }
    List<Entry> entries = new ArrayList<Entry>();
    for (JsonNode node : data) {
      entries.add(entry(node));
    }
    return new Page(matching.asInt(), entries);
  }

  private static Entry entry(JsonNode node) {
    Entry e = new Entry();
    e.filerName = required(node, "name");
    String docDate = required(node, "docDate");
    e.dateAdded = docDate.substring(0, 10);
    e.agency = optional(node, "agency");
    e.positionTitle = optional(node, "title");
    String level = optional(node, "level");
    e.payLevel = level != null && level.startsWith("Level") ? level : null;
    String amended = optional(node, "amended");
    e.amendedDate = amended == null ? null : amended.substring(0, 10);

    String type = required(node, "type");
    Matcher link = LINK.matcher(type);
    if (!link.find()) {
      throw new GovDataException("OGE disclosure index: no document link in type '" + type + "'");
    }
    String url = link.group(1);
    String label;
    if (url.contains("/$FILE/")) {
      e.availability = DOWNLOAD;
      e.pdfUrl = url.replace(" ", "%20");
      Matcher id = DOCUMENT_ID.matcher(url);
      if (!id.find()) {
        throw new GovDataException("OGE disclosure index: no document id in " + url);
      }
      e.documentId = id.group(1).toUpperCase(java.util.Locale.ROOT);
      // <a href=...>278 Transaction</a> (Amended 08/12/2025)
      label = link.group(2) + " " + type.substring(link.end());
    } else {
      e.availability = url.contains("201%20Request") || url.contains("201 Request")
          ? REQUEST_FORM_201 : AGENCY_CONTACT;
      e.requestUrl = url.replace(" ", "%20");
      // Annual (2024) (<a href=...>Request this Document</a>)
      String before = type.substring(0, link.start()).trim();
      if (before.endsWith("(")) {
        before = before.substring(0, before.length() - 1);
      }
      label = before;
    }
    label = AMENDMENT.matcher(label).replaceAll("").replaceAll("<[^>]+>", "")
        .replaceAll("\\s+", " ").trim();
    Matcher year = REPORT_YEAR.matcher(label);
    if (year.find()) {
      e.reportYear = Integer.valueOf(year.group(1));
    }
    e.reportType = label.replaceAll("\\s*\\(\\d*\\)", "").trim();
    e.reportKind = reportKind(e.reportType);
    return e;
  }

  /** The normalized kind of a report type label; {@code other} for a label not listed here. */
  static String reportKind(String reportType) {
    String t = reportType.toLowerCase(java.util.Locale.ROOT);
    if (t.startsWith("278 transaction")) {
      return "ptr";
    } else if (t.startsWith("annual term")) {
      return "annual_termination";
    } else if (t.startsWith("annual")) {
      return "annual";
    } else if (t.startsWith("termination")) {
      return "termination";
    } else if (t.startsWith("nominee 278")) {
      return "nominee";
    } else if (t.startsWith("new entrant")) {
      return "new_entrant";
    } else if (t.contains("presidential candidate")) {
      return "candidate";
    } else if (t.startsWith("ethics agreement")) {
      return "ethics_agreement";
    } else if (t.startsWith("certification of ethics agreement")) {
      return "ethics_certification";
    } else if (t.startsWith("conflict of interest waiver")) {
      return "waiver";
    } else if (t.startsWith("certificate of divestiture")) {
      return "certificate_of_divestiture";
    }
    return "other";
  }

  private static String required(JsonNode node, String field) {
    String value = optional(node, field);
    if (value == null) {
      throw new GovDataException("OGE disclosure index: entry has no '" + field + "': " + node);
    }
    return value;
  }

  private static String optional(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    String text = value.asText().trim();
    return text.isEmpty() ? null : text;
  }
}
