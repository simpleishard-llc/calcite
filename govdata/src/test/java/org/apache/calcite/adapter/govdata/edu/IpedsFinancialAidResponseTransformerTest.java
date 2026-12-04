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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the file layouts read by {@link IpedsFinancialAidResponseTransformer}. */
@Tag("unit")
class IpedsFinancialAidResponseTransformerTest {

  private static final String AID_HEADER = "UNITID,SCUGFFN,SCUGFFP,ANYAIDN,ANYAIDP,AGRNT_N,"
      + "AGRNT_P,AGRNT_T,AGRNT_A,FGRNT_N,FGRNT_P,FGRNT_T,FGRNT_A,PGRNT_N,PGRNT_P,PGRNT_T,"
      + "PGRNT_A,SGRNT_N,SGRNT_P,SGRNT_T,SGRNT_A,IGRNT_N,IGRNT_P,IGRNT_T,IGRNT_A,LOAN_N,"
      + "LOAN_P,LOAN_T,LOAN_A,FLOAN_N,FLOAN_P,FLOAN_T,FLOAN_A";

  private static final String PRICE_HEADER = "UNITID,NPIST2,NPIST1,NPIST0,NPGRN2,NPGRN1,NPGRN0";

  private final Map<String, byte[]> files = new HashMap<String, byte[]>();
  private HttpServer server;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        byte[] body = files.get(exchange.getRequestURI().getPath());
        if (body == null) {
          exchange.sendResponseHeaders(404, -1);
        } else {
          exchange.sendResponseHeaders(200, body.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
          }
        }
        exchange.close();
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  /** One record: the given UNITID and 1, 2, 3, ... in the remaining columns. */
  private static String record(String header, int unitid) {
    StringBuilder b = new StringBuilder().append(unitid);
    for (int i = 1; i < header.split(",").length; i++) {
      b.append(',').append(i);
    }
    return b.toString();
  }

  private void publish(String zipName, String csvName, String... lines) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry(csvName));
      for (String line : lines) {
        zip.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
      }
      zip.closeEntry();
    }
    files.put("/" + zipName, bytes.toByteArray());
  }

  private List<Map<String, Object>> load(int year, String zipName) throws IOException {
    String url = "http://" + server.getAddress().getHostString() + ":"
        + server.getAddress().getPort() + "/" + zipName;
    RequestContext context = RequestContext.builder()
        .url(url)
        .dimensionValues(Collections.singletonMap("effective_year", String.valueOf(year)))
        .build();
    Iterator<Map<String, Object>> rows =
        new IpedsFinancialAidResponseTransformer().fetchAndTransform(context);
    List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
    while (rows.hasNext()) {
      result.add(rows.next());
    }
    return result;
  }

  @Test void netPricesComeFromTheSfaFileThrough2023() throws IOException {
    String header = AID_HEADER + PRICE_HEADER.substring("UNITID".length());
    publish("SFA2223.zip", "sfa2223.csv", header, record(header, 100));

    Map<String, Object> row = load(2023, "SFA2223.zip").get(0);

    assertEquals(header.split(",").length - 6, row.get("avg_net_price_title_iv_yr2"));
    assertEquals(2023, row.get("year"));
  }

  @Test void netPricesAreJoinedFromTheCostFileFrom2024() throws IOException {
    publish("SFA2324.zip", "sfa2324.csv", AID_HEADER, record(AID_HEADER, 100),
        record(AID_HEADER, 200));
    publish("COST2_2024.zip", "cost2_2024.csv", PRICE_HEADER, record(PRICE_HEADER, 100));

    List<Map<String, Object>> rows = load(2024, "SFA2324.zip");

    assertEquals(2, rows.size());
    assertEquals(1, rows.get(0).get("avg_net_price_title_iv_yr2"));
    assertEquals(6, rows.get(0).get("avg_net_price_grant_aid_yr0"));
    assertEquals(1, rows.get(0).get("ftft_cohort_n"));
    assertTrue(rows.get(1).containsKey("avg_net_price_title_iv_yr2"));
    assertNull(rows.get(1).get("avg_net_price_title_iv_yr2"));
  }

  @Test void aMissingCostFileFails() throws IOException {
    publish("SFA2324.zip", "sfa2324.csv", AID_HEADER, record(AID_HEADER, 100));

    assertThrows(IOException.class, () -> load(2024, "SFA2324.zip"));
  }

  @Test void aMissingColumnFails() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", AID_HEADER, record(AID_HEADER, 100));

    IOException e = assertThrows(IOException.class, () -> load(2023, "SFA2223.zip"));

    assertTrue(e.getMessage().contains("NPIST2"), e.getMessage());
  }
}
