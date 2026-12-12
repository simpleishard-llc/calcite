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
package org.apache.calcite.adapter.govdata.cyber.threat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parsing rules of the IC3 annual report transformers, on excerpts in the reports' layout. */
@Tag("unit")
class Ic3TransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** A comparison page with {@code Ransomware} plus enough filler types to be a table. */
  private static String page(String measure, String ransomwareRow) {
    StringBuilder b = new StringBuilder("Three Year Complaint " + measure + " Comparison  \n"
        + "  \nBy Complaint " + measure + "  \nCrime Type 2025 2024 2023 \n");
    for (char c = 'A'; c < 'A' + 20; c++) {
      b.append("Type ").append(c).append(" $1,000 $2,000 $3,000 \n");
    }
    b.append(ransomwareRow).append('\n');
    b.append("* Crime Type or Descriptor was not captured in these years. \n");
    return b.toString();
  }

  @Test void readsOwnYearColumnAndIgnoresTheOver60Table() throws Exception {
    List<String> pages = Arrays.asList(
        page("Count", "BEC 24,768 21,442 21,489 "),
        page("Loss", "BEC $3,046,598,558  $2,770,151,146  $2,946,830,270  "),
        "60+ Complaint Count    \nCrime Type  2025 2024 2023 \nBEC 1,111 2,222 3,333 \n");
    JsonNode rows = MAPPER.readTree(Ic3CrimeTypeTransformer.parse(pages, 2025, 2025, "u"));
    assertEquals(21, rows.size());
    JsonNode bec = rows.get(20);
    assertEquals("Business Email Compromise", bec.get("crime_type").asText());
    assertEquals("BEC", bec.get("crime_type_published").asText());
    assertEquals(24768L, bec.get("complaint_count").asLong());
    assertEquals(3046598558L, bec.get("loss_usd").asLong());
  }

  @Test void readsAPeriodPrintedAsAThousandsSeparator() throws Exception {
    List<String> pages = Arrays.asList(
        page("Count", "Government Impersonation 11,335 12,827 13,873 "),
        page("Loss", "Government Impersonation $142,643.253   $109,938,030   $124,292,606  "));
    JsonNode rows = MAPPER.readTree(Ic3CrimeTypeTransformer.parse(pages, 2025, 2025, "u"));
    assertEquals(142643253L, rows.get(20).get("loss_usd").asLong());
  }

  @Test void omitsACrimeTypeNotCapturedThatYear() throws Exception {
    List<String> pages = Arrays.asList(
        page("Count", "Crimes Against Children * 4,472 2,361 "),
        page("Loss", "Crimes Against Children * $519,424  $2,031,485  "));
    assertEquals(20, MAPPER.readTree(
        Ic3CrimeTypeTransformer.parse(pages, 2025, 2025, "u")).size());
  }

  @Test void readsTheReportYearDescriptorsWithWrappedNames() throws Exception {
    List<String> pages = new ArrayList<String>(Arrays.asList(
        page("Count", "BEC 24,768 21,442 21,489 "),
        page("Loss", "BEC $3,046,598,558  $2,770,151,146  $2,946,830,270  "),
        "2025 Crime Types \n By Complaint Count  \n Crime Type Complaints \n"
            + "Phishing/Spoofing 191,561  Credit Card/Check Fraud 18,774 \n"
            + "Descriptors     \nCryptocurrency 181,565   \nAI Related 22,364  \n"
            + "Crimes Against \nChildren 7,239  \nPlease see Appendix B and C \n",
        "2025 Crime Types, continued \n By Complaint Loss  \n Crime Type Loss \n"
            + "Investment $8,648,617,756 \nDescriptors \nCryptocurrency $11,366,669,732  \n"
            + "AI Related $893,346,472 \nCrimes Against \nChildren $6,694,350 \n"
            + "Please see Appendix B and C \n"));
    JsonNode rows = MAPPER.readTree(Ic3CrimeTypeTransformer.parse(pages, 2025, 2025, "u"));
    assertEquals(24, rows.size());
    assertEquals(false, rows.get(20).get("is_descriptor").asBoolean());
    JsonNode ai = rows.get(22);
    assertEquals("AI Related", ai.get("crime_type").asText());
    assertTrue(ai.get("is_descriptor").asBoolean());
    assertEquals(22364L, ai.get("complaint_count").asLong());
    assertEquals(893346472L, ai.get("loss_usd").asLong());
    assertEquals("Crimes Against Children", rows.get(23).get("crime_type").asText());
    assertEquals(6694350L, rows.get(23).get("loss_usd").asLong());
    // A prior-year column of the same report carries no descriptor figures.
    assertEquals(21, MAPPER.readTree(
        Ic3CrimeTypeTransformer.parse(pages, 2025, 2024, "u")).size());
  }

  @Test void rejectsAFigureThePdfSpacedOutDigitByDigit() {
    List<String> pages = Arrays.asList(
        page("Count", "Advanced Fee 7,097  1 1 , 2 6 4 5,000"),
        page("Loss", "Advanced Fee $1 $2 $3"));
    assertThrows(IllegalStateException.class,
        () -> Ic3CrimeTypeTransformer.parse(pages, 2025, 2024, "u"));
  }

  @Test void mergesTheFourStateTablesAndFlagsDescriptors() {
    StringBuilder html = new StringBuilder(
        "<html><head><title>\n 2025 Alabama IC3 Annual Report\n</title></head><body>");
    String[] captions = {"Crime Type by Victim Count", "Crime Type by Victim Loss",
        "Crime Type by Subject Count", "Crime Type by Subject Loss"};
    for (int i = 0; i < captions.length; i++) {
      html.append("<table class=\"crimetype\"><caption>").append(captions[i])
          .append("</caption><tbody><tr><td>Ransomware</td><td>$1,00").append(i)
          .append("</td><td class=\"spacer\">&nbsp;</td><td>&nbsp;</td></tr>")
          .append("<tr><td colspan=\"4\">&nbsp;</td></tr>")
          .append("<tr><td colspan=\"4\">Descriptors*</td></tr>")
          .append("<tr><td>Cryptocurrency</td><td>7</td></tr></tbody></table>");
    }
    ArrayNode rows = MAPPER.createArrayNode();
    Ic3StateCrimeTypeTransformer.parsePage(html.toString(), 2025, "Alabama", "u", rows);
    assertEquals(2, rows.size());
    assertEquals("AL", rows.get(0).get("state_abbr").asText());
    assertEquals(1000L, rows.get(0).get("victim_count").asLong());
    assertEquals(1003L, rows.get(0).get("subject_loss_usd").asLong());
    assertTrue(rows.get(1).get("is_descriptor").asBoolean());
    assertThrows(IllegalStateException.class, () -> Ic3StateCrimeTypeTransformer.parsePage(
        html.toString(), 2024, "Alabama", "u", MAPPER.createArrayNode()));
  }

  @Test void acceptsAChartTranscriptionOnlyWhenTheFiguresMatch() {
    List<Integer> labels = new ArrayList<Integer>(Arrays.asList(
        3, 1, 6, 14, 11, 10, 17, 27, 35, 22, 38, 23, 57, 62, 81, 50, 111, 68, 138, 196,
        190, 176, 220, 180, 238, 206, 258, 71));
    Collections.sort(labels);
    ArrayNode rows = Ic3CriticalInfrastructureTransformer.chartRows(
        Collections.singletonList(labels), 2024, "u");
    assertEquals(28, rows.size());
    labels.set(0, 2);
    assertThrows(IllegalStateException.class, () -> Ic3CriticalInfrastructureTransformer
        .chartRows(Collections.singletonList(labels), 2024, "u"));
    assertThrows(IllegalStateException.class, () -> Ic3CriticalInfrastructureTransformer
        .chartRows(Collections.singletonList(labels), 2026, "u"));
  }
}
