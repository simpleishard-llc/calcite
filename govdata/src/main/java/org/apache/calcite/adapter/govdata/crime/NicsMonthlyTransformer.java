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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FBI "NICS Firearm Background Checks: Month/Year" PDF: one row per month with the national
 * number of firearm background checks, November 1998 to the latest published month. The PDF is
 * two tables (1998-2019 and 2020 to date); every year row's twelve months must add up to the
 * printed grand total or the parse fails.
 */
public class NicsMonthlyTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern YEAR_ROW = Pattern.compile("^(\\d{4})((?: [\\d,]+)+)\\s*$");

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try (PDDocument pdf = PDDocument.load(IceSources.download(url))) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      return parse(stripper.getText(pdf));
    } catch (IOException e) {
      throw new RuntimeException("NICS month/year: failed to read " + url, e);
    }
  }

  static String parse(String text) {
    ArrayNode out = MAPPER.createArrayNode();
    Set<Integer> seen = new HashSet<>();
    for (String line : text.split("\\r?\\n")) {
      Matcher m = YEAR_ROW.matcher(line.trim());
      if (!m.matches()) {
        continue;
      }
      int year = Integer.parseInt(m.group(1));
      String[] cells = m.group(2).trim().split(" ");
      int months = cells.length - 1;
      if (months < 1 || months > 12) {
        throw new IllegalStateException("NICS month/year " + year + ": " + cells.length
            + " cells in '" + line + "'");
      }
      if (!seen.add(year)) {
        throw new IllegalStateException("NICS month/year: year " + year + " listed twice");
      }
      long sum = 0;
      for (int i = 0; i < months; i++) {
        long checks = Long.parseLong(cells[i].replace(",", ""));
        sum += checks;
        // The program began on 30 November 1998; the printed zeros before it are not data.
        if (year == 1998 && i < 10) {
          continue;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("year", year);
        node.put("month", i + 1);
        node.put("checks", checks);
        out.add(node);
      }
      long printed = Long.parseLong(cells[months].replace(",", ""));
      if (sum != printed) {
        throw new IllegalStateException("NICS month/year " + year + ": months add up to " + sum
            + " but the grand total is " + printed);
      }
    }
    if (!seen.contains(1998) || !seen.contains(2019)) {
      throw new IllegalStateException("NICS month/year: expected both tables, got years " + seen);
    }
    return out.toString();
  }
}
