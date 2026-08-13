package com.esentos.core.runtime;

/**
 * Raised when explicitly referenced prompt context cannot be loaded.
 *
 * @author ESentOS Team
 */
public class ContextLoadException extends RuntimeException {

  public ContextLoadException(String message) {
    super(message);
  }

  public ContextLoadException(String message, Throwable cause) {
    super(message, cause);
  }
}
