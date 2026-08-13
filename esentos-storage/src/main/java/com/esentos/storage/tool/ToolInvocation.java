package com.esentos.storage.tool;

import java.time.Instant;

/**
 * Persistent audit row for one tool invocation.
 *
 * @author ESentOS Team
 */
public record ToolInvocation(
    Long id,
    String sessionId,
    String toolName,
    String argumentsJson,
    String result,
    long latencyMillis,
    boolean success,
    String errorMessage,
    Instant createdAt) {

  public static ToolInvocation create(
      String sessionId,
      String toolName,
      String argumentsJson,
      String result,
      long latencyMillis,
      boolean success,
      String errorMessage,
      Instant createdAt) {
    return new ToolInvocation(
        null,
        sessionId,
        toolName,
        argumentsJson,
        result,
        latencyMillis,
        success,
        errorMessage,
        createdAt);
  }
}
