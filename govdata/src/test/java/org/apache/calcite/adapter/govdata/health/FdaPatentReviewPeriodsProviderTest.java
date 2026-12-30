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
package org.apache.calcite.adapter.govdata.health;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Parsing of FDA regulatory-review-period notices, using text taken from real notices. */
@Tag("unit")
class FdaPatentReviewPeriodsProviderTest {

  private static final String TITLE = "Determination of Regulatory Review Period for Purposes of "
      + "Patent Extension; ";

  private static List<Map<String, Object>> parse(String title, String body) {
    return FdaPatentReviewPeriodsProvider.parseNotice("2016-28049", "2016-11-22", title, 2016,
        FdaPatentReviewPeriodsProvider.stripMarkup(body), "https://example.test/n.txt");
  }

  @Test void biologicWithPageBreakInsideSentence() {
    String body = "II. Determination of Regulatory Review Period\n"
        + "    FDA has determined that the applicable regulatory review period for \n"
        + "ANAVIP is 4,223 days. Of this time, 3,443 days occurred during the \n"
        + "testing\n[[Page 83847]]\n"
        + "phase of the regulatory review period, while 780 days occurred during \n"
        + "the approval phase. These periods of time were derived from the \n"
        + "following dates:\n"
        + "    1. The date an exemption under section 505(i) of the Federal Food, \n"
        + "Drug, and Cosmetic Act (21 U.S.C. 355(i)) became effective: October 15, \n"
        + "2003. FDA has verified the applicant's claim.\n"
        + "    2. The date the application was initially submitted with respect to \n"
        + "the human biological product under section 351 of the Public Health \n"
        + "Service Act (42 U.S.C. 262): March 18, 2013. FDA has verified that the \n"
        + "biologics license application (BLA) for ANAVIP (BLA 125488/0) was \n"
        + "initially submitted on March 18, 2013.\n"
        + "    3. The date the application was approved: May 6, 2015. FDA has \n"
        + "verified the applicant's claim that BLA 125488/0 was approved on May 6, \n"
        + "2015.\n";
    List<Map<String, Object>> rows = parse(TITLE + "ANAVIP", body);
    assertEquals(1, rows.size());
    Map<String, Object> r = rows.get(0);
    assertEquals("ANAVIP", r.get("product_name"));
    assertEquals(Integer.valueOf(4223), r.get("total_review_days"));
    assertEquals(Integer.valueOf(3443), r.get("testing_phase_days"));
    assertEquals(Integer.valueOf(780), r.get("approval_phase_days"));
    assertEquals("2003-10-15", r.get("ind_effective_date"));
    assertEquals("2013-03-18", r.get("submission_date"));
    assertEquals("2015-05-06", r.get("approval_date"));
    assertEquals("BLA", r.get("application_type"));
    assertEquals("BLA125488", r.get("application_number"));
    assertEquals("HUMAN_BIOLOGIC", r.get("product_type"));
    assertEquals("OK", r.get("parse_status"));
    assertEquals("DETERMINATION", r.get("notice_type"));
    assertEquals(Integer.valueOf(2016), r.get("year"));
  }

  @Test void drugWithoutInvestigationalApplicationHasNullStartDate() {
    String body = "FDA has determined that the applicable regulatory review period for XYZAL is "
        + "305 days. Of this time, 0 days occurred during the testing phase of the regulatory "
        + "review period, while 305 days occurred during the approval phase. These periods of "
        + "time were derived from the following dates: 1. The date an exemption under section "
        + "505(i) of the Federal Food, Drug, and Cosmetic Act (the FD&C Act) (21 U.S.C. 355(i)) "
        + "became effective: FDA has verified the applicant's claim that no investigational new "
        + "drug application was submitted. 2. The date the application was initially submitted "
        + "with respect to the human drug product under section 505(b) of the FD&C Act: July 25, "
        + "2006. The applicant claims July 24, 2006, as the date the new drug application (NDA) "
        + "for Xyzal (NDA 22-064) was initially submitted. 3. The date the application was "
        + "approved: May 25, 2007. FDA has verified that NDA 22-064 was approved on May 25, "
        + "2007.";
    Map<String, Object> r = parse(TITLE + "XYZAL", body).get(0);
    assertNull(r.get("ind_effective_date"));
    assertEquals(Integer.valueOf(0), r.get("testing_phase_days"));
    assertEquals("2006-07-25", r.get("submission_date"));
    assertEquals("2007-05-25", r.get("approval_date"));
    assertEquals("NDA022064", r.get("application_number"));
    assertEquals("HUMAN_DRUG", r.get("product_type"));
  }

  @Test void deviceKeepsPmaNumber() {
    String body = "FDA has determined that the applicable regulatory review period for Arctic "
        + "Front Cryocatheter System is 2,670 days. Of this time, 2,389 days occurred during "
        + "the testing phase of the regulatory review period, while 281 days occurred during the "
        + "approval phase. These periods of time were derived from the following dates: 1. The "
        + "date an exemption under section 520(g) of the Federal Food, Drug, and Cosmetic Act "
        + "(the FD&C Act) (21 U.S.C. 360j(g)) involving this device became effective: August "
        + "28, 2003. FDA has verified the claim. 2. The date an application was initially "
        + "submitted with respect to the device under section 515 of the Federal Food, Drug, "
        + "and Cosmetic Act (21 U.S.C. 360e): March 12, 2010. FDA has verified the premarket "
        + "approval application (PMA) for Arctic Front Cryocatheter System (PMA P100010) was "
        + "initially submitted March 12, 2010. 3. The date the application was approved: "
        + "December 17, 2010. FDA has verified that PMA P100010 was approved on December 17, "
        + "2010.";
    Map<String, Object> r = parse(TITLE + "Arctic Front Cryocatheter System", body).get(0);
    assertEquals("Arctic Front Cryocatheter System", r.get("product_name"));
    assertEquals("PMA", r.get("application_type"));
    assertEquals("P100010", r.get("application_number"));
    assertEquals("MEDICAL_DEVICE", r.get("product_type"));
    assertEquals("2003-08-28", r.get("ind_effective_date"));
  }

  @Test void correctionRestatesOnlyLengths() {
    String body = "FDA has determined that the applicable regulatory review period for BRINSUPRI "
        + "is 2,925 days. Of this time, 2,681 days occurred during the testing phase of the "
        + "regulatory review period, while 244 days occurred during the approval phase. FDA has "
        + "determined that the applicable regulatory review period for DAYVIGO is 3,116 days. "
        + "Of this time, 2,648 days occurred during the testing phase of the regulatory review "
        + "period, while 468 days occurred during the approval phase.";
    List<Map<String, Object>> rows = parse(TITLE + "Correction of Notices-BRINSUPRI; DAYVIGO",
        body);
    assertEquals(2, rows.size());
    assertEquals("CORRECTION", rows.get(0).get("notice_type"));
    assertEquals("BRINSUPRI", rows.get(0).get("product_name"));
    assertEquals(Integer.valueOf(2925), rows.get(0).get("total_review_days"));
    assertNull(rows.get(0).get("submission_date"));
    assertEquals("DAYVIGO", rows.get(1).get("product_name"));
    assertEquals(Integer.valueOf(468), rows.get(1).get("approval_phase_days"));
  }

  @Test void noticeWithoutDeterminationKeepsRowWithStatus() {
    List<Map<String, Object>> rows = parse(TITLE + "CYPHER", "A short notice with no dates.");
    assertEquals(1, rows.size());
    assertEquals("CYPHER", rows.get(0).get("product_name"));
    assertEquals("NO_DETERMINATION_TEXT", rows.get(0).get("parse_status"));
    assertNull(rows.get(0).get("total_review_days"));
  }

  @Test void summarySentenceNamingTheProductIsNotTakenAsTheProduct() {
    String body = "SUMMARY: The Food and Drug Administration has determined the regulatory review "
        + "period for AIMOVIG and is publishing this notice of that determination as required "
        + "by law. FDA has made the determination because of the submission of an application. "
        + "II. Determination of Regulatory Review Period FDA has determined that the applicable "
        + "regulatory review period for AIMOVIG is 2,000 days. Of this time, 1,500 days occurred "
        + "during the testing phase of the regulatory review period, while 500 days occurred "
        + "during the approval phase. 1. The date an exemption became effective: January 1, "
        + "2010. 2. The date the application was initially submitted with respect to the human "
        + "biological product under section 351: May 15, 2014 (BLA 761077). 3. The date the "
        + "application was approved: September 29, 2015.";
    Map<String, Object> r = parse(TITLE + "AIMOVIG", body).get(0);
    assertEquals("AIMOVIG", r.get("product_name"));
    assertEquals("OK", r.get("parse_status"));
  }
}
