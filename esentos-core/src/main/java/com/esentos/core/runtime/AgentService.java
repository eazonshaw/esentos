package com.esentos.core.runtime;

import com.esentos.core.profile.Profile;
import com.esentos.core.profile.ProfileRegistry;
import java.util.Objects;

/**
 * Shared entry point for all human and scheduled triggers.
 *
 * @author ESentOS Team
 */
public class AgentService {

  private final ProfileRegistry profileRegistry;
  private final ReActLoop reActLoop;
  private final SessionRepository sessionRepository;

  public AgentService(
      ProfileRegistry profileRegistry, ReActLoop reActLoop, SessionRepository sessionRepository) {
    this.profileRegistry = Objects.requireNonNull(profileRegistry, "profileRegistry");
    this.reActLoop = Objects.requireNonNull(reActLoop, "reActLoop");
    this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
  }

  public String process(Session session, String userMessage) {
    Profile profile = profileRegistry.get(session.profileName());
    ProfileContext.set(profile);
    try {
      String reply = reActLoop.run(session, userMessage, profile);
      sessionRepository.save(session);
      return reply;
    } finally {
      ProfileContext.clear();
    }
  }
}
