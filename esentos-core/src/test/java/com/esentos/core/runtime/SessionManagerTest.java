package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionManagerTest {

  @Test
  @DisplayName("同一三元组重复 getOrCreate 返回同一 Session")
  void getOrCreateWithSameIdentity_returnsSameSession() {
    InMemorySessionRepository repository = new InMemorySessionRepository();
    SessionManager manager = new SessionManager(repository);

    Session first = manager.getOrCreate("cli", "wang", "default");
    Session second = manager.getOrCreate("cli", "wang", "default");

    assertEquals(first.id(), second.id());
    assertEquals(1, repository.sessions.size());
  }

  @Test
  @DisplayName("channel、user、profile 任一变化都会隔离 Session")
  void getOrCreateWithDifferentIdentity_createsDifferentSession() {
    SessionManager manager = new SessionManager(new InMemorySessionRepository());

    Session first = manager.getOrCreate("cli", "wang", "default");
    Session otherChannel = manager.getOrCreate("web", "wang", "default");
    Session otherUser = manager.getOrCreate("cli", "li", "default");
    Session otherProfile = manager.getOrCreate("cli", "wang", "ops");

    assertNotEquals(first.id(), otherChannel.id());
    assertNotEquals(first.id(), otherUser.id());
    assertNotEquals(first.id(), otherProfile.id());
  }

  @Test
  @DisplayName("空身份字段失败关闭")
  void getOrCreateWithBlankIdentity_rejectsRequest() {
    SessionManager manager = new SessionManager(new InMemorySessionRepository());

    assertThrows(IllegalArgumentException.class, () -> manager.getOrCreate("cli", " ", "default"));
  }

  private static final class InMemorySessionRepository implements SessionRepository {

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
