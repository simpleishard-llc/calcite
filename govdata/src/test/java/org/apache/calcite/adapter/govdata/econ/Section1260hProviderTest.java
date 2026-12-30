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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class Section1260hProviderTest {

  private static final String LIST_TITLE = "Notice of Availability of Designation of Chinese "
      + "Military Companies";

  private static String pre(String body) {
    return "<html><body><pre>\n" + body + "</pre></body></html>";
  }

  /** 2026 layout: entity heading, then a rationale bullet; removals listed after. */
  @Test void parsesNameWithRationaleBulletsAndRemovals() {
    String text = pre(
        "SUPPLEMENTARY INFORMATION: Section 1260H of the Act provides that the list is\n"
        + "published annually.\n"
        + "    The Deputy Secretary of Defense has determined that the following entities \n"
        + "qualify for designation as ``Chinese military company'':\n"
        + "\n"
        + "360 Security Technology, Inc. (Qihoo 360)\n"
        + "\n"
        + "    <bullet> Qihoo 360 is directly affiliated with the Ministry of Industry \n"
        + "and Information Technology (MIIT) (Section 1260H(g)(2)(B)(i)(I)). Qihoo 360 is a \n"
        + "[[Page 35190]]\n"
        + "military civil fusion contributor.\n"
        + "\n"
        + "Zhejiang Dahua Technology Co., Ltd. (Dahua) (and Dahua subsidiary: \n"
        + "Chengdu Dahua Wisdom Information Technology Co., Ltd.)\n"
        + "    <bullet> Dahua is indirectly owned by SASAC.\n"
        + "    The Deputy Secretary of Defense has determined that the following previously \n"
        + "listed entities should be removed from the most recent list:\n"
        + "Anhui Sun Create Electronics Co., Ltd.\n"
        + "CNOOC China Limited (CNOOC China Ltd.)\n"
        + "    Reconsideration Process\n"
        + "    Dated: June 5, 2026.\n");
    List<Map<String, Object>> rows =
        Section1260hProvider.parseNotice(LIST_TITLE, "2026-11571", "2026-06-10", text);
    assertEquals(4, rows.size());
    assertEquals("LIST", rows.get(0).get("action"));
    assertEquals("360 Security Technology, Inc.", rows.get(0).get("entity_name"));
    assertEquals("Qihoo 360", rows.get(0).get("short_name"));
    assertEquals("Qihoo 360 is directly affiliated with the Ministry of Industry and "
        + "Information Technology (MIIT) (Section 1260H(g)(2)(B)(i)(I)). Qihoo 360 is a "
        + "military civil fusion contributor.", rows.get(0).get("rationale"));
    assertEquals("Zhejiang Dahua Technology Co., Ltd.", rows.get(1).get("entity_name"));
    assertEquals("Dahua", rows.get(1).get("short_name"));
    assertEquals("Chengdu Dahua Wisdom Information Technology Co., Ltd.",
        rows.get(1).get("listed_subsidiaries"));
    assertEquals("REMOVE", rows.get(2).get("action"));
    assertEquals("Anhui Sun Create Electronics Co., Ltd.", rows.get(2).get("entity_name"));
    assertNull(rows.get(2).get("short_name"));
    assertEquals("CNOOC China Limited", rows.get(3).get("entity_name"));
    assertEquals("CNOOC China Ltd.", rows.get(3).get("short_name"));
  }

  /** 2025 layout: bare names, wrapped lines, footnote, section marker, removal list. */
  @Test void parsesWrappedNamesAndFootnote() {
    String text = pre(
        "    The Deputy Secretary of Defense has determined that the following \n"
        + "entities qualify as ``Chinese military companies'' in accordance with Section \n"
        + "1260H \\1\\:\n"
        + "---------------------------------------------------------------------------\n"
        + "    \\1\\ Hesai Technology Co., Ltd. was previously identified as and \n"
        + "remains a Chinese military company.\n"
        + "---------------------------------------------------------------------------\n"
        + "360 Security Technology Inc. (Qihoo 360).\n"
        + "AVIC Airborne Systems Co., Ltd. (formerly China Avionics Systems Co., \n"
        + "Ltd.)\n"
        + "AVIC Aviation High-Technology Company Limited (AVIC Aviation Hi-\n"
        + "Tech)\n"
        + "    * Subsidiaries Listed with Parent Companies\n"
        + "    The Deputy Secretary of Defense has determined that the following \n"
        + "previously listed entities should be removed from the most recent list:\n"
        + "China Marine Information Electronics Company Limited (China Marine Info \n"
        + "Elec)\n"
        + "Reconsideration Process\n"
        + "    Entities that are included on the list may request reconsideration.\n");
    List<Map<String, Object>> rows =
        Section1260hProvider.parseNotice(LIST_TITLE, "2025-00070", "2025-01-07", text);
    assertEquals(4, rows.size());
    assertEquals("360 Security Technology Inc.", rows.get(0).get("entity_name"));
    assertEquals("AVIC Airborne Systems Co., Ltd. (formerly China Avionics Systems Co., Ltd.)",
        rows.get(1).get("entity_name"));
    assertNull(rows.get(1).get("short_name"));
    assertEquals("AVIC Aviation High-Technology Company Limited",
        rows.get(2).get("entity_name"));
    assertEquals("AVIC Aviation Hi-Tech", rows.get(2).get("short_name"));
    assertEquals("REMOVE", rows.get(3).get("action"));
    assertEquals("China Marine Information Electronics Company Limited",
        rows.get(3).get("entity_name"));
    assertEquals("China Marine Info Elec", rows.get(3).get("short_name"));
  }

  /** A page break can fall inside an open parenthesis and inside a sentence. */
  @Test void pageBreakInsideNameAndSentence() {
    String text = pre(
        "    The Deputy Secretary of Defense has determined that the following entity \n"
        + "qualifies as a ``Chinese military\n"
        + "[[Page 84548]]\n"
        + "company'' in accordance with section 1260H:\n"
        + "\n"
        + "Aviation Industry Corporation of China, Ltd. (AVIC) (and AVIC subsidiaries: \n"
        + "Align Aerospace LLC, AVIC Chengdu Aircraft Co., Ltd. (formerly Zhonghang \n"
        + "Electronic Measuring Instruments Company Limited (ZEMIC)), Jiangxi Hongdu \n"
        + "Aviation Industry Co., Ltd.\n"
        + "\n"
        + "[[Page 35190]]\n"
        + "\n"
        + "(Hongdu Aviation), and Shenyang Aircraft Design Institute)\n"
        + "\n"
        + "BGI Genomics Co., Ltd. (BGI)9\n"
        + "    Dated: October 21, 2024.\n");
    List<Map<String, Object>> rows = Section1260hProvider.parseNotice(LIST_TITLE, "X", "2026-06-10",
        text);
    assertEquals(2, rows.size());
    assertEquals("Aviation Industry Corporation of China, Ltd.", rows.get(0).get("entity_name"));
    assertEquals("AVIC", rows.get(0).get("short_name"));
    assertTrue(((String) rows.get(0).get("listed_subsidiaries")).startsWith("Align Aerospace LLC,"));
    assertTrue(((String) rows.get(0).get("listed_subsidiaries"))
        .endsWith("(Hongdu Aviation), and Shenyang Aircraft Design Institute"));
    assertEquals("BGI Genomics Co., Ltd.", rows.get(1).get("entity_name"));
    assertEquals("BGI", rows.get(1).get("short_name"));
  }

  @Test void splitsTwoNamesOnOneLine() {
    String text = pre(
        "    The Deputy Secretary of Defense has determined that the following \n"
        + "entities should be removed from the list based on current information:\n"
        + "IDG Capital Partners Co., Ltd., Advanced Micro-Fabrication Equipment \n"
        + "Inc. China.\n"
        + "[[Page 102869]]\n"
        + "    Dated: December 13, 2024.\n");
    List<Map<String, Object>> rows = Section1260hProvider.parseNotice(
        "Notice of Removal of Designated Chinese Military Companies", "2024-30018",
        "2024-12-18", text);
    assertEquals(2, rows.size());
    assertEquals("IDG Capital Partners Co., Ltd.", rows.get(0).get("entity_name"));
    assertEquals("Advanced Micro-Fabrication Equipment Inc. China",
        rows.get(1).get("entity_name"));
    assertEquals("REMOVE", rows.get(1).get("action"));
  }

  @Test void alsoKnownAsIsTheShortName() {
    String text = pre(
        "    The Deputy Secretary of Defense has determined that the following entities \n"
        + "qualify for designation:\n"
        + "Hesai Group (also known as Hesai Technology Co., Ltd.)\n"
        + "    <bullet> Hesai Group is directly affiliated with MIIT.\n"
        + "    Dated: June 5, 2026.\n");
    List<Map<String, Object>> rows =
        Section1260hProvider.parseNotice(LIST_TITLE, "2026-11571", "2026-06-10", text);
    assertEquals("Hesai Group", rows.get(0).get("entity_name"));
    assertEquals("Hesai Technology Co., Ltd.", rows.get(0).get("short_name"));
  }

  @Test void singularEntityIsAnAddition() {
    String text = pre(
        "    The Deputy Secretary of Defense has determined that the following entity \n"
        + "qualifies as a ``Chinese military company'' in accordance with section 1260H:\n"
        + "Hesai Technology Co., Ltd. (Hesai)\n"
        + "    Dated: October 24, 2024.\n");
    List<Map<String, Object>> rows = Section1260hProvider.parseNotice(
        "Notice of Designation of Chinese Military Company", "2024-25169", "2024-10-29", text);
    assertEquals(1, rows.size());
    assertEquals("ADD", rows.get(0).get("action"));
    assertEquals("Hesai", rows.get(0).get("short_name"));
  }

  @Test void noticeWithoutEntitiesFails() {
    String text = pre("    The Department is reprinting both notices in the correct order.\n"
        + "    Dated: October 24, 2024.\n");
    assertThrows(IllegalStateException.class, () -> Section1260hProvider.parseNotice(
        "Notice of Designation of Chinese Military Company", "2024-99999", "2024-10-29", text));
  }

  @Test void supplementalReprintIsNotParsed() {
    assertFalse(Section1260hProvider.isListNotice("Notice of Removal of Designated Chinese "
        + "Military Companies and Notice of Designation of Chinese Military Company; "
        + "Supplemental Notice"));
    assertTrue(Section1260hProvider.isListNotice(LIST_TITLE));
    assertFalse(Section1260hProvider.isListNotice("Notice of Action in Section 301 Investigation"));
  }

  private static Map<String, Object> row(String doc, String date, String action, String name) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("notice_document_number", doc);
    r.put("notice_publication_date", date);
    r.put("action", action);
    r.put("entity_name", name);
    return r;
  }

  /** Replay: full list resets, later removals apply, same-day removal precedes addition. */
  @Test void replayMarksCurrentMembership() {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    rows.add(row("A", "2024-04-02", "LIST", "Old Co., Ltd."));
    // Hesai: addition (document sorts first) and removal published the same day.
    rows.add(row("B", "2024-10-23", "ADD", "Hesai Technology Co., Ltd."));
    rows.add(row("C", "2024-10-23", "REMOVE", "Hesai Technology Co., Ltd."));
    rows.add(row("D", "2025-01-07", "LIST", "Kept Co., Ltd."));
    rows.add(row("D", "2025-01-07", "LIST", "Hesai Technology Co., Ltd."));
    rows.add(row("E", "2026-06-10", "LIST", "Kept Co., Ltd."));
    rows.add(row("E", "2026-06-10", "LIST", "Hesai Technology Co., Ltd."));
    rows.add(row("E", "2026-06-10", "LIST", "WuXi AppTec Co., Ltd."));
    rows.add(row("F", "2026-11-10", "REMOVE", "Wuxi Apptec Co Ltd"));
    Section1260hProvider.markCurrent(rows);
    assertFalse((Boolean) rows.get(0).get("currently_listed"));
    // Older rows of an entity still listed are not flagged; only its latest listing row is.
    assertFalse((Boolean) rows.get(1).get("currently_listed"));
    assertFalse((Boolean) rows.get(3).get("currently_listed"));
    assertFalse((Boolean) rows.get(4).get("currently_listed"));
    assertTrue((Boolean) rows.get(5).get("currently_listed"));
    assertTrue((Boolean) rows.get(6).get("currently_listed"));
    assertFalse((Boolean) rows.get(7).get("currently_listed"));
    assertFalse((Boolean) rows.get(8).get("currently_listed"));
  }
}
