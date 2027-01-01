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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aggregation of a trimmed Individual Offender CSV (same header style as the real file). */
@Tag("unit")
class UsscSentencingCountsTransformerTest {

  private static final String HEADER =
      "\"POOFFICE\",\"CITIZEN\",\"DISTRICT\",\"DRUGTYP1\",\"OFFGUIDE\",\"OFFTYPE2\",\"PRISDUM\","
      + "\"SENTTCAP\",\"NOTE\"\n";

  private static java.io.InputStream zip(String csv) throws IOException {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    ZipOutputStream z = new ZipOutputStream(bos);
    z.putNextEntry(new ZipEntry("opafy24nid.sas"));
    z.write("layout".getBytes(StandardCharsets.UTF_8));
    z.closeEntry();
    z.putNextEntry(new ZipEntry("opafy24nid.csv"));
    z.write(csv.getBytes(StandardCharsets.ISO_8859_1));
    z.closeEntry();
    z.close();
    return new ByteArrayInputStream(bos.toByteArray());
  }

  private static List<Map<String, Object>> run(String csv, int year) throws IOException {
    return new UsscSentencingCountsTransformer().aggregate(zip(csv), year, "u");
  }

  @Test void aggregatesCountsAndMeans() throws IOException {
    String csv = HEADER
        + "\"1\",1,42,19,10,10,1,60,\"a, \"\"b\"\"\n\nc\"\n"
        + "\"1\",1,42,19,10,10,1,120,x\n"
        + "\"1\",1,42,19,10,10,0,,x\n"
        + "\"1\",3,70,,17,27,1,12.03,x\n";
    List<Map<String, Object>> rows = run(csv, 2024);
    assertEquals(2, rows.size());
    Map<String, Object> drug = rows.get(0);
    assertEquals(2024, drug.get("year"));
    assertEquals("OFFGUIDE", drug.get("offense_scheme"));
    assertEquals("Drug Trafficking", drug.get("offense"));
    assertEquals(19, drug.get("drug_code"));
    assertEquals("Methamphetamine Actual", drug.get("drug_type"));
    assertEquals("U.S. Citizen", drug.get("citizenship"));
    assertEquals("Texas West", drug.get("district"));
    assertEquals(3L, drug.get("cases"));
    assertEquals(2L, drug.get("prison_cases"));
    assertEquals(90.0, drug.get("mean_prison_months"));
    Map<String, Object> imm = rows.get(1);
    assertEquals("Immigration", imm.get("offense"));
    assertNull(imm.get("drug_code"));
    assertNull(imm.get("drug_type"));
    assertEquals("Illegal Alien", imm.get("citizenship"));
    assertEquals(12.03, imm.get("mean_prison_months"));
  }

  @Test void usesOfftype2BeforeFy2018() throws IOException {
    String csv = HEADER.replace("SENTTCAP", "SENTTOT") + "\"1\",1,42,19,10,27,1,12,x\n";
    List<Map<String, Object>> rows = run(csv, 2017);
    assertEquals("OFFTYPE2", rows.get(0).get("offense_scheme"));
    assertEquals("Immigration", rows.get(0).get("offense"));
  }

  @Test void usesSenttotCappedAtLifeBeforeFy2018() throws IOException {
    String csv = "\"CITIZEN\",\"DISTRICT\",\"DRUGTYP1\",\"OFFTYPE2\",\"PRISDUM\",\"SENTTOT\"\n"
        + "1,42,19,10,1,100\n1,42,19,10,1,4200\n";
    Map<String, Object> row = run(csv, 2017).get(0);
    assertEquals(285.0, row.get("mean_prison_months"));
  }

  @Test void rejectsUnknownCodeAndMissingColumn() {
    assertThrows(IllegalStateException.class,
        () -> run(HEADER + "\"1\",1,42,19,99,10,1,12,x\n", 2024));
    assertThrows(IllegalStateException.class,
        () -> run("\"CITIZEN\",\"DISTRICT\"\n1,42\n", 2024));
  }

  @Test void prisonCaseWithoutTermIsCountedButNotAveraged() throws IOException {
    Map<String, Object> row =
        run(HEADER + "\"1\",1,42,19,10,10,1,60,x\n\"1\",1,42,19,10,10,1,,x\n", 2024).get(0);
    assertEquals(2L, row.get("prison_cases"));
    assertEquals(60.0, row.get("mean_prison_months"));
  }

  @Test void blankPrisonStatusIsCountedAsUnknown() throws IOException {
    Map<String, Object> row =
        run(HEADER + "\"1\",1,42,19,10,10,,60,x\n\"1\",1,42,19,10,10,1,60,x\n", 2024).get(0);
    assertEquals(2L, row.get("cases"));
    assertEquals(1L, row.get("prison_cases"));
    assertEquals(1L, row.get("unknown_prison_cases"));
    assertEquals(60.0, row.get("mean_prison_months"));
  }

  @Test void aFiscalYearMayBeUnpublishedUntilTheEndOfTheFollowingYear() {
    try {
      PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 1));
      assertTrue(UsscSentencingCountsTransformer.mayBeUnpublished(2026));
      assertTrue(UsscSentencingCountsTransformer.mayBeUnpublished(2027));
      assertFalse(UsscSentencingCountsTransformer.mayBeUnpublished(2025));
      PipelineClock.setOverrideForTest(LocalDate.of(2028, 1, 1));
      assertFalse(UsscSentencingCountsTransformer.mayBeUnpublished(2026));
    } finally {
      PipelineClock.clearOverride();
    }
  }
}
