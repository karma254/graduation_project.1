package cn.tycoding.service;

import java.util.Map;

public interface SystemMaintenanceService {

    Map<String, Object> backupDatabase(String backupPath);

    Map<String, Object> restoreDatabase(String backupPath);

    Map<String, Object> cleanupExpiredData(Integer retentionDays);

    Map<String, Object> optimizeDatabaseTables(String tableName);

    Map<String, Object> getSystemInfo();

    Map<String, Object> getDatabaseStatistics();

    Map<String, Object> restartSystemService();

    Map<String, Object> cleanupTempFiles();

    Map<String, Object> resetAlertData(Integer maxRecords);
}
