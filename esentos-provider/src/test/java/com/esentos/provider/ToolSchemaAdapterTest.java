package com.esentos.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.esentos.core.provider.ToolSchema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolSchemaAdapterTest {

  @Test
  @DisplayName("OryxTool 的 schema 翻译成 Spring AI 格式后字段一一对齐")
  void toModelTools_alignsSchemaFields() {
    ToolSchemaAdapter adapter = new ToolSchemaAdapter();
    ToolSchema source =
        new ToolSchema(
            "http_get",
            "Fetch URL",
            Map.of("type", "object", "properties", Map.of("url", Map.of("type", "string"))));

    ModelToolSchema result = adapter.toModelTools(List.of(source)).get(0);

    assertEquals("http_get", result.name());
    assertEquals("Fetch URL", result.description());
    assertEquals(source.inputSchema(), result.inputSchema());
  }
}
