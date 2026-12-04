package cn.tycoding.service;

import java.util.Map;

public interface ProductionMetricsService {
    /**
     * 计算设备综合效率（OEE）
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 设备综合效率
     */
    double calculateOEE(Long deviceId, String startTime, String endTime);

    /**
     * 计算设备开机率
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 设备开机率
     */
    double calculateDeviceUptimeRate(Long deviceId, String startTime, String endTime);

    /**
     * 统计异常告警数量
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常告警数量
     */
    int countAlerts(Long deviceId, String startTime, String endTime);

    /**
     * 计算平均故障处理时长
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 平均故障处理时长（分钟）
     */
    double calculateAverageFaultHandlingTime(Long deviceId, String startTime, String endTime);

    /**
     * 计算产品合格率
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 产品合格率
     */
    double calculateProductPassRate(Long deviceId, String startTime, String endTime);

    /**
     * 获取设备生产核心指标
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    Map<String, Object> getDeviceProductionMetrics(Long deviceId, String startTime, String endTime);

    /**
     * 获取车间生产核心指标
     * @param workshop 车间名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    Map<String, Object> getWorkshopProductionMetrics(String workshop, String startTime, String endTime);

    /**
     * 获取全局生产核心指标
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生产核心指标
     */
    Map<String, Object> getGlobalProductionMetrics(String startTime, String endTime);

    /**
     * 获取所有生产核心指标（无参数版本）
     * @return 生产核心指标
     */
    Map<String, Object> getAllProductionMetrics();
}