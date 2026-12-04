package cn.tycoding.controller;

import cn.tycoding.service.SystemMaintenanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/system/maintenance")
public class SystemMaintenanceController {

    @Autowired
    private SystemMaintenanceService systemMaintenanceService;

    /**
     * 备份数据库
     * @param backupPath 备份路径
     * @return 备份结果
     */
    @PostMapping("/backup")
    public Map<String, Object> backupDatabase(@RequestParam(value = "backupPath", required = false) String backupPath) {
        if (backupPath == null || backupPath.isEmpty()) {
            backupPath = System.getProperty("user.dir") + "/backups";
        }
        return systemMaintenanceService.backupDatabase(backupPath);
    }

    /**
     * 恢复数据库
     * @param backupPath 备份路径
     * @return 恢复结果
     */
    @PostMapping("/restore")
    public Map<String, Object> restoreDatabase(@RequestParam("backupPath") String backupPath) {
        return systemMaintenanceService.restoreDatabase(backupPath);
    }

    /**
     * 清理过期数据
     * @param retentionDays 保留天数（默认为90天）
     * @return 清理结果
     */
    @PostMapping("/cleanup/expired")
    public Map<String, Object> cleanupExpiredData(@RequestParam(value = "retentionDays", defaultValue = "90") Integer retentionDays) {
        return systemMaintenanceService.cleanupExpiredData(retentionDays);
    }

    /**
     * 优化数据库表
     * @param tableName 表名（可为空，优化所有表）
     * @return 优化结果
     */
    @PostMapping("/optimize/tables")
    public Map<String, Object> optimizeDatabaseTables(@RequestParam(value = "tableName", required = false) String tableName) {
        return systemMaintenanceService.optimizeDatabaseTables(tableName);
    }

    /**
     * 获取系统信息
     * @return 系统信息
     */
    @GetMapping("/info")
    public Map<String, Object> getSystemInfo() {
        return systemMaintenanceService.getSystemInfo();
    }

    /**
     * 获取数据库统计信息
     * @return 数据库统计信息
     */
    @GetMapping("/database/statistics")
    public Map<String, Object> getDatabaseStatistics() {
        return systemMaintenanceService.getDatabaseStatistics();
    }

    /**
     * 重启系统服务
     * @return 重启结果
     */
    @PostMapping("/restart")
    public Map<String, Object> restartSystemService() {
        return systemMaintenanceService.restartSystemService();
    }

    /**
     * 清理临时文件
     * @return 清理结果
     */
    @PostMapping("/cleanup/temp")
    public Map<String, Object> cleanupTempFiles() {
        return systemMaintenanceService.cleanupTempFiles();
    }

    @PostMapping("/alerts/reset")
    public Map<String, Object> resetAlertData(@RequestParam(value = "maxRecords", defaultValue = "10") Integer maxRecords) {
        return systemMaintenanceService.resetAlertData(maxRecords);
    }
}
