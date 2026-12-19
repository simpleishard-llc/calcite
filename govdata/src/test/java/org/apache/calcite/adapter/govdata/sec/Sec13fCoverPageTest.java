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
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.metadata.ConversionMetadata;
import org.apache.calcite.adapter.file.etl.DocumentSource;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A 13F cover page may carry a namespace prefix on every element. Its report period and filing
 * manager name must be read either way, and a cover page without a period is an error.
 */
@Tag("unit")
class Sec13fCoverPageTest {

  private static final String ACCESSION = "0001911876-26-000004";

  private static String cover(String period) {
    return "<?xml version='1.0' encoding='UTF-8'?>"
        + "<ns1:edgarSubmission xmlns:ns1='http://www.sec.gov/edgar/thirteenffiler'>"
        + "<ns1:formData><ns1:coverPage>" + period
        + "<ns1:filingManager><ns1:name>BSN CAPITAL PARTNERS Ltd</ns1:name>"
        + "<ns1:address><ns1:city>LONDON</ns1:city></ns1:address></ns1:filingManager>"
        + "</ns1:coverPage></ns1:formData></ns1:edgarSubmission>";
  }

  private static List<String> convert(File dir, String xml) throws Exception {
    File data = new File(dir, "bulk");
    data.mkdirs();
    try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
         Statement st = c.createStatement()) {
      st.execute("COPY (SELECT '" + ACCESSION + "' ACCESSION_NUMBER, 'APPLE INC' NAMEOFISSUER, "
          + "'COM' TITLEOFCLASS, '037833100' CUSIP, '1' \"VALUE\", '1' SSHPRNAMT, "
          + "'SH' SSHPRNAMTTYPE, CAST(NULL AS VARCHAR) PUTCALL, 'SOLE' INVESTMENTDISCRETION, "
          + "CAST(NULL AS VARCHAR) OTHERMANAGER, '1' VOTING_AUTH_SOLE, '0' VOTING_AUTH_SHARED, "
          + "'0' VOTING_AUTH_NONE) TO '" + new File(data, "infotable_t.parquet").getAbsolutePath()
          + "' (FORMAT PARQUET)");
    }
    File source = new File(dir, "primary_doc.xml");
    Files.write(source.toPath(), xml.getBytes(StandardCharsets.UTF_8));
    File out = new File(dir, "out");
    out.mkdirs();
    ConversionMetadata metadata = new ConversionMetadata(out.getAbsolutePath());
    metadata.setHint("cik", "0001911876");
    metadata.setHint("form", "13F-HR");
    metadata.setHint("filingDate", "2026-01-28");
    metadata.setHint("accession", ACCESSION);
    try (Sec13fBulkData bulk = Sec13fBulkData.open(data)) {
      return new XbrlToParquetConverter(new LocalFileStorageProvider()).withBulk13f(bulk)
          .convert(source.getAbsolutePath(), out.getAbsolutePath(), metadata);
    }
  }

  /** Seeds the process-wide ticker map so writing filing_metadata makes no request. */
  private static void seedTickerMap() throws Exception {
    setStatic("cikToTickersCache", new HashMap<String, List<String>>());
    setStatic("cikToTickersCacheTime", System.currentTimeMillis());
  }

  private static void setStatic(String name, Object value) throws Exception {
    Field field = SecDataFetcher.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(null, value);
  }

  private static SecSubmissionsBulk registerSubmissions(File dir) throws Exception {
    seedTickerMap();
    File zip = new File(dir, "submissions.zip");
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
      z.putNextEntry(new ZipEntry("CIK0001911876.json"));
      z.write("{\"name\":\"BSN CAPITAL PARTNERS Ltd\",\"filings\":{}}"
          .getBytes(StandardCharsets.UTF_8));
      z.closeEntry();
    }
    SecSubmissionsBulk bulk = SecSubmissionsBulk.open(zip);
    DocumentSource.registerLocalContentResolver(SecSubmissionsBulk.URL_PREFIX, bulk);
    return bulk;
  }

  @Test void aPrefixedCoverPageSuppliesReportPeriodAndManagerName(@TempDir File dir)
      throws Exception {
    try (SecSubmissionsBulk submissions = registerSubmissions(dir)) {
      List<String> files = convert(dir,
          cover("<ns1:reportCalendarOrQuarter>12-31-2025</ns1:reportCalendarOrQuarter>"));
      String holdings = files.stream().filter(f -> f.endsWith("_13f.parquet")).findFirst().get();
      try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
           Statement st = c.createStatement();
           ResultSet rs = st.executeQuery("SELECT CAST(report_period AS VARCHAR), manager_name "
               + "FROM read_parquet('" + holdings + "')")) {
        assertTrue(rs.next());
        assertEquals("2025-12-31", rs.getString(1));
        assertEquals("BSN CAPITAL PARTNERS Ltd", rs.getString(2));
      }
    } finally {
      DocumentSource.clearLocalContentResolvers();
    }
  }

  @Test void aCoverPageWithNoReportPeriodFailsTheFiling(@TempDir File dir) throws Exception {
    try (SecSubmissionsBulk submissions = registerSubmissions(dir)) {
      assertThrows(IOException.class, () -> convert(dir, cover("")));
    } finally {
      DocumentSource.clearLocalContentResolvers();
    }
  }
}
