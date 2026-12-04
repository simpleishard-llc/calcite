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

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns one fixed-width record of the FBI Supplementary Homicide Report (SHR) master file
 * into one incident row.
 *
 * <p>A record carries the first victim's demographics, the number of additional victims and
 * offenders, and eleven offender slots (the primary one plus ten), each with its own weapon,
 * relationship and circumstance. Some records leave the primary slot blank and list their
 * offenders in the later slots, so the offender columns of the output describe the first
 * listed slot, and the firearm flags cover every listed slot. See {@code crime/shr_layout.json}.
 *
 * <p>A record that does not carry the SHR identifier (the end-of-file marker of the older
 * files) is dropped with a WARN. A record whose year, month or counts contradict the file
 * layout fails the load.
 */
public class ShrIncidentTransformer implements RowTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(ShrIncidentTransformer.class);

  /** Record identifier of the SHR master file. */
  private static final String SHR_IDENTIFIER = "6";

  private static final int OFFENDER_SLOTS = 11;

  /** FBI ORI state prefixes that differ from the postal abbreviation. */
  private static final Map<String, String> ORI_STATE_OVERRIDES = new HashMap<String, String>();

  /** SHR weapon code to label. */
  private static final Map<String, String> WEAPONS = new HashMap<String, String>();

  /** SHR firearm weapon code to firearm type. */
  private static final Map<String, String> FIREARM_TYPES = new HashMap<String, String>();

  static {
    ORI_STATE_OVERRIDES.put("NB", "NE");
    ORI_STATE_OVERRIDES.put("GM", "GU");

    FIREARM_TYPES.put("11", "firearm_type_not_stated");
    FIREARM_TYPES.put("12", "handgun");
    FIREARM_TYPES.put("13", "rifle");
    FIREARM_TYPES.put("14", "shotgun");
    FIREARM_TYPES.put("15", "other_gun");

    WEAPONS.put("11", "Firearm, type not stated");
    WEAPONS.put("12", "Handgun");
    WEAPONS.put("13", "Rifle");
    WEAPONS.put("14", "Shotgun");
    WEAPONS.put("15", "Other gun");
    WEAPONS.put("20", "Knife or cutting instrument");
    WEAPONS.put("30", "Blunt object");
    WEAPONS.put("40", "Personal weapons (hands, fists, feet)");
    WEAPONS.put("50", "Poison");
    WEAPONS.put("55", "Pushed or thrown out window");
    WEAPONS.put("60", "Explosives");
    WEAPONS.put("65", "Fire");
    WEAPONS.put("70", "Narcotics or drugs");
    WEAPONS.put("75", "Drowning");
    WEAPONS.put("80", "Strangulation");
    WEAPONS.put("85", "Asphyxiation");
    WEAPONS.put("90", "Other or unknown weapon");
  }

  /** Weapon code the 2019 file carries that the FBI code list does not define. */
  private static final String UNDEFINED_WEAPON_CODE = "35";

  /** Default constructor required for reflection-based instantiation. */
  public ShrIncidentTransformer() {
  }

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    String year = context.getDimensionValues().get("year");
    long recordNumber = context.getRowNumber() + 1;
    if (!SHR_IDENTIFIER.equals(text(row, "identifier_code"))) {
      LOGGER.warn("Dropping non-SHR record {} of the {} master file", recordNumber, year);
      return new ArrayList<Map<String, Object>>();
    }
    String where = "SHR " + year + " record " + recordNumber;

    String year2 = text(row, "year_2digit");
    if (year2 == null || !year.endsWith(year2)) {
      throw new IllegalStateException(where + " carries year '" + year2 + "'");
    }
    int month = number(row, "offense_month", where);
    if (month < 1 || month > 12) {
      throw new IllegalStateException(where + " carries month " + month);
    }
    String ori = text(row, "ori");
    if (ori == null || ori.length() != 7) {
      throw new IllegalStateException(where + " carries ORI '" + ori + "'");
    }
    String prefix = ori.substring(0, 2);

    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("state_abbr",
        ORI_STATE_OVERRIDES.containsKey(prefix) ? ORI_STATE_OVERRIDES.get(prefix) : prefix);
    out.put("year", Integer.valueOf(year));
    out.put("month", month);
    out.put("ori", ori);
    out.put("record_number", recordNumber);
    out.put("incident_number", text(row, "incident_number"));
    out.put("agency_name", text(row, "agency_name"));
    out.put("population_group", text(row, "population_group"));
    out.put("agency_population", number(row, "population", where));
    out.put("homicide_type", homicideType(text(row, "homicide_type_code"), where));
    out.put("situation_code", text(row, "situation_code"));
    out.put("victim_count", 1 + number(row, "additional_victim_count", where));
    out.put("offender_count", 1 + number(row, "additional_offender_count", where));
    out.put("victim_age", age(text(row, "victim_age_raw"), where));
    out.put("victim_sex", text(row, "victim_sex"));
    out.put("victim_race", text(row, "victim_race"));
    out.put("victim_ethnicity", text(row, "victim_ethnicity"));

    int first = 0;
    Map<String, Boolean> used = new LinkedHashMap<String, Boolean>();
    for (String type : FIREARM_TYPES.values()) {
      used.put(type, Boolean.FALSE);
    }
    for (int slot = 1; slot <= OFFENDER_SLOTS; slot++) {
      if (!listed(row, slot)) {
        continue;
      }
      if (first == 0) {
        first = slot;
      }
      String weapon = text(row, "offender" + slot + "_weapon");
      if (weapon != null && !WEAPONS.containsKey(weapon)
          && !UNDEFINED_WEAPON_CODE.equals(weapon)) {
        throw new IllegalStateException(where + " carries unknown weapon code '" + weapon + "'");
      }
      if (FIREARM_TYPES.containsKey(weapon)) {
        used.put(FIREARM_TYPES.get(weapon), Boolean.TRUE);
      }
    }

    String p = "offender" + first + "_";
    String weaponCode = first == 0 ? null : text(row, p + "weapon");
    String circumstance = first == 0 ? null : text(row, p + "circumstance");
    out.put("offender_age", first == 0 ? null : age(text(row, p + "age"), where));
    out.put("offender_sex", first == 0 ? null : text(row, p + "sex"));
    out.put("offender_race", first == 0 ? null : text(row, p + "race"));
    out.put("offender_ethnicity", first == 0 ? null : text(row, p + "ethnicity"));
    out.put("weapon_code", weaponCode);
    out.put("weapon", weaponCode == null ? null : WEAPONS.get(weaponCode));
    out.put("relationship_code", first == 0 ? null : text(row, p + "relationship"));
    out.put("circumstance_code", circumstance);
    out.put("subcircumstance_code", first == 0 ? null : text(row, p + "subcircumstance"));
    out.put("is_justifiable", "80".equals(circumstance) || "81".equals(circumstance));

    List<String> types = new ArrayList<String>();
    for (Map.Entry<String, Boolean> entry : used.entrySet()) {
      if (entry.getValue()) {
        types.add(entry.getKey());
      }
    }
    Collections.sort(types);
    out.put("firearm_used", !types.isEmpty());
    out.put("firearm_type",
        types.isEmpty() ? null : types.size() == 1 ? types.get(0) : "multiple_types");
    out.put("handgun_used", used.get("handgun"));
    out.put("rifle_used", used.get("rifle"));
    out.put("shotgun_used", used.get("shotgun"));
    out.put("other_gun_used", used.get("other_gun"));
    out.put("firearm_type_not_stated_used", used.get("firearm_type_not_stated"));
    return Collections.singletonList(out);
  }

  /** Returns whether an offender slot carries any value. */
  private static boolean listed(Map<String, Object> row, int slot) {
    String p = "offender" + slot + "_";
    return text(row, p + "age") != null || text(row, p + "sex") != null
        || text(row, p + "weapon") != null;
  }

  private static String homicideType(String code, String where) {
    if ("A".equals(code)) {
      return "murder_nonnegligent_manslaughter";
    }
    if ("B".equals(code)) {
      return "negligent_manslaughter";
    }
    throw new IllegalStateException(where + " carries unknown homicide type '" + code + "'");
  }

  /**
   * Decodes an SHR age: the infant codes {@code NN}, {@code NB} and {@code BB} (under one
   * year) are 0; {@code 00}, {@code NS} (not specified) or blank is null; {@code 99} means 99
   * or older.
   */
  private static Integer age(String value, String where) {
    if (value == null || "00".equals(value) || "NS".equals(value)) {
      return null;
    }
    if ("NN".equals(value) || "NB".equals(value) || "BB".equals(value)) {
      return 0;
    }
    return parse(value, "age", where);
  }

  /** Returns a count field, where a blank field is zero. */
  private static int number(Map<String, Object> row, String field, String where) {
    String value = text(row, field);
    return value == null ? 0 : parse(value, field, where);
  }

  private static int parse(String value, String field, String where) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      throw new IllegalStateException(where + " carries a non-numeric " + field + " '"
          + value + "'", e);
    }
  }

  /** Returns the trimmed field value, or null when blank. */
  private static String text(Map<String, Object> row, String field) {
    Object value = row.get(field);
    if (value == null) {
      return null;
    }
    String text = value.toString().trim();
    return text.isEmpty() ? null : text;
  }
}
