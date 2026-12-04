package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Upgrade older installations without rewriting or deleting historical rows. */
public class V2__workflow_upgrade extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        requireTable(connection, "tb_user");
        requireTable(connection, "device");
        requireTable(connection, "task");
        requireTable(connection, "maintenance_execution");

        addColumn(connection, "tb_user", "role", "INT DEFAULT 4");
        addColumn(connection, "tb_user", "real_name", "VARCHAR(100)");
        addColumn(connection, "tb_user", "department", "VARCHAR(100)");
        addColumn(connection, "tb_user", "phone", "VARCHAR(30)");
        addColumn(connection, "tb_user", "status", "INT DEFAULT 1");
        addColumn(connection, "tb_user", "create_time", "DATETIME DEFAULT CURRENT_TIMESTAMP");
        addColumn(connection, "tb_user", "update_time", "DATETIME DEFAULT CURRENT_TIMESTAMP");

        addColumn(connection, "task", "alarm_id", "BIGINT NULL");
        addIndex(connection, "task", "idx_task_alarm_id",
                "CREATE INDEX idx_task_alarm_id ON task(alarm_id)");

        addColumn(connection, "maintenance_execution", "task_id", "BIGINT NULL");
        addColumn(connection, "maintenance_execution", "reviewer_id", "BIGINT NULL");
        addColumn(connection, "maintenance_execution", "review_result", "INT NULL");
        addColumn(connection, "maintenance_execution", "review_remark", "TEXT NULL");
        addColumn(connection, "maintenance_execution", "review_time", "DATETIME NULL");

        execute(connection, "CREATE TABLE IF NOT EXISTS workflow_event ("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                + "alarm_id BIGINT NULL, task_id BIGINT NULL, execution_id BIGINT NULL, "
                + "action VARCHAR(50) NOT NULL, actor_id BIGINT NULL, "
                + "old_status VARCHAR(100) NULL, new_status VARCHAR(100) NULL, "
                + "remark TEXT NULL, occurred_at DATETIME(3) NOT NULL, "
                + "INDEX idx_workflow_task(task_id, occurred_at), "
                + "INDEX idx_workflow_alarm(alarm_id, occurred_at), "
                + "INDEX idx_workflow_execution(execution_id, occurred_at)) "
                + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(connection, "CREATE TABLE IF NOT EXISTS maintenance_execution_review ("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY, execution_id BIGINT NOT NULL, "
                + "task_id BIGINT NULL, reviewer_id BIGINT NOT NULL, approved TINYINT(1) NOT NULL, "
                + "old_status INT NOT NULL, new_status INT NOT NULL, "
                + "remark TEXT NULL, reviewed_at DATETIME(3) NOT NULL, "
                + "INDEX idx_review_execution(execution_id, reviewed_at), "
                + "INDEX idx_review_task(task_id, reviewed_at)) "
                + "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        if (!hasIndex(connection, "maintenance_execution", "ux_maintenance_execution_task")) {
            int duplicateTasks = count(connection,
                    "SELECT COUNT(*) FROM (SELECT task_id FROM maintenance_execution "
                            + "WHERE task_id IS NOT NULL GROUP BY task_id HAVING COUNT(*) > 1) duplicates");
            if (duplicateTasks > 0) {
                throw new SQLException("Found " + duplicateTasks + " tasks with multiple maintenance executions. "
                        + "Review db/audit_workflow_data.sql and resolve duplicates before migrating; no rows were removed.");
            }
            execute(connection, "CREATE UNIQUE INDEX ux_maintenance_execution_task "
                    + "ON maintenance_execution(task_id)");
        }
    }

    private void requireTable(Connection connection, String table) throws SQLException {
        if (!tableExists(connection, table)) {
            throw new SQLException("Required table " + table + " is missing. "
                    + "Baseline only an initialized project database.");
        }
    }

    private void addColumn(Connection connection, String table, String column, String definition)
            throws SQLException {
        if (!exists(connection, "information_schema.COLUMNS", "COLUMN_NAME", table, column)) {
            execute(connection, "ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void addIndex(Connection connection, String table, String index, String sql)
            throws SQLException {
        if (!hasIndex(connection, table, index)) {
            execute(connection, sql);
        }
    }

    private boolean hasIndex(Connection connection, String table, String index) throws SQLException {
        return exists(connection, "information_schema.STATISTICS", "INDEX_NAME", table, index);
    }

    private boolean tableExists(Connection connection, String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.TABLES"
                + " WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
        return count(connection, sql, table) > 0;
    }

    private boolean exists(Connection connection, String catalog, String nameColumn,
                           String table, String name) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + catalog
                + " WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND " + nameColumn + " = ?";
        return count(connection, sql, table, name) > 0;
    }

    private int count(Connection connection, String sql, String... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setString(i + 1, parameters[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
