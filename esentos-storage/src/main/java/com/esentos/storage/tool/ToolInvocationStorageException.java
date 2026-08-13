package com.esentos.storage.tool;

/**
 * Raised when tool invocation audit persistence fails.
 *
 * @author ESentOS Team
 */
public class ToolInvocationStorageException extends RuntimeException {

  public ToolInvocationStorageException(String message, Throwable cause) {
    super(message, cause);
  }
}
