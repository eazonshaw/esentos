package com.esentos.tool.notify;

import java.util.Map;

/**
 * A resolved notification destination: channel type plus channel-specific config.
 *
 * @param channelType channel identifier, e.g. {@code webhook} or {@code email}
 * @param config channel-specific settings interpreted by the adapter implementation
 * @author ESentOS Team
 */
public record NotifyTarget(String channelType, Map<String, String> config) {

  public NotifyTarget {
    config = config == null ? Map.of() : Map.copyOf(config);
  }

  @Override
  public Map<String, String> config() {
    return Map.copyOf(config);
  }
}
