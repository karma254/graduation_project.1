package cn.tycoding.integration;

import cn.tycoding.entity.User;
import cn.tycoding.service.PasswordService;
import cn.tycoding.service.RegistrationService;
import cn.tycoding.service.UserService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_INTEGRATION_TESTS", matches = "true")
class RegistrationFlowIntegrationTest {
    @Test
    void applicantReviewAndSingleUseAdminInvitation() throws Exception {
        String adminUrl = required("MYSQL_TEST_ADMIN_URL");
        String dbUser = required("MYSQL_TEST_ADMIN_USERNAME");
        String dbPassword = required("MYSQL_TEST_ADMIN_PASSWORD");
        String schema = "codex_registration_it_" + UUID.randomUUID().toString().replace("-", "");
        String url = adminUrl + schema;
        try (Connection admin = DriverManager.getConnection(adminUrl, dbUser, dbPassword);
             Statement statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4");
            try {
                Flyway.configure().dataSource(url, dbUser, dbPassword).load().migrate();
                DriverManagerDataSource dataSource = new DriverManagerDataSource(url, dbUser, dbPassword);
                JdbcTemplate jdbc = new JdbcTemplate(dataSource);
                TransactionTemplate transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
                UserService users = mock(UserService.class);
                PasswordService passwords = new PasswordService();
                when(users.findByName(anyString())).thenAnswer(invocation -> {
                    String name = invocation.getArgument(0);
                    return jdbc.query("SELECT id, username, password, role, status FROM tb_user WHERE username=?",
                            (row, index) -> {
                                User user = new User();
                                user.setId(row.getLong("id"));
                                user.setUsername(row.getString("username"));
                                user.setPassword(row.getString("password"));
                                user.setRole(row.getInt("role"));
                                user.setStatus(row.getInt("status"));
                                return user;
                            }, name).stream().findFirst().orElse(null);
                });
                doAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    jdbc.update("INSERT INTO tb_user(username,password,role,status,real_name,department,phone) "
                                    + "VALUES (?,?,?,?,?,?,?)", user.getUsername(), passwords.encode(user.getPassword()),
                            user.getRole(), user.getStatus(), user.getRealName(), user.getDepartment(), user.getPhone());
                    return null;
                }).when(users).create(any(User.class));
                jdbc.update("INSERT INTO tb_user(id,username,password,role,status) VALUES (1,'admin','hash',1,1)");
                RegistrationService service = new RegistrationService(jdbc, users, passwords);

                String submitted = transaction.execute(status -> service.register(
                        "worker-new", "secret123", 3, null, "王工", "维修班", null));
                assertTrue(submitted.contains("审核"));
                assertEquals(0, jdbc.queryForObject("SELECT status FROM tb_user WHERE username='worker-new'", Integer.class));
                Long workerId = jdbc.queryForObject("SELECT id FROM tb_user WHERE username='worker-new'", Long.class);
                assertTrue(service.isPending(workerId));
                assertEquals("worker-new", service.requests().get(0).get("username"));
                long requestId = jdbc.queryForObject("SELECT id FROM registration_request WHERE user_id=?", Long.class, workerId);
                transaction.executeWithoutResult(status -> service.review(requestId, true, "身份已核实", 1));
                assertEquals(1, jdbc.queryForObject("SELECT status FROM tb_user WHERE id=?", Integer.class, workerId));
                assertFalse(service.isPending(workerId));
                assertEquals("APPROVED", jdbc.queryForObject("SELECT state FROM registration_request WHERE id=?", String.class, requestId));
                assertThrows(IllegalArgumentException.class,
                        () -> transaction.executeWithoutResult(status -> service.review(requestId, true, null, 1)));

                transaction.execute(status -> service.register("operator-new", "secret123", 4, null, null, null, null));
                Long operatorId = jdbc.queryForObject("SELECT id FROM tb_user WHERE username='operator-new'", Long.class);
                long operatorRequest = jdbc.queryForObject("SELECT id FROM registration_request WHERE user_id=?", Long.class, operatorId);
                transaction.executeWithoutResult(status -> service.review(operatorRequest, false, "身份信息不完整", 1));
                assertTrue(service.isUnapproved(operatorId));
                assertEquals("身份信息不完整", service.rejectionReason(operatorId));
                assertThrows(IllegalArgumentException.class, () -> transaction.execute(status -> service.register(
                        "operator-new", "wrong-pass", 3, null, "李工", null, null)));
                transaction.execute(status -> service.register("operator-new", "secret123", 3, null, "李工", null, null));
                assertTrue(service.isPending(operatorId));
                assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM registration_request WHERE user_id=?", Integer.class, operatorId));

                Map<String, Object> invitation = transaction.execute(status -> service.createInvitation(1));
                String code = (String) invitation.get("code");
                assertNotNull(code);
                assertEquals(1, service.invitations().size());
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM admin_invitation WHERE code_hash=?", Integer.class, code));
                transaction.execute(status -> service.register("admin-new", "secret123", 1, code, null, null, null));
                assertEquals(1, jdbc.queryForObject("SELECT status FROM tb_user WHERE username='admin-new'", Integer.class));
                assertEquals(1, jdbc.queryForObject("SELECT role FROM tb_user WHERE username='admin-new'", Integer.class));
                assertThrows(IllegalArgumentException.class, () -> transaction.execute(
                        status -> service.register("admin-second", "secret123", 1, code, null, null, null)));
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tb_user WHERE username='admin-second'", Integer.class));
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
}
