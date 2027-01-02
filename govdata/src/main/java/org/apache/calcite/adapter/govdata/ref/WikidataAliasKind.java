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
package org.apache.calcite.adapter.govdata.ref;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * The {@code alias_kind} of a Wikidata alias, so that callers can leave out values that are not
 * names. The first matching kind applies, in the order {@code bracketed}, {@code web_domain},
 * {@code ticker}, {@code short}; anything else is a {@code name}.
 */
final class WikidataAliasKind {

  /** A host name, optionally with scheme and path, ending in a generic or two-letter domain. */
  private static final Pattern WEB_DOMAIN =
      Pattern.compile("(?i)(https?://)?([a-z0-9-]+\\.)+"
          + "(com|org|net|gov|edu|mil|int|info|biz|app|[a-z]{2})(/\\S*)?");

  private static final Pattern BRACKET = Pattern.compile("[()\\[\\]]");

  /** Longest value, in code points, that is {@code short}. */
  private static final int SHORT_LENGTH = 2;

  private WikidataAliasKind() {
  }

  /**
   * Kind of an alias.
   *
   * @param alias the alias as Wikidata holds it
   * @param tickers ticker symbols (P249) of the item that has the alias, current and former
   */
  static String of(String alias, Set<String> tickers) {
    if (BRACKET.matcher(alias).find()) {
      return "bracketed";
    }
    if (WEB_DOMAIN.matcher(alias).matches()) {
      return "web_domain";
    }
    if (tickers.contains(alias)) {
      return "ticker";
    }
    if (alias.codePointCount(0, alias.length()) <= SHORT_LENGTH) {
      return "short";
    }
    return "name";
  }
}
