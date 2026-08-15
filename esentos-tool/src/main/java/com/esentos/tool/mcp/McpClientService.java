package com.esentos.tool.mcp;

import com.esentos.tool.ToolRegistry;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

/**
 * Connects configured MCP servers and registers their tools into the shared registry.
 *
 * <p>A failing or unsupported server is logged as a warning and skipped: external availability is
 * never allowed to become the availability of this system.
 *
 * @author ESentOS Team
 */
public class McpClientService implements AutoCloseable {

  private static final Logger LOGGER = LoggerFactory.getLogger(McpClientService.class);
  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
  private static final String TRANSPORT_STDIO = "stdio";
  private static final String ENV_PREFIX = "${";
  private static final String ENV_SUFFIX = "}";

  private final ToolRegistry registry;
  private final Path configPath;
  private final Function<McpServerConfig, McpSyncClient> clientFactory;
  private final List<McpSyncClient> clients = new ArrayList<>();

  public McpClientService(ToolRegistry registry, Path configPath) {
    this(registry, configPath, McpClientService::defaultClient);
  }

  public McpClientService(
      ToolRegistry registry,
      Path configPath,
      Function<McpServerConfig, McpSyncClient> clientFactory) {
    this.registry = Objects.requireNonNull(registry, "registry");
    this.configPath = Objects.requireNonNull(configPath, "configPath");
    this.clientFactory = Objects.requireNonNull(clientFactory, "clientFactory");
  }

  /** Connects every configured server and registers its tools; failures only warn and skip. */
  @SuppressFBWarnings(value = "CRLF_INJECTION_LOGS", justification = "日志参数已通过 sanitize 去除 CR/LF")
  public void connectAll() {
    for (McpServerConfig config : loadConfigs()) {
      try {
        connectOne(config);
      } catch (RuntimeException e) {
        LOGGER.warn("MCP server {} 连接失败，跳过它的工具", sanitize(config.name()), e);
      }
    }
  }

  @Override
  public void close() {
    for (McpSyncClient client : clients) {
      try {
        client.close();
      } catch (RuntimeException e) {
        LOGGER.warn("MCP client 关闭失败", e);
      }
    }
    clients.clear();
  }

  private void connectOne(McpServerConfig config) {
    if (!TRANSPORT_STDIO.equals(config.transport())) {
      LOGGER.warn(
          "MCP server {} transport {} 暂不支持，跳过",
          sanitize(config.name()),
          sanitize(config.transport()));
      return;
    }
    McpSyncClient client = clientFactory.apply(config);
    clients.add(client);
    for (McpSchema.Tool tool : client.listTools().tools()) {
      registry.register(new McpToolAdapter(client, tool));
    }
  }

  private List<McpServerConfig> loadConfigs() {
    if (Files.notExists(configPath)) {
      return List.of();
    }
    Object parsed;
    try {
      parsed = new Yaml().load(Files.readString(configPath));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read MCP server config: " + configPath, e);
    }
    if (!(parsed instanceof Map<?, ?> root)) {
      return List.of();
    }
    Object rawServers = root.get("servers");
    if (!(rawServers instanceof List<?> servers)) {
      return List.of();
    }
    List<McpServerConfig> result = new ArrayList<>();
    for (Object item : servers) {
      if (!(item instanceof Map<?, ?> map)) {
        LOGGER.warn("MCP server 配置项格式错误，跳过");
        continue;
      }
      try {
        result.add(toConfig(stringifyKeys(map)));
      } catch (RuntimeException e) {
        LOGGER.warn("MCP server 配置无效，跳过", e);
      }
    }
    return result;
  }

  private static McpServerConfig toConfig(Map<String, Object> values) {
    String name = stringValue(values.get("name"));
    String transport = stringValue(values.get("transport"));
    String command = stringValue(values.get("command"));
    if (name == null || name.isBlank() || command == null || command.isBlank()) {
      throw new IllegalArgumentException("MCP server name/command 必填");
    }
    Map<String, String> env = new LinkedHashMap<>();
    Object rawEnv = values.get("env");
    if (rawEnv instanceof Map<?, ?> envMap) {
      for (Map.Entry<?, ?> entry : envMap.entrySet()) {
        env.put(String.valueOf(entry.getKey()), resolveEnv(String.valueOf(entry.getValue())));
      }
    }
    return new McpServerConfig(name, transport, command, env);
  }

  private static String resolveEnv(String value) {
    if (value.startsWith(ENV_PREFIX) && value.endsWith(ENV_SUFFIX)) {
      String key = value.substring(2, value.length() - 1);
      String resolved = System.getenv(key);
      if (resolved == null) {
        throw new IllegalArgumentException("环境变量未设置: " + key);
      }
      return resolved;
    }
    return value;
  }

  private static String stringValue(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private static String sanitize(String value) {
    return value == null ? "null" : value.replace('\r', '_').replace('\n', '_');
  }

  private static Map<String, Object> stringifyKeys(Map<?, ?> map) {
    Map<String, Object> result = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      result.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    return result;
  }

  private static McpSyncClient defaultClient(McpServerConfig config) {
    String[] tokens = config.command().trim().split("\\s+");
    ServerParameters parameters =
        ServerParameters.builder(tokens[0])
            .args(Arrays.copyOfRange(tokens, 1, tokens.length))
            .env(config.env())
            .build();
    return McpClient.sync(new StdioClientTransport(parameters))
        .requestTimeout(REQUEST_TIMEOUT)
        .build();
  }
}
