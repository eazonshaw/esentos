package com.esentos.storage.tool;

/**
 * Audit sink for tool invocation rows.
 *
 * @author ESentOS Team
 */
public interface ToolInvocationRecorder {

  /**
   * Records one tool invocation audit row.
   *
   * @param toolInvocation invocation audit row
   */
  void record(ToolInvocation toolInvocation);
}
