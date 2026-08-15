package com.esentos.channel.cli;

import com.esentos.core.runtime.AgentService;
import com.esentos.core.runtime.Session;
import com.esentos.core.runtime.SessionManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Stdin/stdout channel that delegates every non-command line to AgentService.
 *
 * @author ESentOS Team
 */
public final class CliChannel {

  private final SessionManager sessionManager;
  private final BiFunction<Session, String, String> messageProcessor;
  private final String userId;
  private final String profileName;
  private final BufferedReader input;
  private final PrintWriter output;

  public CliChannel(
      SessionManager sessionManager,
      AgentService agentService,
      String userId,
      String profileName,
      BufferedReader input,
      PrintWriter output) {
    this(sessionManager, agentService::process, userId, profileName, input, output);
  }

  CliChannel(
      SessionManager sessionManager,
      BiFunction<Session, String, String> messageProcessor,
      String userId,
      String profileName,
      BufferedReader input,
      PrintWriter output) {
    this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
    this.messageProcessor = Objects.requireNonNull(messageProcessor, "messageProcessor");
    this.userId = Objects.requireNonNull(userId, "userId");
    this.profileName = Objects.requireNonNull(profileName, "profileName");
    this.input = Objects.requireNonNull(input, "input");
    this.output = Objects.requireNonNull(output, "output");
  }

  public void run() throws IOException {
    Session session = sessionManager.getOrCreate("cli", userId, profileName);
    while (true) {
      output.print("> ");
      output.flush();
      String line = input.readLine();
      if (line == null || "/quit".equals(line.trim())) {
        return;
      }
      output.println(messageProcessor.apply(session, line));
      output.flush();
    }
  }
}
