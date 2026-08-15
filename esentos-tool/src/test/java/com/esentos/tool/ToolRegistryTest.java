package com.esentos.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.profile.Profile;
import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolRegistryTest {

  @Test
  @DisplayName("三类来源的工具都以OryxTool身份注册")
  void registersToolsFromEverySource() {
    ToolRegistry registry = new ToolRegistry(List.of(builtinTool(), pluginTool(), mcpTool()));

    assertEquals(3, registry.all().size());
    assertTrue(registry.contains("read_file"));
    assertTrue(registry.contains("custom_java_tool"));
    assertTrue(registry.contains("mcp_tool"));
    assertFalse(registry.contains("missing_tool"));
  }

  @Test
  @DisplayName("按Profile的tools字段过滤后子集精确匹配不多不少")
  void filtersExactSubsetByProfileTools() {
    ToolRegistry registry = new ToolRegistry(List.of(builtinTool(), pluginTool(), mcpTool()));

    List<OryxTool> subset = registry.forProfile(profile("p1", List.of("read_file", "mcp_tool")));

    assertEquals(List.of("read_file", "mcp_tool"), subset.stream().map(OryxTool::getName).toList());
  }

  @Test
  @DisplayName("声明了未注册工具名时明确报错不假装成功")
  void rejectsUnknownDeclaredTool() {
    ToolRegistry registry = new ToolRegistry(List.of(builtinTool()));

    assertThrows(
        IllegalArgumentException.class,
        () -> registry.forProfile(profile("p1", List.of("not_registered"))));
  }

  @Test
  @DisplayName("重名工具注册被拒绝fail-fast")
  void rejectsDuplicateRegistration() {
    ToolRegistry registry = new ToolRegistry(List.of(builtinTool()));

    assertThrows(IllegalArgumentException.class, () -> registry.register(builtinTool()));
  }

  private static OryxTool builtinTool() {
    return tool("read_file");
  }

  private static OryxTool pluginTool() {
    return tool("custom_java_tool");
  }

  private static OryxTool mcpTool() {
    return tool("mcp_tool");
  }

  private static OryxTool tool(String name) {
    return new OryxTool() {
      @Override
      public String getName() {
        return name;
      }

      @Override
      public String getDescription() {
        return "测试工具 " + name;
      }

      @Override
      public Map<String, Object> getInputSchema() {
        return Map.of("type", "object");
      }

      @Override
      public ToolResult execute(JsonNode input) {
        return ToolResult.success("ok");
      }
    };
  }

  private static Profile profile(String name, List<String> tools) {
    return new Profile(
        name, null, null, null, tools, List.of(), List.of(), List.of(), List.of(), List.of(),
        List.of(), null);
  }
}
