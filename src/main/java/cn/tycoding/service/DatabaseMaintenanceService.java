package cn.tycoding.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Service
public class DatabaseMaintenanceService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${spring.datasource.druid.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.druid.username}")
    private String databaseUser;

    @Value("${spring.datasource.druid.password}")
    private String databasePassword;

    /**
     * 备份数据库
     * @param backupPath 备份文件路径
     * @return 备份是否成功
     */
    public boolean backupDatabase(String backupPath) {
        try {
            // 获取当前时间作为备份文件名的一部分
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            Path directory = new File(backupPath).toPath();
            Files.createDirectories(directory);
            Path backupFile = directory.resolve("backup_" + timestamp + ".sql");
            URI database = URI.create(jdbcUrl.substring("jdbc:".length()));
            ProcessBuilder builder = command("mysqldump", database);
            builder.redirectOutput(backupFile.toFile());
            return run(builder);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 恢复数据库
     * @param backupFile 备份文件路径
     * @return 恢复是否成功
     */
    public boolean restoreDatabase(String backupFile) {
        try {
            Path source = new File(backupFile).toPath();
            if (!Files.isRegularFile(source)) {
                return false;
            }
            ProcessBuilder builder = command("mysql", URI.create(jdbcUrl.substring("jdbc:".length())));
            builder.redirectInput(source.toFile());
            return run(builder);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private ProcessBuilder command(String executable, URI database) {
        String name = database.getPath().replaceFirst("^/", "");
        if (name.isEmpty() || database.getHost() == null) {
            throw new IllegalArgumentException("数据库连接地址缺少主机或库名");
        }
        ProcessBuilder builder = new ProcessBuilder(executable,
                "--host=" + database.getHost(),
                "--port=" + (database.getPort() < 0 ? 3306 : database.getPort()),
                "--user=" + databaseUser,
                "--default-character-set=utf8mb4", name);
        builder.environment().put("MYSQL_PWD", databasePassword);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        return builder;
    }

    private boolean run(ProcessBuilder builder) throws IOException, InterruptedException {
        Process process = builder.start();
        if (!process.waitFor(2, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            return false;
        }
        return process.exitValue() == 0;
    }

    /**
     * 清理过期数据
     * @param days 保留天数
     * @return 清理是否成功
     */
    public boolean cleanExpiredData(int days) {
        try {
            // 清理过期的设备数据
            String deviceDataSql = "DELETE FROM device_data WHERE collect_time < DATE_SUB(NOW(), INTERVAL ? DAY)";
            jdbcTemplate.update(deviceDataSql, days);

            // 清理过期的异常记录
            String anomalyRecordSql = "DELETE FROM anomaly_record WHERE anomaly_time < DATE_SUB(NOW(), INTERVAL ? DAY)";
            jdbcTemplate.update(anomalyRecordSql, days);

            // 清理过期的告警记录
            String alertSql = "DELETE FROM alert WHERE alert_time < DATE_SUB(NOW(), INTERVAL ? DAY)";
            jdbcTemplate.update(alertSql, days);

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 优化数据库表
     * @return 优化是否成功
     */
    public boolean optimizeDatabase() {
        try {
            // 优化所有表
            String sql = "OPTIMIZE TABLE device, device_data, anomaly_record, alert, user";
            jdbcTemplate.execute(sql);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
