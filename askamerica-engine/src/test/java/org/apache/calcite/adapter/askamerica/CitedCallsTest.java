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
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A report's checks and query appendix read only the calls the report cites in {@code calls}.
 * One Claude Desktop MCP process serves several chats at once and MCP carries no conversation
 * id; on 2026-12-16 a GDP-growth chat's report checks flagged columns and a country list that
 * came from queries in other chats running in the same process at the same time.
 */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
class CitedCallsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private boolean savedTelemetry;

  @BeforeEach void telemetryOff() throws Exception {
    Field f = telemetryField();
    savedTelemetry = f.getBoolean(null);
    f.setBoolean(null, false);
  }

  @AfterEach void restore() throws Exception {
    callLog().clear();
    citedCallsLocal().remove();
    telemetryField().setBoolean(null, savedTelemetry);
  }

  private static Field telemetryField() throws Exception {
    Field f = McpServer.class.getDeclaredField("telemetryOptIn");
    f.setAccessible(true);
    return f;
  }

  @SuppressWarnings("unchecked")
  private static List<ObjectNode> callLog() throws Exception {
    Field f = McpServer.class.getDeclaredField("CALL_LOG");
    f.setAccessible(true);
    return (List<ObjectNode>) f.get(null);
  }

  @SuppressWarnings("unchecked")
  private static ThreadLocal<Set<Integer>> citedCallsLocal() throws Exception {
    Field f = McpServer.class.getDeclaredField("CITED_CALLS");
    f.setAccessible(true);
    return (ThreadLocal<Set<Integer>>) f.get(null);
  }

  @SuppressWarnings("unchecked")
  private static List<ObjectNode> snapshot() throws Exception {
    Method m = McpServer.class.getDeclaredMethod("recentCallLogSnapshot");
    m.setAccessible(true);
    return (List<ObjectNode>) m.invoke(null);
  }

  private static ObjectNode call(String tool, int seq) {
    ObjectNode n = MAPPER.createObjectNode();
    n.put("seq", seq);
    n.put("ts", Instant.now().toString());
    n.put("tool", tool);
    return n;
  }

  private static ArrayNode numbers(int... seqs) {
    ArrayNode a = MAPPER.createArrayNode();
    for (int s : seqs) {
      a.add(s);
    }
    return a;
  }

  private static ObjectNode toolsCall(String tool, ObjectNode args) throws Exception {
    Method m = McpServer.class.getDeclaredMethod("handleToolsCall", JsonNode.class,
        JsonNode.class);
    m.setAccessible(true);
    ObjectNode params = MAPPER.createObjectNode();
    params.put("name", tool);
    params.set("arguments", args);
    return (ObjectNode) m.invoke(null, MAPPER.getNodeFactory().numberNode(1), params);
  }

  @Test void citedCallsAreExactlyTheSnapshotWhenChatsInterleave() throws Exception {
    ObjectNode mine1 = call("search_catalog", 1);
    ObjectNode other1 = call("query", 2);
    ObjectNode mine2 = call("query", 3);
    ObjectNode otherReport = call("preview_report", 4);
    ObjectNode mine3 = call("render_chart", 5);
    callLog().add(mine1);
    callLog().add(other1);
    callLog().add(mine2);
    callLog().add(otherReport);
    callLog().add(mine3);

    citedCallsLocal().set(new HashSet<>(Arrays.asList(1, 3, 5)));
    List<ObjectNode> snap = snapshot();

    assertEquals(3, snap.size(), "only the cited calls, and all of them, past the other "
        + "chat's published report");
    assertSame(mine1, snap.get(0));
    assertSame(mine2, snap.get(1));
    assertSame(mine3, snap.get(2));
  }

  @Test void outsideAReportTheSnapshotIsUnchanged() throws Exception {
    callLog().add(call("query", 1));
    callLog().add(call("query", 2));

    assertEquals(2, snapshot().size());
  }

  @Test void citedCallsKeepsServedNumbers() throws Exception {
    callLog().add(call("query", 7));
    callLog().add(call("web_fetch", 8));

    assertEquals(new LinkedHashSet<>(Arrays.asList(8, 7)),
        McpServer.citedCalls(numbers(8, 7)));
  }

  @Test void anUnknownCallNumberIsRefused() throws Exception {
    callLog().add(call("query", 7));

    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> McpServer.citedCalls(numbers(7, 99)));
    assertTrue(e.getMessage().contains("[99]"), e.getMessage());
  }

  @Test void anEmptyOrMissingListIsRefused() {
    assertThrows(IllegalArgumentException.class,
        () -> McpServer.citedCalls(MAPPER.createArrayNode()));
    assertThrows(IllegalArgumentException.class,
        () -> McpServer.citedCalls(MAPPER.missingNode()));
  }

  @Test void aNonIntegerEntryIsRefused() throws Exception {
    callLog().add(call("query", 7));
    ArrayNode a = MAPPER.createArrayNode();
    a.add(7);
    a.add("call #7");

    assertThrows(IllegalArgumentException.class, () -> McpServer.citedCalls(a));
  }

  @Test void everyToolResultEndsWithItsCallNumber() throws Exception {
    ObjectNode resp = toolsCall("get_help", MAPPER.createObjectNode());

    JsonNode content = resp.path("result").path("content");
    String last = content.get(content.size() - 1).path("text").asText();
    int seq = callLog().get(callLog().size() - 1).path("seq").asInt();
    assertEquals("call #" + seq, last);
  }

  @Test void aRefusedCallAlsoEndsWithItsCallNumber() throws Exception {
    ObjectNode args = MAPPER.createObjectNode();
    args.put("title", "t");
    args.set("question_coverage", MAPPER.createObjectNode().put("question", "q"));
    ObjectNode resp = toolsCall("preview_report", args);

    JsonNode result = resp.path("result");
    assertTrue(result.path("isError").asBoolean(), result.toString());
    assertTrue(result.path("content").get(0).path("text").asText().contains("calls"),
        "a report without calls is refused for that: " + result);
    JsonNode content = result.path("content");
    int seq = callLog().get(callLog().size() - 1).path("seq").asInt();
    assertEquals("call #" + seq, content.get(content.size() - 1).path("text").asText());
  }

  @Test void aLaterCallDoesNotInheritAReportsCitation() throws Exception {
    citedCallsLocal().set(new HashSet<>(Arrays.asList(1)));

    toolsCall("get_help", MAPPER.createObjectNode());

    assertEquals(null, citedCallsLocal().get());
  }
}
