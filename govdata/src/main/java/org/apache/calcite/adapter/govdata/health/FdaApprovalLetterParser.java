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

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the receipt dates out of the text of an FDA NDA/BLA approval letter.
 *
 * <p>The first paragraph of an approval letter names the application and the dates FDA received
 * it, for example {@code "Please refer to your New Drug Application (NDA) dated and received
 * August 7, 2020, ..."}. A letter for an application approved after one or more resubmissions
 * lists each receipt in that same paragraph, the original submission first and the resubmission
 * that led to approval last. Only that opening paragraph is read: it ends at the first
 * "We have completed" / "approved" sentence, so a date quoted later in the letter (an
 * amendment, a postmarketing deadline) is never taken as a receipt.
 */
final class FdaApprovalLetterParser {

  /** Result of reading one letter. */
  static final class Receipts {
    /** Every receipt date named in the opening paragraph, in the order written. */
    final List<LocalDate> dates;
    /**
     * True when the opening paragraph says the submission was a complete response to an earlier
     * action letter, so the receipt it names starts the approved cycle, not the application.
     */
    final boolean completeResponse;

    Receipts(List<LocalDate> dates, boolean completeResponse) {
      this.dates = dates;
      this.completeResponse = completeResponse;
    }

    /** True when the letter names one receipt and says it answered an earlier action letter. */
    boolean originalReceiptMissing() {
      return completeResponse && dates.size() == 1;
    }

    LocalDate first() {
      return dates.get(0);
    }

    LocalDate last() {
      return dates.get(dates.size() - 1);
    }
  }

  private static final String MONTH =
      "(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|June?|July?|Aug(?:ust)?"
      + "|Sept?(?:ember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)";

  /** "received [on|by FDA on] Month D, YYYY"; the year may be separated by stray spaces. */
  private static final Pattern RECEIVED = Pattern.compile(
      "received(?:\\s+(?:on|by\\s+(?:the\\s+)?(?:FDA|Agency)(?:\\s+on)?))?\\s+"
      + MONTH + "\\.?\\s+(\\d{1,2})\\s*,?\\s*(\\d{4})",
      Pattern.CASE_INSENSITIVE);

  /** The opening paragraph says the submission answered an earlier letter. */
  private static final Pattern COMPLETE_RESPONSE = Pattern.compile(
      "complete\\s+response\\s+to\\s+(?:our|the)\\b", Pattern.CASE_INSENSITIVE);

  /**
   * The date of the earlier letter a complete response answered, in any of the wordings letters
   * use: "to our March 29, 2022, action letter", "to our action letter of March 29, 2022", "to
   * our March 29, 2022 approvable letter", "to the Agency's March 29, 2022, action letter".
   */
  private static final Pattern ACTION_LETTER = Pattern.compile(
      "complete\\s+response\\s+to\\s+(?:our|the)\\b[^.]{0,80}?\\b" + MONTH
      + "\\.?\\s+(\\d{1,2})\\s*,?\\s*(\\d{4})", Pattern.CASE_INSENSITIVE);

  /** Any "Month D, YYYY" date. */
  private static final Pattern FULL_DATE = Pattern.compile(
      MONTH + "\\.?\\s+(\\d{1,2})\\s*,?\\s*(\\d{4})", Pattern.CASE_INSENSITIVE);

  private static final Pattern COMPLETED =
      Pattern.compile("We have completed", Pattern.CASE_INSENSITIVE);

  private static final Pattern OPENING_END = Pattern.compile(
      "\\bapproved\\b|\\bapproval\\b|"
      + "This\\s+(?:new\\s+drug\\s+application|biologics?\\s+license\\s+application|"
      + "application)\\s+(?:is|are)",
      Pattern.CASE_INSENSITIVE);

  private static final Pattern REFER = Pattern.compile("Please\\s+refer\\s+to", Pattern.CASE_INSENSITIVE);

  private FdaApprovalLetterParser() {
  }

  /**
   * Returns the receipt dates named in the letter's opening paragraph, or null when the text has
   * no such date.
   */
  static Receipts parse(String text) {
    String flat = text.replaceAll("\\s+", " ");
    Matcher refer = REFER.matcher(flat);
    if (!refer.find()) {
      return null;
    }
    String body = flat.substring(refer.end());
    // "We have completed our review" closes the opening paragraph of every letter that has it.
    Matcher completed = COMPLETED.matcher(body);
    if (completed.find()) {
      body = body.substring(0, completed.start());
    }
    Matcher received = RECEIVED.matcher(body);
    if (!received.find()) {
      return null;
    }
    // Without that sentence, "approved"/"approval" can appear inside the application's title, so
    // the paragraph ends at the first such phrase after the first receipt date.
    int limit = body.length();
    Matcher end = OPENING_END.matcher(body);
    if (end.find(received.end())) {
      limit = end.start();
    }
    List<LocalDate> dates = new ArrayList<LocalDate>();
    received = RECEIVED.matcher(body.substring(0, limit));
    int receivedEnd = 0;
    while (received.find()) {
      dates.add(toDate(received.group(1), received.group(2), received.group(3)));
      receivedEnd = received.end();
    }
    if (dates.isEmpty()) {
      return null;
    }
    String opening = body.substring(0, limit);
    boolean completeResponse = COMPLETE_RESPONSE.matcher(opening).find();
    if (completeResponse && dates.size() == 1) {
      // A receipt that precedes the action letter being answered is the original submission, and
      // the resubmission follows it as a "dated" date.
      Matcher action = ACTION_LETTER.matcher(opening);
      if (action.find()
          && dates.get(0).isBefore(toDate(action.group(1), action.group(2), action.group(3)))) {
        completeResponse = false;
        // The resubmission is the last date named between the original receipt and the sentence
        // that says it constituted a complete response: "your amendment dated D, which
        // constituted", "The D submission constituted", "your submission of D, which constituted".
        Matcher answered = COMPLETE_RESPONSE.matcher(opening);
        answered.find();
        Matcher named = FULL_DATE.matcher(opening.substring(receivedEnd, answered.start()));
        String[] resubmitted = null;
        while (named.find()) {
          resubmitted = new String[] {named.group(1), named.group(2), named.group(3)};
        }
        if (resubmitted != null) {
          dates.add(toDate(resubmitted[0], resubmitted[1], resubmitted[2]));
        }
      }
    }
    return new Receipts(dates, completeResponse);
  }

  private static LocalDate toDate(String month, String day, String year) {
    String key = month.substring(0, 3).toLowerCase(Locale.ROOT);
    String[] months = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct",
        "nov", "dec"};
    int m = -1;
    for (int i = 0; i < months.length; i++) {
      if (months[i].equals(key)) {
        m = i + 1;
      }
    }
    try {
      return LocalDate.of(Integer.parseInt(year), m, Integer.parseInt(day));
    } catch (DateTimeException e) {
      throw new IllegalArgumentException(
          "Unreadable receipt date '" + month + " " + day + ", " + year + "' in an FDA letter", e);
    }
  }
}
