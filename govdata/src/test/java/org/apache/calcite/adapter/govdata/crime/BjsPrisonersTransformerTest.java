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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the BJS prisoner table transformers on values copied from the BJS publications. */
@Tag("unit")
class BjsPrisonersTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** One CSAT record (New York 2021); unlisted fields carry the not-reported code. */
  private static JsonNode npsRecord() throws IOException {
    ObjectNode rec = MAPPER.createObjectNode();
    rec.put("YEAR", "2021");
    rec.put("STATEID", "36");
    rec.put("STATE", "NY");
    String[] prefixes = {"JURTOT", "JURGT1", "JURLT1", "JURUNS", "PVIN", "LF", "COMMIT",
        "RLDEATH", "PARNEW", "PARNO", "ADCRNEW", "ADCRNO", "ADTRANS", "ADAWOL", "ADESCAP",
        "ADAWES", "RLTRAN", "RLAWOL", "RLESCAP", "RLAWES", "ADTOT", "RLTOT", "CUSTOT",
        "CAPRATE", "CAPOP", "CAPDES"};
    for (String p : prefixes) {
      rec.put(p + "M", "-1");
      rec.put(p + "F", "-1");
    }
    rec.put("CUSTOTT", "-1");
    rec.put("CAPRATET", "0");
    rec.put("CAPOPT", "0");
    rec.put("CAPDEST", "0");
    set(rec, "JURTOT", "29233", "1105");
    set(rec, "JURGT1", "29219", "1102");
    set(rec, "ADTOT", "8250", "552");
    set(rec, "ADTRANS", "130", "11");
    set(rec, "ADAWES", "49", "0");
    set(rec, "RLTOT", "11859", "736");
    set(rec, "RLTRAN", "130", "13");
    set(rec, "RLAWES", "41", "0");
    set(rec, "CAPRATE", "41993", "2283");
    set(rec, "LF", "0", "-9");
    return rec;
  }

  private static void set(ObjectNode rec, String prefix, String male, String female) {
    rec.put(prefix + "M", male);
    rec.put(prefix + "F", female);
  }

  @Test void npsRowsMatchThePublishedNewYorkFigures() throws IOException {
    Map<String, long[]> population = new HashMap<>();
    population.put("2021,36", new long[] {19835913L, 9695302L, 10140611L});
    JsonNode rows = BjsNpsPrisonersTransformer.build(
        MAPPER.createArrayNode().add(npsRecord()), population);

    assertEquals(3, rows.size());
    JsonNode total = rows.get(0);
    assertEquals("Total", total.get("sex").asText());
    assertEquals("New York", total.get("jurisdiction_name").asText());
    assertEquals(30338, total.get("jurisdiction_population").asLong());
    assertEquals(8612, total.get("admissions").asLong());
    assertEquals(12411, total.get("releases").asLong());
    assertEquals(44276, total.get("rated_capacity").asLong());
    assertEquals(152.9, total.get("computed_imprisonment_rate").asDouble(), 0.01);
    // one sex not reported: no partial total
    assertTrue(total.get("local_jail_population").isNull());
    assertTrue(total.get("custody_population").isNull());
    assertEquals(0, rows.get(1).get("local_jail_population").asLong());
  }

  private static String table(int number, String title, String total, String state) {
    StringBuilder csv = new StringBuilder("Bureau of Justice Statistics\n\"Table " + number + ". "
        + title + ", 2022 and 2023\"\nJurisdiction,,a,b,c,d\n");
    if (number != 21) {
      csv.append(",U.S. total,").append(total).append('\n');
    }
    csv.append("Federal/a,,").append(state).append('\n');
    csv.append("State").append(number == 21 ? ",,,,,\n" : ",," + state + "\n");
    String names = "Alabama,Alaska,Arizona,Arkansas,California,Colorado,Connecticut,Delaware,"
        + "Florida,Georgia,Hawaii,Idaho,Illinois,Indiana,Iowa,Kansas,Kentucky,Louisiana,Maine,"
        + "Maryland,Massachusetts,Michigan,Minnesota,Mississippi,Missouri,Montana,Nebraska,"
        + "Nevada,New Hampshire,New Jersey,New Mexico,New York,North Carolina,North Dakota,Ohio,"
        + "Oklahoma,Oregon,Pennsylvania,Rhode Island,South Carolina,South Dakota,Tennessee,Texas,"
        + "Utah,Vermont,Virginia,Washington,West Virginia,Wisconsin,Wyoming";
    for (String name : names.split(",")) {
      csv.append(',').append(name).append("/b,").append(state).append('\n');
    }
    return csv.append("\"Note: counts are for December 31.\"\na/Includes, adults,,,,,\n")
        .toString();
  }

  @Test void releaseTablesMergeByJurisdictionYearAndSex() {
    String bySex = "\"31,148\",\"29,960\",\"1,188\",,\"32,583\",\"31,261\",\"1,322\",,1,1,1";
    Map<String, String> files = new LinkedHashMap<>();
    files.put("p23stt02.csv", table(2, "Prisoners, by sex and jurisdiction", bySex, bySex));
    files.put("p23stt04.csv", table(4, "Sentenced prisoners", bySex, bySex));
    String rates = "159,313,12,199,,167,328,13,209";
    files.put("p23stt07.csv", table(7, "Imprisonment rates", rates, rates));
    String admissions = "\"10,063\",\"11,000\",937,9.3,%,\"8,974\",\"9,500\",\"1,021\",900";
    // BJS prints these two footnote letters without a slash
    files.put("p23stt08.csv", table(8, "Admissions", admissions, admissions)
        .replace("Virginia/b,", "Virginial,").replace("Rhode Island/b,", "Rhode Islande,"));
    String releases = "1,2,1,1,%,3,4,5,6,7,/";
    files.put("p23stt09.csv", table(9, "Releases", releases, releases));
    String held = "~,~,..,..,,..,,,128,73,-55,-43,,1.2";
    files.put("p23stt14.csv",
        table(14, "Prisoners held in private prisons or local jails", held, held));
    String capacity = "\"43,125\",/,\"42,813\",\"32,597\",76.1,,75.6";
    files.put("p23stt21.csv", table(21, "Prison facility capacity", capacity, capacity));

    Map<String, ObjectNode> rows = new LinkedHashMap<>();
    BjsPrisonerReleaseTransformer.addEdition(rows, 2023, files);

    // 53 jurisdictions, 2 years, 3 sexes
    assertEquals(318, rows.size());
    JsonNode ny = rows.get("2023|state|NY|0");
    assertEquals(32583, ny.get("jurisdiction_population").asLong());
    assertEquals(167, ny.get("imprisonment_rate").asLong());
    assertEquals(209, ny.get("adult_imprisonment_rate").asLong());
    assertEquals(11000, ny.get("admissions").asLong());
    assertTrue(ny.get("deaths").isNull());
    assertEquals(11000, rows.get("2023|state|VA|0").get("admissions").asLong());
    assertEquals(11000, rows.get("2023|state|RI|0").get("admissions").asLong());
    assertTrue(ny.get("private_prison_population").isNull());
    assertEquals(73, ny.get("local_jail_population").asLong());
    assertEquals(32597, ny.get("capacity_custody_population").asLong());
    assertTrue(ny.get("operational_capacity").isNull());
    assertEquals(31148, rows.get("2022|state|NY|0").get("jurisdiction_population").asLong());
    assertEquals(1322, rows.get("2023|state|NY|2").get("jurisdiction_population").asLong());
    assertTrue(rows.containsKey("2023|us_total|null|0"));
    assertTrue(rows.containsKey("2023|federal|null|0"));
  }

  @Test void onlyEditionsFromTheFirstParsedLayoutAreRead() {
    String html = "<a href=\"/library/publications/prisoners-2021-statistical-tables\">x</a>"
        + "<a href=\"/library/publications/prisoners-2023-statistical-tables\">y</a>"
        + "<a href=\"/library/publications/prisoners-2022-statistical-tables\">z</a>";
    assertEquals("[2022, 2023]",
        BjsPrisonerReleaseTransformer.editions(html).keySet().toString());
  }
}
