package com.esentos.core.provider;

import java.util.List;

/**
 * Prompt payload sent to a model provider.
 *
 * @author ESentOS Team
 */
public record Prompt(List<Message> messages, List<ToolSchema> availableTools) {

  public Prompt {
    messages = messages == null ? List.of() : List.copyOf(messages);
    availableTools = availableTools == null ? List.of() : List.copyOf(availableTools);
  }

  public record Message(String role, String content) {}
}
