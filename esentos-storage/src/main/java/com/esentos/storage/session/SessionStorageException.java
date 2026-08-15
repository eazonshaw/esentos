package com.esentos.storage.session;

/**
 * Signals a session persistence failure.
 *
 * @author ESentOS Team
 */
public final class SessionStorageException extends RuntimeException {

  public SessionStorageException(String message, Throwable cause) {
    super(message, cause);
  }
}
