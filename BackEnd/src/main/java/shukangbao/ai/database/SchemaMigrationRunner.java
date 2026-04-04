package shukangbao.ai.database;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

@Component
public class SchemaMigrationRunner {

    private static final Logger LOGGER = Logger.getLogger(SchemaMigrationRunner.class.getName());

    private final DataSource dataSource;

    public SchemaMigrationRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostConstruct
    public void migrate() {
        try (Connection connection = dataSource.getConnection()) {
            ensureUserAuthColumns(connection);
            ensureMemberAvatarColumn(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("数据库结构迁移失败", exception);
        }
    }

    private void ensureUserAuthColumns(Connection connection) throws SQLException {
        Set<String> columns = readColumns(connection, "users");
        if (columns.isEmpty()) {
            LOGGER.info("[SchemaMigration] users table not found yet, skip bootstrap migration");
            return;
        }

        if (!columns.contains("auth_token")) {
            execute(connection, "ALTER TABLE users ADD COLUMN auth_token VARCHAR(255) NULL");
        }

        if (!columns.contains("token_issued_at")) {
            execute(connection, "ALTER TABLE users ADD COLUMN token_issued_at DATETIME NULL");
        }

        execute(connection, "CREATE UNIQUE INDEX idx_users_auth_token ON users(auth_token)");
    }

    private void ensureMemberAvatarColumn(Connection connection) throws SQLException {
        Set<String> columns = readColumns(connection, "members");
        if (columns.isEmpty()) {
            LOGGER.info("[SchemaMigration] members table not found yet, skip member bootstrap migration");
            return;
        }

        if (!columns.contains("avatar_path")) {
            execute(connection, "ALTER TABLE members ADD COLUMN avatar_path VARCHAR(255) NULL");
        }
    }

    private Set<String> readColumns(Connection connection, String tableName) throws SQLException {
        Set<String> columns = new HashSet<>();
        DatabaseMetaData metaData = connection.getMetaData();
        String catalog = connection.getCatalog();
        try (ResultSet resultSet = metaData.getColumns(catalog, null, tableName, null)) {
            while (resultSet.next()) {
                columns.add(resultSet.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
        }
        return columns;
    }

    private void execute(Connection connection, String sql) throws SQLException {
        LOGGER.info("[SchemaMigration] " + sql);
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException exception) {
            if (isIgnorableIndexExists(exception)) {
                LOGGER.info("[SchemaMigration] ignore duplicate index: " + exception.getMessage());
                return;
            }
            throw exception;
        }
    }

    private boolean isIgnorableIndexExists(SQLException exception) {
        String message = exception.getMessage();
        return message != null && message.toLowerCase(Locale.ROOT).contains("duplicate key name");
    }
}
