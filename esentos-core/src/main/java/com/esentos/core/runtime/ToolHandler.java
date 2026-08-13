package com.esentos.core.runtime;

/**
 * Minimal executable tool contract used until the full Tool system lands.
 *
 * @author ESentOS Team
 */
public interface ToolHandler {

  /**
   * Returns the registered tool name.
   *
   * @return tool name
   */
  String name();

  /**
   * Executes one tool invocation.
   *
   * @param argumentsJson model-supplied arguments as JSON
   * @return execution result content
   */
  String execute(String argumentsJson);
}
