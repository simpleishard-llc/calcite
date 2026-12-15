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
// storage-provider-guard:ignore-file - the downloaded zip is a local temp artifact, deleted when
// the row iterator is exhausted or closed, that never reaches storage.
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Turns one fiscal-year file of FDA's "Compliance Check Inspections of Tobacco Product
 * Retailers" (the Tobacco Compliance Outcomes dashboard, timp-ccid.fda.gov) into
 * {@code health.fda_tobacco_retailer_inspections} rows: one row per CSV record.
 *
 * <p>The dashboard serves its fiscal-year zips through an API that wants the client header the
 * dashboard's own front end sends. That header is published, to every visitor, in the app's
 * {@code assets/config/api-config.json}; it is read from there on each fetch rather than copied
 * into the schema, so a rotated value is picked up without a code change.
 *
 * <p>The {@code year} dimension is the FDA fiscal year (FY2026 = October 2025 - September 2026).
 * The file's header row, the Yes/No flags and the two date forms are validated; a header that is
 * not the expected one, a flag other than Yes/No, or a date that is neither {@code MM/dd/yyyy}
 * nor one of the two FDA placeholders fails the fetch rather than loading a guess.
 */
public class FdaTobaccoInspectionsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FdaTobaccoInspectionsTransformer.class);

  private static final String BASE = "https://timp-ccid.fda.gov/";
  private static final String CONFIG_URL = BASE + "assets/config/api-config.json";
  private static final String FILE_URL = BASE + "download/fyfiles/OCE_FY%d.zip";

  /** FDA publishes the older fiscal years in the same layout from FY2011. */
  static final int FIRST_FISCAL_YEAR = 2011;

  static final List<String> HEADER = Arrays.asList(
      "Retailer Name", "Street Address", "City", "State", "Zip", "UP Involved", "Sale to UP",
      "Product Type", "Brand", "Flavor", "Inspection Date", "Decision Date", "Outcome", "Link",
      "Charges", "Unauthorized Product Charge", "Nicotine Source", "NTSO Start Date",
      "NTSO End Date");

  /** FDA's placeholder for a date that does not exist (no inspection date in the file). */
  private static final String NOT_AVAILABLE = "Not available";
  /** FDA's placeholder where the action is a complaint, which has no inspection date. */
  private static final String SEE_COMPLAINT = "See Complaint";
  /** FDA's placeholder for a field that does not apply to the row. */
  private static final String NOT_APPLICABLE = "N/A";

  private static final DateTimeFormatter FDA_DATE =
      DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30))
      .followRedirects(HttpClient.Redirect.NORMAL)
      .build();

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String yearText = context.getDimensionValues().get("year");
    if (yearText == null) {
      throw new IllegalStateException(
          "FDA tobacco inspections: year dimension is required to pick the fiscal-year file");
    }
    int fiscalYear = Integer.parseInt(yearText.trim());
    if (fiscalYear < FIRST_FISCAL_YEAR) {
      throw new IllegalStateException("FDA tobacco inspections: fiscal year " + fiscalYear
          + " is before the first file in the common layout (FY" + FIRST_FISCAL_YEAR + ")");
    }
    String clientKey = readClientKey();
    File zip = org.apache.calcite.adapter.file.StagingDirectory
        .newTempFile("fda-tobacco-oce-", ".zip");
    boolean handedOver = false;
    try {
      download(String.format(FILE_URL, fiscalYear), clientKey, zip);
      Rows rows = new Rows(zip, fiscalYear);
      handedOver = true;
      return rows;
    } finally {
      if (!handedOver) {
        Files.deleteIfExists(zip.toPath());
      }
    }
  }

  /** Reads the client key the dashboard's own front end sends, from its published config. */
  private static String readClientKey() throws IOException {
    String body = get(CONFIG_URL, null);
    // The config is served with an anti-JSON-hijacking "for(;;);" first line.
    int brace = body.indexOf('{');
    if (brace < 0) {
      throw new IOException("FDA tobacco inspections: no JSON object in " + CONFIG_URL);
    }
    JsonNode key = MAPPER.readTree(body.substring(brace)).path("clientKey");
    if (!key.isTextual() || key.asText().isEmpty()) {
      throw new IOException("FDA tobacco inspections: no clientKey in " + CONFIG_URL);
    }
    return key.asText();
  }

  private static String get(String url, String clientKey) throws IOException {
    HttpResponse<String> response = send(url, clientKey, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() != 200) {
      throw new IOException("FDA tobacco inspections HTTP " + response.statusCode() + ": " + url);
    }
    return response.body();
  }

  private static void download(String url, String clientKey, File target) throws IOException {
    HttpResponse<InputStream> response =
        send(url, clientKey, HttpResponse.BodyHandlers.ofInputStream());
    try (InputStream body = response.body()) {
      if (response.statusCode() != 200) {
        throw new IOException("FDA tobacco inspections HTTP " + response.statusCode() + ": "
            + url);
      }
      Files.copy(body, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static <T> HttpResponse<T> send(String url, String clientKey,
      HttpResponse.BodyHandler<T> handler) throws IOException {
    HttpRequest.Builder request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofMinutes(10))
        .header("Accept", "*/*")
        .GET();
    if (clientKey != null) {
      request.header("Authorization", "Basic " + clientKey);
    }
    try {
      return CLIENT.send(request.build(), handler);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted fetching " + url, e);
    }
  }

  /** Parses one FDA date: {@code MM/dd/yyyy}, or null for the two FDA placeholders. */
  static String date(String value, String column, long line) {
    if (value.isEmpty() || NOT_AVAILABLE.equals(value) || SEE_COMPLAINT.equals(value)) {
      return null;
    }
    try {
      return LocalDate.parse(value, FDA_DATE).toString();
    } catch (RuntimeException e) {
      throw new IllegalStateException("FDA tobacco inspections: " + column + " '" + value
          + "' on record " + line + " is not MM/dd/yyyy or an FDA placeholder", e);
    }
  }

  static boolean yesNo(String value, String column, long line) {
    if ("Yes".equals(value)) {
      return true;
    }
    if ("No".equals(value)) {
      return false;
    }
    throw new IllegalStateException("FDA tobacco inspections: " + column + " '" + value
        + "' on record " + line + " is not Yes or No");
  }

  /** Text, with empty and FDA's "N/A" (does not apply) loaded as NULL. */
  static String text(String value) {
    return value.isEmpty() || NOT_APPLICABLE.equals(value) ? null : value;
  }

  /** The rows of one downloaded fiscal-year zip, read one CSV record at a time. */
  private static final class Rows implements Iterator<Map<String, Object>>, Closeable {
    private final File zip;
    private final int fiscalYear;
    private final ZipInputStream zipStream;
    private final BufferedReader reader;
    private Map<String, Object> next;
    private long record;
    private boolean closed;

    Rows(File zip, int fiscalYear) throws IOException {
      this.zip = zip;
      this.fiscalYear = fiscalYear;
      ZipInputStream zs = new ZipInputStream(Files.newInputStream(zip.toPath()));
      BufferedReader br = null;
      try {
        ZipEntry entry;
        while ((entry = zs.getNextEntry()) != null
            && !entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
          zs.closeEntry();
        }
        if (entry == null) {
          throw new IOException("FDA tobacco inspections: no .csv entry in the FY" + fiscalYear
              + " zip");
        }
        br = new BufferedReader(new InputStreamReader(zs, StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)));
        String headerRecord = CsvRecordReader.readRecord(br);
        if (headerRecord == null) {
          throw new IOException("FDA tobacco inspections: empty FY" + fiscalYear + " file");
        }
        List<String> header = CsvRecordReader.splitFields(
            stripBomAndCr(headerRecord), ',');
        if (!HEADER.equals(header)) {
          throw new IOException("FDA tobacco inspections: FY" + fiscalYear
              + " header is not the expected layout: " + header);
        }
      } catch (IOException | RuntimeException e) {
        try {
          zs.close();
        } catch (IOException suppressed) {
          e.addSuppressed(suppressed);
        }
        throw e;
      }
      this.zipStream = zs;
      this.reader = br;
    }

    private static String stripBomAndCr(String s) {
      String t = s.startsWith("﻿") ? s.substring(1) : s;
      return t.endsWith("\r") ? t.substring(0, t.length() - 1) : t;
    }

    @Override public boolean hasNext() {
      if (next != null) {
        return true;
      }
      if (closed) {
        return false;
      }
      try {
        String line;
        do {
          line = CsvRecordReader.readRecord(reader);
          if (line == null) {
            if (record == 0) {
              throw new IOException("FDA tobacco inspections: no data rows in FY" + fiscalYear);
            }
            close();
            return false;
          }
          line = stripBomAndCr(line);
        } while (line.trim().isEmpty());
        record++;
        next = row(CsvRecordReader.splitFields(line, ','), record);
        return true;
      } catch (IOException e) {
        close();
        throw new UncheckedIOException(e);
      } catch (RuntimeException e) {
        close();
        throw e;
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> out = next;
      next = null;
      return out;
    }

    private Map<String, Object> row(List<String> f, long line) {
      if (f.size() != HEADER.size()) {
        throw new IllegalStateException("FDA tobacco inspections: record " + line + " of FY"
            + fiscalYear + " has " + f.size() + " fields, expected " + HEADER.size());
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("fiscal_year", fiscalYear);
      row.put("source_row", (int) line);
      row.put("retailer_name", text(f.get(0)));
      row.put("street_address", text(f.get(1)));
      row.put("city", text(f.get(2)));
      row.put("state", text(f.get(3)));
      row.put("zip", text(f.get(4)));
      row.put("underage_purchaser_involved", yesNo(f.get(5), "UP Involved", line));
      row.put("sale_to_underage_purchaser", yesNo(f.get(6), "Sale to UP", line));
      row.put("product_type", text(f.get(7)));
      row.put("brand", text(f.get(8)));
      row.put("flavor", text(f.get(9)));
      row.put("inspection_date", date(f.get(10), "Inspection Date", line));
      row.put("decision_date", date(f.get(11), "Decision Date", line));
      row.put("outcome", text(f.get(12)));
      row.put("link", text(f.get(13)));
      row.put("charges", text(f.get(14)));
      row.put("unauthorized_product_charge", text(f.get(15)));
      row.put("nicotine_source", text(f.get(16)));
      row.put("ntso_start_date", date(f.get(17), "NTSO Start Date", line));
      row.put("ntso_end_date", date(f.get(18), "NTSO End Date", line));
      row.put("type", "fda_tobacco_retailer_inspections");
      return row;
    }

    @Override public void close() {
      if (closed) {
        return;
      }
      closed = true;
      try {
        zipStream.close();
      } catch (IOException e) {
        LOGGER.warn("Closing FDA tobacco zip {} failed: {}", zip, e.toString());
      }
      try {
        Files.deleteIfExists(zip.toPath());
      } catch (IOException e) {
        LOGGER.warn("Removing FDA tobacco temp zip {} failed: {}", zip, e.toString());
      }
    }
  }
}
