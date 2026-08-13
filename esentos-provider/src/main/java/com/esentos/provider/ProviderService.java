package com.esentos.provider;

import com.esentos.core.profile.Profile;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;
import com.esentos.core.runtime.ModelGateway;
import com.esentos.storage.llm.LlmCall;
import com.esentos.storage.llm.LlmCallRecorder;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Routes one model call to the provider declared by the current profile.
 *
 * @author ESentOS Team
 */
public class ProviderService implements ModelGateway {

  private final Map<String, ModelClient> clientsByProviderName;
  private final ToolSchemaAdapter toolSchemaAdapter;
  private final LlmCallRecorder llmCallRecorder;
  private final Clock clock;

  public ProviderService(
      Map<String, ModelClient> clientsByProviderName,
      ToolSchemaAdapter toolSchemaAdapter,
      LlmCallRecorder llmCallRecorder) {
    this(clientsByProviderName, toolSchemaAdapter, llmCallRecorder, Clock.systemUTC());
  }

  public ProviderService(
      Map<String, ModelClient> clientsByProviderName,
      ToolSchemaAdapter toolSchemaAdapter,
      LlmCallRecorder llmCallRecorder,
      Clock clock) {
    this.clientsByProviderName = Map.copyOf(clientsByProviderName);
    this.toolSchemaAdapter = Objects.requireNonNull(toolSchemaAdapter, "toolSchemaAdapter");
    this.llmCallRecorder = Objects.requireNonNull(llmCallRecorder, "llmCallRecorder");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public LlmResponse chat(String sessionId, Profile profile, Prompt prompt) {
    String providerName = profile.provider().name();
    String modelName = profile.provider().model();
    ModelClient modelClient = clientsByProviderName.get(providerName);
    if (modelClient == null) {
      throw new ProviderNotFoundException(providerName);
    }
    ModelRequest request =
        new ModelRequest(
            modelName,
            profile.provider().temperature(),
            prompt.messages(),
            toolSchemaAdapter.toModelTools(prompt.availableTools()),
            false);
    Instant startedAt = clock.instant();
    try {
      LlmResponse response = modelClient.call(request);
      recordCall(sessionId, providerName, modelName, response.usage(), true, null, startedAt);
      return response;
    } catch (RuntimeException e) {
      recordCall(sessionId, providerName, modelName, null, false, e.getMessage(), startedAt);
      throw e;
    }
  }

  private void recordCall(
      String sessionId,
      String providerName,
      String modelName,
      LlmResponse.Usage usage,
      boolean success,
      String errorMessage,
      Instant startedAt) {
    Instant finishedAt = clock.instant();
    llmCallRecorder.record(
        LlmCall.create(
            sessionId,
            providerName,
            modelName,
            tokenValue(usage == null ? null : usage.inputTokens()),
            tokenValue(usage == null ? null : usage.outputTokens()),
            tokenValue(usage == null ? null : usage.totalTokens()),
            Math.max(0L, finishedAt.toEpochMilli() - startedAt.toEpochMilli()),
            success,
            errorMessage,
            finishedAt));
  }

  private static int tokenValue(Integer value) {
    return value == null ? 0 : value;
  }
}
