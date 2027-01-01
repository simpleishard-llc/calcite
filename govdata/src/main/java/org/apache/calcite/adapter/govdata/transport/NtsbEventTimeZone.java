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
package org.apache.calcite.adapter.govdata.transport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Local calendar date of an NTSB event. NTSB records {@code ev_date} + {@code ev_time} in UTC
 * and names no local zone, so the zone comes from the US state or territory and, where a state
 * has two zones, from the event's coordinates. The split follows a longitude/latitude line near
 * the legal boundary; it decides the date only for events within an hour of local midnight.
 */
final class NtsbEventTimeZone {

  private static final Map<String, String> SINGLE_ZONE = buildSingleZone();

  private NtsbEventTimeZone() {
  }

  /**
   * Returns the IANA zone in which a UTC event time is to be dated, or null when the location
   * does not establish one: outside the US and its territories, offshore state codes, or a
   * two-zone state without coordinates whose zones disagree on the date.
   */
  static String zoneFor(String country, String state, Double latitude, Double longitude,
      LocalDate utcDate, LocalTime utcTime) {
    if (!"USA".equals(country) || state == null) {
      return null;
    }
    String single = SINGLE_ZONE.get(state);
    if (single != null) {
      return single;
    }
    String[] pair = splitZones(state);
    if (pair == null) {
      return null;
    }
    if (latitude == null || longitude == null) {
      return localDate(utcDate, utcTime, pair[0]).equals(localDate(utcDate, utcTime, pair[1]))
          ? pair[0] : null;
    }
    return isSecondZone(state, latitude, longitude) ? pair[1] : pair[0];
  }

  /** The calendar date in {@code zone} at the given UTC date and time. */
  static LocalDate localDate(LocalDate utcDate, LocalTime utcTime, String zone) {
    return LocalDateTime.of(utcDate, utcTime).atOffset(ZoneOffset.UTC)
        .atZoneSameInstant(ZoneId.of(zone)).toLocalDate();
  }

  /** The two zones of a split state, the one covering most of it first. */
  private static String[] splitZones(String state) {
    switch (state) {
    case "FL":
    case "IN":
    case "KY":
    case "MI":
      return new String[] {"America/New_York", "America/Chicago"};
    case "TN":
      return new String[] {"America/Chicago", "America/New_York"};
    case "KS":
    case "NE":
    case "ND":
    case "SD":
    case "TX":
      return new String[] {"America/Chicago", "America/Denver"};
    case "ID":
      return new String[] {"America/Boise", "America/Los_Angeles"};
    case "OR":
      return new String[] {"America/Los_Angeles", "America/Boise"};
    case "AK":
      return new String[] {"America/Anchorage", "America/Adak"};
    default:
      return null;
    }
  }

  private static boolean isSecondZone(String state, double lat, double lon) {
    switch (state) {
    case "FL":
      return lon < -85.0;
    case "IN":
      return lon < -86.8 && (lat > 40.7 || lat < 38.6);
    case "KY":
      return lon < -86.0;
    case "MI":
      return lon < -87.6 && lat < 46.6;
    case "TN":
      return lon > -85.4;
    case "KS":
      return lon < -101.5;
    case "NE":
      return lon < -101.0;
    case "ND":
      return lat < 47.5 && lon < -101.3;
    case "SD":
      return lon < -101.0;
    case "TX":
      return lon < -105.0;
    case "ID":
      return lat > 45.6;
    case "OR":
      return lon > -118.2 && lat < 44.5;
    case "AK":
      // Aleutians west of 169.5W, including those across the antimeridian.
      return lon < -169.5 || lon > 0;
    default:
      throw new IllegalArgumentException("Not a two-zone state: " + state);
    }
  }

  private static Map<String, String> buildSingleZone() {
    Map<String, String> m = new HashMap<String, String>();
    for (String s : new String[] {"CT", "DC", "DE", "GA", "MA", "MD", "ME", "NC", "NH", "NJ",
        "NY", "OH", "PA", "RI", "SC", "VA", "VT", "WV"}) {
      m.put(s, "America/New_York");
    }
    for (String s : new String[] {"AL", "AR", "IA", "IL", "LA", "MN", "MO", "MS", "OK", "WI"}) {
      m.put(s, "America/Chicago");
    }
    for (String s : new String[] {"CO", "MT", "NM", "UT", "WY"}) {
      m.put(s, "America/Denver");
    }
    for (String s : new String[] {"CA", "NV", "WA"}) {
      m.put(s, "America/Los_Angeles");
    }
    m.put("AZ", "America/Phoenix");
    m.put("HI", "Pacific/Honolulu");
    m.put("PR", "America/Puerto_Rico");
    m.put("VI", "America/St_Thomas");
    m.put("GU", "Pacific/Guam");
    m.put("AS", "Pacific/Pago_Pago");
    m.put("MP", "Pacific/Saipan");
    return Collections.unmodifiableMap(m);
  }
}
