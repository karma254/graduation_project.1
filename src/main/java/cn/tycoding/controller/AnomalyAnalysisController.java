package cn.tycoding.controller;

import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.service.AnomalyAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/anomaly/analysis")
public class AnomalyAnalysisController {

    @Autowired
    private AnomalyAnalysisService anomalyAnalysisService;

    /**
     * 根据时间范围查询异常记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    @GetMapping("/timeRange")
    public List<AnomalyRecord> getAnomaliesByTimeRange(
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return anomalyAnalysisService.getAnomaliesByTimeRange(startTime, endTime);
    }

    /**
     * 根据设备ID和时间范围查询异常记录
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    @GetMapping("/device/timeRange")
    public List<AnomalyRecord> getAnomaliesByDeviceIdAndTimeRange(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return anomalyAnalysisService.getAnomaliesByDeviceIdAndTimeRange(deviceId, startTime, endTime);
    }

    /**
     * 根据异常类型查询异常记录
     * @param anomalyType 异常类型
     * @return 异常记录列表
     */
    @GetMapping("/type")
    public List<AnomalyRecord> getAnomaliesByType(@RequestParam("anomalyType") String anomalyType) {
        return anomalyAnalysisService.getAnomaliesByType(anomalyType);
    }

    /**
     * 统计设备异常数量
     * @return 设备异常统计列表
     */
    @GetMapping("/count/device")
    public List<Map<String, Object>> countAnomaliesByDevice() {
        return anomalyAnalysisService.countAnomaliesByDevice();
    }

    /**
     * 统计异常类型数量
     * @return 异常类型统计列表
     */
    @GetMapping("/count/type")
    public List<Map<String, Object>> countAnomaliesByType() {
        return anomalyAnalysisService.countAnomaliesByType();
    }

    /**
     * 统计时间范围内的异常数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 时间范围内的异常统计列表
     */
    @GetMapping("/count/timeRange")
    public List<Map<String, Object>> countAnomaliesByTimeRange(
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return anomalyAnalysisService.countAnomaliesByTimeRange(startTime, endTime);
    }

    /**
     * 分析高频异常设备
     * @return 高频异常设备列表
     */
    @GetMapping("/analyze/highFrequencyDevices")
    public List<Map<String, Object>> analyzeHighFrequencyDevices() {
        return anomalyAnalysisService.analyzeHighFrequencyDevices();
    }

    /**
     * 分析高频异常类型
     * @return 高频异常类型列表
     */
    @GetMapping("/analyze/highFrequencyTypes")
    public List<Map<String, Object>> analyzeHighFrequencyTypes() {
        return anomalyAnalysisService.analyzeHighFrequencyTypes();
    }

    /**
     * 分析异常趋势
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常趋势数据
     */
    @GetMapping("/analyze/trend")
    public List<Map<String, Object>> analyzeAnomalyTrend(
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return anomalyAnalysisService.analyzeAnomalyTrend(startTime, endTime);
    }
}