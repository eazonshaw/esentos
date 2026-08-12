package com.esentos.core.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileLoaderTest {

  @TempDir Path tempDir;

  @Test
  @DisplayName("合法 YAML 全字段解析")
  void loadValidYaml_parsesAllFields() throws IOException {
    Path profileFile = tempDir.resolve("ops-agent.yaml");
    Files.writeString(
        profileFile,
        """
        name: ops-agent
        description: Ops assistant
        identity:
          agent_name: Ops
          prompt: Help safely
        provider:
          name: deepseek
          model: ${MODEL_NAME}
          temperature: 0.7
        tools:
          - http_get
        skills:
          - ops.md
        mcp_servers:
          - internal-news
        channels:
          - cli
        notify_channels:
          - type: webhook
            url: ${WEBHOOK_URL}
        schedules:
          - name: daily
            cron: "0 0 8 * * *"
            timezone: Asia/Shanghai
            message: hello
        bootstrap:
          - SOUL.md
        settings:
          max_iterations: 10
          max_history_turns: 20
        """);
    ProfileLoader loader =
        new ProfileLoader(
            tempDir,
            Set.of("deepseek"),
            key ->
                Map.of("MODEL_NAME", "deepseek-chat", "WEBHOOK_URL", "https://internal").get(key));

    Profile profile = loader.load(profileFile);

    assertEquals("ops-agent", profile.name());
    assertEquals("Ops", profile.identity().agentName());
    assertEquals("deepseek", profile.provider().name());
    assertEquals("deepseek-chat", profile.provider().model());
    assertEquals(0.7D, profile.provider().temperature());
    assertEquals("http_get", profile.tools().get(0));
    assertEquals("ops.md", profile.skills().get(0));
    assertEquals("internal-news", profile.mcpServers().get(0));
    assertEquals("cli", profile.channels().get(0));
    assertEquals("webhook", profile.notifyChannels().get(0).get("type"));
    assertEquals("daily", profile.schedules().get(0).name());
    assertEquals("SOUL.md", profile.bootstrap().get(0));
    assertEquals(10, profile.settings().maxIterations());
  }

  @Test
  @DisplayName("引用不存在的 provider 报错清晰")
  void loadUnknownProvider_throwsClearError() throws IOException {
    Path profileFile = tempDir.resolve("bad.yaml");
    Files.writeString(
        profileFile,
        """
        name: bad-agent
        provider:
          name: missing
          model: missing-chat
        """);
    ProfileLoader loader = new ProfileLoader(tempDir, Set.of("deepseek"));

    ProfileLoadException exception =
        assertThrows(ProfileLoadException.class, () -> loader.load(profileFile));

    assertEquals("Profile bad-agent references unknown provider: missing", exception.getMessage());
  }

  @Test
  @DisplayName("坏文件不阻断其余加载")
  void loadAll_ignoresBadFilesAndKeepsValidProfiles() throws IOException {
    Files.writeString(
        tempDir.resolve("good.yaml"),
        """
        name: good-agent
        provider:
          name: deepseek
          model: deepseek-chat
        """);
    Files.writeString(
        tempDir.resolve("bad.yaml"),
        """
        name: bad-agent
        provider:
          name: missing
          model: missing-chat
        """);
    ProfileLoader loader = new ProfileLoader(tempDir, Set.of("deepseek"));

    assertEquals(1, loader.loadAll().size());
    assertEquals("good-agent", loader.loadAll().get(0).name());
  }
}
