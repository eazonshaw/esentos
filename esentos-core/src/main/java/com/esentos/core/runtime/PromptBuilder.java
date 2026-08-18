package com.esentos.core.runtime;

import com.esentos.core.memory.MemoryService;
import com.esentos.core.memory.NoOpMemoryServiceImpl;
import com.esentos.core.profile.Profile;
import com.esentos.core.provider.Prompt;
import com.esentos.core.provider.ToolSchema;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Builds model prompts from profile context, memory placeholder, and recent session history.
 *
 * @author ESentOS Team
 */
public class PromptBuilder {

  public static final int DEFAULT_MAX_HISTORY_TURNS = 20;

  private final ContextLoader contextLoader;
  private final Supplier<List<ToolSchema>> toolSchemas;
  private final Clock clock;
  private final MemoryService memoryService;

  public PromptBuilder(ContextLoader contextLoader, Supplier<List<ToolSchema>> toolSchemas) {
    this(contextLoader, toolSchemas, Clock.systemDefaultZone());
  }

  public PromptBuilder(
      ContextLoader contextLoader, Supplier<List<ToolSchema>> toolSchemas, Clock clock) {
    this(contextLoader, toolSchemas, clock, NoOpMemoryServiceImpl.INSTANCE);
  }

  public PromptBuilder(
      ContextLoader contextLoader,
      Supplier<List<ToolSchema>> toolSchemas,
      Clock clock,
      MemoryService memoryService) {
    this.contextLoader = Objects.requireNonNull(contextLoader, "contextLoader");
    this.toolSchemas = Objects.requireNonNull(toolSchemas, "toolSchemas");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.memoryService = Objects.requireNonNull(memoryService, "memoryService");
  }

  public Prompt build(Session session, Profile profile) {
    List<Prompt.Message> messages = new ArrayList<>();
    messages.add(new Prompt.Message("system", systemPrompt(profile)));
    String memoryContext = memoryService.buildContext(session);
    if (!memoryContext.isBlank()) {
      messages.add(new Prompt.Message("system", memoryContext));
    }
    for (Session.Turn turn : recentTurns(session, maxHistoryTurns(profile))) {
      messages.add(new Prompt.Message(turn.role(), turn.content()));
    }
    return new Prompt(messages, toolSchemas.get());
  }

  private String systemPrompt(Profile profile) {
    StringBuilder builder = new StringBuilder();
    if (profile.identity() != null && profile.identity().prompt() != null) {
      builder.append(profile.identity().prompt()).append(System.lineSeparator());
    }
    String loadedContext = contextLoader.load(profile);
    if (!loadedContext.isBlank()) {
      builder.append(loadedContext).append(System.lineSeparator());
    }
    builder.append("Current datetime: ");
    builder.append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(ZonedDateTime.now(clock)));
    return builder.toString();
  }

  private static List<Session.Turn> recentTurns(Session session, int maxHistoryTurns) {
    List<Session.Turn> turns = session.turns();
    int fromIndex = Math.max(0, turns.size() - maxHistoryTurns);
    return turns.subList(fromIndex, turns.size());
  }

  private static int maxHistoryTurns(Profile profile) {
    if (profile.settings() == null || profile.settings().maxHistoryTurns() == null) {
      return DEFAULT_MAX_HISTORY_TURNS;
    }
    return profile.settings().maxHistoryTurns();
  }
}
