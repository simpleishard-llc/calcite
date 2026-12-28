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
package org.apache.calcite.adapter.govdata.energy;

/** Transformer for the EIA weekly imports and exports route (petroleum/move/wkly); same row shape as product supplied. */
public class EiaPetroleumMovementsWeeklyTransformer extends EiaProductSuppliedTransformer {

  @Override
  protected String label() {
    return "EIA Petroleum Movements Weekly";
  }

  @Override
  protected boolean monthly() {
    return false;
  }
}
