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
 * Streams the USDA Forest Service allotment permit layer
 * ({@code EDW/EDW_RangeManagement_01/MapServer/6}) into {@code fs_grazing_permit_lines} rows, one
 * per permit use line on an allotment. Shapes repeat the allotment polygons and are not read.
 */
public class FsGrazingPermitLineTransformer extends AbstractGrazingTransformer {

  @Override protected String recordKey(Map<String, Object> row) {
    // The source lists one permit line under each managing unit that shares the allotment
    // (e.g. a Bighorn NF and an Alaska Region copy of the same allotment/permit/line), so the
    // managing unit is part of the key.
    return row.get("allotment_cn") + "|" + row.get("permit_cn") + "|" + row.get("line_number")
        + "|" + row.get("managing_org_id");
  }

  @Override protected Map<String, Object> mapAttributes(JsonNode a) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("allotment_cn", text(a, "allot_cn"));
    row.put("permit_cn", text(a, "permit_cn"));
    row.put("line_number", intg(a.path("line_nbr")));
    row.put("allotment_id", text(a, "allot_id"));
    row.put("allotment_name", text(a, "allot_name"));
    row.put("allotment_status", text(a, "allot_status"));
    row.put("forest_name", text(a, "forest_name"));
    row.put("district_name", text(a, "district_name"));
    row.put("managing_org_id", text(a, "managing_org_id"));
    row.put("permit_type", text(a, "permit_type"));
    row.put("issue_date", date(a, "issue_date"));
    row.put("line_status", text(a, "line_status"));
    row.put("line_type", text(a, "line_type"));
    row.put("livestock_kind", text(a, "livestock_kind"));
    row.put("livestock_class", text(a, "livestock_class"));
    row.put("livestock_count", intg(a.path("livestock_nbr")));
    row.put("season_start", text(a, "from_date"));
    row.put("season_end", text(a, "to_date"));
    row.put("head_months", dbl(a.path("head_months")));
    row.put("animal_unit_factor", dbl(a.path("au_factor")));
    row.put("aums", dbl(a.path("aum")));
    return row;
  }
}
