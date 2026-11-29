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

/** Emits each (state, county, AGI class) row of an IRS SOI {@code incyallagi.csv} once. */
public class SoiCountyRepeatedRowTransformer extends SoiRepeatedRowTransformer {

  public SoiCountyRepeatedRowTransformer() {
    super("incyallagi.csv", "STATEFIPS", "COUNTYFIPS", "agi_stub");
  }
}
