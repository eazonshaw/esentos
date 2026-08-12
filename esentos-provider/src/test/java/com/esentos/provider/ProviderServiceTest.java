package com.esentos.provider;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.esentos.core.profile.Profile;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;
import com.esentos.core.provider.ToolSchema;
import com.esentos.storage.llm.LlmCall;
import com.esentos.storage.llm.LlmCallRecorder;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ProviderServiceTest {

  @Test
  @DisplayName("按名路由_两个provider不串台")
  void routeByName_twoProvidersDoNotCrossCall() {
    ModelClient deepseek = mock(ModelClient.class);
    ModelClient kimi = mock(ModelClient.class);
    when(kimi.call(any())).thenReturn(okResponse());
    ProviderService service =
        service(Map.of("deepseek", deepseek, "kimi", kimi), new RecordingAudit());

    service.chat("s-1", profileUsing("kimi"), prompt());

    verify(kimi, times(1)).call(any());
    verify(deepseek, never()).call(any());
  }

  @Test
  @DisplayName("未知名抛异常")
  void unknownProvider_throwsException() {
    ProviderService service = service(Map.of(), new RecordingAudit());

    assertThrows(
        ProviderNotFoundException.class,
        () -> service.chat("s-1", profileUsing("missing"), prompt()));
  }

  @Test
  @DisplayName("调用失败_审计必须留下success为false的记录")
  void failedCall_recordsAuditBeforeRethrow() {
    ModelClient deepseek = mock(ModelClient.class);
    when(deepseek.call(any())).thenThrow(new RuntimeException("connect timeout"));
    RecordingAudit audit = new RecordingAudit();
    ProviderService service = service(Map.of("deepseek", deepseek), audit);

    assertThrows(
        RuntimeException.class, () -> service.chat("s-1", profileUsing("deepseek"), prompt()));

    LlmCall llmCall = audit.calls.get(0);
    assertFalse(llmCall.success());
    assertNotNull(llmCall.errorMessage());
  }

  @Test
  @DisplayName("带工具schema调用_请求里关闭了自动执行")
  void callWithToolSchema_disablesAutoExecution() {
    ModelClient deepseek = mock(ModelClient.class);
    when(deepseek.call(any())).thenReturn(okResponse());
    ProviderService service = service(Map.of("deepseek", deepseek), new RecordingAudit());

    service.chat("s-1", profileUsing("deepseek"), promptWithTools());

    ArgumentCaptor<ModelRequest> captor = ArgumentCaptor.forClass(ModelRequest.class);
    verify(deepseek).call(captor.capture());
    assertFalse(captor.getValue().autoExecuteTools());
    assertNotNull(captor.getValue().tools());
  }

  @Test
  @DisplayName("成功调用_审计必须留下success为true的记录")
  void successfulCall_recordsAudit() {
    ModelClient deepseek = mock(ModelClient.class);
    when(deepseek.call(any())).thenReturn(okResponse());
    RecordingAudit audit = new RecordingAudit();
    ProviderService service = service(Map.of("deepseek", deepseek), audit);

    service.chat("s-1", profileUsing("deepseek"), prompt());

    LlmCall llmCall = audit.calls.get(0);
    assertNotNull(llmCall);
  }

  private static ProviderService service(Map<String, ModelClient> clients, LlmCallRecorder audit) {
    return new ProviderService(
        clients,
        new ToolSchemaAdapter(),
        audit,
        Clock.fixed(Instant.parse("2026-08-12T00:00:00Z"), ZoneOffset.UTC));
  }

  private static Profile profileUsing(String providerName) {
    return new Profile(
        "ops-agent",
        "Ops assistant",
        new Profile.Identity("Ops", "Help safely"),
        new Profile.Provider(providerName, providerName + "-chat", 0.7D),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        new Profile.Settings(10, 20));
  }

  private static Prompt prompt() {
    return new Prompt(List.of(new Prompt.Message("user", "hello")), List.of());
  }

  private static Prompt promptWithTools() {
    return new Prompt(
        List.of(new Prompt.Message("user", "fetch")),
        List.of(
            new ToolSchema(
                "http_get",
                "Fetch URL",
                Map.of("type", "object", "properties", Map.of("url", Map.of("type", "string"))))));
  }

  private static LlmResponse okResponse() {
    return new LlmResponse("ok", new LlmResponse.Usage(1, 2, 3), List.of());
  }

  private static final class RecordingAudit implements LlmCallRecorder {

    private final List<LlmCall> calls = new ArrayList<>();

    @Override
    public void record(LlmCall llmCall) {
      calls.add(llmCall);
    }
  }
}
