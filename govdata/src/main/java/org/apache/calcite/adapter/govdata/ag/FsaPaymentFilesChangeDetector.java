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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Change detector for {@code fsa_commodity_payments}: a disbursement year has changed when the
 * landing page lists different files under its heading.
 *
 * <p>A disbursement year newer than every heading on the page is reported as unpublished, which
 * leaves it out of the run, or fails the run when the table already holds it. Any other missing
 * heading is an error.
 */
public class FsaPaymentFilesChangeDetector implements PartitionChangeDetector {

  private static final String FILES = "files";

  /** The landing-page read a check makes. */
  interface Source {
    String landingPage() throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    final HttpSourceConfig source = request.config().getSource();
    return check(request, new Source() {
      @Override public String landingPage() throws IOException {
        return FsaCommodityPaymentsProvider.getText(source.getUrl(),
            FsaCommodityPaymentsProvider.headerOrDefault(request.config(), "User-Agent",
                FsaCommodityPaymentsProvider.DEFAULT_UA));
      }
    });
  }

  Result check(Request request, Source source) throws IOException {
    // The request's year is the run's year; the disbursement year trails it by the data lag.
    int disbursementYear = FsaCommodityPaymentsProvider.resolveYear(request.units().get(0));
    String html = source.landingPage();
    String section = FsaCommodityPaymentsProvider.sectionForYear(html, disbursementYear);
    if (section == null) {
      int newest = FsaCommodityPaymentsProvider.newestYear(html);
      if (disbursementYear > newest) {
        return Result.unpublished("FSA has no " + disbursementYear
            + " disbursement-year section; the newest is " + newest);
      }
      throw new IOException("FSA: no section for disbursement year " + disbursementYear
          + " on the payment-files page, which lists up to " + newest);
    }
    String files = String.join("\n",
        new TreeSet<String>(FsaCommodityPaymentsProvider.hrefs(section)));
    Map<String, String> tokens = Collections.singletonMap(FILES, files);
    if (!request.reloading() && files.equals(request.token(FILES))) {
      return Result.unchanged("the same files are listed for " + disbursementYear, tokens);
    }
    return Result.changed("the files listed for " + disbursementYear + " differ", tokens);
  }
}
