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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class CommerceControlListProviderTest {

  private static List<Map<String, Object>> parse(String body) throws IOException {
    String xml = "<DIV9><HEAD>Supplement No. 1</HEAD>" + body + "</DIV9>";
    return CommerceControlListProvider.parse(
        new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), "2026-11-20", 1);
  }

  private static final String CATEGORY = "<HD1>Category 3—Electronics\n</HD1>"
      + "<HD1>A. “End Items”\n</HD1>";

  @Test void splitsAnEntryIntoItsSections() throws IOException {
    List<Map<String, Object>> rows = parse(CATEGORY
        + "<FP-2><B>3A090 Integrated circuits as follows.</B>\n</FP-2>"
        + "<FP-1><E T=\"04\">License Requirements</E>\n</FP-1>"
        + "<FP-1><I>Reason for Control:</I> RS, AT\n</FP-1>"
        + "<DIV><DIV><TABLE><THEAD><TR><TH>Control(s)</TH><TH>Country chart</TH></TR></THEAD>"
        + "<TBODY><TR><TD>RS applies to entire entry</TD>\n<TD>RS Column 1.</TD></TR>"
        + "<TR><TD>AT applies to entire entry</TD>\n<TD>AT Column 1.</TD></TR></TBODY>"
        + "</TABLE></DIV></DIV>"
        + "<FP-1><E T=\"05\">List Based License Exceptions (See Part 740)</E>\n</FP-1>"
        + "<FP-1><I>LVS:</I> N/A\n</FP-1>"
        + "<HD1>Special Conditions for Strategic Trade Authorization (STA)\n</HD1>"
        + "<FP-1><I>STA:</I> Not available.\n</FP-1>"
        + "<FP-1><E T=\"04\">List of Items Controlled</E>\n</FP-1>"
        + "<FP-1><I>Related Controls:</I> See 3D001.\n</FP-1>"
        + "<FP-1><I>Related Definitions:</I> N/A\n</FP-1>"
        + "<FP><I>Items:</I>\n</FP>"
        + "<P>a. First item.</P>"
        + "<HD2>Cameras</HD2>"
        + "<NOTE><HED><I>Note:</I></HED><P>About a.</P></NOTE>"
        + "<FP-2>EAR99 Items subject to the EAR</FP-2>"
        + "<P>Outside any entry.</P>");
    assertEquals(1, rows.size());
    Map<String, Object> r = rows.get(0);
    assertEquals("3A090", r.get("eccn"));
    assertEquals(3, r.get("category_number"));
    assertEquals("Electronics", r.get("category_name"));
    assertEquals("A", r.get("product_group"));
    assertEquals("Integrated circuits as follows.", r.get("heading"));
    assertEquals("RS, AT", r.get("reason_for_control"));
    assertEquals("RS applies to entire entry: RS Column 1. | "
        + "AT applies to entire entry: AT Column 1.", r.get("country_chart_controls"));
    assertEquals("Special Conditions for Strategic Trade Authorization (STA)",
        ((String) r.get("license_exceptions")).split("\n")[1]);
    assertEquals("See 3D001.", r.get("related_controls"));
    assertEquals("N/A", r.get("related_definitions"));
    assertEquals("a. First item.\nCameras\nNote: About a.", r.get("items_controlled"));
    assertTrue(!((String) r.get("full_text")).contains("Outside any entry"));
    assertEquals("2026-11-20", r.get("last_amended_date"));
  }

  @Test void takesBoldHeadingsPublishedAsBodyParagraphsAndPartNames() throws IOException {
    List<Map<String, Object>> rows = parse("<HD1>Category 5—Telecommunications\n</HD1>"
        + "<HD1>Part 2—“Information Security”\n</HD1>"
        + "<FP-1><B>5D001 “Software” as follows.</B>\n</FP-1>");
    assertEquals("Telecommunications: “Information Security”",
        rows.get(0).get("category_name"));
    assertNull(rows.get(0).get("reason_for_control"));
    assertNull(rows.get(0).get("items_controlled"));
  }

  @Test void findsItemsWhereTheLabelIsPlainOrAbsent() throws IOException {
    List<Map<String, Object>> rows = parse(CATEGORY
        + "<FP-2><B>3A001 Plain labels.</B></FP-2>"
        + "<FP-1><E T=\"04\">List of Items Controlled</E></FP-1>"
        + "<P><I>Related Controls:</I> None.</P><P><I>Items:</I></P><P>a. One.</P>"
        + "<FP-2><B>3A002 No label.</B></FP-2>"
        + "<FP-1><E T=\"04\">List of Items Controlled</E></FP-1>"
        + "<FP-1><I>Related Controls:</I> None.</FP-1><P>a. Two.</P><P>b. Three.</P>"
        + "<FP-2><B>3A003 Run on.</B></FP-2>"
        + "<FP-1><E T=\"04\">List of Items Controlled</E> a. Four.</FP-1>");
    assertEquals("None.", rows.get(0).get("related_controls"));
    assertEquals("a. One.", rows.get(0).get("items_controlled"));
    assertEquals("None.", rows.get(1).get("related_controls"));
    assertEquals("a. Two.\nb. Three.", rows.get(1).get("items_controlled"));
    assertEquals("a. Four.", rows.get(2).get("items_controlled"));
  }

  @Test void failsOnAnUnknownHeadingOrARepeatedNumber() {
    assertThrows(IOException.class, () -> parse(CATEGORY + "<HD1>Something new\n</HD1>"));
    assertThrows(IOException.class, () -> parse(CATEGORY
        + "<FP-2><B>3A001 One.</B></FP-2><FP-2><B>3A001 Two.</B></FP-2>"));
    assertThrows(IOException.class, () -> parse(CATEGORY));
  }
}
