package com.esentos.core.runtime;

import java.util.Optional;

/**
 * Persistence port for accumulated session state.
 *
 * @author ESentOS Team
 */
public interface SessionRepository {

  /**
   * Saves the current session snapshot.
   *
   * @param session session snapshot
   */
  void save(Session session);

  /**
   * Finds a session by its stable identifier.
   *
   * @param sessionId session identifier
   * @return matching session when present
   */
  default Optional<Session> findById(String sessionId) {
    return Optional.empty();
  }
}
