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

import org.apache.calcite.adapter.govdata.housing.AbstractArcGisFeatureTransformer;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps the HIFLD Hospitals FeatureServer's attributes into {@code health.hospital_locations}
 * rows. Closed hospitals are kept (with {@code status = 'CLOSED'}) so the distance table can
 * state exactly which rows it used; a row without usable coordinates is a source defect and
 * fails the run rather than being dropped.
 */
public class HifldHospitalsTransformer extends AbstractArcGisFeatureTransformer {

  @Override protected Map<String, Object> mapAttributes(JsonNode attrs) {
    String id = text(attrs, "ID");
    if (id == null) {
      throw new IllegalStateException("HIFLD hospital without an ID: " + attrs);
    }
    if (!attrs.path("LATITUDE").isNumber() || !attrs.path("LONGITUDE").isNumber()) {
      throw new IllegalStateException("HIFLD hospital " + id + " has no coordinates");
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("hospital_id", id);
    row.put("facility_name", text(attrs, "NAME"));
    row.put("street_address", text(attrs, "ADDRESS"));
    row.put("city", text(attrs, "CITY"));
    row.put("state", text(attrs, "STATE"));
    row.put("zip", text(attrs, "ZIP"));
    row.put("county_name", text(attrs, "COUNTY"));
    row.put("county_fips", text(attrs, "COUNTYFIPS"));
    row.put("hospital_type", text(attrs, "TYPE"));
    row.put("status", text(attrs, "STATUS"));
    row.put("beds", attrs.path("BEDS").isNumber() && attrs.path("BEDS").asInt() >= 0
        ? Integer.valueOf(attrs.path("BEDS").asInt()) : null);
    row.put("trauma_level", text(attrs, "TRAUMA"));
    row.put("helipad", text(attrs, "HELIPAD"));
    row.put("owner", text(attrs, "OWNER"));
    row.put("telephone", text(attrs, "TELEPHONE"));
    row.put("latitude", dbl(attrs.get("LATITUDE")));
    row.put("longitude", dbl(attrs.get("LONGITUDE")));
    return row;
  }
}
