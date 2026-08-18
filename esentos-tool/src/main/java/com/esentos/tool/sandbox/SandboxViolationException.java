package com.esentos.tool.sandbox;

/**
 * Raised when a side-effecting action violates sandbox policy.
 *
 * @author ESentOS Team
 */
public class SandboxViolationException extends RuntimeException {

  public SandboxViolationException(String message) {
    super(message);
  }
}
