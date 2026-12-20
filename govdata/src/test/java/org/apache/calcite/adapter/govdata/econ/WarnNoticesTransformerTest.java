/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 */
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class WarnNoticesTransformerTest {
  private static final String HEADER = "Company,\"Notice Date\",\"Impact Date\","
      + "\"Employees Affected\",Location,\"Contact Person\",\"Notice Type\","
      + "\"Collective Bargaining Unit\"\n";

  @Test void parsesWellmoreRow() {
    String csv = HEADER
        + "\"Wellmore Energy Company LLC\",12/15/2026,02/13/2027,23,\"Buchanan County VA\","
        + "\"Paul Konstanty\",Closure,\n";
    String json = new WarnNoticesTransformer().transform(csv, null);
    assertTrue(json.contains("\"company\":\"Wellmore Energy Company LLC\""), json);
    assertTrue(json.contains("\"notice_date\":\"2026-12-15\""), json);
    assertTrue(json.contains("\"impact_date\":\"2027-02-13\""), json);
    assertTrue(json.contains("\"employees_affected\":23"), json);
    assertTrue(json.contains("\"location\":\"Buchanan County VA\""), json);
    assertTrue(json.contains("\"notice_type\":\"Closure\""), json);
    assertTrue(!json.contains("Konstanty"), json);
  }

  @Test void splitsConcatenatedNoticeTypes() {
    assertEquals("Closure;Permanent Reduction", WarnNoticesTransformer.noticeType("ClosurePermanent Reduction"));
    assertEquals("Layoff;Permanent Reduction", WarnNoticesTransformer.noticeType("LayoffPermanent Reduction"));
    assertEquals(null, WarnNoticesTransformer.noticeType(""));
  }

  @Test void quotedCommaAndNewlineStayInOneField() {
    String csv = HEADER + "\"Acme, Inc.\",1/2/2025,,5,\"Line1\nLine2 VA\",x,Layoff,\n";
    String json = new WarnNoticesTransformer().transform(csv, null);
    assertTrue(json.contains("\"company\":\"Acme, Inc.\""), json);
    assertTrue(json.contains("\"notice_date\":\"2025-01-02\""), json);
    assertTrue(json.contains("\"impact_date\":null"), json);
  }

  @Test void changedHeaderFails() {
    assertThrows(IllegalStateException.class, () -> new WarnNoticesTransformer()
        .transform("Employer,Date\nA,1/1/2025\n", null));
  }

  @Test void badDateAndUnknownTypeFail() {
    assertThrows(IllegalStateException.class, () -> new WarnNoticesTransformer()
        .transform(HEADER + "A,2025-01-01,,5,X VA,c,Layoff,\n", null));
    assertThrows(IllegalStateException.class, () -> WarnNoticesTransformer.noticeType("Strike"));
  }
}
