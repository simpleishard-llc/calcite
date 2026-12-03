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

import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Streams the USDA Forest Service range allotment layer
 * ({@code EDW/EDW_RangeManagement_01/MapServer/0}) into {@code fs_grazing_allotments} rows.
 */
public class FsGrazingAllotmentTransformer extends AbstractGrazingTransformer {

  @Override protected String recordKey(Map<String, Object> row) {
    return (String) row.get("allotment_cn");
  }

  @Override protected Map<String, Object> mapFeature(JsonNode feature) {
    Map<String, Object> row = mapAttributes(feature.path("attributes"));
    row.put(GEOMETRY_WKT, PadusGeometryConverter.convert(feature.path("geometry")));
    return row;
  }

  @Override protected Map<String, Object> mapAttributes(JsonNode a) {
    String orgId = text(a, "admin_org_id");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("allotment_cn", text(a, "allot_cn"));
    row.put("allotment_id", text(a, "allot_id"));
    row.put("allotment_name", text(a, "allot_name"));
    row.put("allotment_status", text(a, "allot_status"));
    row.put("region_code", orgCode(orgId, 0));
    row.put("forest_code", orgCode(orgId, 2));
    row.put("admin_org_id", orgId);
    row.put("admin_org_name", text(a, "admin_org_name"));
    row.put("managing_org_id", text(a, "managing_org_id"));
    row.put("managing_org_name", text(a, "managing_org_name"));
    row.put("total_acres", dbl(a.path("allot_total_acres")));
    row.put("nfs_acres", dbl(a.path("allot_nfs_acres")));
    row.put("waived_acres", dbl(a.path("allot_waived_acres")));
    row.put("other_acres", dbl(a.path("allot_other_acres")));
    row.put(GIS_ACRES, dbl(a.path("gis_acres")));
    row.put("cattle", flag(a, "cattle"));
    row.put("sheep", flag(a, "sheep"));
    row.put("horses", flag(a, "horses"));
    row.put("goats", flag(a, "goats"));
    row.put("bison", flag(a, "bison"));
    row.put("nepa_decision_fy", fiscalYear(a, "nepa_dec_approved_fy"));
    row.put("amp_approved_fy", fiscalYear(a, "amp_approved_fy"));
    return row;
  }

  /** Two digits of the six-digit region/forest/district organisation code. */
  private static String orgCode(String orgId, int from) {
    return orgId == null || orgId.length() < from + 2 ? null : orgId.substring(from, from + 2);
  }

  private static Boolean flag(JsonNode a, String field) {
    String v = text(a, field);
    if (v == null) {
      return null;
    }
    if ("YES".equals(v)) {
      return Boolean.TRUE;
    }
    if ("NO".equals(v)) {
      return Boolean.FALSE;
    }
    throw new IllegalStateException("fs_grazing_allotments: unexpected " + field + " flag " + v);
  }

  /** The layer writes 0 where no decision or plan has been approved. */
  private static Integer fiscalYear(JsonNode a, String field) {
    Integer year = intg(a.path(field));
    return year == null || year.intValue() == 0 ? null : year;
  }
}
