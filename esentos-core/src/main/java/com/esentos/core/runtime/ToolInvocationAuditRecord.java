package com.esentos.core.runtime;

import java.time.Instant;

/** Runtime-level audit record for one tool invocation. */
public record ToolInvocationAuditRecord(
    String sessionId,
    String toolName,
    String argumentsJson,
    String result,
    long latencyMillis,
    boolean success,
    String errorMessage,
    Instant createdAt) {}
