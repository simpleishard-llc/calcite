
package org.apache.calcite.adapter.govdata.ref;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Covered positions as filed with LDA.gov, against the service of the member of that name. */
@Tag("unit")
class DeclaredSeatTest {

  private static DeclaredSeat.Term house(int start, Integer end) {
    return new DeclaredSeat.Term(false, start, end);
  }

  private static DeclaredSeat.Term senate(int start, Integer end) {
    return new DeclaredSeat.Term(true, start, end);
  }

  private static void check(boolean expected, String position, int filed, String state,
      DeclaredSeat.Term... terms) {
    List<DeclaredSeat.Term> service = Arrays.asList(terms);
    assertEquals(expected, DeclaredSeat.fits(position, filed, service, state), position);
  }

  @Test void acceptsASeatHoweverItIsWritten() {
    check(true, "U.S. Senator (1997-2015).", 2016, "Louisiana", senate(1997, 2015));
    check(true, "Former Member US Congress", 2024, "Florida", house(2001, 2017));
    check(true, "Former Member US House of Representatives", 2024, "Florida", house(2001, 2017));
    check(true, "Member of the House of Representatives", 2015, "California", house(1975, 2015));
    check(true, "Mbr of Cong. 1989-2019.", 2019, "Florida", house(1989, 2019));
    check(true, "Congressman, NE-2", 2015, "Nebraska", house(1999, 2015));
    check(true, "2001-2019, Congressman, U.S. House of Representatives", 2019, "Pennsylvania",
        house(2001, 2019));
    check(true, "U.S. Representative (FL-17), 2002-2010", 2011, "Florida", house(2003, 2011));
    check(true, "1989-2011 U.S. Representative, (D-TN- 8), House of Representatives", 2011,
        "Tennessee", house(1989, 2011));
    check(true, "U.S. Congressman ('97 - '07) & ('11 - '13)", 2013, "New Hampshire",
        house(1995, 2007), house(2011, 2013));
    check(true, "\u00e2\u20ac\u2039U.S. Senator and Congresswoman--Arkansas", 2012, "Arkansas",
        house(1993, 1997), senate(1999, 2011));
    check(true, "former US House Representative", 2013, "North Carolina", house(1995, 2013));
    check(true, "Member of Congress, Jan '11 - Jan '17", 2017, "Nevada", house(2011, 2017));
  }

  @Test void acceptsASeatListedWithOtherJobs() {
    check(true, "Member of Congress, New Hampshire 1st District; Project Director, Rep. Jeb. "
        + "Bradley", 2017, "New Hampshire", house(2011, 2013), house(2015, 2017));
    check(true, "Member of the U.S. House of Representatives; Intern, Rep. Jerry Moran; Special "
        + "Asst, Office of Counternarcotics, U.S. Dept of Defense", 2019, "Kansas",
        house(2011, 2019));
    check(true, "US Representative for South Carolina's 3rd District (2011-2025) State "
        + "Representative for South Carolina House District 15 ( 2003-2011)", 2025,
        "South Carolina", house(2011, 2025));
    check(true, "US Senator, 2005-2017 US Representative, 1999-2005", 2017, "Louisiana",
        house(1999, 2005), senate(2005, 2017));
  }

  @Test void aBareChamberNeedsTheMembersOwnDatesOrState() {
    check(true, "US House of Representatives 1975 to 2015", 2016, "California",
        house(1975, 2015));
    check(true, "US Congress - Illinois District 15", 2021, "Illinois", house(1997, 2021));
    check(false, "U.S. House of Representatives", 2017, "Nebraska", house(2015, 2017));
  }

  @Test void rejectsStaffAndAppointedJobs() {
    DeclaredSeat.Term miller = house(1975, 2015);
    check(false, "Counsel, Office of Rep. Robert Matsui, 2/1991-10/1994", 2018, "California",
        miller);
    check(false, "Leg Correspondent, 9/1986-6/1987 and 5/1985-12/1985", 2018, "California",
        miller);
    check(false, "AA to Senator William V. Roth, Jr Deputy Undersecretary, Department of "
        + "Treasury", 2020, "Tennessee", house(1988, 2019));
    check(false, "Senate Committees on Finance, Small Business, and Government Affairs", 2019,
        "New York", house(2015, 2019));
    check(false, "(4) Deputy Staff Director for Lands, Senate Committee on Energy and Natural "
        + "Resources, Republicans 2021-2025.", 2025, "Tennessee", house(1989, 2011));
    check(false, "Congressman Dan Burton", 2014, "Indiana", house(1983, 2013));
    check(false, "Chief of Staff, Member of Congress", 2014, "Indiana", house(1983, 2013));
    check(false, "principal DeFazio and Associates Consulting", 2024, "Oregon",
        house(1987, 2023));
  }

  @Test void rejectsStateLegislatures() {
    check(false, "Member, Louisiana House of Representatives", 2018, "Louisiana",
        house(1999, 2005));
    check(false, "State Representative", 2018, "Louisiana", house(1999, 2005));
    check(false, "State Senator", 2018, "Louisiana", senate(1999, 2005));
    check(false, "Representative", 2022, "New York", house(1993, 2021));
  }

  @Test void rejectsTheWrongChamberDatesOrState() {
    check(false, "2013-2023 US Senator", 2024, "Illinois", house(2013, 2023));
    check(true, "2013-2023 Congresswoman", 2024, "Illinois", house(2013, 2023));
    check(false, "Former US Congressman 2017-2025", 2025, "Georgia", house(1995, 2003));
    check(false, "former US Congressman, Louisiana", 2018, "Ohio", house(2009, 2013));
  }

  @Test void rejectsAnyoneStillServing() {
    check(false, "Former Member of Congress", 2026, "New Jersey", house(1981, null));
    // Declared before that member left, so by someone else.
    check(false, "Former Member of Congress", 2012, "New Jersey", house(1981, 2019));
    check(false, "Former Member of Congress", 2026, "Arizona", house(2013, 2019),
        senate(2020, null));
  }

  @Test void readsServiceFromTheMembersTable() throws Exception {
    List<DeclaredSeat.Term> terms = DeclaredSeat.parseTerms(
        "[{\"chamber\":\"House of Representatives\",\"start_year\":2004,\"end_year\":2022},"
            + "{\"chamber\":\"Senate\",\"start_year\":2023,\"end_year\":null}]");
    assertEquals(2, terms.size());
    assertEquals(Integer.valueOf(2022), terms.get(0).end);
    assertEquals(null, terms.get(1).end);
    assertThrows(IOException.class,
        () -> DeclaredSeat.parseTerms("[{\"chamber\":\"Assembly\",\"start_year\":2004}]"));
  }
}
