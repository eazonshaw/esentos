package com.esentos.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.tool.ToolResult;
import com.esentos.tool.TestSandbox;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ShellToolsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final TestSandbox sandbox = new TestSandbox(List.of(), Set.of("echo"), Set.of());

  private final ShellTools shellTools = new ShellTools(sandbox);

  @Test
  @DisplayName("shell_应能执行白名单内命令并返回输出")
  void shell_returnsCommandOutput() {
    ToolResult result = shellTools.execute(json(Map.of("command", "echo hello")));

    assertTrue(result.success());
    assertTrue(result.content().contains("hello"));
  }

  @Test
  @DisplayName("shell_命中白名单外命令应被拦下")
  void outsideWhitelistCommand_isBlocked() {
    assertThrows(
        RuntimeException.class,
        () -> shellTools.execute(json(Map.of("command", "rm -rf /tmp/nothing"))));
  }

  private static JsonNode json(Map<String, Object> values) {
    return MAPPER.valueToTree(values);
  }
}
