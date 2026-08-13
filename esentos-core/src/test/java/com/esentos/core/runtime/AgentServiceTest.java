package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.esentos.core.profile.Profile;
import com.esentos.core.profile.ProfileRegistry;
import com.esentos.core.provider.LlmResponse;
import com.esentos.core.provider.Prompt;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AgentServiceTest {

  @Test
  @DisplayName("处理期间_ProfileContext可取到当前Profile_结束后Session被持久化")
  void process_setsContextAndPersistsSession() {
    ContextAwareGateway gateway = new ContextAwareGateway("ops-agent");
    ReActLoop loop =
        new ReActLoop(
            new PromptBuilder(new ContextLoader(Path.of(".")), List::of),
            gateway,
            (sessionId, toolCall) -> ToolExecutionResult.success(toolCall.name(), ""));
    RecordingSessionRepository sessions = new RecordingSessionRepository();
    AgentService service = new AgentService(registry(), loop, sessions);

    String reply = service.process(new Session("s-1", "ops-agent"), "hi");

    assertEquals("ok", reply);
    assertEquals(1, sessions.saved);
    assertNull(ProfileContext.current());
  }

  @Test
  @DisplayName("处理中抛异常_ProfileContext也必须被清掉")
  void processWhenException_clearsProfileContext() {
    ReActLoop loop =
        new ReActLoop(
            new PromptBuilder(new ContextLoader(Path.of(".")), List::of),
            (sessionId, profile, prompt) -> {
              throw new RuntimeException("boom");
            },
            (sessionId, toolCall) -> ToolExecutionResult.success(toolCall.name(), ""));
    AgentService service = new AgentService(registry(), loop, session -> {});

    assertThrows(
        RuntimeException.class, () -> service.process(new Session("s-1", "ops-agent"), "hi"));

    assertNull(ProfileContext.current());
  }

  private static ProfileRegistry registry() {
    return new ProfileRegistry(List.of(profile()));
  }

  private static Profile profile() {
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
        new Profile.Settings(10, 20));
  }

  private static final class ContextAwareGateway implements ModelGateway {

    private final String expectedProfileName;

    private ContextAwareGateway(String expectedProfileName) {
      this.expectedProfileName = expectedProfileName;
    }

    @Override
    public LlmResponse chat(String sessionId, Profile profile, Prompt prompt) {
      assertEquals(expectedProfileName, ProfileContext.current().name());
      return new LlmResponse("ok", new LlmResponse.Usage(1, 1, 2), List.of());
    }
  }

  private static final class RecordingSessionRepository implements SessionRepository {

    private int saved;

    @Override
    public void save(Session session) {
      saved++;
    }
  }
}
