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
package org.apache.calcite.adapter.govdata.banking;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.Charset;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Streaming transformer for NCUA's quarterly "5300 Call Report" bulk zip's
 * {@code Credit Union Branch Information.txt} member — one row per federally-insured
 * credit union branch/office, comma-delimited with RFC4180 quoting.
 *
 * <p>The zip holds ~25 files; this pulls only the one named member rather than the
 * first entry ({@link org.apache.calcite.adapter.govdata.ag.RmaSummaryOfBusinessTransformer}'s
 * pattern, adapted for a multi-file archive). The credit-union equivalent of
 * {@code banking.locations} (FDIC branch/office locations) — joins to
 * {@code banking.institutions}-shaped analysis by treating {@code cu_number} as the
 * institution key, so a bank-vs-credit-union comparison is a UNION ALL of the two
 * tables rather than a schema change to either.
 *
 * <p>The member is Windows-1252. Some quarters repeat records verbatim, so one row is emitted
 * per distinct record. A column a quarter's file does not carry is null for that quarter.
 */
public class NcuaBranchLocationsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(NcuaBranchLocationsTransformer.class);
  private static final String ENTRY_NAME = "Credit Union Branch Information.txt";
  private static final Charset ENCODING = Charset.forName("windows-1252");

  /**
   * A quoted field closed one character late, as in {@code "Main St,"","City"}: the June 2013
   * file has such a line. Matches the stray comma and the doubled quote.
   */
  private static final Pattern DISPLACED_QUOTE = Pattern.compile("([^\",]),\"\",\"");

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    final String url = context.getUrl();
    final String cycle = context.getDimensionValues().get("cycle");
    return parseMember(
        new InputStreamReader(openNamedZipEntry(url, ENTRY_NAME), ENCODING), cycle, url);
  }

  /** Streams the rows of the branch member, closing {@code member} once it is drained. */
  Iterator<Map<String, Object>> parseMember(Reader member, final String cycle,
      final String url) throws IOException {
    final BufferedReader reader = new QuoteRepairingReader(member, url);
    final String headerLine = CsvRecordReader.readRecord(reader);
    if (headerLine == null) {
      reader.close();
      throw new IOException("NCUA branch file is empty: " + url);
    }
    final String[] headers = CsvRecordReader.splitFields(headerLine, ',').toArray(new String[0]);

    return new Iterator<Map<String, Object>>() {
      private final ArrayDeque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
      private final Set<String> seen = new HashSet<String>();
      private boolean closed;

      private void fill() {
        try {
          String record;
          while (pending.isEmpty() && (record = CsvRecordReader.readRecord(reader)) != null) {
            if (!record.isEmpty() && seen.add(record)) {
              List<String> fields = splitRecord(record, headers.length, url);
              pending.add(mapRow(headers, fields.toArray(new String[0]), cycle));
            }
          }
        } catch (IOException e) {
          throw new RuntimeException("Failed streaming NCUA branch file: " + url, e);
        }
        if (pending.isEmpty() && !closed) {
          closed = true;
          try {
            reader.close();
          } catch (IOException ignored) {
            // best-effort
          }
        }
      }

      @Override public boolean hasNext() {
        fill();
        return !pending.isEmpty();
      }

      @Override public Map<String, Object> next() {
        fill();
        if (pending.isEmpty()) {
          throw new NoSuchElementException();
        }
        return pending.poll();
      }
    };
  }

  /**
   * Restores the quote balance of a line holding a displaced quote. This has to happen line by
   * line: an unbalanced line makes the record reader join every following line to it.
   */
  private static final class QuoteRepairingReader extends BufferedReader {
    private final String url;

    QuoteRepairingReader(Reader in, String url) {
      super(in);
      this.url = url;
    }

    @Override public String readLine() throws IOException {
      String line = super.readLine();
      if (line == null || !hasOddQuotes(line)) {
        return line;
      }
      String repaired = DISPLACED_QUOTE.matcher(line).replaceAll("$1\",\"\",\"");
      if (hasOddQuotes(repaired)) {
        return line;
      }
      LOGGER.warn("NCUA: repaired a displaced quote in a line of {}: {}", url, line);
      return repaired;
    }

    private static boolean hasOddQuotes(String line) {
      boolean odd = false;
      for (int i = line.indexOf('"'); i >= 0; i = line.indexOf('"', i + 1)) {
        odd = !odd;
      }
      return odd;
    }
  }

  /** Splits one record, rejecting any whose field count differs from the header's. */
  private static List<String> splitRecord(String record, int expected, String url)
      throws IOException {
    List<String> fields = CsvRecordReader.splitFields(record, ',');
    if (fields.size() != expected) {
      throw new IOException("NCUA branch record has " + fields.size() + " fields, header has "
          + expected + " (" + url + "): " + record);
    }
    return fields;
  }

  private Map<String, Object> mapRow(String[] headers, String[] values, String cycle) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("cycle", cycle);
    row.put("cu_number", longOrNull(col(headers, values, "CU_NUMBER")));
    row.put("site_id", longOrNull(col(headers, values, "SiteId")));
    row.put("cu_name", col(headers, values, "CU_NAME"));
    row.put("site_name", col(headers, values, "SiteName"));
    row.put("site_type_name", col(headers, values, "SiteTypeName"));
    row.put("is_main_office", yesNoOrNull(col(headers, values, "MainOffice")));
    row.put("address", col(headers, values, "PhysicalAddressLine1"));
    row.put("city", col(headers, values, "PhysicalAddressCity"));
    row.put("state_abbr", col(headers, values, "PhysicalAddressStateCode"));
    row.put("zip", col(headers, values, "PhysicalAddressPostalCode"));
    // NCUA renamed this header to "PhysicalAddressCountyName2" starting the 2025-03 cycle
    // (confirmed live: the 2024-12 file still has "PhysicalAddressCountyName", 2025-03 has
    // only the "2" variant with the same county-name values) - try both so historical cycles
    // keep resolving under the old name.
    row.put("county_name", colAny(headers, values, "PhysicalAddressCountyName2", "PhysicalAddressCountyName"));
    row.put("country", col(headers, values, "PhysicalAddressCountry"));
    row.put("phone", col(headers, values, "PhoneNumber"));
    row.put("has_atm", oneZeroOrNull(col(headers, values, "ATM")));
    row.put("has_drive_thru", oneZeroOrNull(col(headers, values, "DriveThru")));
    return row;
  }

  private static String col(String[] headers, String[] values, String name) {
    for (int i = 0; i < headers.length; i++) {
      if (headers[i].equalsIgnoreCase(name)) {
        if (i < values.length) {
          String v = values[i].trim();
          return v.isEmpty() ? null : v;
        }
        return null;
      }
    }
    return null;
  }

  /** Like {@link #col}, trying each header name in order - for a column NCUA has renamed
   * across cycles, so both the current and prior name resolve from whichever cycle uses it. */
  private static String colAny(String[] headers, String[] values, String... names) {
    for (String name : names) {
      String v = col(headers, values, name);
      if (v != null) {
        return v;
      }
    }
    return null;
  }

  private static Long longOrNull(String raw) {
    if (raw == null) {
      return null;
    }
    try {
      return Long.valueOf(raw);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static Boolean yesNoOrNull(String raw) {
    if (raw == null) {
      return null;
    }
    return "Yes".equalsIgnoreCase(raw) ? Boolean.TRUE
        : "No".equalsIgnoreCase(raw) ? Boolean.FALSE : null;
  }

  private static Boolean oneZeroOrNull(String raw) {
    if (raw == null) {
      return null;
    }
    return "1".equals(raw) ? Boolean.TRUE : "0".equals(raw) ? Boolean.FALSE : null;
  }

  /** Downloads the zip and returns a stream positioned at the named entry. */
  private static InputStream openNamedZipEntry(String url, String entryName) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code < 200 || code >= 300) {
      throw new IOException("NCUA call report download HTTP " + code + ": " + url);
    }
    ZipInputStream zis = new ZipInputStream(CompleteBody.of(conn));
    ZipEntry entry;
    while ((entry = zis.getNextEntry()) != null) {
      if (entryName.equals(entry.getName())) {
        LOGGER.debug("NCUA: streaming {} from {}", entryName, url);
        return zis;
      }
    }
    zis.close();
    throw new IOException("NCUA zip missing entry '" + entryName + "': " + url);
  }
}
