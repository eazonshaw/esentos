package com.esentos.storage.tool;

import com.esentos.core.runtime.ToolInvocationAudit;
import com.esentos.core.runtime.ToolInvocationAuditRecord;
import java.util.Objects;

/**
 * Bridges runtime tool audit records into persistent storage.
 *
 * @author ESentOS Team
 */
public class ToolInvocationAuditRecorder implements ToolInvocationAudit {

  private final ToolInvocationRecorder recorder;

  public ToolInvocationAuditRecorder(ToolInvocationRecorder recorder) {
    this.recorder = Objects.requireNonNull(recorder, "recorder");
  }

  @Override
  public void record(ToolInvocationAuditRecord record) {
    recorder.record(
        ToolInvocation.create(
            record.sessionId(),
            record.toolName(),
            record.argumentsJson(),
            record.result(),
            record.latencyMillis(),
            record.success(),
            record.errorMessage(),
            record.createdAt()));
  }
}
