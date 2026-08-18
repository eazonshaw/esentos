package com.esentos.tool.sandbox;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Shell sandbox allowlist.
 *
 * @param allowedCommands command names that shell tool may execute
 * @author ESentOS Team
 */
@ConfigurationProperties(prefix = "shell")
public record ShellSandboxProperties(List<String> allowedCommands) {

  public ShellSandboxProperties {
    allowedCommands = allowedCommands == null ? List.of() : List.copyOf(allowedCommands);
  }
}
