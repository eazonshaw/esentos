package com.esentos.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemoryToolsTest {

  private final ObjectMapper objectMapper = new ObjectMapper();
  @TempDir private Path tempDir;

  @Test
  @DisplayName("save_memory 缺省 scope 写入归档记忆并可检索")
  void saveMemory_defaultsScopeToArchival() {
    FileMemoryServiceImpl service = new FileMemoryServiceImpl(tempDir.resolve("MEMORY.md"));
    MemoryTools tools = new MemoryTools(service);
    OryxTool saveMemory = tools.saveMemoryTool();
    OryxTool recallMemory = tools.recallMemoryTool();

    ToolResult saved = saveMemory.execute(objectMapper.valueToTree(Map.of("content", "偏好芯片新闻")));
    ToolResult recalled = recallMemory.execute(objectMapper.valueToTree(Map.of("keyword", "芯片")));

    assertTrue(saved.success());
    assertTrue(recalled.content().contains("偏好芯片新闻"));
  }

  @Test
  @DisplayName("recall_memory 未命中时返回明确空结果")
  void recallMemory_returnsFriendlyEmptyResult() {
    MemoryTools tools = new MemoryTools(new FileMemoryServiceImpl(tempDir.resolve("MEMORY.md")));

    ToolResult result =
        tools.recallMemoryTool().execute(objectMapper.valueToTree(Map.of("keyword", "不存在")));

    assertTrue(result.success());
    assertEquals("没有找到相关记忆", result.content());
  }

  @Test
  @DisplayName("save_memory 显式 core scope 写入核心记忆")
  void saveMemory_routesExplicitCoreScope() {
    FileMemoryServiceImpl service = new FileMemoryServiceImpl(tempDir.resolve("MEMORY.md"));
    MemoryTools tools = new MemoryTools(service);

    tools
        .saveMemoryTool()
        .execute(objectMapper.valueToTree(Map.of("content", "用户叫小王", "scope", "core")));

    assertTrue(service.buildContext(null).contains("用户叫小王"));
    assertTrue(service.recall("小王").isEmpty());
  }
}
