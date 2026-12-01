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
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests signing_date extraction from presidential documents in the daily XML. */
@Tag("unit")
class FedRegisterSigningDateTest {

  private static Object signingDate(String instrument, String documentNumber) throws Exception {
    String xml = "<FEDREG><PRESDOCS><PRESDOCU>" + instrument.replace("</END>",
        "<FRDOC>[FR Doc. " + documentNumber + " Filed 1-13-26; 8:45 am]</FRDOC>")
        + "</PRESDOCU></PRESDOCS></FEDREG>";
    Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))
        .getDocumentElement();
    List<Map<String, Object>> rows =
        FedRegisterBulkXmlDataProvider.parseDocuments(root, "2026-01-14");
    assertEquals(1, rows.size());
    return rows.get(0).get("signing_date");
  }

  @Test void testProclamationHeadingWithoutDateElement() throws Exception {
    assertEquals("2017-04-24",
        signingDate("<PROCLA><PROC>Proclamation 9594 of April 24, 2017</PROC>"
            + "<HD>Days of Remembrance, 2017</HD><PROC>A Proclamation</PROC></END></PROCLA>",
            "2017-08817"));
  }

  @Test void testSignatureDateWithPlacePrefix() throws Exception {
    assertEquals("2025-12-26",
        signingDate("<PRMEMO><DATE>Washington, December 26, 2025</DATE></END></PRMEMO>",
            "2026-00698"));
    assertEquals("2010-01-20",
        signingDate("<DETERM><DATE>WASHINGTON, January 20, 2010</DATE></END></DETERM>",
            "2010-2000"));
  }

  @Test void testSignatureDateWithoutPlaceOrHeading() throws Exception {
    assertEquals("2024-12-30",
        signingDate("<EXECORD><DATE>December 30, 2024.</DATE></END></EXECORD>", "2025-00001"));
  }

  @Test void testHeadingPrecedesSignatureDate() throws Exception {
    assertEquals("2012-06-14",
        signingDate("<PRNOTICE><PNOTICE>Notice of June 14, 2012</PNOTICE>"
            + "<DATE>July 17, 2012.</DATE></END></PRNOTICE>", "2012-17703"));
  }

  @Test void testTitleDateIsNotTheSigningDate() throws Exception {
    assertNull(
        signingDate("<PROCLA><PROC>Proclamation</PROC>"
            + "<HD>Amendment to Proclamation of May 24, 2020</HD></END></PROCLA>",
            "2020-12345"));
  }

  @Test void testCorrectionNoticeHasNoSigningDate() throws Exception {
    assertNull(
        signingDate("<EXECORD><EXECORDR>Proclamation 8485 of March 24, 2010</EXECORDR>"
            + "<DATE> </DATE></END></EXECORD>", "C1-2010-7240"));
  }
}
