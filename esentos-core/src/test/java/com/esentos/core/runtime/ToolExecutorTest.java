package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.provider.LlmResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolExecutorTest {

  @Test
  @DisplayName("成功写审计success=true")
  void successfulExecution_recordsSuccessAudit() {
    RecordingAudit audit = new RecordingAudit();
    DefaultToolExecutor executor = executor(audit, args -> "ok");

    ToolExecutionResult result = executor.execute("s-1", call());

    assertTrue(result.success());
    assertTrue(audit.records.get(0).success());
  }

  @Test
  @DisplayName("失败也写success=false带原因_异常不吞")
  void failedExecution_recordsFailureAndReturnsFailureResult() {
    RecordingAudit audit = new RecordingAudit();
    DefaultToolExecutor executor =
        executor(
            audit,
            args -> {
              throw new RuntimeException("boom");
            });

    ToolExecutionResult result = executor.execute("s-1", call());

    assertFalse(result.success());
    assertFalse(audit.records.get(0).success());
    assertNotNull(audit.records.get(0).errorMessage());
  }

  @Test
  @DisplayName("Sandbox 拒绝复用工具失败审计路径")
  void sandboxViolation_recordsFailureAuditWithReason() {
    RecordingAudit audit = new RecordingAudit();
    DefaultToolExecutor executor =
        executor(
            audit,
            args -> {
              throw new RuntimeException("域名不在白名单内: evil.example.com");
            });

    ToolExecutionResult result = executor.execute("s-1", call());

    assertFalse(result.success());
    assertFalse(audit.records.get(0).success());
    assertTrue(audit.records.get(0).errorMessage().contains("域名不在白名单内"));
  }

  private static DefaultToolExecutor executor(
      RecordingAudit audit, java.util.function.Function<String, String> fn) {
    ToolHandler handler =
        new ToolHandler() {
          @Override
          public String name() {
            return "http_get";
          }

          @Override
          public String execute(String argumentsJson) {
            return fn.apply(argumentsJson);
          }
        };
    return new DefaultToolExecutor(
        List.of(handler),
        audit,
        Clock.fixed(Instant.parse("2026-08-13T00:00:00Z"), ZoneOffset.UTC));
  }

  private static LlmResponse.ToolCall call() {
    return new LlmResponse.ToolCall("http_get", "{\"url\":\"https://example.com\"}");
  }

  private static final class RecordingAudit implements ToolInvocationAudit {

    private final List<ToolInvocationAuditRecord> records = new ArrayList<>();

    @Override
    public void record(ToolInvocationAuditRecord record) {
      records.add(record);
    }
  }
}
