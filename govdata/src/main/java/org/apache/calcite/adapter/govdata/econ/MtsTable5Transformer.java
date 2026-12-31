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
package org.apache.calcite.adapter.govdata.econ;

/**
 * Flattens Treasury Monthly Treasury Statement Table 5 (outlays by agency and account), adding
 * {@code agency_name} and {@code parent_desc}.
 */
public class MtsTable5Transformer extends AbstractMtsTreeTransformer {

  private static final String[] AMOUNT_FIELDS = {
      "current_month_gross_outly_amt", "current_month_app_rcpt_amt",
      "current_month_net_outly_amt", "current_fytd_gross_outly_amt",
      "current_fytd_app_rcpt_amt", "current_fytd_net_outly_amt",
      "prior_fytd_gross_outly_amt", "prior_fytd_app_rcpt_amt", "prior_fytd_net_outly_amt"};

  public MtsTable5Transformer() {
    super("MTS Table 5", "agency_name", AMOUNT_FIELDS);
  }
}
