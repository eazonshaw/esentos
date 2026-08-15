package com.esentos.storage.session;

import com.esentos.core.runtime.Session;
import com.esentos.core.runtime.SessionRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * SQLite/JDBC session repository.
 *
 * @author ESentOS Team
 */
public final class JdbcSessionRepository implements SessionRepository {

  private static final String MESSAGE_SEPARATOR = "\n";
  private final DataSource dataSource;

  public JdbcSessionRepository(DataSource dataSource) {
    this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
  }

  @Override
  public void save(Session session) {
    String sql =
        """
        INSERT INTO sessions (
          session_id, profile_name, channel, user_id, messages_json, status,
          created_at, last_active_at, archived_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(session_id) DO UPDATE SET
          messages_json = excluded.messages_json,
          status = excluded.status,
          last_active_at = excluded.last_active_at,
          archived_at = excluded.archived_at
        """;
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, session.id());
      statement.setString(2, session.profileName());
      statement.setString(3, session.channel());
      statement.setString(4, session.userId());
      statement.setString(5, encode(session.turns()));
      statement.setString(6, session.status());
      statement.setString(7, session.createdAt().toString());
      statement.setString(8, session.lastActiveAt().toString());
      statement.setString(9, session.archivedAt() == null ? null : session.archivedAt().toString());
      statement.executeUpdate();
    } catch (SQLException exception) {
      throw new SessionStorageException("Failed to save session", exception);
    }
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    String sql = "SELECT * FROM sessions WHERE session_id = ?";
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, sessionId);
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next() ? Optional.of(fromResultSet(resultSet)) : Optional.empty();
      }
    } catch (SQLException exception) {
      throw new SessionStorageException("Failed to read session", exception);
    }
  }

  private static Session fromResultSet(ResultSet resultSet) throws SQLException {
    Session session =
        new Session(
            resultSet.getString("session_id"),
            resultSet.getString("profile_name"),
            resultSet.getString("channel"),
            resultSet.getString("user_id"),
            Instant.parse(resultSet.getString("created_at")),
            Instant.parse(resultSet.getString("last_active_at")),
            parseInstant(resultSet.getString("archived_at")),
            resultSet.getString("status"));
    session.restoreTurns(decode(resultSet.getString("messages_json")));
    return session;
  }

  private static Instant parseInstant(String value) {
    return value == null ? null : Instant.parse(value);
  }

  private static String encode(List<Session.Turn> turns) {
    StringBuilder result = new StringBuilder();
    for (Session.Turn turn : turns) {
      if (result.length() > 0) {
        result.append(MESSAGE_SEPARATOR);
      }
      result.append(escape(turn.role())).append('\t').append(escape(turn.content()));
    }
    return result.toString();
  }

  private static List<Session.Turn> decode(String encoded) {
    if (encoded == null || encoded.isEmpty()) {
      return List.of();
    }
    List<Session.Turn> turns = new ArrayList<>();
    for (String line : encoded.split(MESSAGE_SEPARATOR, -1)) {
      int separator = line.indexOf('\t');
      if (separator < 0) {
        throw new SessionStorageException("Invalid session message encoding", null);
      }
      turns.add(
          new Session.Turn(
              unescape(line.substring(0, separator)), unescape(line.substring(separator + 1))));
    }
    return List.copyOf(turns);
  }

  private static String escape(String value) {
    return value.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t");
  }

  private static String unescape(String value) {
    StringBuilder result = new StringBuilder();
    boolean escaped = false;
    for (char character : value.toCharArray()) {
      if (escaped) {
        result.append(character == 'n' ? '\n' : character == 't' ? '\t' : character);
        escaped = false;
      } else if (character == '\\') {
        escaped = true;
      } else {
        result.append(character);
      }
    }
    if (escaped) {
      result.append('\\');
    }
    return result.toString();
  }
}
