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

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Locale;

/**
 * Assigns a stable code and one wording to the class-of-admission row labels of the OHSS LPR
 * tables, whose wording changes between publications. Rows must be fed in sheet order: a detail
 * row belongs to the major class above it. An unrecognised label is an error.
 */
final class OhssAdmissionClasses {

  private static final String IMMEDIATE = "immediate_relatives";
  private static final String FAMILY = "family_preference";
  private static final String EMPLOYMENT = "employment_preference";

  /** {code, published label prefix (lower case), class name}. */
  private static final String[][] MAJORS = {
      {IMMEDIATE, "immediate relatives of u.s. citizens", "Immediate relatives of U.S. citizens"},
      {FAMILY, "family-sponsored preferences", "Family-sponsored preferences"},
      {EMPLOYMENT, "employment-based preferences", "Employment-based preferences"},
      {"diversity", "diversity", "Diversity"},
      {"refugees", "refugees", "Refugees"},
      {"asylees", "asylees", "Asylees"},
      {"parolees", "parolees", "Parolees"},
      {"children_born_abroad", "children born abroad to",
          "Children born abroad to noncitizen residents"},
      {"iraqi_afghan_us_employees", "certain iraqis and afghans employed",
          "Certain Iraqis and Afghans employed by U.S. Government and their spouses and children"},
      {"cancellation_of_removal", "cancellation of removal", "Cancellation of removal"},
      {"trafficking_victims", "victims of human trafficking", "Victims of human trafficking"},
      {"crime_victims", "victims of crimes", "Victims of crimes and their immediate relatives"},
      {"nacara", "nicaraguan adjustment and central american relief act",
          "Nicaraguan Adjustment and Central American Relief Act (NACARA)"},
      {"hrifa", "haitian refugee immigration fairness act",
          "Haitian Refugee Immigration Fairness Act (HRIFA)"},
      {"other", "other", "Other"},
  };

  /** {major code, code, published label prefix (lower case), class name}. */
  private static final String[][] DETAILS = {
      {IMMEDIATE, "immediate_spouses", "spouses", "Spouses"},
      {IMMEDIATE, "immediate_children", "children", "Children"},
      {IMMEDIATE, "immediate_parents", "parents", "Parents"},
      {FAMILY, "family_first", "first:",
          "First: Unmarried sons/daughters of U.S. citizens and their children"},
      {FAMILY, "family_second", "second:",
          "Second: Spouses, children, and unmarried sons/daughters of lawful permanent residents"},
      {FAMILY, "family_third", "third:",
          "Third: Married sons/daughters of U.S. citizens and their spouses and children"},
      {FAMILY, "family_fourth", "fourth:",
          "Fourth: Brothers/sisters of U.S. citizens and their spouses and children"},
      {EMPLOYMENT, "employment_first", "first:", "First: Priority workers"},
      {EMPLOYMENT, "employment_second", "second:",
          "Second: Professionals with advanced degrees or persons of exceptional ability"},
      {EMPLOYMENT, "employment_third", "third:",
          "Third: Skilled workers, professionals, and unskilled workers"},
      {EMPLOYMENT, "employment_fourth", "fourth:", "Fourth: Certain special immigrants"},
      {EMPLOYMENT, "employment_fifth", "fifth:", "Fifth: Employment creation (investors)"},
  };

  private String major;

  /** Forgets the current major class; call at the start of each admission-type section. */
  void reset() {
    major = null;
  }

  /** Writes class_level, major_class_code, class_code and class_of_admission for a row label. */
  void describe(String label, ObjectNode node) {
    String key = label.toLowerCase(Locale.ROOT);
    if ("total".equals(key)) {
      write(node, "total", "total", "total", "Total");
      major = null;
      return;
    }
    for (String[] d : DETAILS) {
      if (d[0].equals(major) && key.startsWith(d[2])) {
        write(node, "detail", d[0], d[1], d[3]);
        return;
      }
    }
    for (String[] m : MAJORS) {
      if (key.startsWith(m[1])) {
        major = m[0];
        write(node, "major", m[0], m[0], m[2]);
        return;
      }
    }
    throw new IllegalStateException("unrecognised class of admission '" + label + "'");
  }

  private static void write(ObjectNode node, String level, String majorCode, String code,
      String name) {
    node.put("class_level", level);
    node.put("major_class_code", majorCode);
    node.put("class_code", code);
    node.put("class_of_admission", name);
  }
}
