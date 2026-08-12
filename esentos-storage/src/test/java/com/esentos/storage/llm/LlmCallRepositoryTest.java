package com.esentos.storage.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class LlmCallRepositoryTest {

  @TempDir Path tempDir;

  @Test
  @DisplayName("手工建表脚本建出的 llm_calls 能存能读")
  void schemaScriptCreatesLlmCallsWithSuccessAndErrorMessageColumns() throws Exception {
    Path db = tempDir.resolve("oryxos.db");
    String jdbcUrl = "jdbc:sqlite:" + db;
    try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
      connection
          .createStatement()
          .execute(Files.readString(Path.of("src/main/resources/schema.sql")));
    }
    SQLiteDataSource dataSource = new SQLiteDataSource();
    dataSource.setUrl(jdbcUrl);
    JdbcLlmCallRepository repository = new JdbcLlmCallRepository(dataSource);

    repository.save(
        LlmCall.create(
            "s-1",
            "deepseek",
            "deepseek-chat",
            1,
            2,
            3,
            9L,
            false,
            "timeout",
            Instant.parse("2026-08-12T00:00:00Z")));

    LlmCall loaded = repository.findBySessionId("s-1").get(0);
    assertEquals("s-1", loaded.sessionId());
    assertFalse(loaded.success());
    assertEquals("timeout", loaded.errorMessage());
    assertTrue(loaded.id() > 0L);
  }
}
