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
package org.apache.calcite.adapter.file.duckdb;

import org.apache.calcite.adapter.file.BaseFileTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Integer division pushed to DuckDB truncates, as it does in Calcite and PostgreSQL. */
@Tag("unit")
public class DuckDBIntegerDivisionTest extends BaseFileTest {
  private File modelFile;

  @BeforeEach
  public void setUp() throws Exception {
    File dir = new File(System.getProperty("java.io.tmpdir"),
        "duckdb-intdiv-test-" + System.nanoTime());
    dir.mkdirs();
    dir.deleteOnExit();
    File csv = new File(dir, "periods.csv");
    try (FileWriter w = new FileWriter(csv)) {
      w.write("period,n\nM01,1\nM02,2\nM03,3\nM04,4\nM05,5\nM12,12\n");
    }
    modelFile = new File(dir, "model.json");
    String path = dir.getAbsolutePath().replace("\\", "\\\\");
    try (FileWriter w = new FileWriter(modelFile)) {
      w.write("{\"version\":\"1.0\",\"defaultSchema\":\"TEST\",\"schemas\":[{"
          + "\"name\":\"TEST\",\"type\":\"custom\","
          + "\"factory\":\"org.apache.calcite.adapter.file.FileSchemaFactory\","
          + "\"operand\":{\"baseDirectory\":\"" + path + "\",\"directory\":\"" + path + "\","
          + "\"ephemeralCache\":true,\"executionEngine\":\"DUCKDB\"}}]}");
    }
  }

  @Test public void quarterBucketingGroupsIntoIntegerQuarters() throws Exception {
    String sql = "SELECT (CAST(SUBSTRING(\"period\", 2, 2) AS INTEGER) + 2) / 3 AS q, COUNT(*) AS c "
        + "FROM \"TEST\".\"periods\" GROUP BY (CAST(SUBSTRING(\"period\", 2, 2) AS INTEGER) + 2) / 3 "
        + "ORDER BY 1";
    try (Connection c = DriverManager.getConnection("jdbc:calcite:model=" + modelFile);
         Statement st = c.createStatement();
         ResultSet rs = st.executeQuery(sql)) {
      int[][] expected = {{1, 3}, {2, 2}, {4, 1}};
      for (int[] e : expected) {
        assertTrue(rs.next());
        assertEquals(e[0], rs.getInt("q"));
        assertEquals(e[1], rs.getInt("c"));
      }
      assertTrue(!rs.next());
    }
  }

  @Test public void divisionInWhereTruncates() throws Exception {
    String sql = "SELECT COUNT(*) AS c FROM \"TEST\".\"periods\" WHERE \"n\" / 2 = 2";
    try (Connection c = DriverManager.getConnection("jdbc:calcite:model=" + modelFile);
         Statement st = c.createStatement();
         ResultSet rs = st.executeQuery(sql)) {
      assertTrue(rs.next());
      assertEquals(2, rs.getInt("c")); // n=4 and n=5
    }
  }
}
