/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.askamerica;

import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a read timeout into an error that says what stalled. For an object-store read (DuckDB
 * httpfs "Timeout was reached" / JDK socket "Read timed out"): the object, how long one
 * request may take, that its retries were used up, how long the call spent, and what to do; the cause text is carried,
 * with signed query strings and credential-looking values removed. For the connection to the
 * data server: that the server did not reply within the connection's read limit.
 */
final class ReadStall {
  /** The server's limit on one request: the file adapter's {@code DuckDBHttpTimeout}. */
  static final int READ_TIMEOUT_SECONDS = 60;
  /** The server's {@code http_retries} for one request. */
  static final int READ_RETRIES = 6;

  private static final Pattern UNABLE_TO_CONNECT =
      Pattern.compile("Unable to connect to URL \"?([^\"\\s]+)");
  private static final Pattern URL = Pattern.compile("(?:https?|s3|r2|gs)://[^\\s\"'<>),]+");
  private static final Pattern FILE =
      Pattern.compile("(?<![\\w:/])(?:/|[A-Za-z]:\\\\)[^\\s\"'<>,)]*\\.(?:parquet|json|avro|duckdb)");
  private static final Pattern SECRET = Pattern.compile(
      "(?i)((?:secret|token|signature|credential|password|access[_-]?key[_-]?id|x-amz-[a-z-]+)"
      + "\\s*[=:]\\s*)[^\\s&\"']+");

  private ReadStall() {}

  /** A read timeout raised while running one step of a multi-step call, naming the step. */
  static final class StepFailure extends RuntimeException {
    private static final long serialVersionUID = 1L;
    final String step;
    final long elapsedMillis;

    StepFailure(String step, long elapsedMillis, Throwable cause) {
      super(cause.getMessage(), cause);
      this.step = step;
      this.elapsedMillis = elapsedMillis;
    }
  }

  static boolean isReadTimeout(Throwable e) {
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t instanceof SocketTimeoutException
          || (t.getMessage() != null && isTimeoutText(t.getMessage()))) {
        return true;
      }
    }
    return false;
  }

  /** The JDK socket's wording, and libcurl's, which DuckDB httpfs reports. */
  private static boolean isTimeoutText(String message) {
    return message.contains("Read timed out") || message.contains("Timeout was reached");
  }

  /** Whether the connection to the data server itself gave up waiting for a reply: the JDBC
   *  driver reports a connection failure (SQLSTATE 08006) caused by its own socket. An
   *  object-store timeout reaches the connector only as text in the server's error. */
  static boolean isDataServerTimeout(Throwable e) {
    boolean connectionFailure = false;
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t instanceof SQLException && "08006".equals(((SQLException) t).getSQLState())) {
        connectionFailure = true;
      } else if (connectionFailure && t instanceof SocketTimeoutException) {
        return true;
      }
    }
    return false;
  }

  private static String describeDataServer(Throwable e, long elapsedMillis) {
    String step = null;
    long elapsed = elapsedMillis;
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t instanceof StepFailure) {
        step = ((StepFailure) t).step;
        elapsed = ((StepFailure) t).elapsedMillis;
        break;
      }
    }
    StringBuilder sb = new StringBuilder("THE DATA SERVER DID NOT REPLY IN TIME: the "
        + "connection to it reached its read limit and was dropped. This is not missing or "
        + "empty data; the statement was most likely still running. ");
    if (step != null) {
      sb.append("Stalled step: ").append(step).append(". ");
    }
    if (elapsed >= 0) {
      sb.append("Time spent on this call: ").append(elapsed / 1000).append("s. ");
    }
    sb.append("What to do: narrow the query (filter on year or another partition column, or "
        + "aggregate in SQL) and run it again; the next call opens a new connection.");
    return sb.toString();
  }

  /** libcurl's wording, which DuckDB httpfs reports when no connection could be opened. */
  private static final String NO_CONNECTION = "Could not connect to server";

  /** The message for a refused or failed object-store connection in {@code e}'s chain, or null
   *  when it holds none. */
  static String describeConnectFailure(Throwable e, long elapsedMillis) {
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      String msg = t.getMessage();
      if (msg == null || !msg.contains(NO_CONNECTION)) {
        continue;
      }
      String object = objectIn(msg);
      StringBuilder sb = new StringBuilder("COULD NOT CONNECT TO THE OBJECT STORE. This is a "
          + "network failure between this computer and the store, not missing or empty data. ");
      sb.append("Object: ").append(object == null ? "object unknown" : object).append(". ");
      sb.append("The server retried the connection ").append(READ_RETRIES)
          .append(" times with pauses before this error reached you. ");
      if (elapsedMillis >= 0) {
        sb.append("Time spent on this call: ").append(elapsedMillis / 1000).append("s. ");
      }
      sb.append("What to do: run the call again, by itself rather than alongside other queries. "
          + "If it keeps failing, check that the network, VPN, firewall or proxy allows HTTPS to "
          + "the host named above, then call report_issue. Cause: ").append(sanitize(msg));
      return sb.toString();
    }
    return null;
  }

  /** The message for a read timeout in {@code e}'s chain, or null when it holds none. */
  static String describe(Throwable e, long elapsedMillis) {
    if (!isReadTimeout(e)) {
      return null;
    }
    if (isDataServerTimeout(e)) {
      return describeDataServer(e, elapsedMillis);
    }
    String step = null;
    long elapsed = elapsedMillis;
    String object = null;
    String cause = null;
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t instanceof StepFailure && step == null) {
        step = ((StepFailure) t).step;
        elapsed = ((StepFailure) t).elapsedMillis;
      }
      String msg = t.getMessage();
      if (msg == null) {
        continue;
      }
      if (object == null) {
        object = objectIn(msg);
      }
      if (cause == null && isTimeoutText(msg)) {
        cause = msg;
      }
    }
    StringBuilder sb = new StringBuilder("THE OBJECT STORE DID NOT ANSWER IN TIME (read timed "
        + "out). This is a network stall, not missing or empty data. ");
    if (step != null) {
      sb.append("Stalled step: ").append(step).append(". ");
    }
    sb.append("Object: ").append(object == null ? "object unknown" : object).append(". ");
    sb.append("One read is given ").append(READ_TIMEOUT_SECONDS).append("s before giving up; the "
        + "server retries each read ").append(READ_RETRIES).append(" times, so those retries "
        + "were used up before this error reached you. ");
    if (elapsed >= 0) {
      sb.append("Time spent on this call: ").append(elapsed / 1000).append("s. ");
    }
    sb.append("What to do: retry the call; for a data query, narrow it with a year or state "
        + "filter so fewer objects are read. The data is static, but it is read over the "
        + "network, so a slow link or a stalled store shows up as this error. Cause: ")
        .append(sanitize(cause == null ? "Read timed out" : cause));
    return sb.toString();
  }

  /** The object a DuckDB/JDK message names, stripped of credentials, or null. */
  static String objectIn(String msg) {
    Matcher m = UNABLE_TO_CONNECT.matcher(msg);
    if (m.find()) {
      return stripUrl(m.group(1));
    }
    m = URL.matcher(msg);
    if (m.find()) {
      return stripUrl(m.group());
    }
    m = FILE.matcher(msg);
    return m.find() ? m.group() : null;
  }

  /** The URL without user info, query string or fragment (signed URLs carry secrets there). */
  static String stripUrl(String url) {
    String u = url;
    int cut = indexOfAny(u, '?', '#');
    if (cut >= 0) {
      u = u.substring(0, cut);
    }
    int scheme = u.indexOf("://");
    int at = u.indexOf('@', scheme + 3);
    int slash = u.indexOf('/', scheme + 3);
    if (scheme >= 0 && at >= 0 && (slash < 0 || at < slash)) {
      u = u.substring(0, scheme + 3) + u.substring(at + 1);
    }
    return u;
  }

  private static int indexOfAny(String s, char a, char b) {
    int i = s.indexOf(a);
    int j = s.indexOf(b);
    return i < 0 ? j : j < 0 ? i : Math.min(i, j);
  }

  /** {@code text} with every URL stripped and secret-looking values masked, and shortened. */
  static String sanitize(String text) {
    Matcher m = URL.matcher(text);
    StringBuffer out = new StringBuffer();
    while (m.find()) {
      m.appendReplacement(out, Matcher.quoteReplacement(stripUrl(m.group())));
    }
    m.appendTail(out);
    String clean = SECRET.matcher(out).replaceAll("$1<redacted>");
    return clean.length() > 400 ? clean.substring(0, 400) + "..." : clean;
  }
}
