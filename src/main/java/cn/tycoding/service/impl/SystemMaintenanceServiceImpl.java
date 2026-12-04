package cn.tycoding.service.impl;

import cn.tycoding.service.SystemMaintenanceService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class SystemMaintenanceServiceImpl implements SystemMaintenanceService {

    private final JdbcTemplate jdbcTemplate;

    public SystemMaintenanceServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Map<String, Object> backupDatabase(String backupPath) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Database backup placeholder");
        result.put("backupPath", backupPath);
        result.put("backupTime", new java.util.Date());
        return result;
    }

    @Override
    public Map<String, Object> restoreDatabase(String backupPath) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Database restore placeholder");
        result.put("backupPath", backupPath);
        result.put("restoreTime", new java.util.Date());
        return result;
    }

    @Override
    public Map<String, Object> cleanupExpiredData(Integer retentionDays) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Expired data cleanup placeholder");
        result.put("retentionDays", retentionDays);
        result.put("cleanupTime", new java.util.Date());
        return result;
    }

    @Override
    public Map<String, Object> optimizeDatabaseTables(String tableName) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Database optimize placeholder");
        result.put("tableName", tableName != null ? tableName : "all");
        result.put("optimizeTime", new java.util.Date());
        return result;
    }

    @Override
    public Map<String, Object> getSystemInfo() {
        Map<String, Object> result = new HashMap<>();
        result.put("systemName", "Industrial Intelligence Platform");
        result.put("version", "1.0.0");
        result.put("javaVersion", System.getProperty("java.version"));
        result.put("osName", System.getProperty("os.name"));
        result.put("osVersion", System.getProperty("os.version"));
        result.put("totalMemory", Runtime.getRuntime().totalMemory());
        result.put("freeMemory", Runtime.getRuntime().freeMemory());
        result.put("maxMemory", Runtime.getRuntime().maxMemory());
        return result;
    }

    @Override
    public Map<String, Object> getDatabaseStatistics() {
        Map<String, Object> result = new HashMap<>();
        result.put("diagnosisReport", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM diagnosis_report", Integer.class));
        result.put("alarm", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM alarm", Integer.class));
        result.put("alert", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM alert", Integer.class));
        result.put("anomalyRecord", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM anomaly_record", Integer.class));
        result.put("deviceData", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM device_data", Integer.class));
        return result;
    }

    @Override
    public Map<String, Object> restartSystemService() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Restart placeholder");
        return result;
    }

    @Override
    public Map<String, Object> cleanupTempFiles() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Temp cleanup placeholder");
        result.put("cleanupTime", new java.util.Date());
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> resetAlertData(Integer maxRecords) {
        int safeMax = maxRecords == null ? 10 : Math.max(maxRecords, 0);
        Map<String, Object> before = queryAlertDataCounts();

        if (safeMax == 0) {
            deleteInBatches("DELETE FROM diagnosis_report ORDER BY id LIMIT 2000");
            deleteInBatches("DELETE FROM alert ORDER BY id LIMIT 2000");
            deleteInBatches("DELETE FROM alarm ORDER BY id LIMIT 2000");
            deleteInBatches("DELETE FROM anomaly_record ORDER BY id LIMIT 2000");
        } else {
            Long alertCutoffId = findNthNewestId("alert", safeMax);
            if (alertCutoffId != null) {
                jdbcTemplate.update("DELETE FROM alert WHERE id <= ? "
                                + "AND (status = 2 OR EXISTS (SELECT 1 FROM alarm a "
                                + "WHERE a.anomaly_record_id = alert.anomaly_id "
                                + "AND a.alarm_status IN ('已处理', '已归档'))) "
                                + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h "
                                + "WHERE h.anomaly_id = alert.anomaly_id)",
                        alertCutoffId);
            }

            Long alarmCutoffId = findNthNewestId("alarm", safeMax);
            if (alarmCutoffId != null) {
                jdbcTemplate.update("DELETE FROM diagnosis_report WHERE alarm_id IN ("
                                + "SELECT id FROM alarm WHERE id <= ? "
                                + "AND alarm_status IN ('已处理', '已归档') "
                                + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                                + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h "
                                + "WHERE h.alarm_id = alarm.id))",
                        alarmCutoffId);
                jdbcTemplate.update("DELETE FROM alarm WHERE id <= ? "
                                + "AND alarm_status IN ('已处理', '已归档') "
                                + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                                + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h "
                                + "WHERE h.alarm_id = alarm.id)",
                        alarmCutoffId);
            }

            Long anomalyCutoffId = findNthNewestId("anomaly_record", safeMax);
            if (anomalyCutoffId != null) {
                jdbcTemplate.update(
                        "DELETE FROM anomaly_record WHERE id <= ? " +
                                "AND id NOT IN (SELECT anomaly_record_id FROM diagnosis_report WHERE anomaly_record_id IS NOT NULL) " +
                                "AND id NOT IN (SELECT anomaly_record_id FROM alarm WHERE anomaly_record_id IS NOT NULL) " +
                                "AND id NOT IN (SELECT anomaly_id FROM alert WHERE anomaly_id IS NOT NULL)",
                        anomalyCutoffId
                );
            }
        }

        Map<String, Object> after = queryAlertDataCounts();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", safeMax == 0 ? "Alert data cleared" : "Alert data trimmed");
        result.put("maxRecords", safeMax);
        result.put("before", before);
        result.put("after", after);
        result.put("cleanupTime", new java.util.Date());
        return result;
    }

    private Map<String, Object> queryAlertDataCounts() {
        Map<String, Object> result = new HashMap<>();
        result.put("diagnosisReport", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM diagnosis_report", Integer.class));
        result.put("alarm", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM alarm", Integer.class));
        result.put("alert", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM alert", Integer.class));
        result.put("anomalyRecord", jdbcTemplate.queryForObject("SELECT COUNT(1) FROM anomaly_record", Integer.class));
        return result;
    }

    private void deleteInBatches(String sql) {
        while (true) {
            int deleted = jdbcTemplate.update(sql);
            if (deleted <= 0) {
                return;
            }
        }
    }

    private Long findNthNewestId(String tableName, int keepRows) {
        java.util.List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM " + tableName + " ORDER BY id DESC LIMIT ?, 1",
                Long.class,
                keepRows
        );
        return ids.isEmpty() ? null : ids.get(0);
    }
}
