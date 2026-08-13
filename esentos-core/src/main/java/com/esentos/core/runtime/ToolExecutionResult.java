package com.esentos.core.runtime;

/**
 * Normalized tool execution result that can be fed back into the next model turn.
 *
 * @author ESentOS Team
 */
public record ToolExecutionResult(
    String toolName, String content, boolean success, String errorMessage, boolean retryable) {

  public static ToolExecutionResult success(String toolName, String content) {
    return new ToolExecutionResult(toolName, content, true, null, false);
  }

  public static ToolExecutionResult failure(
      String toolName, String errorMessage, boolean retryable) {
    return new ToolExecutionResult(toolName, "", false, errorMessage, retryable);
  }
}
