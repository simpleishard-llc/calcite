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
package org.apache.calcite.adapter.govdata.crime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * {@code cde_reta} declares no key: the Return A master file identifies a record only by the
 * 7-character ORI, which unrelated agencies share, so a declared key would let the planner treat
 * rows of different agencies as one.
 */
@Tag("unit")
class RetaConstraintsTest {

  @Test void cdeRetaDeclaresNoUniqueKey() throws IOException {
    Map<?, ?> reta;
    try (InputStream in =
        RetaConstraintsTest.class.getResourceAsStream("/crime/crime-schema.yaml")) {
      assertNotNull(in, "crime schema resource");
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(500);
      Map<?, ?> root = new Yaml(options).load(in);
      reta = (Map<?, ?>) ((Map<?, ?>) root.get("constraints")).get("cde_reta");
    }
    assertNotNull(reta, "cde_reta constraints");
    assertFalse(reta.containsKey("primaryKey"), "cde_reta primaryKey");
    assertFalse(reta.containsKey("uniqueKeys"), "cde_reta uniqueKeys");
  }
}
