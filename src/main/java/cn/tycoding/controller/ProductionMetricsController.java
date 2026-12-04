package cn.tycoding.controller;

import cn.tycoding.service.ProductionMetricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/production/metrics")
public class ProductionMetricsController {

    @Autowired
    private ProductionMetricsService productionMetricsService;

    /**
     * 获取设备生产核心指标
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    @GetMapping("/device")
    public Map<String, Object> getDeviceProductionMetrics(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.getDeviceProductionMetrics(deviceId, startTime, endTime);
    }

    /**
     * 获取车间生产核心指标
     * @param workshop 车间名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    @GetMapping("/workshop")
    public Map<String, Object> getWorkshopProductionMetrics(
            @RequestParam("workshop") String workshop,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.getWorkshopProductionMetrics(workshop, startTime, endTime);
    }

    /**
     * 获取全局生产核心指标
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    @GetMapping("/global")
    public Map<String, Object> getGlobalProductionMetrics(
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.getGlobalProductionMetrics(startTime, endTime);
    }

    /**
     * 计算设备综合效率（OEE）
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 设备综合效率
     */
    @GetMapping("/oee")
    public double calculateOEE(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.calculateOEE(deviceId, startTime, endTime);
    }

    /**
     * 计算设备开机率
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 设备开机率
     */
    @GetMapping("/uptime")
    public double calculateDeviceUptimeRate(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.calculateDeviceUptimeRate(deviceId, startTime, endTime);
    }

    /**
     * 统计异常告警数量
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常告警数量
     */
    @GetMapping("/alerts")
    public int countAlerts(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.countAlerts(deviceId, startTime, endTime);
    }

    /**
     * 计算平均故障处理时长
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 平均故障处理时长（分钟）
     */
    @GetMapping("/faultHandlingTime")
    public double calculateAverageFaultHandlingTime(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.calculateAverageFaultHandlingTime(deviceId, startTime, endTime);
    }

    /**
     * 计算产品合格率
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 产品合格率
     */
    @GetMapping("/passRate")
    public double calculateProductPassRate(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return productionMetricsService.calculateProductPassRate(deviceId, startTime, endTime);
    }

    /**
     * 获取所有生产核心指标（无参数版本）
     * @return 生产核心指标
     */
    @GetMapping("/all")
    public Map<String, Object> getAllProductionMetrics() {
        return productionMetricsService.getAllProductionMetrics();
    }
}