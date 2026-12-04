package cn.tycoding.service;

import cn.tycoding.entity.AnomalyRecord;
import java.util.List;
import java.util.Map;

public interface AnomalyAnalysisService {
    /**
     * 根据时间范围查询异常记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    List<AnomalyRecord> getAnomaliesByTimeRange(String startTime, String endTime);

    /**
     * 根据设备ID和时间范围查询异常记录
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    List<AnomalyRecord> getAnomaliesByDeviceIdAndTimeRange(Long deviceId, String startTime, String endTime);

    /**
     * 根据异常类型查询异常记录
     * @param anomalyType 异常类型
     * @return 异常记录列表
     */
    List<AnomalyRecord> getAnomaliesByType(String anomalyType);

    /**
     * 统计设备异常数量
     * @return 设备异常统计列表
     */
    List<Map<String, Object>> countAnomaliesByDevice();

    /**
     * 统计异常类型数量
     * @return 异常类型统计列表
     */
    List<Map<String, Object>> countAnomaliesByType();

    /**
     * 统计时间范围内的异常数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 时间范围内的异常统计列表
     */
    List<Map<String, Object>> countAnomaliesByTimeRange(String startTime, String endTime);

    /**
     * 分析高频异常设备
     * @return 高频异常设备列表
     */
    List<Map<String, Object>> analyzeHighFrequencyDevices();

    /**
     * 分析高频异常类型
     * @return 高频异常类型列表
     */
    List<Map<String, Object>> analyzeHighFrequencyTypes();

    /**
     * 分析异常趋势
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常趋势数据
     */
    List<Map<String, Object>> analyzeAnomalyTrend(String startTime, String endTime);
}