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
package org.apache.calcite.adapter.govdata.law;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for how {@link HouseStockTransactionsProvider} classifies a PTR PDF and builds its
 * {@code member_ptr_filings} row.
 */
@Tag("unit")
class HousePtrFilingsTest {

  @Test void pagesWithoutTextAreAScannedFiling() {
    HouseStockTransactionsProvider.Reading reading =
        HouseStockTransactionsProvider.read(Arrays.asList("", " \n "));
    assertEquals("image_only", reading.parseStatus);
    assertEquals(0, reading.transactions.size());
  }

  @Test void textWithoutATransactionRowIsNotAScannedFiling() {
    HouseStockTransactionsProvider.Reading reading = HouseStockTransactionsProvider.read(
        Arrays.asList("Clerk of the House of Representatives, Legislative Resource Center, "
            + "135 Cannon Building, Washington, DC 20515"));
    assertEquals("no_transactions_read", reading.parseStatus);
    assertEquals(0, reading.transactions.size());
  }

  @Test void textWithTransactionRowsIsParsed() {
    HouseStockTransactionsProvider.Reading reading = HouseStockTransactionsProvider.read(
        Arrays.asList("ID Owner Asset Transaction\nType\nDate Notification\nDate\nAmount Cap.\nGains >\n$200?\n"
            + "SP Albemarle Corporation (ALB) [ST] S 12/21/202301/08/2024$1,001 - $15,000\n"));
    assertEquals("parsed", reading.parseStatus);
    assertEquals(1, reading.transactions.size());
  }

  @Test void filingRowOfAScannedFiling() {
    HouseFinancialDisclosureIndex.Entry entry = new HouseFinancialDisclosureIndex.Entry(
        "Khanna", "Ro", "P", "CA17", "5/9/2024", "8220000");
    Map<String, Object> row = HouseStockTransactionsProvider.filingRow("2024",
        new HouseStockTransactionsProvider.Filing(entry, "image_only", 0));
    assertEquals("house", row.get("chamber"));
    assertEquals("Khanna", row.get("filer_last_name"));
    assertEquals("Ro", row.get("filer_first_name"));
    assertEquals("CA", row.get("state"));
    assertEquals("17", row.get("district"));
    assertEquals("8220000", row.get("filing_id"));
    assertEquals("2024-05-09", row.get("filing_date"));
    assertEquals("image_only", row.get("parse_status"));
    assertEquals(Boolean.FALSE, row.get("has_transactions"));
    assertEquals(Integer.valueOf(0), row.get("transaction_row_count"));
    assertEquals("https://disclosures-clerk.house.gov/public_disc/ptr-pdfs/2024/8220000.pdf",
        row.get("pdf_url"));
  }
}
