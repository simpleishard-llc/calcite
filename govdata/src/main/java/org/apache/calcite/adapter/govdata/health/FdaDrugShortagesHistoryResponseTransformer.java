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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parses one Wayback Machine capture of FDA's own drug-shortage CSV export
 * ({@code accessdata.fda.gov/scripts/drugshortages/Drugshortages.cfm}) into rows for
 * {@code fda_drug_shortages_history}.
 *
 * <p>FDA purges resolved shortages from its live feed six months after resolution, so
 * {@code fda_drug_shortages} (the live-feed table) carries no real multi-year history. The
 * Wayback Machine holds ~99 point-in-time captures of the source's own CSV export back to
 * Oct 2019 (confirmed live via the CDX index), each served as {@code text/csv}. This
 * transformer runs once per captured snapshot (the {@code snapshot_ts} dimension is the
 * literal, fixed list of capture timestamps — see the table's dimension comment).
 *
 * <p>The export wraps every data field in {@code "..."} but does not escape the quotes
 * inside a value (an inch mark in a syringe size, a quoted labeler code), so it is not
 * RFC4180: quote parity does not delimit records, and a lone quote does not close a field.
 * Records are therefore delimited by a quote that ends a line followed by a quote that
 * starts the next one, and fields by the three characters {@code ","}. A value may span
 * lines. A record that does not yield exactly one field per header column fails the
 * transform.
 *
 * <p>The header line is unquoted and its spacing and casing drift across snapshots, so
 * header lookup uses a whitespace/case-insensitive key. {@code Status} values are
 * canonicalized (the export mixes {@code "To be Discontinued"} and
 * {@code "To Be Discontinued"} across snapshots). Rows of one snapshot that are identical
 * in every output column are emitted once.
 */
public class FdaDrugShortagesHistoryResponseTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern RECORD_BOUNDARY = Pattern.compile("(?<=\")\n(?=\")");

  private static final Pattern FIELD_SEPARATOR = Pattern.compile("\",\"");

  /** normalized (lowercase, non-alphanumeric stripped) source header -> output column. */
  private static final String[][] COLUMN_MAP = {
      {"genericname", "generic_name"},
      {"companyname", "company_name"},
      {"contactinfo", "contact_info"},
      {"presentation", "presentation"},
      {"typeofupdate", "update_type"},
      {"dateofupdate", "update_date"},
      {"availabilityinformation", "availability"},
      {"relatedinformation", "related_info"},
      {"resolvednote", "resolved_note"},
      {"reasonforshortage", "reason_for_shortage"},
      {"therapeuticcategory", "therapeutic_category"},
      {"status", "status"},
      {"changedate", "change_date"},
      {"datediscontinued", "discontinued_date"},
      {"initialpostingdate", "initial_posting_date"},
      {"genericnamenote", "generic_name_note"},
      {"genericnamelink", "generic_name_link"},
      {"companyinfolink", "company_info_link"},
      {"availabilitylink", "availability_link"},
      {"relatedinfolink", "related_info_link"},
      {"resolvednotelink", "resolved_note_link"},
      {"discontinuednotelink", "discontinued_note_link"},
  };

  /** Output columns carrying the source's own MM/DD/YYYY presentation - parsed to ISO via
   * {@link AbstractOpenFdaResponseTransformer#mmddyyyyToIso} so they can be declared
   * {@code type: date} (same fix as the live-feed table, D-252). */
  private static final java.util.Set<String> DATE_COLUMNS = new java.util.HashSet<String>(
      java.util.Arrays.asList("initial_posting_date", "update_date", "change_date",
          "discontinued_date"));

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.trim().isEmpty()) {
      return "[]";
    }
    String snapshotTs = context.getDimensionValues().get("snapshot_ts");
    String snapshotDate = toIsoDate(snapshotTs);

    // The export opens with a blank line before the header.
    String text = response.replace("\r\n", "\n").trim();
    int headerEnd = text.indexOf('\n');
    String headerLine = headerEnd < 0 ? text : text.substring(0, headerEnd);
    List<String> rawHeaders = CsvRecordReader.splitFields(headerLine, ',');
    // index -> output column name (null when a header doesn't map to a known column)
    String[] indexToColumn = new String[rawHeaders.size()];
    for (int i = 0; i < rawHeaders.size(); i++) {
      indexToColumn[i] = lookupColumn(normalizeKey(rawHeaders.get(i)));
    }
    if (!"generic_name".equals(indexToColumn[0])) {
      throw new IllegalStateException("FDA drug shortages snapshot " + snapshotTs
          + " does not open with the export's CSV header: " + headerLine);
    }

    Set<ObjectNode> rows = new LinkedHashSet<ObjectNode>();
    if (headerEnd >= 0) {
      for (String record : RECORD_BOUNDARY.split(text.substring(headerEnd + 1).trim())) {
        rows.add(toRow(splitRecord(record, indexToColumn.length, snapshotTs),
            indexToColumn, snapshotDate));
      }
    }
    return MAPPER.createArrayNode().addAll(rows).toString();
  }

  private static String[] splitRecord(String record, int columnCount, String snapshotTs) {
    if (record.length() >= 2 && record.startsWith("\"") && record.endsWith("\"")) {
      String[] fields = FIELD_SEPARATOR.split(record.substring(1, record.length() - 1), -1);
      if (fields.length == columnCount) {
        return fields;
      }
    }
    throw new IllegalStateException("FDA drug shortages snapshot " + snapshotTs
        + " has a record that is not " + columnCount + " quoted fields: " + record);
  }

  private static ObjectNode toRow(String[] fields, String[] indexToColumn,
      String snapshotDate) {
    ObjectNode row = MAPPER.createObjectNode();
    String initialPostingDate = null;
    for (int i = 0; i < indexToColumn.length; i++) {
      if (indexToColumn[i] == null) {
        continue;
      }
      String value = trimToNull(fields[i]);
      if ("status".equals(indexToColumn[i])) {
        value = canonicalizeStatus(value);
      } else if (DATE_COLUMNS.contains(indexToColumn[i])) {
        value = AbstractOpenFdaResponseTransformer.mmddyyyyToIso(value);
        if ("initial_posting_date".equals(indexToColumn[i])) {
          initialPostingDate = value;
        }
      }
      if (value == null) {
        row.putNull(indexToColumn[i]);
      } else {
        row.put(indexToColumn[i], value);
      }
    }
    row.put("posting_year", initialPostingDate != null
        ? Integer.parseInt(initialPostingDate.substring(0, 4)) : null);
    row.put("snapshot_date", snapshotDate);
    row.put("type", "fda_drug_shortages_history");
    return row;
  }

  private static String lookupColumn(String normalizedKey) {
    for (String[] mapping : COLUMN_MAP) {
      if (mapping[0].equals(normalizedKey)) {
        return mapping[1];
      }
    }
    return null;
  }

  private static String normalizeKey(String key) {
    return key == null ? "" : key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  /** Collapses the export's own casing drift ("To be Discontinued" vs "To Be Discontinued")
   * into one canonical value per status, matched case-insensitively. */
  private static String canonicalizeStatus(String value) {
    if (value == null) {
      return null;
    }
    if ("current".equalsIgnoreCase(value)) {
      return "Current";
    }
    if ("resolved".equalsIgnoreCase(value)) {
      return "Resolved";
    }
    if ("to be discontinued".equalsIgnoreCase(value)) {
      return "To Be Discontinued";
    }
    return value;
  }

  /** Converts a Wayback capture timestamp ({@code yyyyMMddHHmmss}) to {@code yyyy-MM-dd}. */
  private static String toIsoDate(String snapshotTs) {
    if (snapshotTs == null || snapshotTs.length() < 8) {
      return null;
    }
    return snapshotTs.substring(0, 4) + "-" + snapshotTs.substring(4, 6) + "-"
        + snapshotTs.substring(6, 8);
  }
}
