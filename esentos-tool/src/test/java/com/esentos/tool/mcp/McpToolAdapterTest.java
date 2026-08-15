package com.esentos.tool.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.esentos.core.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class McpToolAdapterTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  @DisplayName("MCP工具的三件套直接映射tools_list返回")
  void mapsToolSpecTriple() {
    McpToolAdapter adapter = new McpToolAdapter(mock(McpSyncClient.class), spec());

    assertEquals("weather_now", adapter.getName());
    assertEquals("查询当前天气", adapter.getDescription());
    Map<String, Object> schema = adapter.getInputSchema();
    assertEquals("object", schema.get("type"));
    assertNotNull(schema.get("properties"));
    assertEquals(List.of("city"), schema.get("required"));
  }

  @Test
  @DisplayName("execute_转发参数原样_结果包成ToolResult")
  void execute_forwardsArgumentsAndWrapsResult() {
    McpSyncClient client = mock(McpSyncClient.class);
    McpToolAdapter adapter = new McpToolAdapter(client, spec());
    McpSchema.CallToolResult callResult =
        new McpSchema.CallToolResult(List.of(new McpSchema.TextContent("晴 25°C")), false);
    when(client.callTool(any(McpSchema.CallToolRequest.class))).thenReturn(callResult);

    JsonNode input = MAPPER.valueToTree(Map.of("city", "beijing"));
    ToolResult result = adapter.execute(input);

    assertTrue(result.success());
    assertEquals("晴 25°C", result.content());
    verify(client)
        .callTool(
            argThat(
                request ->
                    "weather_now".equals(request.name())
                        && Map.of("city", "beijing").equals(request.arguments())));
  }

  @Test
  @DisplayName("MCP返回isError时_结果包装为可重试失败")
  void execute_returnsRetryableFailureOnToolError() {
    McpSyncClient client = mock(McpSyncClient.class);
    McpToolAdapter adapter = new McpToolAdapter(client, spec());
    McpSchema.CallToolResult callResult =
        new McpSchema.CallToolResult(List.of(new McpSchema.TextContent("boom")), true);
    when(client.callTool(any(McpSchema.CallToolRequest.class))).thenReturn(callResult);

    ToolResult result = adapter.execute(MAPPER.valueToTree(Map.of("city", "beijing")));

    assertFalse(result.success());
    assertTrue(result.retryable());
  }

  @Test
  @DisplayName("调用异常时_结果包装为可重试失败")
  void execute_returnsRetryableFailureOnException() {
    McpSyncClient client = mock(McpSyncClient.class);
    McpToolAdapter adapter = new McpToolAdapter(client, spec());
    when(client.callTool(any(McpSchema.CallToolRequest.class)))
        .thenThrow(new IllegalStateException("connection refused"));

    ToolResult result = adapter.execute(MAPPER.valueToTree(Map.of("city", "beijing")));

    assertFalse(result.success());
    assertTrue(result.retryable());
  }

  private static McpSchema.Tool spec() {
    McpSchema.JsonSchema jsonSchema =
        new McpSchema.JsonSchema(
            "object",
            Map.of("city", Map.of("type", "string")),
            List.of("city"),
            false,
            Map.of(),
            Map.of());
    return new McpSchema.Tool("weather_now", "查询当前天气", jsonSchema);
  }
}
