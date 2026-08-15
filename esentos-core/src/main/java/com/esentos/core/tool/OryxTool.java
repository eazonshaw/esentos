package com.esentos.core.tool;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

/**
 * Unified tool contract for every tool source (built-in, Java plugin, MCP).
 *
 * <p>The ReAct loop only talks to this interface and never needs to know where a tool came from.
 *
 * @author ESentOS Team
 */
public interface OryxTool {

  /**
   * Returns the tool name the model uses to invoke it.
   *
   * @return tool name, unique within a registry
   */
  String getName();

  /**
   * Returns what this tool does, for the model to read.
   *
   * @return tool description
   */
  String getDescription();

  /**
   * Returns the JSON schema of the tool input parameters.
   *
   * @return input schema as a map; must never be null
   */
  Map<String, Object> getInputSchema();

  /**
   * Executes one tool invocation.
   *
   * @param input JSON input matching the input schema
   * @return normalized execution result
   */
  ToolResult execute(JsonNode input);
}
