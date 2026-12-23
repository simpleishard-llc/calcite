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
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses an OMB "Statements of Administration Policy" index page (the current page on
 * whitehouse.gov or the previous administration's archived copy) into one entry per PDF.
 *
 * <p>Each entry is a link to the PDF whose text is {@code H.R. 5 – Equality Act}, followed by the
 * date the statement was issued in parentheses, either after the link or inside it. A few entries
 * carry no date in the listing; {@link Entry#listedDate} is null for those and the date is read
 * from the statement itself.
 */
final class WhiteHouseSapListing {

  /** Month name, day and year, as the listing and the statement header print it. */
  static final Pattern DATE =
      Pattern.compile("([A-Z][a-z]+) (\\d{1,2}), (\\d{4})");

  private static final Pattern TRAILING_DATE =
      Pattern.compile("^(.*?)\\s*\\((" + DATE.pattern() + ")\\)\\s*$", Pattern.DOTALL);
  private static final Pattern LEADING_DATE_NODE =
      Pattern.compile("^\\s*\\((" + DATE.pattern() + ")\\)");
  /** The listing separates the measure from its title with a dash: an en dash, or a hyphen in some entries. */
  private static final Pattern DESIGNATION_SPLIT =
      Pattern.compile("^((?:H|S|Senate|House)[^\\u2013\\u2014]{0,59}?\\d)\\s*[\\u2013\\u2014-]\\s*(.+)$",
          Pattern.DOTALL);
  private static final DateTimeFormatter LONG_DATE =
      DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);

  /** One listed statement. */
  static final class Entry {
    final String pdfUrl;
    /** The measure the statement is about, e.g. {@code H.R. 5}; null when the title gives none. */
    final String designation;
    final String title;
    /** The date the listing gives, null when it gives none. */
    final LocalDate listedDate;

    Entry(String pdfUrl, String designation, String title, LocalDate listedDate) {
      this.pdfUrl = pdfUrl;
      this.designation = designation;
      this.title = title;
      this.listedDate = listedDate;
    }
  }

  private WhiteHouseSapListing() {
  }

  static List<Entry> parse(String html, String pageUrl) throws IOException {
    Document doc = Jsoup.parse(html, pageUrl);
    List<Entry> entries = new ArrayList<Entry>();
    // A statement whose title is split across several links (S.J. Res. 39 - "A " + "joint" + " resolution ...")
    // links the same PDF from each piece; the pieces are joined in page order.
    Map<String, StringBuilder> texts = new LinkedHashMap<String, StringBuilder>();
    Map<String, LocalDate> dates = new HashMap<String, LocalDate>();
    for (Element a : doc.select("a[href$=.pdf]")) {
      String url = a.absUrl("href");
      String text = a.wholeText().replaceAll("[\\s\\u00a0]+", " ");
      Matcher inside = TRAILING_DATE.matcher(text);
      if (inside.matches()) {
        text = inside.group(1);
        dates.put(url, parseDate(inside.group(2)));
      } else {
        Node next = a.nextSibling();
        if (next instanceof TextNode) {
          Matcher after = LEADING_DATE_NODE.matcher(((TextNode) next).getWholeText());
          if (after.find()) {
            dates.put(url, parseDate(after.group(1)));
          }
        }
      }
      StringBuilder acc = texts.get(url);
      if (acc == null) {
        texts.put(url, new StringBuilder(text));
      } else {
        acc.append(text);
      }
    }
    for (Map.Entry<String, StringBuilder> e : texts.entrySet()) {
      String text = e.getValue().toString().replaceAll("[\\s\\u00a0]+", " ").trim();
      String designation = null;
      String title = text;
      Matcher split = DESIGNATION_SPLIT.matcher(text);
      if (split.matches()) {
        designation = split.group(1).trim();
        title = split.group(2).trim();
      }
      entries.add(new Entry(e.getKey(), designation, title, dates.get(e.getKey())));
    }
    if (entries.isEmpty()) {
      throw new IOException(pageUrl + ": no statement PDFs found; the page layout has changed");
    }
    return entries;
  }

  static LocalDate parseDate(String text) throws IOException {
    try {
      return LocalDate.parse(text, LONG_DATE);
    } catch (DateTimeParseException e) {
      throw new IOException("Unreadable statement date '" + text + "'", e);
    }
  }
}
