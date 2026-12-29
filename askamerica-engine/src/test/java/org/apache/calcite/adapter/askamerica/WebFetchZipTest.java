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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code web_fetch} opens a zip archive of data files, the way FHFA and Census serve them. */
@Tag("unit")
class WebFetchZipTest {

    private static final String CSV = "GEO,PERIOD,VALUE\nUSA,2026Q2,48.5\nUSA,2026Q3,47.9\n"
        + "Ohio,2026Q3,50.1\n";

    private static byte[] zip(String... namesAndBodies) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(out)) {
            for (int i = 0; i < namesAndBodies.length; i += 2) {
                zos.putNextEntry(new ZipEntry(namesAndBodies[i]));
                zos.write(namesAndBodies[i + 1].getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        }
        return out.toByteArray();
    }

    @Test void aZipOfDataFilesIsListedAndRead() throws IOException {
        byte[] z = zip("data/a.csv", CSV, "readme.txt", "notes");
        assertEquals("zip", McpServer.sniffContentKind(z, "application/zip"));
        assertEquals("{data/a.csv=" + CSV.length() + ", readme.txt=5}",
            McpServer.zipFiles(z).toString());
        assertArrayEquals(CSV.getBytes(StandardCharsets.UTF_8),
            McpServer.readZipFile(z, "data/a.csv"));
        assertThrows(IOException.class, () -> McpServer.readZipFile(z, "b.csv"));
    }

    @Test void anOfficeFileIsNotReportedAsAZip() throws IOException {
        assertEquals("xlsx",
            McpServer.sniffContentKind(zip("[Content_Types].xml", "x", "xl/workbook.xml", "x"), null));
    }

    @Test void theListingNamesAFileThatIsNotThere() throws IOException {
        JsonNode out = McpServer.zipListing("https://example.org/a.zip",
            McpServer.zipFiles(zip("a.csv", CSV, "b.csv", CSV)), "c.csv");
        assertTrue(out.path("error").asText().contains("c.csv"));
        assertEquals("b.csv", out.path("zip_files").path(1).path("name").asText());
    }

    @Test void rowsContainingKeepsTheHeaderAndNeedsEveryString() throws IOException {
        JsonNode out = McpServer.rowsContaining("u", new StringReader(CSV),
            Arrays.asList("USA", "2026Q3"), 20000);
        assertEquals("GEO,PERIOD,VALUE\nUSA,2026Q3,47.9", out.path("text").asText());
        assertEquals(1, out.path("matching_lines").asInt());
    }

    @Test void rowsAreReadFromOneFileOfAnArchive() throws IOException {
        JsonNode out = McpServer.zipRowsContaining("u", zip("readme.txt", "USA", "a.csv", CSV),
            "a.csv", Arrays.asList("Ohio"), 20000);
        assertEquals("GEO,PERIOD,VALUE\nOhio,2026Q3,50.1", out.path("text").asText());
    }

    @Test void rowsContainingSaysWhenRowsWereLeftOut() throws IOException {
        JsonNode out = McpServer.rowsContaining("u", new StringReader(CSV),
            Arrays.asList("2026"), 32);
        assertEquals(3, out.path("matching_lines").asInt());
        assertEquals(1, out.path("returned_lines").asInt());
        assertTrue(out.path("warning").asText().startsWith("Only the first 1 of 3"));
    }
}
