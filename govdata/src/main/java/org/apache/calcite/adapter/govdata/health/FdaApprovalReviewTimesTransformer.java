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
// storage-provider-guard:ignore-file - audited: reads an HTTP response stream into memory, no filesystem path involved.

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;
import java.util.Map;

/**
 * One row per approved original NDA/BLA, with the date FDA received the application, read from
 * the text of the application's approval letter.
 *
 * <p>openFDA's {@code drugsfda} record has no receipt date, but the ORIG approval letter linked
 * from {@code application_docs} states it in its opening paragraph. This transformer streams the
 * same bulk partition as {@link FdaDrugSubmissionsResponseTransformer}, downloads the ORIG
 * letter of each NDA/BLA whose ORIG submission is status AP, and reads the receipt dates with
 * {@link FdaApprovalLetterParser}. Letters of the late 1990s and earlier are often scans with no
 * text layer; those rows are kept with a {@code letter_status} that says so and a null
 * {@code received_date}.
 *
 * <p>Streaming: each partition file is requested once; each letter is requested once, throttled
 * by the source's {@code rateLimit}. A letter that cannot be downloaded for any reason other
 * than the file being gone (404/410) fails the read.
 */
public class FdaApprovalReviewTimesTransformer extends AbstractOpenFdaResponseTransformer
    implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FdaApprovalReviewTimesTransformer.class);

  static final String OK = "OK";
  static final String NO_LETTER = "NO_LETTER_LINKED";
  static final String LETTER_GONE = "LETTER_NOT_FOUND";
  static final String NO_TEXT = "NO_TEXT_LAYER";
  static final String NO_DATE = "NO_RECEIVED_DATE_IN_TEXT";
  static final String UNREADABLE = "UNREADABLE_PDF";
  /** Longest review accepted: NDA021164 took 24 years (received 1999, approved 2023). */
  static final long MAX_REVIEW_DAYS = 12000L;
  static final String INCONSISTENT = "RECEIPT_DATE_INCONSISTENT";
  static final String ORIGINAL_RECEIPT_MISSING = "ORIGINAL_RECEIPT_NOT_IN_LETTER";

  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_1_1).followRedirects(HttpClient.Redirect.NORMAL)
      .connectTimeout(Duration.ofSeconds(30)).build();

  private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("uuuuMMdd");

  private HttpSourceConfig.RateLimitConfig rateLimit;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    this.rateLimit = context.getRateLimit();
    return streamBulkRows(context);
  }

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "FdaApprovalReviewTimesTransformer is a streaming transformer");
  }

  @Override
  protected List<ObjectNode> flattenRecords(JsonNode record) {
    String applicationNumber = text(record, "application_number");
    if (applicationNumber == null
        || !(applicationNumber.startsWith("NDA") || applicationNumber.startsWith("BLA"))) {
      return new ArrayList<ObjectNode>();
    }
    List<ObjectNode> rows = new ArrayList<ObjectNode>();
    for (JsonNode sub : record.path("submissions")) {
      if (!"ORIG".equals(text(sub, "submission_type"))
          || !"AP".equals(text(sub, "submission_status"))) {
        continue;
      }
      ObjectNode row = MAPPER.createObjectNode();
      put(row, "application_number", applicationNumber);
      put(row, "submission_number", text(sub, "submission_number"));
      String approved = text(sub, "submission_status_date");
      put(row, "approval_date", isoOf(approved));
      put(row, "review_priority", text(sub, "review_priority"));
      put(row, "submission_class_code", text(sub, "submission_class_code"));
      String letterUrl = letterUrl(sub);
      put(row, "letter_url", letterUrl);
      readLetter(row, letterUrl, approved);
      row.put("type", "fda_approval_review_times");
      rows.add(row);
    }
    return rows;
  }

  private static String letterUrl(JsonNode sub) {
    for (JsonNode doc : sub.path("application_docs")) {
      if ("Letter".equals(text(doc, "type"))) {
        String url = text(doc, "url");
        return url == null ? null : url.replaceFirst("^http://", "https://").replace(" ", "%20");
      }
    }
    return null;
  }

  private void readLetter(ObjectNode row, String url, String approved) {
    row.putNull("received_date");
    row.putNull("last_received_date");
    row.putNull("receipt_count");
    row.putNull("review_days");
    row.putNull("final_cycle_review_days");
    if (url == null) {
      row.put("letter_status", NO_LETTER);
      return;
    }
    byte[] pdf;
    try {
      pdf = download(url);
    } catch (RetryableHttp.HttpStatusException e) {
      if (e.getStatus() == 404 || e.getStatus() == 410) {
        row.put("letter_status", LETTER_GONE);
        return;
      }
      throw new IllegalStateException("Cannot download approval letter " + url, e);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot download approval letter " + url, e);
    }
    String text;
    try (PDDocument doc = PDDocument.load(new ByteArrayInputStream(pdf))) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setStartPage(1);
      stripper.setEndPage(1);
      text = stripper.getText(doc);
    } catch (IOException e) {
      row.put("letter_status", UNREADABLE);
      return;
    }
    if (text.trim().length() < 50) {
      row.put("letter_status", NO_TEXT);
      return;
    }
    FdaApprovalLetterParser.Receipts receipts = FdaApprovalLetterParser.parse(text);
    if (receipts == null) {
      row.put("letter_status", NO_DATE);
      return;
    }
    LocalDate approvedOn = LocalDate.parse(approved, ISO);
    // A letter that names a receipt after the approval, or a last receipt before the first, is
    // not describing this ORIG approval (a correction letter, a later action filed under the
    // ORIG row, or a typo'd year such as 1007), so its dates say nothing about this application's review time.
    if (receipts.last().isAfter(approvedOn) || receipts.last().isBefore(receipts.first())
        || ChronoUnit.DAYS.between(receipts.first(), approvedOn) > MAX_REVIEW_DAYS) {
      row.put("letter_status", INCONSISTENT);
      return;
    }
    if (receipts.originalReceiptMissing()) {
      // The letter names only the resubmission that answered a complete response letter; when the
      // application was first received is not stated, so the whole-application review time is unknown.
      row.put("letter_status", ORIGINAL_RECEIPT_MISSING);
      row.put("last_received_date", receipts.last().toString());
      row.put("final_cycle_review_days", ChronoUnit.DAYS.between(receipts.last(), approvedOn));
      return;
    }
    row.put("letter_status", OK);
    row.put("received_date", receipts.first().toString());
    row.put("last_received_date", receipts.last().toString());
    row.put("receipt_count", receipts.dates.size());
    row.put("review_days", ChronoUnit.DAYS.between(receipts.first(), approvedOn));
    row.put("final_cycle_review_days", ChronoUnit.DAYS.between(receipts.last(), approvedOn));
  }

  /**
   * Downloads {@code url} over HTTP/1.1. accessdata.fda.gov answers some letters (for example
   * 2025/210858Orig1s000ltr.pdf) with an HTTP/2 RST_STREAM on every attempt, new connection or
   * not, while the same request over HTTP/1.1 succeeds, so this origin is never fetched over
   * HTTP/2. 429, 5xx and I/O failures are retried up to the source's {@code maxRetries}; 404 and
   * 410 are reported as {@link RetryableHttp.HttpStatusException} for the caller to record.
   */
  private byte[] download(String url) throws IOException {
    int maxRetries = rateLimit == null ? 0 : rateLimit.getMaxRetries();
    IOException last = null;
    for (int attempt = 0; attempt <= maxRetries; attempt++) {
      if (attempt > 0) {
        pause(2000L << (attempt - 1));
      }
      pause(rateLimit == null ? 0L : rateLimit.getMinIntervalMs());
      try {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofMinutes(2)).header("User-Agent", "GovData/1.0").build();
        HttpResponse<byte[]> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
        int status = response.statusCode();
        if (status == 200) {
          return response.body();
        }
        last = new RetryableHttp.HttpStatusException(status, "HTTP " + status + " from " + url);
        if (status != 429 && status < 500) {
          throw last;
        }
      } catch (RetryableHttp.HttpStatusException e) {
        throw e;
      } catch (IOException e) {
        last = e;
        LOGGER.warn("Download of {} failed (attempt {}/{}): {}", url, attempt + 1, maxRetries + 1,
            e.toString());
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted downloading " + url, e);
      }
    }
    throw last;
  }

  private static void pause(long ms) throws IOException {
    if (ms <= 0) {
      return;
    }
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted", e);
    }
  }

  private static String isoOf(String yyyymmdd) {
    if (yyyymmdd == null) {
      return null;
    }
    return LocalDate.parse(yyyymmdd, ISO).toString();
  }
}
