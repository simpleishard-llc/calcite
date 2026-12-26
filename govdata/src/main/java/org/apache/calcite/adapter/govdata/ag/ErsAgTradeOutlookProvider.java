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
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code ag.ers_agricultural_trade_outlook}: Tables 1 and 3-6 of one quarterly
 * Outlook for U.S. Agricultural Trade report, selected by the {@code release_date} dimension.
 */
public class ErsAgTradeOutlookProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ErsAgTradeOutlookProvider.class);

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String releaseDate = variables.get("release_date");
    ErsAgTradeOutlookIndex.Report report = ErsAgTradeOutlookIndex.fetch().get(releaseDate);
    if (report == null) {
      throw new IOException("ERS AES: no report listed for release_date " + releaseDate);
    }
    final String url = ErsAgTradeOutlookIndex.pdfUrl(report);
    LOGGER.info("ERS AES: {} released {} is {}", report.reportNumber, releaseDate, url);
    String text;
    try (InputStream raw = rawCache.openStream(url,
        () -> CompleteBody.of(ErsFarmIncomeReleaseIndex.open(url)));
        PDDocument document = PDDocument.load(raw)) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      text = stripper.getText(document);
    }
    List<Map<String, Object>> rows =
        ErsAgTradeOutlookParser.parse(text, releaseDate, report.reportNumber);
    LOGGER.info("ERS AES: {} yielded {} rows", report.reportNumber, rows.size());
    return rows.iterator();
  }
}
