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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

  @Test void resubmissionLetterNamingOnlyTheLastReceipt() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your new drug application (NDA) dated November 14, 2005, received"
        + " November 15, 2005, submitted under section 505(b)(2) for Dacogen. We acknowledge"
        + " receipt of your submissions dated November 18, 2005. The November 14, 2005 submission"
        + " constituted a complete response to our August 31, 2005 action letter. This new drug"
        + " application provides for the use of Dacogen. We have completed our review.");
    assertNotNull(r);
    assertEquals(1, r.dates.size());
    assertEquals(LocalDate.of(2005, 11, 15), r.last());
    assertTrue(r.originalReceiptMissing());
  }

  @Test void firstCycleLetterHasItsOriginalReceipt() {
    assertFalse(FdaApprovalLetterParser.parse(
        "Please refer to your NDA received May 30, 2024. We have completed our review.")
        .originalReceiptMissing());
  }

  @Test void completeResponseWithBothReceiptsKeepsTheOriginal() {
    assertFalse(FdaApprovalLetterParser.parse(
        "Please refer to your NDA received May 18, 2009, and your resubmission received March 3,"
        + " 2016. The resubmission constituted a complete response to our action letter. We have"
        + " completed our review.").originalReceiptMissing());
  }

  @Test void originalReceiptBeforeTheActionLetterIsKeptWithTheResubmission() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "NDA APPROVAL Dear Dr. Sengupta: Please refer to your new drug application (NDA) dated"
        + " March 28, 2021, received March 29, 2021, and your amendments, submitted under section"
        + " 505(b) of the FDCA for Vafseo. We acknowledge receipt of your amendment dated"
        + " September 27, 2023, which constituted a complete response to our March 29, 2022,"
        + " action letter. This NDA provides for the use of Vafseo. We have completed our review.");
    assertNotNull(r);
    assertFalse(r.originalReceiptMissing());
    assertEquals(LocalDate.of(2021, 3, 29), r.first());
    assertEquals(LocalDate.of(2023, 9, 27), r.last());
  }

  @Test void originalReceiptWithoutAResubmissionDateStaysSingle() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your biologics license application (BLA) dated and received March 31,"
        + " 2021. We acknowledge receipt of your resubmission, which constituted a complete"
        + " response to our April 12, 2023, action letter. We have completed our review.");
    assertNotNull(r);
    assertFalse(r.originalReceiptMissing());
    assertEquals(1, r.dates.size());
  }

  @Test void originalReceiptKeptWhenTheOldLetterIsNamedWithOfOrDated() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your new drug application (NDA) dated November 20, 2003, received"
        + " November 21, 2003, submitted under section 505(b) for Abilify. We acknowledge receipt"
        + " of your submission of October 18, 2004, which constituted a complete response to our"
        + " action letter of September 3, 2004. This new drug application provides for a solution."
        + " We have completed our review.");
    assertNotNull(r);
    assertFalse(r.originalReceiptMissing());
    assertEquals(LocalDate.of(2003, 11, 21), r.first());
    assertEquals(LocalDate.of(2004, 10, 18), r.last());
  }

  @Test void originalReceiptKeptWhenTheOldLetterIsAnApprovableLetter() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your New Drug Application dated April 15, and received April 16, 1998,"
        + " submitted pursuant to section 505(b) for Zoloft. We acknowledge receipt of your"
        + " submission dated June 4, 1999. This submission constituted a complete response to our"
        + " April 15, 1999 approvable letter. We have completed our review.");
    assertNotNull(r);
    assertFalse(r.originalReceiptMissing());
    assertEquals(LocalDate.of(1998, 4, 16), r.first());
    assertEquals(LocalDate.of(1999, 6, 4), r.last());
  }

  @Test void lastDateBeforeTheCompleteResponseSentenceIsTheResubmission() {
    FdaApprovalLetterParser.Receipts r = FdaApprovalLetterParser.parse(
        "Please refer to your new drug application (NDA) received October 22, 2023, and your"
        + " amendments, submitted under section 505(b). We acknowledge receipt of your amendments"
        + " dated December 2, 2024, and June 13, 2025, which constituted a complete response to"
        + " our March 27, 2025, action letter. We have completed our review.");
    assertNotNull(r);
    assertEquals(LocalDate.of(2023, 10, 22), r.first());
    assertEquals(LocalDate.of(2025, 6, 13), r.last());
  }

  @Test void receiptThatIsItselfTheCompleteResponseStillHasNoOriginal() {
    assertTrue(FdaApprovalLetterParser.parse(
        "Please refer to your new drug application (NDA) dated September 29, 2000, received"
        + " October 3, 2000. Your submission of September 29, 2000, constituted a complete"
        + " response to our action letter. We have completed our review.").originalReceiptMissing());
  }
}
