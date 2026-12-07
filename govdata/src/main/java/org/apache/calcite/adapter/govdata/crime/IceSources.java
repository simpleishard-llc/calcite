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

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Download and facility-key helpers shared by the ICE detention tables. */
final class IceSources {
  /** Keys for addresses that different workbook years write differently. */
  private static final Map<String, String> ADDRESS_VARIANTS = new HashMap<>();

  static {
    // Florence, AZ: ZIP 85132 in some years, 85232 in others.
    ADDRESS_VARIANTS.put("az-852-1100", "az-851-1100");
    ADDRESS_VARIANTS.put("az-852-3250", "az-851-3250");
    // Karnes City, TX: "FM 1144 AT US HIGHWAY 181" through FY2020, "409 FM 1144" since.
    ADDRESS_VARIANTS.put("tx-781-fm1144atushighway181", "tx-781-409");
  }

  private IceSources() {
  }

  static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (InputStream in = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = in.read(buf)) > 0) {
        out.write(buf, 0, len);
      }
    }
    return out.toByteArray();
  }

  /**
   * A facility key that survives ICE renaming a facility between workbooks: state, the first
   * three ZIP digits and the street number (the whole street line when it has no number).
   */
  static String facilityKey(String state, String zip, String address) {
    String street = address.trim();
    int digits = 0;
    while (digits < street.length() && Character.isDigit(street.charAt(digits))) {
      digits++;
    }
    String number = digits > 0
        ? street.substring(0, digits)
        : street.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    String key = state.toLowerCase(Locale.ROOT) + "-" + zip.substring(0, 3) + "-" + number;
    return ADDRESS_VARIANTS.containsKey(key) ? ADDRESS_VARIANTS.get(key) : key;
  }
}
