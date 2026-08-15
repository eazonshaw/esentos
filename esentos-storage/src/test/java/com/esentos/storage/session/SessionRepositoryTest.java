package com.esentos.storage.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.esentos.core.runtime.Session;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class SessionRepositoryTest {

  @TempDir Path tempDir;

  @Test
  @DisplayName("手工建表后 Session 可保存、读取并恢复消息历史")
  void saveAndLoad_roundTripsSessionHistory() throws Exception {
    Path database = tempDir.resolve("esentos.db");
    String jdbcUrl = "jdbc:sqlite:" + database;
    try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
      for (String statement :
          Files.readString(Path.of("src/main/resources/schema.sql")).split(";")) {
        String trimmed = statement.trim();
        if (!trimmed.isEmpty()) {
          connection.createStatement().execute(trimmed);
        }
      }
    }
    SQLiteDataSource dataSource = new SQLiteDataSource();
    dataSource.setUrl(jdbcUrl);
    JdbcSessionRepository repository = new JdbcSessionRepository(dataSource);
    Session original =
        new Session(
            "session-1",
            "default",
            "cli",
            "wang",
            Instant.parse("2026-08-15T00:00:00Z"),
            Instant.parse("2026-08-15T00:00:00Z"),
            null,
            "active");
    original.append("user", "hello\tworld");
    original.append("assistant", "line one\nline two");

    repository.save(original);
    Session loaded = repository.findById("session-1").orElseThrow();

    assertEquals(original.id(), loaded.id());
    assertEquals(original.channel(), loaded.channel());
    assertEquals(original.userId(), loaded.userId());
    assertEquals(original.turns(), loaded.turns());
  }
}
