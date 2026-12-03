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
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.partition.PipelineTracker;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A conversion with no output retires a filing only when the run covered every table.
 */
@Tag("unit")
class SecEmptyConversionMarkerTest {

  private static final String ACCESSION = "0001612630-24-000006";
  private static final String KEY = "accession_number=" + ACCESSION + "__year=2024";

  /** A tracker that records the table name of every completion written to it. */
  private static PipelineTracker recordingTracker(final List<String> completions) {
    return (PipelineTracker) Proxy.newProxyInstance(PipelineTracker.class.getClassLoader(),
        new Class<?>[] {PipelineTracker.class}, new InvocationHandler() {
          @Override public Object invoke(Object proxy, Method method, Object[] args) {
            if ("markComplete".equals(method.getName())) {
              completions.add(args[0] + " " + args[1] + " " + args[2]);
            }
            return null;
          }
        });
  }

  @Test void unscopedEmptyConversionMarksNoXbrl() {
    List<String> completions = new ArrayList<String>();
    new SecFilingCache(recordingTracker(completions))
        .recordEmptyConversion("0001612630", ACCESSION, "10-Q", false);
    assertEquals(Collections.singletonList(KEY + " _no_xbrl staging"), completions);
  }

  @Test void tableScopedEmptyConversionLeavesTrackerUntouched() {
    List<String> completions = new ArrayList<String>();
    new SecFilingCache(recordingTracker(completions))
        .recordEmptyConversion("0001612630", ACCESSION, "10-Q", true);
    assertEquals(Collections.<String>emptyList(), completions);
  }
}
