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
package org.apache.calcite.adapter.govdata.cyber.vuln;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Streams OSV (Open Source Vulnerabilities) per-ecosystem ZIP archives.
 *
 * <p>Fetches {@code {source url}/{ecosystem}/all.zip}. Each ZIP contains one JSON file per
 * vulnerability record. The {@code ecosystem} is a dimension: the engine fans out one
 * combination per ecosystem and this transformer standardizes exactly one ecosystem per
 * invocation, read from {@code context.getDimensionValues().get("ecosystem")}.
 *
 * <p>The archive is staged in a temporary file and read one entry per row, so heap use does not
 * grow with the number of records in an ecosystem. The returned iterator is {@link Closeable};
 * closing or exhausting it removes the temporary file.
 */
public class OsvResponseTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(OsvResponseTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final TypeReference<Map<String, Object>> ROW_TYPE =
      new TypeReference<Map<String, Object>>() { };

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String ecosystem = context.getDimensionValues().get("ecosystem");
    if (ecosystem == null || ecosystem.trim().isEmpty()) {
      throw new IllegalStateException(
          "OSV: missing required dimension value 'ecosystem'; "
          + "the engine must fan out one combination per ecosystem");
    }
    String eco = ecosystem.trim();
    String url = context.getUrl() + "/" + eco + "/all.zip";
    return new RecordIterator(download(url, context), eco);
  }

  /** Downloads the archive to a temporary file and opens it for deletion on close. */
  private ZipFile download(String url, RequestContext context) throws IOException {
    LOGGER.info("OSV: fetching {}", url);
    Path file = Files.createTempFile("osv-", ".zip");
    boolean opened = false;
    try {
      SharedHttpClient.Response conn =
          RetryableHttp.openWithRetry(url, null, context.getRateLimit(), true);
      try (InputStream in = conn.getInputStream()) {
        Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
      } finally {
        conn.disconnect();
      }
      ZipFile zip = new ZipFile(file.toFile(), ZipFile.OPEN_READ | ZipFile.OPEN_DELETE);
      opened = true;
      return zip;
    } finally {
      if (!opened) {
        Files.delete(file);
      }
    }
  }

  /** One row per {@code .json} entry of the archive, parsed on demand. */
  private final class RecordIterator implements Iterator<Map<String, Object>>, Closeable {
    private final ZipFile zip;
    private final Enumeration<? extends ZipEntry> entries;
    private final String ecosystem;
    private ZipEntry pending;
    private boolean closed;
    private int count;

    RecordIterator(ZipFile zip, String ecosystem) {
      this.zip = zip;
      this.entries = zip.entries();
      this.ecosystem = ecosystem;
    }

    @Override public boolean hasNext() {
      while (pending == null && !closed && entries.hasMoreElements()) {
        ZipEntry entry = entries.nextElement();
        if (!entry.isDirectory() && entry.getName().endsWith(".json")) {
          pending = entry;
        }
      }
      if (pending == null && !closed) {
        LOGGER.info("OSV: processed {} records for ecosystem {}", count, ecosystem);
        try {
          close();
        } catch (IOException e) {
          throw new UncheckedIOException("OSV: failed to close archive for " + ecosystem, e);
        }
      }
      return pending != null;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      ZipEntry entry = pending;
      pending = null;
      try (InputStream in = zip.getInputStream(entry)) {
        ObjectNode row = flattenRecord(MAPPER.readTree(in), ecosystem);
        count++;
        return MAPPER.convertValue(row, ROW_TYPE);
      } catch (IOException e) {
        throw new UncheckedIOException("OSV: unreadable entry " + entry.getName()
            + " in ecosystem " + ecosystem, e);
      }
    }

    @Override public void close() throws IOException {
      if (!closed) {
        closed = true;
        pending = null;
        zip.close();
      }
    }
  }

  private ObjectNode flattenRecord(JsonNode record, String ecosystem) {
    String osvId = textOrNull(record, "id");
    if (osvId == null) {
      throw new IllegalStateException("OSV: record without 'id' in ecosystem " + ecosystem);
    }

    ObjectNode row = MAPPER.createObjectNode();
    row.put("osv_id", osvId);
    row.put("modified", textOrNull(record, "modified"));
    row.put("published", textOrNull(record, "published"));
    row.put("withdrawn", textOrNull(record, "withdrawn"));
    row.put("aliases", joinArray(record.path("aliases")));
    row.put("summary", textOrNull(record, "summary"));
    row.put("details", textOrNull(record, "details"));
    row.put("schema_version", textOrNull(record, "schema_version"));
    row.put("ecosystem", ecosystem);

    // severity: use first entry
    JsonNode severity = record.path("severity");
    if (severity.isArray() && severity.size() > 0) {
      JsonNode first = severity.get(0);
      row.put("severity_type", textOrNull(first, "type"));
      row.put("severity_score", textOrNull(first, "score"));
    } else {
      row.putNull("severity_type");
      row.putNull("severity_score");
    }

    // package info: use first affected entry
    JsonNode affected = record.path("affected");
    if (affected.isArray() && affected.size() > 0) {
      JsonNode firstAffected = affected.get(0);
      JsonNode pkg = firstAffected.path("package");
      row.put("package_name", textOrNull(pkg, "name"));
      row.put("package_purl", textOrNull(firstAffected, "package_purl") != null
          ? textOrNull(firstAffected, "package_purl")
          : buildPurl(pkg, ecosystem));
    } else {
      row.putNull("package_name");
      row.putNull("package_purl");
    }

    // database_specific as JSON blob
    JsonNode dbSpecific = record.path("database_specific");
    row.put("database_specific", dbSpecific.isMissingNode() ? null : dbSpecific.toString());

    return row;
  }

  private String buildPurl(JsonNode pkg, String ecosystem) {
    String name = textOrNull(pkg, "name");
    if (name == null) {
      return null;
    }
    String eco = textOrNull(pkg, "ecosystem");
    if (eco == null) {
      eco = ecosystem;
    }
    return "pkg:" + eco.toLowerCase() + "/" + name;
  }

  private String joinArray(JsonNode arrayNode) {
    if (!arrayNode.isArray() || arrayNode.size() == 0) {
      return null;
    }
    List<String> items = new ArrayList<String>();
    for (JsonNode item : arrayNode) {
      String val = item.asText(null);
      if (val != null && !val.isEmpty()) {
        items.add(val);
      }
    }
    if (items.isEmpty()) {
      return null;
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < items.size(); i++) {
      if (i > 0) {
        sb.append("|");
      }
      sb.append(items.get(i));
    }
    return sb.toString();
  }

  private static String textOrNull(JsonNode node, String field) {
    JsonNode v = node.get(field);
    if (v == null || v.isNull() || v.isMissingNode()) {
      return null;
    }
    String t = v.asText();
    return t.isEmpty() ? null : t;
  }
}
