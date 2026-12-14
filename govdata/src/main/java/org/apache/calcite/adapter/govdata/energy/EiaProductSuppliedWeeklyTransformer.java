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

/** Transformer for the EIA weekly product-supplied route (petroleum/cons/wpsup). */
public class EiaProductSuppliedWeeklyTransformer extends EiaProductSuppliedTransformer {

  @Override
  protected String label() {
    return "EIA Product Supplied Weekly";
  }

  @Override
  protected boolean monthly() {
    return false;
  }
}
