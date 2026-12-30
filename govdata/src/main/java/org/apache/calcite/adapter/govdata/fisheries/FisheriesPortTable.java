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
package org.apache.calcite.adapter.govdata.fisheries;

import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the major-port table of one edition of NOAA's <i>Fisheries of the United States</i>.
 *
 * <p>The table is two side-by-side lists, ports by landed weight (millions of pounds) on the left
 * and ports by ex-vessel value (millions of dollars) on the right, each with the year before the
 * edition's data year and the data year. Editions through data year 2019 list about 50 ports per
 * side, later ones 20. A cell may be {@code N/A}, a dash or empty, and a line may carry only one side, so
 * entries are assigned to a side, and a lone value to a year, by horizontal position.
 */
final class FisheriesPortTable {

  /** A word of the page with its horizontal extent. */
  static final class Word {
    final String text;
    final float x;
    final float endX;

    Word(String text, float x, float endX) {
      this.text = text;
      this.x = x;
      this.endX = endX;
    }
  }

  /** One port on one side of the table; a null value is {@code N/A}, a dash or an empty cell. */
  static final class Entry {
    final String publishedName;
    final String stateAbbr;
    /** Millions, for the year before the edition year. */
    final BigDecimal prior;
    /** Millions, for the edition year. */
    final BigDecimal current;

    Entry(String publishedName, String stateAbbr, BigDecimal prior, BigDecimal current) {
      this.publishedName = publishedName;
      this.stateAbbr = stateAbbr;
      this.prior = prior;
      this.current = current;
    }

    String portName() {
      return canonicalName(publishedName);
    }

    String key() {
      return portName() + ", " + stateAbbr;
    }
  }

  /** The two lists of one edition, keyed by canonical port and state. */
  static final class Table {
    final Map<String, Entry> pounds = new LinkedHashMap<String, Entry>();
    final Map<String, Entry> dollars = new LinkedHashMap<String, Entry>();
  }

  /** The smallest list any edition publishes is 20 ports; a few of its lines may be lost to it. */
  private static final int MIN_PORTS_PER_SIDE = 20;

  private static final String VALUE = "(?:\\$?\\d[\\d,]*(?:\\.\\d+)?|N/A|-|\u2013|\u2014)";

  private static final Pattern ENTRY = Pattern.compile(
      "([A-Z][A-Za-z.'()\\- ]*?(?:\\([A-Za-z]+\\))?) ?, ?([A-Z]{2}|Va)\\b\\.?"
          + "((?: " + VALUE + "){1,2})(?= |$)");

  /** Spellings NOAA changed or mistyped between editions, mapped to one name per port. */
  private static final Map<String, String> CANONICAL = new HashMap<String, String>();

  static {
    CANONICAL.put("Dutch Harbor-Unalaska", "Dutch Harbor");
    CANONICAL.put("Naknek-King Salmon", "Naknek");
    CANONICAL.put("Alaska Penninsula (Other)", "Alaska Peninsula (Other)");
    CANONICAL.put("Intercoastal City", "Intracoastal City");
    CANONICAL.put("Cresent City", "Crescent City");
    CANONICAL.put("Monterery", "Monterey");
  }

  private FisheriesPortTable() {
  }

  static String canonicalName(String published) {
    String mapped = CANONICAL.get(published);
    return mapped == null ? published : mapped;
  }

  /** Parses the port table out of the PDF of the edition whose data year is {@code edition}. */
  static Table read(File pdf, int edition) throws IOException {
    List<List<List<Word>>> matches = new ArrayList<List<List<Word>>>();
    try (PDDocument document = PDDocument.load(pdf, MemoryUsageSetting.setupTempFileOnly())) {
      for (int page = 1; page <= document.getNumberOfPages(); page++) {
        List<List<Word>> lines = pageLines(document, page);
        if (isPortPage(lines, edition)) {
          matches.add(lines);
        }
      }
    }
    if (matches.size() != 1) {
      throw new IOException("port landings: expected one major-port table page in the " + edition
          + " edition, found " + matches.size());
    }
    return parse(matches.get(0), edition);
  }

  private static List<List<Word>> pageLines(PDDocument document, int page) throws IOException {
    final List<List<Word>> lines = new ArrayList<List<Word>>();
    final List<Word> current = new ArrayList<Word>();
    PDFTextStripper stripper = new PDFTextStripper() {
      @Override protected void writeString(String text, List<TextPosition> positions) {
        StringBuilder word = new StringBuilder();
        float start = 0;
        float end = 0;
        for (TextPosition p : positions) {
          if (p.getUnicode().trim().isEmpty()) {
            addWord(current, word, start, end);
            continue;
          }
          if (word.length() == 0) {
            start = p.getXDirAdj();
          }
          word.append(p.getUnicode());
          end = p.getXDirAdj() + p.getWidthDirAdj();
        }
        addWord(current, word, start, end);
      }

      @Override protected void writeLineSeparator() {
        endLine(lines, current);
      }

      @Override protected void writePageEnd() {
        endLine(lines, current);
      }
    };
    stripper.setSortByPosition(true);
    stripper.setStartPage(page);
    stripper.setEndPage(page);
    stripper.getText(document);
    endLine(lines, current);
    return lines;
  }

  private static void addWord(List<Word> line, StringBuilder word, float start, float end) {
    if (word.length() > 0) {
      line.add(new Word(word.toString(), start, end));
      word.setLength(0);
    }
  }

  private static void endLine(List<List<Word>> lines, List<Word> current) {
    if (!current.isEmpty()) {
      lines.add(new ArrayList<Word>(current));
      current.clear();
    }
  }

  private static String join(List<Word> line) {
    StringBuilder b = new StringBuilder();
    for (Word w : line) {
      if (b.length() > 0) {
        b.append(' ');
      }
      b.append(w.text);
    }
    return b.toString();
  }

  private static Pattern header(int edition) {
    String years = "\\b" + (edition - 1) + " " + edition + "\\b";
    return Pattern.compile(years + ".*" + years);
  }

  private static boolean isPortPage(List<List<Word>> lines, int edition) {
    boolean header = false;
    boolean newBedford = false;
    boolean dutchHarbor = false;
    for (List<Word> line : lines) {
      String text = join(line);
      header |= header(edition).matcher(text).find();
      newBedford |= text.contains("New Bedford, MA");
      dutchHarbor |= text.contains("Dutch Harbor");
    }
    return header && newBedford && dutchHarbor;
  }

  /** A matched entry before it is known which side of the table it is on. */
  private static final class Raw {
    String name;
    String state;
    float x;
    final List<String> values = new ArrayList<String>();
    final List<Float> valueEnds = new ArrayList<Float>();
  }

  static Table parse(List<List<Word>> lines, int edition) throws IOException {
    List<Raw> raws = new ArrayList<Raw>();
    List<Raw> lefts = new ArrayList<Raw>();
    List<Raw> rights = new ArrayList<Raw>();
    boolean inTable = false;
    for (List<Word> line : lines) {
      String text = join(line);
      if (!inTable) {
        inTable = header(edition).matcher(text).find();
        continue;
      }
      if (text.startsWith("Note") || text.contains("record landings")) {
        break;
      }
      List<Raw> found = entries(line, text);
      if (found.size() > 2) {
        throw new IOException("port landings: more than two ports on a line of the " + edition
            + " table: " + text);
      }
      if (found.size() == 2) {
        lefts.add(found.get(0));
        rights.add(found.get(1));
      }
      raws.addAll(found);
    }
    if (lefts.isEmpty()) {
      throw new IOException("port landings: no two-column rows in the " + edition + " table");
    }
    float divide = (meanX(lefts) + meanX(rights)) / 2;
    Table table = new Table();
    for (Raw raw : raws) {
      boolean left = raw.x < divide;
      List<Raw> side = left ? lefts : rights;
      BigDecimal prior;
      BigDecimal current;
      if (raw.values.size() == 2) {
        prior = number(raw.values.get(0));
        current = number(raw.values.get(1));
      } else {
        // A lone value belongs to whichever year column it is right-aligned under.
        float end = raw.valueEnds.get(0) - raw.x;
        boolean isPrior = Math.abs(end - meanEnd(side, 0)) < Math.abs(end - meanEnd(side, 1));
        prior = isPrior ? number(raw.values.get(0)) : null;
        current = isPrior ? null : number(raw.values.get(0));
      }
      Entry entry = new Entry(raw.name, raw.state, prior, current);
      Map<String, Entry> into = left ? table.pounds : table.dollars;
      if (into.put(entry.key(), entry) != null) {
        throw new IOException("port landings: " + entry.key() + " listed twice in the "
            + (left ? "pounds" : "dollars") + " list of the " + edition + " table");
      }
    }
    if (table.pounds.size() < MIN_PORTS_PER_SIDE || table.dollars.size() < MIN_PORTS_PER_SIDE) {
      throw new IOException("port landings: the " + edition + " table parsed to "
          + table.pounds.size() + " ports by pounds and " + table.dollars.size()
          + " by dollars; expected at least " + MIN_PORTS_PER_SIDE + " each");
    }
    return table;
  }

  private static List<Raw> entries(List<Word> line, String text) {
    List<Raw> found = new ArrayList<Raw>();
    int[] starts = new int[line.size()];
    int at = 0;
    for (int i = 0; i < line.size(); i++) {
      starts[i] = at;
      at += line.get(i).text.length() + 1;
    }
    Matcher m = ENTRY.matcher(text);
    while (m.find()) {
      Raw raw = new Raw();
      int nameStart = m.start(1);
      String name = m.group(1).trim();
      // The 2020 edition sets a sidebar heading ("of VALUE") on one line of the table.
      while (name.startsWith("of ") || name.startsWith("VALUE ")) {
        int cut = name.indexOf(' ') + 1;
        name = name.substring(cut);
        nameStart += cut;
      }
      raw.name = name;
      raw.state = m.group(2).toUpperCase(Locale.ROOT);
      raw.x = line.get(wordAt(starts, nameStart)).x;
      int offset = m.start(3);
      for (String value : m.group(3).trim().split(" ")) {
        offset = text.indexOf(value, offset);
        raw.values.add(value);
        raw.valueEnds.add(line.get(wordAt(starts, offset)).endX);
        offset += value.length();
      }
      found.add(raw);
    }
    return found;
  }

  private static int wordAt(int[] starts, int offset) {
    int i = starts.length - 1;
    while (starts[i] > offset) {
      i--;
    }
    return i;
  }

  private static float meanX(List<Raw> side) {
    float sum = 0;
    for (Raw r : side) {
      sum += r.x;
    }
    return sum / side.size();
  }

  /** Mean offset, from the start of the port name, of the end of a full row's value column. */
  private static float meanEnd(List<Raw> side, int column) throws IOException {
    float sum = 0;
    int n = 0;
    for (Raw r : side) {
      if (r.values.size() == 2) {
        sum += r.valueEnds.get(column) - r.x;
        n++;
      }
    }
    if (n == 0) {
      throw new IOException("port landings: no full row to locate the year columns");
    }
    return sum / n;
  }

  private static BigDecimal number(String value) {
    if ("N/A".equals(value) || "-".equals(value) || "\u2013".equals(value)
        || "\u2014".equals(value)) {
      return null;
    }
    return new BigDecimal(value.replace("$", "").replace(",", ""));
  }
}
