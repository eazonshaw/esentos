package com.esentos.tool.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.esentos.tool.ToolRegistry;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class McpClientServiceTest {

  @TempDir Path tempDir;

  @Test
  @DisplayName("某个MCP_server失联_不能拖垮启动和其他工具")
  void unreachableServer_doesNotBreakStartupOrOtherTools() throws Exception {
    Path config = writeConfig(tempDir, "good", "bad");
    ToolRegistry registry = new ToolRegistry(List.of());
    McpSyncClient goodClient = mock(McpSyncClient.class);
    McpSyncClient badClient = mock(McpSyncClient.class);
    when(goodClient.listTools())
        .thenReturn(new McpSchema.ListToolsResult(List.of(tool("good_mcp_tool")), null));
    when(badClient.listTools()).thenThrow(new IllegalStateException("connection refused"));

    McpClientService service =
        new McpClientService(
            registry, config, cfg -> cfg.name().equals("good") ? goodClient : badClient);
    service.connectAll();

    assertTrue(registry.contains("good_mcp_tool"));
    assertFalse(registry.contains("bad_mcp_tool"));
  }

  @Test
  @DisplayName("transport非stdio时WARN跳过")
  void nonStdioTransport_isSkipped() throws Exception {
    Path config = writeConfigWithTransport(tempDir, "sse-server", "sse");
    ToolRegistry registry = new ToolRegistry(List.of());

    McpClientService service =
        new McpClientService(registry, config, cfg -> mock(McpSyncClient.class));
    service.connectAll();

    assertEquals(0, registry.all().size());
  }

  private static Path writeConfig(Path dir, String... names) throws IOException {
    StringBuilder yaml = new StringBuilder("servers:\n");
    for (String name : names) {
      yaml.append("  - name: ")
          .append(name)
          .append('\n')
          .append("    transport: stdio\n")
          .append("    command: fake-mcp-server\n")
          .append("    env: {}\n");
    }
    Path file = dir.resolve("mcp_servers.yaml");
    Files.writeString(file, yaml.toString());
    return file;
  }

  private static Path writeConfigWithTransport(Path dir, String name, String transport)
      throws IOException {
    Path file = dir.resolve("mcp_servers.yaml");
    Files.writeString(
        file,
        "servers:\n"
            + "  - name: "
            + name
            + "\n"
            + "    transport: "
            + transport
            + "\n"
            + "    command: fake-mcp-server\n"
            + "    env: {}\n");
    return file;
  }

  private static McpSchema.Tool tool(String name) {
    return new McpSchema.Tool(
        name,
        "测试 MCP 工具",
        new McpSchema.JsonSchema(
            "object",
            Map.of("q", Map.of("type", "string")),
            List.of("q"),
            false,
            Map.of(),
            Map.of()));
  }
}
