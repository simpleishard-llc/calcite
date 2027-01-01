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
package org.apache.calcite.adapter.file.etl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * Text of an HTTP response body as it may be quoted in a log line or an exception message: decoded
 * by its {@code Content-Encoding}, with non-printable characters dropped.
 */
public final class ResponseText {

  private ResponseText() {
  }

  /**
   * Reads an error body as UTF-8 text.
   *
   * @param body the body, or null when the response has none
   * @param contentEncoding the {@code Content-Encoding} header, or null when absent
   */
  public static String read(InputStream body, String contentEncoding) throws IOException {
    return read(body, contentEncoding, StandardCharsets.UTF_8);
  }

  /**
   * Reads an error body. A body that cannot be decoded is described rather than thrown, so that the
   * caller still reports the HTTP status it came with; a failure to read the body is thrown.
   */
  public static String read(InputStream body, String contentEncoding, Charset charset)
      throws IOException {
    if (body == null) {
      return "";
    }
    byte[] raw;
    try (InputStream in = body) {
      raw = readAll(in);
    }
    if (raw.length == 0) {
      return "";
    }
    String encoding =
        contentEncoding == null ? "" : contentEncoding.trim().toLowerCase(Locale.ROOT);
    if (encoding.isEmpty() || "identity".equals(encoding)) {
      return printable(new String(raw, charset));
    }
    boolean gzip = "gzip".equals(encoding) || "x-gzip".equals(encoding);
    if (!gzip && !"deflate".equals(encoding)) {
      return printable("[" + raw.length + " byte body with unsupported Content-Encoding "
          + encoding + "]");
    }
    try (InputStream in = gzip
        ? new GZIPInputStream(new ByteArrayInputStream(raw))
        : new InflaterInputStream(new ByteArrayInputStream(raw))) {
      return printable(new String(readAll(in), charset));
    } catch (IOException e) {
      return printable("[" + raw.length + " byte body that does not decode as " + encoding + ": "
          + e.getMessage() + "]");
    }
  }

  /**
   * Drops the characters that are not printable: control characters other than tab and newline,
   * and the replacement character left where bytes did not decode.
   */
  public static String printable(String text) {
    StringBuilder out = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '\t' || c == '\n' || !Character.isISOControl(c) && c != '\uFFFD') {
        out.append(c);
      }
    }
    return out.toString();
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int n;
    while ((n = in.read(buffer)) != -1) {
      out.write(buffer, 0, n);
    }
    return out.toByteArray();
  }
}
