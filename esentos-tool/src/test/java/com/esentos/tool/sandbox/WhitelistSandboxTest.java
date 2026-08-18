package com.esentos.tool.sandbox;

import static com.esentos.tool.sandbox.ActionType.FILE_ACCESS;
import static com.esentos.tool.sandbox.ActionType.HTTP_REQUEST;
import static com.esentos.tool.sandbox.ActionType.SHELL_EXEC;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WhitelistSandboxTest {

  @TempDir Path tempDir;

  @Test
  @DisplayName("文件路径_白名单内放行_白名单外拒绝")
  void fileAccess_allowsInsideRootAndRejectsOutsideRoot() {
    WhitelistSandbox sandbox = sandbox(List.of(tempDir.toString()), List.of(), List.of());

    assertDoesNotThrow(
        () -> sandbox.enforce(new SandboxAction(FILE_ACCESS, tempDir.resolve("a.txt").toString())));
    assertThrows(
        SandboxViolationException.class,
        () ->
            sandbox.enforce(
                new SandboxAction(
                    FILE_ACCESS, tempDir.getParent().resolve("outside.txt").toString())));
  }

  @Test
  @DisplayName("相对路径穿越必须被拦")
  void fileAccess_rejectsRelativeTraversalOutsideAllowedRoot() {
    WhitelistSandbox sandbox = sandbox(List.of(tempDir.toString()), List.of(), List.of());
    String traversal =
        tempDir.resolve("child").resolve("..").resolve("..").resolve("secret.txt").toString();

    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(FILE_ACCESS, traversal)));
  }

  @Test
  @DisplayName("shell_白名单内放行_白名单外拒绝")
  void shellExec_allowsWhitelistedFirstTokenAndRejectsOthers() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of("echo"), List.of());

    assertDoesNotThrow(() -> sandbox.enforce(new SandboxAction(SHELL_EXEC, "echo hello")));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(SHELL_EXEC, "rm -rf /tmp/nothing")));
  }

  @Test
  @DisplayName("shell_首 token 前导空格可处理_大小写变体不绕过")
  void shellExec_trimsLeadingSpacesAndKeepsCaseSensitiveCommandMatching() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of("echo"), List.of());

    assertDoesNotThrow(() -> sandbox.enforce(new SandboxAction(SHELL_EXEC, "  echo hello")));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(SHELL_EXEC, "Echo hello")));
  }

  @Test
  @DisplayName("HTTP 域名_精确匹配放行_白名单外拒绝")
  void httpRequest_allowsExactDomainAndRejectsOutsideDomain() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of(), List.of("example.com"));

    assertDoesNotThrow(
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://example.com/x")));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://evil.example.com/x")));
  }

  @Test
  @DisplayName("通配符域名_命中真实子域_不能被形似域名绕过")
  void httpRequest_wildcardMatchesSubdomainButRejectsLookalikeDomain() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of(), List.of("*.example.com"));

    assertDoesNotThrow(
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://api.example.com/x")));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://evil-example.com/x")));
  }

  @Test
  @DisplayName("空白名单表示全部拒绝")
  void emptyAllowlists_rejectAllActions() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of(), List.of());

    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(FILE_ACCESS, tempDir.toString())));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(SHELL_EXEC, "echo hello")));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://example.com/x")));
  }

  @Test
  @DisplayName("HTTP URL 缺少域名或格式非法应被拒绝")
  void httpRequest_rejectsMissingOrMalformedHost() {
    WhitelistSandbox sandbox = sandbox(List.of(), List.of(), List.of("example.com"));

    SandboxViolationException missingHost =
        assertThrows(
            SandboxViolationException.class,
            () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "mailto:ops@example.com")));
    assertTrue(missingHost.getMessage().contains("缺少域名"));
    assertThrows(
        SandboxViolationException.class,
        () -> sandbox.enforce(new SandboxAction(HTTP_REQUEST, "https://exa mple.com/x")));
  }

  private static WhitelistSandbox sandbox(
      List<String> allowedPaths, List<String> allowedCommands, List<String> allowedDomains) {
    return new WhitelistSandbox(
        new FileSandboxProperties(allowedPaths),
        new ShellSandboxProperties(allowedCommands),
        new HttpSandboxProperties(allowedDomains));
  }
}
