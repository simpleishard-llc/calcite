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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Shared row handling for the federal grazing layers. Every row is stamped with the UTC date the
 * layer was read ({@code as_of_date}), because the sources are current-state snapshots.
 *
 * <p>The Forest Service range layers publish some records twice: two features with the same
 * business key and identical tabular attributes, of which one carries no shape. Subclasses that
 * name a {@link #recordKey} have such adjacent repeats collapsed into one row (the source URL
 * must order by that key). Repeats that disagree on any tabular column, or that carry two
 * different shapes, are an error rather than a silent choice.
 */
abstract class AbstractGrazingTransformer extends AbstractArcGisFeatureTransformer {

  /** Row columns derived from the feature's shape; the only ones a repeat may differ in. */
  protected static final String GIS_ACRES = "gis_acres";
  protected static final String GEOMETRY_WKT = "geometry_wkt";

  /** Business key of a row, or null when every feature is its own row. */
  protected String recordKey(Map<String, Object> row) {
    return null;
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String asOf = LocalDate.now(ZoneOffset.UTC).toString();
    return collapseRepeats(super.fetchAndTransform(context), asOf);
  }

  Iterator<Map<String, Object>> collapseRepeats(final Iterator<Map<String, Object>> rows,
      final String asOf) {
    return new Iterator<Map<String, Object>>() {
      private Map<String, Object> pending = rows.hasNext() ? rows.next() : null;

      @Override public boolean hasNext() {
        return pending != null;
      }

      @Override public Map<String, Object> next() {
        if (pending == null) {
          throw new NoSuchElementException();
        }
        Map<String, Object> current = pending;
        pending = null;
        String key = recordKey(current);
        while (rows.hasNext()) {
          Map<String, Object> candidate = rows.next();
          if (key == null || !key.equals(recordKey(candidate))) {
            pending = candidate;
            break;
          }
          current = merge(key, current, candidate);
        }
        Map<String, Object> out = new LinkedHashMap<String, Object>(current);
        out.put("as_of_date", asOf);
        return out;
      }
    };
  }

  private Map<String, Object> merge(String key, Map<String, Object> a, Map<String, Object> b) {
    for (Map.Entry<String, Object> e : a.entrySet()) {
      String column = e.getKey();
      if (!GIS_ACRES.equals(column) && !GEOMETRY_WKT.equals(column)
          && !Objects.equals(e.getValue(), b.get(column))) {
        throw new IllegalStateException(getClass().getSimpleName() + ": repeated record " + key
            + " disagrees on " + column + ": " + e.getValue() + " vs " + b.get(column));
      }
    }
    if (!hasShape(b)) {
      return a;
    }
    if (!hasShape(a)) {
      return b;
    }
    if (a.equals(b)) {
      return a;
    }
    throw new IllegalStateException(getClass().getSimpleName() + ": repeated record " + key
        + " carries two different shapes");
  }

  private static boolean hasShape(Map<String, Object> row) {
    return row.get(GIS_ACRES) != null || row.get(GEOMETRY_WKT) != null;
  }

  /** ArcGIS date (epoch milliseconds, UTC) as {@code yyyy-MM-dd}, or null when unset. */
  protected static String date(JsonNode attrs, String field) {
    JsonNode v = attrs.path(field);
    if (!v.isNumber()) {
      return null;
    }
    return Instant.ofEpochMilli(v.asLong()).atZone(ZoneOffset.UTC).toLocalDate().toString();
  }
}
