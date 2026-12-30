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

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * DataProvider for {@code statutes_at_large}: the text of every act, public law and private law
 * printed in the United States Statutes at Large, from GovInfo's USLM XML bulk data.
 *
 * <p>The {@code volume} dimension is the Statutes at Large volume. Each volume is one XML file,
 * {@code https://www.govinfo.gov/bulkdata/STATUTE/<volume>/STATUTE-<volume>.xml}, in which every
 * law is a {@code pLaw} element carrying its metadata and its text. The file is streamed, so one
 * law at a time is held. Concurrent resolutions, proclamations, treaties and the volume's tables
 * are other element types and are not rows. A law's citation is GovInfo's own; in some volumes it
 * names another volume or page than the one the law is printed in, so the row records whether
 * the citation's volume is the file's.
 */
public class StatutesAtLargeProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(StatutesAtLargeProvider.class);

  static final String TABLE = "statutes_at_large";

  static final String VOLUME_URL =
      "https://www.govinfo.gov/bulkdata/STATUTE/%d/STATUTE-%d.xml";

  /**
   * Volumes 7 and 8 hold only treaties (Indian treaties, and treaties with foreign nations); they
   * contain no law, so reading no {@code pLaw} from them is the correct result.
   */
  private static final Set<Integer> TREATY_ONLY_VOLUMES =
      new HashSet<Integer>(Arrays.asList(Integer.valueOf(7), Integer.valueOf(8)));

  private static final Pattern STAT_VOLUME = Pattern.compile("^\\[?(\\d+)A? Stat\\.");

  private static final Pattern STAT_PAGE = Pattern.compile("Stat\\. ([A-Za-z]?\\d+)");

  private static final SupremeCourtSite SITE =
      new SupremeCourtSite(1000L, new long[] {5000L, 15000L, 45000L, 90000L});

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("StatutesAtLargeProvider does not serve table '"
          + config.getName() + "'");
    }
    String volumeValue = variables.get("volume");
    if (volumeValue == null || volumeValue.isEmpty()) {
      throw new IOException(TABLE + ": the 'volume' dimension is required");
    }
    int volume = Integer.parseInt(volumeValue);
    String url = String.format(VOLUME_URL, volume, volume);
    File xml = StagingDirectory.newTempFile("statute-" + volume + "-", ".xml");
    try {
      SITE.download(url, xml);
      List<Map<String, Object>> rows = parse(xml, volume, url);
      LOGGER.info("{}: volume {} has {} laws", TABLE, volume, rows.size());
      return rows.iterator();
    } finally {
      Files.deleteIfExists(xml.toPath()); // local temp download
    }
  }

  /** Reads every {@code pLaw} of a volume file into rows. */
  static List<Map<String, Object>> parse(File xml, int volume, String url) throws IOException {
    XMLInputFactory factory = XMLInputFactory.newInstance();
    factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
    factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<Map<String, Object>> seen = new HashSet<Map<String, Object>>();
    try (InputStream in = new BufferedInputStream(new FileInputStream(xml), 1 << 16)) { // local temp file
      XMLStreamReader r = factory.createXMLStreamReader(in);
      try {
        while (r.hasNext()) {
          if (r.next() == XMLStreamConstants.START_ELEMENT
              && "pLaw".equals(r.getLocalName())) {
            Map<String, Object> row = readLaw(r, volume, url);
            // GovInfo repeats a few laws verbatim within a volume; one row each
            if (seen.add(row)) {
              rows.add(row);
            }
          }
        }
      } finally {
        r.close();
      }
    } catch (XMLStreamException e) {
      throw new IOException(url + ": " + e.getMessage(), e);
    }
    if (rows.isEmpty() && !TREATY_ONLY_VOLUMES.contains(Integer.valueOf(volume))) {
      throw new IOException(url + " has no pLaw elements");
    }
    return rows;
  }

  /** Reads one {@code pLaw}; the reader is on its start tag and ends on its end tag. */
  private static Map<String, Object> readLaw(XMLStreamReader r, int volume, String url)
      throws XMLStreamException, IOException {
    String title = null;
    String docType = null;
    String docNumber = null;
    String statCitation = null;
    String lawCitation = null;
    String approved = null;
    String congress = null;
    String session = null;
    String publicPrivate = null;
    String officialTitle = null;
    String billReference = null;
    StringBuilder text = new StringBuilder();

    int depth = 1;
    boolean inMeta = false;
    boolean inMain = false;
    boolean inLongTitle = false;
    int skipDepth = 0;   // depth at which a skipped subtree (sidenote, page) began, 0 when none
    String metaElement = null;
    StringBuilder metaText = new StringBuilder();
    StringBuilder titleText = null;
    StringBuilder refText = null;
    boolean refIsBill = false;
    boolean refInLongTitle = false;

    while (r.hasNext() && depth > 0) {
      int event = r.next();
      if (event == XMLStreamConstants.START_ELEMENT) {
        depth++;
        String name = r.getLocalName();
        if (depth == 2 && "meta".equals(name)) {
          inMeta = true;
        } else if (depth == 2 && "main".equals(name)) {
          inMain = true;
        } else if (inMeta && depth == 3) {
          metaElement = name;
          metaText.setLength(0);
        } else if (inMain) {
          if ("longTitle".equals(name)) {
            inLongTitle = true;
          } else if ("officialTitle".equals(name) && inLongTitle && officialTitle == null) {
            titleText = new StringBuilder();
          } else if ("page".equals(name)) {
            if (skipDepth == 0) {
              skipDepth = depth;
            }
          } else if ("sidenote".equals(name)) {
            if (skipDepth == 0) {
              skipDepth = depth;
            }
          } else if ("ref".equals(name) && inLongTitle && billReference == null) {
            String href = r.getAttributeValue(null, "href");
            if (href != null && href.startsWith("/us/bill/")) {
              refText = new StringBuilder();
              refInLongTitle = true;
            }
          }
          if (skipDepth == 0 && text.length() > 0 && isBlock(name)) {
            text.append('\n');
          }
        }
      } else if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA
          || event == XMLStreamConstants.SPACE) {
        String chars = r.getText();
        if (inMeta && metaElement != null) {
          metaText.append(chars);
        } else if (inMain) {
          if (skipDepth == 0) {
            text.append(chars);
          }
          if (titleText != null) {
            titleText.append(chars);
          }
          if (refText != null && refInLongTitle) {
            refText.append(chars);
          }
        }
      } else if (event == XMLStreamConstants.END_ELEMENT) {
        String name = r.getLocalName();
        if (inMeta && depth == 3) {
          String value = collapse(metaText.toString());
          if ("dc:title".equals(name) || "title".equals(name)) {
            title = value;
          } else if ("type".equals(name)) {
            docType = value;
          } else if ("docNumber".equals(name)) {
            docNumber = value;
          } else if ("citableAs".equals(name)) {
            if (value.isEmpty()) {
              // GovInfo prints an empty second citation for laws not yet paginated
            } else if (value.contains(" Stat. ")) {
              statCitation = value;
            } else {
              lawCitation = value;
            }
          } else if ("approvedDate".equals(name) || "date".equals(name)) {
            approved = value;
          } else if ("congress".equals(name)) {
            congress = value;
          } else if ("session".equals(name)) {
            session = value;
          } else if ("publicPrivate".equals(name)) {
            publicPrivate = value;
          }
          metaElement = null;
        }
        if (inMain) {
          if (skipDepth == depth) {
            skipDepth = 0;
          }
          if ("officialTitle".equals(name) && titleText != null) {
            officialTitle = collapse(titleText.toString());
            titleText = null;
          } else if ("ref".equals(name) && refText != null) {
            billReference = collapse(refText.toString());
            refText = null;
            refInLongTitle = false;
          } else if ("longTitle".equals(name)) {
            inLongTitle = false;
          }
        }
        if (depth == 2 && "meta".equals(name)) {
          inMeta = false;
        } else if (depth == 2 && "main".equals(name)) {
          inMain = false;
        }
        depth--;
      }
    }

    String startPage = null;
    Boolean citationInVolume = null;
    if (statCitation != null) {
      // GovInfo's citation is kept verbatim, including its typos ("2 Stat. 329.",
      // "4 Stat. 254s", "[88 Stat. 85]", "68 Stat. A")
      Matcher v = STAT_VOLUME.matcher(statCitation);
      if (v.find()) {
        citationInVolume = Boolean.valueOf(Integer.parseInt(v.group(1)) == volume);
      }
      Matcher m = STAT_PAGE.matcher(statCitation);
      if (m.find()) {
        startPage = m.group(1);
      }
    }

    Map<String, Object> row = new LinkedHashMap<String, Object>();
    if (statCitation != null) {
      row.put("stat_citation", statCitation);
      if (startPage != null) {
        row.put("stat_page", startPage);
      }
      if (citationInVolume != null) {
        row.put("citation_in_volume", citationInVolume);
      }
    }
    row.put("document_type", docType);
    if (docNumber != null && !docNumber.isEmpty()) {
      row.put("document_number", docNumber);
    }
    row.put("public_private", publicPrivate);
    if (lawCitation != null) {
      row.put("law_citation", lawCitation);
    }
    row.put("title", title);
    if (officialTitle != null && !officialTitle.isEmpty()) {
      row.put("official_title", officialTitle);
    }
    if (approved != null && !approved.isEmpty()) {
      row.put("approved_date", approved);
    }
    if (congress != null && !congress.isEmpty()) {
      row.put("congress", Integer.valueOf(Integer.parseInt(congress)));
    }
    if (session != null && !session.isEmpty()) {
      row.put("session", Integer.valueOf(Integer.parseInt(session)));
    }
    if (billReference != null && !billReference.isEmpty()) {
      row.put("bill_reference", billReference);
    }
    row.put("source_url", url);
    row.put("law_text", cleanText(text.toString()));
    return row;
  }

  private static boolean isBlock(String name) {
    return "p".equals(name) || "section".equals(name) || "subsection".equals(name)
        || "paragraph".equals(name) || "subparagraph".equals(name) || "recital".equals(name)
        || "heading".equals(name) || "resolvingClause".equals(name) || "tr".equals(name)
        || "longTitle".equals(name) || "action".equals(name) || "chapeau".equals(name)
        || "proviso".equals(name) || "clause".equals(name) || "subclause".equals(name);
  }

  private static String collapse(String s) {
    return s.replaceAll("\\s+", " ").trim();
  }

  /** Collapses runs of blanks inside lines and runs of blank lines between them. */
  private static String cleanText(String s) {
    String t = s.replaceAll("[ \\t\\u00A0]+", " ").replaceAll(" ?\\n ?", "\n")
        .replaceAll("\\n{2,}", "\n");
    return t.trim();
  }
}
