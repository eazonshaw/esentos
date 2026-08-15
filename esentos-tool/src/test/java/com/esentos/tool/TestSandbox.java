package com.esentos.tool;

import com.esentos.tool.sandbox.Sandbox;
import com.esentos.tool.sandbox.SandboxAction;
import java.io.File;
import java.net.URI;
import java.util.List;
import java.util.Set;

/**
 * Test stub for the lesson-20 interface call form: allows whitelisted targets and throws a plain
 * {@link RuntimeException} otherwise (lesson 24 replaces this with the real WhitelistSandbox and
 * its dedicated exception type).
 *
 * @author ESentOS Team
 */
public final class TestSandbox implements Sandbox {

  private final List<String> allowedPathPrefixes;
  private final Set<String> allowedCommands;
  private final Set<String> allowedDomains;

  public TestSandbox(
      List<String> allowedPathPrefixes, Set<String> allowedCommands, Set<String> allowedDomains) {
    this.allowedPathPrefixes = List.copyOf(allowedPathPrefixes);
    this.allowedCommands = Set.copyOf(allowedCommands);
    this.allowedDomains = Set.copyOf(allowedDomains);
  }

  @Override
  public void enforce(SandboxAction action) {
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
        throw new IllegalArgumentException("Unknown action type: " + action.type());
    }
  }

  private void checkFilePath(String path) {
    boolean allowed =
        allowedPathPrefixes.stream()
            .anyMatch(prefix -> path.equals(prefix) || path.startsWith(prefix + File.separator));
    if (!allowed) {
      throw new RuntimeException("路径不在白名单内: " + path);
    }
  }

  private void checkShellCommand(String command) {
    String firstToken = command.trim().split("\\s+")[0];
    if (!allowedCommands.contains(firstToken)) {
      throw new RuntimeException("命令不在白名单内: " + firstToken);
    }
  }

  private void checkHttpUrl(String url) {
    String host = URI.create(url).getHost();
    if (host == null || !allowedDomains.contains(host)) {
      throw new RuntimeException("域名不在白名单内: " + host);
    }
  }
}
