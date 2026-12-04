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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A quarter yields one row per report: the entry transmitted last. */
@Tag("unit")
class FdaAdverseEventsDuplicateReportTest {

  private HttpServer server;
  private String host;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.start();
    host = "http://127.0.0.1:" + server.getAddress().getPort();
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  @Test void keepsTheLaterTransmissionWithinAndAcrossFiles() throws Exception {
    publish(
        file(record("1", "20100710", "OLD"), record("2", "20101027", "NEW"),
            record("3", "20100710", "OLD"), record("3", "20101027", "NEW"),
            record("4", "20101027", "ONLY")),
        file(record("1", "20101027", "NEW"), record("2", "20100710", "OLD")));

    assertEquals(Arrays.asList("2=NEW", "3=NEW", "4=ONLY", "1=NEW"), rows());
  }

  @Test void equalTransmissionDatesKeepTheLaterEntry() throws Exception {
    publish(file(record("1", "20100710", "FIRST")), file(record("1", "20100710", "SECOND")));

    assertEquals(Arrays.asList("1=SECOND"), rows());
  }

  @Test void aDuplicateWithoutATransmissionDateFails() {
    publish(file(record("1", null, "A")), file(record("1", "20100710", "B")));

    assertThrows(IOException.class, this::rows);
  }

  @Test void aQuarterTheIndexDoesNotListFails() {
    publish();

    assertThrows(IOException.class, this::rows);
  }

  private List<String> rows() throws IOException {
    Iterator<Map<String, Object>> rows =
        new FdaAdverseEventsResponseTransformer(host + "/download.json").fetchAndTransform(
            RequestContext.builder().url(host + "/drug/event/2010q1/").build());
    List<String> result = new ArrayList<>();
    while (rows.hasNext()) {
      Map<String, Object> row = rows.next();
      result.add(row.get("safety_report_id") + "=" + row.get("primary_drug"));
    }
    return result;
  }

  private static String record(String id, String transmitted, String drug) {
    return "{\"safetyreportid\":\"" + id + "\","
        + (transmitted == null ? "" : "\"transmissiondate\":\"" + transmitted + "\",")
        + "\"patient\":{\"drug\":[{\"drugcharacterization\":\"1\",\"medicinalproduct\":\"" + drug + "\"}]}}";
  }

  private static String file(String... records) {
    return "{\"meta\":{\"results\":{\"limit\":" + records.length + "}},\"results\":["
        + String.join(",", records) + "]}";
  }

  private void publish(String... files) {
    List<String> entries = new ArrayList<>();
    for (int i = 0; i < files.length; i++) {
      String path = "/drug/event/2010q1/part-" + i + ".json.zip";
      server.createContext(path, serve(zip(files[i])));
      entries.add("{\"file\":\"" + host + path + "\"}");
    }
    server.createContext("/download.json",
        serve(("{\"results\":{\"drug\":{\"event\":{\"partitions\":["
            + String.join(",", entries) + "]}}}}").getBytes(StandardCharsets.UTF_8)));
  }

  private static HttpHandler serve(final byte[] body) {
    return exchange -> {
      exchange.sendResponseHeaders(200, body.length);
      exchange.getResponseBody().write(body);
      exchange.close();
    };
  }

  private static byte[] zip(String json) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes)) {
      out.putNextEntry(new ZipEntry("part.json"));
      out.write(json.getBytes(StandardCharsets.UTF_8));
      out.closeEntry();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    return bytes.toByteArray();
  }
}
