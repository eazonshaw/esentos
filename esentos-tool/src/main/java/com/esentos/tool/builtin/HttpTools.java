package com.esentos.tool.builtin;

import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.esentos.tool.sandbox.ActionType;
import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Built-in HTTP tools: {@code http_get} and {@code http_post}.
 *
 * <p>Each tool enforces {@code HTTP_REQUEST} sandbox checks before any real request.
 *
 * @author ESentOS Team
 */
public final class HttpTools {

  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  private static final int MIN_ERROR_STATUS = 400;

  private final Sandbox sandbox;
  private final HttpClient httpClient;

  public HttpTools(Sandbox sandbox) {
    this(sandbox, HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
  }

  public HttpTools(Sandbox sandbox, HttpClient httpClient) {
    this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
    this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
  }

  public OryxTool httpGetTool() {
    return new HttpTool("http_get", "发起一个 HTTP GET 请求，返回响应体", schema("url"), this::doGet);
  }

  public OryxTool httpPostTool() {
    return new HttpTool(
        "http_post", "发起一个 HTTP POST 请求，返回响应体", schema("url", "body"), this::doPost);
  }

  public List<OryxTool> all() {
    return List.of(httpGetTool(), httpPostTool());
  }

  private ToolResult doGet(JsonNode input) {
    String url = requiredText(input, "url");
    sandbox.enforce(new SandboxAction(ActionType.HTTP_REQUEST, url));
    HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET().build();
    return send(request);
  }

  private ToolResult doPost(JsonNode input) {
    String url = requiredText(input, "url");
    String body = requiredText(input, "body");
    sandbox.enforce(new SandboxAction(ActionType.HTTP_REQUEST, url));
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(TIMEOUT)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    return send(request);
  }

  private ToolResult send(HttpRequest request) {
    try {
      HttpResponse<String> response =
          httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() >= MIN_ERROR_STATUS) {
        return ToolResult.failure("HTTP " + response.statusCode() + ": " + response.body(), false);
      }
      return ToolResult.success(response.body());
    } catch (IOException e) {
      return ToolResult.failure("HTTP 请求失败: " + e.getMessage(), true);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return ToolResult.failure("HTTP 请求被中断", true);
    }
  }

  private static String requiredText(JsonNode input, String field) {
    JsonNode node = input.get(field);
    if (node == null || !node.isTextual() || node.asText().isBlank()) {
      throw new IllegalArgumentException("缺少参数: " + field);
    }
    return node.asText();
  }

  private static Map<String, Object> schema(String... requiredFields) {
    Map<String, Object> properties = new LinkedHashMap<>();
    for (String field : requiredFields) {
      properties.put(field, Map.of("type", "string"));
    }
    return Map.of("type", "object", "properties", properties, "required", List.of(requiredFields));
  }

  private record HttpTool(
      String name,
      String description,
      Map<String, Object> inputSchema,
      Function<JsonNode, ToolResult> executor)
      implements OryxTool {

    @Override
    public String getName() {
      return name;
    }

    @Override
    public String getDescription() {
      return description;
    }

    @Override
    public Map<String, Object> getInputSchema() {
      return inputSchema;
    }

    @Override
    public ToolResult execute(JsonNode input) {
      return executor.apply(input);
    }
  }
}
