package com.esentos.core.runtime;

import com.esentos.core.profile.Profile;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;

/**
 * Narrow model-call port used by the ReAct runtime.
 *
 * @author ESentOS Team
 */
public interface ModelGateway {

  /**
   * Calls the model for one turn.
   *
   * @param sessionId session identifier
   * @param profile active profile
   * @param prompt assembled prompt
   * @return normalized model response
   */
  LlmResponse chat(String sessionId, Profile profile, Prompt prompt);
}
