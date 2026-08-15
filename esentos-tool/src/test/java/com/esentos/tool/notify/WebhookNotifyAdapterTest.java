package com.esentos.tool.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

class WebhookNotifyAdapterTest {

  private MockWebServer server;
  private WebhookNotifyAdapter adapter;

  @BeforeEach
  void setUp() throws IOException {
    server = new MockWebServer();
    server.start();
    adapter = new WebhookNotifyAdapter(RestClient.create());
  }

  @AfterEach
  void tearDown() throws IOException {
    server.shutdown();
  }

  @Test
  @DisplayName("发送后假 webhook 收到 POST 且 body 带 content")
  void send_postsContentInBody() throws Exception {
    server.enqueue(new MockResponse().setResponseCode(200));
    NotifyTarget target =
        new NotifyTarget("webhook", Map.of("url", server.url("/hook").toString()));

    adapter.send(target, "hello");

    RecordedRequest request = server.takeRequest();
    assertEquals("POST", request.getMethod());
    assertEquals("/hook", request.getPath());
    assertTrue(request.getBody().readUtf8().contains("\"hello\""));
  }

  @Test
  @DisplayName("URL 来自 NotifyTarget.config 而非硬编码")
  void send_usesUrlFromTargetConfig() throws Exception {
    server.enqueue(new MockResponse().setResponseCode(200));
    NotifyTarget target =
        new NotifyTarget("webhook", Map.of("url", server.url("/configured-target").toString()));

    adapter.send(target, "hello");

    assertEquals("/configured-target", server.takeRequest().getPath());
  }

  @Test
  @DisplayName("webhook 返回 5xx 时异常向上抛")
  void send_propagatesServerError() {
    server.enqueue(new MockResponse().setResponseCode(500));
    NotifyTarget target =
        new NotifyTarget("webhook", Map.of("url", server.url("/hook").toString()));

    assertThrows(HttpServerErrorException.class, () -> adapter.send(target, "hello"));
  }
}
