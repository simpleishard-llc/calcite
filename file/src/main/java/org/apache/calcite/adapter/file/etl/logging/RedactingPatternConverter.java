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
package org.apache.calcite.adapter.file.etl.logging;

import org.apache.calcite.adapter.file.etl.SecretRedaction;

import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.pattern.ConverterKeys;
import org.apache.logging.log4j.core.pattern.LogEventPatternConverter;
import org.apache.logging.log4j.core.pattern.PatternConverter;
import org.apache.logging.log4j.core.pattern.PatternFormatter;

import java.util.List;

/**
 * Log4j2 layout converter {@code %redact{pattern}}: renders the nested pattern and passes the
 * result through {@link SecretRedaction}. Wrapping the message and the stack trace covers every
 * log statement, including exception text built by the JDK or a library from the request URL.
 */
@Plugin(name = "RedactingPatternConverter", category = PatternConverter.CATEGORY)
@ConverterKeys("redact")
public final class RedactingPatternConverter extends LogEventPatternConverter {

  private final List<PatternFormatter> formatters;

  private RedactingPatternConverter(List<PatternFormatter> formatters) {
    super("redact", "redact");
    this.formatters = formatters;
  }

  /** Factory method Log4j2 calls while parsing a layout pattern. */
  public static RedactingPatternConverter newInstance(Configuration config, String[] options) {
    if (options.length != 1) {
      throw new IllegalArgumentException("%redact takes exactly one nested pattern");
    }
    return new RedactingPatternConverter(
        org.apache.logging.log4j.core.layout.PatternLayout.createPatternParser(config)
            .parse(options[0]));
  }

  @Override public void format(LogEvent event, StringBuilder toAppendTo) {
    StringBuilder rendered = new StringBuilder();
    for (PatternFormatter formatter : formatters) {
      formatter.format(event, rendered);
    }
    toAppendTo.append(SecretRedaction.redact(rendered.toString()));
  }

  /** Keeps the layout from appending an unredacted stack trace after this converter. */
  @Override public boolean handlesThrowable() {
    for (PatternFormatter formatter : formatters) {
      if (formatter.handlesThrowable()) {
        return true;
      }
    }
    return super.handlesThrowable();
  }
}
