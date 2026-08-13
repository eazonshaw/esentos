package com.esentos.storage.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sqlite.SQLiteDataSource;

class ToolInvocationRepositoryTest {

  @Test
  @DisplayName("手工建表脚本建出的tool_invocations能存能读")
  void saveAndFindBySessionId_usesManualSchema() throws Exception {
    DataSource dataSource = dataSource();
    try (Connection connection = dataSource.getConnection()) {
      for (String statement :
          Files.readString(Path.of("src/main/resources/schema.sql")).split(";\n")) {
        String trimmed = statement.trim();
        if (!trimmed.isEmpty()) {
          connection.createStatement().execute(trimmed);
        }
      }
    }
    JdbcToolInvocationRepository repository = new JdbcToolInvocationRepository(dataSource);

    ToolInvocation saved =
        repository.save(
            ToolInvocation.create(
                "s-1",
                "http_get",
                "{}",
                "",
                12L,
                false,
                "timeout",
                Instant.parse("2026-08-13T00:00:00Z")));

    List<ToolInvocation> rows = repository.findBySessionId("s-1");
    assertNotNull(saved.id());
    assertEquals(1, rows.size());
    assertFalse(rows.get(0).success());
    assertEquals("timeout", rows.get(0).errorMessage());
  }

  private static DataSource dataSource() throws Exception {
    String url = "jdbc:sqlite:" + Files.createTempFile("esentos-tool", ".db");
    DriverManager.getConnection(url).close();
    SQLiteDataSource dataSource = new SQLiteDataSource();
    dataSource.setUrl(url);
    return dataSource;
  }
}
