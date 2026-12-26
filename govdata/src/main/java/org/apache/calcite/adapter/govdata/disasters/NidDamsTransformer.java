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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the USACE National Inventory of Dams (NID) national CSV, one row per dam.
 *
 * <p>The national file starts with a one-line preamble ({@code Data Last Updated:,<date>})
 * ahead of the header row, so the standard CSV reader would take the preamble as the header.
 * This transformer drops it, reads the header, and maps the source columns to the
 * {@code disasters.dams} column set.
 */
public class NidDamsTransformer implements ResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String PREAMBLE = "Data Last Updated:";
  private static final DateTimeFormatter US_DATE = DateTimeFormatter.ofPattern("MM/dd/yyyy");

  /** Source column header, output column name, output type. */
  private static final String[][] COLUMNS = {
      {"Federal ID", "federal_id", "s"},
      {"NID ID", "nid_id", "s"},
      {"Dam Name", "dam_name", "s"},
      {"Other Names", "other_names", "s"},
      {"State or Federal Agency ID", "agency_dam_id", "s"},
      {"Owner Names", "owner_names", "s"},
      {"Primary Owner Type", "primary_owner_type", "s"},
      {"Primary Purpose", "primary_purpose", "s"},
      {"Purposes", "purposes", "s"},
      {"Source Agency", "source_agency", "s"},
      {"Latitude", "latitude", "d"},
      {"Longitude", "longitude", "d"},
      {"State", "state_name", "s"},
      {"County", "county_name", "s"},
      {"City", "city", "s"},
      {"River or Stream Name", "river_name", "s"},
      {"Congressional District", "congressional_district", "s"},
      {"State Regulated Dam", "state_regulated", "b"},
      {"State Regulatory Agency", "state_regulatory_agency", "s"},
      {"Federally Regulated Dam", "federally_regulated", "b"},
      {"Federal Agency Owners", "federal_agency_owners", "s"},
      {"Primary Dam Type", "primary_dam_type", "s"},
      {"Dam Types", "dam_types", "s"},
      {"Foundation", "foundation", "s"},
      {"Dam Height (Ft)", "dam_height_ft", "d"},
      {"NID Height (Ft)", "nid_height_ft", "d"},
      {"NID Height Category", "nid_height_category", "s"},
      {"Dam Length (Ft)", "dam_length_ft", "d"},
      {"Volume (Cubic Yards)", "volume_cubic_yards", "d"},
      {"Year Completed", "year_completed", "i"},
      {"Years Modified", "years_modified", "s"},
      {"NID Storage (Acre-Ft)", "nid_storage_acre_ft", "d"},
      {"Max Storage (Acre-Ft)", "max_storage_acre_ft", "d"},
      {"Normal Storage (Acre-Ft)", "normal_storage_acre_ft", "d"},
      {"Surface Area (Acres)", "surface_area_acres", "d"},
      {"Drainage Area (Sq Miles)", "drainage_area_sq_mi", "d"},
      {"Max Discharge (Cubic Ft/Second)", "max_discharge_cfs", "d"},
      {"Spillway Type", "spillway_type", "s"},
      {"Spillway Width (Ft)", "spillway_width_ft", "d"},
      {"Outlet Gate Type", "outlet_gate_type", "s"},
      {"Data Last Updated", "record_updated_date", "t"},
      {"Last Inspection Date", "last_inspection_date", "t"},
      {"Inspection Frequency", "inspection_frequency_years", "i"},
      {"Hazard Potential Classification", "hazard_potential", "s"},
      {"Condition Assessment", "condition_assessment", "s"},
      {"Condition Assessment Date", "condition_assessment_date", "t"},
      {"Operational Status", "operational_status", "s"},
      {"Operational Status Date", "operational_status_date", "t"},
      {"EAP Prepared", "eap_prepared", "s"},
      {"EAP Last Revision Date", "eap_last_revision_date", "t"},
      {"Inundation Maps Added to NID?", "inundation_maps_in_nid", "s"},
  };

  @Override
  public String transform(String response, RequestContext context) {
    try {
      BufferedReader reader = new BufferedReader(new StringReader(response));
      String headerLine = CsvRecordReader.readRecord(reader);
      if (headerLine != null && headerLine.startsWith(PREAMBLE)) {
        headerLine = CsvRecordReader.readRecord(reader);
      }
      if (headerLine == null) {
        throw new IllegalStateException("NID CSV has no header row from " + context.getUrl());
      }
      List<String> headerList = CsvRecordReader.splitFields(headerLine, ',');
      Map<String, Integer> index = new HashMap<String, Integer>();
      for (int i = 0; i < headerList.size(); i++) {
        index.put(headerList.get(i).trim(), Integer.valueOf(i));
      }
      int[] pos = new int[COLUMNS.length];
      for (int c = 0; c < COLUMNS.length; c++) {
        Integer p = index.get(COLUMNS[c][0]);
        if (p == null) {
          throw new IllegalStateException("NID CSV is missing column '" + COLUMNS[c][0]
              + "'; header was: " + headerLine);
        }
        pos[c] = p.intValue();
      }

      ArrayNode out = MAPPER.createArrayNode();
      String line;
      while ((line = CsvRecordReader.readRecord(reader)) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }
        List<String> v = CsvRecordReader.splitFields(line, ',');
        ObjectNode row = MAPPER.createObjectNode();
        for (int c = 0; c < COLUMNS.length; c++) {
          String raw = pos[c] < v.size() ? v.get(pos[c]).trim() : "";
          put(row, COLUMNS[c][1], COLUMNS[c][2], raw);
        }
        out.add(row);
      }
      if (out.size() == 0) {
        throw new IllegalStateException("NID CSV produced no rows from " + context.getUrl());
      }
      return out.toString();
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("Failed to transform NID CSV", e);
    }
  }

  private static void put(ObjectNode row, String name, String type, String raw) {
    if (raw.isEmpty()) {
      row.putNull(name);
      return;
    }
    switch (type.charAt(0)) {
    case 'd':
      row.put(name, Double.parseDouble(raw));
      break;
    case 'i':
      row.put(name, (int) Double.parseDouble(raw));
      break;
    case 'b':
      row.put(name, parseYesNo(name, raw));
      break;
    case 't':
      row.put(name, LocalDate.parse(raw, US_DATE).toString());
      break;
    default:
      row.put(name, raw);
      break;
    }
  }

  private static boolean parseYesNo(String name, String raw) {
    if ("Yes".equalsIgnoreCase(raw)) {
      return true;
    }
    if ("No".equalsIgnoreCase(raw)) {
      return false;
    }
    throw new IllegalStateException("NID column " + name + " has non Yes/No value '" + raw + "'");
  }
}
