package com.esentos.core.runtime;

import com.esentos.core.profile.Profile;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;
import java.util.Objects;

/**
 * ESentOS-owned ReAct loop. Tool execution is explicit and never delegated to provider auto-run.
 *
 * @author ESentOS Team
 */
public class ReActLoop {

  public static final int DEFAULT_MAX_ITERATIONS = 10;
  public static final String MAX_ITERATIONS_REPLY = "达到最大轮数，已停止";

  private final PromptBuilder promptBuilder;
  private final ModelGateway modelGateway;
  private final ToolExecutor toolExecutor;

  public ReActLoop(
      PromptBuilder promptBuilder, ModelGateway modelGateway, ToolExecutor toolExecutor) {
    this.promptBuilder = Objects.requireNonNull(promptBuilder, "promptBuilder");
    this.modelGateway = Objects.requireNonNull(modelGateway, "modelGateway");
    this.toolExecutor = Objects.requireNonNull(toolExecutor, "toolExecutor");
  }

  public String run(Session session, String userMessage, Profile profile) {
    session.appendUserMessage(userMessage);
    int maxIterations = maxIterations(profile);
    for (int index = 0; index < maxIterations; index++) {
      Prompt prompt = promptBuilder.build(session, profile);
      LlmResponse response = modelGateway.chat(session.id(), profile, prompt);
      session.appendAssistantResponse(response);
      if (response.toolCalls().isEmpty()) {
        return response.content();
      }
      for (LlmResponse.ToolCall toolCall : response.toolCalls()) {
        session.appendToolResult(toolExecutor.execute(session.id(), toolCall));
      }
    }
    return MAX_ITERATIONS_REPLY;
  }

  private static int maxIterations(Profile profile) {
    if (profile.settings() == null || profile.settings().maxIterations() == null) {
      return DEFAULT_MAX_ITERATIONS;
    }
    return profile.settings().maxIterations();
  }
}
