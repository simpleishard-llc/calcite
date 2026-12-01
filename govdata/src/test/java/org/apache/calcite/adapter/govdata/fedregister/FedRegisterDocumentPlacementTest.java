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
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The metadata and text parsers must find the same documents wherever GPO places them in a daily
 * XML file.
 */
@Tag("unit")
class FedRegisterDocumentPlacementTest {

  private static String presDoc(String number) {
    return "<PRESDOCU><PRMEMO><HD>Memorandum</HD><P>SUMMARY of nothing.</P>"
        + "<FRDOC>[FR Doc. " + number + " Filed 1-2-25; 8:45 am]</FRDOC></PRMEMO></PRESDOCU>";
  }

  private static final String XML = "<FEDREG>"
      // wrapper that precedes any container
      + "<PRESDOC>" + presDoc("2025-00001") + "</PRESDOC>"
      + "<PRESDOCS>" + presDoc("2025-00002") + "</PRESDOCS>"
      + "<RULES><RULE><SUPLINF><HD>SUPPLEMENTARY INFORMATION:</HD>"
      + "<P>Supplementary Information: body.</P></SUPLINF>"
      + "<FRDOC>[FR Doc. 2025-00003 Filed 1-2-25; 8:45 am]</FRDOC></RULE></RULES>"
      // wrapper that follows a container of another type
      + "<PRESDOC>" + presDoc("2025-00004") + "</PRESDOC>"
      + "<NEWPART><PRESDOC>" + presDoc("2025-00005") + "</PRESDOC></NEWPART>"
      + "<RULE><FRDOC>[FR Doc. 2025-00006 Filed 1-2-25; 8:45 am]</FRDOC></RULE>"
      + "</FEDREG>";

  private static final List<String> NUMBERS = Arrays.asList("2025-00001", "2025-00002",
      "2025-00003", "2025-00004", "2025-00005", "2025-00006");

  @Test void testBothParsersFindEveryDocument(@TempDir File dir) throws Exception {
    File f = new File(dir, "FR-2025-01-02.xml");
    Files.write(f.toPath(), XML.getBytes(StandardCharsets.UTF_8));

    Deque<Map<String, Object>> text = new ArrayDeque<Map<String, Object>>();
    FedRegisterDocumentTextDataProvider.parseDailyFile(f, text, new HashSet<String>());
    List<Object> textNumbers = new ArrayList<Object>();
    for (Map<String, Object> row : text) {
      textNumbers.add(row.get("document_number"));
    }
    assertEquals(NUMBERS, textNumbers);

    List<Map<String, Object>> documents = FedRegisterBulkXmlDataProvider.parseDocuments(
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getDocumentElement(),
        "2025-01-02");
    List<Object> documentNumbers = new ArrayList<Object>();
    for (Map<String, Object> row : documents) {
      documentNumbers.add(row.get("document_number"));
    }
    assertEquals(NUMBERS, documentNumbers);
    assertEquals("PRESDOC", documents.get(0).get("doc_type"));
    assertEquals("RULE", documents.get(5).get("doc_type"));
  }

  @Test void testRepeatedSectionLabelIsRemoved(@TempDir File dir) throws Exception {
    File f = new File(dir, "FR-2025-01-02.xml");
    Files.write(f.toPath(), XML.getBytes(StandardCharsets.UTF_8));
    Deque<Map<String, Object>> text = new ArrayDeque<Map<String, Object>>();
    FedRegisterDocumentTextDataProvider.parseDailyFile(f, text, new HashSet<String>());
    for (Map<String, Object> row : text) {
      if ("2025-00003".equals(row.get("document_number"))) {
        assertEquals("body.", row.get("body_text"));
        return;
      }
    }
    throw new AssertionError("2025-00003 not extracted");
  }
}
