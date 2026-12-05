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

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the dollar brackets, dates and transaction types of OGE 278 reports, from the clean text
 * of an electronically filed report and from the noisier text layer of a scanned one. A value that
 * cannot be read unambiguously yields null; the caller keeps the source text.
 */
final class OgeAmounts {

  /** The brackets of an asset value or a transaction amount, as {min, max}. */
  private static final long[][] VALUE_BRACKETS = {
      {1001, 15000}, {15001, 50000}, {50001, 100000}, {100001, 250000}, {250001, 500000},
      {500001, 1000000}, {1000001, 5000000}, {5000001, 25000000}, {25000001, 50000000}};
  private static final long[] VALUE_OVER = {1000000, 50000000};
  private static final long VALUE_NONE_BELOW = 1001;

  /** The brackets of an income amount. */
  private static final long[][] INCOME_BRACKETS = {
      {201, 1000}, {1001, 2500}, {2501, 5000}, {5001, 15000}, {15001, 50000}, {50001, 100000},
      {100001, 1000000}, {1000001, 5000000}};
  private static final long[] INCOME_OVER = {1000000, 5000000};
  private static final long INCOME_NONE_BELOW = 201;

  /** A dollar figure; a scan reads "$" as "S" and puts spaces or periods between digit groups. */
  private static final Pattern DOLLARS =
      Pattern.compile("[$S]\\s?(\\d{1,3}(?:[ ,.]{0,2}\\d{3})*|\\d+)(?!\\d)");

  private static final Pattern STRICT_DATE =
      Pattern.compile("(\\d{1,2})/(\\d{1,2})/((?:19|20)\\d{2})");

  private OgeAmounts() {
  }

  /** The bounds of a bracket; {@code max} is null for an open-ended "Over" bracket. */
  static final class Range {
    final long min;
    final Long max;

    Range(long min, Long max) {
      this.min = min;
      this.max = max;
    }
  }

  /** An asset value or transaction amount, or null when the text is not one of the brackets. */
  static Range value(String text, boolean allowExact) {
    return range(text, VALUE_BRACKETS, VALUE_OVER, VALUE_NONE_BELOW, allowExact);
  }

  /** An income amount, or null when the text is not one of the brackets. */
  static Range income(String text, boolean allowExact) {
    return range(text, INCOME_BRACKETS, INCOME_OVER, INCOME_NONE_BELOW, allowExact);
  }

  private static Range range(String text, long[][] brackets, long[] over, long noneBelow,
      boolean allowExact) {
    if (text == null) {
      return null;
    }
    String t = text.trim();
    List<Long> figures = new ArrayList<Long>();
    Matcher m = DOLLARS.matcher(t);
    while (m.find()) {
      figures.add(Long.valueOf(m.group(1).replaceAll("\\D", "")));
    }
    String lower = t.toLowerCase(java.util.Locale.ROOT);
    if (lower.startsWith("none")) {
      return figures.size() == 1 && figures.get(0) == noneBelow
          ? new Range(0, noneBelow - 1) : null;
    }
    if (lower.startsWith("over")) {
      if (figures.size() == 1) {
        for (long bound : over) {
          if (figures.get(0) == bound) {
            return new Range(bound, null);
          }
        }
      }
      return null;
    }
    if (figures.size() == 2) {
      for (long[] bracket : brackets) {
        if (figures.get(0) == bracket[0] && figures.get(1) == bracket[1]) {
          return new Range(bracket[0], bracket[1]);
        }
      }
      return null;
    }
    // One exact figure, printed as such ("$5,466"); only a clean text layer is trusted for it.
    if (allowExact && t.matches("\\$[\\d,]+(\\.\\d{2})?")) {
      long exact = Math.round(Double.parseDouble(t.replaceAll("[^0-9.]", "")));
      return new Range(exact, exact);
    }
    return null;
  }

  /**
   * A transaction date as YYYY-MM-DD, or null. A scan often reads a "/" as "1"
   * ("9/2312026", "5111/2026"); such a text is accepted only when exactly one reading of it is a
   * valid date no later than {@code latest}.
   */
  static String date(String text, boolean scanned, LocalDate latest) {
    if (text == null) {
      return null;
    }
    // A scan also reads the "/" as "l", "I" or "|".
    String t = scanned ? text.trim().replaceAll("[lI|]", "/") : text.trim();
    Matcher strict = STRICT_DATE.matcher(t);
    if (strict.matches()) {
      return iso(strict, latest);
    }
    if (!scanned || !t.matches("[\\d/]{8,10}")) {
      return null;
    }
    Set<String> readings = new LinkedHashSet<String>();
    int yearStart = t.length() - 4;
    // The two separators sit at positions i and j; each is "/" or a "1" that stands for one.
    for (int i = 1; i < yearStart - 1; i++) {
      int j = yearStart - 1;
      if (j <= i + 1 || !isSeparator(t.charAt(i)) || !isSeparator(t.charAt(j))) {
        continue;
      }
      String candidate = t.substring(0, i) + "/" + t.substring(i + 1, j) + "/"
          + t.substring(yearStart);
      Matcher m = STRICT_DATE.matcher(candidate);
      if (m.matches()) {
        String date = iso(m, latest);
        if (date != null) {
          readings.add(date);
        }
      }
    }
    return readings.size() == 1 ? readings.iterator().next() : null;
  }

  private static boolean isSeparator(char c) {
    return c == '/' || c == '1';
  }

  private static String iso(Matcher m, LocalDate latest) {
    try {
      LocalDate date = LocalDate.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(1)),
          Integer.parseInt(m.group(2)));
      return date.isAfter(latest) ? null : date.toString();
    } catch (DateTimeException e) {
      return null;
    }
  }

  /**
   * "purchase", "sale" or "exchange", or null. A scanned text layer misreads letters
   * ("lourchaso", "ourchaso", "solo"), so a word of about the right length within a few edits of
   * one of the three is accepted; the three are far enough apart not to be confused.
   */
  static String transactionType(String text, boolean scanned) {
    if (text == null) {
      return null;
    }
    String word = text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", "");
    String[] types = {"purchase", "sale", "exchange"};
    for (String type : types) {
      int allowed = !scanned ? 0 : "purchase".equals(type) ? 3 : 2;
      if (Math.abs(word.length() - type.length()) <= (scanned ? 2 : 0)
          && distance(word, type) <= allowed) {
        return type;
      }
    }
    return null;
  }

  private static int distance(String a, String b) {
    int[] previous = new int[b.length() + 1];
    int[] current = new int[b.length() + 1];
    for (int j = 0; j <= b.length(); j++) {
      previous[j] = j;
    }
    for (int i = 1; i <= a.length(); i++) {
      current[0] = i;
      for (int j = 1; j <= b.length(); j++) {
        int substitution = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
        current[j] = Math.min(substitution, Math.min(previous[j], current[j - 1]) + 1);
      }
      int[] swap = previous;
      previous = current;
      current = swap;
    }
    return previous[b.length()];
  }
}
