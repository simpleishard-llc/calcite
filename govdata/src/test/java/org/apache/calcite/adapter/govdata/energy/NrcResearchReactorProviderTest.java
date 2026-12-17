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
package org.apache.calcite.adapter.govdata.energy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link NrcResearchReactorProvider} parsing, on pages captured from nrc.gov. */
@Tag("unit")
class NrcResearchReactorProviderTest {

  private static final String BASE = "https://www.nrc.gov/facilities-safety/facility-finder/nonpower";

  /** Page of Oregon State University, which labels the number "License Number". */
  private static final String OSU =
      "<html><body><article> <div> <div class=\"field field--name-body field--type-text-with-summary field--label-hidden field__item\"><div class=\"nrc-table-scroll\"><table class=\"table\" summary=\"Oregon State University Information\"> <tbody><tr> <td rowspan=\"7\"><img src=\"/sites/default/files/doc_library/cdn/legacy/images/info-finder/nonpower/oregan-state-university.jpg\" alt=\"Photograph of Oregon State University Research &amp; Test Facility\"></td> <td><strong>Location:</strong></td> <td>Corvallis, OR</td> </tr> <tr> <td><strong>License Number:</strong></td> <td>R-106</td> </tr> <tr> <td><strong>Docket Number:</strong></td> <td>05000243</td> </tr> <tr> <td><strong>Operating License Issued:</strong></td> <td>03/07/1967</td> </tr> <tr> <td>&nbsp;</td> <td>&nbsp;</td> </tr> <tr> <td><strong>Reactor Type:</strong></td> <td>TRIGA Mark II</td> </tr> <tr> <td><strong>Power Level (kW):</strong></td> <td>1,100</td> </tr> </tbody></table></article></body></html>";

  /** Page of MIT, which labels the number "Licensee Number" and has a comma in the power. */
  private static final String MIT =
      "<html><body><article> <div> <div class=\"field field--name-body field--type-text-with-summary field--label-hidden field__item\"><div class=\"nrc-table-scroll\"><table summary=\"Massachusetts Institute of Technology Information\"> <tbody> <tr> <td rowspan=\"7\" scope=\"row\"><img alt=\"Photograph of Research &amp; Test Facility\" src=\"/sites/default/files/doc_library/cdn/legacy/info-finder/nonpower/nonpower-facility-2.jpg\"></td> <td><strong>Location:</strong></td> <td>Cambridge, MA</td> </tr> <tr> <td scope=\"row\"><strong>Licensee Number:</strong></td> <td>R-37</td> </tr> <tr> <td scope=\"row\"><strong>Docket Number:</strong></td> <td>05000020</td> </tr> <tr> <td scope=\"row\"><strong>Operating License Issued:</strong></td> <td>06/09/1958</td> </tr> <tr> <td scope=\"row\">&nbsp;</td> <td>&nbsp;</td> </tr> <tr> <td scope=\"row\"><strong>Reactor Type:</strong></td> <td>HWR Reflected</td> </tr> <tr> <td scope=\"row\"><strong>Power Level (kW):</strong></td> <td>6,000</td> </tr> </tbody> </table></article></body></html>";

  private static final String INDEX = "<html><body><h2 id=\"other\">Other</h2>"
      + "<table><tr><td><a href=\"/x/not-me\">Not me</a></td></tr></table>"
      + "<h2 id=\"research-test\">Research and Test Reactors</h2>"
      + "<div><table><tbody><tr><th>Name</th></tr>"
      + "<tr><td><a href=\"/facilities-safety/facility-finder/nonpower/osu-or-triga\">"
      + "Oregon State University</a></td></tr>"
      + "<tr><td><a href=\"/facilities-safety/facility-finder/nonpower/tamu-tx-agn\">"
      + "Texas A&amp;M University\u2014AGN-201M #106</a></td></tr></tbody></table></div>"
      + "<h2 id=\"medical\">Medical</h2><table><tr><td><a href=\"/y/shine\">SHINE</a></td></tr>"
      + "</table></body></html>";

  @Test void parsesLicenseNumberLabel() throws IOException {
    Map<String, Object> row = NrcResearchReactorProvider.parseFacility(OSU,
        "Oregon State University", BASE + "/osu-or-triga");
    assertEquals("osu-or-triga", row.get("facility_slug"));
    assertEquals("Corvallis", row.get("city"));
    assertEquals("OR", row.get("state_abbr"));
    assertEquals("R-106", row.get("license_number"));
    assertEquals("05000243", row.get("docket_number"));
    assertEquals("1967-03-07", row.get("operating_license_issued"));
    assertEquals("TRIGA Mark II", row.get("reactor_type"));
    assertEquals(Double.valueOf(1100.0), row.get("power_level_kw"));
  }

  @Test void parsesLabelsWrappedInParagraphs() throws IOException {
    String page = "<html><body><article><table class=\"table\"><tbody>"
        + "<tr><td rowspan=\"7\"><p><img alt=\"x\" src=\"/i.jpg\"></p></td>"
        + "<td><p><strong>Location:</strong></p></td><td><p>Austin, TX</p></td></tr>"
        + "<tr><td><p><strong>License Number:</strong></p></td><td><p>R-129</p></td></tr>"
        + "<tr><td><p><strong>Docket Number:</strong></p></td><td><p>05000602</p></td></tr>"
        + "<tr><td><p><strong>Operating License Issued:</strong></p></td>"
        + "<td><p>01/17/1992</p></td></tr><tr><td>&nbsp;</td><td>&nbsp;</td></tr>"
        + "<tr><td><p><strong>Reactor Type:</strong></p></td><td><p>TRIGA Mark II</p></td></tr>"
        + "<tr><td><p><strong>Power Level (kW):</strong></p></td><td><p>1,100</p></td></tr>"
        + "</tbody></table></article></body></html>";
    Map<String, Object> row = NrcResearchReactorProvider.parseFacility(page,
        "University of Texas", BASE + "/utx-tx-triga");
    assertEquals("R-129", row.get("license_number"));
    assertEquals("TX", row.get("state_abbr"));
    assertEquals(Double.valueOf(1100.0), row.get("power_level_kw"));
  }

  @Test void parsesLicenseeNumberLabel() throws IOException {
    Map<String, Object> row = NrcResearchReactorProvider.parseFacility(MIT,
        "Massachusetts Institute of Technology", BASE + "/mit-ma-hwr-reflected");
    assertEquals("R-37", row.get("license_number"));
    assertEquals(Double.valueOf(6000.0), row.get("power_level_kw"));
  }

  @Test void indexListsOnlyTheResearchSection() throws IOException {
    List<String[]> links = NrcResearchReactorProvider.parseIndex(INDEX, BASE);
    assertEquals(2, links.size());
    assertEquals("https://www.nrc.gov/facilities-safety/facility-finder/nonpower/osu-or-triga",
        links.get(0)[1]);
    assertEquals("Texas A&M University\u2014AGN-201M #106", links.get(1)[0]);
  }

  @Test void missingFieldFailsTheLoad() {
    String broken = OSU.replace("Docket Number:", "Docket No:");
    assertThrows(IOException.class, () -> NrcResearchReactorProvider.parseFacility(broken,
        "Oregon State University", BASE + "/osu-or-triga"));
  }

  @Test void indexWithoutTheSectionFailsTheLoad() {
    assertThrows(IOException.class,
        () -> NrcResearchReactorProvider.parseIndex("<html><body></body></html>", BASE));
  }
}
