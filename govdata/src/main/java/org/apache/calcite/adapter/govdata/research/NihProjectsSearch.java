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
package org.apache.calcite.adapter.govdata.research;

import com.fasterxml.jackson.databind.JsonNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads every project of one (fiscal year, awarding IC) slice from RePORTER's
 * {@code POST /v2/projects/search}.
 *
 * <p>The endpoint pages by offset, and its default order is not fixed from one request to the next,
 * so pages are requested sorted on {@code appl_id}, which is unique per project. A walk is accepted
 * only when every page reports the same {@code meta.total} and the walk holds that many distinct
 * appl_ids.
 */
final class NihProjectsSearch {

  private static final Logger LOGGER = LoggerFactory.getLogger(NihProjectsSearch.class);
  static final int PAGE_SIZE = 500;
  // RePORTER's documented ceiling on the offset of a request.
  private static final int MAX_OFFSET = 14999;
  /** Rows reachable by paging: the last page starts at the highest page-aligned offset. */
  static final int MAX_REACHABLE_ROWS = (MAX_OFFSET / PAGE_SIZE + 1) * PAGE_SIZE;

  /** Posts one request body, reading through the caller's raw cache under {@code pageLabel}. */
  interface PageReader {
    JsonNode read(String jsonBody, String pageLabel) throws IOException;
  }

  /** The pages of one walk do not add up to {@code meta.total} distinct projects. */
  static final class IncompleteWalkException extends IOException {
    IncompleteWalkException(String message) {
      super("projects/search incomplete walk: " + message);
    }
  }

  private NihProjectsSearch() {
  }

  /**
   * Every project of the slice, one per appl_id, in appl_id order. A walk that does not add up (the
   * source changed between pages) is repeated under new raw-cache labels, up to {@code maxRetries}
   * times, and then fails.
   */
  static List<JsonNode> fetchAll(String year, String ic, PageReader reader, String labelPrefix,
      int maxRetries) throws IOException {
    for (int walk = 0;; walk++) {
      try {
        return walk(year, ic, reader,
            walk == 0 ? labelPrefix : labelPrefix + "walk" + walk + "-");
      } catch (IncompleteWalkException e) {
        if (walk >= maxRetries) {
          throw e;
        }
        LOGGER.warn("{} for fy={} ic={}; walking again ({}/{})", e.getMessage(), year, ic,
            walk + 1, maxRetries);
      }
    }
  }

  private static List<JsonNode> walk(String year, String ic, PageReader reader, String labelPrefix)
      throws IOException {
    Map<Long, JsonNode> projects = new LinkedHashMap<Long, JsonNode>();
    int total = 0;
    for (int offset = 0;; offset += PAGE_SIZE) {
      String body = "{\"criteria\":{\"fiscal_years\":[" + year.trim() + "],\"agencies\":[\""
          + ic.trim() + "\"]},\"limit\":" + PAGE_SIZE + ",\"offset\":" + offset
          + ",\"sort_field\":\"appl_id\",\"sort_order\":\"asc\"}";
      JsonNode root = reader.read(body, labelPrefix + "offset-" + offset);
      JsonNode pageTotal = root.path("meta").get("total");
      JsonNode results = root.path("results");
      if (pageTotal == null || !pageTotal.isNumber() || !results.isArray()) {
        throw new IOException("projects/search response for fy=" + year + " ic=" + ic
            + " offset=" + offset + " lacks meta.total or results");
      }
      if (offset > 0 && pageTotal.asInt() != total) {
        throw new IncompleteWalkException(
            "meta.total changed from " + total + " to " + pageTotal.asInt() + " between pages");
      }
      total = pageTotal.asInt();
      if (total > MAX_REACHABLE_ROWS) {
        throw new IOException("projects/search fy=" + year + " ic=" + ic + " has " + total
            + " projects, more than the " + MAX_REACHABLE_ROWS + "-row offset window");
      }
      for (JsonNode r : results) {
        JsonNode applId = r.get("appl_id");
        if (applId == null || !applId.canConvertToLong()) {
          throw new IOException("projects/search row without appl_id for fy=" + year + " ic=" + ic
              + " offset=" + offset);
        }
        projects.put(applId.asLong(), r);
      }
      if (results.size() < PAGE_SIZE || offset + PAGE_SIZE >= total) {
        break;
      }
    }
    if (projects.size() != total) {
      throw new IncompleteWalkException(
          projects.size() + " distinct appl_ids, meta.total " + total);
    }
    return new ArrayList<JsonNode>(projects.values());
  }
}
