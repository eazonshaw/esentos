package com.esentos.core.runtime;

import com.esentos.core.provider.LlmResponse;
import java.time.Instant;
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
  private final String channel;
  private final String userId;
  private final List<Turn> turns = new ArrayList<>();
  private String status;
  private final Instant createdAt;
  private Instant lastActiveAt;
  private Instant archivedAt;

  public Session(String id, String profileName) {
    this(id, profileName, "unknown", "unknown", Instant.now(), Instant.now(), null, "active");
  }

  public Session(
      String id,
      String profileName,
      String channel,
      String userId,
      Instant createdAt,
      Instant lastActiveAt,
      Instant archivedAt,
      String status) {
    this.id = Objects.requireNonNull(id, "id");
    this.profileName = Objects.requireNonNull(profileName, "profileName");
    this.channel = Objects.requireNonNull(channel, "channel");
    this.userId = Objects.requireNonNull(userId, "userId");
    this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    this.lastActiveAt = Objects.requireNonNull(lastActiveAt, "lastActiveAt");
    this.archivedAt = archivedAt;
    this.status = Objects.requireNonNull(status, "status");
  }

  public String id() {
    return id;
  }

  public String profileName() {
    return profileName;
  }

  public String channel() {
    return channel;
  }

  public String userId() {
    return userId;
  }

  public String status() {
    return status;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant lastActiveAt() {
    return lastActiveAt;
  }

  public Instant archivedAt() {
    return archivedAt;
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
    lastActiveAt = Instant.now();
  }

  public void restoreTurns(List<Turn> restoredTurns) {
    turns.clear();
    turns.addAll(Objects.requireNonNull(restoredTurns, "restoredTurns"));
  }

  public void archive() {
    status = "archived";
    archivedAt = Instant.now();
    lastActiveAt = archivedAt;
  }

  /** One persisted or pending conversation turn. */
  public record Turn(String role, String content) {}
}
