/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.econ;

import com.fasterxml.jackson.databind.node.TextNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class ConsolidatedScreeningListDateTest {
  @Test void slashAfterDayIsReadAsMonthDayYear() {
    assertEquals("2026-10-22", ConsolidatedScreeningListTransformer.isoDate(new TextNode("1022/2026")));
    assertEquals("2027-10-22", ConsolidatedScreeningListTransformer.isoDate(new TextNode("1022/2027")));
  }

  @Test void existingFormsStillParse() {
    assertEquals("2026-10-22", ConsolidatedScreeningListTransformer.isoDate(new TextNode("2026-10-22")));
    assertEquals("2026-01-02", ConsolidatedScreeningListTransformer.isoDate(new TextNode("1/2/2026")));
  }

  @Test void outOfRangeStillFails() {
    assertThrows(IllegalStateException.class,
        () -> ConsolidatedScreeningListTransformer.isoDate(new TextNode("1322/2026")));
    assertThrows(IllegalStateException.class,
        () -> ConsolidatedScreeningListTransformer.isoDate(new TextNode("garbage")));
  }
}
