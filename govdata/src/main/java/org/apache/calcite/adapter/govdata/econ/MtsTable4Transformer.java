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
 * Flattens Treasury Monthly Treasury Statement Table 4 (receipts of the U.S. Government by
 * source: gross collections, refunds and net), adding {@code source_category} and
 * {@code parent_desc}.
 */
public class MtsTable4Transformer extends AbstractMtsTreeTransformer {

  private static final String[] AMOUNT_FIELDS = {
      "current_month_gross_rcpt_amt", "current_month_refund_amt",
      "current_month_net_rcpt_amt", "current_fytd_gross_rcpt_amt",
      "current_fytd_refund_amt", "current_fytd_net_rcpt_amt",
      "prior_fytd_gross_rcpt_amt", "prior_fytd_refund_amt", "prior_fytd_net_rcpt_amt"};

  public MtsTable4Transformer() {
    super("MTS Table 4", "source_category", AMOUNT_FIELDS);
  }
}
