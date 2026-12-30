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
import org.apache.calcite.adapter.govdata.BrowserHelperProcess;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;

/**
 * One headed-browser session for fetching cpsc.gov files (the site is behind Akamai, which
 * answers HTTP 403 "Access Denied" to every non-browser client). The helper script
 * {@code govdata/scripts/browser-fetch/fetch-page.js} loads an entry page once and streams each
 * later URL from inside it into a file. Settings come from the table's source parameters; a
 * missing or unusable one throws {@link IllegalStateException} naming the cause. There is no
 * fallback to a plain HTTP client.
 */
final class CpscBrowserSession {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String LABEL = "cpsc";
  private static final String INSTALL_HINT =
      "run govdata/scripts/browser-fetch/install.sh and set SSA_BROWSER_SCRIPT";

  private static CpscBrowserSession current;

  private final String key;
  private final BrowserHelperProcess helper;

  private CpscBrowserSession(String key, BrowserHelperProcess helper) {
    this.key = key;
    this.helper = helper;
  }

  /** The shared session for the source parameters in {@code context}, started if needed. */
  static synchronized CpscBrowserSession get(RequestContext context) {
    Map<String, String> p = context.getParameters();
    String node = require(p, "browserNodeCommand");
    String script = p.get("browserScript");
    String entry = require(p, "browserEntryPageUrl");
    String delay = require(p, "browserRequestDelayMs");
    String chrome = p.get("browserChromeExecutable");
    String key = node + '|' + script + '|' + entry + '|' + delay + '|' + chrome;
    if (current != null && current.key.equals(key) && current.helper.isAlive()) {
      return current;
    }
    if (current != null) {
      current.helper.close();
      current = null;
    }
    BrowserHelperProcess h = BrowserHelperProcess.start(LABEL, node, script, INSTALL_HINT,
        Arrays.asList(entry, delay, chrome == null ? "" : chrome));
    current = new CpscBrowserSession(key, h);
    return current;
  }

  static String require(Map<String, String> p, String name) {
    String v = p.get(name);
    if (v == null || v.trim().isEmpty()) {
      throw new IllegalStateException(LABEL + ": source parameter " + name
          + " is missing from the table source block");
    }
    return v.trim();
  }

  /**
   * Streams {@code url} into {@code path}; returns the bytes written, or -1 when the site
   * answers 404.
   */
  synchronized long fetchToFile(String url, String path) throws IOException {
    ObjectNode req = MAPPER.createObjectNode();
    req.put("url", url);
    req.put("toFile", path);
    JsonNode reply = helper.call(req);
    int status = reply.path("status").asInt();
    if (status == 404) {
      return -1L;
    }
    if (status != 200) {
      throw new IOException(LABEL + ": " + url + " answered status " + status + ": " + reply);
    }
    return reply.path("bytes").asLong();
  }
}
