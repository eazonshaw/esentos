package com.esentos.tool.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmailNotifyAdapterTest {

  private FakeSmtpServer smtpServer;
  private EmailNotifyAdapter adapter;

  @BeforeEach
  void setUp() throws IOException {
    smtpServer = new FakeSmtpServer();
    adapter = new EmailNotifyAdapter();
  }

  @AfterEach
  void tearDown() throws IOException {
    smtpServer.close();
  }

  private NotifyTarget target(String to) {
    return new NotifyTarget(
        "email",
        Map.of(
            "host",
            "127.0.0.1",
            "port",
            String.valueOf(smtpServer.port()),
            "from",
            "ops@example.com",
            "to",
            to));
  }

  @Test
  @DisplayName("假 SMTP 收到邮件且正文带 content")
  void send_deliversContentAsMessageBody() throws Exception {
    adapter.send(target("team@example.com"), "hello notify");

    List<String> messages = smtpServer.receivedMessages();
    assertEquals(1, messages.size());
    assertTrue(messages.get(0).contains("hello notify"));
  }

  @Test
  @DisplayName("收件人与发件人来自 NotifyTarget.config")
  void send_usesRecipientsAndFromFromConfig() throws Exception {
    adapter.send(target("team@example.com"), "hello notify");

    String message = smtpServer.receivedMessages().get(0);
    assertTrue(message.contains("team@example.com"));
    assertTrue(message.contains("ops@example.com"));
  }

  @Test
  @DisplayName("SMTP 永久失败时异常向上抛")
  void send_propagatesPermanentFailure() {
    smtpServer.rejectRecipients();

    assertThrows(RuntimeException.class, () -> adapter.send(target("team@example.com"), "hello"));
  }

  @Test
  @DisplayName("连接失败时异常向上抛")
  void send_propagatesConnectionFailure() throws IOException {
    int closedPort;
    try (ServerSocket socket = new ServerSocket(0)) {
      closedPort = socket.getLocalPort();
    }
    NotifyTarget unreachable =
        new NotifyTarget(
            "email",
            Map.of(
                "host", "127.0.0.1",
                "port", String.valueOf(closedPort),
                "from", "ops@example.com",
                "to", "team@example.com"));

    assertThrows(RuntimeException.class, () -> adapter.send(unreachable, "hello"));
  }
}
