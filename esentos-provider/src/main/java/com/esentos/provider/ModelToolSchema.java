package com.esentos.provider;

import java.util.Map;

/**
 * Provider-facing tool schema without any executable callback.
 *
 * @author ESentOS Team
 */
public record ModelToolSchema(String name, String description, Map<String, Object> inputSchema) {

  public ModelToolSchema {
    inputSchema = inputSchema == null ? Map.of() : Map.copyOf(inputSchema);
  }
}
