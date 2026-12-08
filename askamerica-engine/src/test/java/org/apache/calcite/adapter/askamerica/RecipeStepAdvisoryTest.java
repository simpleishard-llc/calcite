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
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A recipe's required tool is checked against the session when a report is published, and
 * ols_regression can produce the joint test the lead/lag recipe asks for.
 */
@Tag("unit")
@Isolated("CALL_LOG is process-wide state")
class RecipeStepAdvisoryTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String RECIPE = "fitted-lag-not-summed-pipeline-stages";

    @BeforeEach @AfterEach void clearCallLog() throws Exception {
        callLog().clear();
    }

    @SuppressWarnings("unchecked")
    private static List<ObjectNode> callLog() throws Exception {
        Field f = McpServer.class.getDeclaredField("CALL_LOG");
        f.setAccessible(true);
        return (List<ObjectNode>) f.get(null);
    }

    private static void record(String tool, ObjectNode args, ObjectNode diagnostics,
            String error) throws Exception {
        Method m = McpServer.class.getDeclaredMethod("recordCall", String.class, JsonNode.class,
            long.class, int.class, ObjectNode.class, String.class);
        m.setAccessible(true);
        m.invoke(null, tool, args, 1L, -1, diagnostics, error);
    }

    @SuppressWarnings("unchecked")
    private static void serveRecipe() throws Exception {
        Field f = McpServer.class.getDeclaredField("RECIPES_SERVED_BY_CALL");
        f.setAccessible(true);
        ((ThreadLocal<List<String>>) f.get(null)).set(Collections.singletonList(RECIPE));
        record("find_recipe", MAPPER.createObjectNode(), null, null);
    }

    private static ObjectNode regression(boolean joint) {
        ObjectNode args = MAPPER.createObjectNode().put("outcome", "ip");
        if (joint) {
            args.putArray("joint_test").add("tsi_l1");
        }
        return args;
    }

    @Test void leadLagQuestionIsServedTheRecipeThatDeclaresTheTool() {
        String found = RecipeCatalog.find(
            "truck rail freight leading indicator industrial production lead time", 5);
        assertTrue(found.contains("\"" + RECIPE + "\""), found);
        assertEquals("ols_regression", RecipeCatalog.requiredTools(RECIPE).get(0).tool);
    }

    @Test void nothingIsMissingWhenNoRecipeWasServed() {
        assertTrue(McpServer.unrunRecipeSteps().isEmpty());
    }

    @Test void servedRecipeWithoutTheRegressionIsReported() throws Exception {
        serveRecipe();
        List<String> notes = McpServer.unrunRecipeSteps();
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("this session made 0"), notes.get(0));
    }

    @Test void oneDirectionAPlainFitOrAFailedCallDoesNotCompleteTheStep() throws Exception {
        serveRecipe();
        record("ols_regression", regression(true), null, null);
        record("ols_regression", regression(false), null, null);
        record("ols_regression", regression(true), null, "boom");
        assertTrue(McpServer.unrunRecipeSteps().get(0).contains("this session made 1"));
        record("ols_regression", regression(true), null, null);
        assertTrue(McpServer.unrunRecipeSteps().isEmpty());
    }

    @Test void publishCarryingTheWarningKeepsTheReportsCallsInScope() throws Exception {
        serveRecipe();
        ObjectNode diagnostics = MAPPER.createObjectNode();
        diagnostics.putObject("diagnostics").putArray("warnings").addObject()
            .put("type", "recipe_step_not_run").put("severity", "high");
        record("preview_report", MAPPER.createObjectNode(), diagnostics, null);
        assertEquals(1, McpServer.unrunRecipeSteps().size());
        record("preview_report", MAPPER.createObjectNode(), null, null);
        assertTrue(McpServer.unrunRecipeSteps().isEmpty());
    }

    /** The Wald form must equal the restricted-versus-full F statistic. */
    @Test void jointTestMatchesRestrictedVersusFullFit() {
        Random random = new Random(7);
        int n = 80;
        double[] y = new double[n];
        double[][] full = new double[n][3];
        double[][] restricted = new double[n][1];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < 3; j++) {
                full[i][j] = random.nextGaussian();
            }
            restricted[i][0] = full[i][0];
            y[i] = full[i][0] + 0.3 * full[i][1] + random.nextGaussian();
        }
        StatsEngine.OlsResult fit = StatsEngine.ols(y, full, new String[]{"own", "a", "b"});
        StatsEngine.OlsResult base = StatsEngine.ols(y, restricted, new String[]{"own"});
        StatsEngine.JointTest test = StatsEngine.jointTest(fit, Arrays.asList("a", "b"));
        double expected = ((fit.rSquared - base.rSquared) / 2) / ((1 - fit.rSquared) / fit.dof);
        assertEquals(expected, test.fStat, 1e-8);
        assertEquals(2, test.dfNum);
        assertEquals(n - 4, test.dfDen);
        assertTrue(test.pValue > 0 && test.pValue < 0.05, "p=" + test.pValue);
        assertThrows(IllegalArgumentException.class,
            () -> StatsEngine.jointTest(fit, Collections.singletonList("intercept")));
        assertThrows(IllegalArgumentException.class,
            () -> StatsEngine.jointTest(fit, Arrays.asList("a", "a")));
    }
}
