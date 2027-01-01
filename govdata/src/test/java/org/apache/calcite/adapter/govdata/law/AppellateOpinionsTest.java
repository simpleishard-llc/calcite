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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@code appellate_opinions}; the XML mirrors the shape of GovInfo's package MODS
 * for a USCOURTS appellate docket with two documents.
 */
@Tag("unit")
class AppellateOpinionsTest {

  private static final String MODS =
      "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
          + "<mods xmlns=\"http://www.loc.gov/mods/v3\" version=\"3.3\">"
          + "<extension><courtType>Appellate</courtType><courtCode>ca9</courtCode>"
          + "<courtCircuit>9th</courtCircuit><caseNumber>09-70236</caseNumber>"
          + "<party fullName=\"Public Power Council\" role=\"Petitioner\"></party>"
          + "<party fullName=\"Bonneville Power Administration\"></party></extension>"
          + "<titleInfo><title>Public Power Council v. BPA, et al</title>"
          + "<partNumber>09-70236</partNumber></titleInfo>"
          + "<relatedItem type=\"constituent\" ID=\"id-USCOURTS-ca9-09-70236-0\">"
          + "<titleInfo><title>Other title</title><subTitle>FILED OPINION</subTitle></titleInfo>"
          + "<relatedItem type=\"otherFormat\"></relatedItem></relatedItem>"
          + "<relatedItem type=\"constituent\" ID=\"id-USCOURTS-ca9-09-70236-1\">"
          + "<titleInfo><title>Other title</title></titleInfo></relatedItem></mods>";

  private static UsCourtsModsParser.CaseRecord parse(String xml) throws IOException {
    return UsCourtsModsParser.parse(
        new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
  }

  private static AppellateOpinionsProvider.Listed listed(String json) throws IOException {
    return new AppellateOpinionsProvider.Listed(new ObjectMapper().readTree(json));
  }

  @Test void testCaseFieldsAndDocketText() throws IOException {
    UsCourtsModsParser.CaseRecord mods = parse(MODS);
    assertEquals("ca9", mods.caseFields.get("court_code"));
    assertEquals("9th", mods.caseFields.get("circuit"));
    assertEquals("09-70236", mods.caseFields.get("case_number"));
    assertEquals("Public Power Council v. BPA, et al", mods.caseFields.get("case_title"));
    assertFalse(mods.caseFields.containsKey("nature_of_suit"));
    assertEquals(
        Arrays.asList("Public Power Council (Petitioner)", "Bonneville Power Administration"),
        mods.caseFields.get("parties"));
    assertEquals("FILED OPINION", mods.docketText("USCOURTS-ca9-09-70236-0"));
    assertNull(mods.docketText("USCOURTS-ca9-09-70236-1"));
  }

  @Test void testUnlistedDocumentFails() throws IOException {
    UsCourtsModsParser.CaseRecord mods = parse(MODS);
    assertThrows(IOException.class, () -> mods.docketText("USCOURTS-ca9-09-70236-2"));
  }

  @Test void testMissingCourtCodeFails() {
    assertThrows(IOException.class,
        () -> parse(MODS.replace("<courtCode>ca9</courtCode>", "")));
  }

  @Test void testRow() throws IOException {
    AppellateOpinionsProvider.Listed document = listed("{\"packageId\":\"USCOURTS-ca9-09-70236\","
        + "\"granuleId\":\"USCOURTS-ca9-09-70236-0\",\"dateIssued\":\"2009-08-28\","
        + "\"governmentAuthor\":[\"United States Court of Appeals for the Ninth Circuit\"],"
        + "\"dateIngested\":\"2013-07-09\"}");
    Map<String, Object> row = AppellateOpinionsProvider.row(YearMonth.of(2009, 8), document,
        parse(MODS), "https://example/x.pdf", 3, "  \n ");
    assertEquals(2009, row.get("year"));
    assertEquals(8, row.get("month"));
    assertEquals("2009-08-28", row.get("decision_date"));
    assertEquals("United States Court of Appeals for the Ninth Circuit", row.get("court_name"));
    assertEquals("FILED OPINION", row.get("docket_text"));
    assertNull(row.get("opinion_text"), "a PDF with no text layer has no opinion_text");
  }

  @Test void testRowOfDocumentWithoutPdf() throws IOException {
    AppellateOpinionsProvider.Listed document = listed("{\"packageId\":\"USCOURTS-ca9-09-70236\","
        + "\"granuleId\":\"USCOURTS-ca9-09-70236-0\",\"dateIssued\":\"2009-08-28\"}");
    Map<String, Object> row = AppellateOpinionsProvider.row(YearMonth.of(2009, 8), document,
        parse(MODS), null, null, "");
    assertEquals("FILED OPINION", row.get("docket_text"));
    assertNull(row.get("pdf_url"));
    assertNull(row.get("page_count"));
    assertNull(row.get("opinion_text"));
  }

  @Test void testOnlyTheMissingResourceAnswerMeansNoPdf() throws IOException {
    ObjectMapper json = new ObjectMapper();
    assertTrue(AppellateOpinionsProvider.saysNoSuchResource(
        json.readTree("{\"message\":\"The requested resource does not exist.\"}")));
    assertFalse(AppellateOpinionsProvider.saysNoSuchResource(json.readTree(
        "{\"message\":\"Oops, Something went wrong, Please contact govinfo team\"}")));
    assertFalse(AppellateOpinionsProvider.saysNoSuchResource(json.readTree("{}")));
  }

  @Test void testSearchResultWithoutDateFails() {
    assertThrows(IOException.class,
        () -> listed("{\"packageId\":\"p\",\"granuleId\":\"p-0\"}"));
  }

  @Test void testQueryCoversTheWholeMonth() {
    assertEquals("collection:USCOURTS AND courttype:Appellate AND "
        + "publishdate:range(2024-02-01,2024-02-29)",
        AppellateOpinionsProvider.query(YearMonth.of(2024, 2)));
  }
}
