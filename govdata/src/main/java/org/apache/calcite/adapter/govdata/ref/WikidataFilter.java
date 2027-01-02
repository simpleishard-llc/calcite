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

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.LongAdder;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Streams a Wikidata JSON entity dump and keeps the items used for entity resolution, one compact
 * JSON object per line.
 *
 * <p>An item is kept when it carries at least one identifier property marked {@code selects} in
 * {@code /ref/wikidata-filter.json} (a property that joins a column held elsewhere in govdata), or
 * when its country (P17) is the United States and it is an instance of (P31) one of the classes
 * listed there. A kept item carries every listed identifier, selecting or not. Deprecated-rank
 * statements are ignored. A ticker symbol (P249) is read both as a direct statement and as a
 * qualifier of a stock exchange (P414) statement. An identifier value is {@code ended} when every
 * statement carrying it has an end time (P582).
 *
 * <p>Wikidata holds a name that is the same in many languages once, under the language code
 * {@code mul}, so labels and aliases are read from both {@code en} and {@code mul}: the label is the
 * English one, else the {@code mul} one, and an alias records which of the two lists it ({@code en},
 * {@code mul} or {@code both}). Descriptions are English.
 *
 * <p>Output line: {@code {"qid":..,"label":..,"description":..,"instance_of":[..],
 * "aliases":[{"v":..,"s":..}],"ids":[{"p":..,"v":..,"ended":..}]}}.
 */
final class WikidataFilter {

  private static final Logger LOGGER = LoggerFactory.getLogger(WikidataFilter.class);

  private static final String RESOURCE = "/ref/wikidata-filter.json";
  private static final String UNITED_STATES = "Q30";
  static final String TICKER = "P249";
  private static final String INSTANCE_OF = "P31";
  private static final String COUNTRY = "P17";
  private static final String STOCK_EXCHANGE = "P414";
  private static final String END_TIME = "P582";
  private static final String ENGLISH = "en";
  /** Wikidata's language code for values that apply to many languages. */
  private static final String MULTIPLE_LANGUAGES = "mul";
  private static final String BOTH = "both";
  /** Bytes of dump text handed to one parser task. */
  private static final int BATCH_BYTES = 4 << 20;
  private static final long PROGRESS_BYTES = 50L << 30;

  /** Bump when the output of the filter changes without a change to the resource. */
  private static final String LOGIC_VERSION = "2";

  private static final JsonFactory FACTORY = new JsonFactory();

  /** Identifier properties by id, in resource order, mapped to their English label. */
  private final Map<String, String> propertyLabels = new LinkedHashMap<String, String>();
  private final Set<String> selecting = new HashSet<String>();
  private final Set<String> usClasses = new HashSet<String>();
  private final String version;

  private WikidataFilter(byte[] resource) throws IOException {
    JsonNode root = new ObjectMapper().readTree(resource);
    for (JsonNode p : root.required("properties")) {
      String id = p.required("id").asText();
      propertyLabels.put(id, p.required("label").asText());
      if (p.required("selects").asBoolean()) {
        selecting.add(id);
      }
    }
    for (JsonNode c : root.required("usClasses")) {
      usClasses.add(c.required("qid").asText());
    }
    if (selecting.isEmpty() || usClasses.isEmpty()) {
      throw new IOException(RESOURCE + " lists no selecting property or no class");
    }
    version = digest(resource);
  }

  /** Loads the filter from the bundled resource. */
  static WikidataFilter load() throws IOException {
    InputStream in = WikidataFilter.class.getResourceAsStream(RESOURCE);
    if (in == null) {
      throw new IOException("Missing classpath resource " + RESOURCE);
    }
    try (InputStream stream = in) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = stream.read(buf)) > 0) {
        out.write(buf, 0, n);
      }
      return new WikidataFilter(out.toByteArray());
    }
  }

  /** Short digest of the resource and filter logic; names the cached filter output. */
  String version() {
    return version;
  }

  /** English label of a listed identifier property. */
  String propertyLabel(String propertyId) {
    String label = propertyLabels.get(propertyId);
    if (label == null) {
      throw new IllegalStateException("Property " + propertyId + " is not listed in " + RESOURCE);
    }
    return label;
  }

  private static String digest(byte[] resource) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      md.update(LOGIC_VERSION.getBytes(StandardCharsets.UTF_8));
      byte[] d = md.digest(resource);
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < 6; i++) {
        sb.append(String.format("%02x", d[i] & 0xff));
      }
      return sb.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }

  /**
   * Filters a gzip dump into a gzip JSON-lines file.
   *
   * @param dump the {@code wikidata-YYYYMMDD-all.json.gz} dump
   * @param target output file, overwritten
   * @param threads parser threads; decompression runs on the calling thread
   * @return number of items kept
   * @throws IOException on a read, parse or write error, including a truncated dump, or when the
   *     dump yields no item at all
   */
  long filter(Path dump, Path target, int threads) throws IOException {
    long start = System.currentTimeMillis();
    LongAdder items = new LongAdder();
    LongAdder kept = new LongAdder();
    ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
      Thread t = new Thread(r, "wikidata-filter");
      t.setDaemon(true);
      return t;
    });
    try (InputStream in = new GZIPInputStream(
             new BufferedInputStream(Files.newInputStream(dump), 1 << 20), 1 << 20);
         OutputStream out = new BufferedOutputStream(
             new GZIPOutputStream(Files.newOutputStream(target), 1 << 16), 1 << 20)) {
      Deque<Future<byte[]>> pending = new ArrayDeque<Future<byte[]>>();
      List<byte[]> batch = new ArrayList<byte[]>();
      ByteArrayOutputStream line = new ByteArrayOutputStream(1 << 16);
      byte[] chunk = new byte[1 << 20];
      long batchBytes = 0;
      long read = 0;
      long nextProgress = PROGRESS_BYTES;
      int r;
      while ((r = in.read(chunk)) > 0) {
        read += r;
        int s = 0;
        for (int i = 0; i < r; i++) {
          if (chunk[i] == '\n') {
            line.write(chunk, s, i - s);
            byte[] l = line.toByteArray();
            line.reset();
            batch.add(l);
            batchBytes += l.length;
            s = i + 1;
            if (batchBytes >= BATCH_BYTES) {
              pending.add(pool.submit(task(batch, items, kept)));
              batch = new ArrayList<byte[]>();
              batchBytes = 0;
              // Bounds the lines held in memory to a few batches per thread.
              while (pending.size() > threads * 2) {
                out.write(result(pending.remove()));
              }
            }
          }
        }
        line.write(chunk, s, r - s);
        if (read >= nextProgress) {
          nextProgress += PROGRESS_BYTES;
          LOGGER.info("Wikidata filter: {} GB read, {} items, {} kept, {} s", read >> 30,
              items.sum(), kept.sum(), (System.currentTimeMillis() - start) / 1000);
        }
      }
      if (line.size() > 0) {
        batch.add(line.toByteArray());
      }
      pending.add(pool.submit(task(batch, items, kept)));
      while (!pending.isEmpty()) {
        out.write(result(pending.remove()));
      }
    } finally {
      pool.shutdownNow();
    }
    if (kept.sum() == 0) {
      throw new IOException("Wikidata filter kept no item from " + dump + " (" + items.sum()
          + " items read)");
    }
    LOGGER.info("Wikidata filter: kept {} of {} items from {} in {} s", kept.sum(), items.sum(),
        dump, (System.currentTimeMillis() - start) / 1000);
    return kept.sum();
  }

  private Callable<byte[]> task(final List<byte[]> lines, final LongAdder items,
      final LongAdder kept) {
    return () -> {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      for (byte[] line : lines) {
        Item item = parse(line);
        if (item == null) {
          continue;
        }
        items.increment();
        if (keeps(item)) {
          kept.increment();
          write(item, out);
        }
      }
      return out.toByteArray();
    };
  }

  private static byte[] result(Future<byte[]> future) throws IOException {
    try {
      return future.get();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted while filtering the Wikidata dump", e);
    } catch (ExecutionException e) {
      throw new IOException("Cannot parse the Wikidata dump: " + e.getCause(), e.getCause());
    }
  }

  private boolean keeps(Item item) {
    for (Identifier id : item.ids) {
      if (selecting.contains(id.property)) {
        return true;
      }
    }
    return item.countries.contains(UNITED_STATES)
        && !Collections.disjoint(item.instanceOf, usClasses);
  }

  private static final class Item {
    String qid;
    String type;
    String label;
    String description;
    /** Alias text to the language codes listing it: en, mul or both. */
    final Map<String, String> aliases = new LinkedHashMap<String, String>();
    final Set<String> instanceOf = new LinkedHashSet<String>();
    final Set<String> countries = new HashSet<String>();
    final List<Identifier> ids = new ArrayList<Identifier>();
    private final Map<String, Identifier> byKey = new LinkedHashMap<String, Identifier>();

    void alias(String value, String language) {
      String existing = aliases.get(value);
      if (existing == null) {
        aliases.put(value, language);
      } else if (!existing.equals(language)) {
        aliases.put(value, BOTH);
      }
    }

    /** Records one statement; a value stays ended only while every statement for it is ended. */
    void identifier(String property, String value, boolean ended) {
      String key = property + '\n' + value;
      Identifier existing = byKey.get(key);
      if (existing == null) {
        Identifier id = new Identifier(property, value, ended);
        byKey.put(key, id);
        ids.add(id);
      } else {
        existing.ended &= ended;
      }
    }
  }

  private static final class Identifier {
    final String property;
    final String value;
    boolean ended;

    Identifier(String property, String value, boolean ended) {
      this.property = property;
      this.value = value;
      this.ended = ended;
    }
  }

  /** Parses one dump line; null for the array brackets and for entities that are not items. */
  private Item parse(byte[] line) throws IOException {
    int len = line.length;
    while (len > 0 && (line[len - 1] == ',' || line[len - 1] == '\r')) {
      len--;
    }
    if (len < 2) {
      return null;
    }
    Item item = new Item();
    try (JsonParser p = FACTORY.createParser(line, 0, len)) {
      if (p.nextToken() != JsonToken.START_OBJECT) {
        throw new IOException("Dump line is not a JSON object");
      }
      while (p.nextToken() == JsonToken.FIELD_NAME) {
        String field = p.currentName();
        JsonToken value = p.nextToken();
        if ("id".equals(field)) {
          item.qid = p.getText();
        } else if ("type".equals(field)) {
          item.type = p.getText();
        } else if ("labels".equals(field)) {
          Map<String, String> labels = byLanguage(p);
          String english = labels.get(ENGLISH);
          item.label = english != null ? english : labels.get(MULTIPLE_LANGUAGES);
        } else if ("descriptions".equals(field)) {
          item.description = byLanguage(p).get(ENGLISH);
        } else if ("aliases".equals(field) && value == JsonToken.START_OBJECT) {
          aliases(p, item);
        } else if ("claims".equals(field) && value == JsonToken.START_OBJECT) {
          claims(p, item);
        } else {
          p.skipChildren();
        }
      }
      if (p.currentToken() != JsonToken.END_OBJECT) {
        throw new IOException("Dump line ends inside entity " + item.qid);
      }
    }
    return "item".equals(item.type) ? item : null;
  }

  private static boolean read(String language) {
    return ENGLISH.equals(language) || MULTIPLE_LANGUAGES.equals(language);
  }

  /**
   * The {@code en} and {@code mul} values of a {@code labels}/{@code descriptions} map, by language;
   * an empty map is serialised as {@code []}.
   */
  private static Map<String, String> byLanguage(JsonParser p) throws IOException {
    if (p.currentToken() != JsonToken.START_OBJECT) {
      p.skipChildren();
      return Collections.emptyMap();
    }
    Map<String, String> result = new LinkedHashMap<String, String>();
    while (p.nextToken() == JsonToken.FIELD_NAME) {
      String language = p.currentName();
      p.nextToken();
      if (!read(language)) {
        p.skipChildren();
        continue;
      }
      while (p.nextToken() == JsonToken.FIELD_NAME) {
        String field = p.currentName();
        p.nextToken();
        if ("value".equals(field)) {
          result.put(language, p.getText());
        } else {
          p.skipChildren();
        }
      }
    }
    return result;
  }

  private static void aliases(JsonParser p, Item item) throws IOException {
    while (p.nextToken() == JsonToken.FIELD_NAME) {
      String language = p.currentName();
      p.nextToken();
      if (!read(language)) {
        p.skipChildren();
        continue;
      }
      while (p.nextToken() == JsonToken.START_OBJECT) {
        while (p.nextToken() == JsonToken.FIELD_NAME) {
          String field = p.currentName();
          p.nextToken();
          if ("value".equals(field)) {
            item.alias(p.getText(), language);
          } else {
            p.skipChildren();
          }
        }
      }
    }
  }

  private void claims(JsonParser p, Item item) throws IOException {
    while (p.nextToken() == JsonToken.FIELD_NAME) {
      String property = p.currentName();
      p.nextToken();
      boolean wanted = INSTANCE_OF.equals(property) || COUNTRY.equals(property)
          || STOCK_EXCHANGE.equals(property) || propertyLabels.containsKey(property);
      if (!wanted) {
        p.skipChildren();
        continue;
      }
      while (p.nextToken() == JsonToken.START_OBJECT) {
        statement(p, property, item);
      }
    }
  }

  private static void statement(JsonParser p, String property, Item item) throws IOException {
    String value = null;
    String rank = null;
    boolean ended = false;
    List<String> tickers = new ArrayList<String>();
    while (p.nextToken() == JsonToken.FIELD_NAME) {
      String field = p.currentName();
      JsonToken token = p.nextToken();
      if ("mainsnak".equals(field)) {
        value = snak(p);
      } else if ("rank".equals(field)) {
        rank = p.getText();
      } else if ("qualifiers".equals(field) && token == JsonToken.START_OBJECT) {
        while (p.nextToken() == JsonToken.FIELD_NAME) {
          String qualifier = p.currentName();
          p.nextToken();
          if (TICKER.equals(qualifier) || END_TIME.equals(qualifier)) {
            while (p.nextToken() == JsonToken.START_OBJECT) {
              String v = snak(p);
              if (END_TIME.equals(qualifier)) {
                // "unknown value" as an end time still says the statement has ended.
                ended = true;
              } else if (v != null) {
                tickers.add(v);
              }
            }
          } else {
            p.skipChildren();
          }
        }
      } else {
        p.skipChildren();
      }
    }
    if ("deprecated".equals(rank)) {
      return;
    }
    if (STOCK_EXCHANGE.equals(property)) {
      for (String ticker : tickers) {
        item.identifier(TICKER, ticker, ended);
      }
    } else if (value != null) {
      if (INSTANCE_OF.equals(property)) {
        if (!ended) {
          item.instanceOf.add(value);
        }
      } else if (COUNTRY.equals(property)) {
        item.countries.add(value);
      } else {
        item.identifier(property, value, ended);
      }
    }
  }

  /** The datavalue of a snak as a string (item id, string or time); null for novalue/somevalue. */
  private static String snak(JsonParser p) throws IOException {
    String result = null;
    while (p.nextToken() == JsonToken.FIELD_NAME) {
      String field = p.currentName();
      p.nextToken();
      if (!"datavalue".equals(field)) {
        p.skipChildren();
        continue;
      }
      while (p.nextToken() == JsonToken.FIELD_NAME) {
        String inner = p.currentName();
        JsonToken token = p.nextToken();
        if (!"value".equals(inner)) {
          p.skipChildren();
        } else if (token == JsonToken.VALUE_STRING) {
          result = p.getText();
        } else if (token == JsonToken.START_OBJECT) {
          while (p.nextToken() == JsonToken.FIELD_NAME) {
            String key = p.currentName();
            p.nextToken();
            if ("id".equals(key) || "time".equals(key)) {
              result = p.getText();
            } else {
              p.skipChildren();
            }
          }
        } else {
          p.skipChildren();
        }
      }
    }
    return result;
  }

  private static void write(Item item, ByteArrayOutputStream out) throws IOException {
    try (JsonGenerator g = FACTORY.createGenerator(out)) {
      g.configure(JsonGenerator.Feature.AUTO_CLOSE_TARGET, false);
      g.writeStartObject();
      g.writeStringField("qid", item.qid);
      g.writeStringField("label", item.label);
      g.writeStringField("description", item.description);
      strings(g, "instance_of", item.instanceOf);
      g.writeArrayFieldStart("aliases");
      for (Map.Entry<String, String> alias : item.aliases.entrySet()) {
        g.writeStartObject();
        g.writeStringField("v", alias.getKey());
        g.writeStringField("s", alias.getValue());
        g.writeEndObject();
      }
      g.writeEndArray();
      g.writeArrayFieldStart("ids");
      for (Identifier id : item.ids) {
        g.writeStartObject();
        g.writeStringField("p", id.property);
        g.writeStringField("v", id.value);
        g.writeBooleanField("ended", id.ended);
        g.writeEndObject();
      }
      g.writeEndArray();
      g.writeEndObject();
    }
    out.write('\n');
  }

  private static void strings(JsonGenerator g, String name, Set<String> values)
      throws IOException {
    g.writeArrayFieldStart(name);
    for (String v : values) {
      g.writeString(v);
    }
    g.writeEndArray();
  }
}
