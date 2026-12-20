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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the Virginia Works WARN notice CSV
 * ({@code https://www.virginiaworks.gov/im-an-employer/retain-and-grow/warn-notices/?warn_csv=1})
 * into one row per notice. Dates become yyyy-MM-dd; the notice type, which the source writes as
 * concatenated check-box labels ("ClosureLayoff"), becomes a semicolon-separated list. A response
 * whose header is not the expected one, or a row with an unparseable date or count, fails the run.
 */
public class WarnNoticesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[] HEADER = {"Company", "Notice Date", "Impact Date",
      "Employees Affected", "Location", "Contact Person", "Notice Type",
      "Collective Bargaining Unit"};

  private static final Pattern US_DATE = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{4})");

  private static final String[] NOTICE_TYPES =
      {"Closure", "Layoff", "Permanent Reduction", "Realignment"};

  @Override public String transform(String response, RequestContext context) {
    List<List<String>> records = parseCsv(response);
    if (records.isEmpty()) {
      throw new IllegalStateException("warn_notices: empty response");
    }
    List<String> header = records.get(0);
    if (header.size() != HEADER.length) {
      throw new IllegalStateException("warn_notices: unexpected header " + header);
    }
    for (int i = 0; i < HEADER.length; i++) {
      String h = header.get(i).replace("\uFEFF", "").trim();
      if (!HEADER[i].equals(h)) {
        throw new IllegalStateException("warn_notices: header column " + i + " is '" + h
            + "', expected '" + HEADER[i] + "'");
      }
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (int n = 1; n < records.size(); n++) {
      List<String> r = records.get(n);
      if (r.size() == 1 && r.get(0).trim().isEmpty()) {
        continue;
      }
      if (r.size() != HEADER.length) {
        throw new IllegalStateException("warn_notices: record " + n + " has " + r.size()
            + " fields, expected " + HEADER.length);
      }
      ObjectNode row = out.addObject();
      row.put("state", "VA");
      row.put("company", r.get(0).trim());
      row.put("notice_date", isoDate(r.get(1), n));
      putText(row, "impact_date", isoDate(r.get(2), n));
      String count = r.get(3).trim();
      if (count.isEmpty()) {
        row.putNull("employees_affected");
      } else {
        try {
          row.put("employees_affected", Integer.parseInt(count));
        } catch (NumberFormatException e) {
          throw new IllegalStateException("warn_notices: record " + n
              + " employee count '" + count + "' is not an integer", e);
        }
      }
      putText(row, "location", r.get(4).trim());
      putText(row, "notice_type", noticeType(r.get(6)));
      putText(row, "collective_bargaining_unit", r.get(7).trim());
    }
    if (out.size() == 0) {
      throw new IllegalStateException("warn_notices: no notices in response");
    }
    return out.toString();
  }

  /** Splits concatenated check-box labels such as "ClosurePermanent Reduction". */
  static String noticeType(String raw) {
    String rest = raw.trim();
    if (rest.isEmpty()) {
      return null;
    }
    StringBuilder sb = new StringBuilder();
    for (String t : NOTICE_TYPES) {
      if (rest.contains(t)) {
        sb.append(sb.length() > 0 ? ";" : "").append(t);
        rest = rest.replace(t, "");
      }
    }
    if (!rest.trim().isEmpty()) {
      throw new IllegalStateException("warn_notices: unknown notice type '" + raw + "'");
    }
    return sb.toString();
  }

  static String isoDate(String raw, int record) {
    String t = raw.trim();
    if (t.isEmpty()) {
      return null;
    }
    Matcher m = US_DATE.matcher(t);
    if (!m.matches()) {
      throw new IllegalStateException("warn_notices: record " + record + " date '" + raw
          + "' is not M/D/YYYY");
    }
    return String.format("%s-%02d-%02d", m.group(3), Integer.parseInt(m.group(1)),
        Integer.parseInt(m.group(2)));
  }

  private static void putText(ObjectNode row, String key, String v) {
    if (v == null || v.isEmpty()) {
      row.putNull(key);
    } else {
      row.put(key, v);
    }
  }

  /** Minimal RFC 4180 reader: quoted fields, doubled quotes, embedded newlines. */
  static List<List<String>> parseCsv(String s) {
    List<List<String>> records = new ArrayList<List<String>>();
    List<String> fields = new ArrayList<String>();
    StringBuilder cur = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (quoted) {
        if (c == '"') {
          if (i + 1 < s.length() && s.charAt(i + 1) == '"') {
            cur.append('"');
            i++;
          } else {
            quoted = false;
          }
        } else {
          cur.append(c);
        }
      } else if (c == '"') {
        quoted = true;
      } else if (c == ',') {
        fields.add(cur.toString());
        cur.setLength(0);
      } else if (c == '\n' || c == '\r') {
        if (c == '\r' && i + 1 < s.length() && s.charAt(i + 1) == '\n') {
          i++;
        }
        fields.add(cur.toString());
        cur.setLength(0);
        records.add(fields);
        fields = new ArrayList<String>();
      } else {
        cur.append(c);
      }
    }
    if (quoted) {
      throw new IllegalStateException("warn_notices: unterminated quoted field");
    }
    if (cur.length() > 0 || !fields.isEmpty()) {
      fields.add(cur.toString());
      records.add(fields);
    }
    return records;
  }
}
