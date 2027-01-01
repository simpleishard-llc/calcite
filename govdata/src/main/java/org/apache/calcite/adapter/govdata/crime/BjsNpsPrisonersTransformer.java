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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds {@code crime.bjs_nps_prisoners} from the National Prisoner Statistics series served by
 * the BJS Corrections Statistical Analysis Tool: one JSON array with a record per jurisdiction
 * and year (1978 onward), male and female measures in separate fields. Resident population, the
 * denominator of {@code computed_imprisonment_rate}, comes from the tool's own population file.
 *
 * <p>Negative values are the tool's not-reported and not-applicable codes and become null. A
 * total-sex value is null when either sex is not reported, never a partial sum.
 */
public class BjsNpsPrisonersTransformer implements ResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String POPULATION_URL =
      "https://csat.bjs.ojp.gov/assets/data/mapQuery_population.csv";
  /** The population file's id for the national population. */
  private static final String NATIONAL_POPULATION_ID = "99";

  /** Output column and the source field prefix, which takes an M or F suffix. */
  private static final String[][] COUNTS = {
      {"jurisdiction_population", "JURTOT"},
      {"sentenced_population", "JURGT1"},
      {"short_sentence_population", "JURLT1"},
      {"unsentenced_population", "JURUNS"},
      {"private_prison_population", "PVIN"},
      {"local_jail_population", "LF"},
      {"new_court_commitments", "COMMIT"},
      {"deaths", "RLDEATH"}
  };

  /** Parts of a conditional supervision violation admission (parole or probation return). */
  private static final String[] VIOLATIONS = {"PARNEW", "PARNO", "ADCRNEW", "ADCRNO"};
  /** Movements BJS leaves out of the published admissions total. */
  private static final String[] ADMISSION_MOVEMENTS =
      {"ADTRANS", "ADAWOL", "ADESCAP", "ADAWES"};
  /** Movements BJS leaves out of the published releases total. */
  private static final String[] RELEASE_MOVEMENTS =
      {"RLTRAN", "RLAWOL", "RLESCAP", "RLAWES"};

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("BJS CSAT: empty response for " + context.getUrl());
    }
    try {
      return build(MAPPER.readTree(response), population(new String(
          BjsPrisonerReleaseTransformer.download(POPULATION_URL), StandardCharsets.UTF_8)))
          .toString();
    } catch (IOException e) {
      throw new IllegalStateException("BJS CSAT: cannot read " + context.getUrl(), e);
    }
  }

  /** Population by "year,id", as {total, male, female}. */
  static Map<String, long[]> population(String csv) {
    List<List<String>> records = VeraJailPopulationTransformer.parseCsv(csv);
    if (records.size() < 2 || !"Year".equals(records.get(0).get(0).trim())) {
      throw new IllegalStateException("BJS CSAT: unexpected population file header");
    }
    Map<String, long[]> out = new HashMap<>();
    for (int i = 1; i < records.size(); i++) {
      List<String> r = records.get(i);
      out.put(r.get(0).trim() + "," + r.get(1).trim(), new long[] {
          Long.parseLong(r.get(2).trim()), Long.parseLong(r.get(3).trim()),
          Long.parseLong(r.get(4).trim())});
    }
    return out;
  }

  static ArrayNode build(JsonNode records, Map<String, long[]> population) {
    if (!records.isArray() || records.size() == 0) {
      throw new IllegalStateException("BJS CSAT: no records in the data response");
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode rec : records) {
      int year = Integer.parseInt(text(rec, "YEAR"));
      String id = text(rec, "STATEID");
      String level = "99".equals(id) ? "federal"
          : "60".equals(id) ? "all_states" : "70".equals(id) ? "us_total" : "state";
      String populationId = "state".equals(level) ? id : NATIONAL_POPULATION_ID;
      long[] residents = population.get(year + "," + populationId);
      for (int sex = 0; sex < BjsPrisonerSources.SEXES.length; sex++) {
        ObjectNode row = out.addObject();
        row.put("year", year);
        BjsPrisonerSources.putJurisdiction(row, level, text(rec, "STATE"));
        row.put("sex", BjsPrisonerSources.SEXES[sex]);
        for (String[] count : COUNTS) {
          put(row, count[0], bySex(rec, count[1], sex));
        }
        put(row, "custody_population", custody(rec, sex));
        put(row, "supervision_violation_admissions", sum(rec, VIOLATIONS, sex));
        put(row, "admissions", net(rec, "ADTOT", ADMISSION_MOVEMENTS, sex));
        put(row, "releases", net(rec, "RLTOT", RELEASE_MOVEMENTS, sex));
        put(row, "rated_capacity", capacity(rec, "CAPRATE", sex));
        put(row, "operational_capacity", capacity(rec, "CAPOP", sex));
        put(row, "design_capacity", capacity(rec, "CAPDES", sex));
        Long residentCount = residents == null ? null : residents[sex];
        put(row, "resident_population", residentCount);
        JsonNode sentenced = row.get("sentenced_population");
        if (residentCount == null || sentenced.isNull()) {
          row.putNull("computed_imprisonment_rate");
        } else {
          row.put("computed_imprisonment_rate",
              Math.round(sentenced.asLong() * 1000000.0 / residentCount) / 10.0);
        }
      }
    }
    return out;
  }

  private static String text(JsonNode rec, String field) {
    JsonNode v = rec.get(field);
    if (v == null || v.isNull()) {
      throw new IllegalStateException("BJS CSAT: field " + field + " missing from a record");
    }
    return v.asText().trim();
  }

  /** The field's count, or null for an absent value or a negative not-reported code. */
  private static Long value(JsonNode rec, String field) {
    if (!rec.has(field)) {
      throw new IllegalStateException("BJS CSAT: field " + field + " missing from a record");
    }
    JsonNode v = rec.get(field);
    if (v.isNull() || v.asText().trim().isEmpty()) {
      return null;
    }
    long n = Long.parseLong(v.asText().trim());
    return n < 0 ? null : n;
  }

  private static Long bySex(JsonNode rec, String prefix, int sex) {
    if (sex == 1) {
      return value(rec, prefix + "M");
    }
    if (sex == 2) {
      return value(rec, prefix + "F");
    }
    Long m = value(rec, prefix + "M");
    Long f = value(rec, prefix + "F");
    return m == null || f == null ? null : m + f;
  }

  /** Early years report only a both-sexes custody total. */
  private static Long custody(JsonNode rec, int sex) {
    Long total = value(rec, "CUSTOTT");
    return sex == 0 && total != null ? total : bySex(rec, "CUSTOT", sex);
  }

  /** Capacity totals are zero where the capacity was reported by sex. */
  private static Long capacity(JsonNode rec, String prefix, int sex) {
    if (sex == 0) {
      Long total = value(rec, prefix + "T");
      if (total != null && total > 0) {
        return total;
      }
    }
    Long n = bySex(rec, prefix, sex);
    return n == null || n == 0 ? null : n;
  }

  /** Sum of the parts that are reported; null when none is. */
  private static Long sum(JsonNode rec, String[] prefixes, int sex) {
    Long total = null;
    for (String prefix : prefixes) {
      Long n = bySex(rec, prefix, sex);
      if (n != null) {
        total = total == null ? n : total + n;
      }
    }
    return total;
  }

  private static Long net(JsonNode rec, String totalPrefix, String[] movements, int sex) {
    Long total = bySex(rec, totalPrefix, sex);
    if (total == null) {
      return null;
    }
    Long moved = sum(rec, movements, sex);
    return moved == null ? total : total - moved;
  }

  private static void put(ObjectNode row, String column, Long value) {
    if (value == null) {
      row.putNull(column);
    } else {
      row.put(column, value.longValue());
    }
  }
}
