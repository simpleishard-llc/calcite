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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OHSS Yearbook LPR Table 4, "Persons Obtaining Lawful Permanent Resident Status by State or
 * Territory of Residence", ten fiscal years.
 */
public class DhsLprByStateTransformer extends OhssLprYearbookTransformer {

  private static final Map<String, String> ABBR = new HashMap<>();

  static {
    String[] p = {
        "Alabama", "AL", "Alaska", "AK", "Arizona", "AZ", "Arkansas", "AR", "California", "CA",
        "Colorado", "CO", "Connecticut", "CT", "Delaware", "DE",
        "District of Columbia", "DC", "Florida", "FL",
        "Georgia", "GA", "Hawaii", "HI", "Idaho", "ID", "Illinois", "IL",
        "Indiana", "IN", "Iowa", "IA", "Kansas", "KS", "Kentucky", "KY", "Louisiana", "LA",
        "Maine", "ME", "Maryland", "MD", "Massachusetts", "MA", "Michigan", "MI",
        "Minnesota", "MN", "Mississippi", "MS", "Missouri", "MO", "Montana", "MT",
        "Nebraska", "NE", "Nevada", "NV", "New Hampshire", "NH", "New Jersey", "NJ",
        "New Mexico", "NM", "New York", "NY", "North Carolina", "NC", "North Dakota", "ND",
        "Ohio", "OH", "Oklahoma", "OK", "Oregon", "OR", "Pennsylvania", "PA",
        "Rhode Island", "RI", "South Carolina", "SC", "South Dakota", "SD", "Tennessee", "TN",
        "Texas", "TX", "Utah", "UT", "Vermont", "VT", "Virginia", "VA", "Washington", "WA",
        "West Virginia", "WV", "Wisconsin", "WI", "Wyoming", "WY",
        "Guam", "GU", "Puerto Rico", "PR"};
    for (int i = 0; i < p.length; i += 2) {
      ABBR.put(p[i], p[i + 1]);
    }
  }

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = sheet(workbook, "Table 4");
    int header = headerRow(sheet, "State or territory of residence");
    List<int[]> years = yearColumns(sheet, header);
    ArrayNode out = MAPPER.createArrayNode();
    for (int r = header + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : label(row.getCell(0));
      if (name == null) {
        continue;
      }
      // Footnotes follow the last row and carry no figures.
      if (!hasValues(row)) {
        break;
      }
      String abbr = ABBR.get(name);
      String level;
      if (abbr != null) {
        level = "state";
      } else if ("Total".equals(name)) {
        level = "total";
      } else if ("Other".equals(name)) {
        level = "other";
      } else if ("Unknown".equals(name)) {
        level = "unknown";
      } else {
        throw new IllegalStateException("Table 4: unrecognised state or territory '" + name + "'");
      }
      for (int[] year : years) {
        ObjectNode node = out.addObject();
        node.put("fiscal_year", year[0]);
        node.put("geo_level", level);
        node.put("state_name", name);
        node.put("state_abbr", abbr);
        put(node, "lpr_count", count(row, year[1]));
      }
    }
    return out;
  }
}
