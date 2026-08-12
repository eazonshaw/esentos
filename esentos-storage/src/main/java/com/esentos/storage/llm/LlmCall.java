package com.esentos.storage.llm;

import java.time.Instant;

/**
 * Persistent audit row for one LLM call.
 *
 * @author ESentOS Team
 */
public record LlmCall(
    Long id,
    String sessionId,
    String provider,
    String model,
    int inputTokens,
    int outputTokens,
    int totalTokens,
    long latencyMillis,
    boolean success,
    String errorMessage,
    Instant createdAt) {

  public static LlmCall create(
      String sessionId,
      String provider,
      String model,
      int inputTokens,
      int outputTokens,
      int totalTokens,
      long latencyMillis,
      boolean success,
      String errorMessage,
      Instant createdAt) {
    return new LlmCall(
        null,
        sessionId,
        provider,
        model,
        inputTokens,
        outputTokens,
        totalTokens,
        latencyMillis,
        success,
        errorMessage,
        createdAt);
  }
}
