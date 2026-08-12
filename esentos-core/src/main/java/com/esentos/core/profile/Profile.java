package com.esentos.core.profile;

import java.util.List;
import java.util.Map;

/**
 * Agent runtime profile loaded from .oryxos/profiles.
 *
 * @author ESentOS Team
 */
public record Profile(
    String name,
    String description,
    Identity identity,
    Provider provider,
    List<String> tools,
    List<String> skills,
    List<String> mcpServers,
    List<String> channels,
    List<Map<String, Object>> notifyChannels,
    List<ScheduleConfig> schedules,
    List<String> bootstrap,
    Settings settings) {

  public Profile {
    tools = tools == null ? List.of() : List.copyOf(tools);
    skills = skills == null ? List.of() : List.copyOf(skills);
    mcpServers = mcpServers == null ? List.of() : List.copyOf(mcpServers);
    channels = channels == null ? List.of() : List.copyOf(channels);
    notifyChannels = notifyChannels == null ? List.of() : List.copyOf(notifyChannels);
    schedules = schedules == null ? List.of() : List.copyOf(schedules);
    bootstrap = bootstrap == null ? List.of() : List.copyOf(bootstrap);
  }

  public record Identity(String agentName, String prompt) {}

  public record Provider(String name, String model, Double temperature) {}

  public record ScheduleConfig(String name, String cron, String timezone, String message) {}

  public record Settings(Integer maxIterations, Integer maxHistoryTurns) {}
}
