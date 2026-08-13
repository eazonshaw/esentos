package com.esentos.core.runtime;

import com.esentos.core.profile.Profile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads bootstrap and skill markdown that contributes to the system prompt.
 *
 * @author ESentOS Team
 */
public class ContextLoader {

  private static final String SKILL_FILE_NAME = "SKILL.md";
  private static final Logger LOGGER = LoggerFactory.getLogger(ContextLoader.class);

  private final Path oryxosHome;

  public ContextLoader(Path oryxosHome) {
    this.oryxosHome = Objects.requireNonNull(oryxosHome, "oryxosHome");
  }

  public String load(Profile profile) {
    List<String> sections = new ArrayList<>();
    for (String bootstrap : profile.bootstrap()) {
      readBootstrap(bootstrap).ifPresent(sections::add);
    }
    for (String skill : profile.skills()) {
      sections.add(readRequired(skillPath(skill), "Skill"));
    }
    return String.join(System.lineSeparator(), sections);
  }

  private java.util.Optional<String> readBootstrap(String bootstrap) {
    Path path = oryxosHome.resolve(bootstrap).normalize();
    if (!Files.exists(path)) {
      LOGGER.warn("Bootstrap context file is missing: {}", safePath(path));
      return java.util.Optional.empty();
    }
    return java.util.Optional.of(read(path, "Bootstrap"));
  }

  private String readRequired(Path path, String kind) {
    if (!Files.exists(path)) {
      throw new ContextLoadException(kind + " context file is missing: " + path);
    }
    return read(path, kind);
  }

  private String read(Path path, String kind) {
    try {
      return Files.readString(path);
    } catch (IOException e) {
      throw new ContextLoadException("Failed to read " + kind + " context file: " + path, e);
    }
  }

  private Path skillPath(String skill) {
    Path path = Path.of(skill);
    Path fileName = path.getFileName();
    if (fileName != null && SKILL_FILE_NAME.equals(fileName.toString())) {
      return oryxosHome.resolve(path).normalize();
    }
    return oryxosHome.resolve("skills").resolve(skill).resolve("SKILL.md").normalize();
  }

  private static String safePath(Path path) {
    return path.toString().replace('\r', '_').replace('\n', '_');
  }
}
