package com.esentos.provider;

import com.esentos.core.provider.LlmResponse;

/**
 * Internal model client port implemented by concrete Spring AI adapters later.
 *
 * @author ESentOS Team
 */
@FunctionalInterface
public interface ModelClient {

  /**
   * Executes one model call.
   *
   * @param request model request
   * @return normalized model response
   */
  LlmResponse call(ModelRequest request);
}
