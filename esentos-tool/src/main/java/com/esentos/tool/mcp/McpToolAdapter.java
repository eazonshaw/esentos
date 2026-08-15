package com.esentos.tool.mcp;

import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapts one MCP tool into the unified {@link OryxTool} contract.
 *
 * <p>Execution forwards the arguments over the MCP protocol and wraps the result; a failed or
 * exceptional call becomes a retryable failure instead of crashing the caller.
 *
 * @author ESentOS Team
 */
public class McpToolAdapter implements OryxTool {

  private static final Logger LOGGER = LoggerFactory.getLogger(McpToolAdapter.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final McpSyncClient client;
  private final McpSchema.Tool spec;

  @SuppressFBWarnings(
      value = "EI_EXPOSE_REP2",
      justification = "MCP 客户端是长生命周期连接句柄，由 McpClientService 统一管理生命周期")
  public McpToolAdapter(McpSyncClient client, McpSchema.Tool spec) {
    this.client = client;
    this.spec = spec;
  }

  @Override
  public String getName() {
    return spec.name();
  }

  @Override
  public String getDescription() {
    return spec.description() == null ? "" : spec.description();
  }

  @Override
  public Map<String, Object> getInputSchema() {
    McpSchema.JsonSchema schema = spec.inputSchema();
    if (schema == null) {
      return Map.of();
    }
    Map<String, Object> result = new LinkedHashMap<>();
    if (schema.type() != null) {
      result.put("type", schema.type());
    }
    if (schema.properties() != null && !schema.properties().isEmpty()) {
      result.put("properties", schema.properties());
    }
    if (schema.required() != null && !schema.required().isEmpty()) {
      result.put("required", schema.required());
    }
    if (schema.additionalProperties() != null) {
      result.put("additionalProperties", schema.additionalProperties());
    }
    if (schema.defs() != null && !schema.defs().isEmpty()) {
      result.put("defs", schema.defs());
    }
    if (schema.definitions() != null && !schema.definitions().isEmpty()) {
      result.put("definitions", schema.definitions());
    }
    return result;
  }

  @Override
  @SuppressFBWarnings(value = "CRLF_INJECTION_LOGS", justification = "日志参数已通过 sanitize 去除 CR/LF")
  public ToolResult execute(JsonNode input) {
    try {
      Map<String, Object> arguments =
          MAPPER.convertValue(input, new TypeReference<Map<String, Object>>() {});
      McpSchema.CallToolResult result =
          client.callTool(new McpSchema.CallToolRequest(spec.name(), arguments));
      String content = textContent(result);
      if (Boolean.TRUE.equals(result.isError())) {
        return ToolResult.failure(
            content == null || content.isBlank() ? "MCP 调用失败" : content, true);
      }
      return ToolResult.success(content == null ? "" : content);
    } catch (RuntimeException e) {
      LOGGER.warn("MCP tool {} 调用失败", sanitize(spec.name()), e);
      return ToolResult.failure("MCP 调用失败", true);
    }
  }

  private static String sanitize(String value) {
    return value == null ? "null" : value.replace('\r', '_').replace('\n', '_');
  }

  private static String textContent(McpSchema.CallToolResult result) {
    if (result.content() == null) {
      return "";
    }
    return result.content().stream()
        .filter(McpSchema.TextContent.class::isInstance)
        .map(content -> ((McpSchema.TextContent) content).text())
        .collect(Collectors.joining("\n"));
  }
}
