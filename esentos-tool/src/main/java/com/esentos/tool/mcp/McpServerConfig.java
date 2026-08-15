package com.esentos.tool.mcp;

import java.util.Map;

/**
 * One MCP server declaration from {@code .oryxos/mcp_servers.yaml}.
 *
 * @param name server name used in logs and diagnostics
 * @param transport transport kind; the core stage supports {@code stdio} only
 * @param command command line used to start the server (first token is the executable)
 * @param env environment variables passed to the server process
 * @author ESentOS Team
 */
public record McpServerConfig(
    String name, String transport, String command, Map<String, String> env) {

  public McpServerConfig {
    env = env == null ? Map.of() : Map.copyOf(env);
  }
}
