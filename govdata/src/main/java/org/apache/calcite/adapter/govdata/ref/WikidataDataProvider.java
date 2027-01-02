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
// storage-provider-guard:ignore-file -- the dump staging directory is a local disk by design (govdata-ops#1611)
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * DataProvider for {@code ref.wikidata_items}, {@code ref.wikidata_aliases} and
 * {@code ref.wikidata_external_ids}, read from a locally staged Wikidata JSON dump.
 *
 * <p>The dump is read once per date: the first table to ask runs {@link WikidataFilter} and writes
 * {@code wikidata-<date>-filtered-<filter version>.jsonl.gz} next to it; the other two tables, and
 * later runs, stream rows from that file. The dump bypasses the raw cache, which replays and hashes
 * whole HTTP responses and is not built for an object of this size.
 */
public class WikidataDataProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(WikidataDataProvider.class);

  /** Decompression is the bottleneck, so more parser threads than this add nothing. */
  private static final int MAX_PARSER_THREADS = 8;

  /** FileLock is per JVM, so threads of one JVM are serialised here first. */
  private static final Object FILTER_MONITOR = new Object();

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String date = variables.get("week");
    if (date == null || date.isEmpty()) {
      throw new IOException("WikidataDataProvider: no 'week' (dump date) in " + variables);
    }
    String table = config.getName();
    if (!"wikidata_items".equals(table) && !"wikidata_aliases".equals(table)
        && !"wikidata_external_ids".equals(table)) {
      throw new IOException("WikidataDataProvider: unknown table " + table);
    }
    Path directory =
        WikidataDumps.directory(config.getSource().getParameters().get("dumpDir"));
    WikidataFilter filter = WikidataFilter.load();
    return new Rows(filtered(directory, date, filter), table, filter);
  }

  /** The filtered file of a dump, built if absent. */
  static Path filtered(Path directory, String date, WikidataFilter filter) throws IOException {
    Path target =
        directory.resolve("wikidata-" + date + "-filtered-" + filter.version() + ".jsonl.gz");
    synchronized (FILTER_MONITOR) {
      try (FileChannel channel = FileChannel.open(directory.resolve(".filter.lock"),
               StandardOpenOption.CREATE, StandardOpenOption.WRITE);
           FileLock lock = channel.lock()) {
        if (Files.exists(target)) {
          LOGGER.info("Wikidata: reusing filtered dump {}", target);
          return target;
        }
        Path dump = WikidataDumps.dump(directory, date);
        if (!Files.isRegularFile(dump)) {
          throw new IOException("Wikidata dump not found: " + dump);
        }
        Path partial = directory.resolve(target.getFileName() + ".partial");
        int threads =
            Math.min(MAX_PARSER_THREADS, Runtime.getRuntime().availableProcessors());
        filter.filter(dump, partial, threads);
        Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
        return target;
      }
    }
  }

  /** Lazy rows of one table from the filtered file. */
  private static final class Rows implements Iterator<Map<String, Object>>, Closeable {
    private final Path file;
    private final String table;
    private final WikidataFilter filter;
    private final Deque<Map<String, Object>> buffered = new ArrayDeque<Map<String, Object>>();
    private BufferedReader reader;

    Rows(Path file, String table, WikidataFilter filter) throws IOException {
      this.file = file;
      this.table = table;
      this.filter = filter;
      this.reader = new BufferedReader(
          new InputStreamReader(new GZIPInputStream(Files.newInputStream(file), 1 << 16),
              StandardCharsets.UTF_8));
    }

    @Override public boolean hasNext() {
      try {
        while (buffered.isEmpty() && reader != null) {
          String line = reader.readLine();
          if (line == null) {
            close();
          } else {
            add(MAPPER.readTree(line));
          }
        }
      } catch (IOException e) {
        throw new UncheckedIOException("Cannot read " + file, e);
      }
      return !buffered.isEmpty();
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return buffered.remove();
    }

    @Override public void close() throws IOException {
      if (reader != null) {
        BufferedReader open = reader;
        reader = null;
        open.close();
      }
    }

    private void add(JsonNode item) {
      String qid = item.required("qid").asText();
      if ("wikidata_items".equals(table)) {
        List<String> classes = new ArrayList<String>();
        for (JsonNode c : item.required("instance_of")) {
          classes.add(c.asText());
        }
        Map<String, Object> row = row(qid);
        row.put("label_en", text(item.required("label")));
        row.put("description_en", text(item.required("description")));
        row.put("instance_of_qids", classes.isEmpty() ? null : String.join(",", classes));
        buffered.add(row);
      } else if ("wikidata_aliases".equals(table)) {
        Set<String> tickers = new HashSet<String>();
        for (JsonNode id : item.required("ids")) {
          if (WikidataFilter.TICKER.equals(id.required("p").asText())) {
            tickers.add(id.required("v").asText());
          }
        }
        for (JsonNode alias : item.required("aliases")) {
          Map<String, Object> row = row(qid);
          String value = alias.required("v").asText();
          row.put("alias_en", value);
          row.put("alias_source", alias.required("s").asText());
          row.put("alias_kind", WikidataAliasKind.of(value, tickers));
          buffered.add(row);
        }
      } else {
        for (JsonNode id : item.required("ids")) {
          String property = id.required("p").asText();
          Map<String, Object> row = row(qid);
          row.put("property_id", property);
          row.put("property_label", filter.propertyLabel(property));
          row.put("value", id.required("v").asText());
          row.put("is_ended", id.required("ended").asBoolean());
          buffered.add(row);
        }
      }
    }

    private static Map<String, Object> row(String qid) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("qid", qid);
      return row;
    }

    private static String text(JsonNode node) {
      return node.isNull() ? null : node.asText();
    }
  }
}
