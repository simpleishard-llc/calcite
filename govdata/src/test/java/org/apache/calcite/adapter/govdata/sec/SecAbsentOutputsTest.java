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
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.etl.DocumentSource;
import org.apache.calcite.adapter.file.metadata.ConversionMetadata;
import org.apache.calcite.adapter.file.partition.PipelineTracker;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A filing whose document has no XBRL does not owe the XBRL-derived outputs, so it counts as
 * complete once the outputs the document can produce are recorded.
 */
@Tag("unit")
class SecAbsentOutputsTest {

  private static final String CIK = "0001132651";
  private static final String ACC = "0001437749-24-007444";
  private static final String ACC_DIR = "000143774924007444";

  @BeforeEach void stubTickerLookup() throws ReflectiveOperationException {
    TickerLookupStub.installEmpty();
  }

  @AfterEach void uninstall() throws ReflectiveOperationException {
    TickerLookupStub.clear();
    DocumentSource.clearLocalContentResolvers();
    SecFeedStore.uninstall();
  }

  /** Converts a proxy statement with no XBRL, held in a feed store so nothing is fetched. */
  private static XbrlToParquetConverter convertProxy(File root, File filingDir, List<String> out)
      throws IOException {
    return convertNoXbrl(root, filingDir, out, "DEF 14A",
        "<html><body><p>Notice of annual meeting of shareholders.</p></body></html>");
  }

  private static XbrlToParquetConverter convertNoXbrl(File root, File filingDir, List<String> out,
      String form, String html) throws IOException {
    File held = new File(root, "feed/" + ACC_DIR);
    assertTrue(held.mkdirs());
    Files.write(new File(held, "index.json").toPath(),
        ("{\"directory\":{\"name\":\"x\",\"item\":"
            + "[{\"name\":\"def14a.htm\",\"type\":\"DEF 14A\",\"size\":\"1\"}]}}")
            .getBytes(StandardCharsets.UTF_8));
    Files.write(new File(held, "def14a.htm").toPath(), html.getBytes(StandardCharsets.UTF_8));
    SecFeedStore.install(new File(root, "feed").getAbsolutePath());
    DocumentSource.registerLocalContentResolver("https://data.sec.gov/submissions/",
        url -> "{\"name\":\"Co\"}");

    assertTrue(filingDir.mkdirs());
    File source = new File(filingDir, "def14a.htm");
    Files.write(source.toPath(), html.getBytes(StandardCharsets.UTF_8));
    File target = new File(root, "out");
    assertTrue(target.mkdirs());

    XbrlToParquetConverter converter = new XbrlToParquetConverter(new LocalFileStorageProvider());
    ConversionMetadata metadata = new ConversionMetadata(target.getAbsolutePath());
    metadata.setHint("cik", CIK);
    metadata.setHint("form", form);
    metadata.setHint("filingDate", "2024-03-07");
    metadata.setHint("accession", ACC);
    // The converter reads storage paths, which separate with '/' on every platform.
    out.addAll(
        converter.convert(source.getAbsolutePath().replace(File.separatorChar, '/'),
            target.getAbsolutePath(), metadata));
    return converter;
  }

  @Test void aProxyWithNoXbrlDoesNotOweXbrlOutputs(@TempDir File root) throws Exception {
    List<String> out = new ArrayList<String>();
    XbrlToParquetConverter converter =
        convertProxy(root, new File(root, CIK + "/" + ACC_DIR), out);

    assertEquals(1, out.size(), "only filing_metadata is written: " + out);
    Set<FormType.OutputType> absent = converter.takeAbsentOutputs(ACC);
    assertEquals(
        EnumSet.of(FormType.OutputType.FACTS, FormType.OutputType.CONTEXTS,
            FormType.OutputType.RELATIONSHIPS, FormType.OutputType.MDA), absent);
    assertTrue(converter.takeAbsentOutputs(ACC).isEmpty(), "taken once");
  }

  @Test void aTenQWithNoXbrlStillWritesItsControlsText(@TempDir File root) throws Exception {
    List<String> out = new ArrayList<String>();
    convertNoXbrl(root, new File(root, CIK + "/" + ACC_DIR), out, "10-Q",
        "<html><body><div>Item 4. Controls and Procedures</div>"
            + "<div>Management concluded disclosure controls were effective.</div>"
            + "<div>PART II</div></body></html>");

    assertTrue(out.toString().contains("_controls.parquet"), "controls text written: " + out);
  }

  @Test void aTenQWithNoXbrlStillWritesItsNotesAndRiskFactors(@TempDir File root)
      throws Exception {
    StringBuilder html = new StringBuilder("<html><body>"
        + "<div>Notes to Financial Statements</div>");
    for (int i = 0; i < 12; i++) {
      html.append("<div>Note text describing the debt agreements and lease commitments of the "
          + "registrant in enough detail to be kept by the chunker.</div>");
    }
    html.append("<div>PART II</div><div>Item 1A. Risk Factors</div>"
        + "<div>There have been no material changes to the risk factors.</div></body></html>");
    List<String> out = new ArrayList<String>();
    convertNoXbrl(root, new File(root, CIK + "/" + ACC_DIR), out, "10-Q", html.toString());

    assertTrue(out.toString().contains("_fs_notes.parquet"), "notes written: " + out);
    assertTrue(out.toString().contains("_risk_factors.parquet"), "risk factors written: " + out);
  }

  @Test void anUnansweredCompanionLookupReleasesNothing(@TempDir File root) throws Exception {
    // A path with no CIK segment: the companion cannot be looked up, so its absence is unknown.
    List<String> out = new ArrayList<String>();
    XbrlToParquetConverter converter = convertProxy(root, new File(root, "unplaced"), out);

    assertEquals(1, out.size(), "filing_metadata is still written: " + out);
    assertTrue(converter.takeAbsentOutputs(ACC).isEmpty());
  }

  @Test void aRecordedProxyIsCompleteAndNotQueuedAgain() {
    SecFilingCache cache = new SecFilingCache(new MapTracker());
    cache.markComplete(CIK, ACC, "DEF 14A", "", false,
        FileInventory.builder().hasMetadata(true)
            .absentOutputs(EnumSet.of(FormType.OutputType.FACTS, FormType.OutputType.CONTEXTS))
            .build());

    assertFalse(cache.checkFiling(CIK, ACC, "DEF 14A", "", false).shouldProcess());
    assertTrue(cache.filterUnprocessed(Collections.singletonList(
        new EdgarFullIndexCache.IndexEntry("Co", "DEF 14A", CIK, "2024-03-07", ACC, 2024, 1)),
        false).isEmpty());
    assertTrue(cache.areAllFilingsComplete(Collections.singletonList(ACC),
        Collections.singletonList("DEF 14A"), false));
  }

  @Test void metadataAloneStillOwesXbrlOutputs() {
    SecFilingCache cache = new SecFilingCache(new MapTracker());
    cache.markComplete(CIK, ACC, "DEF 14A", "", false,
        FileInventory.builder().hasMetadata(true).build());

    assertTrue(cache.checkFiling(CIK, ACC, "DEF 14A", "", false).shouldProcess());
  }

  @Test void absentOutputsDoNotStandInForMetadata() {
    FileInventory inventory = FileInventory.builder()
        .absentOutputs(EnumSet.of(FormType.OutputType.FACTS, FormType.OutputType.CONTEXTS))
        .build();

    assertFalse(inventory.isComplete(FormType.FORM_DEF14A, false));
    assertEquals(Collections.singletonList(FormType.OutputType.METADATA),
        inventory.getMissingOutputs(FormType.FORM_DEF14A, false));
  }

  /** Completed markers held in a map. */
  private static final class MapTracker extends PipelineTracker.NoopPipelineTracker {
    private final Map<String, Set<String>> completed = new HashMap<String, Set<String>>();

    @Override public void markComplete(String sourceKey, String tableName, String phase,
        long rowCount) {
      Set<String> tables = completed.get(sourceKey);
      if (tables == null) {
        tables = new HashSet<String>();
        completed.put(sourceKey, tables);
      }
      tables.add(tableName);
    }

    @Override public boolean isComplete(String sourceKey, String tableName, String phase) {
      return getCompletedTables(sourceKey, phase).contains(tableName);
    }

    @Override public Set<String> getCompletedTables(String sourceKey, String phase) {
      Set<String> tables = completed.get(sourceKey);
      return tables != null ? tables : Collections.<String>emptySet();
    }

    @Override public Map<String, Set<String>> bulkGetCompletedTables(
        Collection<String> sourceKeys, String phase) {
      Map<String, Set<String>> result = new HashMap<String, Set<String>>();
      for (String key : sourceKeys) {
        result.put(key, getCompletedTables(key, phase));
      }
      return result;
    }
  }
}
