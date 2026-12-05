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
package org.apache.calcite.adapter.govdata.fiscal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests reading the state general fund tables of NASBO's Fiscal Survey of States. */
@Tag("unit")
class StateGeneralFundBalancesProviderTest {

  private static final String NAMES = "Alabama,Alaska,Arizona,Arkansas,California,Colorado,"
      + "Connecticut,Delaware,Florida,Georgia,Hawaii,Idaho,Illinois,Indiana,Iowa,Kansas,"
      + "Kentucky,Louisiana,Maine,Maryland,Massachusetts,Michigan,Minnesota,Mississippi,"
      + "Missouri,Montana,Nebraska,Nevada,New Hampshire,New Jersey,New Mexico,New York,"
      + "North Carolina,North Dakota,Ohio,Oklahoma,Oregon,Pennsylvania,Rhode Island,"
      + "South Carolina,South Dakota,Tennessee,Texas,Utah,Vermont,Virginia,Washington,"
      + "West Virginia,Wisconsin,Wyoming";

  /** A line whose characters are five points wide, as in a monospaced page. */
  private static StateGeneralFundBalancesProvider.Line line(String text) {
    float[] edges = new float[text.length()];
    for (int i = 0; i < edges.length; i++) {
      edges[i] = 5f * (i + 1);
    }
    return new StateGeneralFundBalancesProvider.Line(text, edges);
  }

  private static List<Map<String, Object>> parse(List<String> text) throws IOException {
    List<StateGeneralFundBalancesProvider.Line> lines =
        new ArrayList<StateGeneralFundBalancesProvider.Line>();
    for (String t : text) {
      lines.add(line(t));
    }
    return StateGeneralFundBalancesProvider.parse(lines, 2025, "FALL", "u");
  }

  private static List<String> table(int number, int fiscalYear, String stage) {
    List<String> lines = new ArrayList<String>();
    lines.add("TABLE " + number);
    lines.add("Fiscal " + fiscalYear + " State General Fund, " + stage + " (Millions)");
    lines.add("State Balance Revenues Adjustments Resources Expenditures Adjustments Balance");
    // 1000 in the last fiscal year; earlier ones differ.
    int revenues = 1000 - (2026 - fiscalYear);
    for (String name : NAMES.split(",")) {
      if ("Colorado".equals(name)) {
        lines.add("  Colorado* ** 100 1,000 0 1,100 1,000 0 100 100");
      } else if ("Georgia".equals(name)) {
        lines.add("2025 405.4 31.7  Georgia* $100 $1,000 $0 $1,100 $900 $0 $200 N/A  Georgia 1");
      } else {
        lines.add("  " + name + "* $100 $" + revenues + " - 50 $" + (revenues + 50) + " $900 $0 $"
            + (revenues - 850) + " $90 Jun-25");
      }
    }
    lines.add("Total $1 $1 $1 $1 $1 $1");
    lines.add("NOTES: N/A indicates data are not available. *See Notes to Table. **In these "
        + "states, the ending balance includes the balance in the rainy day fund.");
    return lines;
  }

  private static List<String> edition() {
    List<String> lines = new ArrayList<String>(table(1, 2024, "Actual"));
    lines.addAll(table(2, 2025, "Preliminary Actual"));
    lines.addAll(table(3, 2026, "Enacted"));
    return lines;
  }

  private static Map<String, Object> find(List<Map<String, Object>> rows, int fy, String state) {
    for (Map<String, Object> row : rows) {
      if (Integer.valueOf(fy).equals(row.get("fiscal_year"))
          && state.equals(row.get("state_abbr"))) {
        return row;
      }
    }
    throw new AssertionError("no row " + fy + " " + state);
  }

  @Test void readsThreeFiscalYearsOfFiftyStates() throws IOException {
    List<Map<String, Object>> rows =
        parse(edition());
    assertEquals(150, rows.size());
    Map<String, Object> wi = find(rows, 2026, "WI");
    assertEquals("ENACTED", wi.get("data_stage"));
    assertEquals(-50d, wi.get("revenue_adjustments_millions"));
    assertEquals(240d, wi.get("total_balance_millions"));
    assertEquals(10d, wi.get("rainy_day_fund_pct_of_expenditures"));
    assertEquals("PRELIMINARY_ACTUAL", find(rows, 2025, "WI").get("data_stage"));
  }

  @Test void endingBalanceHoldingTheRainyDayFundIsNotCountedTwice() throws IOException {
    Map<String, Object> co = find(
        parse(edition()), 2024, "CO");
    assertEquals(Boolean.TRUE, co.get("ending_balance_includes_rainy_day_fund"));
    assertEquals(100d, co.get("total_balance_millions"));
  }

  @Test void unreportedRainyDayFundIsNullAndTotalUnknown() throws IOException {
    Map<String, Object> ga = find(
        parse(edition()), 2024, "GA");
    assertNull(ga.get("rainy_day_fund_balance_millions"));
    assertNull(ga.get("total_balance_millions"));
    assertEquals(200d, ga.get("ending_balance_millions"));
  }

  @Test void virginiaIsNotReadFromTheWestVirginiaLine() {
    assertNull(StateGeneralFundBalancesProvider.StateLine.find(
        line(" West Virginia 1 2 3 4 5 6 7 8"), "Virginia"));
    assertArrayEquals(new Double[] {1d, 2d, 3d, 4d, 5d, 6d, 7d, 8d},
        StateGeneralFundBalancesProvider.StateLine.find(
            line(" Virginia 1 2 3 4 5 6 7 8"), "Virginia").values);
  }

  @Test void emptyCellStaysNullAndLaterAmountsKeepTheirColumns() {
    float[] columns = {30, 40, 50, 60, 70, 80, 90, 100};
    StateGeneralFundBalancesProvider.Line blank = line("Ohio   2 3 4 5 6 7 8");
    assertNull(StateGeneralFundBalancesProvider.StateLine.find(blank, "Ohio"));
    assertArrayEquals(new Double[] {null, 2d, 3d, 4d, 5d, 6d, 7d, 8d},
        StateGeneralFundBalancesProvider.StateLine
            .findWithEmptyCells(blank, "Ohio", columns).values);
  }

  @Test void missingStateFails() {
    List<String> lines = edition();
    lines.removeIf(line -> line.contains("Wyoming"));
    IOException e = assertThrows(IOException.class,
        () -> parse(lines));
    assertTrue(e.getMessage().contains("Wyoming"), e.getMessage());
  }

  @Test void missingFiscalYearTableFails() {
    List<String> lines = table(1, 2024, "Actual");
    assertThrows(IOException.class,
        () -> parse(lines));
  }

  @Test void aTableRepeatingThePriorYearFails() {
    List<String> lines = new ArrayList<String>(table(1, 2024, "Actual"));
    lines.addAll(table(2, 2025, "Preliminary Actual"));
    for (String line : table(2, 2025, "Preliminary Actual")) {
      lines.add(line.replace("Fiscal 2025", "Fiscal 2026").replace("Preliminary Actual", "Enacted"));
    }
    IOException e = assertThrows(IOException.class, () -> parse(lines));
    assertTrue(e.getMessage().contains("repeats"), e.getMessage());
  }

  @Test void shiftedColumnsFail() {
    List<String> lines = new ArrayList<String>();
    for (String line : edition()) {
      lines.add(line.replace("* $100 $", "* $9,000 $"));
    }
    assertThrows(IOException.class,
        () -> parse(lines));
  }

  @Test void archiveLinksNameTheEditionsOfAYear() {
    String html = "<a href='https://x/Fiscal Survey/a.pdf'>2025&nbsp;Fall</a>"
        + "<a href='https://x/b.pdf'>2025 Spring</a><a href='https://x/s.pdf'>Summary</a>"
        + "<a href='https://x/c.pdf'>2024 Fall</a>";
    Map<String, String> found =
        StateGeneralFundBalancesProvider.editions(html, "https://x/", 2025);
    assertEquals(2, found.size());
    assertEquals("https://x/Fiscal%20Survey/a.pdf", found.get("FALL"));
  }
}
