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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code web_fetch} names the documents a page shows in an embedded viewer. An agency order page
 * can hold a title, a date and a PDF viewer and nothing else.
 */
@Tag("unit")
class WebFetchEmbeddedDocumentTest {

    private static final String PAGE = "https://www.example.gov/orders/so-1";

    private static JsonNode fetch(String body) throws Exception {
        Method m = McpServer.class.getDeclaredMethod("parseHtmlBytes", String.class, byte[].class,
            int.class);
        m.setAccessible(true);
        byte[] html = ("<html><head><title>SO 1</title></head><body><h1>SO 1</h1>" + body
            + "</body></html>").getBytes(StandardCharsets.UTF_8);
        return new ObjectMapper().readTree((String) m.invoke(null, PAGE, html, 20000));
    }

    @Test void pdfJsViewerYieldsTheDocumentAddress() throws Exception {
        JsonNode r = fetch("<iframe class=\"pdf\" src=\"/libraries/pdf.js/web/viewer.html?file="
            + "https%3A%2F%2Fwww.example.gov%2Ffiles%2Fso-1_508.pdf#zoom=page-fit\" data-src=\""
            + "https://www.example.gov/files/so-1_508.pdf\"></iframe>");
        assertEquals(1, r.get("embedded_documents").size());
        assertEquals("https://www.example.gov/files/so-1_508.pdf",
            r.get("embedded_documents").get(0).asText());
        assertTrue(r.get("embedded_documents_note").asText().contains("NOT in the markdown"));
    }

    @Test void directEmbedsAndRelativePathsAreResolved() throws Exception {
        JsonNode r = fetch("<embed src=\"/a/one.pdf\"><object data=\"two.xlsx?v=2\"></object>"
            + "<iframe src=\"/viewer?file=/a/three%20b.pdf&x=100%\"></iframe>");
        assertEquals("[\"https://www.example.gov/a/one.pdf\","
            + "\"https://www.example.gov/orders/two.xlsx?v=2\","
            + "\"https://www.example.gov/a/three b.pdf\"]",
            r.get("embedded_documents").toString().replace("%20", " "));
    }

    @Test void videoAndAdFramesAreNotDocuments() throws Exception {
        JsonNode r = fetch("<iframe src=\"https://www.youtube.com/embed/abc?rel=0\"></iframe>");
        assertFalse(r.has("embedded_documents"));
    }
}
