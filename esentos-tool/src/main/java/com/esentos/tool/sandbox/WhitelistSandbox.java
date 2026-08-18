package com.esentos.tool.sandbox;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Core-stage application allowlist sandbox.
 *
 * @author ESentOS Team
 */
@Component
public class WhitelistSandbox implements Sandbox {

  private static final String WILDCARD_PREFIX = "*.";

  private final List<Path> allowedRoots;
  private final Set<String> allowedCommands;
  private final List<String> allowedDomainPatterns;

  public WhitelistSandbox(
      FileSandboxProperties fileProperties,
      ShellSandboxProperties shellProperties,
      HttpSandboxProperties httpProperties) {
    this.allowedRoots =
        fileProperties.allowedPaths().stream()
            .filter(path -> !path.isBlank())
            .map(path -> Path.of(path).normalize().toAbsolutePath())
            .toList();
    this.allowedCommands =
        shellProperties.allowedCommands().stream()
            .filter(command -> !command.isBlank())
            .collect(Collectors.toUnmodifiableSet());
    this.allowedDomainPatterns =
        httpProperties.allowedDomains().stream()
            .filter(domain -> !domain.isBlank())
            .map(domain -> domain.toLowerCase(Locale.ROOT))
            .toList();
  }

  @Override
  public void enforce(SandboxAction action) {
    Objects.requireNonNull(action, "action");
    switch (action.type()) {
      case FILE_ACCESS:
        checkFilePath(action.target());
        break;
      case SHELL_EXEC:
        checkShellCommand(action.target());
        break;
      case HTTP_REQUEST:
        checkHttpUrl(action.target());
        break;
      default:
        throw new SandboxViolationException("未知沙箱动作: " + action.type());
    }
  }

  private void checkFilePath(String rawPath) {
    if (rawPath == null || rawPath.isBlank()) {
      throw new SandboxViolationException("路径不能为空");
    }
    Path target = Path.of(rawPath).normalize().toAbsolutePath();
    boolean allowed = allowedRoots.stream().anyMatch(target::startsWith);
    if (!allowed) {
      throw new SandboxViolationException("路径不在白名单内: " + rawPath);
    }
  }

  private void checkShellCommand(String command) {
    if (command == null || command.isBlank()) {
      throw new SandboxViolationException("命令不能为空");
    }
    String firstToken = command.trim().split("\\s+")[0];
    if (!allowedCommands.contains(firstToken)) {
      throw new SandboxViolationException("命令不在白名单内: " + firstToken);
    }
  }

  private void checkHttpUrl(String url) {
    if (url == null || url.isBlank()) {
      throw new SandboxViolationException("URL 不能为空");
    }
    String host = parseHost(url);
    if (host == null || host.isBlank()) {
      throw new SandboxViolationException("URL 缺少域名: " + url);
    }
    String normalizedHost = host.toLowerCase(Locale.ROOT);
    boolean allowed =
        allowedDomainPatterns.stream().anyMatch(pattern -> matchesDomain(normalizedHost, pattern));
    if (!allowed) {
      throw new SandboxViolationException("域名不在白名单内: " + host);
    }
  }

  private static String parseHost(String url) {
    try {
      return URI.create(url).getHost();
    } catch (IllegalArgumentException e) {
      throw new SandboxViolationException("URL 格式非法: " + url);
    }
  }

  private static boolean matchesDomain(String host, String pattern) {
    if (pattern.startsWith(WILDCARD_PREFIX)) {
      String suffix = pattern.substring(WILDCARD_PREFIX.length());
      return host.length() > suffix.length() && host.endsWith("." + suffix);
    }
    return host.equals(pattern);
  }
}
