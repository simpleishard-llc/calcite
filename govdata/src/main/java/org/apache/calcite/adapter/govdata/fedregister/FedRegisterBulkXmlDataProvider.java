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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.StorageAwareDataProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProviderFactory;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import org.xml.sax.SAXException;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * DataProvider for Federal Register documents sourced from the govinfo.gov bulk XML repository.
 *
 * <p>Downloads monthly ZIP archives from:
 * {@code https://www.govinfo.gov/bulkdata/FR/{year}/{month:02d}/FR-{year}-{month:02d}.zip}
 *
 * <p>Each ZIP contains one XML file per publication day (e.g. FR-2025-01-02.xml).
 * Each daily XML contains RULE, PRORULE, NOTICE, and PRESDOC elements for that day.
 * All four document types are extracted from a single monthly batch. A document is identified by
 * its own element name wherever it sits: GPO places presidential documents under {@code PRESDOCS}
 * or {@code PRESDOC}, optionally inside {@code NEWPART}, and not always inside a container at all.
 *
 * <p>Fields present in bulk XML: document_number, title, doc_type, publication_date,
 * effective_on, action, agency_names, cfr_references, rin, docket_ids, signing_date.
 */
public class FedRegisterBulkXmlDataProvider implements StorageAwareDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FedRegisterBulkXmlDataProvider.class);

  private StorageProvider storageProvider;
  private String cacheBaseDir;

  @Override public void setStorageProvider(StorageProvider sp, String cacheDir) {
    this.storageProvider = sp;
    this.cacheBaseDir = cacheDir;
  }

  private StorageProvider storageProvider() {
    if (storageProvider == null) {
      storageProvider = StorageProviderFactory.createForGovDataCache();
      cacheBaseDir = StorageProviderFactory.getGovDataCacheDir();
    }
    return storageProvider;
  }

  @SuppressWarnings("InlineFormatString")
  static final String GOVINFO_URL_TEMPLATE =
      "https://www.govinfo.gov/bulkdata/FR/%d/%02d/FR-%d-%02d.zip";

  // Optional leading correction-notice prefix (e.g. "C1-", "E1-") must be captured, not
  // skipped -- an unanchored \d{4}-\d+ matches only the trailing original-document number
  // inside "[FR Doc. C1-2010-11578 Filed ...]", silently dropping the correction marker and
  // colliding with that original document's own row on document_number.
  private static final Pattern DOC_NUMBER_PATTERN = Pattern.compile("([A-Z]\\d*-)?\\d{4}-\\d+");
  static final Pattern FILENAME_DATE_PATTERN =
      Pattern.compile("FR-(\\d{4}-\\d{2}-\\d{2})\\.xml$");

  /** Returns the doc_type of a document element, or null when the element is not a document. */
  static String docTypeFor(String tagName) {
    switch (tagName) {
    case "RULE":
    case "PRORULE":
    case "NOTICE":
      return tagName;
    case "PRESDOCU":
      return "PRESDOC";
    default:
      return null;
    }
  }

  @Override
  public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {

    String yearStr  = variables.get("year");
    String monthStr = variables.get("month");

    if (yearStr == null || monthStr == null) {
      LOGGER.warn("fr_documents: missing year or month dimension — skipping batch");
      return Collections.emptyIterator();
    }

    int year;
    int month;
    try {
      year  = Integer.parseInt(yearStr);
      month = Integer.parseInt(monthStr);
    // fallback-guard: allow narrow guard on framework-supplied dimension values, before any download/parse; bad value is logged
    } catch (NumberFormatException e) {
      LOGGER.warn("fr_documents: invalid year/month: year={}, month={}", yearStr, monthStr);
      return Collections.emptyIterator();
    }

    String url = String.format(Locale.US, GOVINFO_URL_TEMPLATE, year, month, year, month);
    String cachePath = storageProvider().resolvePath(cacheBaseDir,
        String.format(Locale.US, "fedregister/year=%d/month=%02d", year, month));

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    downloadAndParse(url, cachePath, year, month, rows);

    LOGGER.info("fr_documents: extracted {} rows for {}-{}", rows.size(), year,
        String.format("%02d", month));
    return rows.iterator();
  }

  /**
   * Months still being filled in. GPO re-publishes each month's ZIP as days are added and
   * finalises it about nine days after month end, so a cached copy of a month in this window can
   * be partial. Older months are immutable and served from the raw cache.
   */
  static final int OPEN_MONTH_WINDOW = 3;

  static boolean isOpenMonth(int year, int month, java.time.LocalDate today) {
    int monthsAgo = (today.getYear() - year) * 12 + (today.getMonthValue() - month);
    return monthsAgo < OPEN_MONTH_WINDOW;
  }

  static java.io.File downloadMonthZip(String url, String prefix, String cachePath,
      StorageProvider sp, int year, int month) throws IOException {
    if (isOpenMonth(year, month, java.time.LocalDate.now(java.time.ZoneOffset.UTC))) {
      return ZipDownloadUtils.downloadZipToTempDirRefreshed(url, null, prefix, cachePath, sp);
    }
    return ZipDownloadUtils.downloadZipToTempDirCached(url, null, prefix, cachePath, sp);
  }

  private void downloadAndParse(String urlString, String cachePath, int year, int month,
      List<Map<String, Object>> rows)
      throws IOException {

    java.io.File tempDir;
    try {
      tempDir = downloadMonthZip(urlString, "fr-bulk", cachePath, storageProvider(), year, month);
    } catch (IOException e) {
      if (e.getMessage() != null && e.getMessage().contains("HTTP 404")) {
        LOGGER.info("FR bulk ZIP not yet available (404): {}", urlString);
        return;
      }
      throw e;
    }

    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    try {
      factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
      factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      factory.setXIncludeAware(false);
      factory.setExpandEntityReferences(false);
    } catch (ParserConfigurationException e) {
      throw new IOException("XML parser configuration error", e);
    }

    // Parse each XML file in the extracted temp dir
    java.io.File[] xmlFiles = tempDir.listFiles((d, n) -> FILENAME_DATE_PATTERN.matcher(n).find());
    if (xmlFiles == null || xmlFiles.length == 0) {
      ZipDownloadUtils.deleteDirectory(tempDir);
      return;
    }
    java.util.Arrays.sort(xmlFiles);

    // GPO's own bulk XML occasionally reprints the identical document (same document_number,
    // full text repeated verbatim) in a later day's issue within the same month -- a genuine
    // upstream artifact (confirmed live against the FR public API for several instances), not
    // an extraction bug. document_number is this table's declared primary key, so the first
    // occurrence chronologically (xmlFiles is sorted ascending) is kept and later repeats are
    // dropped with a warning, rather than letting the batch insert fail on a PK collision.
    Set<String> seenDocNumbers = new HashSet<String>();

    try {
      for (java.io.File xmlFile : xmlFiles) {
        String pubDate = extractDateFromFilename(xmlFile.getName());
        try {
          DocumentBuilder builder = factory.newDocumentBuilder();
          Document xmlDoc;
          try (InputStream in = new java.io.FileInputStream(xmlFile)) {
            xmlDoc = builder.parse(in);
          }
          parseXmlDocument(xmlDoc.getDocumentElement(), pubDate, rows, seenDocNumbers);
        } catch (ParserConfigurationException | SAXException e) {
          throw new IOException("fr_documents: cannot parse " + xmlFile.getName(), e);
        }
      }
    } finally {
      ZipDownloadUtils.deleteDirectory(tempDir);
    }
  }


  static List<Map<String, Object>> parseDocuments(Element root, String pubDate) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    new FedRegisterBulkXmlDataProvider()
        .parseXmlDocument(root, pubDate, rows, new HashSet<String>());
    return rows;
  }

  private void parseXmlDocument(Element parent, String pubDate,
      List<Map<String, Object>> rows, Set<String> seenDocNumbers) {
    NodeList children = parent.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      if (!(children.item(i) instanceof Element)) {
        continue;
      }
      Element child = (Element) children.item(i);
      String docType = docTypeFor(child.getTagName());
      if (docType == null) {
        parseXmlDocument(child, pubDate, rows, seenDocNumbers);
        continue;
      }
      Map<String, Object> row = extractDocument(child, docType, pubDate);
      Object docNumber = row.get("document_number");
      if (docNumber != null) {
        if (seenDocNumbers.add((String) docNumber)) {
          rows.add(row);
        } else {
          LOGGER.warn("fr_documents: dropping reprint of document_number={} "
              + "(publication_date={}) -- already captured earlier this month", docNumber,
              pubDate);
        }
      }
    }
  }

  /**
   * Presidential documents carry no AGENCY element in the bulk XML; the Federal Register API
   * lists every one of them under this agency.
   */
  private static final java.util.regex.Pattern DIGIT_PATTERN =
      java.util.regex.Pattern.compile("\\d");

  private static final String PRESDOC_AGENCY_NAME = "Executive Office Of The President";

  private Map<String, Object> extractDocument(Element doc, String docType, String pubDate) {
    Map<String, Object> row = new HashMap<String, Object>();

    // document_number: regex on FRDOC text (may be deeply nested for PRESDOC)
    String frdocText = findFirstTextDeep(doc, "FRDOC");
    row.put("document_number", extractDocNumber(frdocText));

    row.put("doc_type", docType);
    row.put("publication_date", pubDate);

    if ("PRESDOC".equals(docType)) {
      extractPresDocFields(doc, row);
    } else {
      extractPreamblFields(doc, row, "RULE".equals(docType));
    }

    return row;
  }

  private void extractPreamblFields(Element doc, Map<String, Object> row, boolean isRule) {
    Element preamb = firstChildElement(doc, "PREAMB");

    if (preamb == null) {
      row.put("title",         null);
      row.put("effective_on",  null);
      row.put("action",        null);
      row.put("agency_names",  null);
      row.put("cfr_references", null);
      row.put("rin",           null);
      row.put("docket_ids",    null);

      row.put("signing_date",  null);
      return;
    }

    row.put("title", cleanText(firstChildText(preamb, "SUBJECT")));

    // effective_on: EFFDATE text (may be wrapped in <P>); a final rule without an EFFDATE element
    // states its effective date in the DATES element instead. DATES of a proposed rule or notice
    // holds comment deadlines and meeting dates, so it is only read for RULE.
    String effdate = deepText(firstChildElement(preamb, "EFFDATE"));
    if (effdate == null && isRule) {
      effdate = deepText(firstChildElement(preamb, "DATES"));
    }
    row.put("effective_on", extractEffectiveDate(effdate));

    // action: text inside ACT (may be wrapped in <P>)
    row.put("action", cleanText(deepText(firstChildElement(preamb, "ACT"))));

    // agency_names: all <AGENCY> and <SUBAGY> direct children of PREAMB in document order,
    // title-cased (a sub-agency such as the Bureau of Industry and Security is a separate agency)
    List<String> agencyNames = new ArrayList<String>();
    NodeList agencyNodes = preamb.getChildNodes();
    for (int i = 0; i < agencyNodes.getLength(); i++) {
      if (!(agencyNodes.item(i) instanceof Element)) {
        continue;
      }
      Element el = (Element) agencyNodes.item(i);
      if ("AGENCY".equals(el.getTagName()) || "SUBAGY".equals(el.getTagName())) {
        String name = el.getTextContent();
        // Some notices put a docket, release number or street address in SUBAGY; an agency
        // name never contains a digit.
        boolean notAName = "SUBAGY".equals(el.getTagName()) && name != null
            && DIGIT_PATTERN.matcher(name).find();
        if (name != null && !name.trim().isEmpty() && !notAName) {
          agencyNames.add(toTitleCase(name.trim()));
        }
      }
    }
    row.put("agency_names", agencyNames.isEmpty() ? null : join(agencyNames, ", "));

    // cfr_references: all <CFR> direct children of PREAMB as JSON array
    List<String> cfrRefs = new ArrayList<String>();
    for (int i = 0; i < agencyNodes.getLength(); i++) {
      if (!(agencyNodes.item(i) instanceof Element)) {
        continue;
      }
      Element el = (Element) agencyNodes.item(i);
      if ("CFR".equals(el.getTagName())) {
        String cfr = el.getTextContent();
        if (cfr != null && !cfr.trim().isEmpty()) {
          cfrRefs.add(cfr.trim());
        }
      }
    }
    row.put("cfr_references", cfrRefs.isEmpty() ? null : toJsonArray(cfrRefs));

    // rin: strip "RIN " prefix
    String rin = firstChildText(preamb, "RIN");
    if (rin != null) {
      rin = rin.replaceFirst("(?i)^RIN\\s+", "").trim();
      row.put("rin", rin.isEmpty() ? null : rin);
    } else {
      row.put("rin", null);
    }

    // docket_ids: DEPDOC as single-element JSON array
    String depdoc = firstChildText(preamb, "DEPDOC");
    row.put("docket_ids", (depdoc != null && !depdoc.trim().isEmpty())
        ? toJsonArray(Collections.singletonList(depdoc.trim())) : null);

    row.put("president",    null);
    row.put("signing_date", null);
  }

  private void extractPresDocFields(Element doc, Map<String, Object> row) {
    // PRESDOC nests: PRESDOCU > EXECORD|PROCL|MEMO|...
    // Title: first HD element (the document title, not the type header)
    String title = findFirstTextDeep(doc, "HD");
    row.put("title", cleanText(title));

    row.put("signing_date",
        extractSigningDate(doc, (String) row.get("document_number")));

    row.put("president",     null);
    row.put("effective_on",  null);
    row.put("action",        null);
    row.put("agency_names",  PRESDOC_AGENCY_NAME);
    row.put("cfr_references", null);
    row.put("rin",           null);
    row.put("docket_ids",    null);
  }

  /**
   * Returns the signing date of a presidential document. The dated heading of the instrument
   * ("Proclamation 9594 of April 24, 2017") is read first: every instrument type carries one,
   * and proclamations have no DATE element. The DATE element of the signature block
   * ("Washington, December 26, 2025") covers a document whose heading states no date. A
   * correction notice is not a signed instrument and its heading dates the document it
   * corrects, so it has no signing date.
   */
  private String extractSigningDate(Element presdocu, String documentNumber) {
    if (documentNumber != null && CORRECTION_NUMBER_PATTERN.matcher(documentNumber).find()) {
      return null;
    }
    NodeList instruments = presdocu.getChildNodes();
    for (int i = 0; i < instruments.getLength(); i++) {
      if (!(instruments.item(i) instanceof Element)) {
        continue;
      }
      NodeList parts = instruments.item(i).getChildNodes();
      for (int j = 0; j < parts.getLength(); j++) {
        if (!(parts.item(j) instanceof Element)
            || !DATED_HEADING_TAGS.contains(((Element) parts.item(j)).getTagName())) {
          continue;
        }
        String date = matchDate(DATED_HEADING_PATTERN, parts.item(j).getTextContent());
        if (date != null) {
          return date;
        }
      }
    }
    return matchDate(SIGNATURE_DATE_PATTERN, findFirstTextDeep(presdocu, "DATE"));
  }

  private static String matchDate(Pattern pattern, String text) {
    if (text == null) {
      return null;
    }
    Matcher m = pattern.matcher(text.replaceAll("\\s+", " ").trim());
    if (!m.find()) {
      return null;
    }
    String month = m.group(1).replaceAll("\\.$", "");
    return parseLongDate(month + " " + m.group(2) + " " + m.group(3));
  }

  static String extractDocNumber(String frdocText) {
    if (frdocText == null) {
      return null;
    }
    Matcher m = DOC_NUMBER_PATTERN.matcher(frdocText);
    return m.find() ? m.group() : null;
  }

  // EFFDATE and DATES hold prose (e.g. "This AD is effective February 6, 2024. The Director ...
  // approved ... as of February 6, 2024."), not a bare date. The effective date is the first
  // month-day-year phrase following "effective" / "takes effect" / "goes into effect" within the
  // same sentence. Text naming no such phrase (enforcement windows, comment deadlines, "effective
  // 30 days after publication") yields null: a date lacking that anchor is not an effective date.
  // Document identifiers such as "AD 2019-08-51" are never dates.
  private static final String MONTH_DAY_YEAR =
      "\\b((?:January|February|March|April|May|June|July|August|September|October|November|"
      + "December|Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sept|Sep|Oct|Nov|Dec)\\.?)\\s+(\\d{1,2}),?\\s+(\\d{4})\\b";
  private static final Pattern EFFECTIVE_DATE_PATTERN = Pattern.compile(
      "(?i)(?:\\beffective\\b|\\b(?:takes?|goes?\\s+into|going\\s+into)\\s+effect\\b)"
      + "(?:[^.]|[ap]\\.m\\.){0,60}?" + MONTH_DAY_YEAR);
  private static final Pattern BARE_DATE_PATTERN = Pattern.compile(
      "(?i)^(?:DATES:\\s*)?" + MONTH_DAY_YEAR + "\\.?$");

  static String extractEffectiveDate(String text) {
    if (text == null) {
      return null;
    }
    String normalized = text.replaceAll("\\s+", " ").trim();
    Matcher date = EFFECTIVE_DATE_PATTERN.matcher(normalized);
    if (!date.find()) {
      date = BARE_DATE_PATTERN.matcher(normalized);
      if (!date.find()) {
        return null;
      }
    }
    String month = date.group(1).replaceAll("\\.$", "");
    return parseLongDate(month + " " + date.group(2) + " " + date.group(3));
  }

  // HD is not a dated heading: titles name dates of other events and documents.
  private static final Set<String> DATED_HEADING_TAGS =
      Collections.unmodifiableSet(
          new HashSet<String>(
              java.util.Arrays.asList(
                  "PROC", "EXECORDR", "MEMO", "PRMEMO", "PNOTICE", "DETNO", "ORDER")));
  private static final Pattern DATED_HEADING_PATTERN = Pattern.compile(
      "(?i)^[^,]{0,80}?\\bof\\s+(?:\\d+\\s+of\\s+)?" + MONTH_DAY_YEAR);
  private static final Pattern SIGNATURE_DATE_PATTERN =
      Pattern.compile("(?i)^(?:Washington,\\s*)?" + MONTH_DAY_YEAR);
  private static final Pattern CORRECTION_NUMBER_PATTERN = Pattern.compile("^C\\d*-");

  private static String parseLongDate(String text) {
    if (text == null) {
      return null;
    }
    // Strip trailing punctuation and normalize whitespace
    String cleaned = text.trim().replaceAll("[.,;]$", "").replaceAll("\\s+", " ").trim();
    String[] patterns = {"MMMM d yyyy", "MMMM dd yyyy", "MMM d yyyy", "MMM dd yyyy"};
    for (String pattern : patterns) {
      try {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
        sdf.setLenient(false);
        Date d = sdf.parse(cleaned);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
      } catch (ParseException e) {
        // try next
      }
    }
    return null;
  }

  private String extractDateFromFilename(String filename) {
    Matcher m = FILENAME_DATE_PATTERN.matcher(filename);
    return m.find() ? m.group(1) : null;
  }

  private String findFirstTextDeep(Element root, String tagName) {
    NodeList nodes = root.getElementsByTagName(tagName);
    if (nodes.getLength() > 0) {
      String text = nodes.item(0).getTextContent();
      if (text != null && !text.trim().isEmpty()) {
        return text.trim();
      }
    }
    return null;
  }

  private Element firstChildElement(Element parent, String tagName) {
    if (parent == null) {
      return null;
    }
    NodeList children = parent.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      if (children.item(i) instanceof Element) {
        Element el = (Element) children.item(i);
        if (tagName.equals(el.getTagName())) {
          return el;
        }
      }
    }
    return null;
  }

  private String firstChildText(Element parent, String tagName) {
    Element child = firstChildElement(parent, tagName);
    if (child == null) {
      return null;
    }
    String text = child.getTextContent();
    return (text != null && !text.trim().isEmpty()) ? text.trim() : null;
  }

  private String deepText(Element el) {
    if (el == null) {
      return null;
    }
    String text = el.getTextContent();
    return (text != null && !text.trim().isEmpty()) ? text.trim() : null;
  }

  private String cleanText(String text) {
    if (text == null) {
      return null;
    }
    String cleaned = text.replaceAll("\\s+", " ").trim();
    return cleaned.isEmpty() ? null : cleaned;
  }

  private String toTitleCase(String input) {
    if (input == null || input.isEmpty()) {
      return input;
    }
    StringBuilder sb = new StringBuilder(input.length());
    boolean nextUpper = true;
    for (int i = 0; i < input.length(); i++) {
      char c = input.charAt(i);
      if (Character.isWhitespace(c)) {
        sb.append(c);
        nextUpper = true;
      } else if (nextUpper) {
        sb.append(Character.toUpperCase(c));
        nextUpper = false;
      } else {
        sb.append(Character.toLowerCase(c));
      }
    }
    return sb.toString();
  }

  private String toJsonArray(List<String> items) {
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < items.size(); i++) {
      if (i > 0) {
        sb.append(",");
      }
      sb.append("\"").append(items.get(i).replace("\\", "\\\\").replace("\"", "\\\"")).append("\"");
    }
    sb.append("]");
    return sb.toString();
  }

  private String join(List<String> items, String delimiter) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < items.size(); i++) {
      if (i > 0) {
        sb.append(delimiter);
      }
      sb.append(items.get(i));
    }
    return sb.toString();
  }
}
