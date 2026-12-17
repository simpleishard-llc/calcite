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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parsing of the ED Data Express FS118 homeless-student files. */
@Tag("unit")
class HomelessStudentsProviderTest {

  private static final String HEADER = "﻿\"School Year\",State,\"NCES LEA ID\",LEA,Value,"
      + "Subgroup,Characteristics,Age/Grade\n";

  private static List<Map<String, Object>> parse(String level, String body) throws IOException {
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    HomelessStudentsProvider.readCsv(
        new ByteArrayInputStream((HEADER + body).getBytes(StandardCharsets.UTF_8)), 2023, level,
        rows);
    return new ArrayList<Map<String, Object>>(rows.values());
  }

  @Test void districtRowsPadIdAndKeepSuppressionAsNull() throws IOException {
    List<Map<String, Object>> rows = parse("LEA",
        "2023-2024,OREGON,100780,\"A, B County\",S,,Unsheltered,"
            + "Kindergarten through 12th grade\n");
    assertEquals("0100780", rows.get(0).get("leaid"));
    assertEquals("A, B County", rows.get(0).get("lea_name"));
    assertEquals("nighttime_residence", rows.get(0).get("category_type"));
    assertEquals("unsheltered", rows.get(0).get("category"));
    assertEquals("k_12", rows.get(0).get("grade_span"));
    assertNull(rows.get(0).get("student_count"));
  }

  @Test void stateFileYieldsNationalStateAndGradeRows() throws IOException {
    List<Map<String, Object>> rows = parse("SEA",
        "2023-2024,\"UNITED STATES\",,,1548191,\"All Students\",,\n"
            + "2023-2024,OREGON,,,1676,,,Grade 1\n");
    assertEquals("national", rows.get(0).get("geo_level"));
    assertEquals("total", rows.get(0).get("category_type"));
    assertEquals(Long.valueOf(1548191L), rows.get(0).get("student_count"));
    assertEquals("state", rows.get(1).get("geo_level"));
    assertEquals("grade_1", rows.get(1).get("category"));
    assertNull(rows.get(1).get("leaid"));
  }

  @Test void unknownLabelsAndDuplicatesFail() {
    assertThrows(IOException.class,
        () -> parse("SEA", "2023-2024,OREGON,,,1,\"New group\",,\n"));
    assertThrows(IOException.class,
        () -> parse("SEA", "2023-2024,OREGON,,,1,White,,\n2023-2024,OREGON,,,2,White,,\n"));
    assertThrows(IOException.class,
        () -> parse("SEA", "2022-2023,OREGON,,,1,White,,\n"));
  }
}
