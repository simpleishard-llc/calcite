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
 * Maps the CMS Covered Recipient Profile Supplement CSV (Title_Case headers) to cms_open_payments_provider_profiles.
 */
public class CmsOpenPaymentsProviderProfileTransformer extends AbstractCsvResponseTransformer {

  @Override
  protected void mapRow(String[] headers, String[] values, ObjectNode row) {
    put(row, "profile_type", col(headers, values, "Covered_Recipient_Profile_Type"));
    put(row, "physician_profile_id", col(headers, values, "Covered_Recipient_Profile_ID"));
    put(row, "associated_profile_id_1",
        col(headers, values, "Associated_Covered_Recipient_Profile_ID_1"));
    put(row, "associated_profile_id_2",
        col(headers, values, "Associated_Covered_Recipient_Profile_ID_2"));
    put(row, "npi", col(headers, values, "Covered_Recipient_NPI"));
    put(row, "first_name", col(headers, values, "Covered_Recipient_Profile_First_Name"));
    put(row, "middle_name", col(headers, values, "Covered_Recipient_Profile_Middle_Name"));
    put(row, "last_name", col(headers, values, "Covered_Recipient_Profile_Last_Name"));
    put(row, "suffix", col(headers, values, "Covered_Recipient_Profile_Suffix"));
    put(row, "alternate_first_name", col(headers, values, "Covered_Recipient_Profile_Alternate_First_Name"));
    put(row, "alternate_middle_name", col(headers, values, "Covered_Recipient_Profile_Alternate_Middle_Name"));
    put(row, "alternate_last_name", col(headers, values, "Covered_Recipient_Profile_Alternate_Last_Name"));
    put(row, "alternate_suffix", col(headers, values, "Covered_Recipient_Profile_Alternate_Suffix"));
    put(row, "city", col(headers, values, "Covered_Recipient_Profile_City"));
    put(row, "state", col(headers, values, "Covered_Recipient_Profile_State"));
    put(row, "zipcode", col(headers, values, "Covered_Recipient_Profile_Zipcode"));
    put(row, "country", col(headers, values, "Covered_Recipient_Profile_Country_Name"));
    put(row, "province", col(headers, values, "Covered_Recipient_Profile_Province_Name"));
    put(row, "primary_specialty", col(headers, values, "Covered_Recipient_Profile_Primary_Specialty"));
    put(row, "taxonomy_1", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_1"));
    put(row, "taxonomy_2", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_2"));
    put(row, "taxonomy_3", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_3"));
    put(row, "taxonomy_4", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_4"));
    put(row, "taxonomy_5", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_5"));
    put(row, "taxonomy_6", col(headers, values, "Covered_Recipient_Profile_OPS_Taxonomy_6"));
    put(row, "license_state_1", col(headers, values, "Covered_Recipient_Profile_License_State_Code_1"));
    put(row, "license_state_2", col(headers, values, "Covered_Recipient_Profile_License_State_Code_2"));
    put(row, "license_state_3", col(headers, values, "Covered_Recipient_Profile_License_State_Code_3"));
    put(row, "license_state_4", col(headers, values, "Covered_Recipient_Profile_License_State_Code_4"));
    put(row, "license_state_5", col(headers, values, "Covered_Recipient_Profile_License_State_Code_5"));
  }
}
