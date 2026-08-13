package com.esentos.core.runtime;

import com.esentos.core.provider.LlmResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Minimal synchronous tool executor with success and failure audit.
 *
 * @author ESentOS Team
 */
public class DefaultToolExecutor implements ToolExecutor {

  private final Map<String, ToolHandler> handlersByName;
  private final ToolInvocationAudit audit;
  private final Clock clock;

  public DefaultToolExecutor(Iterable<ToolHandler> handlers, ToolInvocationAudit audit) {
    this(handlers, audit, Clock.systemUTC());
  }

  public DefaultToolExecutor(
      Iterable<ToolHandler> handlers, ToolInvocationAudit audit, Clock clock) {
    this.handlersByName =
        java.util.stream.StreamSupport.stream(handlers.spliterator(), false)
            .collect(Collectors.toUnmodifiableMap(ToolHandler::name, Function.identity()));
    this.audit = Objects.requireNonNull(audit, "audit");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public ToolExecutionResult execute(String sessionId, LlmResponse.ToolCall toolCall) {
    ToolHandler handler = handlersByName.get(toolCall.name());
    if (handler == null) {
      ToolNotFoundException exception = new ToolNotFoundException(toolCall.name());
      record(sessionId, toolCall, "", false, exception.getMessage(), clock.instant());
      throw exception;
    }
    Instant startedAt = clock.instant();
    try {
      String result = handler.execute(toolCall.argumentsJson());
      record(sessionId, toolCall, result, true, null, startedAt);
      return ToolExecutionResult.success(toolCall.name(), result);
    } catch (RuntimeException e) {
      record(sessionId, toolCall, "", false, e.getMessage(), startedAt);
      return ToolExecutionResult.failure(toolCall.name(), e.getMessage(), true);
    }
  }

  private void record(
      String sessionId,
      LlmResponse.ToolCall toolCall,
      String result,
      boolean success,
      String errorMessage,
      Instant startedAt) {
    Instant finishedAt = clock.instant();
    audit.record(
        new ToolInvocationAuditRecord(
            sessionId,
            toolCall.name(),
            toolCall.argumentsJson(),
            result,
            Math.max(0L, finishedAt.toEpochMilli() - startedAt.toEpochMilli()),
            success,
            errorMessage,
            finishedAt));
  }
}
