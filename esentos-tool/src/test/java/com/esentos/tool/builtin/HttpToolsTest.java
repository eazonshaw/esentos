package com.esentos.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.tool.ToolResult;
import com.esentos.tool.TestSandbox;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HttpToolsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private HttpServer server;
  private String baseUrl;

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/echo",
        exchange -> {
          byte[] body = exchange.getRequestBody().readAllBytes();
          byte[] response = body.length == 0 ? "pong".getBytes(StandardCharsets.UTF_8) : body;
          exchange.sendResponseHeaders(200, response.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(response);
          }
        });
    server.start();
    baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  @Test
  @DisplayName("http_get_应能取回响应")
  void httpGet_returnsResponseBody() {
    TestSandbox sandbox = new TestSandbox(List.of(), Set.of(), Set.of("127.0.0.1"));
    HttpTools httpTools = new HttpTools(sandbox);

    ToolResult result = httpTools.httpGetTool().execute(json(Map.of("url", baseUrl + "/echo")));

    assertTrue(result.success());
    assertEquals("pong", result.content());
  }

  @Test
  @DisplayName("http_post_应能把请求体发送给目标")
  void httpPost_sendsBody() {
    TestSandbox sandbox = new TestSandbox(List.of(), Set.of(), Set.of("127.0.0.1"));
    HttpTools httpTools = new HttpTools(sandbox);

    ToolResult result =
        httpTools
            .httpPostTool()
            .execute(json(Map.of("url", baseUrl + "/echo", "body", "{\"k\":\"v\"}")));

    assertTrue(result.success());
    assertEquals("{\"k\":\"v\"}", result.content());
  }

  @Test
  @DisplayName("http_get_命中白名单外域名应被拦下")
  void outsideWhitelistDomain_isBlocked() {
    TestSandbox sandbox = new TestSandbox(List.of(), Set.of(), Set.of("127.0.0.1"));
    HttpTools httpTools = new HttpTools(sandbox);

    assertThrows(
        RuntimeException.class,
        () -> httpTools.httpGetTool().execute(json(Map.of("url", "https://evil.example.com/x"))));
  }

  private static JsonNode json(Map<String, Object> values) {
    return MAPPER.valueToTree(values);
  }
}
