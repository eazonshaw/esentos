package com.esentos.channel.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.esentos.core.runtime.Session;
import com.esentos.core.runtime.SessionManager;
import com.esentos.core.runtime.SessionRepository;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CliChannelTest {

  @Test
  @DisplayName("多轮输入委托 Agent 并由 quit 结束")
  void run_delegatesLinesUntilQuit() throws Exception {
    RecordingRepository repository = new RecordingRepository();
    SessionManager manager = new SessionManager(repository);
    int[] calls = {0};
    StringWriter buffer = new StringWriter();
    CliChannel channel =
        new CliChannel(
            manager,
            (session, message) -> {
              calls[0]++;
              return message;
            },
            "wang",
            "default",
            new BufferedReader(new StringReader("hello\nworld\n/quit\n")),
            new PrintWriter(buffer));

    channel.run();

    assertEquals(2, calls[0]);
    assertEquals("wang", repository.sessions.values().iterator().next().userId());
  }

  private static final class RecordingRepository implements SessionRepository {

    private final Map<String, Session> sessions = new HashMap<>();

    @Override
    public void save(Session session) {
      sessions.put(session.id(), session);
    }

    @Override
    public Optional<Session> findById(String sessionId) {
      return Optional.ofNullable(sessions.get(sessionId));
    }
  }
}
