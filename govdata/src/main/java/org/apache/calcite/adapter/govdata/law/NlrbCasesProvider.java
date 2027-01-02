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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code nlrb_cases}: every unfair labor practice charge and representation
 * petition the National Labor Relations Board lists on its "Recent Charges and Petitions Filings"
 * page ({@code nlrb.gov/reports/graphs-data/recent-filings}), one filing year per fetch.
 *
 * <p>The page's own "Download CSV" button is driven the same way the site's JavaScript drives
 * it: the filtered page (date range, all case types, open and closed) carries a {@code data-cacheid}
 * for that filter; {@code /nlrb-downloads/start-download/recent_filings/{cacheId}/{token}} starts a
 * server-side export job; {@code /nlrb-downloads/progress/{id}} advances it 100 rows per call
 * until {@code finished} is 1; the finished file is then fetched from the returned
 * {@code filename}. The export's paging is unstable (one download repeats
 * some cases and omits others), so downloads are merged by case number until the distinct cases
 * reach the job's {@code total}; a year that does not reach it within {@link #MAX_PASSES}
 * downloads, or an HTTP refusal after the retries, fails; nothing is substituted.
 *
 * <p>A job whose {@code total} is 0 yields no rows and its file is not read, because the export
 * file of such a job holds cases from other years. The source also answers 0 for a year that has
 * cases when it no longer holds the page's cache id, so a 0 is asked for again: {@link #MAX_ZERO_ANSWERS} in a row end the
 * year as empty when no download had cases, and fail it when one did. A row whose filing date is
 * not in the year asked for, including the source's {@code 0001-01-01} placeholder for no date,
 * fails the fetch.
 */
public class NlrbCasesProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(NlrbCasesProvider.class);

  static final String TABLE = "nlrb_cases";

  private static final String SITE = "https://www.nlrb.gov";
  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final int CONNECT_TIMEOUT_MS = 30000;
  private static final int READ_TIMEOUT_MS = 120000;
  private static final int MAX_BYTES = 512 * 1024 * 1024;
  private static final long[] BACKOFF_MS = {5000L, 15000L, 45000L, 90000L};
  private static final int MAX_PASSES = 10;
  static final int MAX_ZERO_ANSWERS = 4;
  private static final long PACE_MS = 150L;
  private static final long MAX_JOB_MS = 2L * 60 * 60 * 1000;
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern CACHE_ID =
      Pattern.compile("data-cacheid=\"(recent_filings_data___[0-9a-f]+)\"");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("NlrbCasesProvider does not serve table '" + config.getName()
          + "'");
    }
    String yearValue = variables.get("year");
    if (yearValue == null || yearValue.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' (filing year) dimension is required");
    }
    int year = Integer.parseInt(yearValue);

    String pageUrl = SITE + "/reports/graphs-data/recent-filings?date_start=" + year
        + "-01-01&date_end=" + year
        + "-12-31&case_type__all=1&case_status_open=1&case_status_closed=1";
    // The page is read before every export: the server keeps the filtered result the page's cache
    // id names only for a while, and an export for an id it no longer holds reports 0 cases.
    return collect(year, () -> download(cacheId(get(pageUrl), pageUrl), year), BACKOFF_MS)
        .iterator();
  }

  /**
   * Merges the downloads of one filing year by case number.
   *
   * <p>The export pages through the cases 100 at a time without a stable order, so one download
   * repeats some cases and omits others while its row count still equals the job's total.
   * Downloads are repeated and merged until the distinct cases equal the total.
   *
   * @param zeroBackoffMs wait before asking again after the first, second, ... answer of 0
   */
  static List<Map<String, Object>> collect(int year, Exporter exporter, long[] zeroBackoffMs)
      throws IOException {
    Map<String, Map<String, Object>> merged = new LinkedHashMap<String, Map<String, Object>>();
    long total = 0;
    int pass = 0;
    int zeros = 0;
    while (pass < MAX_PASSES) {
      DownloadResult dl = exporter.export();
      if (dl.total == 0) {
        zeros++;
        if (zeros < MAX_ZERO_ANSWERS) {
          LOGGER.warn("{}: filing year {} job reported 0 cases ({} of {}); asking again", TABLE,
              year, zeros, MAX_ZERO_ANSWERS);
          sleep(zeroBackoffMs[zeros - 1]);
          continue;
        }
        if (total == 0) {
          LOGGER.info("{}: filing year {} has no cases", TABLE, year);
          return new ArrayList<Map<String, Object>>();
        }
      }
      if (dl.total < total) {
        throw new GovDataException(TABLE + ": " + year + " job total fell between passes ("
            + total + " then " + dl.total + ")");
      }
      zeros = 0;
      pass++;
      total = dl.total;
      for (Map<String, Object> row : dl.rows) {
        requireFiledIn(year, row);
        merged.put((String) row.get("case_number"), row);
      }
      LOGGER.info("{}: filing year {} pass {} read {} rows; {} distinct cases of {}", TABLE, year,
          pass, dl.rows.size(), merged.size(), total);
      // New filings can arrive while the current year is exported, so the merged cases may
      // exceed the total the job reported; they may never fall short of it.
      if (merged.size() >= total) {
        return new ArrayList<Map<String, Object>>(merged.values());
      }
    }
    throw new GovDataException(TABLE + ": " + year + " reached only " + merged.size()
        + " distinct cases of " + total + " after " + MAX_PASSES + " downloads");
  }

  private static void requireFiledIn(int year, Map<String, Object> row) {
    String filed = (String) row.get("date_filed");
    if (!filed.startsWith(year + "-")) {
      throw new GovDataException(TABLE + ": export for filing year " + year + " holds case "
          + row.get("case_number") + " filed " + filed);
    }
  }

  /** One export job run to completion. */
  interface Exporter {
    DownloadResult export() throws IOException;
  }

  static final class DownloadResult {
    final long total;
    final List<Map<String, Object>> rows;

    DownloadResult(long total, List<Map<String, Object>> rows) {
      this.total = total;
      this.rows = rows;
    }
  }

  private static DownloadResult download(String cacheId, int year) throws IOException {
    String token = UUID.randomUUID().toString();
    JsonNode job = json(get(SITE + "/nlrb-downloads/start-download/recent_filings/" + cacheId
        + "/" + token)).path("data");
    long id = job.path("id").asLong(-1);
    long total = job.path("total").asLong(-1);
    if (id < 0 || total < 0 || job.path("filename").asText("").isEmpty()) {
      throw new GovDataException(TABLE + ": start-download for " + year
          + " returned no job: " + job);
    }
    LOGGER.info("{}: filing year {} export job {} has {} cases", TABLE, year, id, total);
    if (total == 0) {
      return new DownloadResult(total, new ArrayList<Map<String, Object>>());
    }

    String filename = job.path("filename").asText();
    boolean finished = job.path("finished").asInt(0) == 1;
    long deadline = System.currentTimeMillis() + MAX_JOB_MS;
    long processed = 0;
    while (!finished) {
      if (System.currentTimeMillis() > deadline) {
        throw new IOException(TABLE + ": export job " + id + " for " + year
            + " did not finish within " + MAX_JOB_MS + " ms (processed " + processed + " of "
            + total + ")");
      }
      JsonNode data = json(get(SITE + "/nlrb-downloads/progress/" + id)).path("data");
      processed = data.path("processed").asLong(processed);
      finished = data.path("finished").asInt(0) == 1;
      filename = data.path("filename").asText(filename);
    }
    List<Map<String, Object>> rows = NlrbCasesCsv.toRows(
        NlrbCasesCsv.readRecords(new StringReader(get(SITE + filename))));
    if (rows.size() < total) {
      throw new GovDataException(TABLE + ": " + year + " export has " + rows.size()
          + " rows but the job reported " + total);
    }
    return new DownloadResult(total, rows);
  }

  static String cacheId(String html, String url) {
    Matcher m = CACHE_ID.matcher(html);
    if (!m.find()) {
      throw new GovDataException(TABLE + ": no download cache id on " + url
          + " (page layout changed?)");
    }
    return m.group(1);
  }

  private static JsonNode json(String body) throws IOException {
    return MAPPER.readTree(body);
  }

  private static synchronized String get(String url) throws IOException {
    String problem = "no attempt made";
    for (int attempt = 1; attempt <= BACKOFF_MS.length + 1; attempt++) {
      pace();
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      try {
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        NetworkOutageWait.connect(conn);
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          try (InputStream in = conn.getInputStream()) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) {
              out.write(buf, 0, n);
              if (out.size() > MAX_BYTES) {
                throw new IOException(url + " exceeds " + MAX_BYTES + " bytes");
              }
            }
          }
          return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
        if (status == HttpURLConnection.HTTP_FORBIDDEN || status == 429 || status >= 500) {
          problem = "HTTP " + status;
        } else {
          throw new IOException("HTTP " + status + " from " + url);
        }
      } catch (FileNotFoundException e) {
        throw e;
      } catch (IOException e) {
        if (e.getMessage() != null && e.getMessage().startsWith("HTTP ")) {
          throw e;
        }
        problem = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      } finally {
        conn.disconnect();
      }
      if (attempt <= BACKOFF_MS.length) {
        LOGGER.warn("{}: {} (attempt {} of {}); retrying in {} ms", url, problem, attempt,
            BACKOFF_MS.length + 1, BACKOFF_MS[attempt - 1]);
        sleep(BACKOFF_MS[attempt - 1]);
      }
    }
    throw new IOException(url + " failed after " + (BACKOFF_MS.length + 1)
        + " attempts (last: " + problem + ")");
  }

  private static void pace() throws IOException {
    sleep(PACE_MS);
  }

  private static void sleep(long ms) throws IOException {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted while waiting to call nlrb.gov", e);
    }
  }
}
