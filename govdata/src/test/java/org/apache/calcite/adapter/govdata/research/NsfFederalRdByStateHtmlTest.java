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
package org.apache.calcite.adapter.govdata.research;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parses the archived FY2016-18 HTML Table 91 layout served from a local server. */
class NsfFederalRdByStateHtmlTest {

  private static final String HTML = "<html><body><table>"
      + "<tr><td>Table 91. Federal obligations for research and development, by state and "
      + "other locations and selected agency: </td><td>FY 2016</td></tr>"
      + "<tr><th>State or location</th><th>Total</th><th>DHS</th><th>DOC</th><th>DOD</th>"
      + "<th>DOE</th><th>DOI</th><th>DOT</th><th>EPA</th><th>HHS</th><th>NASA</th>"
      + "<th>NSF</th><th>USDA</th></tr>"
      + "<tr><td>Alabama</td><td>5,173,700.1</td><td>7,205.1</td><td>6,848.5</td>"
      + "<td>4,434,581.2</td><td>37,742.0</td><td>2,042.0</td><td>7,317.0</td><td>*</td>"
      + "<td>354,638.3</td><td>250,301.4</td><td>42,821.2</td><td>NA</td></tr>"
      + "<tr><td>Other areasa</td><td>1.0</td><td>1.0</td><td>0.0</td><td>0.0</td><td>0.0</td>"
      + "<td>0.0</td><td>0.0</td><td>0.0</td><td>0.0</td><td>0.0</td><td>0.0</td><td>0.0</td></tr>"
      + "</table></body></html>";

  @Test @Tag("unit") void parsesHtmlTable91() throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/t91.html", ex -> {
      byte[] b = HTML.getBytes(StandardCharsets.UTF_8);
      ex.sendResponseHeaders(200, b.length);
      ex.getResponseBody().write(b);
      ex.close();
    });
    server.start();
    try {
      String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/t91.html";
      String json = new NsfFederalRdByStateTransformer()
          .transform("", RequestContext.builder().url(url).build());
      JsonNode rows = new ObjectMapper().readTree(json);
      assertEquals(21, rows.size());
      JsonNode dod = null;
      boolean sawOther = false;
      for (JsonNode r : rows) {
        assertEquals(2016, r.get("year").asInt());
        if ("Alabama".equals(r.get("state_location").asText())
            && "Department of Defense".equals(r.get("funding_agency").asText())) {
          dod = r;
        }
        sawOther |= "Other areas".equals(r.get("state_location").asText());
      }
      assertTrue(sawOther);
      assertEquals("01", dod.get("state_fips").asText());
      assertEquals(4434581.2, dod.get("obligations_usd_thousand").asDouble(), 0.001);
    } finally {
      server.stop(0);
    }
  }
}
