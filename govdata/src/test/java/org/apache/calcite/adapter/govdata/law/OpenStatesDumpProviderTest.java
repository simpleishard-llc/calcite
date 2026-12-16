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

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link OpenStatesDumpProvider} over small hand-written COPY files. */
@Tag("unit")
public class OpenStatesDumpProviderTest {

  private static final String IN = "ocd-jurisdiction/country:us/state:in/government";
  private static final String US = "ocd-jurisdiction/country:us/government";

  @TempDir static File directory;

  @BeforeAll static void staging() {
    System.setProperty("calcite.file.staging.directory", directory.getAbsolutePath());
  }

  private static OpenStatesDump.Table copy(String name, String columns, String... rows)
      throws IOException {
    File file = new File(directory, name + ".copy");
    StringBuilder body = new StringBuilder();
    for (String row : rows) {
      body.append(row.replace("|", "\t")).append('\n');
    }
    Files.write(file.toPath(), body.toString().getBytes(StandardCharsets.UTF_8));
    return new OpenStatesDump.Table(file, Arrays.asList(columns.split(",")));
  }

  private static Map<String, OpenStatesDump.Table> dump() throws IOException {
    Map<String, OpenStatesDump.Table> t = new LinkedHashMap<String, OpenStatesDump.Table>();
    t.put("opencivicdata_jurisdiction", copy("j", "id", IN, US));
    t.put("opencivicdata_legislativesession",
        copy("s", "id,identifier,name,start_date,jurisdiction_id",
            "s25|2025|2025 Session|2025-01-08|" + IN,
            "s17|2017|2017 Session|2017-01-03|" + IN,
            "c119|119|119th Congress|2025-01-03|" + US));
    t.put("opencivicdata_bill",
        copy("b", "id,identifier,title,classification,subject,from_organization_id,"
                + "legislative_session_id,first_action_date,latest_action_date,"
                + "latest_action_description,latest_passage_date",
            "b1|HB 1004|Hospital\\tprices|{bill}|{\"Health, public\",Insurance}|low|s25|"
                + "2025-01-08T00:00:00+00:00|2025-05-01|Signed|",
            "old|HB 1|Old|{bill}|{}|low|s17|2017-01-03|2017-02-01||",
            "fed|HR 1|Federal|{bill}|{}|\\N|c119|2025-01-03|2025-01-03||"));
    t.put("opencivicdata_organization",
        copy("o", "id,name,classification", "low|House|lower", "up|Senate|upper"));
    t.put("opencivicdata_voteevent",
        copy("v", "id,motion_text,motion_classification,start_date,result,bill_id,"
                + "organization_id",
            "v1|Third reading|{passage}|2025-02-01|pass|b1|low",
            "v2|Federal|{}|2025-02-01|pass|fed|low"));
    t.put("opencivicdata_votecount",
        copy("c", "id,option,value,vote_event_id",
            "c1|yes|67|v1", "c2|no|23|v1", "c3|absent|4|v1", "c4|excused|1|v1"));
    t.put("opencivicdata_personvote",
        copy("pv", "id,option,voter_name,vote_event_id,voter_id",
            "pv1|yes|Smith|v1|p1", "pv2|no|Jones|v1|\\N"));
    t.put("opencivicdata_person", copy("p", "id,primary_party", "p1|Republican"));
    t.put("opencivicdata_billsponsorship",
        copy("sp", "id,name,entity_type,primary,classification,bill_id,person_id",
            "sp1|Smith|person|t|author|b1|p1", "sp2|Federal|person|t|sponsor|fed|\\N"));
    return t;
  }

  private static List<Map<String, Object>> rows(String table) throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    Iterator<Map<String, Object>> it = OpenStatesDumpProvider.query(table, dump());
    while (it.hasNext()) {
      out.add(it.next());
    }
    return out;
  }

  @Test void billsKeepStateSessionsFrom2019AndDropCongress() throws IOException {
    List<Map<String, Object>> bills = rows("state_bills");
    assertEquals(1, bills.size());
    Map<String, Object> b = bills.get(0);
    assertEquals(Integer.valueOf(2025), b.get("year"));
    assertEquals("IN", b.get("state_postal"));
    assertEquals("18", b.get("state_fips"));
    assertEquals("Hospital\tprices", b.get("title"));
    assertEquals("Health, public; Insurance", b.get("subjects"));
    assertEquals("2025-01-08", b.get("first_action_date"));
    assertEquals("lower", b.get("chamber"));
    assertNull(b.get("latest_passage_date"));
  }

  @Test void rollCallCountsSplitYesNoOther() throws IOException {
    List<Map<String, Object>> votes = rows("state_roll_call_votes");
    assertEquals(1, votes.size());
    assertEquals(Integer.valueOf(67), votes.get(0).get("yes_count"));
    assertEquals(Integer.valueOf(23), votes.get(0).get("no_count"));
    assertEquals(Integer.valueOf(5), votes.get(0).get("other_count"));
    assertEquals("passage", votes.get(0).get("motion_classification"));
  }

  @Test void memberVotesAndSponsorsCarryParty() throws IOException {
    List<Map<String, Object>> votes = rows("state_legislator_votes");
    assertEquals(2, votes.size());
    Map<String, Map<String, Object>> byName = new LinkedHashMap<String, Map<String, Object>>();
    for (Map<String, Object> v : votes) {
      byName.put((String) v.get("voter_name"), v);
    }
    assertEquals("Republican", byName.get("Smith").get("party"));
    assertNull(byName.get("Jones").get("person_id"));
    List<Map<String, Object>> sponsors = rows("state_bill_sponsors");
    assertEquals(1, sponsors.size());
    assertEquals(Boolean.TRUE, sponsors.get(0).get("is_primary"));
  }

  @Test void copyRowsReadsOneSectionAndRejectsTruncation() throws IOException {
    StringWriter out = new StringWriter();
    BufferedWriter writer = new BufferedWriter(out);
    List<String> columns = OpenStatesDump.copyRows(new BufferedReader(new StringReader(
        "SET x;\nCOPY public.t (id, \"primary\") FROM stdin;\n1\tt\n\\.\n\n")), writer, "t");
    writer.flush();
    assertEquals(Arrays.asList("id", "primary"), columns);
    assertEquals("1\tt\n", out.toString());
    assertThrows(IOException.class, () -> OpenStatesDump.copyRows(new BufferedReader(
        new StringReader("COPY public.t (id) FROM stdin;\n1\n")),
        new BufferedWriter(new StringWriter()), "t"));
  }
}
