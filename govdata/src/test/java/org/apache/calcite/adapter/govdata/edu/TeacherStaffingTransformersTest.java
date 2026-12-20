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
package org.apache.calcite.adapter.govdata.edu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the row shaping of {@link TeacherShortageAreasTransformer} and the SPP month parsing. */
@Tag("unit")
class TeacherStaffingTransformersTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Two rows in the shape tsa.ed.gov returns (verified live 2026-12-20). */
  private static final String TSA =
      "{\"dataModelList\":[{\"tsa_data_id\":30935,\"county_id\":0,\"countyName\":\"-\","
      + "\"school_district\":\"-\",\"geographic_region\":\"Statewide\",\"subject_matter_id\":16,"
      + "\"subjectMatterName\":\"Special Education\",\"discipline_id\":96,"
      + "\"disciplineName\":\"Cross Categorical\",\"ftE_count\":268.0,\"ftE_percent\":0.98,"
      + "\"schoolYear\":\"2024_2025\",\"states\":\"NM\",\"stateName\":\"New Mexico\","
      + "\"gradesIndicator\":\"Pre-K, K, 1 \",\"ageIndicator\":\"Age above 5\","
      + "\"critical_ind\":\"1\"},"
      + "{\"tsa_data_id\":39140,\"county_id\":0,\"countyName\":\"-\",\"school_district\":\"-\","
      + "\"geographic_region\":\"-\",\"subject_matter_id\":13,\"subjectMatterName\":\"Mathematics\","
      + "\"discipline_id\":0,\"disciplineName\":\"-\",\"ftE_count\":null,\"ftE_percent\":null,"
      + "\"states\":\"MS\",\"stateName\":\"Mississippi\",\"gradesIndicator\":\"-\","
      + "\"ageIndicator\":\"-\",\"critical_ind\":\"0\"}]}";

  @Test void tsaRowsCarryStateSubjectAndNullDashes() throws Exception {
    JsonNode rows = MAPPER.readTree(TeacherShortageAreasTransformer.toRows(TSA, "2024_2025"));
    assertEquals(2, rows.size());
    JsonNode nm = rows.get(0);
    assertEquals("NM", nm.get("state").asText());
    assertEquals("2024_2025", nm.get("school_year").asText());
    assertEquals("Special Education", nm.get("subject_matter_name").asText());
    assertEquals(268.0, nm.get("fte_count").asDouble(), 0.0);
    assertTrue(nm.get("critical_shortage").asBoolean());
    assertTrue(nm.get("county_name").isNull());
    assertEquals("Statewide", nm.get("geographic_region").asText());
    JsonNode ms = rows.get(1);
    assertTrue(ms.get("fte_count").isNull());
    assertTrue(ms.get("discipline_name").isNull());
    assertFalse(ms.get("critical_shortage").asBoolean());
  }

  @Test void tsaResponseWithoutListIsAnError() {
    assertThrows(IllegalStateException.class,
        () -> TeacherShortageAreasTransformer.toRows("{}", "2024_2025"));
  }

  @Test void tsaRequestBodyNamesTheSchoolYearAndAllStates() throws Exception {
    JsonNode body = MAPPER.readTree(TeacherShortageAreasTransformer.requestBody("2024_2025"));
    assertEquals("All", body.get("States").asText());
    assertEquals("2024_2025", body.get("SchoolYearSelected").get(0).get("id").asText());
  }

  @Test void sppMonthStemsParse() {
    assertEquals(LocalDate.of(2025, 5, 1), SppStaffingTransformer.parseMonth("May25"));
    assertEquals(LocalDate.of(2022, 10, 1), SppStaffingTransformer.parseMonth("Oct22"));
    assertThrows(IllegalStateException.class, () -> SppStaffingTransformer.parseMonth("Xyz25"));
  }

  @Test void sppGroupNames() {
    assertEquals("percent_students_of_color",
        SppStaffingTransformer.groupName("Percent Students of Color", false));
    assertEquals("averages", SppStaffingTransformer.groupName("SVaverage", true));
  }
}
