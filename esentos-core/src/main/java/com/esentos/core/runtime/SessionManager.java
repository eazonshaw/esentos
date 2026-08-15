package com.esentos.core.runtime;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

/**
 * Owns session identity normalization and stable session id generation.
 *
 * @author ESentOS Team
 */
public final class SessionManager {

  private final SessionRepository repository;

  public SessionManager(SessionRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository");
  }

  public Session getOrCreate(String channel, String userId, String profileName) {
    String normalizedChannel = required(channel, "channel");
    String normalizedUserId = required(userId, "userId");
    String normalizedProfile = required(profileName, "profileName");
    String sessionId = sessionId(normalizedChannel, normalizedUserId, normalizedProfile);
    return repository
        .findById(sessionId)
        .orElseGet(
            () -> {
              Session session =
                  new Session(
                      sessionId,
                      normalizedProfile,
                      normalizedChannel,
                      normalizedUserId,
                      java.time.Instant.now(),
                      java.time.Instant.now(),
                      null,
                      "active");
              repository.save(session);
              return session;
            });
  }

  public Optional<Session> get(String sessionId) {
    return repository.findById(required(sessionId, "sessionId"));
  }

  public void save(Session session) {
    repository.save(Objects.requireNonNull(session, "session"));
  }

  static String sessionId(String channel, String userId, String profileName) {
    String source =
        required(channel, "channel")
            + "\u0000"
            + required(userId, "userId")
            + "\u0000"
            + required(profileName, "profileName");
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8));
      return "session-" + HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable", exception);
    }
  }

  private static String required(String value, String name) {
    String normalized = Objects.requireNonNull(value, name).trim();
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException(name + " must not be blank");
    }
    return normalized;
  }
}
