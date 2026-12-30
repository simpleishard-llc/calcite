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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.LocalDate;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared reading of the FBI NICS firearm background check PDFs: download, text extraction, the
 * period line ("January 1, 2026 - November 30, 2026") and the state and territory names.
 *
 * <p>The PDFs drop one letter from every doubled pair in some names ("Hawai", "Ilinois",
 * "Massachusets"), so names are matched with consecutive repeated letters collapsed.
 */
final class NicsPdfSupport {
  /** "January 1, 2026 - November 30, 2026"; the PDFs sometimes omit the space after the comma. */
  static final Pattern PERIOD = Pattern.compile(
      "^([A-Z][a-z]+) (\\d{1,2}), ?(\\d{4}) - ([A-Z][a-z]+) (\\d{1,2}), ?(\\d{4})\\s*$");
  static final Pattern YEAR_LINE = Pattern.compile("^Year (\\d{4})\\b.*");

  private static final String[][] STATES = {
      {"Alabama", "AL"}, {"Alaska", "AK"}, {"Arizona", "AZ"}, {"Arkansas", "AR"},
      {"California", "CA"}, {"Colorado", "CO"}, {"Connecticut", "CT"}, {"Delaware", "DE"},
      {"District of Columbia", "DC"}, {"Florida", "FL"}, {"Georgia", "GA"}, {"Guam", "GU"},
      {"Hawaii", "HI"}, {"Idaho", "ID"}, {"Illinois", "IL"}, {"Indiana", "IN"}, {"Iowa", "IA"},
      {"Kansas", "KS"}, {"Kentucky", "KY"}, {"Louisiana", "LA"}, {"Maine", "ME"},
      {"Mariana Islands", "MP"}, {"Maryland", "MD"}, {"Massachusetts", "MA"},
      {"Michigan", "MI"}, {"Minnesota", "MN"}, {"Mississippi", "MS"}, {"Missouri", "MO"},
      {"Montana", "MT"}, {"Nebraska", "NE"}, {"Nevada", "NV"}, {"New Hampshire", "NH"},
      {"New Jersey", "NJ"}, {"New Mexico", "NM"}, {"New York", "NY"}, {"North Carolina", "NC"},
      {"North Dakota", "ND"}, {"Ohio", "OH"}, {"Oklahoma", "OK"}, {"Oregon", "OR"},
      {"Pennsylvania", "PA"}, {"Puerto Rico", "PR"}, {"Rhode Island", "RI"},
      {"South Carolina", "SC"}, {"South Dakota", "SD"}, {"Tennessee", "TN"}, {"Texas", "TX"},
      {"Utah", "UT"}, {"Vermont", "VT"}, {"Virgin Islands", "VI"}, {"Virginia", "VA"},
      {"Washington", "WA"}, {"West Virginia", "WV"}, {"Wisconsin", "WI"}, {"Wyoming", "WY"},
  };

  /** Collapsed-name key to {canonical name, abbreviation}. */
  private static final Map<String, String[]> BY_KEY = new LinkedHashMap<String, String[]>();

  static {
    for (String[] s : STATES) {
      BY_KEY.put(key(s[0]), s);
    }
  }

  private NicsPdfSupport() {
  }

  /** A period line's first and last day. */
  static final class Period {
    final LocalDate start;
    final LocalDate end;

    Period(LocalDate start, LocalDate end) {
      this.start = start;
      this.end = end;
    }

    int months() {
      return (end.getYear() - start.getYear()) * 12 + end.getMonthValue() - start.getMonthValue()
          + 1;
    }
  }

  static Period parsePeriod(Matcher m) {
    return new Period(date(m.group(1), m.group(2), m.group(3)),
        date(m.group(4), m.group(5), m.group(6)));
  }

  private static LocalDate date(String month, String day, String year) {
    return LocalDate.of(Integer.parseInt(year),
        Month.valueOf(month.toUpperCase(Locale.ROOT)), Integer.parseInt(day));
  }

  private static String key(String name) {
    return name.toLowerCase(Locale.ROOT).replaceAll("([a-z])\\1+", "$1").replace(" ", "");
  }

  static boolean isState(String printedName) {
    return BY_KEY.containsKey(key(printedName));
  }

  /** Returns {canonical name, abbreviation}, or fails when the PDF prints an unknown name. */
  static String[] state(String printedName) {
    String[] s = BY_KEY.get(key(printedName));
    if (s == null) {
      throw new IllegalStateException("Unknown state or territory in NICS PDF: '" + printedName
          + "'");
    }
    return s;
  }

  /** The page text, in the reading order verified against the live PDFs. */
  static String[] lines(String url) throws IOException {
    byte[] bytes = download(url);
    String text;
    try (PDDocument document = PDDocument.load(new ByteArrayInputStream(bytes))) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      text = stripper.getText(document);
    }
    return text.split("\\r?\\n");
  }

  static long number(String token) {
    return Long.parseLong(token.replace(",", ""));
  }

  private static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try (InputStream is = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    }
    return baos.toByteArray();
  }
}
