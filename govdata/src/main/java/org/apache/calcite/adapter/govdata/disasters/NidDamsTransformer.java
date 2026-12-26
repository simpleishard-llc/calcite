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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts the USACE National Inventory of Dams national CSV export into JSON rows.
 *
 * <p>The export starts with a one-line preamble ({@code Data Last Updated:,YYYY-MM-DD}) before
 * the quoted header row, which the generic CSV reader cannot skip, so the whole file is parsed
 * here. Blank cells become nulls; Yes/No cells become booleans; dates are written ISO.
 */
public class NidDamsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final int TEXT = 0;
  private static final int DOUBLE = 1;
  private static final int INT = 2;
  private static final int BOOL = 3;
  private static final int DATE = 4;

  /** Source header, output column, type — in the order the YAML declares the columns. */
  private static final Object[][] COLUMNS = {
      {"Dam Name", "dam_name", TEXT},
      {"Other Names", "other_names", TEXT},
      {"Former Names", "former_names", TEXT},
      {"NID ID", "nid_id", TEXT},
      {"Other Structure ID", "other_structure_id", TEXT},
      {"Federal ID", "federal_id", TEXT},
      {"Owner Names", "owner_names", TEXT},
      {"Primary Owner Type", "primary_owner_type", TEXT},
      {"Number of Associated Structures", "number_of_associated_structures", INT},
      {"Is Associated Structure?", "is_associated_structure", BOOL},
      {"Non-Federal Dam on Federal Property", "non_federal_dam_on_federal_property", BOOL},
      {"Primary Purpose", "primary_purpose", TEXT},
      {"Purposes", "purposes", TEXT},
      {"Source Agency", "source_agency", TEXT},
      {"Latitude", "latitude", DOUBLE},
      {"Longitude", "longitude", DOUBLE},
      {"State", "state_name", TEXT},
      {"County", "county_name", TEXT},
      {"City", "city", TEXT},
      {"Distance to Nearest City (Miles)", "distance_to_nearest_city_miles", DOUBLE},
      {"River or Stream Name", "river_name", TEXT},
      {"Congressional District", "congressional_district", TEXT},
      {"State Regulated Dam", "state_regulated", BOOL},
      {"Federally Regulated Dam", "federally_regulated", BOOL},
      {"Federal Agency Owners", "federal_agency_owners", TEXT},
      {"Primary Dam Type", "primary_dam_type", TEXT},
      {"Dam Types", "dam_types", TEXT},
      {"Foundation", "foundation", TEXT},
      {"Dam Height (Ft)", "dam_height_ft", DOUBLE},
      {"Hydraulic Height (Ft)", "hydraulic_height_ft", DOUBLE},
      {"Structural Height (Ft)", "structural_height_ft", DOUBLE},
      {"NID Height (Ft)", "nid_height_ft", DOUBLE},
      {"NID Height Category", "nid_height_category", TEXT},
      {"Dam Length (Ft)", "dam_length_ft", DOUBLE},
      {"Volume (Cubic Yards)", "volume_cubic_yards", DOUBLE},
      {"Year Completed", "year_completed", INT},
      {"Years Modified", "years_modified", TEXT},
      {"NID Storage (Acre-Ft)", "nid_storage_acre_ft", DOUBLE},
      {"Max Storage (Acre-Ft)", "max_storage_acre_ft", DOUBLE},
      {"Normal Storage (Acre-Ft)", "normal_storage_acre_ft", DOUBLE},
      {"Surface Area (Acres)", "surface_area_acres", DOUBLE},
      {"Drainage Area (Sq Miles)", "drainage_area_sq_miles", DOUBLE},
      {"Max Discharge (Cubic Ft/Second)", "max_discharge_cfs", DOUBLE},
      {"Spillway Type", "spillway_type", TEXT},
      {"Spillway Width (Ft)", "spillway_width_ft", DOUBLE},
      {"Outlet Gate Type", "outlet_gate_type", TEXT},
      {"Data Last Updated", "record_last_updated", DATE},
      {"Last Inspection Date", "last_inspection_date", DATE},
      {"Inspection Frequency", "inspection_frequency_years", DOUBLE},
      {"Hazard Potential Classification", "hazard_potential_classification", TEXT},
      {"Condition Assessment", "condition_assessment", TEXT},
      {"Condition Assessment Date", "condition_assessment_date", DATE},
      {"Operational Status", "operational_status", TEXT},
      {"Operational Status Date", "operational_status_date", DATE},
      {"EAP Prepared", "eap_prepared", TEXT},
      {"EAP Last Revision Date", "eap_last_revision_date", DATE},
      {"Inundation Maps Added to NID?", "inundation_maps_added", TEXT},
      {"Website URL", "website_url", TEXT},
  };

  @Override public String transform(String response, RequestContext context) {
    List<List<String>> records = parseCsv(response);
    // Row 0 is the "Data Last Updated:" preamble, row 1 the header.
    if (records.size() < 3 || !records.get(0).get(0).startsWith("Data Last Updated")) {
      throw new RuntimeException("NID export: unexpected layout, first cell '"
          + (records.isEmpty() ? "" : records.get(0).get(0)) + "'");
    }
    List<String> header = records.get(1);
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int i = 0; i < header.size(); i++) {
      index.put(header.get(i), Integer.valueOf(i));
    }
    int[] pos = new int[COLUMNS.length];
    for (int c = 0; c < COLUMNS.length; c++) {
      Integer p = index.get((String) COLUMNS[c][0]);
      if (p == null) {
        throw new RuntimeException("NID export: column '" + COLUMNS[c][0] + "' not in header");
      }
      pos[c] = p.intValue();
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (int r = 2; r < records.size(); r++) {
      List<String> rec = records.get(r);
      if (rec.size() != header.size()) {
        throw new RuntimeException("NID export: record " + r + " has " + rec.size()
            + " cells, header has " + header.size());
      }
      ObjectNode row = MAPPER.createObjectNode();
      for (int c = 0; c < COLUMNS.length; c++) {
        put(row, (String) COLUMNS[c][1], ((Integer) COLUMNS[c][2]).intValue(),
            rec.get(pos[c]).trim(), r);
      }
      out.add(row);
    }
    return out.toString();
  }

  private static void put(ObjectNode row, String name, int type, String v, int rec) {
    if (v.isEmpty()) {
      row.putNull(name);
      return;
    }
    try {
      switch (type) {
      case DOUBLE:
        row.put(name, Double.parseDouble(v));
        break;
      case INT:
        row.put(name, Integer.parseInt(v));
        break;
      case BOOL:
        if (v.equals("Yes")) {
          row.put(name, true);
        } else if (v.equals("No")) {
          row.put(name, false);
        } else {
          throw new IllegalArgumentException("not Yes/No");
        }
        break;
      case DATE:
        // MM/dd/yyyy
        if (v.length() != 10 || v.charAt(2) != '/' || v.charAt(5) != '/') {
          throw new IllegalArgumentException("not MM/dd/yyyy");
        }
        row.put(name, v.substring(6) + "-" + v.substring(0, 2) + "-" + v.substring(3, 5));
        break;
      default:
        row.put(name, v);
        break;
      }
    } catch (RuntimeException e) {
      throw new RuntimeException("NID export: record " + rec + " column " + name
          + " bad value '" + v + "': " + e.getMessage(), e);
    }
  }

  /** RFC 4180 parser: quoted cells may hold commas, doubled quotes and line breaks. */
  static List<List<String>> parseCsv(String s) {
    List<List<String>> records = new ArrayList<List<String>>();
    List<String> cur = new ArrayList<String>();
    StringBuilder cell = new StringBuilder();
    boolean quoted = false;
    int n = s.length();
    for (int i = 0; i < n; i++) {
      char ch = s.charAt(i);
      if (quoted) {
        if (ch == '"') {
          if (i + 1 < n && s.charAt(i + 1) == '"') {
            cell.append('"');
            i++;
          } else {
            quoted = false;
          }
        } else {
          cell.append(ch);
        }
      } else if (ch == '"') {
        quoted = true;
      } else if (ch == ',') {
        cur.add(cell.toString());
        cell.setLength(0);
      } else if (ch == '\n' || ch == '\r') {
        if (ch == '\r' && i + 1 < n && s.charAt(i + 1) == '\n') {
          i++;
        }
        cur.add(cell.toString());
        cell.setLength(0);
        records.add(cur);
        cur = new ArrayList<String>();
      } else {
        cell.append(ch);
      }
    }
    if (quoted) {
      throw new RuntimeException("NID export: unterminated quoted cell");
    }
    if (cell.length() > 0 || !cur.isEmpty()) {
      cur.add(cell.toString());
      records.add(cur);
    }
    return records;
  }
}
