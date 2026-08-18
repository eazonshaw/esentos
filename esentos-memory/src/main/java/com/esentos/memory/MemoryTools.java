package com.esentos.memory;

import com.esentos.core.memory.MemoryScope;
import com.esentos.core.memory.MemoryService;
import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Built-in memory tools exposed to the Agent.
 *
 * @author ESentOS Team
 */
public class MemoryTools {

  private final MemoryService memoryService;

  public MemoryTools(MemoryService memoryService) {
    this.memoryService = Objects.requireNonNull(memoryService, "memoryService");
  }

  public OryxTool saveMemoryTool() {
    return new MemoryTool(
        "save_memory",
        "记住一件值得长期保留的事",
        schema(List.of("content"), "content", "scope"),
        this::saveMemory);
  }

  public OryxTool recallMemoryTool() {
    return new MemoryTool(
        "recall_memory", "按关键词检索长期记忆", schema(List.of("keyword"), "keyword"), this::recallMemory);
  }

  public List<OryxTool> all() {
    return List.of(saveMemoryTool(), recallMemoryTool());
  }

  private ToolResult saveMemory(JsonNode input) {
    String content = requiredText(input, "content");
    String scope = optionalText(input, "scope");
    memoryService.remember(content, MemoryScope.from(scope));
    return ToolResult.success("已记住");
  }

  private ToolResult recallMemory(JsonNode input) {
    String keyword = requiredText(input, "keyword");
    List<String> hits = memoryService.recall(keyword);
    if (hits.isEmpty()) {
      return ToolResult.success("没有找到相关记忆");
    }
    return ToolResult.success(String.join(System.lineSeparator(), hits));
  }

  private static String requiredText(JsonNode input, String field) {
    String value = optionalText(input, field);
    if (value.isBlank()) {
      throw new IllegalArgumentException("缺少参数: " + field);
    }
    return value;
  }

  private static String optionalText(JsonNode input, String field) {
    JsonNode node = input.get(field);
    if (node == null || !node.isTextual()) {
      return "";
    }
    return node.asText();
  }

  private static Map<String, Object> schema(List<String> requiredFields, String... fields) {
    Map<String, Object> properties = new LinkedHashMap<>();
    for (String field : fields) {
      properties.put(field, Map.of("type", "string"));
    }
    return Map.of("type", "object", "properties", properties, "required", requiredFields);
  }

  private record MemoryTool(
      String name,
      String description,
      Map<String, Object> inputSchema,
      Function<JsonNode, ToolResult> executor)
      implements OryxTool {

    @Override
    public String getName() {
      return name;
    }

    @Override
    public String getDescription() {
      return description;
    }

    @Override
    public Map<String, Object> getInputSchema() {
      return inputSchema;
    }

    @Override
    public ToolResult execute(JsonNode input) {
      return executor.apply(input);
    }
  }
}
