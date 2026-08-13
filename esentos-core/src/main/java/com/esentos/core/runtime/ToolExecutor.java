package com.esentos.core.runtime;

import com.esentos.core.provider.LlmResponse;

/**
 * Executes model-requested tool calls under ESentOS control.
 *
 * @author ESentOS Team
 */
public interface ToolExecutor {

  /**
   * Executes one model-requested tool call.
   *
   * @param sessionId session identifier
   * @param toolCall normalized tool call payload
   * @return normalized execution result
   */
  ToolExecutionResult execute(String sessionId, LlmResponse.ToolCall toolCall);
}
