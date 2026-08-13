package com.esentos.core.runtime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.profile.Profile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContextLoaderTest {

  @TempDir private Path tempDir;

  @Test
  @DisplayName("改文件后下一次build立即读到新内容")
  void load_readsFileEveryTimeWithoutCache() throws IOException {
    Path bootstrap = tempDir.resolve("AGENTS.md");
    Files.writeString(bootstrap, "old");
    ContextLoader loader = new ContextLoader(tempDir);
    Profile profile = profile(List.of("AGENTS.md"), List.of());

    assertTrue(loader.load(profile).contains("old"));

    Files.writeString(bootstrap, "new");

    assertTrue(loader.load(profile).contains("new"));
  }

  @Test
  @DisplayName("Skill引用缺失报错")
  void loadWhenSkillMissing_throwsException() {
    ContextLoader loader = new ContextLoader(tempDir);

    assertThrows(
        ContextLoadException.class, () -> loader.load(profile(List.of(), List.of("missing"))));
  }

  @Test
  @DisplayName("Bootstrap缺失WARN并继续")
  void loadWhenBootstrapMissing_continues() {
    ContextLoader loader = new ContextLoader(tempDir);

    String context = loader.load(profile(List.of("AGENTS.md"), List.of()));

    assertTrue(context.isBlank());
  }

  private static Profile profile(List<String> bootstrap, List<String> skills) {
    return new Profile(
        "ops-agent",
        "Ops assistant",
        new Profile.Identity("Ops", "Help safely"),
        new Profile.Provider("deepseek", "deepseek-chat", 0.7D),
        List.of(),
        skills,
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        bootstrap,
        new Profile.Settings(10, 20));
  }
}
