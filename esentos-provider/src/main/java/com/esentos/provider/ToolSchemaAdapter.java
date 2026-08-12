package com.esentos.provider;

import com.esentos.core.provider.ToolSchema;
import java.util.List;

/**
 * Converts internal tool descriptions into provider request schemas only.
 *
 * @author ESentOS Team
 */
public class ToolSchemaAdapter {

  public List<ModelToolSchema> toModelTools(List<ToolSchema> tools) {
    if (tools == null) {
      return List.of();
    }
    return tools.stream()
        .map(tool -> new ModelToolSchema(tool.name(), tool.description(), tool.inputSchema()))
        .toList();
  }
}
