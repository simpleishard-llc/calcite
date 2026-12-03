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
 * Streams the BLM national grazing allotment polygon layer
 * ({@code range/BLM_Natl_Grazing_Allotment/MapServer/12}) into {@code blm_grazing_allotments}
 * rows, one per polygon.
 */
public class BlmGrazingAllotmentTransformer extends AbstractGrazingTransformer {

  @Override protected Map<String, Object> mapFeature(JsonNode feature) {
    Map<String, Object> row = mapAttributes(feature.path("attributes"));
    row.put(GEOMETRY_WKT, PadusGeometryConverter.convert(feature.path("geometry")));
    return row;
  }

  @Override protected Map<String, Object> mapAttributes(JsonNode a) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("global_id", text(a, "GlobalID"));
    row.put("allotment_code", text(a, "ST_ALLOT"));
    row.put("allotment_number", text(a, "ALLOT_NO"));
    row.put("allotment_name", text(a, "ALLOT_NAME"));
    row.put("admin_state", text(a, "ADMIN_ST"));
    row.put("admin_office_code", text(a, "ADM_OFC_CD"));
    row.put("admin_unit_code", text(a, "ADM_UNIT_CD"));
    row.put(GIS_ACRES, dbl(a.path("GIS_ACRES")));
    row.put("last_edited_date", date(a, "LAST_EDITED_EPOCH_TIME"));
    return row;
  }
}
