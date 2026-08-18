package com.esentos.tool.builtin;

import com.esentos.core.profile.Profile;
import com.esentos.core.runtime.ProfileContext;
import com.esentos.core.tool.OryxTool;
import com.esentos.core.tool.ToolResult;
import com.esentos.tool.notify.NotifyChannelAdapter;
import com.esentos.tool.notify.NotifyTarget;
import com.esentos.tool.sandbox.ActionType;
import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Built-in notify capability: resolves the channel from the current profile and delegates to the
 * matching adapter. Registered as the {@code notify} tool with the unified {@link ToolResult} type;
 * the outbound whitelist enforcement call site lands with lesson 24.
 *
 * @author ESentOS Team
 */
public class NotifyTools implements OryxTool {

  private static final String CHANNEL_KEY_TYPE = "type";
  private static final String ERROR_NO_PROFILE = "No active profile in context";
  private static final String ERROR_NO_CHANNELS = "notify_channels 未配置";
  private static final String ERROR_UNKNOWN_CHANNEL_PREFIX = "未知通知渠道: ";
  private static final String SUCCESS_MESSAGE = "已推送";
  private static final String URL_KEY = "url";

  private final NotifyChannelAdapter adapter;
  private final Sandbox sandbox;

  public NotifyTools(NotifyChannelAdapter adapter, Sandbox sandbox) {
    this.adapter = Objects.requireNonNull(adapter, "adapter");
    this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
  }

  /**
   * Pushes {@code content} to the configured notification channel.
   *
   * @param content message content to deliver
   * @param channel optional channel type; when blank the first configured channel is used
   * @return delivery confirmation as a unified tool result
   */
  public ToolResult notify(String content, String channel) {
    Profile profile = ProfileContext.current();
    if (profile == null) {
      throw new IllegalStateException(ERROR_NO_PROFILE);
    }
    List<Map<String, Object>> channels = profile.notifyChannels();
    if (channels.isEmpty()) {
      throw new IllegalArgumentException(ERROR_NO_CHANNELS);
    }
    Map<String, Object> selected =
        (channel == null || channel.isBlank())
            ? channels.get(0)
            : channels.stream()
                .filter(candidate -> channel.equals(candidate.get(CHANNEL_KEY_TYPE)))
                .findFirst()
                .orElseThrow(
                    () -> new IllegalArgumentException(ERROR_UNKNOWN_CHANNEL_PREFIX + channel));
    sandbox.enforce(
        new SandboxAction(ActionType.HTTP_REQUEST, String.valueOf(selected.get(URL_KEY))));
    adapter.send(
        new NotifyTarget(String.valueOf(selected.get(CHANNEL_KEY_TYPE)), toStringMap(selected)),
        content);
    return ToolResult.success(SUCCESS_MESSAGE);
  }

  @Override
  public String getName() {
    return "notify";
  }

  @Override
  public String getDescription() {
    return "把消息推送到当前 Agent 配置的通知渠道";
  }

  @Override
  public Map<String, Object> getInputSchema() {
    return Map.of(
        "type", "object",
        "properties",
            Map.of(
                "content", Map.of("type", "string"),
                "channel", Map.of("type", "string")),
        "required", List.of("content"));
  }

  @Override
  public ToolResult execute(JsonNode input) {
    String content = requiredText(input, "content");
    JsonNode channelNode = input.get("channel");
    String channel = channelNode != null && channelNode.isTextual() ? channelNode.asText() : null;
    return notify(content, channel);
  }

  private static String requiredText(JsonNode input, String field) {
    JsonNode node = input.get(field);
    if (node == null || !node.isTextual() || node.asText().isBlank()) {
      throw new IllegalArgumentException("缺少参数: " + field);
    }
    return node.asText();
  }

  private static Map<String, String> toStringMap(Map<String, Object> source) {
    Map<String, String> result = new LinkedHashMap<>();
    source.forEach((key, value) -> result.put(key, String.valueOf(value)));
    return result;
  }
}
