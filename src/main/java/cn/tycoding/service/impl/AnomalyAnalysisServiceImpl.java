package cn.tycoding.service.impl;

import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.mapper.AnomalyRecordMapper;
import cn.tycoding.service.AnomalyAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AnomalyAnalysisServiceImpl implements AnomalyAnalysisService {

    @Autowired
    private AnomalyRecordMapper anomalyRecordMapper;

    @Override
    public List<AnomalyRecord> getAnomaliesByTimeRange(String startTime, String endTime) {
        return anomalyRecordMapper.selectByTimeRange(startTime, endTime);
    }

    @Override
    public List<AnomalyRecord> getAnomaliesByDeviceIdAndTimeRange(Long deviceId, String startTime, String endTime) {
        return anomalyRecordMapper.selectByDeviceIdAndTimeRange(deviceId, startTime, endTime);
    }

    @Override
    public List<AnomalyRecord> getAnomaliesByType(String anomalyType) {
        return anomalyRecordMapper.selectByAnomalyType(anomalyType);
    }

    @Override
    public List<Map<String, Object>> countAnomaliesByDevice() {
        return anomalyRecordMapper.countByDevice();
    }

    @Override
    public List<Map<String, Object>> countAnomaliesByType() {
        return anomalyRecordMapper.countByAnomalyType();
    }

    @Override
    public List<Map<String, Object>> countAnomaliesByTimeRange(String startTime, String endTime) {
        return anomalyRecordMapper.countByTimeRange(startTime, endTime);
    }

    @Override
    public List<Map<String, Object>> analyzeHighFrequencyDevices() {
        // 直接返回设备异常统计，按数量降序排列
        return anomalyRecordMapper.countByDevice();
    }

    @Override
    public List<Map<String, Object>> analyzeHighFrequencyTypes() {
        // 直接返回异常类型统计，按数量降序排列
        return anomalyRecordMapper.countByAnomalyType();
    }

    @Override
    public List<Map<String, Object>> analyzeAnomalyTrend(String startTime, String endTime) {
        // 返回时间范围内的异常统计，按日期升序排列
        return anomalyRecordMapper.countByTimeRange(startTime, endTime);
    }
}