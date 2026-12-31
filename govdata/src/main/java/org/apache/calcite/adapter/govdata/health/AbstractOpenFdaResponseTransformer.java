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
package org.apache.calcite.adapter.govdata.health;
// storage-provider-guard:ignore-file - audited: all filesystem operations here target genuinely-local paths (temp / local cache / spill / local config), not object-store URIs.

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.MergedEnvelopeResponseTransformer;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Thin base class for openFDA response transformers.
 *
 * <p>Two input modes, both producing the same flattened output:
 * <ul>
 *   <li><b>Query API</b> — HttpSource handles pagination and passes one page's JSON at a
 *       time: {@code {"meta": {...}, "results": [...]}}.</li>
 *   <li><b>Bulk</b> — when the source URL ends in {@code .zip} (openFDA's
 *       {@code download.open.fda.gov} partition files), the transformer downloads and
 *       unzips the file itself and streams its {@code results[]} array. No API key, no
 *       pagination cap. The download retries throttling and server errors, and a body that
 *       fails part-way, per the source's {@code rateLimit}. A subclass that implements
 *       {@code StreamingResponseTransformer} returns {@link #streamBulkRows}, which is the
 *       only request made for the file and holds one record at a time. A streamed file must
 *       yield every record its own {@code meta.results.limit} declares, or the read fails.</li>
 * </ul>
 *
 * <p>Subclasses implement {@link #flattenRecord} to map one {@code results[i]} object
 * to the output row shape expected by the schema — identical for both modes.
 */
abstract class AbstractOpenFdaResponseTransformer implements MergedEnvelopeResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(AbstractOpenFdaResponseTransformer.class);
  static final ObjectMapper MAPPER = new ObjectMapper();

  @Override
  public String transform(String response, RequestContext context) {
    String url = context != null ? context.getUrl() : null;
    try {
      if (url != null && url.toLowerCase().endsWith(".zip")) {
        return transformBulkZip(url, context.getRateLimit());
      }
      JsonNode root = MAPPER.readTree(response);
      if (root.has("error")) {
        String msg = root.path("error").asText();
        LOGGER.warn("openFDA API error for {}: {}", getClass().getSimpleName(), msg);
        return "[]";
      }

      JsonNode results = root.path("results");
      if (!results.isArray() || results.size() == 0) {
        return "[]";
      }

      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode record : results) {
        flattenInto(record, out);
      }
      return out.toString();

    } catch (Exception e) {
      throw new RuntimeException(getClass().getSimpleName() + " transform failed for " + url, e);
    }
  }

  /** Downloads an openFDA bulk partition ZIP and flattens its records into one JSON array. */
  private String transformBulkZip(String url, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    ArrayNode out = MAPPER.createArrayNode();
    try (BulkRows rows = new BulkRows(url, rateLimit, false)) {
      while (rows.hasNext()) {
        out.add(MAPPER.valueToTree(rows.next()));
      }
    }
    return out.toString();
  }

  /**
   * Downloads the bulk partition ZIP of {@code context}'s URL and returns its flattened rows
   * lazily. The returned iterator is {@link Closeable} and removes the downloaded file when it
   * is exhausted or closed.
   *
   * <p>Reading fails when a record cannot be flattened, or when the number of records read
   * differs from the file's {@code meta.results.limit}.
   */
  protected Iterator<Map<String, Object>> streamBulkRows(RequestContext context)
      throws IOException {
    return new BulkRows(context.getUrl(), context.getRateLimit(), true);
  }

  /**
   * Rows of an already downloaded partition ZIP, verified complete like
   * {@link #streamBulkRows}, without the records whose position in {@code results[]} is set in
   * {@code excluded}. The returned iterator owns {@code zip} and removes it.
   */
  Iterator<Map<String, Object>> readPartition(String url, File zip, BitSet excluded)
      throws IOException {
    return new BulkRows(url, zip, true, excluded);
  }

  /** Receives the records of a partition file in {@code results[]} order. */
  interface RecordVisitor {
    void visit(int position, JsonNode record) throws IOException;
  }

  /**
   * Reads every record of a downloaded partition ZIP, leaving the file in place. Fails when
   * the number of records differs from the file's {@code meta.results.limit}.
   */
  static void scanPartition(String url, File zip, RecordVisitor visitor) throws IOException {
    try (ZipInputStream stream =
        new ZipInputStream(new BufferedInputStream(new FileInputStream(zip), 65536))) {
      ZipEntry entry;
      while ((entry = stream.getNextEntry()) != null) {
        if (entry.getName().toLowerCase().endsWith(".json")) {
          try (JsonParser parser = MAPPER.getFactory().createParser(stream)) {
            ResultsHeader header = seekResultsArray(parser);
            requireRecords(header, url);
            int position = 0;
            JsonToken token;
            while ((token = parser.nextToken()) != JsonToken.END_ARRAY) {
              if (token == null) {
                throw new IOException("results[] ends before its closing bracket in " + url);
              }
              visitor.visit(position++, MAPPER.readTree(parser));
            }
            verifyRecordCount(url, position, header.declaredRecords);
          }
          return;
        }
        stream.closeEntry();
      }
      throw new IOException("No .json entry in ZIP from " + url);
    }
  }

  /** Downloads {@code url} into a new staging file, retrying per {@code rateLimit}. */
  static File download(String url, String suffix, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    File file = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("openfda-", suffix);
    boolean downloaded = false;
    try {
      downloadToFile(url, file, rateLimit);
      downloaded = true;
      return file;
    } finally {
      if (!downloaded) {
        delete(file);
      }
    }
  }

  static void delete(File file) {
    if (file.exists() && !file.delete()) {
      LOGGER.warn("Could not delete downloaded openFDA file {}", file);
    }
  }

  /** Rows of one downloaded partition ZIP, parsed one {@code results[]} element at a time. */
  private final class BulkRows implements Iterator<Map<String, Object>>, Closeable {
    private final String url;
    private final File zip;
    private final boolean complete;
    private long declared = -1;
    private long read;
    private final BitSet excluded;
    private final ArrayDeque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private ZipInputStream zipStream;
    private JsonParser parser;
    private boolean done;

    BulkRows(String url, HttpSourceConfig.RateLimitConfig rateLimit, boolean complete)
        throws IOException {
      this(url, download(url, ".zip", rateLimit), complete, new BitSet());
    }

    BulkRows(String url, File zip, boolean complete, BitSet excluded) throws IOException {
      this.url = url;
      this.complete = complete;
      this.zip = zip;
      this.excluded = excluded;
      boolean opened = false;
      try {
        open();
        opened = true;
      } finally {
        if (!opened) {
          close();
        }
      }
    }

    /** Positions the parser inside the first JSON entry's {@code results[]} array. */
    private void open() throws IOException {
      zipStream = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip), 65536));
      ZipEntry entry;
      while ((entry = zipStream.getNextEntry()) != null) {
        if (entry.getName().toLowerCase().endsWith(".json")) {
          parser = MAPPER.getFactory().createParser(zipStream);
          ResultsHeader header = seekResultsArray(parser);
          declared = header.declaredRecords;
          if (complete) {
            boolean usable = false;
            try {
              requireRecords(header, url);
              usable = true;
            } finally {
              if (!usable) {
                close();
              }
            }
          }
          if (!header.found) {
            close();
          }
          return;
        }
        zipStream.closeEntry();
      }
      if (complete) {
        throw new IOException("No .json entry in ZIP from " + url);
      }
      LOGGER.warn("{} bulk: no .json entry in ZIP from {}",
          AbstractOpenFdaResponseTransformer.this.getClass().getSimpleName(), url);
      close();
    }

    private void fill() {
      try {
        while (pending.isEmpty() && !done) {
          JsonToken token = parser.nextToken();
          if (token == null) {
            throw new IOException("results[] ends before its closing bracket in " + url);
          }
          if (token == JsonToken.END_ARRAY) {
            if (complete) {
              verifyRecordCount(url, read, declared);
              LOGGER.info("openFDA partition complete: {} of {} declared records in {}",
                  read, declared, url);
            }
            close();
          } else {
            JsonNode record = MAPPER.readTree(parser);
            if (complete) {
              if (!excluded.get((int) read)) {
                addRows(flattenRecords(record), pending);
              }
              read++;
            } else {
              flattenInto(record, pending);
            }
          }
        }
      } catch (IOException e) {
        throw new UncheckedIOException("Failed reading openFDA partition " + url, e);
      }
    }

    @Override public boolean hasNext() {
      fill();
      return !pending.isEmpty();
    }

    @Override public Map<String, Object> next() {
      fill();
      if (pending.isEmpty()) {
        throw new NoSuchElementException();
      }
      return pending.poll();
    }

    @Override public void close() throws IOException {
      done = true;
      try {
        if (parser != null) {
          parser.close();
        }
        if (zipStream != null) {
          zipStream.close();
        }
      } finally {
        delete(zip);
      }
    }
  }

  /** What precedes a partition file's records. */
  private static final class ResultsHeader {
    /** Whether the parser is positioned inside the top-level {@code results} array. */
    private final boolean found;
    /** {@code meta.results.limit}, or -1 when the file does not state it. */
    private final long declaredRecords;

    ResultsHeader(boolean found, long declaredRecords) {
      this.found = found;
      this.declaredRecords = declaredRecords;
    }
  }

  /**
   * Advances the parser to the top-level {@code results} ARRAY, reading the record count of
   * the {@code meta} object on the way. openFDA also has a {@code meta.results} OBJECT
   * ({@code {skip,limit,total}}) that appears first in the stream, so a {@code results} field
   * that is not an array is skipped and scanning continues.
   */
  private static ResultsHeader seekResultsArray(JsonParser parser) throws IOException {
    long declared = -1;
    JsonToken token;
    while ((token = parser.nextToken()) != null) {
      if (token != JsonToken.FIELD_NAME) {
        continue;
      }
      if ("meta".equals(parser.currentName())) {
        parser.nextToken();
        JsonNode meta = MAPPER.readTree(parser);
        JsonNode limit = meta.path("results").path("limit");
        if (limit.isIntegralNumber()) {
          declared = limit.asLong();
        }
      } else if ("results".equals(parser.currentName())) {
        if (parser.nextToken() == JsonToken.START_ARRAY) {
          return new ResultsHeader(true, declared);
        }
        parser.skipChildren();
      }
    }
    return new ResultsHeader(false, declared);
  }

  private static void requireRecords(ResultsHeader header, String url) throws IOException {
    if (!header.found || header.declaredRecords < 0) {
      throw new IOException("No meta.results.limit and results[] array in " + url);
    }
  }

  private static void verifyRecordCount(String url, long read, long declared)
      throws IOException {
    if (read != declared) {
      throw new IOException("Read " + read + " of the " + declared
          + " records meta.results.limit declares in " + url);
    }
  }

  private void flattenInto(JsonNode record, ArrayNode out) {
    try {
      for (ObjectNode row : flattenRecords(record)) {
        out.add(row);
      }
    } catch (Exception e) {
      LOGGER.debug("Skipping malformed {} record: {}", getClass().getSimpleName(), e.getMessage());
    }
  }

  private void flattenInto(JsonNode record, ArrayDeque<Map<String, Object>> out) {
    ArrayNode rows = MAPPER.createArrayNode();
    flattenInto(record, rows);
    addRows(rows, out);
  }

  private static void addRows(Iterable<? extends JsonNode> rows,
      ArrayDeque<Map<String, Object>> out) {
    for (JsonNode row : rows) {
      @SuppressWarnings("unchecked")
      Map<String, Object> map = MAPPER.convertValue(row, LinkedHashMap.class);
      out.add(map);
    }
  }

  /**
   * Downloads {@code url} to {@code dest}. {@link RetryableHttp} retries the request; a body
   * that fails part-way is downloaded again, up to the same {@code maxRetries}.
   */
  private static void downloadToFile(String url, File dest,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    int attempt = 0;
    while (true) {
      SharedHttpClient.Response conn =
          RetryableHttp.openWithRetry(url, null, rateLimit, true);
      try (InputStream is = conn.getInputStream();
           OutputStream os = new BufferedOutputStream(new FileOutputStream(dest), 65536)) {
        byte[] buf = new byte[65536];
        int len;
        while ((len = is.read(buf)) > 0) {
          os.write(buf, 0, len);
        }
        return;
      } catch (IOException e) {
        if (rateLimit == null || attempt >= rateLimit.getMaxRetries()) {
          throw e;
        }
        LOGGER.warn("Download of {} failed part-way (attempt {}/{}): {}", url, attempt + 1,
            rateLimit.getMaxRetries() + 1, e.toString());
        RetryableHttp.backoffBeforeRetry(attempt++, rateLimit);
      } finally {
        conn.disconnect();
      }
    }
  }

  /** Map one results[] entry into the flat output row (the common one-row-per-application
   * case). Subclasses producing more than one row per entry (e.g. one per submission)
   * override {@link #flattenRecords} instead and can leave this unimplemented. */
  protected void flattenRecord(JsonNode record, ObjectNode row) {
    throw new UnsupportedOperationException(
        getClass().getSimpleName() + " must override flattenRecord or flattenRecords");
  }

  /** Map one results[] entry into one or more output rows. Default delegates to
   * {@link #flattenRecord} for the common one-row-per-application case. */
  protected java.util.List<ObjectNode> flattenRecords(JsonNode record) {
    ObjectNode row = MAPPER.createObjectNode();
    flattenRecord(record, row);
    return java.util.Collections.singletonList(row);
  }

  /** Get first string element of a JSON array node, or null. */
  protected static String firstText(JsonNode node, String fieldName) {
    JsonNode arr = node.path(fieldName);
    if (arr.isArray() && arr.size() > 0) {
      return nullIfEmpty(arr.get(0).asText(null));
    }
    return nullIfEmpty(arr.asText(null));
  }

  /** Get nested first-array-element: node.path(parent).path(child)[0]. */
  protected static String nestedFirstText(JsonNode node, String parent, String child) {
    JsonNode parentNode = node.path(parent);
    if (parentNode.isArray() && parentNode.size() > 0) {
      parentNode = parentNode.get(0);
    }
    return firstText(parentNode, child);
  }

  /** Join all string elements of a JSON array with commas. */
  protected static String joinArray(JsonNode node, String fieldName) {
    JsonNode arr = node.path(fieldName);
    if (!arr.isArray() || arr.size() == 0) {
      return null;
    }
    StringBuilder sb = new StringBuilder();
    for (JsonNode item : arr) {
      if (sb.length() > 0) {
        sb.append(", ");
      }
      sb.append(item.asText(""));
    }
    String result = sb.toString().trim();
    return result.isEmpty() ? null : result;
  }

  /** Put a string field, omitting null/blank values. */
  protected static void put(ObjectNode row, String key, String value) {
    if (value != null && !value.isEmpty()) {
      row.put(key, value);
    } else {
      row.putNull(key);
    }
  }

  protected static String text(JsonNode node, String fieldName) {
    return nullIfEmpty(node.path(fieldName).asText(null));
  }

  /**
   * Converts openFDA's own {@code MM/DD/YYYY} date presentation to ISO {@code YYYY-MM-DD} so
   * the column can be declared {@code type: date} — {@code CAST(... AS DATE)}/{@code EXTRACT}
   * don't accept the US form, and DuckDB's {@code strptime} isn't resolvable through Calcite.
   * Returns null (rather than throwing) for anything not matching {@code MM/DD/YYYY} exactly,
   * so a malformed source value drops out as a missing date instead of failing the whole row.
   */
  protected static String mmddyyyyToIso(String value) {
    if (value == null) {
      return null;
    }
    String[] parts = value.split("/");
    if (parts.length != 3) {
      return null;
    }
    try {
      int month = Integer.parseInt(parts[0]);
      int day = Integer.parseInt(parts[1]);
      int year = Integer.parseInt(parts[2]);
      if (month < 1 || month > 12 || day < 1 || day > 31 || year < 1900) {
        return null;
      }
      return String.format("%04d-%02d-%02d", year, month, day);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static String nullIfEmpty(String s) {
    if (s == null || s.isEmpty() || "null".equals(s)) {
      return null;
    }
    return s;
  }
}
