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
package org.apache.calcite.adapter.govdata.health;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Opening paragraphs below are taken from FDA ORIG approval letters on accessdata.fda.gov. */
@Tag("unit")
class FdaApprovalLetterParserTest {

  @Test void datedAndReceived() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Dear Dr. Smith:\nPlease refer to your New Drug Application (NDA) dated and received\n"
        + "August 7, 2020, submitted under section 505(b) of the Federal Food, Drug, and Cosmetic"
        + " Act for VEKLURY (remdesivir). We have completed our review of this application.");
    assertNotNull(r);
    assertEquals(1, r.dates.size());
    assertEquals(LocalDate.of(2020, 8, 7), r.first());
  }

  @Test void receivedOnlyPhrasing() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Dear Dr. X: Please refer to your new drug application (NDA) received May 30, 2024, and"
        + " your amendments, submitted under section 505(b)(2). This NDA provides for approval.");
    assertNotNull(r);
    assertEquals(LocalDate.of(2024, 5, 30), r.first());
  }

  @Test void resubmissionListsEveryReceiptOriginalFirst() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your new drug application (NDA) dated and received May 18, 2009, and"
        + " your resubmission dated and received March 3, 2016, submitted under section 505(b)."
        + " We have completed our review of this application, as amended. It is approved,"
        + " effective on the date of this letter. Your amendment received June 1, 2016.");
    assertNotNull(r);
    assertEquals(2, r.dates.size());
    assertEquals(LocalDate.of(2009, 5, 18), r.first());
    assertEquals(LocalDate.of(2016, 3, 3), r.last());
  }

  @Test void dateAfterTheOpeningParagraphIsNotAReceipt() {
    assertNull(FdaApprovalLetterParser.parse(
        "Please refer to your application. We have completed our review of this application."
        + " Your submission received June 1, 2016 is under review."));
  }

  @Test void letterWithNoReceiptSentence() {
    assertNull(FdaApprovalLetterParser.parse("NDA APPROVAL. Dear Sir: congratulations."));
  }

  @Test void abbreviatedMonth() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your NDA received Sept. 8, 2003, and amendments. We have completed.");
    assertNotNull(r);
    assertEquals(LocalDate.of(2003, 9, 8), r.first());
  }
}
