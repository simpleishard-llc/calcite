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
package org.apache.calcite.adapter.govdata.health;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Maps the CMS provider profile ID mapping CSV to cms_open_payments_profile_id_mapping.
 */
public class CmsOpenPaymentsProfileIdMappingTransformer extends AbstractCsvResponseTransformer {

  @Override
  protected void mapRow(String[] headers, String[] values, ObjectNode row) {
    put(row, "primary_profile_id", col(headers, values, "Primary_Provider_Profile_ID"));
    put(row, "secondary_profile_id", col(headers, values, "Secondary_Provider_Profile_ID"));
  }
}
