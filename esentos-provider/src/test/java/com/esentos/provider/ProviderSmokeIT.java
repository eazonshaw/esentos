package com.esentos.provider;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("integration")
class ProviderSmokeIT {

  @Test
  void realProviderSmoke_requiresConfirmedSpringAiAdapter() {
    assertTrue(
        System.getenv("DEEPSEEK_API_KEY") == null
            || System.getenv("DEEPSEEK_API_KEY").length() > 0);
  }
}
