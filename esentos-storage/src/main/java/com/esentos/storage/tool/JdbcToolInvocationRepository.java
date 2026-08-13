package com.esentos.storage.tool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

/**
 * JDBC implementation backed by the hand-maintained tool_invocations table.
 *
 * @author ESentOS Team
 */
public class JdbcToolInvocationRepository implements ToolInvocationRepository {

  private final DataSource dataSource;

  public JdbcToolInvocationRepository(DataSource dataSource) {
    this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
  }

  @Override
  public ToolInvocation save(ToolInvocation toolInvocation) {
    String sql =
        """
        INSERT INTO tool_invocations (
          session_id, tool_name, arguments_json, result, latency_millis,
          success, error_message, created_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      bindInsert(statement, toolInvocation);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        Long id = keys.next() ? keys.getLong(1) : null;
        return withId(toolInvocation, id);
      }
    } catch (SQLException e) {
      throw new ToolInvocationStorageException("Failed to save tool_invocation", e);
    }
  }

  @Override
  public List<ToolInvocation> findBySessionId(String sessionId) {
    String sql = "SELECT * FROM tool_invocations WHERE session_id = ? ORDER BY id";
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, sessionId);
      try (ResultSet resultSet = statement.executeQuery()) {
        List<ToolInvocation> result = new ArrayList<>();
        while (resultSet.next()) {
          result.add(fromResultSet(resultSet));
        }
        return List.copyOf(result);
      }
    } catch (SQLException e) {
      throw new ToolInvocationStorageException("Failed to read tool_invocations", e);
    }
  }

  private static void bindInsert(PreparedStatement statement, ToolInvocation toolInvocation)
      throws SQLException {
    statement.setString(1, toolInvocation.sessionId());
    statement.setString(2, toolInvocation.toolName());
    statement.setString(3, toolInvocation.argumentsJson());
    statement.setString(4, toolInvocation.result());
    statement.setLong(5, toolInvocation.latencyMillis());
    statement.setBoolean(6, toolInvocation.success());
    statement.setString(7, toolInvocation.errorMessage());
    statement.setString(8, toolInvocation.createdAt().toString());
  }

  private static ToolInvocation fromResultSet(ResultSet resultSet) throws SQLException {
    return new ToolInvocation(
        resultSet.getLong("id"),
        resultSet.getString("session_id"),
        resultSet.getString("tool_name"),
        resultSet.getString("arguments_json"),
        resultSet.getString("result"),
        resultSet.getLong("latency_millis"),
        resultSet.getBoolean("success"),
        resultSet.getString("error_message"),
        Instant.parse(resultSet.getString("created_at")));
  }

  private static ToolInvocation withId(ToolInvocation toolInvocation, Long id) {
    return new ToolInvocation(
        id,
        toolInvocation.sessionId(),
        toolInvocation.toolName(),
        toolInvocation.argumentsJson(),
        toolInvocation.result(),
        toolInvocation.latencyMillis(),
        toolInvocation.success(),
        toolInvocation.errorMessage(),
        toolInvocation.createdAt());
  }
}
