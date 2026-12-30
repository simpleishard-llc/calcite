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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Aggregation of CRDC discipline files into level x student group rows. */
@Tag("unit")
class CrdcDisciplineProviderTest {

  private static final String IDENTITY =
      "LEA_STATE,LEA_STATE_NAME,LEAID,LEA_NAME,SCH_NAME,COMBOKEY";
  private static final String SCHOOL = "AL,Alabama,0100002,Lea,School,010000201705";

  private static final String[] RACES = {"HI", "AM", "AS", "HP", "BL", "WH", "TR"};

  /** A one-school file whose named columns have the given values and all others are -9. */
  private static byte[] csv(List<String> columns, Map<String, Integer> values) {
    StringBuilder header = new StringBuilder(IDENTITY);
    StringBuilder row = new StringBuilder(SCHOOL);
    for (String c : columns) {
      header.append(',').append(c);
      row.append(',').append(values.containsKey(c) ? values.get(c) : Integer.valueOf(-9));
    }
    return (header + "\n" + row + "\n").getBytes(StandardCharsets.UTF_8);
  }

  private static void bySex(List<String> out, String prefix) {
    out.add(prefix + "_M");
    out.add(prefix + "_F");
    out.add(prefix + "_X");
  }

  private static List<String> referralColumns() {
    List<String> c = new ArrayList<String>();
    for (String code : new String[] {"REF", "ARR"}) {
      bySex(c, "TOT_DISCWODIS_" + code);
      bySex(c, "TOT_DISCWDIS_" + code + "_IDEA");
      bySex(c, "SCH_DISCWDIS_" + code + "_504");
      bySex(c, "SCH_DISCWODIS_" + code + "_EL");
      bySex(c, "SCH_DISCWDIS_" + code + "_EL");
      for (String r : RACES) {
        bySex(c, "SCH_DISCWODIS_" + code + "_" + r);
        bySex(c, "SCH_DISCWDIS_" + code + "_IDEA_" + r);
      }
    }
    return c;
  }

  @Test void totalsAddIdeaKeepSection504ApartAndDropNegativeCodes() throws IOException {
    Map<String, Integer> v = new LinkedHashMap<String, Integer>();
    v.put("TOT_DISCWODIS_REF_M", 5);
    v.put("TOT_DISCWDIS_REF_IDEA_M", 2);
    v.put("TOT_DISCWODIS_REF_F", 3);
    v.put("SCH_DISCWDIS_REF_504_F", 1);
    v.put("SCH_DISCWODIS_REF_BL_M", 4);
    v.put("SCH_DISCWDIS_REF_IDEA_BL_M", 2);
    CrdcDisciplineProvider.Collection c = new CrdcDisciplineProvider.Collection(2023);
    c.load("Referrals and Arrests.csv", csv(referralColumns(), v), "test");

    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    for (Iterator<Map<String, Object>> it = c.rows(); it.hasNext();) {
      Map<String, Object> row = it.next();
      rows.put(row.get("level") + "/" + row.get("student_group"), row);
    }

    assertEquals(10, rows.get("k12/total").get("referrals_law_enforcement"));
    assertEquals(7, rows.get("k12/male").get("referrals_law_enforcement"));
    assertEquals(3, rows.get("k12/female").get("referrals_law_enforcement"));
    assertEquals(1, rows.get("k12/section_504").get("referrals_law_enforcement"));
    assertEquals(6, rows.get("k12/black").get("referrals_law_enforcement"));
    assertEquals(2, rows.get("k12/idea").get("referrals_law_enforcement"));
    assertEquals(8, rows.get("k12/without_disabilities").get("referrals_law_enforcement"));
    assertNull(rows.get("k12/total").get("school_arrests"));
    assertNull(rows.get("k12/asian"), "a group with nothing reported has no row");
    assertNull(rows.get("preschool/total"));
    assertEquals("ALABAMA", rows.get("k12/total").get("state_name"));
  }

  @Test void missingColumnFails() {
    CrdcDisciplineProvider.Collection c = new CrdcDisciplineProvider.Collection(2023);
    List<String> columns = referralColumns();
    columns.remove("TOT_DISCWODIS_REF_F");
    assertThrows(IOException.class,
        () -> c.load("Referrals and Arrests.csv",
            csv(columns, new LinkedHashMap<String, Integer>()), "test"));
  }
}
