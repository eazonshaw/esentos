package com.esentos.provider;

import com.esentos.core.provider.Prompt;
import java.util.List;

/**
 * Request sent to one concrete model client.
 *
 * @author ESentOS Team
 */
public record ModelRequest(
    String model,
    Double temperature,
    List<Prompt.Message> messages,
    List<ModelToolSchema> tools,
    boolean autoExecuteTools) {

  public ModelRequest {
    messages = messages == null ? List.of() : List.copyOf(messages);
    tools = tools == null ? List.of() : List.copyOf(tools);
  }
}
