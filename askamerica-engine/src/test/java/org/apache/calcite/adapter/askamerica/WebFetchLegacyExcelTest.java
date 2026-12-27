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

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code web_fetch} reads Excel 97-2003 {@code .xls} files, which Census still serves for its
 * Characteristics of New Housing tables, and still refuses other files in the same container.
 */
@Tag("unit")
class WebFetchLegacyExcelTest {

    private static byte[] xls() throws Exception {
        try (Workbook wb = new HSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Row row = wb.createSheet("Parking").createRow(0);
            row.createCell(0).setCellValue("Carport");
            row.createCell(1).setCellValue(2);
            wb.write(out);
            return out.toByteArray();
        }
    }

    @Test void readsAnXlsWorkbook() throws Exception {
        byte[] bytes = xls();
        assertEquals("xlsx", McpServer.sniffContentKind(bytes, "application/vnd.ms-excel"));

        Method m = McpServer.class.getDeclaredMethod("parseXlsxBytes", String.class,
            byte[].class, int.class, int.class, List.class);
        m.setAccessible(true);
        JsonNode out = new ObjectMapper().readTree(
            (String) m.invoke(null, "https://example.org/parking.xls", bytes, 5, 500, null));
        assertEquals("Parking", out.path("sheets").path(0).path("name").asText());
        assertEquals("Carport",
            out.path("sheets").path(0).path("rows").path(0).path(0).asText());
        assertEquals("2", out.path("sheets").path(0).path("rows").path(0).path(1).asText());
    }

    @Test void anOldWordFileIsNotReportedAsAWorkbook() throws Exception {
        try (POIFSFileSystem fs = new POIFSFileSystem();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            fs.createDocument(new ByteArrayInputStream(new byte[5000]), "WordDocument");
            fs.writeFilesystem(out);
            assertEquals("unknown",
                McpServer.sniffContentKind(out.toByteArray(), "application/msword"));
        }
    }
}
