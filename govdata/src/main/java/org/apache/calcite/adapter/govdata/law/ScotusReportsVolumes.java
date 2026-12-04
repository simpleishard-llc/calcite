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

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the "United States Reports" page of supremecourt.gov ({@code /opinions/USReports.aspx}),
 * which links each volume's bound volume or preliminary-print parts. The file names follow no
 * single pattern ({@code 591US1PP_web.pdf}, {@code 592US2PP.pdf}, {@code 585BV.pdf}), so they are
 * taken from the page.
 */
final class ScotusReportsVolumes {

  static final String PATH = "/opinions/USReports.aspx";

  private static final Pattern BOUND =
      Pattern.compile("^boundvolumes/(\\d+)bv\\.pdf$", Pattern.CASE_INSENSITIVE);

  /** A preliminary-print part; the {@code _Ord} files hold only orders and do not match. */
  private static final Pattern PART = Pattern.compile(
      "^preliminaryprint/(\\d+)US\\d+PP(?:_web|_final)?\\.pdf$", Pattern.CASE_INSENSITIVE);

  private ScotusReportsVolumes() {
  }

  /**
   * The paths of the files that carry a volume's opinions: the bound volume first where there is
   * one, then the preliminary-print parts in the page's order. Empty when the page links neither.
   */
  static List<String> opinionFiles(String html, int volume) {
    List<String> bound = new ArrayList<String>();
    List<String> parts = new ArrayList<String>();
    for (Element link : Jsoup.parse(html).select("a[href]")) {
      String href = link.attr("href").trim();
      Matcher b = BOUND.matcher(href);
      Matcher p = PART.matcher(href);
      if (b.matches() && Integer.parseInt(b.group(1)) == volume) {
        bound.add("/opinions/" + href);
      } else if (p.matches() && Integer.parseInt(p.group(1)) == volume) {
        parts.add("/opinions/" + href);
      }
    }
    bound.addAll(parts);
    return bound;
  }
}
