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
package org.apache.calcite.adapter.file.etl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strips credentials out of strings that are about to be logged or persisted as diagnostics.
 *
 * <p>Sources that authenticate with a query-string key put that key in every request URL, so any
 * diagnostic built from the URL carries it. Those strings do not stay in memory: they become log
 * lines and they become {@code error_message} rows in the pipeline tracker, which is durable and
 * readable by anyone with database access. Redacting at each call site was tried and is the wrong
 * shape — a URL reaches diagnostics from several places, and the one that gets missed is the one
 * that leaks — so redaction happens here and the callers pass everything through it.
 *
 * <p>Matching is on a NAME, never on the value's shape. A key is just an opaque token; there is
 * nothing about the value itself that reliably distinguishes it from a legitimate identifier, so
 * any attempt to detect "secret-looking" values either misses real keys or redacts real data.
 * Two names are trustworthy: the query parameter or header that carries the value, and the
 * configuration variable it was resolved from. The second covers a credential placed where the
 * request itself names nothing, such as a URL path segment or a request body: the resolver
 * {@linkplain #registerVariable registers} the value, and it is masked wherever it appears.
 */
public final class SecretRedaction {

  /**
   * Query parameters whose value is a credential. Matched case-insensitively against the whole
   * parameter name, so {@code key} does not match {@code monkey} or {@code sortkey}.
   */
  private static final Pattern CREDENTIAL_PARAM =
      Pattern.compile("([?&](?:(?:census_)?api[_-]?key|apikey|key|token|access[_-]?token|auth|"
          + "secret|password|passwd|pwd|signature|sig|userid|registrationkey)=)([^&#\\s\"']*)",
          Pattern.CASE_INSENSITIVE);

  /**
   * Header-style {@code Name: value} credentials that appear in exception text.
   *
   * <p>The auth scheme is deliberately kept out of the redacted span and preserved — knowing a
   * request sent {@code Bearer} rather than {@code Basic} is useful when reading the diagnostic
   * and is not itself a secret. Only the token after it is masked. Folding the scheme into the
   * value instead leaves the token exposed, since the scheme ends at a space and the token
   * begins after it.
   */
  private static final Pattern CREDENTIAL_HEADER =
      Pattern.compile("((?:Authorization|X-Api-Key|X-Auth-Token|Proxy-Authorization)\\s*[:=]\\s*"
          + "(?:(?:Bearer|Basic|Token|Digest|ApiKey)\\s+)?)"
          + "([^\\s,;]+)",
          Pattern.CASE_INSENSITIVE);

  /** Configuration variables whose value is a credential. */
  private static final Pattern CREDENTIAL_VARIABLE =
      Pattern.compile(".*_(?:KEY|KEY_ID|TOKEN|SECRET|PASSWORD)|API_DATA_GOV",
          Pattern.CASE_INSENSITIVE);

  /**
   * Shorter values are not registered. Issued API keys and tokens are far longer, while masking
   * every occurrence of a short string would blank ordinary words and period labels in
   * diagnostics.
   */
  private static final int MIN_REGISTERED_LENGTH = 8;

  private static final Set<String> REGISTERED_VALUES = new CopyOnWriteArraySet<>();

  private static final String MASK = "<redacted>";

  private SecretRedaction() {
  }

  /**
   * Records {@code value} for masking when {@code name} is that of a credential variable.
   */
  static void registerVariable(String name, String value) {
    if (value != null && value.length() >= MIN_REGISTERED_LENGTH
        && CREDENTIAL_VARIABLE.matcher(name).matches()) {
      REGISTERED_VALUES.add(value);
    }
  }

  /**
   * Replaces {@code System.out} and {@code System.err} with redacting streams, so that direct
   * prints and stack traces are covered as well as logger output. Command-line entry points call
   * this before they print anything or capture either stream.
   */
  public static void redactStandardStreams() {
    final PrintStream out = redactingStream(System.out);
    final PrintStream err = redactingStream(System.err);
    System.setOut(out);
    System.setErr(err);
    // an unterminated last line is still held back when the JVM exits
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      out.close();
      err.close();
    }));
  }

  /**
   * Returns a stream that writes to {@code target} one whole line at a time, redacted. A partial
   * line is held until its newline (or {@code close()}) rather than written on flush, because a
   * flush can fall between a parameter name and its value.
   */
  public static PrintStream redactingStream(OutputStream target) {
    return new PrintStream(new LineRedactingOutputStream(target), true);
  }

  /** Buffers bytes up to a newline and redacts each completed line. */
  private static final class LineRedactingOutputStream extends OutputStream {
    private final OutputStream target;
    private final ByteArrayOutputStream line = new ByteArrayOutputStream();

    LineRedactingOutputStream(OutputStream target) {
      this.target = target;
    }

    @Override public synchronized void write(int b) throws IOException {
      line.write(b);
      if (b == '\n') {
        emit();
      }
    }

    @Override public synchronized void write(byte[] bytes, int off, int len) throws IOException {
      for (int i = off; i < off + len; i++) {
        write(bytes[i]);
      }
    }

    @Override public synchronized void flush() throws IOException {
      target.flush();
    }

    @Override public synchronized void close() throws IOException {
      emit();
      target.flush();
    }

    private void emit() throws IOException {
      if (line.size() == 0) {
        return;
      }
      Charset charset = Charset.defaultCharset();
      target.write(redact(new String(line.toByteArray(), charset)).getBytes(charset));
      line.reset();
    }
  }

  /**
   * Returns {@code text} with any credential value replaced by a fixed mask, preserving the
   * parameter name so the diagnostic still says which credential was in play.
   *
   * <p>Null-safe and allocation-free when there is nothing to redact, which is the common case —
   * this sits on the error path of every HTTP call.
   */
  public static String redact(String text) {
    if (text == null || text.isEmpty()) {
      return text;
    }
    String result = text;
    for (String value : REGISTERED_VALUES) {
      result = result.replace(value, MASK);
    }
    Matcher param = CREDENTIAL_PARAM.matcher(result);
    if (param.find()) {
      result = param.reset().replaceAll("$1" + MASK);
    }
    Matcher header = CREDENTIAL_HEADER.matcher(result);
    if (header.find()) {
      result = header.reset().replaceAll("$1" + MASK);
    }
    return result;
  }
}
