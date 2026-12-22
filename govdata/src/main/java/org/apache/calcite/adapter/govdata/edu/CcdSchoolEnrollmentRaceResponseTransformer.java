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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Locale;

/**
 * Transforms Urban Institute CCD school enrollment-by-race responses.
 *
 * <p>The API field names match the schema column names; this transformer adds
 * {@code race_label} from the NCES race code. The API delivers {@code leaid} as an integer, which
 * drops the leading zero of states whose FIPS code is below 10, so it is left-padded to the
 * 7-character NCES LEA ID that joins {@code ccd_districts.leaid}.
 */
public class CcdSchoolEnrollmentRaceResponseTransformer
    extends AbstractUrbanInstituteResponseTransformer {

  @Override protected void augmentRecord(ObjectNode row, RequestContext context) {
    row.put("race_label", raceLabel(row.path("race").asInt(-1)));
    JsonNode leaid = row.path("leaid");
    if (leaid.isNumber() || leaid.isTextual()) {
      row.put("leaid", String.format(Locale.ROOT, "%07d", Long.parseLong(leaid.asText())));
    }
  }

  static String raceLabel(int code) {
    switch (code) {
    case 1:
      return "White";
    case 2:
      return "Black";
    case 3:
      return "Hispanic";
    case 4:
      return "Asian";
    case 5:
      return "American Indian or Alaska Native";
    case 6:
      return "Native Hawaiian or Other Pacific Islander";
    case 7:
      return "Two or more races";
    case 8:
      return "Nonresident alien";
    case 9:
      return "Unknown";
    case 20:
      return "Other";
    case 99:
      return "Total";
    default:
      throw new IllegalStateException("Unknown NCES race code: " + code);
    }
  }
}
