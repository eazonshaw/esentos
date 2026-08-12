package com.esentos.core.provider;

import java.util.Map;

/**
 * Tool schema exposed to the model as description only.
 *
 * @author ESentOS Team
 */
public record ToolSchema(String name, String description, Map<String, Object> inputSchema) {

  public ToolSchema {
    inputSchema = inputSchema == null ? Map.of() : Map.copyOf(inputSchema);
  }
}
