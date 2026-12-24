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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A malformed predictors argument is refused, never read as an empty list. */
@Tag("unit")
class PredictorsArgumentTest {
    private static final ObjectMapper M = new ObjectMapper();

    @SuppressWarnings("unchecked")
    private static List<String> read(String json) throws Throwable {
        Method m = McpServer.class.getDeclaredMethod("predictorArray", JsonNode.class);
        m.setAccessible(true);
        try {
            return (List<String>) m.invoke(null, M.readTree(json));
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    @Test void arrayAccepted() throws Throwable {
        assertEquals(Arrays.asList("lpay", "pov"), read("[\"lpay\",\"pov\"]"));
    }

    @Test void jsonArrayStringAccepted() throws Throwable {
        assertEquals(Arrays.asList("lpay", "pov"), read("\"[\\\"lpay\\\",\\\"pov\\\"]\""));
    }

    @Test void plainStringRefused() {
        Throwable t = assertThrows(IllegalArgumentException.class, () -> read("\"lpay,pov\""));
        assertTrue(t.getMessage().contains("predictors"));
    }

    @Test void emptyMissingAndNonStringRefused() {
        assertThrows(IllegalArgumentException.class, () -> read("[]"));
        assertThrows(IllegalArgumentException.class, () -> read("null"));
        assertThrows(IllegalArgumentException.class, () -> read("[1,2]"));
        assertThrows(IllegalArgumentException.class, () -> read("{}"));
    }
}
