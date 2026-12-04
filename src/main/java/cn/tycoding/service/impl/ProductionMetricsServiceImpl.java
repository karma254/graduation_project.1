package cn.tycoding.service.impl;

import cn.tycoding.mapper.AlertMapper;
import cn.tycoding.mapper.DeviceMapper;
import cn.tycoding.service.DashboardService;
import cn.tycoding.service.ProductionMetricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.util.HashMap;
import java.util.Map;

@Service
public class ProductionMetricsServiceImpl implements ProductionMetricsService {

    @Autowired
    private AlertMapper alertMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private DashboardService dashboardService;

    @Override
    public double calculateOEE(Long deviceId, String startTime, String endTime) {
        // 模拟计算OEE
        // 实际项目中，需要根据设备的运行时间、性能效率和质量合格率来计算
        return 85.5; // 示例值
    }

    @Override
    public double calculateDeviceUptimeRate(Long deviceId, String startTime, String endTime) {
        // 模拟计算设备开机率
        // 实际项目中，需要根据设备的开机时间和总时间来计算
        return 92.3; // 示例值
    }

    @Override
    public int countAlerts(Long deviceId, String startTime, String endTime) {
        return (int) alertMapper.countByStatus(0);
    }

    @Override
    public double calculateAverageFaultHandlingTime(Long deviceId, String startTime, String endTime) {
        // 模拟计算平均故障处理时长
        // 实际项目中，需要根据故障处理记录来计算
        return 35.5; // 示例值（分钟）
    }

    @Override
    public double calculateProductPassRate(Long deviceId, String startTime, String endTime) {
        // 模拟计算产品合格率
        // 实际项目中，需要根据产品质量检测记录来计算
        return 98.7; // 示例值
    }

    @Override
    public Map<String, Object> getDeviceProductionMetrics(Long deviceId, String startTime, String endTime) {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("oee", calculateOEE(deviceId, startTime, endTime));
        metrics.put("uptimeRate", calculateDeviceUptimeRate(deviceId, startTime, endTime));
        metrics.put("alertCount", countAlerts(deviceId, startTime, endTime));
        metrics.put("averageFaultHandlingTime", calculateAverageFaultHandlingTime(deviceId, startTime, endTime));
        metrics.put("productPassRate", calculateProductPassRate(deviceId, startTime, endTime));
        metrics.put("deviceId", deviceId);
        metrics.put("startTime", startTime);
        metrics.put("endTime", endTime);
        return metrics;
    }

    @Override
    public Map<String, Object> getWorkshopProductionMetrics(String workshop, String startTime, String endTime) {
        Map<String, Object> metrics = new HashMap<>();
        // 模拟计算车间生产指标
        metrics.put("oee", 88.2); // 示例值
        metrics.put("uptimeRate", 94.5); // 示例值
        metrics.put("alertCount", 15); // 示例值
        metrics.put("averageFaultHandlingTime", 30.2); // 示例值（分钟）
        metrics.put("productPassRate", 97.8); // 示例值
        metrics.put("workshop", workshop);
        metrics.put("startTime", startTime);
        metrics.put("endTime", endTime);
        return metrics;
    }

    @Override
    public Map<String, Object> getGlobalProductionMetrics(String startTime, String endTime) {
        Map<String, Object> metrics = new HashMap<>();
        // 模拟计算全局生产指标
        metrics.put("oee", 86.7); // 示例值
        metrics.put("uptimeRate", 93.1); // 示例值
        metrics.put("alertCount", 45); // 示例值
        metrics.put("averageFaultHandlingTime", 32.8); // 示例值（分钟）
        metrics.put("productPassRate", 98.2); // 示例值
        metrics.put("startTime", startTime);
        metrics.put("endTime", endTime);
        return metrics;
    }

    @Override
    public Map<String, Object> getAllProductionMetrics() {
        Map<String, Object> overview = dashboardService.getOverview();
        Map<String, Object> summary = safeMap(overview.get("summary"));
        Map<String, Object> system = safeMap(overview.get("system"));
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("deviceCount", summary.getOrDefault("totalDevices", 0));
        metrics.put("normalCount", summary.getOrDefault("onlineDevices", 0));
        metrics.put("abnormalCount", summary.getOrDefault("faultDevices", 0));
        metrics.put("alertCount", summary.getOrDefault("unhandledAlerts", 0));
        metrics.put("oee", summary.getOrDefault("oee", 0D));
        metrics.put("uptimeRate", summary.getOrDefault("uptimeRate", 0D));
        metrics.put("passRate", summary.getOrDefault("passRate", 0D));
        metrics.put("avgFaultHandlingTime", summary.getOrDefault("avgFaultHandlingTime", 0D));
        metrics.put("system", system.isEmpty() ? readSystemMetrics() : system);
        return metrics;
    }

    private Map<String, Object> safeMap(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new HashMap<>();
    }

    private Map<String, Object> readSystemMetrics() {
        Map<String, Object> system = new HashMap<>();
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();

        system.put("status", "RUNNING");
        system.put("availableProcessors", osBean.getAvailableProcessors());
        system.put("systemLoadAverage", round(osBean.getSystemLoadAverage(), 2));
        system.put("memoryUsedMb", usedMemory / 1024 / 1024);
        system.put("memoryMaxMb", maxMemory / 1024 / 1024);
        system.put("memoryUsage", maxMemory <= 0 ? 0D : round(usedMemory * 100D / maxMemory, 1));
        return system;
    }

    private double round(double value, int scale) {
        double base = Math.pow(10, scale);
        return Math.round(value * base) / base;
    }
}
