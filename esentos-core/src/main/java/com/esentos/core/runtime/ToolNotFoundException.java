package com.esentos.core.runtime;

/**
 * Raised when the model requests a tool that is not registered.
 *
 * @author ESentOS Team
 */
public class ToolNotFoundException extends RuntimeException {

  public ToolNotFoundException(String toolName) {
    super("Tool not found: " + toolName);
  }
}
