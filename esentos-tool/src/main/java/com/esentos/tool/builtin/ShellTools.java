package com.esentos.tool.builtin;

import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.esentos.tool.sandbox.ActionType;
import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Built-in {@code shell} tool: executes one shell command with a timeout.
 *
 * <p>Enforces {@code SHELL_EXEC} sandbox checks before spawning any process.
 *
 * @author ESentOS Team
 */
public final class ShellTools implements OryxTool {

  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  private static final String WINDOWS_OS_MARKER = "win";

  private final Sandbox sandbox;

  public ShellTools(Sandbox sandbox) {
    this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
  }

  @Override
  public String getName() {
    return "shell";
  }

  @Override
  public String getDescription() {
    return "执行一条 shell 命令并返回输出";
  }

  @Override
  public Map<String, Object> getInputSchema() {
    return Map.of(
        "type", "object",
        "properties", Map.of("command", Map.of("type", "string")),
        "required", java.util.List.of("command"));
  }

  @Override
  public ToolResult execute(JsonNode input) {
    String command = requiredText(input, "command");
    sandbox.enforce(new SandboxAction(ActionType.SHELL_EXEC, command));
    return doExecute(command);
  }

  private static ToolResult doExecute(String command) {
    ProcessBuilder builder = shellBuilder(command);
    builder.redirectErrorStream(true);
    try {
      Process process = builder.start();
      boolean finished = process.waitFor(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
      if (!finished) {
        process.destroyForcibly();
        return ToolResult.failure("命令执行超时: " + command, true);
      }
      String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      if (process.exitValue() == 0) {
        return ToolResult.success(output);
      }
      return ToolResult.failure("命令退出码 " + process.exitValue() + ": " + output, false);
    } catch (IOException e) {
      return ToolResult.failure("命令执行失败: " + e.getMessage(), true);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return ToolResult.failure("命令执行被中断", true);
    }
  }

  private static ProcessBuilder shellBuilder(String command) {
    String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    if (osName.contains(WINDOWS_OS_MARKER)) {
      return new ProcessBuilder("cmd", "/c", command);
    }
    return new ProcessBuilder("/bin/sh", "-c", command);
  }

  private static String requiredText(JsonNode input, String field) {
    JsonNode node = input.get(field);
    if (node == null || !node.isTextual() || node.asText().isBlank()) {
      throw new IllegalArgumentException("缺少参数: " + field);
    }
    return node.asText();
  }
}
