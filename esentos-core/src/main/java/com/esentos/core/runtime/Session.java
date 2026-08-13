package com.esentos.core.runtime;

import com.esentos.core.provider.LlmResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * In-memory conversation state consumed by the ReAct runtime.
 *
 * @author ESentOS Team
 */
public final class Session {

  private final String id;
  private final String profileName;
  private final List<Turn> turns = new ArrayList<>();

  public Session(String id, String profileName) {
    this.id = Objects.requireNonNull(id, "id");
    this.profileName = Objects.requireNonNull(profileName, "profileName");
  }

  public String id() {
    return id;
  }

  public String profileName() {
    return profileName;
  }

  public List<Turn> turns() {
    return List.copyOf(turns);
  }

  public void appendUserMessage(String content) {
    append("user", content);
  }

  public void appendAssistantResponse(LlmResponse response) {
    append("assistant", response.content());
  }

  public void appendToolResult(ToolExecutionResult result) {
    append("tool", result.content());
  }

  public void append(String role, String content) {
    turns.add(new Turn(role, content));
  }

  /** One persisted or pending conversation turn. */
  public record Turn(String role, String content) {}
}
