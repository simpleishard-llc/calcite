/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 */
package org.apache.calcite.adapter.askamerica;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The term a report must mention to disclose an exclusion predicate. */
class ExclusionDisclosureGateTest {
    private static String keyTerm(String predicate) throws Exception {
        Method m = McpServer.class.getDeclaredMethod("exclusionKeyTerm", String.class);
        m.setAccessible(true);
        return (String) m.invoke(null, predicate);
    }

    @Test void tableAliasIsStripped() throws Exception {
        assertEquals("male_officers", keyTerm("p.male_officers IS NOT NULL"));
        assertEquals("fips", keyTerm("s.c.fips NOT IN (1, 2)"));
        assertEquals("male_officers", keyTerm("male_officers IS NOT NULL"));
    }

    @Test void quotedLiteralWins() throws Exception {
        assertEquals("NOT SPECIFIED", keyTerm("p.county_name <> 'NOT SPECIFIED'"));
    }
}
