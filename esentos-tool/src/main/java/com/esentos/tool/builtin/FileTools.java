package com.esentos.tool.builtin;

import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.esentos.tool.sandbox.ActionType;
import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Built-in file tools: {@code read_file}, {@code write_file}, {@code list_dir}.
 *
 * <p>Each tool enforces {@code FILE_ACCESS} sandbox checks before any real file IO.
 *
 * @author ESentOS Team
 */
public final class FileTools {

  private final Sandbox sandbox;

  public FileTools(Sandbox sandbox) {
    this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
  }

  public OryxTool readFileTool() {
    return new FileTool("read_file", "读取指定路径的文件内容", schema("path"), this::doRead);
  }

  public OryxTool writeFileTool() {
    return new FileTool("write_file", "把内容写入指定路径的文件", schema("path", "content"), this::doWrite);
  }

  public OryxTool listDirTool() {
    return new FileTool("list_dir", "列出指定目录下的条目", schema("path"), this::doList);
  }

  public List<OryxTool> all() {
    return List.of(readFileTool(), writeFileTool(), listDirTool());
  }

  private ToolResult doRead(JsonNode input) {
    String path = requiredText(input, "path");
    sandbox.enforce(new SandboxAction(ActionType.FILE_ACCESS, path));
    try {
      return ToolResult.success(Files.readString(Path.of(path)));
    } catch (IOException e) {
      throw new UncheckedIOException("读取文件失败: " + path, e);
    }
  }

  private ToolResult doWrite(JsonNode input) {
    String path = requiredText(input, "path");
    String content = requiredText(input, "content");
    sandbox.enforce(new SandboxAction(ActionType.FILE_ACCESS, path));
    try {
      Files.writeString(Path.of(path), content);
      return ToolResult.success("已写入 " + path);
    } catch (IOException e) {
      throw new UncheckedIOException("写入文件失败: " + path, e);
    }
  }

  private ToolResult doList(JsonNode input) {
    String path = requiredText(input, "path");
    sandbox.enforce(new SandboxAction(ActionType.FILE_ACCESS, path));
    try (var paths = Files.list(Path.of(path))) {
      String listing =
          paths
              .map(
                  p -> {
                    Path fileName = p.getFileName();
                    return fileName == null ? p.toString() : fileName.toString();
                  })
              .sorted()
              .collect(Collectors.joining("\n"));
      return ToolResult.success(listing);
    } catch (IOException e) {
      throw new UncheckedIOException("列目录失败: " + path, e);
    }
  }

  private static String requiredText(JsonNode input, String field) {
    JsonNode node = input.get(field);
    if (node == null || !node.isTextual() || node.asText().isBlank()) {
      throw new IllegalArgumentException("缺少参数: " + field);
    }
    return node.asText();
  }

  private static Map<String, Object> schema(String... requiredFields) {
    Map<String, Object> properties = new LinkedHashMap<>();
    for (String field : requiredFields) {
      properties.put(field, Map.of("type", "string"));
    }
    return Map.of("type", "object", "properties", properties, "required", List.of(requiredFields));
  }

  private record FileTool(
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
