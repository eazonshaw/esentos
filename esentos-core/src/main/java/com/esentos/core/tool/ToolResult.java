package com.esentos.core.tool;

/**
 * Normalized result of one tool execution.
 *
 * @param success whether the execution succeeded
 * @param content result content on success
 * @param errorMessage failure reason, meaningful when {@code success} is false
 * @param retryable whether the ReAct loop should consider retrying on failure
 * @author ESentOS Team
 */
public record ToolResult(boolean success, String content, String errorMessage, boolean retryable) {

  public static ToolResult success(String content) {
    return new ToolResult(true, content, null, false);
  }

  public static ToolResult failure(String errorMessage, boolean retryable) {
    return new ToolResult(false, "", errorMessage, retryable);
  }
}
