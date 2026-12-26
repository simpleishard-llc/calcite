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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code officials.white_house_staff}: every annual Report to Congress on White
 * House Office Personnel listed in {@link WhiteHouseStaffParser#REPORTS}, one row per person per
 * report.
 */
public class WhiteHouseStaffProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(WhiteHouseStaffProvider.class);
  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final long BACKOFF_MS = 5_000L;
  private static final int MAX_ATTEMPTS = 3;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (WhiteHouseStaffParser.Report report : WhiteHouseStaffParser.REPORTS) {
      byte[] pdf = download(rawCache, report.url, "White House staff report " + report.year);
      List<Map<String, Object>> parsed = WhiteHouseStaffParser.parse(pdf, report);
      LOGGER.info("white_house_staff: {} rows for {} from {}", Integer.valueOf(parsed.size()),
          Integer.valueOf(report.year), report.url);
      rows.addAll(parsed);
    }
    return rows.iterator();
  }

  private static byte[] download(RawCache rawCache, String url, String label)
      throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try (InputStream in = rawCache.openStream(url,
              () -> ResumableHttpStream.open(label, USER_AGENT, url, BACKOFF_MS));
           ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buf = new byte[1 << 16];
        int n;
        while ((n = in.read(buf)) != -1) {
          out.write(buf, 0, n);
        }
        return out.toByteArray();
      } catch (IOException e) {
        last = e;
        LOGGER.warn("white_house_staff: attempt {}/{} failed for {}: {}",
            Integer.valueOf(attempt), Integer.valueOf(MAX_ATTEMPTS), url, e.getMessage());
      }
    }
    throw last;
  }
}
