package com.esentos.core.runtime;

import com.esentos.core.profile.Profile;

/**
 * Request-local current profile for tools that need agent-specific settings.
 *
 * @author ESentOS Team
 */
public final class ProfileContext {

  private static final ThreadLocal<Profile> CURRENT = new ThreadLocal<>();

  private ProfileContext() {}

  public static void set(Profile profile) {
    CURRENT.set(profile);
  }

  public static Profile current() {
    return CURRENT.get();
  }

  public static void clear() {
    CURRENT.remove();
  }
}
