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
package org.apache.calcite.adapter.govdata.law;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The district and nature-of-suit codes of the Federal Judicial Center's civil Integrated Database,
 * as its "Civil Codebook 1988 Forward" lists them. District codes are mapped to the court codes the
 * Administrative Office prints in its tables ({@code NY,S}, {@code VT}).
 */
final class FjcCivilCodes {

  /** FJC district code, court code and circuit. */
  private static final String[][] DISTRICTS = {
      {"00", "ME", "1"},
      {"01", "MA", "1"},
      {"02", "NH", "1"},
      {"03", "RI", "1"},
      {"04", "PR", "1"},
      {"05", "CT", "2"},
      {"06", "NY,N", "2"},
      {"07", "NY,E", "2"},
      {"08", "NY,S", "2"},
      {"09", "NY,W", "2"},
      {"10", "VT", "2"},
      {"11", "DE", "3"},
      {"12", "NJ", "3"},
      {"13", "PA,E", "3"},
      {"14", "PA,M", "3"},
      {"15", "PA,W", "3"},
      {"16", "MD", "4"},
      {"17", "NC,E", "4"},
      {"18", "NC,M", "4"},
      {"19", "NC,W", "4"},
      {"20", "SC", "4"},
      {"22", "VA,E", "4"},
      {"23", "VA,W", "4"},
      {"24", "WV,N", "4"},
      {"25", "WV,S", "4"},
      {"26", "AL,N", "11"},
      {"27", "AL,M", "11"},
      {"28", "AL,S", "11"},
      {"29", "FL,N", "11"},
      {"3A", "FL,M", "11"},
      {"3C", "FL,S", "11"},
      {"3E", "GA,N", "11"},
      {"3G", "GA,M", "11"},
      {"3J", "GA,S", "11"},
      {"3L", "LA,E", "5"},
      {"3N", "LA,M", "5"},
      {"36", "LA,W", "5"},
      {"37", "MS,N", "5"},
      {"38", "MS,S", "5"},
      {"39", "TX,N", "5"},
      {"40", "TX,E", "5"},
      {"41", "TX,S", "5"},
      {"42", "TX,W", "5"},
      {"43", "KY,E", "6"},
      {"44", "KY,W", "6"},
      {"45", "MI,E", "6"},
      {"46", "MI,W", "6"},
      {"47", "OH,N", "6"},
      {"48", "OH,S", "6"},
      {"49", "TN,E", "6"},
      {"50", "TN,M", "6"},
      {"51", "TN,W", "6"},
      {"52", "IL,N", "7"},
      {"53", "IL,C", "7"},
      {"54", "IL,S", "7"},
      {"55", "IN,N", "7"},
      {"56", "IN,S", "7"},
      {"57", "WI,E", "7"},
      {"58", "WI,W", "7"},
      {"60", "AR,E", "8"},
      {"61", "AR,W", "8"},
      {"62", "IA,N", "8"},
      {"63", "IA,S", "8"},
      {"64", "MN", "8"},
      {"65", "MO,E", "8"},
      {"66", "MO,W", "8"},
      {"67", "NE", "8"},
      {"68", "ND", "8"},
      {"69", "SD", "8"},
      {"7-", "AK", "9"},
      {"70", "AZ", "9"},
      {"71", "CA,N", "9"},
      {"72", "CA,E", "9"},
      {"73", "CA,C", "9"},
      {"74", "CA,S", "9"},
      {"75", "HI", "9"},
      {"76", "ID", "9"},
      {"77", "MT", "9"},
      {"78", "NV", "9"},
      {"79", "OR", "9"},
      {"80", "WA,E", "9"},
      {"81", "WA,W", "9"},
      {"82", "CO", "10"},
      {"83", "KS", "10"},
      {"84", "NM", "10"},
      {"85", "OK,N", "10"},
      {"86", "OK,E", "10"},
      {"87", "OK,W", "10"},
      {"88", "UT", "10"},
      {"89", "WY", "10"},
      {"90", "DC", "DC"},
      {"91", "VI", "3"},
      {"93", "GU", "9"},
      {"94", "NMI", "9"},
  };

  private static final Map<String, Integer> DISTRICT_INDEX = districtIndexes();
  private static final Map<String, String> NATURE_OF_SUIT = natureOfSuitNames();

  private FjcCivilCodes() {
  }

  /** A judicial district. */
  static final class District {
    final String code;
    final String circuit;

    private District(String code, String circuit) {
      this.code = code;
      this.circuit = circuit;
    }

    /** The state or territory postal code. */
    String stateAbbr() {
      int comma = code.indexOf(',');
      String area = comma < 0 ? code : code.substring(0, comma);
      return "NMI".equals(area) ? "MP" : area;
    }
  }

  /**
   * The index of an FJC district code. Fails on an unlisted code, or when the record's circuit is
   * not the district's.
   */
  static int districtIndex(String fjcDistrict, String fjcCircuit, long line) throws IOException {
    Integer index = DISTRICT_INDEX.get(fjcDistrict);
    if (index == null) {
      throw new IOException("FJC IDB line " + line + ": unknown DISTRICT code '" + fjcDistrict
          + "'");
    }
    String circuit = DISTRICTS[index.intValue()][2];
    // The codebook numbers the District of Columbia circuit 0.
    if (!circuit.equals("0".equals(fjcCircuit) ? "DC" : fjcCircuit)) {
      throw new IOException("FJC IDB line " + line + ": DISTRICT '" + fjcDistrict
          + "' is in circuit " + circuit + ", record says '" + fjcCircuit + "'");
    }
    return index.intValue();
  }

  static District district(int index) {
    return new District(DISTRICTS[index][1], DISTRICTS[index][2]);
  }

  /**
   * The codebook's name for a nature-of-suit code, or null for a code it does not list (codes
   * retired before the codebook was written).
   */
  static String natureOfSuit(String code) {
    return NATURE_OF_SUIT.get(code);
  }

  private static Map<String, Integer> districtIndexes() {
    Map<String, Integer> m = new HashMap<String, Integer>();
    for (int i = 0; i < DISTRICTS.length; i++) {
      m.put(DISTRICTS[i][0], Integer.valueOf(i));
    }
    return Collections.unmodifiableMap(m);
  }

  private static Map<String, String> natureOfSuitNames() {
    Map<String, String> m = new HashMap<String, String>();
    m.put("110", "Insurance");
    m.put("120", "Marine Contract Actions");
    m.put("130", "Miller Act");
    m.put("140", "Negotiable Instruments");
    m.put("150", "Overpayments & Enforcement of Judgments");
    m.put("151", "Overpayments under the Medicare Act");
    m.put("152", "Recovery of Defaulted Student Loans");
    m.put("153", "Recovery of Overpayments of Vet Benefits");
    m.put("160", "Stockholder's Suits");
    m.put("190", "Other Contract Actions");
    m.put("195", "Contract Product Liability");
    m.put("196", "Franchise");
    m.put("210", "Land Condemnation");
    m.put("220", "Foreclosure");
    m.put("230", "Rent, Lease, Ejectment");
    m.put("240", "Torts to Land");
    m.put("245", "Real Property Product Liability");
    m.put("290", "Other Real Property Actions");
    m.put("310", "Airplane Personal Injury");
    m.put("315", "Airplane Product Liability");
    m.put("320", "Assault, Libel, and Slander");
    m.put("330", "Federal Employers' Liability");
    m.put("340", "Marine Personal Injury");
    m.put("345", "Marine Product Liability");
    m.put("350", "Motor Vehicle Personal Injury");
    m.put("355", "Motor Vehicle Product Liability");
    m.put("360", "Other Personal Injury");
    m.put("362", "Medical Malpractice");
    m.put("365", "Personal Injury - Product Liability");
    m.put("367", "Health Care / Pharma");
    m.put("368", "Asbestos Personal Injury - Prod.liab.");
    m.put("370", "Other Fraud");
    m.put("371", "Truth in Lending");
    m.put("375", "False Claims Act");
    m.put("376", "Qui Tam False Claims Act");
    m.put("380", "Other Personal Property Damage");
    m.put("385", "Property Damage - Product Liability");
    m.put("400", "State Reapportionment");
    m.put("410", "Antitrust");
    m.put("422", "Bankruptcy Appeals Rule 28 USC 158");
    m.put("423", "Bankruptcy Withdrawal 28 USC 157");
    m.put("430", "Banks and Banking");
    m.put("440", "Other Civil Rights");
    m.put("441", "Civil Rights Voting");
    m.put("442", "Civil Rights Employment");
    m.put("443", "Civil Rights Accommodations");
    m.put("445", "Americans with Disabilities Act - Employment");
    m.put("446", "Americans with Disabilities Act - Other");
    m.put("448", "Education");
    m.put("450", "Interstate Commerce");
    m.put("460", "Deportation");
    m.put("462", "Naturalization, Petition For Hearing of Denial");
    m.put("463", "Habeas Corpus - Alien Detainee");
    m.put("465", "Other Immigration Actions");
    m.put("470", "Civil (Rico)");
    m.put("480", "Consumer Credit");
    m.put("485", "Telephone Consumer Protection Act");
    m.put("490", "Cable/ Satellite TV");
    m.put("510", "Prisoner Petitions - Vacate Sentence");
    m.put("530", "Prisoner Petitions - Habeas Corpus");
    m.put("535", "Habeas Corpus - Death Penalty");
    m.put("540", "Prisoner Petitions - Mandamus and Other");
    m.put("550", "Prisoner - Civil Rights");
    m.put("555", "Prisoner - Prison Condition");
    m.put("560", "Civil Detainee");
    m.put("625", "Drug Related Seizure of Property");
    m.put("690", "Other Forfeiture and Penalty Suits");
    m.put("710", "Fair Labor Standards Act");
    m.put("720", "Labor Management Relations Act");
    m.put("740", "Railway Labor Act");
    m.put("751", "FMLA");
    m.put("790", "Other Labor Litigation");
    m.put("791", "Employee Retirement Income Security Act (ERISA)");
    m.put("820", "Copyright");
    m.put("830", "Patent");
    m.put("835", "Patent--Abbreviated New Drug Application");
    m.put("840", "Trademark");
    m.put("850", "Securities, Commodities, Exchange");
    m.put("861", "Social Security - HIA (1395 ff)");
    m.put("862", "Social Security - Black Lung (923)");
    m.put("863", "Social Security - DIWC/DIWW (405(g))");
    m.put("864", "Social Security - SSID Title XVI");
    m.put("865", "Social Security - RSI (405(g))");
    m.put("870", "Tax Suits");
    m.put("871", "IRS 3rd Party Suits 26 USC 7609 (U.S. plaintiff)");
    m.put("880", "Defend Trade Secrets Act");
    m.put("890", "Other Statutory Actions");
    m.put("891", "Agricultural Acts");
    m.put("893", "Environmental Matters");
    m.put("895", "Freedom of Information Act of 1974");
    m.put("896", "Arbitration");
    m.put("899", "APA Review/Appeal");
    m.put("950", "Constitutionality of State Statutes");
    return Collections.unmodifiableMap(m);
  }
}
