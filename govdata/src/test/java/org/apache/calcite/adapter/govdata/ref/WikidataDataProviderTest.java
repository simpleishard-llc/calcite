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
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the {@code ref.wikidata_*} dump filter, provider and dimension resolver. */
@Tag("unit")
class WikidataDataProviderTest {

  /** Kept by identifier: a CIK, a former and a current ticker, a deprecated LEI. */
  private static final String COMPANY = "{'type':'item','id':'Q1',"
      + "'labels':{'de':{'language':'de','value':'Firma'},"
      + "'en':{'language':'en','value':'Acme'}},"
      + "'descriptions':{'en':{'language':'en','value':'a company'}},"
      + "'aliases':{'en':[{'language':'en','value':'Big A'},{'language':'en','value':'Big A'},"
      + "{'language':'en','value':'Acme Corp'}],'fr':[{'language':'fr','value':'Autre'}]},"
      + "'claims':{"
      + "'P31':[" + item("Q4830453", "normal", "") + "],"
      + "'P5531':[" + string("P5531", "0000000001", "normal", "") + "],"
      + "'P1278':[" + string("P1278", "DEPRECATEDLEI", "deprecated", "") + "],"
      + "'P414':[" + item("Q13677", "normal", ",'qualifiers':{'P249':[" + snak("P249", "OLD")
          + "],'P582':[" + time("P582") + "]}") + ","
      + item("Q13677", "normal", ",'qualifiers':{'P249':[" + snak("P249", "NEW") + "]}") + "],"
      + "'P18':[" + string("P18", "logo.png", "normal", "") + "]"
      + "},'sitelinks':{}}";

  /** Kept by US class only; no English label; empty maps are serialised as arrays. */
  private static final String US_TOWN = "{'type':'item','id':'Q2','labels':[],'descriptions':[],"
      + "'aliases':[],'claims':{'P31':[" + item("Q15127012", "normal", "") + "],"
      + "'P17':[" + item("Q30", "normal", "") + "],"
      + "'P590':[" + string("P590", "12345", "normal", "") + "]}}";

  /** Dropped: only a non-selecting identifier and no listed US class. */
  private static final String FOREIGN_FEATURE = "{'type':'item','id':'Q3',"
      + "'labels':{'en':{'language':'en','value':'Hill'}},'claims':{"
      + "'P31':[" + item("Q15127012", "normal", "") + "],"
      + "'P590':[" + string("P590", "999", "normal", "") + "]}}";

  private static final String PROPERTY = "{'type':'property','id':'P5531','claims':{"
      + "'P5531':[" + string("P5531", "1", "normal", "") + "]}}";

  @TempDir Path dir;

  private static String snak(String property, String value) {
    return "{'snaktype':'value','property':'" + property + "','datavalue':{'value':'" + value
        + "','type':'string'}}";
  }

  private static String time(String property) {
    return "{'snaktype':'value','property':'" + property + "','datavalue':{'value':"
        + "{'time':'+2001-01-01T00:00:00Z','precision':11},'type':'time'}}";
  }

  private static String string(String property, String value, String rank, String extra) {
    return "{'mainsnak':" + snak(property, value) + ",'rank':'" + rank + "'" + extra + "}";
  }

  private static String item(String qid, String rank, String extra) {
    return "{'mainsnak':{'snaktype':'value','datavalue':{'value':{'entity-type':'item','id':'"
        + qid + "'},'type':'wikibase-entityid'}},'rank':'" + rank + "'" + extra + "}";
  }

  private void dump(String date, String... entities) throws IOException {
    String body = "[\n" + String.join(",\n", entities).replace('\'', '"') + "\n]\n";
    try (OutputStream out = new GZIPOutputStream(
        Files.newOutputStream(WikidataDumps.dump(dir, date)))) {
      out.write(body.getBytes(StandardCharsets.UTF_8));
    }
  }

  private List<Map<String, Object>> rows(String table) throws IOException {
    EtlPipelineConfig config = tableConfig(table);
    Iterator<Map<String, Object>> it = new WikidataDataProvider()
        .fetch(config, Collections.singletonMap("week", "20260101"));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      rows.add(it.next());
    }
    return rows;
  }

  /** The table's declaration in ref-schema.yaml, with the staging directory filled in. */
  @SuppressWarnings("unchecked")
  private EtlPipelineConfig tableConfig(String table) throws IOException {
    try (InputStream in = getClass().getResourceAsStream("/ref/ref-schema.yaml")) {
      Map<String, Object> schema = new Yaml(new org.yaml.snakeyaml.LoaderOptions()).load(in);
      for (Map<String, Object> t : (List<Map<String, Object>>) schema.get("partitionedTables")) {
        if (table.equals(t.get("name"))) {
          Map<String, Object> source = (Map<String, Object>) t.get("source");
          source.put("parameters",
              Collections.singletonMap("dumpDir", dir.toString()));
          return EtlPipelineConfig.fromMap(t);
        }
      }
    }
    throw new AssertionError("No table " + table + " in ref-schema.yaml");
  }

  @Test void rowsOfTheThreeTables() throws IOException {
    dump("20260101", COMPANY, US_TOWN, FOREIGN_FEATURE, PROPERTY);

    List<Map<String, Object>> items = rows("wikidata_items");
    assertEquals(2, items.size());
    assertEquals("Q1", items.get(0).get("qid"));
    assertEquals("Acme", items.get(0).get("label_en"));
    assertEquals("a company", items.get(0).get("description_en"));
    assertEquals("Q4830453", items.get(0).get("instance_of_qids"));
    assertEquals("Q2", items.get(1).get("qid"));
    assertNull(items.get(1).get("label_en"));
    assertNull(items.get(1).get("description_en"));

    List<String> aliases = new ArrayList<String>();
    for (Map<String, Object> r : rows("wikidata_aliases")) {
      aliases.add(r.get("qid") + "|" + r.get("alias_en"));
    }
    assertEquals(java.util.Arrays.asList("Q1|Big A", "Q1|Acme Corp"), aliases);

    List<String> ids = new ArrayList<String>();
    for (Map<String, Object> r : rows("wikidata_external_ids")) {
      ids.add(r.get("qid") + "|" + r.get("property_id") + "|" + r.get("property_label") + "|"
          + r.get("value") + "|" + r.get("is_ended"));
    }
    assertEquals(
        java.util.Arrays.asList("Q1|P5531|Central Index Key|0000000001|false",
            "Q1|P249|ticker symbol|OLD|true", "Q1|P249|ticker symbol|NEW|false",
            "Q2|P590|GNIS Feature ID|12345|false"),
        ids);
  }

  @Test void namesUnderMulAreReadWithTheirSourceAndKind() throws IOException {
    String company = "{'type':'item','id':'Q5',"
        + "'labels':{'mul':{'language':'mul','value':'Initech'}},"
        + "'aliases':{'en':[{'language':'en','value':'Initech LLC'},"
        + "{'language':'en','value':'initech.com'},"
        + "{'language':'en','value':'Initech (Austin, TX)'}],"
        + "'mul':[{'language':'mul','value':'Initech LLC'},"
        + "{'language':'mul','value':'INTC'},{'language':'mul','value':'IT'}]},"
        + "'claims':{'P5531':[" + string("P5531", "5", "normal", "") + "],"
        + "'P249':[" + string("P249", "INTC", "normal", "") + "]}}";
    dump("20260101", company);

    assertEquals("Initech", rows("wikidata_items").get(0).get("label_en"));

    List<String> aliases = new ArrayList<String>();
    for (Map<String, Object> r : rows("wikidata_aliases")) {
      aliases.add(r.get("alias_en") + "|" + r.get("alias_source") + "|" + r.get("alias_kind"));
    }
    assertEquals(
        java.util.Arrays.asList("Initech LLC|both|name", "initech.com|en|web_domain",
            "Initech (Austin, TX)|en|bracketed", "INTC|mul|ticker", "IT|mul|short"),
        aliases);
  }

  @Test void englishLabelIsPreferredToMul() throws IOException {
    String company = "{'type':'item','id':'Q6',"
        + "'labels':{'mul':{'language':'mul','value':'Globex'},"
        + "'en':{'language':'en','value':'Globex Corporation'}},"
        + "'claims':{'P5531':[" + string("P5531", "6", "normal", "") + "]}}";
    dump("20260101", company);
    assertEquals("Globex Corporation", rows("wikidata_items").get(0).get("label_en"));
  }

  @Test void aliasKindOfNamesWithDots() {
    java.util.Set<String> none = Collections.emptySet();
    assertEquals("name", WikidataAliasKind.of("I.B.M.", none));
    assertEquals("name", WikidataAliasKind.of("Amazon.com, Inc.", none));
    assertEquals("web_domain", WikidataAliasKind.of("Amazon.com", none));
  }

  @Test void oneValueIsEndedOnlyWhenEveryStatementIs() throws IOException {
    String twice = "{'type':'item','id':'Q4','claims':{'P5531':["
        + string("P5531", "7", "normal", ",'qualifiers':{'P582':[" + time("P582") + "]}") + ","
        + string("P5531", "7", "normal", "") + "]}}";
    dump("20260101", twice);
    List<Map<String, Object>> ids = rows("wikidata_external_ids");
    assertEquals(1, ids.size());
    assertEquals(Boolean.FALSE, ids.get(0).get("is_ended"));
  }

  @Test void theDumpIsFilteredOnce() throws IOException {
    dump("20260101", COMPANY);
    rows("wikidata_items");
    Files.delete(WikidataDumps.dump(dir, "20260101"));
    assertEquals(2, rows("wikidata_aliases").size());
  }

  @Test void truncatedDumpFailsAndLeavesNoFilteredFile() throws IOException {
    dump("20260101", COMPANY, US_TOWN);
    Path dump = WikidataDumps.dump(dir, "20260101");
    byte[] whole = Files.readAllBytes(dump);
    Files.write(dump, java.util.Arrays.copyOf(whole, whole.length - 20));
    assertThrows(IOException.class, () -> rows("wikidata_items"));
    WikidataFilter filter = WikidataFilter.load();
    assertTrue(!Files.exists(
        dir.resolve("wikidata-20260101-filtered-" + filter.version() + ".jsonl.gz")));
  }

  @Test void dumpWithNoKeptItemFails() throws IOException {
    dump("20260101", FOREIGN_FEATURE);
    assertThrows(IOException.class, () -> rows("wikidata_items"));
  }

  @Test void resolverReturnsNewestCompleteDump() throws IOException {
    dump("20260101", COMPANY);
    dump("20260108", COMPANY);
    Files.createFile(dir.resolve("wikidata-20260115-all.json.gz.partial"));
    DimensionConfig week = DimensionConfig.builder().name("week")
        .property("dumpDir", dir.toString()).build();
    assertEquals(Collections.singletonList("20260108"),
        new WikidataDumpDimensionResolver()
            .resolve("week", week, Collections.<String, String>emptyMap(), null));
  }

  @Test void resolverFailsWithoutADumpOrADirectory() {
    DimensionConfig empty = DimensionConfig.builder().name("week")
        .property("dumpDir", dir.toString()).build();
    assertThrows(IllegalStateException.class, () -> new WikidataDumpDimensionResolver()
        .resolve("week", empty, Collections.<String, String>emptyMap(), null));
    DimensionConfig unset = DimensionConfig.builder().name("week").property("dumpDir", "").build();
    assertThrows(IllegalStateException.class, () -> new WikidataDumpDimensionResolver()
        .resolve("week", unset, Collections.<String, String>emptyMap(), null));
  }

  @Test void schemaDeclaresProviderAndResolver() throws IOException {
    EtlPipelineConfig config = tableConfig("wikidata_external_ids");
    assertNotNull(config.getHooks());
    assertEquals(WikidataDumpDimensionResolver.class.getName(),
        config.getHooks().getDimensionResolverClass());
    assertEquals(WikidataDataProvider.class.getName(), config.getHooks().getDataProviderClass());
    assertTrue(config.getMaterialize().getIceberg().isOverwritePartitions());
    assertTrue(config.getMaterialize().getPartition().getColumns().isEmpty());
  }
}
