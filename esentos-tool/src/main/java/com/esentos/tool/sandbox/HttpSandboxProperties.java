package com.esentos.tool.sandbox;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * HTTP sandbox allowlist.
 *
 * @param allowedDomains exact domains or wildcard subdomain patterns
 * @author ESentOS Team
 */
@ConfigurationProperties(prefix = "http")
public record HttpSandboxProperties(List<String> allowedDomains) {

  public HttpSandboxProperties {
    allowedDomains = allowedDomains == null ? List.of() : List.copyOf(allowedDomains);
  }
}
