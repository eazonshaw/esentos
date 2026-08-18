package com.esentos.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.esentos.core.profile.Profile;
import com.esentos.core.runtime.ProfileContext;
import com.esentos.tool.sandbox.ActionType;
import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import com.esentos.tool.sandbox.SandboxViolationException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotifyToolsTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @AfterEach
  void tearDown() {
    ProfileContext.clear();
  }

  @Test
  @DisplayName("notify_发送前先执行 HTTP_REQUEST 沙箱校验")
  void notify_enforcesSandboxBeforeAdapterSend() {
    RecordingSandbox sandbox = new RecordingSandbox(false);
    RecordingAdapter adapter = new RecordingAdapter();
    NotifyTools notifyTools = new NotifyTools(adapter, sandbox);
    ProfileContext.set(profile("https://hooks.example.com/notify"));

    notifyTools.execute(json(Map.of("content", "hello")));

    assertEquals(ActionType.HTTP_REQUEST, sandbox.action.type());
    assertEquals("https://hooks.example.com/notify", sandbox.action.target());
    assertEquals(1, adapter.calls);
  }

  @Test
  @DisplayName("notify_白名单外目标被拦时真正推送不发生")
  void notify_doesNotSendWhenSandboxRejectsTarget() {
    RecordingSandbox sandbox = new RecordingSandbox(true);
    RecordingAdapter adapter = new RecordingAdapter();
    NotifyTools notifyTools = new NotifyTools(adapter, sandbox);
    ProfileContext.set(profile("https://evil.example.com/notify"));

    assertThrows(
        SandboxViolationException.class,
        () -> notifyTools.execute(json(Map.of("content", "hello"))));

    assertEquals(0, adapter.calls);
  }

  private static Profile profile(String url) {
    return new Profile(
        "ops",
        "ops profile",
        null,
        null,
        List.of("notify"),
        List.of(),
        List.of(),
        List.of(),
        List.of(Map.of("type", "webhook", "url", url)),
        List.of(),
        List.of(),
        null);
  }

  private static JsonNode json(Map<String, Object> values) {
    return MAPPER.valueToTree(values);
  }

  private static final class RecordingSandbox implements Sandbox {

    private final boolean reject;
    private SandboxAction action;

    private RecordingSandbox(boolean reject) {
      this.reject = reject;
    }

    @Override
    public void enforce(SandboxAction action) {
      this.action = action;
      if (reject) {
        throw new SandboxViolationException("域名不在白名单内: evil.example.com");
      }
    }
  }

  private static final class RecordingAdapter
      implements com.esentos.tool.notify.NotifyChannelAdapter {

    private int calls;

    @Override
    public void send(com.esentos.tool.notify.NotifyTarget target, String content) {
      calls++;
    }
  }
}
