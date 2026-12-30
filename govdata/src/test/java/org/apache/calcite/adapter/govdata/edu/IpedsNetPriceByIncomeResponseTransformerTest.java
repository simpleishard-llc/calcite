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

/** Tests for the income-band net price columns read by {@link IpedsNetPriceByIncomeResponseTransformer}. */
@Tag("unit")
class IpedsNetPriceByIncomeResponseTransformerTest {

  private static final String HEADER = "UNITID,NPIS412,NPIS422,NPIS432,NPIS442,NPIS452,"
      + "NPT412,NPT422,NPT432,NPT442,NPT452";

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
        new IpedsNetPriceByIncomeResponseTransformer().fetchAndTransform(context);
    List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
    while (rows.hasNext()) {
      result.add(rows.next());
    }
    return result;
  }

  @Test void publicInstitutionsReadNpis4AndPrivateReadNpt4() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", HEADER,
        "100,5477,6191,9063,12787,18575,,,,,",
        "200,.,,.,,.,-79,-350,1000,2000,50452");
    List<Map<String, Object>> rows = load(2023, "SFA2223.zip");
    assertEquals(2, rows.size());
    Map<String, Object> pub = rows.get(0);
    assertEquals(2023, pub.get("year"));
    assertEquals(100, pub.get("unitid"));
    assertEquals("public", pub.get("price_basis"));
    assertEquals(5477, pub.get("net_price_income_0_30k"));
    assertEquals(18575, pub.get("net_price_income_110k_plus"));
    Map<String, Object> priv = rows.get(1);
    assertEquals("private", priv.get("price_basis"));
    assertEquals(-79, priv.get("net_price_income_0_30k"));
    assertEquals(50452, priv.get("net_price_income_110k_plus"));
  }

  @Test void institutionWithNoNetPriceHasNoRow() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", HEADER, "300,,,,,,,,,,", "100,1,2,3,4,5,,,,,");
    List<Map<String, Object>> rows = load(2023, "SFA2223.zip");
    assertEquals(1, rows.size());
    assertEquals(100, rows.get(0).get("unitid"));
  }

  @Test void partlyBlankBandsAreNull() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", HEADER, "100,1,,3,,5,,,,,");
    Map<String, Object> row = load(2023, "SFA2223.zip").get(0);
    assertNull(row.get("net_price_income_30k_48k"));
    assertEquals(3, row.get("net_price_income_48k_75k"));
  }

  @Test void bothFamiliesReportedFailsTheLoad() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", HEADER, "100,1,2,3,4,5,6,7,8,9,10");
    assertThrows(IOException.class, () -> load(2023, "SFA2223.zip"));
  }

  @Test void missingColumnFailsTheLoad() throws IOException {
    publish("SFA2223.zip", "sfa2223.csv", "UNITID,NPIS412", "100,1");
    assertThrows(IOException.class, () -> load(2023, "SFA2223.zip"));
  }

  @Test void fromTheCost2YearTheValuesComeFromTheCost2File() throws IOException {
    publish("COST2_2024.zip", "cost2_2024.csv", HEADER, "100,,,,,,10,20,30,40,50");
    List<Map<String, Object>> rows = load(2024, "SFA2324.zip");
    assertEquals(1, rows.size());
    assertEquals("private", rows.get(0).get("price_basis"));
    assertEquals(30, rows.get(0).get("net_price_income_48k_75k"));
  }
}
