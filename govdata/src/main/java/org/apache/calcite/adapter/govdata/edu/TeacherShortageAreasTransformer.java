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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Builds {@code edu.teacher_shortage_areas} rows from the U.S. Department of Education Teacher
 * Shortage Areas (TSA) site, tsa.ed.gov.
 *
 * <p>The site's report API is anonymous. One {@code POST /api/ViewReportsAPI/Reports} per school
 * year with {@code States: "All"} returns every state's designations for that year (verified live
 * 2026-12-20: 665 rows for 2024-25, 942 for 2025-26, 842 for 2026-27, 235 for 1990-91). The
 * dimension {@code year} is the school year's starting calendar year, so year 2024 requests
 * {@code 2024_2025}. The nominal GET response the pipeline fetched is ignored, as in the other
 * re-fetching transformers here.
 */
public class TeacherShortageAreasTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String REPORTS_URL = "https://tsa.ed.gov/api/ViewReportsAPI/Reports";

  @Override
  public String transform(String response, RequestContext context) {
    String yearValue = context.getDimensionValues().get("year");
    if (yearValue == null) {
      throw new IllegalStateException("teacher_shortage_areas: no 'year' dimension in request");
    }
    int year = Integer.parseInt(yearValue.trim());
    String schoolYear = year + "_" + (year + 1);
    try {
      return toRows(post(requestBody(schoolYear)), schoolYear);
    } catch (IOException e) {
      throw new RuntimeException("TSA report request failed for school year " + schoolYear, e);
    }
  }

  static String requestBody(String schoolYear) {
    ObjectNode body = MAPPER.createObjectNode();
    body.put("SchoolYear", schoolYear);
    body.put("States", "All");
    ArrayNode selected = body.putArray("SchoolYearSelected");
    selected.addObject().put("id", schoolYear);
    return body.toString();
  }

  /** Converts the API's {@code dataModelList} into the table's rows. */
  static String toRows(String json, String schoolYear) throws IOException {
    JsonNode root = MAPPER.readTree(json);
    JsonNode list = root.get("dataModelList");
    if (list == null) {
      throw new IllegalStateException("TSA report for " + schoolYear + " has no dataModelList");
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode r : list) {
      ObjectNode row = out.addObject();
      row.put("tsa_data_id", r.path("tsa_data_id").asLong());
      row.put("school_year", schoolYear);
      row.put("state", text(r, "states"));
      row.put("state_name", text(r, "stateName"));
      row.put("county_name", dash(text(r, "countyName")));
      row.put("school_district", dash(text(r, "school_district")));
      row.put("geographic_region", dash(text(r, "geographic_region")));
      row.put("subject_matter_id", r.path("subject_matter_id").asInt());
      row.put("subject_matter_name", text(r, "subjectMatterName"));
      row.put("discipline_id", r.path("discipline_id").asInt());
      row.put("discipline_name", dash(text(r, "disciplineName")));
      row.put("grades", dash(text(r, "gradesIndicator")));
      row.put("age_group", dash(text(r, "ageIndicator")));
      if (r.hasNonNull("ftE_count")) {
        row.put("fte_count", r.get("ftE_count").asDouble());
      } else {
        row.putNull("fte_count");
      }
      if (r.hasNonNull("ftE_percent")) {
        row.put("fte_percent", r.get("ftE_percent").asDouble());
      } else {
        row.putNull("fte_percent");
      }
      row.put("critical_shortage", "1".equals(text(r, "critical_ind")));
    }
    return out.toString();
  }

  private static String text(JsonNode r, String field) {
    JsonNode n = r.get(field);
    return n == null || n.isNull() ? null : n.asText().trim();
  }

  /** The API writes "-" for "not specified"; the table carries null for it. */
  private static String dash(String v) {
    return v == null || "-".equals(v) || v.isEmpty() ? null : v;
  }

  private static String post(String body) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(REPORTS_URL).toURL().openConnection();
    conn.setRequestMethod("POST");
    conn.setDoOutput(true);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("Content-Type", "application/json");
    conn.setRequestProperty("Accept", "application/json");
    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64)");
    NetworkOutageWait.connect(conn);
    OutputStream os = conn.getOutputStream();
    try {
      os.write(body.getBytes(StandardCharsets.UTF_8));
    } finally {
      os.close();
    }
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + REPORTS_URL);
    }
    InputStream is = conn.getInputStream();
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    } finally {
      is.close();
    }
    return new String(baos.toByteArray(), StandardCharsets.UTF_8);
  }
}
