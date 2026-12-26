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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Transforms a reginfo.gov EO 12866 review XML file into {@code oira_*} rows.
 *
 * <p>Input is {@code XMLViewFileAction?f=EO_RULES_UNDER_REVIEW.xml} or
 * {@code EO_RULE_COMPLETED_<year|YTD>.xml}: an {@code <OIRA_DATA>} root holding one
 * {@code <REGACT>} per review, each a flat list of child elements. Under-review files omit
 * the concluded-review elements; they stay null in the output.
 *
 * <p>reginfo.gov answers a file name it does not have with an HTML page and HTTP 200, so a
 * body whose root is not {@code OIRA_DATA} is an error, not an empty result.
 */
public class OiraReviewTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(OiraReviewTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** XML element names copied to snake_case columns, in output order. */
  private static final List<String> FIELDS = Arrays.asList(
      "AGENCY_CODE", "RIN", "TITLE", "STAGE", "ECONOMICALLY_SIGNIFICANT", "DATE_RECEIVED",
      "LEGAL_DEADLINE", "DATE_COMPLETED", "DECISION", "DATE_PUBLISHED", "PANDEMIC_RESPONSE",
      "HEALTH_CARE_ACT", "DODD_FRANK_ACT", "INTERNATIONAL_IMPACTS", "UNFUNDED_MANDATES", "MAJOR",
      "HOMELAND_SECURITY", "REGULATORY_FLEXIBILITY_ANALYSIS", "SMALL_ENTITIES_AFFECTED",
      "FEDERALISM_IMPLICATIONS", "TCJA");

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.trim().isEmpty()) {
      throw new IllegalStateException("OIRA review: empty response from " + context.getUrl());
    }
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      DocumentBuilder builder = factory.newDocumentBuilder();
      Document doc = builder.parse(new InputSource(new StringReader(response.trim())));
      Element root = doc.getDocumentElement();
      if (!"OIRA_DATA".equals(root.getTagName())) {
        throw new IllegalStateException("OIRA review: root element is " + root.getTagName()
            + ", expected OIRA_DATA, from " + context.getUrl());
      }

      ArrayNode result = MAPPER.createArrayNode();
      NodeList acts = root.getElementsByTagName("REGACT");
      for (int i = 0; i < acts.getLength(); i++) {
        Element act = (Element) acts.item(i);
        ObjectNode row = MAPPER.createObjectNode();
        for (String field : FIELDS) {
          row.put(field.toLowerCase(java.util.Locale.ROOT), childText(act, field));
        }
        result.add(row);
      }
      LOGGER.info("OIRA review: {} reviews from {}", result.size(), context.getUrl());
      return result.toString();
    } catch (IllegalStateException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("OIRA review: failed to parse " + context.getUrl(), e);
    }
  }

  private static String childText(Element parent, String name) {
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element && name.equals(((Element) n).getTagName())) {
        String text = n.getTextContent().trim();
        return text.isEmpty() ? null : text;
      }
    }
    return null;
  }
}
