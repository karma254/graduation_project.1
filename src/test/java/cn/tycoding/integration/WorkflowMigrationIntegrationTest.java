package cn.tycoding.integration;

import cn.tycoding.controller.AlertController;
import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.mapper.MaintenanceExecutionMapper;
import cn.tycoding.mapper.TaskMapper;
import cn.tycoding.entity.TaskProcessStage;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import javax.sql.DataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Runs only against an explicitly configured disposable MySQL server. */
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_INTEGRATION_TESTS", matches = "true")
class WorkflowMigrationIntegrationTest {

    @Test
    void freshMigrationsAndPagedListPreserveOwnership() throws Exception {
        String adminUrl = required("MYSQL_TEST_ADMIN_URL");
        String username = required("MYSQL_TEST_ADMIN_USERNAME");
        String password = required("MYSQL_TEST_ADMIN_PASSWORD");
        String schema = "codex_workflow_it_" + UUID.randomUUID().toString().replace("-", "");
        String url = adminUrl + schema;

        try (Connection admin = DriverManager.getConnection(adminUrl, username, password);
             Statement statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4");
            try {
                Flyway.configure().dataSource(url, username, password).load().migrate();
                try (Connection database = DriverManager.getConnection(url, username, password);
                     Statement sql = database.createStatement()) {
                    assertEquals(6, scalar(sql,
                            "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1"));
                    assertEquals(1, scalar(sql, "SELECT COUNT(*) FROM hardware_acquisition_config WHERE id=1 AND enabled=0 AND temperature_limit=30"));
                    assertEquals(0, scalar(sql, "SELECT COUNT(*) FROM hardware_temperature_episode"));
                    assertEquals(1, scalar(sql, "SELECT COUNT(*) FROM information_schema.STATISTICS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_user' "
                            + "AND INDEX_NAME = 'ux_tb_user_username'"));
                    assertEquals(1, scalar(sql, "SELECT COUNT(*) FROM information_schema.TABLES "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'registration_request'"));
                    assertEquals(1, scalar(sql, "SELECT COUNT(*) FROM information_schema.TABLES "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'admin_invitation'"));
                    sql.execute("INSERT INTO tb_user(id, username, real_name, role, status) VALUES "
                            + "(9, 'worker-a', 'Worker A', 3, 1), (10, 'worker-b', 'Worker B', 3, 1)");
                    sql.execute("INSERT INTO device(id, device_code, device_name) VALUES "
                            + "(10, 'D1001', 'Press A'), (11, 'D2001', 'Press B')");
                    sql.execute("INSERT INTO task(id, task_name, task_type, status, user_id, device_id) VALUES "
                            + "(101, 'Repair A', '1', 1, 9, 10), (102, 'Repair B', '1', 1, 10, 11), "
                            + "(103, 'Historical repair', '1', 2, 9, 10)");
                    sql.execute("INSERT INTO maintenance_execution(id, task_id, device_id, user_id, status, create_time) "
                            + "VALUES (201, 101, 10, 9, 1, NOW()), (202, 102, 11, 10, 2, NOW())");
                }

                DataSource dataSource = new UnpooledDataSource("com.mysql.cj.jdbc.Driver",
                        url, username, password);
                Configuration configuration = new Configuration(
                        new Environment("integration", new JdbcTransactionFactory(), dataSource));
                configuration.setMapUnderscoreToCamelCase(true);
                try (InputStream xml = getClass().getClassLoader()
                        .getResourceAsStream("mapper/MaintenanceExecutionMapper.xml")) {
                    if (xml == null) throw new IllegalStateException("MaintenanceExecutionMapper.xml is missing");
                    new XMLMapperBuilder(xml, configuration, "mapper/MaintenanceExecutionMapper.xml",
                            configuration.getSqlFragments()).parse();
                }
                try (InputStream xml = getClass().getClassLoader().getResourceAsStream("mapper/TaskMapper.xml")) {
                    if (xml == null) throw new IllegalStateException("TaskMapper.xml is missing");
                    new XMLMapperBuilder(xml, configuration, "mapper/TaskMapper.xml",
                            configuration.getSqlFragments()).parse();
                }
                try (InputStream xml = getClass().getClassLoader().getResourceAsStream("mapper/AlarmMapper.xml")) {
                    if (xml == null) throw new IllegalStateException("AlarmMapper.xml is missing");
                    new XMLMapperBuilder(xml, configuration, "mapper/AlarmMapper.xml",
                            configuration.getSqlFragments()).parse();
                }
                SqlSessionFactory factory = new SqlSessionFactoryBuilder().build(configuration);
                try (SqlSession session = factory.openSession()) {
                    MaintenanceExecutionMapper mapper = session.getMapper(MaintenanceExecutionMapper.class);
                    assertEquals(2, mapper.countListRows(null, null, null));
                    assertEquals(1, mapper.countListRows(null, null, 9L));
                    assertEquals(1, mapper.countListRows(null, "D1001", null));
                    assertEquals(0, mapper.countListRows(null, "d1001", null));
                    assertEquals(1, mapper.countListRows(2, null, null));
                    assertEquals(0, mapper.countListRows(2, null, 9L));
                    List<Map<String, Object>> page = mapper.selectListRows(null, null, 9L, 0L, 10);
                    assertEquals(1, page.size());
                    assertEquals("Repair A", page.get(0).get("taskName"));
                    assertEquals("D1001", page.get(0).get("deviceCode"));
                    assertEquals("Worker A", page.get(0).get("executor"));
                    assertTrue(mapper.selectListRows(null, null, 9L, 1L, 10).isEmpty());
                    TaskMapper tasks = session.getMapper(TaskMapper.class);
                    assertEquals(TaskProcessStage.IN_PROGRESS, tasks.selectById(101L).getProcessStage());
                    assertEquals(TaskProcessStage.PENDING_REVIEW, tasks.selectById(102L).getProcessStage());
                    assertEquals(TaskProcessStage.HISTORICAL_COMPLETED, tasks.selectById(103L).getProcessStage());
                    assertEquals(2, tasks.selectByUserId(9L).size());
                    assertEquals(2, tasks.selectByDeviceId(10L).size());
                    assertEquals(3, tasks.selectAll().size());
                    assertEquals(2, tasks.selectByStatus(1).size());
                    assertTrue(tasks.selectByAlarmId(999L).isEmpty());

                    assertEquals(1, mapper.submitIfEditable(201L, "复测正常", "提交复核"));
                    assertEquals(TaskProcessStage.PENDING_REVIEW, tasks.selectById(101L).getProcessStage());
                    assertEquals(1, mapper.reviewIfPending(201L, 10L, 5, 0, "补充试运行记录"));
                    assertEquals(TaskProcessStage.REWORK, tasks.selectById(101L).getProcessStage());
                    assertEquals(1, mapper.submitIfEditable(201L, "试运行通过", "再次提交"));
                    assertEquals(1, mapper.reviewIfPending(201L, 10L, 4, 1, "复核通过"));
                    assertEquals(1, tasks.updateStatus(101L, 2));
                    assertEquals(TaskProcessStage.COMPLETED, tasks.selectById(101L).getProcessStage());
                    assertEquals(201L, tasks.selectById(101L).getExecutionId());
                    assertAlertCenterQueries(session);
                    session.commit();
                }
                assertConcurrentClose(factory);
            } finally {
                statement.execute("DROP DATABASE `" + schema + "`");
            }
        }
    }

    private void assertAlertCenterQueries(SqlSession session) throws Exception {
        try (Statement sql = session.getConnection().createStatement()) {
            sql.execute("INSERT INTO anomaly_record(id, anomaly_type, description) VALUES "
                    + "(100, 'image_high_temperature', '温度超限')");
            sql.execute("INSERT INTO alarm(id, device_id, anomaly_record_id, alarm_level, alarm_time, alarm_status) VALUES "
                    + "(1, NULL, NULL, NULL, NULL, NULL),"
                    + "(2, 10, 100, '严重', '2026-11-26 10:00:00', '处理中'),"
                    + "(3, 10, NULL, '中度', '2026-11-27 10:00:00', '已处理'),"
                    + "(4, 999, 999, '轻微', '2026-11-27 10:00:00', '已归档')");
        }

        AlarmMapper mapper = session.getMapper(AlarmMapper.class);
        AlertController alerts = new AlertController(null, mapper, null);
        List<Map<String, Object>> visible = alerts.getAllAlerts(1);
        assertEquals(3, visible.size());
        assertEquals(4L, visible.get(0).get("id"));
        assertEquals(2L, visible.get(1).get("id"));
        assertEquals(1L, visible.get(2).get("id"));
        assertEquals("Unknown Device", visible.get(0).get("deviceName"));
        assertEquals("Anomaly Alert", visible.get(0).get("alertType"));
        assertEquals("D1001", visible.get(1).get("deviceCode"));
        assertEquals("high temperature", visible.get(1).get("alertType"));
        assertEquals("温度超限", visible.get(1).get("alertContent"));
        assertEquals(1, alerts.getAlertsByStatus(1).size());
        assertEquals(3, alerts.getAlertById(2L).get("alertLevel"));

        Map<String, Object> stats = mapper.selectAlertStats(Timestamp.valueOf("2026-11-27 00:00:00"),
                Timestamp.valueOf("2026-11-28 00:00:00"));
        assertEquals(Map.of("total", 4L, "unhandled", 1L, "processing", 1L, "handled", 2L, "today", 2L), stats);
    }

    private void assertConcurrentClose(SqlSessionFactory factory) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch connected = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Timestamp firstTime = Timestamp.valueOf("2026-11-27 11:00:00");
        Timestamp secondTime = Timestamp.valueOf("2026-11-27 11:00:01");
        try {
            Future<Integer> first = executor.submit(() -> closeConcurrently(factory, connected, start, "leader", firstTime));
            Future<Integer> second = executor.submit(() -> closeConcurrently(factory, connected, start, "admin", secondTime));
            assertTrue(connected.await(10, TimeUnit.SECONDS));
            start.countDown();
            int leaderRows = first.get(10, TimeUnit.SECONDS);
            int adminRows = second.get(10, TimeUnit.SECONDS);
            assertEquals(1, leaderRows + adminRows);
            String winner = leaderRows == 1 ? "leader" : "admin";
            try (SqlSession session = factory.openSession()) {
                Map<String, Object> alarm = new AlertController(null, session.getMapper(AlarmMapper.class), null)
                        .getAlertById(2L);
                assertEquals(2, alarm.get("status"));
                assertEquals(winner, alarm.get("handler"));
                assertEquals(winner + "已复核", alarm.get("handleRemark"));
                assertEquals(leaderRows == 1 ? firstTime.getTime() : secondTime.getTime(),
                        ((java.util.Date) alarm.get("handleTime")).getTime());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private int closeConcurrently(SqlSessionFactory factory, CountDownLatch connected, CountDownLatch start,
                                  String handler, Timestamp time) throws Exception {
        try (SqlSession session = factory.openSession(true)) {
            assertTrue(session.getConnection().isValid(5));
            connected.countDown();
            assertTrue(start.await(10, TimeUnit.SECONDS));
            return session.getMapper(AlarmMapper.class).updateHandler(2L, handler, time, handler + "已复核", "已处理");
        }
    }

    @Test
    void duplicateLegacyExecutionsStopUpgradeWithoutDeletingRows() throws Exception {
        String adminUrl = required("MYSQL_TEST_ADMIN_URL");
        String username = required("MYSQL_TEST_ADMIN_USERNAME");
        String password = required("MYSQL_TEST_ADMIN_PASSWORD");
        String schema = "codex_workflow_it_" + UUID.randomUUID().toString().replace("-", "");
        String url = adminUrl + schema;

        try (Connection admin = DriverManager.getConnection(adminUrl, username, password);
             Statement statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4");
            try {
                try (Connection database = DriverManager.getConnection(url, username, password);
                     Statement sql = database.createStatement()) {
                    sql.execute("CREATE TABLE tb_user(id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(100))");
                    sql.execute("CREATE TABLE device(id BIGINT AUTO_INCREMENT PRIMARY KEY)");
                    sql.execute("CREATE TABLE task(id BIGINT AUTO_INCREMENT PRIMARY KEY)");
                    sql.execute("CREATE TABLE maintenance_execution(id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                            + "task_id BIGINT, status INT)");
                    sql.execute("INSERT INTO maintenance_execution(task_id, status) VALUES (7, 1), (7, 2)");
                }

                Flyway flyway = Flyway.configure().dataSource(url, username, password)
                        .baselineOnMigrate(true).baselineVersion("1").load();
                assertThrows(FlywayException.class, flyway::migrate);
                try (Connection database = DriverManager.getConnection(url, username, password);
                     Statement sql = database.createStatement()) {
                    assertEquals(2, scalar(sql, "SELECT COUNT(*) FROM maintenance_execution WHERE task_id = 7"));
                    assertEquals(0, scalar(sql, "SELECT COUNT(*) FROM information_schema.STATISTICS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'maintenance_execution' "
                            + "AND INDEX_NAME = 'ux_maintenance_execution_task'"));
                }
            } finally {
                statement.execute("DROP DATABASE `" + schema + "`");
            }
        }
    }

    private String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) throw new IllegalStateException(name + " must be set");
        return value;
    }

    private int scalar(Statement statement, String sql) throws Exception {
        try (ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getInt(1);
        }
    }
}
