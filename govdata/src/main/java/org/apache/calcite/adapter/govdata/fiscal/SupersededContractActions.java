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
package org.apache.calcite.adapter.govdata.fiscal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Identifies the superseded copies of contract actions in a USAspending Contracts Full file.
 *
 * <p>An action re-reported under a new {@code transaction_number} gets a new transaction key, and
 * the Full file keeps the old copy beside the new one. The copies share the award, modification
 * number, action date and obligation; the superseded one was last modified on an earlier day.
 * Rows sharing those four values and last modified on the same day are separate actions of one
 * submission, and all of them are kept.
 *
 * <p>Every row is {@link #observe observed} first; {@link #current} then filters a second read.
 * The index holds a 64-bit digest and a day number per distinct action, not the rows.
 */
final class SupersededContractActions {

  private static final Logger LOGGER = LoggerFactory.getLogger(SupersededContractActions.class);

  private static final int INITIAL_SLOTS = 1 << 16;

  private final MessageDigest md5;
  /** Open-addressed table: a slot is empty while its day is 0. */
  private long[] digests = new long[INITIAL_SLOTS];
  private int[] latestDays = new int[INITIAL_SLOTS];
  private int size;

  SupersededContractActions() {
    try {
      md5 = MessageDigest.getInstance("MD5");
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("MD5 is required of every Java platform", e);
    }
  }

  void observe(Map<String, Object> row) {
    long digest = digest(row);
    int day = modifiedDay(row);
    int slot = slot(digests, latestDays, digest);
    if (latestDays[slot] == 0) {
      digests[slot] = digest;
      latestDays[slot] = day;
      if (++size * 2 > digests.length) {
        grow();
      }
    } else if (day > latestDays[slot]) {
      latestDays[slot] = day;
    }
  }

  int size() {
    return size;
  }

  boolean isSuperseded(Map<String, Object> row) {
    int slot = slot(digests, latestDays, digest(row));
    if (latestDays[slot] == 0) {
      throw new IllegalStateException("usaspending_contracts: transaction "
          + row.get("contract_transaction_unique_key") + " was not in the first read of the file");
    }
    return modifiedDay(row) < latestDays[slot];
  }

  /** The rows of {@code rows} that no later copy of the same action replaces. */
  Iterator<Map<String, Object>> current(final Iterator<Map<String, Object>> rows) {
    return new Iterator<Map<String, Object>>() {
      private Map<String, Object> next;
      private long dropped;
      private boolean done;

      private void advance() {
        while (next == null && !done) {
          if (!rows.hasNext()) {
            done = true;
            LOGGER.info("usaspending_contracts: dropped {} superseded transaction rows", dropped);
          } else {
            Map<String, Object> row = rows.next();
            if (isSuperseded(row)) {
              dropped++;
            } else {
              next = row;
            }
          }
        }
      }

      @Override public boolean hasNext() {
        advance();
        return next != null;
      }

      @Override public Map<String, Object> next() {
        advance();
        if (next == null) {
          throw new NoSuchElementException();
        }
        Map<String, Object> row = next;
        next = null;
        return row;
      }
    };
  }

  private long digest(Map<String, Object> row) {
    Object award = row.get("contract_award_unique_key");
    if (award == null) {
      throw new IllegalStateException("usaspending_contracts: transaction "
          + row.get("contract_transaction_unique_key") + " has no contract_award_unique_key");
    }
    String action = award + "\u0001" + row.get("modification_number") + "\u0001"
        + row.get("action_date") + "\u0001" + row.get("federal_action_obligation");
    byte[] hash = md5.digest(action.getBytes(StandardCharsets.UTF_8));
    long digest = 0;
    for (int i = 0; i < 8; i++) {
      digest = digest << 8 | hash[i] & 0xff;
    }
    return digest;
  }

  /** The day of {@code last_modified_date} ({@code yyyy-MM-dd HH:mm:ss+00}) as yyyyMMdd. */
  private static int modifiedDay(Map<String, Object> row) {
    Object value = row.get("last_modified_date");
    String s = value == null ? "" : value.toString();
    if (!s.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
      throw new IllegalStateException("usaspending_contracts: transaction "
          + row.get("contract_transaction_unique_key") + " has last_modified_date '" + value + "'");
    }
    return Integer.parseInt(s.substring(0, 4) + s.substring(5, 7) + s.substring(8, 10));
  }

  private static int slot(long[] digests, int[] days, long digest) {
    int mask = digests.length - 1;
    int slot = (int) digest & mask;
    while (days[slot] != 0 && digests[slot] != digest) {
      slot = slot + 1 & mask;
    }
    return slot;
  }

  private void grow() {
    long[] newDigests = new long[digests.length * 2];
    int[] newDays = new int[newDigests.length];
    for (int i = 0; i < digests.length; i++) {
      if (latestDays[i] != 0) {
        int slot = slot(newDigests, newDays, digests[i]);
        newDigests[slot] = digests[i];
        newDays[slot] = latestDays[i];
      }
    }
    digests = newDigests;
    latestDays = newDays;
  }
}
