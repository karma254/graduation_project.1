package cn.tycoding.controller.admin;

import cn.tycoding.service.DatabaseMaintenanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/system")
public class AdminSystemMaintenanceController {

    @Autowired
    private DatabaseMaintenanceService databaseMaintenanceService;

    /**
     * 备份数据库
     * @param backupPath 备份文件路径
     * @return 备份结果
     */
    @PostMapping("/backup")
    public String backupDatabase(@RequestParam String backupPath) {
        boolean result = databaseMaintenanceService.backupDatabase(backupPath);
        return result ? "备份成功" : "备份失败";
    }

    /**
     * 恢复数据库
     * @param backupFile 备份文件路径
     * @return 恢复结果
     */
    @PostMapping("/restore")
    public String restoreDatabase(@RequestParam String backupFile) {
        boolean result = databaseMaintenanceService.restoreDatabase(backupFile);
        return result ? "恢复成功" : "恢复失败";
    }

    /**
     * 清理过期数据
     * @param days 保留天数
     * @return 清理结果
     */
    @PostMapping("/clean")
    public String cleanExpiredData(@RequestParam int days) {
        boolean result = databaseMaintenanceService.cleanExpiredData(days);
        return result ? "清理成功" : "清理失败";
    }

    /**
     * 优化数据库
     * @return 优化结果
     */
    @PostMapping("/optimize")
    public String optimizeDatabase() {
        boolean result = databaseMaintenanceService.optimizeDatabase();
        return result ? "优化成功" : "优化失败";
    }
}