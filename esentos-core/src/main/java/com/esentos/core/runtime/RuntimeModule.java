package com.esentos.core.runtime;

/**
 * ESentOS runtime module marker.
 *
 * @author ESentOS Team
 */
public final class RuntimeModule {

  private RuntimeModule() {}

  public static String name() {
    return "esentos-runtime";
  }
}
