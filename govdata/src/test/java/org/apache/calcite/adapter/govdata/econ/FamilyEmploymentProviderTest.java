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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Decoding of the BLS Marital and Family Labor Force Statistics files. */
@Tag("unit")
class FamilyEmploymentProviderTest {

  private static List<Map<String, String>> tsv(String text) throws IOException {
    return FamilyEmploymentProvider.parseTsv(
        new BufferedReader(new StringReader(text)), "test");
  }

  private static Map<String, Map<String, String>> codes() {
    Map<String, Map<String, String>> codes = new HashMap<String, Map<String, String>>();
    String[] names = {"chld", "fchld", "ftyp", "lfst", "mari", "race", "frace", "orig",
        "forig", "sexs", "fhlf", "hhlf", "mwlf", "fnme", "fnmu", "ftpt", "prlf", "misclf",
        "fdat", "tdat"};
    for (String name : names) {
      Map<String, String> map = new HashMap<String, String>();
      map.put("00", "N/A");
      codes.put(name, map);
    }
    codes.get("sexs").put("0", "N/A");
    codes.get("tdat").put("00", "Numbers in thousands");
    codes.get("fdat").put("00", "Numbers in thousands");
    codes.get("fdat").put("01", "Percent of total families");
    codes.get("fchld").put("01", "With own children under 18");
    codes.get("ftyp").put("02", "Opposite-sex married-couple families");
    codes.get("fhlf").put("02", "Employed");
    codes.get("mwlf").put("04", "Unemployed or NILF");
    codes.get("lfst").put("99", "N/A");
    return codes;
  }

  /** A catalog with every code column "not applicable" except those overridden. */
  private static String catalog(String id, String... overrides) {
    String[] columns = {"chld", "fchld", "ftyp", "lfst", "mari", "race", "frace", "orig",
        "forig", "sexs", "fhlf", "hhlf", "mwlf", "fnme", "fnmu", "ftpt", "prlf", "misclf",
        "fdat", "tdat", "fnmatwk", "fnmlf", "fnmws", "wkst"};
    Map<String, String> set = new HashMap<String, String>();
    for (int i = 0; i < overrides.length; i += 2) {
      set.put(overrides[i], overrides[i + 1]);
    }
    StringBuilder header = new StringBuilder("series_id        \tseries_title");
    StringBuilder line = new StringBuilder(id).append("\tA title");
    for (String column : columns) {
      header.append('\t').append(column).append("_code");
      line.append('\t').append(set.containsKey(column) ? set.get(column) : "00");
    }
    return header.append('\n').append(line).append('\n').toString();
  }

  @Test void decodesFatherEmployedMotherNot() throws IOException {
    Map<String, Map<String, Object>> series =
        FamilyEmploymentProvider.seriesDimensions(
            tsv(catalog("FMUF02130", "fchld", "01", "ftyp", "02", "fhlf", "02", "mwlf", "04",
                "fdat", "01", "lfst", "99")),
            codes());
    Map<String, String> footnotes = new HashMap<String, String>();
    footnotes.put("1", "First.");
    footnotes.put("11", "Second.");
    Map<String, Object> row = FamilyEmploymentProvider.rows(
        tsv("series_id   \tyear\tperiod\t       value\tfootnote_codes\n"
            + "FMUF02130   \t2024\tA01\t        26.1\t1,11\n"),
        series, footnotes).get(0);

    assertEquals(2024, row.get("year"));
    assertEquals(26.1, row.get("value"));
    assertEquals("family", row.get("series_group"));
    assertEquals("percent", row.get("unit"));
    assertEquals("Opposite-sex married-couple families", row.get("family_type"));
    assertEquals("With own children under 18", row.get("own_children"));
    assertEquals("Employed", row.get("father_husband_status"));
    assertEquals("Unemployed or NILF", row.get("mother_wife_status"));
    assertNull(row.get("labor_force_measure"));
    assertNull(row.get("sex"));
    assertEquals("First. Second.", row.get("footnote"));
  }

  @Test void unknownCodeFails() throws IOException {
    List<Map<String, String>> catalog = tsv(catalog("FMUF1", "ftyp", "09"));
    assertThrows(IOException.class,
        () -> FamilyEmploymentProvider.seriesDimensions(catalog, codes()));
  }

  @Test void codeWithoutOutputColumnFails() throws IOException {
    List<Map<String, String>> catalog = tsv(catalog("FMUF1", "wkst", "04"));
    assertThrows(IOException.class,
        () -> FamilyEmploymentProvider.seriesDimensions(catalog, codes()));
  }
}
