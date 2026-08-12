package com.esentos.provider;

/**
 * Raised when a profile references a provider that is not registered globally.
 *
 * @author ESentOS Team
 */
public class ProviderNotFoundException extends RuntimeException {

  public ProviderNotFoundException(String providerName) {
    super("Provider not found: " + providerName);
  }
}
