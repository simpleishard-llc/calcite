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
package org.apache.calcite.adapter.file.etl;

import org.apache.calcite.adapter.file.partition.IncrementalTracker;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A generated year outside the lookback is closed: a routine run does no probe, no hash, no raw
 * cache drop, no fetch and no write for it. The current year and the lookback years are checked on
 * every run, and so is the previous year until June ends. Tests not about that window pin a
 * September date.
 */
@Tag("unit")
@Isolated("overrides the JVM-wide pipeline clock and the force-reprocess property")
public class ClosedYearFreshnessTest {

  private static final String PIPE = "closed_year_pipeline";

  @TempDir Path tempDir;

  private final MemoryTracker tracker = new MemoryTracker();
  private final Recorder seen = new Recorder();

  @BeforeEach void pinClock() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 9, 15));
  }

  @AfterEach void restore() {
    PipelineClock.clearOverride();
    System.clearProperty("GOVDATA_FORCE_REPROCESS_TABLES");
  }

  @Test void closedYearsAreSkippedEntirelyByAHashGate() throws IOException {
    EtlPipelineConfig config = yearTable("hash", 2020, 2026, 3);
    run(config);
    assertEquals(years(2020, 2026), seen.written);
    seen.clear();

    run(config);

    assertEquals(years(2024, 2026), seen.fetched, "only the lookback years reach the source");
    assertEquals(years(2024, 2026), seen.cacheDropped);
    assertTrue(seen.written.isEmpty(), "unchanged lookback years are not rewritten");
  }

  @Test void closedYearsAreNotProbedByAPreDownloadGate() throws IOException {
    EtlPipelineConfig config = yearTable("etag", 2020, 2026, 2);
    run(config);
    seen.clear();

    run(config);

    assertEquals(years(2025, 2026), seen.probed);
    assertTrue(seen.fetched.isEmpty());
    assertTrue(seen.cacheDropped.isEmpty());
    assertTrue(seen.written.isEmpty());
  }

  @Test void aRunOverClosedYearsOnlyDoesNothing() throws IOException {
    run(yearTable("hash", 2020, 2026, null));
    seen.clear();

    EtlResult result = run(yearTable("hash", 2020, 2022, null));

    assertTrue(result.isSkippedEntirePipeline());
    seen.assertUntouched();
  }

  @Test void aRunOverClosedYearsOnlyDoesNotProbeAConstantUrl() throws IOException {
    run(yearTable("etag", "https://example.invalid/all", 2020, 2026, null));
    seen.clear();

    run(yearTable("etag", "https://example.invalid/all", 2020, 2022, null));

    seen.assertUntouched();
  }

  @Test void unchangedSourceStillLoadsPastYearsANarrowerRunNeverLoaded() throws IOException {
    String url = "https://example.invalid/all";
    run(yearTable("etag", url, 2026, 2026, 2));
    seen.clear();

    run(yearTable("etag", url, 2022, 2025, 2));

    assertEquals(years(2022, 2025), seen.written);
    seen.clear();

    run(yearTable("etag", url, 2022, 2025, 2));

    assertTrue(seen.fetched.isEmpty(), "every year is loaded and the source is unchanged");
  }

  @Test void currentYearIsCheckedWithNoDeclaredLookback() throws IOException {
    EtlPipelineConfig config = yearTable("hash", 2024, 2026, null);
    run(config);
    seen.clear();

    run(config);

    assertEquals(years(2026, 2026), seen.fetched);
    assertEquals(years(2026, 2026), seen.cacheDropped);
  }

  @Test void currentYearIsCheckedEvenWithTheLookbackDisabled() throws IOException {
    EtlPipelineConfig config = yearTable("hash", 2024, 2026, 0);
    run(config);
    seen.clear();

    run(config);

    assertEquals(years(2026, 2026), seen.fetched);
  }

  @Test void currentYearIsCheckedWhileAnotherYearIsPending() throws IOException {
    run(yearTable("hash", 2024, 2026, 0));
    seen.clear();

    run(yearTable("hash", 2023, 2026, 0));

    assertEquals(new TreeSet<String>(Arrays.asList("2023", "2026")), seen.fetched);
    assertEquals(years(2023, 2023), seen.written);
  }

  @Test void dailyRangeReachesTheLookbackYearsBelowItsStart() throws IOException {
    run(yearTable("hash", 2020, 2026, 3));
    seen.clear();

    run(yearTable("hash", 2026, 2026, 3));

    assertEquals(years(2024, 2026), seen.fetched);
    assertEquals(years(2024, 2026), seen.cacheDropped);
  }

  @Test void newYearRunStillChecksThePriorYearBeforeItPublishes() throws IOException {
    run(yearTable("hash", 2024, 2026, 2));
    seen.clear();
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 7));

    run(yearTable("hash", 2027, 2027, 2));

    assertEquals(years(2025, 2027), seen.fetched);
    assertEquals(years(2027, 2027), seen.written);
  }

  @Test void secondOfJanuaryDailyStillChecksThePreviousYear() throws IOException {
    assertDailyChecks(LocalDate.of(2027, 1, 2), 2027, 2026, 2027);
  }

  @Test void midFebruaryDailyStillChecksThePreviousYear() throws IOException {
    assertDailyChecks(LocalDate.of(2027, 2, 15), 2027, 2026, 2027);
  }

  @Test void lastDayOfDecemberDailyChecksTheCurrentYearOnly() throws IOException {
    assertDailyChecks(LocalDate.of(2026, 12, 31), 2026, 2026, 2026);
  }

  @Test void previousYearIsCarriedThroughTheLastDayOfJune() throws IOException {
    assertDailyChecks(LocalDate.of(2027, 6, 30), 2027, 2026, 2027);
  }

  @Test void previousYearIsClosedFromJuly() throws IOException {
    assertDailyChecks(LocalDate.of(2027, 7, 1), 2027, 2027, 2027);
  }

  @Test void previousYearStaysCheckedOnceTheNewYearHasPublished() throws IOException {
    run(yearTable("hash", 2024, 2026, null));
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 2, 15));
    run(yearTable("hash", 2027, 2027, null));
    seen.clear();

    run(yearTable("hash", 2027, 2027, null));

    assertEquals(years(2026, 2027), seen.fetched);
    assertEquals(years(2026, 2027), seen.cacheDropped);
    assertTrue(seen.written.isEmpty(), "unchanged open years are not rewritten");
  }

  @Test void previousYearHeadIsReopenedWithoutAFreshnessGate() throws IOException {
    run(withoutFreshness(yearTable("hash", 2024, 2026, null)));
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 2, 15));
    run(withoutFreshness(yearTable("hash", 2027, 2027, null)));
    seen.clear();

    run(withoutFreshness(yearTable("hash", 2027, 2027, null)));

    assertEquals(years(2026, 2027), seen.fetched);
  }

  /** Loads 2024 to the year before {@code currentYear}, then runs a daily for it on {@code date}. */
  private void assertDailyChecks(LocalDate date, int currentYear, int firstChecked,
      int lastChecked) throws IOException {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 12, 30));
    run(yearTable("hash", 2024, 2026, null));
    seen.clear();
    PipelineClock.setOverrideForTest(date);

    run(yearTable("hash", currentYear, currentYear, null));

    assertEquals(years(firstChecked, lastChecked), seen.fetched);
    assertEquals(years(firstChecked, lastChecked), seen.cacheDropped);
  }

  private static EtlPipelineConfig withoutFreshness(EtlPipelineConfig gated) {
    return EtlPipelineConfig.builder()
        .name(gated.getName())
        .source(gated.getSource())
        .dimensions(gated.getDimensions())
        .materialize(gated.getMaterialize())
        .build();
  }

  @Test void lookbackDoesNotReachBelowMinYear() throws IOException {
    run(yearTable("hash", 2020, 2026, 5));
    seen.clear();

    run(flooredYearTable(2026, 2026, 2025, 5));

    assertEquals(years(2025, 2026), seen.fetched);
  }

  @Test void backfillOfAPastYearIsNotWidened() throws IOException {
    run(yearTable("hash", 2020, 2025, 3));
    seen.clear();

    run(yearTable("hash", 2025, 2025, 3));

    assertEquals(years(2025, 2025), seen.fetched);
  }

  @Test void forcedReprocessKeepsTheRequestedRange() throws IOException {
    run(yearTable("hash", 2020, 2026, 3));
    seen.clear();
    System.setProperty("GOVDATA_FORCE_REPROCESS_TABLES", PIPE);

    run(yearTable("hash", 2026, 2026, 3));

    assertEquals(years(2026, 2026), seen.fetched);
    assertEquals(years(2026, 2026), seen.written);
  }

  @Test void neverLoadedYearIsStillLoaded() throws IOException {
    run(yearTable("hash", 2022, 2026, null));
    seen.clear();

    run(yearTable("hash", 2020, 2022, null));

    assertEquals(years(2020, 2021), seen.fetched);
    assertEquals(years(2020, 2021), seen.written);
  }

  @Test void failedUnitKeepsItsYearOpenForLoading() throws IOException {
    EtlPipelineConfig config = stateTable(2020, 2021);
    seen.failing.add("2020/B");
    run(config);
    seen.clear();
    seen.failing.clear();

    run(config);

    assertTrue(seen.writtenUnits.contains("2020/B"));
  }

  @Test void forcedReprocessReloadsClosedYears() throws IOException {
    EtlPipelineConfig config = yearTable("hash", 2020, 2026, null);
    run(config);
    seen.clear();
    System.setProperty("GOVDATA_FORCE_REPROCESS_TABLES", PIPE);

    run(config);

    assertEquals(years(2020, 2026), seen.fetched);
    assertEquals(years(2020, 2026), seen.cacheDropped);
    assertEquals(years(2020, 2026), seen.written);
  }

  @Test void tableWithoutAYearIsStillGovernedByItsGate() throws IOException {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("type", listDimension("type", "snapshot"));
    EtlPipelineConfig config =
        config("hash", "https://example.invalid/all", dims, "type", null);
    run(config);
    seen.clear();

    run(config);

    assertEquals(1, seen.fetchCount);
    assertEquals(1, seen.dropCount);
  }

  @Test void periodTableWithoutAYearStillDefersToItsGate() throws IOException {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("quarter", listDimension("quarter", "2020Q1", "2020Q2"));
    EtlPipelineConfig config =
        config("hash", "https://example.invalid/{quarter}", dims, "quarter", null);
    run(config);
    seen.clear();

    run(config);

    assertEquals(2, seen.fetchCount);
  }

  @Test void sourceSkippedUnitDoesNotHoldALoadedPastYearOpen() throws IOException {
    EtlPipelineConfig config = stateTable(2020, 2021);
    seen.skipping.add("2020/B");
    run(config);
    seen.clear();

    run(config);

    // 2021 is the newest published year, so the lookback checks it; 2020 is closed.
    assertEquals(years(2021, 2021), seen.fetched);
    assertEquals(years(2021, 2021), seen.cacheDropped);
  }

  @Test void sourceSkippedUnitInTheCurrentYearStaysPending() throws IOException {
    EtlPipelineConfig config = stateTable(2026, 2026);
    seen.skipping.add("2026/B");
    run(config);
    seen.clear();

    run(config);

    assertTrue(seen.fetchedUnits.contains("2026/B"));
  }

  @Test void yearTheSourceSkipsEntirelyStaysPending() throws IOException {
    EtlPipelineConfig config = stateTable(2020, 2021);
    seen.skipping.add("2020/A");
    seen.skipping.add("2020/B");
    run(config);
    seen.clear();

    run(config);

    assertTrue(seen.fetchedUnits.contains("2020/A"));
    assertTrue(seen.fetchedUnits.contains("2020/B"));
  }

  @Test void sourceSkippedUnitStaysPendingWithoutAFreshnessGate() throws IOException {
    EtlPipelineConfig gated = stateTable(2020, 2021);
    EtlPipelineConfig config = EtlPipelineConfig.builder()
        .name(gated.getName())
        .source(gated.getSource())
        .dimensions(gated.getDimensions())
        .materialize(gated.getMaterialize())
        .build();
    seen.skipping.add("2020/B");
    run(config);
    seen.clear();

    run(config);

    assertTrue(seen.fetchedUnits.contains("2020/B"));
  }

  @Test void partialYearIsNotClosed() {
    List<Map<String, String>> combos = new ArrayList<Map<String, String>>();
    combos.add(Collections.singletonMap("year", "2020"));
    combos.add(Collections.singletonMap("year", "2020"));
    combos.add(Collections.singletonMap("year", "2021"));
    combos.add(Collections.singletonMap("year", "2026"));

    Set<Integer> closed = ClosedYears.closedYears(combos, Collections.singleton(1),
        Collections.<Integer>emptySet());

    assertEquals(Collections.singleton(2021), closed);
  }

  @Test void anUnchangedYearIsSkippedWholeByItsChangeDetector() throws IOException {
    EtlPipelineConfig config = detectedTable(null);
    run(config);
    assertEquals(new TreeSet<String>(Arrays.asList("2025/A", "2025/B", "2026/A", "2026/B")),
        seen.writtenUnits);
    seen.clear();

    EtlResult result = run(config);

    assertTrue(result.isSkippedEntirePipeline());
    seen.assertUntouched();
  }

  @Test void aChangedYearIsReloadedWhole() throws IOException {
    EtlPipelineConfig config = detectedTable(null);
    run(config);
    seen.clear();
    Detector.signals.put(2026, "v2");

    run(config);

    assertEquals(new TreeSet<String>(Arrays.asList("2026/A", "2026/B")), seen.writtenUnits);
    seen.clear();

    run(config);

    seen.assertUntouched();
  }

  @Test void anOldLoadIsRepeatedWhateverTheDetectorSays() throws IOException {
    EtlPipelineConfig config = detectedTable(30);
    run(config);
    seen.clear();
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 10, 14));
    run(config);
    seen.assertUntouched();
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 10, 15));

    run(config);

    assertEquals(years(2025, 2026), seen.written);
  }

  @Test void aFailedReloadIsRepeatedOnTheNextRun() throws IOException {
    EtlPipelineConfig config = detectedTable(null);
    run(config);
    seen.clear();
    Detector.signals.put(2026, "v2");
    seen.failing.add("2026/B");
    run(config);
    seen.clear();
    seen.failing.clear();

    run(config);

    assertTrue(seen.writtenUnits.containsAll(Arrays.asList("2026/A", "2026/B")));
  }

  @Test void anUnpublishedYearIsLeftOutUntilTheSourcePublishesIt() throws IOException {
    EtlPipelineConfig config = detectedTable(null);
    Detector.unpublished.add(2026);

    run(config);

    assertEquals(years(2025, 2025), seen.fetched);
    seen.clear();
    Detector.unpublished.clear();

    run(config);

    assertEquals(years(2026, 2026), seen.written);
  }

  @Test void aForcedRunOfOnlyUnpublishedYearsFetchesNothing() throws IOException {
    EtlPipelineConfig config = detectedTable(null);
    Detector.unpublished.add(2025);
    Detector.unpublished.add(2026);
    System.setProperty("GOVDATA_FORCE_REPROCESS_TABLES", PIPE);

    run(config);

    seen.assertUntouched();
  }

  @Test void aForcedRunRecordsWhatItLoaded() throws IOException {
    EtlPipelineConfig config = detectedTable(30);
    System.setProperty("GOVDATA_FORCE_REPROCESS_TABLES", PIPE);
    run(config);
    System.clearProperty("GOVDATA_FORCE_REPROCESS_TABLES");
    seen.clear();

    run(config);

    seen.assertUntouched();
  }

  // ===== Fixtures =====

  private EtlResult run(final EtlPipelineConfig config) throws IOException {
    final RecordingHttpSource source = new RecordingHttpSource(config.getSource(), seen);
    DataProvider provider = new DataProvider() {
      @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig c,
          Map<String, String> variables) throws IOException {
        seen.fetched(variables);
        String unit = Recorder.unit(variables);
        if (seen.skipping.contains(unit)) {
          throw new SkippedBatchException("HTTP 400 (skipped): " + unit);
        }
        if (seen.failing.contains(unit)) {
          throw new IOException("source unavailable for " + unit);
        }
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("value", unit);
        return new ArrayList<Map<String, Object>>(Collections.singletonList(row)).iterator();
      }
    };
    DataWriter writer = new DataWriter() {
      @Override public long write(EtlPipelineConfig c, Iterator<Map<String, Object>> data,
          Map<String, String> variables) {
        seen.written(variables);
        long count = 0;
        while (data.hasNext()) {
          data.next();
          count++;
        }
        return count;
      }
    };
    EtlPipeline pipeline =
        new EtlPipeline(config, new LocalFileStorageProvider(), tempDir.toString(), null, tracker,
            provider, writer) {
          @Override protected DataSource createDataSource(EtlPipelineConfig c,
              boolean forceReprocessAll) {
            return source;
          }
        };
    return pipeline.execute();
  }

  @Test void aDimensionValueAddedLaterIsLoadedIntoClosedYears() throws IOException {
    run(stateTable(2020, 2026, "A", "B"));
    seen.clear();

    run(stateTable(2020, 2026, "A", "B", "C"));

    for (String year : years(2020, 2026)) {
      assertTrue(seen.writtenUnits.contains(year + "/C"), year + "/C is loaded");
    }
    assertTrue(!seen.fetchedUnits.contains("2020/A"), "loaded units of a closed year stay closed");
  }

  @Test void aRestampedDimensionDoesNotReopenClosedYears() throws IOException {
    run(stampedTable("2026-11", 2020, 2026));
    seen.clear();

    run(stampedTable("2026-12", 2020, 2026));

    assertEquals(years(2026, 2026), seen.fetched);
  }

  private static Set<String> years(int from, int to) {
    Set<String> years = new TreeSet<String>();
    for (int y = from; y <= to; y++) {
      years.add(String.valueOf(y));
    }
    return years;
  }

  private static DimensionConfig listDimension(String name, String... values) {
    return DimensionConfig.builder().name(name).type(DimensionType.LIST)
        .values(Arrays.asList(values)).build();
  }

  private static DimensionConfig yearDimension(int from, int to) {
    return DimensionConfig.builder().name("year").type(DimensionType.YEAR_RANGE)
        .start(from).end(to).build();
  }

  private EtlPipelineConfig yearTable(String type, int from, int to, Integer lookback) {
    return yearTable(type, "https://example.invalid/{year}", from, to, lookback);
  }

  private EtlPipelineConfig yearTable(String type, String url, int from, int to,
      Integer lookback) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("year", yearDimension(from, to));
    return config(type, url, dims, "year", lookback);
  }

  private EtlPipelineConfig flooredYearTable(int from, int to, int minYear, int lookback) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("year", DimensionConfig.builder().name("year").type(DimensionType.YEAR_RANGE)
        .start(from).end(to).minYear(minYear).build());
    return config("hash", "https://example.invalid/{year}", dims, "year", lookback);
  }

  /** Two states per year, both in the year's partition. */
  private EtlPipelineConfig stateTable(int from, int to) {
    return stateTable(from, to, "A", "B");
  }

  private EtlPipelineConfig stateTable(int from, int to, String... states) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("state", listDimension("state", states));
    dims.put("year", yearDimension(from, to));
    return config("hash", "https://example.invalid/{state}/{year}", dims, "year", null);
  }

  /** A year table carrying a one-valued cache-buster dimension. */
  private EtlPipelineConfig stampedTable(String stamp, int from, int to) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("refresh_month", listDimension("refresh_month", stamp));
    dims.put("year", yearDimension(from, to));
    return config("hash", "https://example.invalid/{year}?m={refresh_month}", dims, "year", null);
  }

  private EtlPipelineConfig config(String type, String url, Map<String, DimensionConfig> dims,
      String partitionColumn, Integer lookback) {
    Map<String, Object> freshness = new HashMap<String, Object>();
    freshness.put("type", type);
    return EtlPipelineConfig.builder()
        .name(PIPE)
        .source(HttpSourceConfig.builder().url(url).build())
        .dimensions(dims)
        .materialize(MaterializeConfig.builder()
            .format(MaterializeConfig.Format.PARQUET)
            .partition(MaterializePartitionConfig.builder()
                .columns(Collections.singletonList(partitionColumn))
                .build())
            .output(MaterializeOutputConfig.builder().location(tempDir.toString()).build())
            .build())
        .freshness(FreshnessConfig.fromMap(freshness))
        .lookbackPeriods(lookback)
        .build();
  }

  /** Two states for each of 2025 and 2026, checked by {@link Detector}. */
  private EtlPipelineConfig detectedTable(Integer fullReloadDays) {
    Detector.signals.clear();
    Detector.unpublished.clear();
    Map<String, Object> detection = new HashMap<String, Object>();
    detection.put("detector", Detector.class.getName());
    detection.put("fullReloadDays", fullReloadDays);
    EtlPipelineConfig base = stateTable(2025, 2026);
    return EtlPipelineConfig.builder()
        .name(PIPE)
        .source(base.getSource())
        .dimensions(base.getDimensions())
        .materialize(base.getMaterialize())
        .lookbackPeriods(2)
        .changeDetection(ChangeDetectionConfig.fromMap(PIPE, detection))
        .build();
  }

  /** Compares a per-year signal the test sets with the one recorded at the last load. */
  public static final class Detector implements PartitionChangeDetector {
    static final Map<Integer, String> signals = new ConcurrentHashMap<Integer, String>();

    static final Set<Integer> unpublished = new HashSet<Integer>();

    @Override public Result check(Request request) {
      if (unpublished.contains(request.year())) {
        return Result.unpublished("not yet");
      }
      String signal = signals.containsKey(request.year()) ? signals.get(request.year()) : "v1";
      Map<String, String> tokens = Collections.singletonMap("signal", signal);
      return signal.equals(request.token("signal"))
          ? Result.unchanged("same signal", tokens) : Result.changed("new signal", tokens);
    }
  }

  /** What a run asked of the source, the raw cache and the writer. */
  private static final class Recorder {
    final Set<String> probed = new TreeSet<String>();
    final Set<String> fetched = new TreeSet<String>();
    final Set<String> cacheDropped = new TreeSet<String>();
    final Set<String> written = new TreeSet<String>();
    final Set<String> fetchedUnits = new TreeSet<String>();
    final Set<String> writtenUnits = new TreeSet<String>();
    final Set<String> skipping = new HashSet<String>();
    final Set<String> failing = new HashSet<String>();
    int fetchCount;
    int dropCount;

    static String unit(Map<String, String> v) {
      return v.get("year") + "/" + v.get("state");
    }

    private static String year(Map<String, String> v) {
      return String.valueOf(v.get("year"));
    }

    synchronized void fetched(Map<String, String> v) {
      fetchCount++;
      fetched.add(year(v));
      fetchedUnits.add(unit(v));
    }

    synchronized void written(Map<String, String> v) {
      written.add(year(v));
      writtenUnits.add(unit(v));
    }

    synchronized void dropped(Map<String, String> v) {
      dropCount++;
      cacheDropped.add(year(v));
    }

    synchronized void probed(Map<String, String> v) {
      probed.add(year(v));
    }

    synchronized void clear() {
      probed.clear();
      fetched.clear();
      cacheDropped.clear();
      written.clear();
      fetchedUnits.clear();
      writtenUnits.clear();
      fetchCount = 0;
      dropCount = 0;
    }

    void assertUntouched() {
      assertEquals(Collections.emptySet(), probed);
      assertEquals(Collections.emptySet(), fetched);
      assertEquals(Collections.emptySet(), cacheDropped);
      assertEquals(Collections.emptySet(), written);
    }
  }

  /** Answers every probe with one constant ETag and records probes and cache drops. */
  private static final class RecordingHttpSource extends HttpSource {
    private final Recorder seen;

    RecordingHttpSource(HttpSourceConfig config, Recorder seen) {
      super(config);
      this.seen = seen;
    }

    @Override public ProbeResult probe(FreshnessConfig freshness, Map<String, String> variables) {
      if (freshness.getType() == FreshnessConfig.Type.HASH) {
        return new ProbeResult(null, null);
      }
      seen.probed(variables);
      return new ProbeResult(Collections.singletonMap("ETag", "\"v1\""), null);
    }

    @Override public void invalidateRawCache(Map<String, String> variables) {
      seen.dropped(variables);
    }
  }

  /** In-memory tracker holding combo completions, period markers and freshness tokens. */
  private static final class MemoryTracker implements IncrementalTracker {
    private final Set<Map<String, String>> processed =
        Collections.newSetFromMap(new ConcurrentHashMap<Map<String, String>, Boolean>());
    private final Set<String> periods =
        Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private final Map<String, String> tokens = new ConcurrentHashMap<String, String>();

    @Override public String getFreshnessToken(String key) {
      return tokens.get(key);
    }

    @Override public void putFreshnessToken(String key, String token) {
      if (token != null) {
        tokens.put(key, token);
      }
    }

    @Override public boolean isPeriodComplete(String name, Map<String, String> values) {
      return periods.contains(IncrementalTracker.periodCompletionKey(name, values));
    }

    @Override public void markPeriodComplete(String name, Map<String, String> values) {
      periods.add(IncrementalTracker.periodCompletionKey(name, values));
    }

    @Override public boolean isProcessed(String name, String source, Map<String, String> keys) {
      return processed.contains(keys);
    }

    @Override public boolean isProcessedWithTtl(String name, String source,
        Map<String, String> keys, long ttlMillis) {
      return processed.contains(keys);
    }

    @Override public void markProcessed(String name, String source, Map<String, String> keys,
        String target) {
      processed.add(new LinkedHashMap<String, String>(keys));
    }

    @Override public void markProcessedWithError(String name, String source,
        Map<String, String> keys, String target, String error) {
      processed.remove(keys);
    }

    @Override public Set<Map<String, String>> getProcessedKeyValues(String name) {
      return processed;
    }

    @Override public Set<Integer> filterUnprocessed(String name, String source,
        List<Map<String, String>> combinations) {
      Set<Integer> pending = new HashSet<Integer>();
      for (int i = 0; i < combinations.size(); i++) {
        if (!processed.contains(combinations.get(i))) {
          pending.add(i);
        }
      }
      return pending;
    }

    @Override public void invalidate(String name, Map<String, String> keys) {
      processed.remove(keys);
    }

    @Override public void invalidateAll(String name) {
      processed.clear();
    }

    @Override public boolean isTableComplete(String name, String signature) {
      return false;
    }

    @Override public void markTableComplete(String name, String signature) {
    }

    @Override public void invalidateTableCompletion(String name) {
    }

    @Override public void clearAllCompletions() {
      processed.clear();
      periods.clear();
    }
  }
}
