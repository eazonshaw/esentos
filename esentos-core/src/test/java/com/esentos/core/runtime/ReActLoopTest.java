package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.profile.Profile;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReActLoopTest {

  @Test
  @DisplayName("无工具调用一轮收尾")
  void noToolCall_finishesInOneIteration() {
    RecordingGateway gateway = new RecordingGateway(List.of(response("done", List.of())));
    ReActLoop loop = loop(gateway, new RecordingToolExecutor());
    Session session = new Session("s-1", "ops-agent");

    String reply = loop.run(session, "hi", profile(10, 20));

    assertEquals("done", reply);
    assertEquals(1, gateway.calls);
    assertEquals(List.of("user", "assistant"), roles(session));
  }

  @Test
  @DisplayName("有工具调用则执行并回填进下一轮")
  void toolCall_executesAndFeedsObservationIntoNextRound() {
    LlmResponse.ToolCall call = new LlmResponse.ToolCall("http_get", "{\"url\":\"x\"}");
    RecordingGateway gateway =
        new RecordingGateway(
            List.of(response("need tool", List.of(call)), response("final", List.of())));
    RecordingToolExecutor toolExecutor = new RecordingToolExecutor();
    ReActLoop loop = loop(gateway, toolExecutor);
    Session session = new Session("s-1", "ops-agent");

    String reply = loop.run(session, "weather", profile(10, 20));

    assertEquals("final", reply);
    assertEquals(1, toolExecutor.calls);
    assertEquals(List.of("user", "assistant", "tool", "assistant"), roles(session));
  }

  @Test
  @DisplayName("模型一直要调工具_转满最大轮数强制停")
  void endlessToolCalls_stopAtMaxIterations() {
    LlmResponse.ToolCall call = new LlmResponse.ToolCall("http_get", "{}");
    RecordingGateway gateway = new RecordingGateway(response("again", List.of(call)));
    ReActLoop loop = loop(gateway, new RecordingToolExecutor());
    Session session = new Session("s-1", "ops-agent");

    String reply = loop.run(session, "loop", profile(3, 20));

    assertTrue(reply.contains("最大轮数"));
    assertEquals(3, gateway.calls);
    assertEquals(7, session.turns().size());
  }

  private static ReActLoop loop(RecordingGateway gateway, ToolExecutor toolExecutor) {
    PromptBuilder promptBuilder = new PromptBuilder(new ContextLoader(Path.of(".")), List::of);
    return new ReActLoop(promptBuilder, gateway, toolExecutor);
  }

  private static LlmResponse response(String content, List<LlmResponse.ToolCall> toolCalls) {
    return new LlmResponse(content, new LlmResponse.Usage(1, 1, 2), toolCalls);
  }

  private static List<String> roles(Session session) {
    return session.turns().stream().map(Session.Turn::role).toList();
  }

  private static Profile profile(int maxIterations, int maxHistoryTurns) {
    return new Profile(
        "ops-agent",
        "Ops assistant",
        new Profile.Identity("Ops", "Help safely"),
        new Profile.Provider("deepseek", "deepseek-chat", 0.7D),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        new Profile.Settings(maxIterations, maxHistoryTurns));
  }

  private static final class RecordingGateway implements ModelGateway {

    private final List<LlmResponse> responses;
    private final LlmResponse repeatedResponse;
    private int calls;

    private RecordingGateway(List<LlmResponse> responses) {
      this.responses = new ArrayList<>(responses);
      this.repeatedResponse = null;
    }

    private RecordingGateway(LlmResponse repeatedResponse) {
      this.responses = new ArrayList<>();
      this.repeatedResponse = repeatedResponse;
    }

    @Override
    public LlmResponse chat(String sessionId, Profile profile, Prompt prompt) {
      calls++;
      if (repeatedResponse != null) {
        return repeatedResponse;
      }
      return responses.remove(0);
    }
  }

  private static final class RecordingToolExecutor implements ToolExecutor {

    private int calls;

    @Override
    public ToolExecutionResult execute(String sessionId, LlmResponse.ToolCall toolCall) {
      calls++;
      return ToolExecutionResult.success(toolCall.name(), "tool-result");
    }
  }
}
