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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RequestContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link AfdcVehicleRegistrationsTransformer}. */
@Tag("unit")
class AfdcVehicleRegistrationsTransformerTest {

  private static final String[] HEADINGS = {
      "Electric (EV)", "Plug-In Hybrid Electric (PHEV)", "Hybrid Electric (HEV)", "Biodiesel",
      "Ethanol/Flex (E85)", "Compressed Natural Gas (CNG)", "Propane", "Hydrogen", "Methanol",
      "Gasoline", "Diesel", "Unknown Fuel"};

  private static final String[] STATES = {
      "Alabama", "Alaska", "Arizona", "Arkansas", "California", "Colorado", "Connecticut",
      "Delaware", "District of Columbia", "Florida", "Georgia", "Hawaii", "Idaho", "Illinois",
      "Indiana", "Iowa", "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland",
      "Massachusetts", "Michigan", "Minnesota", "Mississippi", "Missouri", "Montana",
      "Nebraska", "Nevada", "New Hampshire", "New Jersey", "New Mexico", "New York",
      "North Carolina", "North Dakota", "Ohio", "Oklahoma", "Oregon", "Pennsylvania",
      "Rhode Island", "South Carolina", "South Dakota", "Tennessee", "Texas", "Utah",
      "Vermont", "Virginia", "Washington", "West Virginia", "Wisconsin", "Wyoming"};

  private static String page(int year, String[] headings, int states) {
    StringBuilder s = new StringBuilder("<table id=\"vehicle_registration\"><caption>" + year
        + " Light-Duty Vehicle Registration Counts</caption><thead><tr><th>State</th>");
    for (String h : headings) {
      s.append("<th>").append(h).append("</th>");
    }
    s.append("</tr></thead><tbody>");
    for (int i = 0; i < states; i++) {
      s.append("<tr><td>").append(STATES[i]).append("</td>");
      for (int f = 0; f < headings.length; f++) {
        s.append("<td> 1,234,500 </td>");
      }
      s.append("</tr>");
    }
    return s.append("</tbody><tfoot><tr><td>United States</td></tr></tfoot></table>").toString();
  }

  private static String transform(String html) {
    RequestContext context = RequestContext.builder()
        .url("https://afdc.energy.gov/vehicle-registration?year=2023")
        .dimensionValues(Collections.singletonMap("effective_year", "2023"))
        .build();
    return new AfdcVehicleRegistrationsTransformer().transform(html, context);
  }

  @Test void emitsOneRowPerStateAndFuel() {
    String json = transform(page(2023, HEADINGS, 51));
    assertTrue(json.startsWith("[{\"state_fips\":\"01\",\"state_abbr\":\"AL\","
        + "\"state_name\":\"Alabama\",\"fuel_type\":\"battery_electric\","
        + "\"registrations\":1234500,"), json.substring(0, 160));
    assertTrue(json.split("\"state_fips\"").length - 1 == 51 * 12);
  }

  @Test void rejectsAnotherYearsTable() {
    assertThrows(IllegalStateException.class, () -> transform(page(2022, HEADINGS, 51)));
  }

  @Test void rejectsReorderedColumns() {
    String[] swapped = HEADINGS.clone();
    swapped[0] = HEADINGS[1];
    swapped[1] = HEADINGS[0];
    assertThrows(IllegalStateException.class, () -> transform(page(2023, swapped, 51)));
  }

  @Test void rejectsMissingState() {
    assertThrows(IllegalStateException.class, () -> transform(page(2023, HEADINGS, 50)));
  }
}
