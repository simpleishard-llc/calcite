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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers how the entries matched inside one archive are merged into the single file the raw cache
 * holds — specifically that rows are aligned by column NAME, so members covering different ranges
 * keep their values on the columns they were published under.
 */
@Tag("unit")
public class HttpSourceZipMergeTest {

  private static File csv(String content) throws IOException {
    File f = File.createTempFile("zip-merge-part-", ".csv");
    f.deleteOnExit();
    Files.write(f.toPath(), content.getBytes(StandardCharsets.UTF_8));
    return f;
  }

  private static List<String> merge(List<File> parts, boolean csvFormat) throws Exception {
    File out = File.createTempFile("zip-merge-out-", ".csv");
    out.deleteOnExit();
    List<String> names = new ArrayList<String>();
    for (int i = 0; i < parts.size(); i++) {
      names.add("part" + i + ".csv");
    }
    Method m = HttpSource.class.getDeclaredMethod("mergeZipParts", List.class, List.class,
        File.class, boolean.class);
    m.setAccessible(true);
    m.invoke(null, parts, names, out, csvFormat);
    return Files.readAllLines(out.toPath(), StandardCharsets.UTF_8);
  }

  /**
   * The shape of BEA's SAINC.zip: one member covering 1929-1930, another covering 1990-1991.
   * Concatenating them under the first member's header alone puts the 1990 value in the 1929
   * column — the failure this alignment exists to prevent.
   */
  @Test void alignsMembersWithDifferentYearColumnsByName() throws Exception {
    File early = csv("GeoFIPS,GeoName,1929,1930\n"
        + "\"01000\",Alabama,11,12\n");
    File late = csv("GeoFIPS,GeoName,1990,1991\n"
        + "\"01000\",Alabama,9901,9902\n");

    List<String> lines = merge(Arrays.asList(early, late), true);

    assertEquals("GeoFIPS,GeoName,1929,1930,1990,1991", lines.get(0));
    // Early member: values stay under 1929/1930, later columns empty.
    assertEquals("01000,Alabama,11,12,,", lines.get(1));
    // Later member: 9901 belongs to 1990, NOT 1929.
    assertEquals("01000,Alabama,,,9901,9902", lines.get(2));
    assertEquals(3, lines.size());
  }

  /** Identical headers stay a plain header-strip concatenation — one header, all rows. */
  @Test void concatenatesMembersWithIdenticalHeadersUnderOneHeader() throws Exception {
    File a = csv("GeoFIPS,GeoName,1929\n\"01000\",Alabama,11\n");
    File b = csv("GeoFIPS,GeoName,1929\n\"02000\",Alaska,22\n");

    List<String> lines = merge(Arrays.asList(a, b), true);

    assertEquals(3, lines.size());
    assertEquals("GeoFIPS,GeoName,1929", lines.get(0));
    assertTrue(lines.get(1).contains("Alabama"));
    assertTrue(lines.get(2).contains("Alaska"));
  }

  /** A value carrying a comma survives the rewrite as a properly quoted field. */
  @Test void requotesFieldsContainingDelimiters() throws Exception {
    File early = csv("GeoFIPS,Description,1929\n"
        + "\"01000\",\"Per capita income, dollars\",11\n");
    File late = csv("GeoFIPS,Description,1990\n"
        + "\"01000\",\"Per capita income, dollars\",9901\n");

    List<String> lines = merge(Arrays.asList(early, late), true);

    assertEquals("GeoFIPS,Description,1929,1990", lines.get(0));
    assertEquals("01000,\"Per capita income, dollars\",11,", lines.get(1));
    assertEquals("01000,\"Per capita income, dollars\",,9901", lines.get(2));
  }

  /** Non-CSV members concatenate byte-for-byte — no header handling at all. */
  @Test void concatenatesNonCsvMembersVerbatim() throws Exception {
    File a = csv("line-a-1\nline-a-2\n");
    File b = csv("line-b-1\n");

    List<String> lines = merge(Arrays.asList(a, b), false);

    assertEquals(Arrays.asList("line-a-1", "line-a-2", "line-b-1"), lines);
  }

  /** A single CSV member is passed through untouched, header included. */
  @Test void passesSingleMemberThroughUnchanged() throws Exception {
    File only = csv("GeoFIPS,GeoName,1929\n\"01000\",Alabama,11\n");

    List<String> lines = merge(Arrays.asList(only), true);

    assertEquals(Arrays.asList("GeoFIPS,GeoName,1929", "\"01000\",Alabama,11"), lines);
  }

  /**
   * The FBI's 1990-1996 Return A archives use PKZIP "implode" (method 6), which
   * {@code java.util.zip} cannot read.
   */
  @Test void extractsImplodedMember(@TempDir Path workDir) throws Exception {
    byte[] content = "101ALAST008D690\r\n102ALAST008D690\r\n".getBytes(StandardCharsets.US_ASCII);
    List<File> parts = new ArrayList<File>();
    List<String> names = new ArrayList<String>();
    Method m = HttpSource.class.getDeclaredMethod("readZipParts", InputStream.class,
        String.class, List.class, List.class);
    m.setAccessible(true);

    HttpSource source =
        new HttpSource(HttpSourceConfig.builder().url("http://localhost/reta.zip").build(),
            null, null, null, workDir.toString());

    m.invoke(source, new ByteArrayInputStream(implodedZip("KEN90", content)), "*", parts, names);

    assertEquals(Arrays.asList("KEN90"), names);
    assertArrayEquals(content, Files.readAllBytes(parts.get(0).toPath()));
  }

  /**
   * A one-member zip imploded with a 4K window and two Shannon-Fano trees, every byte stored as a
   * literal: a 1 bit followed by the byte, least significant bit first. {@code java.util.zip} has
   * no implode writer.
   */
  private static byte[] implodedZip(String name, byte[] content) throws IOException {
    ByteArrayOutputStream data = new ByteArrayOutputStream();
    // Length and distance trees: 64 codes of 6 bits each. Declared but unused by literals.
    for (int tree = 0; tree < 2; tree++) {
      data.write(new byte[] {3, (byte) 0xF5, (byte) 0xF5, (byte) 0xF5, (byte) 0xF5});
    }
    int bits = 0;
    int count = 0;
    for (byte b : content) {
      bits |= (((b & 0xFF) << 1) | 1) << count;
      count += 9;
      while (count >= 8) {
        data.write(bits & 0xFF);
        bits >>>= 8;
        count -= 8;
      }
    }
    if (count > 0) {
      data.write(bits & 0xFF);
    }
    byte[] packed = data.toByteArray();
    byte[] nameBytes = name.getBytes(StandardCharsets.US_ASCII);
    CRC32 crc = new CRC32();
    crc.update(content);

    ByteArrayOutputStream zip = new ByteArrayOutputStream();
    le(zip, 0x04034b50L, 4);
    entryHeader(zip, crc.getValue(), packed.length, content.length, nameBytes.length);
    zip.write(nameBytes);
    zip.write(packed);
    int centralStart = zip.size();
    le(zip, 0x02014b50L, 4);
    le(zip, 20, 2);
    entryHeader(zip, crc.getValue(), packed.length, content.length, nameBytes.length);
    le(zip, 0, 10); // comment length, disk, internal and external attributes
    le(zip, 0, 4); // local header offset
    zip.write(nameBytes);
    int centralSize = zip.size() - centralStart;
    le(zip, 0x06054b50L, 4);
    le(zip, 0, 4);
    le(zip, 1, 2);
    le(zip, 1, 2);
    le(zip, centralSize, 4);
    le(zip, centralStart, 4);
    le(zip, 0, 2);
    return zip.toByteArray();
  }

  /** The fields shared by the local and central headers, from "version needed" to extra length. */
  private static void entryHeader(ByteArrayOutputStream zip, long crc, int packedSize,
      int size, int nameLength) {
    le(zip, 20, 2); // version needed
    le(zip, 0, 2); // flags: 4K window, no literal tree
    le(zip, 6, 2); // method: implode
    le(zip, 0, 4); // time and date
    le(zip, crc, 4);
    le(zip, packedSize, 4);
    le(zip, size, 4);
    le(zip, nameLength, 2);
    le(zip, 0, 2); // extra length
  }

  private static void le(ByteArrayOutputStream out, long value, int width) {
    for (int i = 0; i < width; i++) {
      out.write(i < 8 ? (int) ((value >>> (8 * i)) & 0xFF) : 0);
    }
  }
}
