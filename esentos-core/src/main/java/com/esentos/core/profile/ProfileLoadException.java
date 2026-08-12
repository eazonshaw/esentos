package com.esentos.core.profile;

/**
 * Raised when a profile cannot be parsed or validated.
 *
 * @author ESentOS Team
 */
public class ProfileLoadException extends RuntimeException {

  public ProfileLoadException(String message) {
    super(message);
  }

  public ProfileLoadException(String message, Throwable cause) {
    super(message, cause);
  }
}
