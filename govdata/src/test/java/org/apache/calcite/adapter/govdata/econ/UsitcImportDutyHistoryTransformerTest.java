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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** {@link UsitcImportDutyHistoryTransformer}: parsing the published Table 1 text. */
@Tag("unit")
class UsitcImportDutyHistoryTransformerTest {

  private static final String COVER = "Office of Operations \nMarch 2026 \n"
      + "Table 1 U.S. Imports for consumption, duties collected, and ratio, 1891-2025 \n";

  private static final String HEAD = COVER
      + "Year1 Duty free total Dutiable total Total Duties collected dutiable total \n"
      + "McKinley Law         \n(Effective Oct. 6, 1890)         \n"
      + "1891 379,028 44.8 466,455 55.2 845,483 215,791 46.3 25.5 \n"
      + "1892 448,771 55.8 355,527 44.2 804,298 173,098 48.7 21.5 \n"
      + "Annual average 413,900 50.2 410,991 49.8 824,891 194,445 47.3 23.6 \n";

  private static final String END =
      "Source: Compiled from official statistics. \n1Fiscal years for 1891-1918. \n";

  @Test void readsRowsAmountsRatiosAndLaw() throws IOException {
    List<Map<String, Object>> rows = UsitcImportDutyHistoryTransformer.parse(HEAD + END);
    assertEquals(2, rows.size());
    Map<String, Object> first = rows.get(0);
    assertEquals(1891, first.get("year"));
    assertEquals("full_year", first.get("period"));
    assertEquals("fiscal", first.get("year_basis"));
    assertEquals("McKinley Law", first.get("tariff_law"));
    assertEquals(845483000L, first.get("total_value_usd"));
    assertEquals(215791000L, first.get("duties_collected_usd"));
    assertEquals(46.3, first.get("ave_rate_dutiable_pct"));
    assertEquals(25.5, first.get("ave_rate_total_pct"));
    assertEquals("March 2026", first.get("publication_date_label"));
  }

  @Test void keepsSplitYearsAsPublished() throws IOException {
    String text = COVER + "Fordney-McCumber Law         \n"
        + "1891 379,028 44.8 466,455 55.2 845,483 215,791 46.3 25.5 \n"
        + "1892 (Jan. – June 17) 1,102,107 64.6 603,891 35.4 1,705,998 269,357 44.6 15.8 \n"
        + "Tariff Act of 1930         \n"
        + "1892 (June 18 – Dec. 31) 979,016 69.5 429,063 30.5 1,408,079 192,528 44.9 13.7 \n"
        + END;
    List<Map<String, Object>> rows = UsitcImportDutyHistoryTransformer.parse(text);
    assertEquals(3, rows.size());
    assertEquals("jan_jun17", rows.get(1).get("period"));
    assertEquals("jun18_dec31", rows.get(2).get("period"));
    assertEquals("Tariff Act of 1930", rows.get(2).get("tariff_law"));
  }

  @Test void failsOnALineThatStartsLikeARowButDoesNotParse() {
    assertThrows(IOException.class, () -> UsitcImportDutyHistoryTransformer.parse(
        HEAD + "1893 432,450 51.9 400,283 \n" + END));
  }

  @Test void failsOnAGapInTheYears() {
    assertThrows(IOException.class, () -> UsitcImportDutyHistoryTransformer.parse(
        HEAD + "1894 372,462 59.1 257,646 40.9 630,108 128,882 50.0 20.5 \n" + END));
  }

  @Test void failsWhenAPublishedRatioContradictsItsValues() {
    assertThrows(IOException.class, () -> UsitcImportDutyHistoryTransformer.parse(
        HEAD + "1893 432,450 51.9 400,283 48.1 832,733 198,373 49.6 32.8 \n" + END));
  }

  @Test void failsWhenTheTableIsCutShort() {
    assertThrows(IOException.class, () -> UsitcImportDutyHistoryTransformer.parse(HEAD));
  }
}
