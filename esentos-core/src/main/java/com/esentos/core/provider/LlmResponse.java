package com.esentos.core.provider;

import java.util.List;

/**
 * Normalized model response returned to the ReAct loop.
 *
 * @author ESentOS Team
 */
public record LlmResponse(String content, Usage usage, List<ToolCall> toolCalls) {

  public LlmResponse {
    toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
  }

  public record Usage(Integer inputTokens, Integer outputTokens, Integer totalTokens) {}

  public record ToolCall(String name, String argumentsJson) {}
}
