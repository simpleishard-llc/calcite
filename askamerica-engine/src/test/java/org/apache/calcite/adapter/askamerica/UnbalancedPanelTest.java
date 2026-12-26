/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.askamerica;

import org.apache.commons.math3.stat.regression.OLSMultipleLinearRegression;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two-way fixed effects when entities are observed in different periods. */
class UnbalancedPanelTest {

    private static final int ENTITIES = 12;
    private static final int PERIODS = 10;

    /** Later entities enter later, and x trends upward, so the missing cells matter. */
    private static List<double[]> rows(boolean balanced, double noise) {
        Random random = new Random(7);
        List<double[]> rows = new ArrayList<>();
        for (int e = 0; e < ENTITIES; e++) {
            for (int t = 0; t < PERIODS; t++) {
                double x = 0.4 * t * (1 + e % 3) + random.nextGaussian();
                double y = 1.5 * x + 3.0 * e - 2.0 * t + noise * random.nextGaussian();
                if (balanced || t >= e / 2) {
                    rows.add(new double[] {e, t, x, y});
                }
            }
        }
        return rows;
    }

    private static StatsEngine.PanelFixedEffectsResult fit(List<double[]> rows) {
        int n = rows.size();
        double[] y = new double[n];
        double[][] x = new double[n][1];
        String[] entity = new String[n];
        String[] time = new String[n];
        for (int i = 0; i < n; i++) {
            entity[i] = "e" + (int) rows.get(i)[0];
            time[i] = "t" + (int) rows.get(i)[1];
            x[i][0] = rows.get(i)[2];
            y[i] = rows.get(i)[3];
        }
        return StatsEngine.panelFixedEffects(y, x, new String[] {"x"}, entity, time);
    }

    /** The definition being matched: one dummy per entity and per period, first of each left out. */
    private static double[] dummyVariableFit(List<double[]> rows) {
        int n = rows.size();
        double[] y = new double[n];
        double[][] x = new double[n][ENTITIES + PERIODS - 1];
        for (int i = 0; i < n; i++) {
            double[] r = rows.get(i);
            x[i][0] = r[2];
            if (r[0] > 0) {
                x[i][(int) r[0]] = 1;
            }
            if (r[1] > 0) {
                x[i][ENTITIES - 1 + (int) r[1]] = 1;
            }
            y[i] = r[3];
        }
        OLSMultipleLinearRegression ols = new OLSMultipleLinearRegression();
        ols.newSampleData(y, x);
        return new double[] {ols.estimateRegressionParameters()[1],
            ols.estimateRegressionParametersStandardErrors()[1]};
    }

    @Test void recoversTheExactSlopeOnAnUnbalancedPanel() {
        assertEquals(1.5, fit(rows(false, 0)).coef[0], 1e-8);
    }

    @Test void matchesTheDummyVariableRegressionOnAnUnbalancedPanel() {
        List<double[]> rows = rows(false, 1.0);
        assertTrue(rows.size() < ENTITIES * PERIODS, "the panel must be unbalanced");
        double[] expected = dummyVariableFit(rows);
        StatsEngine.PanelFixedEffectsResult actual = fit(rows);
        assertEquals(expected[0], actual.coef[0], 1e-8);
        assertEquals(expected[1], actual.se[0], 1e-8);
    }

    @Test void matchesTheDummyVariableRegressionOnABalancedPanel() {
        List<double[]> rows = rows(true, 1.0);
        double[] expected = dummyVariableFit(rows);
        StatsEngine.PanelFixedEffectsResult actual = fit(rows);
        assertEquals(expected[0], actual.coef[0], 1e-8);
        assertEquals(expected[1], actual.se[0], 1e-8);
    }

    @Test void refusesAPredictorTheFixedEffectsAbsorb() {
        List<double[]> rows = rows(false, 1.0);
        for (double[] r : rows) {
            r[2] = 2 * r[0] + 5 * r[1];
        }
        IllegalArgumentException e =
            assertThrows(IllegalArgumentException.class, () -> fit(rows));
        assertTrue(e.getMessage().contains("'x' does not vary"), e.getMessage());
    }
}
