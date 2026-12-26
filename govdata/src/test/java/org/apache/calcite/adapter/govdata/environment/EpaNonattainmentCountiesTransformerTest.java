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
package org.apache.calcite.adapter.govdata.environment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link EpaNonattainmentCountiesTransformer} on a hand-built dBASE file. */
@Tag("unit")
class EpaNonattainmentCountiesTransformerTest {

  private static final String[] NAMES = {"STATE", "ST_ABBR", "COUNTYNAME", "POLLUTANT",
      "REVOKED_NA", "AREA_NAME", "YR2005", "YR2006", "EFFEC_REDE", "NONATTAIN", "CLASS", "PART",
      "POPULATION", "FIPS_STATE", "FIPS_CNTY", "EXPORTDT"};
  private static final int[] LENS = {20, 2, 35, 23, 7, 85, 2, 2, 8, 3, 26, 1, 9, 2, 3, 8};

  private static byte[] dbf(String[]... records) throws Exception {
    int recLen = 1;
    for (int l : LENS) {
      recLen += l;
    }
    int headerLen = 32 + 32 * NAMES.length + 1;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] head = new byte[32];
    head[0] = 3;
    head[4] = (byte) records.length;
    head[8] = (byte) (headerLen & 0xFF);
    head[9] = (byte) (headerLen >> 8);
    head[10] = (byte) (recLen & 0xFF);
    head[11] = (byte) (recLen >> 8);
    out.write(head);
    for (int i = 0; i < NAMES.length; i++) {
      byte[] d = new byte[32];
      byte[] n = NAMES[i].getBytes(StandardCharsets.ISO_8859_1);
      System.arraycopy(n, 0, d, 0, n.length);
      d[11] = 'C';
      d[16] = (byte) LENS[i];
      out.write(d);
    }
    out.write(0x0D);
    for (String[] rec : records) {
      out.write(rec.length > NAMES.length ? '*' : ' ');
      for (int i = 0; i < NAMES.length; i++) {
        StringBuilder sb = new StringBuilder(rec[i]);
        while (sb.length() < LENS[i]) {
          sb.append(' ');
        }
        out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
      }
    }
    out.write(0x1A);
    return out.toByteArray();
  }

  private static final String[] ROW_A = {"ALABAMA", "AL", "Jackson County", "PM-2.5 (1997)", "",
      "Chattanooga, TN-GA-AL", "05", "06", "20141222", "", "Moderate", "P", "1760", "01", "071",
      "20261130"};
  private static final String[] ROW_B = {"ARIZONA", "AZ", "Pinal County", "Lead (2008)",
      "Revoked", "Hayden, AZ", "", "", "", "Yes", "", "W", "", "04", "021", "20261130"};

  @Test void parsesRecordsByFieldName() throws Exception {
    List<Map<String, String>> recs = EpaNonattainmentCountiesTransformer.parse(dbf(ROW_A, ROW_B));
    assertEquals(2, recs.size());
    assertEquals("Jackson County", recs.get(0).get("COUNTYNAME"));
    assertEquals("071", recs.get(0).get("FIPS_CNTY"));
  }

  @Test void buildsRows() throws Exception {
    List<Map<String, String>> recs = EpaNonattainmentCountiesTransformer.parse(dbf(ROW_A, ROW_B));
    JsonNode rows = new ObjectMapper().readTree(
        EpaNonattainmentCountiesTransformer.toJson(recs));
    JsonNode a = rows.get(0);
    assertEquals("01071", a.get("county_fips").asText());
    assertEquals("Moderate", a.get("classification").asText());
    assertFalse(a.get("currently_nonattainment").asBoolean());
    assertFalse(a.get("standard_revoked").asBoolean());
    assertFalse(a.get("whole_county").asBoolean());
    assertEquals(1760L, a.get("population").asLong());
    assertEquals("2014-12-22", a.get("effective_date").asText());
    assertEquals(2005, a.get("first_nonattainment_year").asInt());
    assertEquals(2006, a.get("last_nonattainment_year").asInt());
    JsonNode b = rows.get(1);
    assertEquals("04021", b.get("county_fips").asText());
    assertTrue(b.get("currently_nonattainment").asBoolean());
    assertTrue(b.get("standard_revoked").asBoolean());
    assertTrue(b.get("whole_county").asBoolean());
    assertTrue(b.get("classification").isNull());
    assertTrue(b.get("population").isNull());
    assertTrue(b.get("first_nonattainment_year").isNull());
  }

  @Test void rejectsUnknownPartCode() throws Exception {
    String[] bad = Arrays.copyOf(ROW_A, ROW_A.length);
    bad[11] = "X";
    List<Map<String, String>> recs = EpaNonattainmentCountiesTransformer.parse(dbf(bad));
    try {
      EpaNonattainmentCountiesTransformer.toJson(recs);
      throw new AssertionError("expected IllegalStateException");
    } catch (IllegalStateException expected) {
      assertTrue(expected.getMessage().contains("PART"));
    }
  }
}
