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
// storage-provider-guard:ignore-file - the only filesystem operations here are on local staging
// temp files holding one downloaded MODS record or PDF while it is parsed.
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;

/**
 * DataProvider for {@code appellate_opinions}: the documents the federal courts of appeals have
 * deposited in GovInfo's United States Courts Opinions collection (USCOURTS).
 *
 * <p>One fetch unit is a ({@code year}, {@code month}) of document issue dates. The month's
 * documents (granules) are listed by the GovInfo search service, which filters on each document's
 * own date; the packages listing filters on the package date, which moves forward as a docket
 * gains documents and so cannot partition them. Each document is one row, built from its
 * package's MODS record ({@link UsCourtsModsParser}) and its PDF ({@link PdfPageTexts}), both
 * served by the keyless content host.
 *
 * <p>Streaming: packages are read through a window of {@link #WINDOW} tasks on {@link #THREADS}
 * threads and their rows handed out in listing order, so only the rows of the window are held.
 * A listed document that cannot be read fails the month. The one exception is a document the
 * source lists and describes but has no PDF for: when the content host does not serve the file and
 * the API answers that the resource does not exist, the row carries the listing and MODS fields
 * with no PDF URL, page count or text.
 *
 * <p>The API key is read from the {@code X-Api-Key} header of the YAML source block.
 */
public class AppellateOpinionsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(AppellateOpinionsProvider.class);

  static final String TABLE = "appellate_opinions";

  private static final String API_KEY_HEADER = "X-Api-Key";
  private static final String CONTENT = "https://www.govinfo.gov/content/pkg";
  private static final String METADATA = "https://www.govinfo.gov/metadata/pkg";
  private static final String API_PACKAGES = "https://api.govinfo.gov/packages";
  private static final String NO_SUCH_RESOURCE = "The requested resource does not exist.";
  private static final int SEARCH_PAGE_SIZE = 1000;
  private static final int SEARCH_ATTEMPTS = 4;
  private static final long SEARCH_BACKOFF_MS = 5000L;
  private static final int THREADS = 4;
  private static final int WINDOW = THREADS * 2;
  private static final int PROGRESS_EVERY = 200;

  private static final ObjectMapper JSON = new ObjectMapper();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("AppellateOpinionsProvider does not serve table '"
          + config.getName() + "'");
    }
    YearMonth month = YearMonth.of(required(variables, "year"), required(variables, "month"));
    Map<String, String> headers = config.getSource() == null ? null
        : config.getSource().getHeaders();
    if (headers == null || !headers.containsKey(API_KEY_HEADER)) {
      throw new IOException(TABLE + ": source.headers must set " + API_KEY_HEADER);
    }
    String searchUrl = config.getSource().getUrl();
    Map<String, List<Listed>> packages = list(searchUrl, headers, month);
    return new OpinionIterator(month, headers, packages);
  }

  private static int required(Map<String, String> variables, String name) throws IOException {
    String value = variables.get(name);
    if (value == null || value.isEmpty()) {
      throw new IOException(TABLE + ": the '" + name + "' dimension is required");
    }
    return Integer.parseInt(value);
  }

  // ---------------------------------------------------------------------------------------
  // Listing
  // ---------------------------------------------------------------------------------------

  /** One document as the search service lists it. */
  static final class Listed {
    final String packageId;
    final String granuleId;
    final String decisionDate;
    final String courtName;
    final String dateIngested;

    Listed(JsonNode result) throws IOException {
      this.packageId = text(result, "packageId");
      this.granuleId = text(result, "granuleId");
      this.decisionDate = text(result, "dateIssued");
      JsonNode authors = result.path("governmentAuthor");
      this.courtName = authors.size() == 0 ? null : authors.get(0).asText();
      JsonNode ingested = result.get("dateIngested");
      this.dateIngested = ingested == null || ingested.isNull() ? null : ingested.asText();
    }

    private static String text(JsonNode result, String field) throws IOException {
      JsonNode value = result.get(field);
      if (value == null || value.isNull() || value.asText().isEmpty()) {
        throw new IOException("GovInfo search result has no " + field + ": " + result);
      }
      return value.asText();
    }
  }

  /** The search query for the appellate documents issued in one month. */
  static String query(YearMonth month) {
    return "collection:USCOURTS AND courttype:Appellate AND publishdate:range("
        + month.atDay(1) + "," + month.atEndOfMonth() + ")";
  }

  /** The month's documents, grouped by package in listing order. */
  private static Map<String, List<Listed>> list(String url, Map<String, String> headers,
      YearMonth month) throws IOException {
    Map<String, Listed> documents = new LinkedHashMap<String, Listed>();
    String offsetMark = "*";
    int count;
    while (true) {
      JsonNode page = search(url, headers, searchBody(month, offsetMark));
      JsonNode countNode = page.get("count");
      JsonNode results = page.get("results");
      if (countNode == null || results == null || !results.isArray()) {
        throw new IOException(TABLE + ": GovInfo search response has no count/results for "
            + month);
      }
      count = countNode.asInt();
      for (JsonNode result : results) {
        Listed document = new Listed(result);
        documents.put(document.granuleId, document);
      }
      JsonNode next = page.get("offsetMark");
      if (results.size() == 0 || documents.size() >= count) {
        break;
      }
      if (next == null || next.isNull() || next.asText().equals(offsetMark)) {
        break;
      }
      offsetMark = next.asText();
    }
    if (documents.size() < count) {
      throw new IOException(TABLE + ": GovInfo search reports " + count + " documents for "
          + month + " but paging returned " + documents.size());
    }
    Map<String, List<Listed>> packages = new LinkedHashMap<String, List<Listed>>();
    for (Listed document : documents.values()) {
      List<Listed> inPackage = packages.get(document.packageId);
      if (inPackage == null) {
        inPackage = new ArrayList<Listed>();
        packages.put(document.packageId, inPackage);
      }
      inPackage.add(document);
    }
    LOGGER.info("{}: {} lists {} documents in {} cases", TABLE, month, documents.size(),
        packages.size());
    return packages;
  }

  private static byte[] searchBody(YearMonth month, String offsetMark) throws IOException {
    ObjectNode body = JSON.createObjectNode();
    body.put("query", query(month));
    body.put("pageSize", SEARCH_PAGE_SIZE);
    body.put("offsetMark", offsetMark);
    ObjectNode sort = body.putArray("sorts").addObject();
    sort.put("field", "publishdate");
    sort.put("sortOrder", "ASC");
    return JSON.writeValueAsBytes(body);
  }

  /** POSTs one search request, retrying a rate limit, a server error or a broken connection. */
  private static JsonNode search(String url, Map<String, String> headers, byte[] body)
      throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= SEARCH_ATTEMPTS; attempt++) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(120000);
      conn.setRequestMethod("POST");
      conn.setDoOutput(true);
      conn.setRequestProperty("Content-Type", "application/json");
      conn.setRequestProperty("Accept", "application/json");
      conn.setRequestProperty("User-Agent", "Apache-Calcite-GovData/1.0");
      for (Map.Entry<String, String> h : headers.entrySet()) {
        conn.setRequestProperty(h.getKey(), h.getValue());
      }
      try {
        NetworkOutageWait.connect(conn);
        try (OutputStream out = conn.getOutputStream()) {
          out.write(body);
        }
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
          try (InputStream in = conn.getInputStream()) {
            return JSON.readTree(in);
          }
        }
        last = new IOException("HTTP " + status + " from " + url);
        if (status != 429 && status < 500) {
          throw last;
        }
      } catch (IOException e) {
        if (e == last) {
          throw e;
        }
        last = e;
      } finally {
        conn.disconnect();
      }
      if (attempt < SEARCH_ATTEMPTS) {
        long backoff = SEARCH_BACKOFF_MS * attempt;
        LOGGER.warn("{}: search attempt {}/{} failed ({}); retrying in {} ms", TABLE, attempt,
            SEARCH_ATTEMPTS, last.getMessage(), backoff);
        try {
          Thread.sleep(backoff);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IOException("Interrupted while retrying " + url, e);
        }
      }
    }
    throw new IOException(TABLE + ": search failed after " + SEARCH_ATTEMPTS + " attempts",
        last);
  }

  // ---------------------------------------------------------------------------------------
  // Rows
  // ---------------------------------------------------------------------------------------

  /**
   * Reads packages ahead on a small pool and hands out their rows in listing order. Closing it
   * stops the pool; a consumer that stops before the last row must close it.
   */
  private static final class OpinionIterator
      implements Iterator<Map<String, Object>>, Closeable {
    private final YearMonth month;
    private final Map<String, String> headers;
    private final Iterator<List<Listed>> packages;
    private final int packageCount;
    private final Deque<Future<List<Map<String, Object>>>> window =
        new ArrayDeque<Future<List<Map<String, Object>>>>();
    private final Deque<Map<String, Object>> rows = new ArrayDeque<Map<String, Object>>();
    private ExecutorService executor;
    private int done;

    OpinionIterator(YearMonth month, Map<String, String> headers,
        Map<String, List<Listed>> packages) {
      this.month = month;
      this.headers = headers;
      this.packages = packages.values().iterator();
      this.packageCount = packages.size();
    }

    @Override public boolean hasNext() {
      while (rows.isEmpty()) {
        fill();
        if (window.isEmpty()) {
          shutdown();
          return false;
        }
        try {
          rows.addAll(window.removeFirst().get());
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          shutdown();
          throw new GovDataException(TABLE + ": interrupted reading " + month, e);
        } catch (ExecutionException e) {
          shutdown();
          Throwable cause = e.getCause();
          throw new GovDataException(TABLE + ": failed reading " + month + ": "
              + cause.getMessage(), cause);
        }
        if (++done % PROGRESS_EVERY == 0) {
          LOGGER.info("{}: {} read {} of {} cases", TABLE, month, done, packageCount);
        }
      }
      return true;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return rows.removeFirst();
    }

    private void fill() {
      while (window.size() < WINDOW && packages.hasNext()) {
        if (executor == null) {
          executor = Executors.newFixedThreadPool(THREADS, new ThreadFactory() {
            @Override public Thread newThread(Runnable r) {
              Thread t = new Thread(r, "uscourts-fetch");
              t.setDaemon(true);
              return t;
            }
          });
        }
        final List<Listed> documents = packages.next();
        window.addLast(executor.submit(new Callable<List<Map<String, Object>>>() {
          @Override public List<Map<String, Object>> call() throws IOException {
            return readPackage(month, headers, documents);
          }
        }));
      }
    }

    @Override public void close() {
      window.clear();
      shutdown();
    }

    private void shutdown() {
      if (executor != null) {
        executor.shutdownNow();
        executor = null;
      }
    }
  }

  static List<Map<String, Object>> readPackage(YearMonth month, Map<String, String> headers,
      List<Listed> documents) throws IOException {
    String packageId = documents.get(0).packageId;
    UsCourtsModsParser.CaseRecord mods;
    File modsFile = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("uscourts-mods-",
        ".xml");
    try {
      // The content host needs no key, so the key is not sent to it.
      ZipDownloadUtils.downloadToFile(METADATA + "/" + packageId + "/mods.xml", null, modsFile);
      try (InputStream in = new FileInputStream(modsFile)) {
        mods = UsCourtsModsParser.parse(in);
      }
    } finally {
      Files.deleteIfExists(modsFile.toPath());
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(documents.size());
    for (Listed document : documents) {
      String pdfUrl = CONTENT + "/" + packageId + "/pdf/" + document.granuleId + ".pdf";
      final StringBuilder text = new StringBuilder();
      Integer pageCount = null;
      File pdf = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("uscourts-pdf-",
          ".pdf");
      try {
        try {
          ZipDownloadUtils.downloadToFile(pdfUrl, null, pdf);
          pageCount = Integer.valueOf(
              PdfPageTexts.forEachPage(pdf, new PdfPageTexts.PageSink() {
                @Override public void page(int pageNumber, String pageText) {
                  text.append(pageText);
                }
              }));
        } catch (IOException e) {
          if (!hasNoPdf(headers, document)) {
            throw e;
          }
          LOGGER.warn("{}: GovInfo lists {} but has no PDF for it", TABLE, document.granuleId);
          pdfUrl = null;
        }
      } finally {
        Files.deleteIfExists(pdf.toPath());
      }
      rows.add(row(month, document, mods, pdfUrl, pageCount, text.toString()));
    }
    return rows;
  }

  /** Asks the API whether it holds a PDF for a document the content host did not serve. */
  private static boolean hasNoPdf(Map<String, String> headers, Listed document)
      throws IOException {
    String url = API_PACKAGES + "/" + document.packageId + "/granules/" + document.granuleId
        + "/pdf";
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "Apache-Calcite-GovData/1.0");
    for (Map.Entry<String, String> h : headers.entrySet()) {
      conn.setRequestProperty(h.getKey(), h.getValue());
    }
    try {
      NetworkOutageWait.connect(conn);
      int status = conn.getResponseCode();
      if (status != HttpURLConnection.HTTP_BAD_REQUEST) {
        return false;
      }
      try (InputStream in = conn.getErrorStream()) {
        return in != null && saysNoSuchResource(JSON.readTree(in));
      }
    } finally {
      conn.disconnect();
    }
  }

  static boolean saysNoSuchResource(JsonNode response) {
    return NO_SUCH_RESOURCE.equals(response.path("message").asText());
  }

  static Map<String, Object> row(YearMonth month, Listed document,
      UsCourtsModsParser.CaseRecord mods, String pdfUrl, Integer pageCount, String text)
      throws IOException {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", Integer.valueOf(month.getYear()));
    row.put("month", Integer.valueOf(month.getMonthValue()));
    row.put("granule_id", document.granuleId);
    row.put("package_id", document.packageId);
    row.put("decision_date", document.decisionDate);
    row.put("court_name", document.courtName);
    row.putAll(mods.caseFields);
    row.put("docket_text", mods.docketText(document.granuleId));
    row.put("date_ingested", document.dateIngested);
    row.put("pdf_url", pdfUrl);
    row.put("page_count", pageCount);
    // A scanned, image-only PDF has no text layer: the column is null rather than blank.
    row.put("opinion_text", text.trim().isEmpty() ? null : text);
    return row;
  }
}
