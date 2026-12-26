/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 */
package org.apache.calcite.adapter.askamerica;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The term a report must mention to disclose an exclusion predicate. */
class ExclusionDisclosureGateTest {
    @SuppressWarnings("unchecked")
    private static List<String> keyTerms(String predicate) throws Exception {
        Method m = McpServer.class.getDeclaredMethod("exclusionKeyTerms", String.class);
        m.setAccessible(true);
        return (List<String>) m.invoke(null, predicate);
    }

    private static String keyTerm(String predicate) throws Exception {
        List<String> terms = keyTerms(predicate);
        assertEquals(1, terms.size());
        return terms.get(0);
    }

    @Test void tableAliasIsStripped() throws Exception {
        assertEquals("male_officers", keyTerm("p.male_officers IS NOT NULL"));
        assertEquals("fips", keyTerm("s.c.fips NOT IN (1, 2)"));
        assertEquals("male_officers", keyTerm("male_officers IS NOT NULL"));
    }

    @Test void quotedLiteralWins() throws Exception {
        assertEquals("NOT SPECIFIED", keyTerm("p.county_name <> 'NOT SPECIFIED'"));
    }

    @Test void notInNumbersAreTheTerms() throws Exception {
        assertEquals(Arrays.asList("2004", "2005", "2020"),
            keyTerms("yr NOT IN (2004, 2005, 2020)"));
    }

    @Test void everyQuotedLiteralIsATerm() throws Exception {
        assertEquals(Arrays.asList("A", "B"), keyTerms("p.st NOT IN ('A', 'B')"));
    }
}
