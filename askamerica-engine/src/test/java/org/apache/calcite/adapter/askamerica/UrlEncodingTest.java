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
package org.apache.calcite.adapter.askamerica;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Links holding characters a URI cannot hold are fetched, reported and matched encoded. */
@Tag("unit")
class UrlEncodingTest {

    private static final String RAW =
        "https://media.example.com/2026/12/Screenshot-at-2.43.07 PM.png";
    private static final String ENCODED =
        "https://media.example.com/2026/12/Screenshot-at-2.43.07%E2%80%AFPM.png";

    @Test void encodesNarrowNoBreakSpaceAndSpace() {
        assertEquals(ENCODED, McpServer.encodeUrl(RAW));
        assertEquals("https://example.com/a%20b.png?q=x%20y#s%20t",
            McpServer.encodeUrl(" https://example.com/a b.png?q=x y#s t "));
    }

    @Test void encodedFormIsAValidUriAndStable() {
        String url = McpServer.encodeUrl("http://example.com/{a}|[b]^\"c\"/100%/é.pdf");
        assertEquals("http://example.com/%7Ba%7D%7C%5Bb%5D%5E%22c%22/100%25/%C3%A9.pdf", url);
        assertEquals(url, McpServer.encodeUrl(url));
        URI.create(url);
    }

    @Test void leavesLegalUrlsAlone() {
        String url = "https://user@example.com:8080/a+b/c%2Fd?x=1&y=(2)#frag";
        assertEquals(url, McpServer.encodeUrl(url));
        assertEquals("http://[::1]:9/a", McpServer.encodeUrl("http://[::1]:9/a"));
    }

    @Test void rawAndEncodedSpellingsMatch() {
        assertEquals(McpServer.normalizeUrlForMatch(RAW),
            McpServer.normalizeUrlForMatch(ENCODED.replace("%E2%80%AF", "%e2%80%af")));
    }

    @Test void referencedLinksAreReportedEncoded() {
        String html = "<html><body><article><p>Chart: <a href=\"" + RAW
            + "\">figure</a> shows the totals.</p></article></body></html>";
        assertEquals(Collections.singletonList(ENCODED),
            McpServer.referencedLinks(Jsoup.parse(html), "https://news.example.org/story"));
    }

    @Test void imageIsNotAnArticle() {
        assertFalse(McpServer.isArticleUrl(RAW));
    }
}
