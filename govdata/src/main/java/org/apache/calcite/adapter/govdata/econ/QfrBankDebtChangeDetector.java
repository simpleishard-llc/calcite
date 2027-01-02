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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Change detector for {@code qfr_bank_debt}: a year has changed when the QFR financial report
 * index links a different set of workbooks for it.
 *
 * <p>A year newer than every linked year is reported as unpublished, which leaves it out of the
 * run, or fails the run when the table already holds it. Any other missing year is an error.
 */
public class QfrBankDebtChangeDetector implements PartitionChangeDetector {

  private static final String FILES = "files";

  private String index;

  /** The index page read a check makes. */
  interface Source {
    String index() throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    return check(request, source(request));
  }

  Result check(Request request, Source source) throws IOException {
    if (index == null) {
      index = source.index();
    }
    TreeMap<Integer, Map<Integer, String>> linked = QfrBankDebtTransformer.linkedWorkbooks(index);
    if (linked.isEmpty()) {
      throw new IOException("qfr_bank_debt: no workbook links on the QFR financial report index");
    }
    Map<Integer, String> files = linked.get(request.year());
    if (files == null) {
      if (request.year() > linked.lastKey()) {
        return Result.unpublished("the QFR index links no workbook for " + request.year()
            + "; the newest year is " + linked.lastKey());
      }
      throw new IOException("qfr_bank_debt: the QFR index links no workbook for "
          + request.year() + ", but links up to " + linked.lastKey());
    }
    String names = String.join(",", files.values());
    Map<String, String> tokens = Collections.singletonMap(FILES, names);
    if (!request.reloading() && names.equals(request.token(FILES))) {
      return Result.unchanged("the same workbooks are linked for " + request.year(), tokens);
    }
    return Result.changed("the workbooks linked for " + request.year() + " differ", tokens);
  }

  /** The index page as the table's {@code source:} block declares it. */
  private static Source source(Request request) {
    final HttpSourceConfig source = request.config().getSource();
    final String url = source.getUrl().replace("{year}", String.valueOf(request.year()));
    return () -> NetworkOutageWait.call("GET " + url, () -> {
      try (SharedHttpClient.Response response =
               RetryableHttp.openWithRetry(url, null, source.getRateLimit(), true);
           InputStream in = response.getInputStream()) {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }
    });
  }
}
