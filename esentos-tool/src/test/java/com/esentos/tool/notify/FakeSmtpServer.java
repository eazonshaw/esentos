package com.esentos.tool.notify;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal local SMTP server for tests: accepts one connection at a time and captures DATA bodies.
 *
 * <p>Test-only helper; deliberately not a general SMTP implementation.
 */
final class FakeSmtpServer implements AutoCloseable {

  private final ServerSocket serverSocket;
  private final Thread acceptThread;
  private final List<String> messages = new ArrayList<>();
  private volatile boolean rejectRecipients;

  FakeSmtpServer() throws IOException {
    serverSocket = new ServerSocket(0);
    acceptThread = new Thread(this::acceptLoop, "fake-smtp");
    acceptThread.setDaemon(true);
    acceptThread.start();
  }

  int port() {
    return serverSocket.getLocalPort();
  }

  void rejectRecipients() {
    this.rejectRecipients = true;
  }

  List<String> receivedMessages() {
    synchronized (messages) {
      return List.copyOf(messages);
    }
  }

  private void acceptLoop() {
    while (!serverSocket.isClosed()) {
      try (Socket socket = serverSocket.accept()) {
        handle(socket);
      } catch (IOException ignored) {
        return;
      }
    }
  }

  private void handle(Socket socket) throws IOException {
    try (BufferedReader reader =
            new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        Writer writer = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)) {
      writer.write("220 fake ESMTP\r\n");
      writer.flush();
      String line;
      boolean inData = false;
      StringBuilder data = new StringBuilder();
      while ((line = reader.readLine()) != null) {
        if (inData) {
          if (".".equals(line)) {
            writer.write("250 OK\r\n");
            writer.flush();
            synchronized (messages) {
              messages.add(data.toString());
            }
            data.setLength(0);
            inData = false;
          } else {
            if (data.length() > 0) {
              data.append('\n');
            }
            data.append(line);
          }
          continue;
        }
        String upper = line.toUpperCase();
        if (upper.startsWith("EHLO") || upper.startsWith("HELO")) {
          writer.write("250-fake\r\n250 8BITMIME\r\n");
        } else if (upper.startsWith("MAIL FROM")) {
          writer.write("250 OK\r\n");
        } else if (upper.startsWith("RCPT TO")) {
          writer.write(rejectRecipients ? "550 recipient rejected\r\n" : "250 OK\r\n");
        } else if (upper.startsWith("DATA")) {
          writer.write("354 End data with <CR><LF>.<CR><LF>\r\n");
          inData = true;
        } else if (upper.startsWith("QUIT")) {
          writer.write("221 Bye\r\n");
          writer.flush();
          return;
        } else {
          writer.write("250 OK\r\n");
        }
        writer.flush();
      }
    }
  }

  @Override
  public void close() throws IOException {
    serverSocket.close();
  }
}
