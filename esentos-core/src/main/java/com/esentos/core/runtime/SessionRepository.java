package com.esentos.core.runtime;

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
}
