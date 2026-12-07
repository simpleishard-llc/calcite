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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class HouseholdWealthDistributionProviderTest {

  private static final String HEADLINE = "Date,Category,Net worth,Assets,Real estate,"
      + "Consumer durables,Corporate equities and mutual fund shares,DB pension entitlements,"
      + "DC pension entitlements,Unincorporated businesses,Other assets,Liabilities,"
      + "Home mortgages,Consumer credit,Other liabilities";

  private static final String DETAIL = "Date,Category,Assets,Nonfinancial assets,Real estate,"
      + "Consumer durables,Financial assets,Deposits,Money market fund shares,Debt securities,"
      + "U.S. government and municipal securities,Corporate and foreign bonds,Loans (Assets),"
      + "Other loans and advances (Assets),Mortgages,Corporate equities and mutual fund shares,"
      + "Life insurance reserves,Annuities,DC pension entitlements,DB pension entitlements,"
      + "Miscellaneous other equity,Miscellaneous assets,Liabilities,Loans (Liabilities),"
      + "Home mortgages,Consumer credit,Depository institutions loans n.e.c.,"
      + "Other loans and advances (Liabilities),Deferred and unpaid life insurance premiums,"
      + "Net worth,Household count";

  private static final String[][] FILES = {
      {"generation", "Silent,BabyBoom,GenX,Millennial", ""},
      {"age", "ageunder40,age40to54,age55to69,age70plus", ""},
      {"networth", "TopPt1,RemainingTop1,Next9,Next40,Bottom50", ",Minimum Wealth Cutoff"},
      {"income", "pct99to100,pct80to99,pct60to80,pct40to60,pct20to40,pct00to20",
          ",Minimum Income Cutoff,Maximum Income Cutoff"},
      {"education", "College,SomeCollege,HS,NoHS", ""},
      {"race", "White,Black,Hispanic,Other", ""}
  };

  /** A zip of every file, each numeric cell 7, except DC pension in the headline levels (9). */
  private static byte[] zip(String skipCategory, String... quarters) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes)) {
      for (String[] file : FILES) {
        for (String kind : new String[] {"levels", "shares", "levels-detail", "shares-detail"}) {
          boolean detail = kind.endsWith("-detail");
          String header = detail ? DETAIL + file[2] : HEADLINE;
          StringBuilder csv = new StringBuilder(header).append('\n');
          String[] columns = header.split(",");
          for (String quarter : quarters) {
            for (String category : file[1].split(",")) {
              if (category.equals(skipCategory) && quarter.equals("1989:Q4")) {
                continue;
              }
              csv.append(quarter).append(',').append(category);
              for (int i = 2; i < columns.length; i++) {
                boolean blank = columns[i].startsWith("Maximum");
                boolean notAvailable = kind.equals("shares-detail")
                    && columns[i].equals("Corporate and foreign bonds");
                boolean headlineDc = kind.equals("levels")
                    && columns[i].equals("DC pension entitlements");
                csv.append(',')
                    .append(blank ? "" : notAvailable ? "NA" : headlineDc ? "9" : "7");
              }
              csv.append('\n');
            }
          }
          out.putNextEntry(new ZipEntry("dfa-" + file[0] + "-" + kind + ".csv"));
          out.write(csv.toString().getBytes(StandardCharsets.UTF_8));
          out.closeEntry();
        }
      }
    }
    return bytes.toByteArray();
  }

  private static List<Map<String, Object>> parse(byte[] zip) throws IOException {
    return HouseholdWealthDistributionProvider.parse(new ByteArrayInputStream(zip), 1);
  }

  private static Map<String, Object> row(List<Map<String, Object>> rows, String group,
      String item) {
    for (Map<String, Object> r : rows) {
      if (group.equals(r.get("group_code")) && item.equals(r.get("item"))) {
        return r;
      }
    }
    throw new AssertionError("no row " + group + " " + item);
  }

  @Test void emitsOneRowPerGroupItemAndQuarter() throws IOException {
    List<Map<String, Object>> rows = parse(zip(null, "1989:Q3", "1989:Q4"));
    assertEquals(27 * 31 * 2, rows.size());

    Map<String, Object> dc = row(rows, "gen_x", "dc_pension_entitlements");
    assertEquals(7L, dc.get("level_millions_usd"));
    assertEquals(9L,
        row(rows, "gen_x", "dc_pension_entitlements_and_annuities").get("level_millions_usd"));
    assertEquals("generation", dc.get("distribution"));
    assertEquals(1989, dc.get("year"));
    assertEquals(3, dc.get("quarter"));
    assertEquals("1989Q3", dc.get("period"));
    assertEquals(7L, dc.get("household_count"));
    assertNull(dc.get("min_wealth_cutoff_usd"));

    assertNull(row(rows, "gen_x", "corporate_and_foreign_bonds").get("share_pct"));
    assertEquals(7L, row(rows, "top_0_1_pct", "assets").get("min_wealth_cutoff_usd"));
    assertEquals(7L, row(rows, "top_1_pct", "assets").get("min_income_cutoff_usd"));
    assertNull(row(rows, "top_1_pct", "assets").get("max_income_cutoff_usd"));
  }

  @Test void failsOnAMissingGroupQuarter() {
    assertThrows(IOException.class, () -> parse(zip("GenX", "1989:Q3", "1989:Q4")));
  }

  @Test void failsOnAGapInTheQuarters() {
    assertThrows(IOException.class, () -> parse(zip(null, "1989:Q3", "1990:Q1")));
  }
}
