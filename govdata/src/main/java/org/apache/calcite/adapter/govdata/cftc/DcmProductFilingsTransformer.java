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
package org.apache.calcite.adapter.govdata.cftc;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transformer for one page of CFTC's "Industry Filings: Designated Contract Market Products"
 * list ({@code cftc.gov/IndustryOversight/IndustryFilings/TradingOrganizationProducts?page=N}).
 * The list has no bulk export; it is a paged HTML table (50 rows per page, newest first) with the
 * columns Organization, Product Name, Type, Status, Date, Category, Subcategory, Remarks,
 * Documents. Only rows whose Category is "Event" — event contracts listed or self-certified by
 * a designated contract market — are emitted. Every other category on the list (commodities,
 * rates, ...) is a different dataset and is dropped.
 *
 * <p>The filing id is taken from the row's detail link
 * ({@code .../TradingOrganizationProducts/70769}) and is the table's primary key. A page that has
 * no data table, or a table whose header does not match, is an error: the page layout changed.
 */
public class DcmProductFilingsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern FILING_ID = Pattern.compile("/TradingOrganizationProducts/(\\d+)");
  private static final Pattern US_DATE = Pattern.compile("(\\d{2})/(\\d{2})/(\\d{4})");

  @Override public String transform(String response, RequestContext context) {
    Document doc = Jsoup.parse(response);
    Element table = null;
    for (Element t : doc.select("table")) {
      Element head = t.select("tr").first();
      if (head != null && head.select("th").size() == 9
          && "Organization".equals(head.select("th").first().text().trim())) {
        table = t;
        break;
      }
    }
    if (table == null) {
      throw new IllegalStateException(
          "CFTC DCM product filings page has no Organization/Product Name table; layout changed");
    }
    ArrayNode result = MAPPER.createArrayNode();
    Elements rows = table.select("tr");
    for (int i = 1; i < rows.size(); i++) {
      Elements cells = rows.get(i).select("td");
      if (cells.size() != 9) {
        throw new IllegalStateException(
            "CFTC DCM product filings row has " + cells.size() + " cells, expected 9");
      }
      if (!"Event".equals(cells.get(5).text().trim())) {
        continue;
      }
      Element link = cells.get(8).selectFirst("a[href]");
      Matcher id = link == null ? null : FILING_ID.matcher(link.attr("href"));
      if (id == null || !id.find()) {
        throw new IllegalStateException(
            "CFTC DCM product filing row has no detail link: " + rows.get(i).text());
      }
      ObjectNode row = MAPPER.createObjectNode();
      row.put("filing_id", Long.parseLong(id.group(1)));
      row.put("organization", cells.get(0).text().trim());
      row.put("product_name", cells.get(1).text().trim());
      row.put("product_type", cells.get(2).text().trim());
      row.put("status", cells.get(3).text().trim());
      Matcher d = US_DATE.matcher(cells.get(4).text().trim());
      if (d.matches()) {
        row.put("filing_date", d.group(3) + "-" + d.group(1) + "-" + d.group(2));
      } else {
        row.putNull("filing_date");
      }
      row.put("category", cells.get(5).text().trim());
      row.put("subcategory", cells.get(6).text().trim());
      String remarks = cells.get(7).text().trim();
      if (remarks.isEmpty()) {
        row.putNull("remarks");
      } else {
        row.put("remarks", remarks);
      }
      String docs = cells.get(8).text().trim();
      row.put("document_count", docs.isEmpty() ? 0 : Integer.parseInt(docs));
      row.put("detail_url", "https://www.cftc.gov" + link.attr("href"));
      result.add(row);
    }
    return result.toString();
  }
}
