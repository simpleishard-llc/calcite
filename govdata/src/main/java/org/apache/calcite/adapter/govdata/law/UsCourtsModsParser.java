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

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Reads the package MODS record of a GovInfo USCOURTS package. A package is one case docket; its
 * top-level {@code extension} elements describe the case, and each {@code relatedItem} of type
 * {@code constituent} describes one document (granule) filed in it.
 */
final class UsCourtsModsParser {

  private static final String CONSTITUENT_ID_PREFIX = "id-";

  private UsCourtsModsParser() {
  }

  /** The case-level fields of one package, and the docket text of each of its documents. */
  static final class CaseRecord {
    final Map<String, Object> caseFields;
    private final Map<String, String> docketTexts;

    CaseRecord(Map<String, Object> caseFields, Map<String, String> docketTexts) {
      this.caseFields = caseFields;
      this.docketTexts = docketTexts;
    }

    /**
     * The docket entry text of one document, or null when the record gives the document none.
     * A document the record does not list at all is an error: its metadata would be unknown.
     */
    String docketText(String granuleId) throws IOException {
      if (!docketTexts.containsKey(granuleId)) {
        throw new IOException("MODS record does not list document " + granuleId);
      }
      return docketTexts.get(granuleId);
    }
  }

  static CaseRecord parse(InputStream in) throws IOException {
    Element root = document(in).getDocumentElement();
    Map<String, Object> fields = new LinkedHashMap<String, Object>();
    Map<String, String> docketTexts = new LinkedHashMap<String, String>();
    List<String> parties = new ArrayList<String>();
    for (Element child : children(root, null)) {
      String name = child.getLocalName();
      if ("extension".equals(name)) {
        for (Element field : children(child, null)) {
          String key = field.getLocalName();
          if ("courtCode".equals(key)) {
            put(fields, "court_code", field.getTextContent());
          } else if ("courtCircuit".equals(key)) {
            put(fields, "circuit", field.getTextContent());
          } else if ("caseNumber".equals(key)) {
            put(fields, "case_number", field.getTextContent());
          } else if ("natureSuitCode".equals(key)) {
            put(fields, "nature_of_suit_code", field.getTextContent());
          } else if ("natureSuit".equals(key)) {
            put(fields, "nature_of_suit", field.getTextContent());
          } else if ("party".equals(key)) {
            String fullName = field.getAttribute("fullName").trim();
            String role = field.getAttribute("role").trim();
            if (!fullName.isEmpty()) {
              parties.add(role.isEmpty() ? fullName : fullName + " (" + role + ")");
            }
          }
        }
      } else if ("titleInfo".equals(name) && !fields.containsKey("case_title")) {
        for (Element title : children(child, "title")) {
          put(fields, "case_title", title.getTextContent());
        }
      } else if ("relatedItem".equals(name)
          && "constituent".equals(child.getAttribute("type"))) {
        String id = child.getAttribute("ID");
        if (!id.startsWith(CONSTITUENT_ID_PREFIX)) {
          throw new IOException("Unexpected MODS constituent ID: '" + id + "'");
        }
        String docketText = null;
        for (Element titleInfo : children(child, "titleInfo")) {
          for (Element subTitle : children(titleInfo, "subTitle")) {
            String text = subTitle.getTextContent().trim();
            docketText = text.isEmpty() ? null : text;
          }
        }
        docketTexts.put(id.substring(CONSTITUENT_ID_PREFIX.length()), docketText);
      }
    }
    if (!parties.isEmpty()) {
      fields.put("parties", parties);
    }
    for (String required : new String[] {"court_code", "case_number", "case_title"}) {
      if (!fields.containsKey(required)) {
        throw new IOException("MODS record has no " + required);
      }
    }
    return new CaseRecord(fields, docketTexts);
  }

  private static void put(Map<String, Object> fields, String key, String value) {
    String text = value.trim();
    if (!text.isEmpty()) {
      fields.put(key, text);
    }
  }

  /** The child elements of a parent, all of them or those with the given local name. */
  private static List<Element> children(Element parent, String localName) {
    List<Element> out = new ArrayList<Element>();
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element && (localName == null || localName.equals(n.getLocalName()))) {
        out.add((Element) n);
      }
    }
    return out;
  }

  private static Document document(InputStream in) throws IOException {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      return factory.newDocumentBuilder().parse(in);
    } catch (ParserConfigurationException | SAXException e) {
      throw new IOException("Unreadable MODS record", e);
    }
  }
}
