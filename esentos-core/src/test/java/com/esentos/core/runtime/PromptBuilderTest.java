package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.memory.MemoryScope;
import com.esentos.core.memory.MemoryService;
import com.esentos.core.profile.Profile;
import com.esentos.core.provider.Prompt;
import com.esentos.core.provider.ToolSchema;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PromptBuilderTest {

  @Test
  @DisplayName("四部分顺序正确")
  void build_keepsExpectedMessageOrder() {
    PromptBuilder builder =
        new PromptBuilder(
            new ContextLoader(Path.of(".")),
            () -> List.of(new ToolSchema("http_get", "Fetch", Map.of())),
            fixedClock());
    Session session = new Session("s-1", "ops-agent");
    session.appendUserMessage("hello");

    Prompt prompt = builder.build(session, profile(10, 20));

    assertEquals("system", prompt.messages().get(0).role());
    assertEquals("system", prompt.messages().get(1).role());
    assertEquals("user", prompt.messages().get(2).role());
    assertEquals(1, prompt.availableTools().size());
  }

  @Test
  @DisplayName("历史超N轮被截断")
  void build_truncatesHistoryOverLimit() {
    PromptBuilder builder =
        new PromptBuilder(new ContextLoader(Path.of(".")), List::of, fixedClock());
    Session session = new Session("s-1", "ops-agent");
    for (int index = 0; index < 25; index++) {
      session.appendUserMessage("m-" + index);
    }

    Prompt prompt = builder.build(session, profile(10, 20));

    List<Prompt.Message> history = prompt.messages().subList(2, prompt.messages().size());
    assertEquals(20, history.size());
    assertEquals("m-5", history.get(0).content());
  }

  @Test
  @DisplayName("system prompt 末尾含当前日期时间")
  void build_systemPromptContainsCurrentDatetime() {
    PromptBuilder builder =
        new PromptBuilder(new ContextLoader(Path.of(".")), List::of, fixedClock());

    Prompt prompt = builder.build(new Session("s-1", "ops-agent"), profile(10, 20));

    assertTrue(prompt.messages().get(0).content().contains("2026-08-13T00:00:00Z"));
  }

  @Test
  @DisplayName("memory service 内容注入第二段 system 消息")
  void build_injectsMemoryContextAsSystemMessage() {
    PromptBuilder builder =
        new PromptBuilder(
            new ContextLoader(Path.of(".")),
            List::of,
            fixedClock(),
            new StaticMemoryService("## 核心记忆\n- 用户偏好 Java"));

    Prompt prompt = builder.build(new Session("s-1", "ops-agent"), profile(10, 20));

    assertEquals("system", prompt.messages().get(1).role());
    assertTrue(prompt.messages().get(1).content().contains("用户偏好 Java"));
  }

  @Test
  @DisplayName("旧构造器默认保留未启用长期记忆提示")
  void build_defaultConstructorUsesNoOpMemoryFallback() {
    PromptBuilder builder =
        new PromptBuilder(new ContextLoader(Path.of(".")), List::of, fixedClock());

    Prompt prompt = builder.build(new Session("s-1", "ops-agent"), profile(10, 20));

    assertTrue(prompt.messages().get(1).content().contains("Long-term memory is not enabled yet."));
  }

  private static Clock fixedClock() {
    return Clock.fixed(Instant.parse("2026-08-13T00:00:00Z"), ZoneOffset.UTC);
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

  private record StaticMemoryService(String context) implements MemoryService {

    @Override
    public String buildContext(Session session) {
      return context;
    }

    @Override
    public void remember(String content, MemoryScope scope) {}

    @Override
    public List<String> recall(String keyword) {
      return List.of();
    }
  }
}
