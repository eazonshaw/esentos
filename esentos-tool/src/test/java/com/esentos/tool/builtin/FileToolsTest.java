package com.esentos.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.tool.ToolResult;
import com.esentos.tool.TestSandbox;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileToolsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @TempDir Path tempDir;

  private TestSandbox sandbox;
  private FileTools fileTools;

  @BeforeEach
  void setUp() {
    sandbox = new TestSandbox(List.of(tempDir.toString()), Set.of(), Set.of());
    fileTools = new FileTools(sandbox);
  }

  @Test
  @DisplayName("read_file_应能读取白名单内文件内容")
  void readFile_returnsContent() throws Exception {
    Path file = tempDir.resolve("a.txt");
    Files.writeString(file, "hello");

    ToolResult result = fileTools.readFileTool().execute(json(Map.of("path", file.toString())));

    assertTrue(result.success());
    assertEquals("hello", result.content());
  }

  @Test
  @DisplayName("write_file_应能把内容写入白名单内文件")
  void writeFile_writesContent() throws Exception {
    Path file = tempDir.resolve("out.txt");

    ToolResult result =
        fileTools.writeFileTool().execute(json(Map.of("path", file.toString(), "content", "data")));

    assertTrue(result.success());
    assertEquals("data", Files.readString(file));
  }

  @Test
  @DisplayName("list_dir_应能列出白名单内目录条目")
  void listDir_listsEntries() throws Exception {
    Files.writeString(tempDir.resolve("b.txt"), "x");

    ToolResult result = fileTools.listDirTool().execute(json(Map.of("path", tempDir.toString())));

    assertTrue(result.success());
    assertTrue(result.content().contains("b.txt"));
  }

  @Test
  @DisplayName("命中白名单外路径应被拦下")
  void outsideWhitelistPath_isBlocked() {
    Path outside = tempDir.getParent().resolve("outside.txt");

    assertThrows(
        RuntimeException.class,
        () -> fileTools.readFileTool().execute(json(Map.of("path", outside.toString()))));
  }

  private static JsonNode json(Map<String, Object> values) {
    return MAPPER.valueToTree(values);
  }
}
