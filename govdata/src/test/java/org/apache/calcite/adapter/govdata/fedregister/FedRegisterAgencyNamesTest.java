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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import org.w3c.dom.Element;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests agency_names extraction from the daily XML. */
@Tag("unit")
class FedRegisterAgencyNamesTest {

  private static Object agencyNames(String body, String docType) throws Exception {
    String xml = "<FEDREG>" + body + "</FEDREG>";
    Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))
        .getDocumentElement();
    List<Map<String, Object>> rows =
        FedRegisterBulkXmlDataProvider.parseDocuments(root, "2016-03-02");
    assertEquals(1, rows.size());
    assertEquals(docType, rows.get(0).get("doc_type"));
    return rows.get(0).get("agency_names");
  }

  @Test void testSubAgencyFollowsItsAgency() throws Exception {
    assertEquals("Department Of Commerce, Bureau Of Industry And Security",
        agencyNames("<RULES><RULE><PREAMB><AGENCY TYPE=\"F\">DEPARTMENT OF COMMERCE</AGENCY>"
            + "<SUBAGY>Bureau of Industry and Security</SUBAGY><SUBJECT>Rule</SUBJECT></PREAMB>"
            + "<FRDOC>[FR Doc. 2016-04000 Filed 3-1-16; 8:45 am]</FRDOC></RULE></RULES>",
            "RULE"));
  }

  @Test void testPresidentialDocumentIsExecutiveOfficeOfThePresident() throws Exception {
    assertEquals("Executive Office Of The President",
        agencyNames("<PRESDOCS><PRESDOCU><EXECORD><HD>Title</HD></EXECORD>"
            + "<FRDOC>[FR Doc. 2016-04001 Filed 3-1-16; 8:45 am]</FRDOC></PRESDOCU></PRESDOCS>",
            "PRESDOC"));
  }

  @Test void testSubAgencyHoldingADocketIsNotAnAgency() throws Exception {
    assertEquals("Securities And Exchange Commission",
        agencyNames("<NOTICES><NOTICE><PREAMB><AGENCY TYPE=\"N\">SECURITIES AND EXCHANGE "
            + "COMMISSION</AGENCY><SUBAGY>Release No. 34-105334; File No. SR-NYSEAMER-2026-17]"
            + "</SUBAGY><SUBJECT>Notice</SUBJECT></PREAMB>"
            + "<FRDOC>[FR Doc. 2016-04002 Filed 3-1-16; 8:45 am]</FRDOC></NOTICE></NOTICES>",
            "NOTICE"));
  }
}
