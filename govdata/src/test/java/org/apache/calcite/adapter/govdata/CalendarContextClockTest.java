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
package org.apache.calcite.adapter.govdata;

import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The calendar context the factory publishes reads the same clock as dimension resolution. */
@Tag("unit")
class CalendarContextClockTest {

  private static final String[] KEYS = {
      "GOVDATA_CURRENT_DATE", "GOVDATA_CURRENT_MONTH", "GOVDATA_CURRENT_MONTH_TOKEN",
      "GOVDATA_CURRENT_YEAR", "GOVDATA_CURRENT_QUARTER", "GOVDATA_CURRENT_QUARTER_TOKEN"
  };

  private final Map<String, String> saved = new HashMap<String, String>();

  @AfterEach void restore() {
    PipelineClock.clearOverride();
    for (Map.Entry<String, String> entry : saved.entrySet()) {
      if (entry.getValue() == null) {
        System.clearProperty(entry.getKey());
      } else {
        System.setProperty(entry.getKey(), entry.getValue());
      }
    }
  }

  @Test void lastDayOfTheYear() throws Exception {
    publishOn(LocalDate.of(2026, 12, 31));
    assertEquals("2026", System.getProperty("GOVDATA_CURRENT_YEAR"));
    assertEquals("12", System.getProperty("GOVDATA_CURRENT_MONTH"));
    assertEquals("2026Q4", System.getProperty("GOVDATA_CURRENT_QUARTER_TOKEN"));
  }

  @Test void firstDayOfTheYear() throws Exception {
    publishOn(LocalDate.of(2027, 1, 1));
    assertEquals("2027", System.getProperty("GOVDATA_CURRENT_YEAR"));
    assertEquals("01", System.getProperty("GOVDATA_CURRENT_MONTH"));
    assertEquals("2027Q1", System.getProperty("GOVDATA_CURRENT_QUARTER_TOKEN"));
  }

  private void publishOn(LocalDate date) throws Exception {
    for (String key : KEYS) {
      saved.put(key, System.getProperty(key));
    }
    PipelineClock.setOverrideForTest(date);
    Method method = GovDataSchemaFactory.class.getDeclaredMethod("setCrossSchemaProperties",
        String.class, Map.class);
    method.setAccessible(true);
    method.invoke(new GovDataSchemaFactory(), "ref", new HashMap<String, Object>());
  }
}
