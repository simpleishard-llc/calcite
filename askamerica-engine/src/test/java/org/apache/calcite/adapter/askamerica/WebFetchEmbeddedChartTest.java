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
 * {@code web_fetch} names the script-drawn charts on a page and returns a chart's plotted rows, so
 * a sentence such as "the chart below shows" can be checked against the series itself.
 */
@Tag("unit")
class WebFetchEmbeddedChartTest {

    private static JsonNode fetch(String url, String html) throws Exception {
        Method m = McpServer.class.getDeclaredMethod("parseHtmlBytes", String.class, byte[].class,
            int.class);
        m.setAccessible(true);
        return new ObjectMapper().readTree(
            (String) m.invoke(null, url, html.getBytes(StandardCharsets.UTF_8), 20000));
    }

    @Test void pageListsTheDataAddressOfEachChart() throws Exception {
        JsonNode r = fetch("https://news.example.com/a", "<html><body><p>See the chart below.</p>"
            + "<div class=\"flourish-embed flourish-chart\" data-src=\"visualisation/311?169\"></div>"
            + "<iframe src=\"https://flo.uri.sh/visualisation/312/embed\"></iframe>"
            + "<iframe src=\"https://datawrapper.dwcdn.net/aB3dE/7/\"></iframe>"
            + "<iframe src=\"https://www.youtube.com/embed/abc\"></iframe></body></html>");
        assertEquals("[\"https://flo.uri.sh/visualisation/311/embed\","
            + "\"https://flo.uri.sh/visualisation/312/embed\","
            + "\"https://datawrapper.dwcdn.net/aB3dE/7/dataset.csv\"]",
            r.get("embedded_charts").toString());
        assertTrue(r.get("embedded_charts_note").asText().contains("NOT in the markdown"));
    }

    @Test void chartPageReturnsItsPlottedRows() throws Exception {
        JsonNode r = fetch("https://flo.uri.sh/visualisation/311/embed", "<html><body><script>"
            + "var _Flourish_settings = {\"layout.title\":\"Late | loans\","
            + "\"layout.source_name\":\"FRED\"},\n"
            + "_Flourish_data_column_names = {\"data\":{\"label\":\"Date\",\"metadata\":[],"
            + "\"value\":[\"A\",\"B\"]}},\n"
            + "_Flourish_data = {\"data\":[{\"label\":new Date(662688000000),\"metadata\":[],"
            + "\"value\":[3.1,null]},{\"label\":new Date(-86400000),\"metadata\":[],"
            + "\"value\":[3.17,2]}]}; for (var x in _Flourish_data) { }</script></body></html>");
        String md = r.get("markdown").asText();
        assertTrue(md.contains("title: Late \\| loans"), md);
        assertTrue(md.contains("source_name: FRED"), md);
        assertTrue(md.contains("| Date | A | B |\n| --- | --- | --- |\n"
            + "| 1991-01-01 | 3.1 | null |\n| 1969-12-31 | 3.17 | 2 |"), md);
    }

    @Test void datawrapperEmbedWithoutAVersionLeadsToItsData() throws Exception {
        JsonNode story = fetch("https://news.example.com/c", "<html><body><p>Map.</p>"
            + "<script src=\"https://datawrapper.dwcdn.net/u6Q9B/embed.js\"></script></body></html>");
        assertEquals("[\"https://datawrapper.dwcdn.net/u6Q9B/\"]",
            story.get("embedded_charts").toString());
        JsonNode chart = fetch("https://datawrapper.dwcdn.net/u6Q9B/", "<html><head>"
            + "<meta http-equiv=\"REFRESH\" content=\"0; url=https://datawrapper.dwcdn.net/u6Q9B/3/\">"
            + "</head></html>");
        assertEquals("[\"https://datawrapper.dwcdn.net/u6Q9B/3/dataset.csv\"]",
            chart.get("embedded_charts").toString());
    }

    @Test void infogramChartIsListedAndReturnsItsRows() throws Exception {
        JsonNode story = fetch("https://news.example.com/d", "<html><body><p>Chart.</p>"
            + "<iframe src=\"https://e.infogram.com/9631-aa?src=embed\"></iframe></body></html>");
        assertEquals("[\"https://e.infogram.com/9631-aa\"]",
            story.get("embedded_charts").toString());
        String md = fetch("https://e.infogram.com/9631-aa", "<html><body><script>"
            + "window.infographicData={\"title\":\"Drug use\",\"elements\":{\"content\":{\"content\":"
            + "{\"entities\":{\"a\":{\"props\":{\"chartData\":{\"data\":[[[null,{\"value\":\"people\"}],"
            + "[{\"value\":\"2025-DEC\"},{\"value\":\"54,258\"}],[\"2026-OCT\",\"34,632\"]]]}}},"
            + "\"b\":{\"props\":{\"content\":{\"blocks\":[{\"text\":\"Source: the state\"}]}}}}}}}};"
            + "</script></body></html>").get("markdown").asText();
        assertTrue(md.contains("title: Drug use") && md.contains("Source: the state"), md);
        assertTrue(md.contains("|  | people |\n| --- | --- |\n| 2025-DEC | 54,258 |\n"
            + "| 2026-OCT | 34,632 |"), md);
    }

    @Test void pageWithoutChartsIsUnchanged() throws Exception {
        JsonNode r = fetch("https://news.example.com/b", "<html><body><p>Plain text.</p></body></html>");
        assertFalse(r.has("embedded_charts"));
        assertEquals("Plain text.", r.get("markdown").asText());
    }

    @Test void scriptDrawnPageListsItsOwnScripts() throws Exception {
        String scripts = "<script type=\"module\" src=\"/assets/index-a1.js\"></script>"
            + "<script src=\"https://cdn.example.net/analytics.js\"></script>";
        JsonNode r = fetch("https://map.example.org/index.html", "<html><head>" + scripts
            + "</head><body>Loading indicator data</body></html>");
        assertEquals("[\"https://map.example.org/assets/index-a1.js\"]",
            r.get("page_scripts").toString());
        assertTrue(r.get("page_scripts_note").asText().contains(".json"));

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            text.append("A sentence of the story. ");
        }
        JsonNode story = fetch("https://map.example.org/story", "<html><head>" + scripts
            + "</head><body><p>" + text + "</p></body></html>");
        assertFalse(story.has("page_scripts"));
    }
}
