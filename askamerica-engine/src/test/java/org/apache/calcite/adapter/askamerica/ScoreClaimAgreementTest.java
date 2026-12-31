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
package org.apache.calcite.adapter.askamerica;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code enforceScoreClaimAgreement} pairs a score with a claim only through the
 * {@code score_claim_ref} the claim names, and the override reason never leaves the log.
 */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
class ScoreClaimAgreementTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String REASON = "Jev predates the 2026 release; verified at bls.gov";

    @AfterEach void clearState() throws Exception {
        scoreClaimResults().clear();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, JevClient.ScoreResult> scoreClaimResults() throws Exception {
        Field f = McpServer.class.getDeclaredField("SCORE_CLAIM_RESULTS");
        f.setAccessible(true);
        return (Map<String, JevClient.ScoreResult>) f.get(null);
    }

    private static void record(String ref, JevClient.ScoreResult r) throws Exception {
        scoreClaimResults().put(ref, r);
    }

    private static String enforce(String claimsJson) throws Exception {
        JsonNode claims = MAPPER.readTree(claimsJson);
        Method m = McpServer.class.getDeclaredMethod("enforceScoreClaimAgreement", JsonNode.class);
        m.setAccessible(true);
        return (String) m.invoke(null, claims);
    }

    @Test void noScoreClaimCallsThisSessionIsSilent() throws Exception {
        assertNull(enforce("[{\"assertion\":\"x\",\"verdict\":\"true\"}]"));
    }

    @Test void notCheckableClaimsNeedNoRef() throws Exception {
        record("sc-1", new JevClient.ScoreResult("false", 0.9, 4, 0.9));
        assertNull(enforce("[{\"assertion\":\"x\",\"verdict\":\"not checkable here\"}]"));
    }

    @Test void eachClaimIsPairedWithTheScoreItNamesNotByOrder() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.9, 0, 0.9));
        record("sc-2", new JevClient.ScoreResult("mostly true", 0.85, 1, 0.85));
        // Listed in the reverse of the call order: order must not decide the pairing.
        String claims = "["
            + "{\"assertion\":\"b\",\"verdict\":\"mostly true\",\"score_claim_ref\":\"sc-2\"},"
            + "{\"assertion\":\"a\",\"verdict\":\"true\",\"score_claim_ref\":\"sc-1\"}"
            + "]";
        assertNull(enforce(claims));
    }

    @Test void aClaimIsCheckedAgainstTheScoreItNamesEvenWhenAnotherWouldAgree() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.9, 0, 0.9));
        record("sc-2", new JevClient.ScoreResult("false", 0.9, 4, 0.9));
        String result = enforce("[{\"assertion\":\"x\",\"verdict\":\"true\","
            + "\"score_claim_ref\":\"sc-2\"}]");
        assertNotNull(result);
        assertTrue(result.contains("returned 'false'"));
    }

    @Test void missingRefIsRefusedWithTheStepToTake() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.9, 0, 0.9));
        String result = enforce("[{\"assertion\":\"x\",\"verdict\":\"true\"}]");
        assertNotNull(result);
        assertTrue(result.contains("has no score_claim_ref"));
        assertTrue(result.contains("copy it into this claim"));
    }

    @Test void unknownRefIsRefused() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.9, 0, 0.9));
        String result = enforce("[{\"assertion\":\"x\",\"verdict\":\"true\","
            + "\"score_claim_ref\":\"sc-typo\"}]");
        assertNotNull(result);
        assertTrue(result.contains("does not match any score_claim call"));
    }

    @Test void aRefNamedByTwoClaimsIsRefused() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.9, 0, 0.9));
        String result = enforce("["
            + "{\"assertion\":\"a\",\"verdict\":\"true\",\"score_claim_ref\":\"sc-1\"},"
            + "{\"assertion\":\"b\",\"verdict\":\"true\",\"score_claim_ref\":\"sc-1\"}]");
        assertNotNull(result);
        assertTrue(result.contains("already scores"));
    }

    @Test void lowConfidenceIsRefusedEvenOnAgreement() throws Exception {
        record("sc-1", new JevClient.ScoreResult("true", 0.4, 0, 0.9));
        String result = enforce("[{\"assertion\":\"x\",\"verdict\":\"true\","
            + "\"score_claim_ref\":\"sc-1\"}]");
        assertNotNull(result);
        assertTrue(result.contains("low-confidence"));
    }

    @Test void overrideReasonLetsADisagreementThrough() throws Exception {
        record("sc-1", new JevClient.ScoreResult("false", 0.9, 4, 0.9));
        assertNull(enforce("[{\"assertion\":\"x\",\"verdict\":\"true\","
            + "\"score_claim_ref\":\"sc-1\",\"score_claim_override_reason\":\""
            + REASON + "\"}]"));
    }

    @Test void overrideReasonNeverReachesThePageOrTheSavedClaims() throws Exception {
        McpServer.log = new PrintStream(new ByteArrayOutputStream(), true);
        JsonNode submitted = MAPPER.readTree("[{\"assertion\":\"x\",\"verdict\":\"true\","
            + "\"score_claim_ref\":\"sc-1\",\"score_claim_override_reason\":\"" + REASON
            + "\",\"reason\":\"checked\"}]");
        JsonNode published = McpServer.withoutInternalNotes(submitted);
        assertFalse(published.toString().contains(REASON));
        assertFalse(published.get(0).has("score_claim_override_reason"));
        assertEquals("checked", published.get(0).path("reason").asText());
        // The caller's own copy is untouched, so the gate can still read the reason.
        assertTrue(submitted.toString().contains(REASON));
        ReportPage.Section section = McpServer.claimsSection(published);
        assertFalse(section.html.contains(REASON));
        assertFalse(section.html.contains("Overrode"));
    }
}
