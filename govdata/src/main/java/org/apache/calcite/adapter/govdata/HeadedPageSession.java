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
package org.apache.calcite.adapter.govdata;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.Arrays;
import java.util.Map;

/**
 * One headed-browser session for fetching pages and files from federal sites that refuse
 * non-browser clients (highways.dot.gov and www.fdic.gov answer HTTP 403, acf.gov answers an AWS WAF challenge). The helper script
 * {@code govdata/scripts/browser-fetch/fetch-page.js} loads an entry page once and fetches every
 * later URL from inside it. Settings come from the table's source parameters or a schema block; a
 * missing or unusable one throws {@link IllegalStateException} naming the cause. There is no fallback to a
 * plain HTTP client.
 */
public final class HeadedPageSession {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String LABEL = "browser";
  private static final String INSTALL_HINT =
      "run govdata/scripts/browser-fetch/install.sh and set SSA_BROWSER_SCRIPT";

  private static HeadedPageSession current;

  private final String key;
  private final BrowserHelperProcess helper;

  private HeadedPageSession(String key, BrowserHelperProcess helper) {
    this.key = key;
    this.helper = helper;
  }

  /** The shared session for the source parameters in {@code context}, started if needed. */
  public static HeadedPageSession get(RequestContext context) {
    return get(context.getParameters());
  }

  /** The shared session for the browser settings in {@code p}, started if needed. */
  public static synchronized HeadedPageSession get(Map<String, String> p) {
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
    current = new HeadedPageSession(key, h);
    return current;
  }

  /**
   * Closes the shared session's browser, so the next {@link #get} starts a fresh one. For sources
   * that refuse a second large download within one browser session.
   */
  public static synchronized void closeCurrent() {
    if (current != null) {
      current.helper.close();
      current = null;
    }
  }

  private static String require(Map<String, String> p, String name) {
    String v = p.get(name);
    if (v == null || v.trim().isEmpty()) {
      throw new IllegalStateException(LABEL + ": setting " + name
          + " is missing from the table's browser settings");
    }
    return v.trim();
  }

  /** The body of {@code url}, or null when the site answers 404. */
  public synchronized String fetchText(String url) throws IOException {
    ObjectNode req = MAPPER.createObjectNode();
    req.put("url", url);
    JsonNode reply = helper.call(req);
    if (reply.path("status").asInt() == 404) {
      return null;
    }
    return reply.path("text").asText();
  }

  /** The bytes of {@code url}, or null when the site answers 404. */
  public synchronized byte[] fetchBytes(String url) throws IOException {
    ObjectNode req = MAPPER.createObjectNode();
    req.put("url", url);
    req.put("binary", true);
    JsonNode reply = helper.call(req);
    if (reply.path("status").asInt() == 404) {
      return null;
    }
    return Base64.getDecoder().decode(reply.path("base64").asText());
  }

  /**
   * The body of {@code url} as a stream, or null when the site answers 404. The helper writes
   * the body to a temporary file (it can be gigabytes), which is removed when the stream closes.
   */
  public synchronized InputStream openStream(String url) throws IOException {
    File file = File.createTempFile("headed-", ".download");
    boolean opened = false;
    try {
      ObjectNode req = MAPPER.createObjectNode();
      req.put("url", url);
      req.put("toFile", file.getAbsolutePath());
      JsonNode reply = helper.call(req);
      int status = reply.path("status").asInt();
      if (status == 404) {
        return null;
      }
      if (status != 200) {
        throw new IOException(LABEL + ": HTTP " + status + " for " + url);
      }
      long reported = reply.path("bytes").asLong(-1L);
      if (reported <= 0L || reported != file.length()) {
        throw new IOException(LABEL + ": incomplete download of " + url + ": helper reported "
            + reported + " bytes, file holds " + file.length());
      }
      InputStream in = Files.newInputStream(file.toPath(), StandardOpenOption.DELETE_ON_CLOSE);
      opened = true;
      return in;
    } finally {
      if (!opened) {
        Files.deleteIfExists(file.toPath());
      }
    }
  }
}
