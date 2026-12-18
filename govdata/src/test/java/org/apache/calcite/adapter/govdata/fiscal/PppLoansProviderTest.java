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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Row mapping for {@link PppLoansProvider}, using rows copied from the SBA PPP FOIA file. */
@Tag("unit")
class PppLoansProviderTest {

  private static final String HEADER = "LoanNumber,DateApproved,SBAOfficeCode,ProcessingMethod,"
      + "BorrowerName,BorrowerAddress,BorrowerCity,BorrowerState,BorrowerZip,LoanStatusDate,"
      + "LoanStatus,Term,SBAGuarantyPercentage,InitialApprovalAmount,CurrentApprovalAmount,"
      + "UndisbursedAmount,FranchiseName,ServicingLenderLocationID,ServicingLenderName,"
      + "ServicingLenderAddress,ServicingLenderCity,ServicingLenderState,ServicingLenderZip,"
      + "RuralUrbanIndicator,HubzoneIndicator,LMIIndicator,BusinessAgeDescription,ProjectCity,"
      + "ProjectCountyName,ProjectState,ProjectZip,CD,JobsReported,NAICSCode,Race,Ethnicity,"
      + "UTILITIES_PROCEED,PAYROLL_PROCEED,MORTGAGE_INTEREST_PROCEED,RENT_PROCEED,"
      + "REFINANCE_EIDL_PROCEED,HEALTH_CARE_PROCEED,DEBT_INTEREST_PROCEED,BusinessType,"
      + "OriginatingLenderLocationID,OriginatingLender,OriginatingLenderCity,"
      + "OriginatingLenderState,Gender,Veteran,NonProfit,ForgivenessAmount,ForgivenessDate";

  private static final String ROW = "9547507704,05/01/2020,0464,PPP,\"SUMTER COATINGS, INC.\","
      + "2410 Highway 15 South,Sumter,,29150-9662,12/18/2020,Paid in Full,24,100,769358.78,"
      + "769358.78,0,,19248,Synovus Bank,1148 Broadway,COLUMBUS,GA,31901-2429,U,N,N,"
      + "Existing or more than 2 years old,Sumter,SUMTER,SC,29150-9662,SC-05,62,325510,"
      + "Unanswered,Unknown/NotStated,,769358.78,,,,,,Corporation,19248,Synovus Bank,COLUMBUS,GA,"
      + "Unanswered,Unanswered,,773553.37,11/20/2020";

  @Test void mapsQuotedNameBlankStateAndForgiveness() {
    Map<String, Integer> idx =
        FiscalHttp.headerIndex(CsvRecordReader.splitFields(HEADER, ','));
    List<String> cols = CsvRecordReader.splitFields(ROW, ',');
    Map<String, Object> row = PppLoansProvider.toRow(cols, idx);

    assertEquals("9547507704", row.get("loan_number"));
    assertEquals("SUMTER COATINGS, INC.", row.get("borrower_name"));
    assertNull(row.get("borrower_state"));
    assertEquals("SC", row.get("project_state"));
    assertEquals(769358.78, (Double) row.get("initial_approval_amount"), 0.001);
    assertEquals(773553.37, (Double) row.get("forgiveness_amount"), 0.001);
    assertEquals("Synovus Bank", row.get("originating_lender"));
    assertEquals(Integer.valueOf(62), row.get("jobs_reported"));
    assertEquals(Integer.valueOf(2020), row.get("year"));
  }

  @Test void approvalYearReadsTheTrailingYear() {
    assertEquals(Integer.valueOf(2021), PppLoansProvider.approvalYear("03/15/2021"));
    assertNull(PppLoansProvider.approvalYear(" "));
  }
}
