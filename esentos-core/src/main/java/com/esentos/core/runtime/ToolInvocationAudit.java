package com.esentos.core.runtime;

/**
 * Audit sink for tool execution attempts.
 *
 * @author ESentOS Team
 */
public interface ToolInvocationAudit {

  /**
   * Records one tool invocation audit row.
   *
   * @param record audit payload
   */
  void record(ToolInvocationAuditRecord record);
}
