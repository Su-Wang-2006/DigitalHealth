package shukangbao.ai.chat;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Component
public class ChatPersistenceStore {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");
    private static final String DEFAULT_SESSION_TITLE = "实时问答";
    private static final int TITLE_MAX_LENGTH = 18;
    private static final int PREVIEW_MAX_LENGTH = 40;

    private final DataSource dataSource;

    public ChatPersistenceStore(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostConstruct
    public void ensureSchema() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS chat_sessions (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        session_id VARCHAR(64) NOT NULL,
                        title VARCHAR(255) NOT NULL,
                        last_message VARCHAR(500) NULL,
                        created_at DATETIME NOT NULL,
                        updated_at DATETIME NOT NULL,
                        UNIQUE KEY uk_chat_sessions_user_session (user_id, session_id),
                        KEY idx_chat_sessions_user_updated (user_id, updated_at)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        message_id VARCHAR(64) NOT NULL,
                        chat_session_id BIGINT NOT NULL,
                        text_content TEXT NULL,
                        is_user BIT NOT NULL,
                        image_url VARCHAR(512) NULL,
                        is_image BIT NOT NULL,
                        is_voice BIT NOT NULL,
                        voice_duration INT NOT NULL DEFAULT 0,
                        voice_file_path VARCHAR(512) NULL,
                        created_at DATETIME NOT NULL,
                        UNIQUE KEY uk_chat_messages_message_id (message_id),
                        KEY idx_chat_messages_session_created (chat_session_id, created_at),
                        CONSTRAINT fk_chat_messages_session FOREIGN KEY (chat_session_id)
                            REFERENCES chat_sessions (id) ON DELETE CASCADE
                    )
                    """);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to ensure chat history tables", exception);
        }
    }

    public List<ChatHistorySessionItem> getSessions(long userId) {
        String sql = """
                SELECT session_id, title, last_message, created_at, updated_at
                FROM chat_sessions
                WHERE user_id = ?
                ORDER BY updated_at DESC
                """;
        List<ChatHistorySessionItem> results = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    results.add(new ChatHistorySessionItem(
                            resultSet.getString("session_id"),
                            safe(resultSet.getString("title")),
                            safe(resultSet.getString("last_message")),
                            toEpochMillis(resultSet.getTimestamp("created_at")),
                            toEpochMillis(resultSet.getTimestamp("updated_at"))
                    ));
                }
            }
            return results;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load chat sessions", exception);
        }
    }

    public List<ChatHistoryMessageItem> getMessages(long userId, String sessionId) {
        return getMessages(userId, sessionId, 0);
    }

    public List<ChatHistoryMessageItem> getRecentMessages(long userId, String sessionId, int limit) {
        return getMessages(userId, sessionId, limit);
    }

    public void saveMessage(long userId, String sessionId, ChatHistoryMessageItem message) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long sessionRowId = ensureSessionRow(connection, userId, sessionId);
                upsertMessage(connection, sessionRowId, message);
                updateSessionMetadata(connection, sessionRowId, message);
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to save chat message", exception);
        }
    }

    private List<ChatHistoryMessageItem> getMessages(long userId, String sessionId, int limit) {
        String sql = """
                SELECT m.message_id, m.text_content, m.is_user, m.image_url, m.is_image, m.is_voice,
                       m.voice_duration, m.voice_file_path, m.created_at
                FROM chat_messages m
                INNER JOIN chat_sessions s ON s.id = m.chat_session_id
                WHERE s.user_id = ? AND s.session_id = ?
                ORDER BY m.created_at ASC
                """;
        List<ChatHistoryMessageItem> results = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, sessionId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    results.add(new ChatHistoryMessageItem(
                            resultSet.getString("message_id"),
                            safe(resultSet.getString("text_content")),
                            resultSet.getBoolean("is_user"),
                            resultSet.getString("image_url"),
                            resultSet.getBoolean("is_image"),
                            resultSet.getBoolean("is_voice"),
                            resultSet.getInt("voice_duration"),
                            resultSet.getString("voice_file_path"),
                            toEpochMillis(resultSet.getTimestamp("created_at"))
                    ));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load chat messages", exception);
        }

        if (limit <= 0 || results.size() <= limit) {
            return results;
        }
        return results.subList(results.size() - limit, results.size());
    }

    private long ensureSessionRow(Connection connection, long userId, String sessionId) throws SQLException {
        try (PreparedStatement find = connection.prepareStatement(
                "SELECT id FROM chat_sessions WHERE user_id = ? AND session_id = ? LIMIT 1")) {
            find.setLong(1, userId);
            find.setString(2, sessionId);
            try (ResultSet resultSet = find.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }
            }
        }

        LocalDateTime now = LocalDateTime.now();
        try (PreparedStatement insert = connection.prepareStatement(
                """
                        INSERT INTO chat_sessions (user_id, session_id, title, last_message, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                Statement.RETURN_GENERATED_KEYS
        )) {
            insert.setLong(1, userId);
            insert.setString(2, sessionId);
            insert.setString(3, DEFAULT_SESSION_TITLE);
            insert.setString(4, DEFAULT_SESSION_TITLE);
            insert.setTimestamp(5, Timestamp.valueOf(now));
            insert.setTimestamp(6, Timestamp.valueOf(now));
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Failed to create chat session row");
    }

    private void upsertMessage(Connection connection, long sessionRowId, ChatHistoryMessageItem message) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                """
                        INSERT INTO chat_messages (
                            message_id, chat_session_id, text_content, is_user, image_url, is_image,
                            is_voice, voice_duration, voice_file_path, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                            text_content = VALUES(text_content),
                            is_user = VALUES(is_user),
                            image_url = VALUES(image_url),
                            is_image = VALUES(is_image),
                            is_voice = VALUES(is_voice),
                            voice_duration = VALUES(voice_duration),
                            voice_file_path = VALUES(voice_file_path),
                            created_at = VALUES(created_at)
                        """
        )) {
            statement.setString(1, message.id());
            statement.setLong(2, sessionRowId);
            statement.setString(3, blankToNull(message.text()));
            statement.setBoolean(4, message.isUser());
            statement.setString(5, blankToNull(message.imageUrl()));
            statement.setBoolean(6, message.isImage());
            statement.setBoolean(7, message.isVoice());
            statement.setInt(8, Math.max(message.voiceDuration(), 0));
            statement.setString(9, blankToNull(message.voiceFilePath()));
            statement.setTimestamp(10, toTimestamp(message.createdAt()));
            statement.executeUpdate();
        }
    }

    private void updateSessionMetadata(Connection connection, long sessionRowId, ChatHistoryMessageItem message) throws SQLException {
        String currentTitle = DEFAULT_SESSION_TITLE;
        long createdAt = System.currentTimeMillis();

        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT title, created_at FROM chat_sessions WHERE id = ? LIMIT 1")) {
            statement.setLong(1, sessionRowId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    currentTitle = safe(resultSet.getString("title"));
                    createdAt = toEpochMillis(resultSet.getTimestamp("created_at"));
                }
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                """
                        UPDATE chat_sessions
                        SET title = ?, last_message = ?, created_at = ?, updated_at = ?
                        WHERE id = ?
                        """
        )) {
            statement.setString(1, buildSessionTitle(currentTitle, message));
            statement.setString(2, buildSessionPreview(message));
            statement.setTimestamp(3, toTimestamp(createdAt));
            statement.setTimestamp(4, toTimestamp(message.createdAt()));
            statement.setLong(5, sessionRowId);
            statement.executeUpdate();
        }
    }

    private String buildSessionTitle(String existingTitle, ChatHistoryMessageItem message) {
        String normalized = safe(existingTitle).trim();
        if (!normalized.isEmpty() && !DEFAULT_SESSION_TITLE.equals(normalized)) {
            return normalized;
        }
        if (message.isUser() && !safe(message.text()).isBlank()) {
            return truncate(safe(message.text()).trim(), TITLE_MAX_LENGTH);
        }
        return normalized.isBlank() ? DEFAULT_SESSION_TITLE : normalized;
    }

    private String buildSessionPreview(ChatHistoryMessageItem message) {
        String preview;
        if (message.isImage()) {
            preview = "[图片] " + safe(message.text()).trim();
        } else if (message.isVoice()) {
            preview = "[语音] " + safe(message.text()).trim();
        } else {
            preview = safe(message.text()).trim();
        }
        return truncate(preview, PREVIEW_MAX_LENGTH);
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String blankToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    private Timestamp toTimestamp(long epochMillis) {
        return Timestamp.valueOf(LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZONE_ID));
    }

    private long toEpochMillis(Timestamp timestamp) {
        if (timestamp == null) {
            return System.currentTimeMillis();
        }
        return timestamp.toInstant().atZone(ZONE_ID).toInstant().toEpochMilli();
    }
}
