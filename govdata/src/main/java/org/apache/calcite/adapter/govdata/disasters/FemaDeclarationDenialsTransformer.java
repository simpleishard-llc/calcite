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
package org.apache.calcite.adapter.govdata.disasters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Maps FEMA {@code DeclarationDenials} (OpenFEMA v1) records into
 * {@code disaster_declaration_denials} rows.
 */
public class FemaDeclarationDenialsTransformer extends AbstractOpenFemaTransformer {

  @Override protected String entityName() {
    return "DeclarationDenials";
  }

  @Override protected void mapRow(JsonNode rec, ObjectNode row) {
    putInt(row, "declaration_request_number", rec, "declarationRequestNumber");
    putInt(row, "region", rec, "region");
    putText(row, "state_abbr", rec, "stateAbbreviation");
    putText(row, "state", rec, "state");
    putBool(row, "tribal_request", rec, "tribalRequest");
    putDate(row, "declaration_request_date", rec, "declarationRequestDate");
    putText(row, "declaration_request_type", rec, "declarationRequestType");
    putText(row, "incident_name", rec, "incidentName");
    putText(row, "requested_incident_types", rec, "requestedIncidentTypes");
    putDate(row, "requested_incident_begin_date", rec, "requestedIncidentBeginDate");
    putDate(row, "requested_incident_end_date", rec, "requestedIncidentEndDate");
    putText(row, "current_request_status", rec, "currentRequestStatus");
    putDate(row, "request_status_date", rec, "requestStatusDate");
    putBool(row, "ih_program_requested", rec, "ihProgramRequested");
    putBool(row, "ia_program_requested", rec, "iaProgramRequested");
    putBool(row, "pa_program_requested", rec, "paProgramRequested");
    putBool(row, "hm_program_requested", rec, "hmProgramRequested");
    putLong(row, "incident_id", rec, "incidentId");
    putDate(row, "incident_begin_date", rec, "incidentBeginDate");
    putText(row, "id", rec, "id");
  }

  private static void putLong(ObjectNode row, String col, JsonNode rec, String field) {
    JsonNode v = rec.path(field);
    if (v.isMissingNode() || v.isNull()) {
      row.putNull(col);
    } else {
      row.put(col, v.asLong());
    }
  }
}
