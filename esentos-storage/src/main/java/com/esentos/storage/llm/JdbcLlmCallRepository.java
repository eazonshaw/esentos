package com.esentos.storage.llm;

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
 * JDBC implementation backed by the hand-maintained llm_calls table.
 *
 * @author ESentOS Team
 */
public class JdbcLlmCallRepository implements LlmCallRepository {

  private final DataSource dataSource;

  public JdbcLlmCallRepository(DataSource dataSource) {
    this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
  }

  @Override
  public LlmCall save(LlmCall llmCall) {
    String sql =
        """
        INSERT INTO llm_calls (
          session_id, provider, model, input_tokens, output_tokens, total_tokens,
          latency_millis, success, error_message, created_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      bindInsert(statement, llmCall);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        Long id = keys.next() ? keys.getLong(1) : null;
        return withId(llmCall, id);
      }
    } catch (SQLException e) {
      throw new LlmCallStorageException("Failed to save llm_call", e);
    }
  }

  @Override
  public List<LlmCall> findBySessionId(String sessionId) {
    String sql = "SELECT * FROM llm_calls WHERE session_id = ? ORDER BY id";
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, sessionId);
      try (ResultSet resultSet = statement.executeQuery()) {
        List<LlmCall> result = new ArrayList<>();
        while (resultSet.next()) {
          result.add(fromResultSet(resultSet));
        }
        return List.copyOf(result);
      }
    } catch (SQLException e) {
      throw new LlmCallStorageException("Failed to read llm_calls", e);
    }
  }

  private static void bindInsert(PreparedStatement statement, LlmCall llmCall) throws SQLException {
    statement.setString(1, llmCall.sessionId());
    statement.setString(2, llmCall.provider());
    statement.setString(3, llmCall.model());
    statement.setInt(4, llmCall.inputTokens());
    statement.setInt(5, llmCall.outputTokens());
    statement.setInt(6, llmCall.totalTokens());
    statement.setLong(7, llmCall.latencyMillis());
    statement.setBoolean(8, llmCall.success());
    statement.setString(9, llmCall.errorMessage());
    statement.setString(10, llmCall.createdAt().toString());
  }

  private static LlmCall fromResultSet(ResultSet resultSet) throws SQLException {
    return new LlmCall(
        resultSet.getLong("id"),
        resultSet.getString("session_id"),
        resultSet.getString("provider"),
        resultSet.getString("model"),
        resultSet.getInt("input_tokens"),
        resultSet.getInt("output_tokens"),
        resultSet.getInt("total_tokens"),
        resultSet.getLong("latency_millis"),
        resultSet.getBoolean("success"),
        resultSet.getString("error_message"),
        Instant.parse(resultSet.getString("created_at")));
  }

  private static LlmCall withId(LlmCall llmCall, Long id) {
    return new LlmCall(
        id,
        llmCall.sessionId(),
        llmCall.provider(),
        llmCall.model(),
        llmCall.inputTokens(),
        llmCall.outputTokens(),
        llmCall.totalTokens(),
        llmCall.latencyMillis(),
        llmCall.success(),
        llmCall.errorMessage(),
        llmCall.createdAt());
  }
}
