package com.esentos.storage.tool;

import java.util.List;

/**
 * Repository for tool invocation audit rows.
 *
 * @author ESentOS Team
 */
public interface ToolInvocationRepository extends ToolInvocationRecorder {

  /**
   * Saves one tool invocation audit row.
   *
   * @param toolInvocation invocation audit row
   * @return saved row including generated id when available
   */
  ToolInvocation save(ToolInvocation toolInvocation);

  /**
   * Finds tool invocation rows for one session.
   *
   * @param sessionId session id
   * @return matching invocation rows ordered by insertion
   */
  List<ToolInvocation> findBySessionId(String sessionId);

  /**
   * Records one tool invocation audit row.
   *
   * @param toolInvocation invocation audit row
   */
  @Override
  default void record(ToolInvocation toolInvocation) {
    save(toolInvocation);
  }
}
