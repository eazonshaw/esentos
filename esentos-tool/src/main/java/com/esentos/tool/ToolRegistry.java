package com.esentos.tool;

import com.esentos.core.profile.Profile;
import com.esentos.core.tool.OryxTool;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Central registry for all tools regardless of source.
 *
 * <p>Built-in tools, Java plugin tools, and MCP tools all register as {@link OryxTool}; each Agent
 * receives the exact subset declared by its profile {@code tools} field.
 *
 * @author ESentOS Team
 */
public class ToolRegistry {

  private final Map<String, OryxTool> toolsByName;

  public ToolRegistry(Iterable<OryxTool> initialTools) {
    this.toolsByName =
        StreamSupport.stream(initialTools.spliterator(), false)
            .collect(
                Collectors.toMap(
                    OryxTool::getName,
                    Function.identity(),
                    (existing, duplicate) -> {
                      throw new IllegalArgumentException(
                          "Tool already registered: " + duplicate.getName());
                    },
                    LinkedHashMap::new));
  }

  /**
   * Registers one tool; duplicate names are a configuration error and fail fast.
   *
   * @param tool tool to register
   */
  public void register(OryxTool tool) {
    Objects.requireNonNull(tool, "tool");
    String name = Objects.requireNonNull(tool.getName(), "tool name");
    if (toolsByName.containsKey(name)) {
      throw new IllegalArgumentException("Tool already registered: " + name);
    }
    toolsByName.put(name, tool);
  }

  /**
   * Returns whether a tool with the given name is registered.
   *
   * @param name tool name
   * @return true when registered
   */
  public boolean contains(String name) {
    return toolsByName.containsKey(name);
  }

  /**
   * Returns all registered tools in registration order.
   *
   * @return immutable snapshot
   */
  public List<OryxTool> all() {
    return List.copyOf(toolsByName.values());
  }

  /**
   * Resolves the exact tool subset declared by a profile's {@code tools} field.
   *
   * @param profile agent profile
   * @return tools in the declared order; declared names must all be registered
   */
  public List<OryxTool> forProfile(Profile profile) {
    Objects.requireNonNull(profile, "profile");
    List<OryxTool> result = new ArrayList<>();
    for (String name : profile.tools()) {
      OryxTool tool = toolsByName.get(name);
      if (tool == null) {
        throw new IllegalArgumentException(
            "Profile " + profile.name() + " declares unknown tool: " + name);
      }
      result.add(tool);
    }
    return List.copyOf(result);
  }
}
