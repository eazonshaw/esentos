package com.esentos.tool.builtin;

import com.esentos.core.profile.Profile;
import com.esentos.core.runtime.ProfileContext;
import com.esentos.tool.notify.NotifyChannelAdapter;
import com.esentos.tool.notify.NotifyTarget;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in notify capability: resolves the channel from the current profile and delegates to the
 * matching adapter.
 *
 * <p>Full tool registration (annotation schema, result type, sandbox) lands in lessons 20/24; this
 * class only owns resolution plus the outbound control point.
 *
 * @author ESentOS Team
 */
public class NotifyTools {

  private static final String CHANNEL_KEY_TYPE = "type";
  private static final String ERROR_NO_PROFILE = "No active profile in context";
  private static final String ERROR_NO_CHANNELS = "notify_channels 未配置";
  private static final String ERROR_UNKNOWN_CHANNEL_PREFIX = "未知通知渠道: ";
  private static final String SUCCESS_MESSAGE = "已推送";

  private final NotifyChannelAdapter adapter;

  public NotifyTools(NotifyChannelAdapter adapter) {
    this.adapter = adapter;
  }

  /**
   * Pushes {@code content} to the configured notification channel.
   *
   * @param content message content to deliver
   * @param channel optional channel type; when blank the first configured channel is used
   * @return delivery confirmation
   */
  public String notify(String content, String channel) {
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
    // H4-① 24 节接线：Sandbox.enforce(HTTP_REQUEST / SMTP 白名单, target) —— 白名单不能被"往外推"绕过。
    adapter.send(
        new NotifyTarget(String.valueOf(selected.get(CHANNEL_KEY_TYPE)), toStringMap(selected)),
        content);
    // 20 节替换为 ToolResult.success("已推送")。
    return SUCCESS_MESSAGE;
  }

  private static Map<String, String> toStringMap(Map<String, Object> source) {
    Map<String, String> result = new LinkedHashMap<>();
    source.forEach((key, value) -> result.put(key, String.valueOf(value)));
    return result;
  }
}
