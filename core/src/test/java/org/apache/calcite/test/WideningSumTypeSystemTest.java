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
package org.apache.calcite.test;

import org.apache.calcite.config.CalciteConnectionProperty;

import org.junit.jupiter.api.Test;

/** Tests {@link org.apache.calcite.rel.type.WideningSumTypeSystem}. */
class WideningSumTypeSystemTest {
  private static CalciteAssert.AssertThat widening() {
    return CalciteAssert.that()
        .with(CalciteConnectionProperty.TYPE_SYSTEM,
            "org.apache.calcite.rel.type.WideningSumTypeSystem#INSTANCE");
  }

  @Test void testSumOfIntegerBeyondIntegerRange() {
    widening()
        .query("select sum(x) as s from (values 2000000000, 2000000000) as t(x)")
        .returns("S=4000000000\n");
  }

  @Test void testGroupedAndWindowedSum() {
    widening()
        .query("select g, sum(x) as s\n"
            + "from (values (1, 2000000000), (1, 2000000000)) as t(g, x)\n"
            + "group by rollup(g)")
        .returnsUnordered("G=1; S=4000000000", "G=null; S=4000000000");
    widening()
        .query("select sum(x) over () as s\n"
            + "from (values 2000000000, 2000000000) as t(x)")
        .returns("S=4000000000\nS=4000000000\n");
  }

  @Test void testAverageDoesNotWrap() {
    widening()
        .query("select avg(x) as a from (values 2000000000, 2000000000) as t(x)")
        .returns("A=2000000000\n");
  }

  @Test void testSumOfSmallintBeyondSmallintRange() {
    widening()
        .query("select sum(cast(x as smallint)) as s from (values 30000, 30000) as t(x)")
        .returns("S=60000\n");
  }

  @Test void testWindowedAverageDoesNotWrap() {
    widening()
        .query("select avg(x) over () as a\n"
            + "from (values 2000000000, 2000000000) as t(x)")
        .returns("A=2000000000\nA=2000000000\n");
  }

  @Test void testStandardDeviationOfLargeIntegers() {
    widening()
        .query("select stddev_pop(x) as s\n"
            + "from (values 2000000000, 1000000000) as t(x)")
        .returns("S=500000000\n");
    widening()
        .query("select stddev_pop(x) over () as s\n"
            + "from (values 2000000000, 1000000000) as t(x)")
        .returns("S=500000000\nS=500000000\n");
  }

  @Test void testVarianceAndCovarianceWithLargeSums() {
    // sum(x * x) exceeds the 32-bit range although each result fits in it
    final String values = "from (values (100000, 100000), (100004, 100004)) as t(x, y)";
    widening()
        .query("select var_pop(x) as v, covar_pop(x, y) as c, regr_sxx(x, y) as r\n"
            + values)
        .returns("V=4; C=4; R=8\n");
  }
}
