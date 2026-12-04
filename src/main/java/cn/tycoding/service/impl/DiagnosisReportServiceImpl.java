package cn.tycoding.service.impl;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DiagnosisReport;
import cn.tycoding.mapper.DiagnosisReportMapper;
import cn.tycoding.service.DiagnosisKnowledgeGraphService;
import cn.tycoding.service.DiagnosisReportService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DiagnosisReportServiceImpl implements DiagnosisReportService {

    private static final Logger log = LoggerFactory.getLogger(DiagnosisReportServiceImpl.class);

    private final DiagnosisReportMapper diagnosisReportMapper;
    private final DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DiagnosisReportServiceImpl(DiagnosisReportMapper diagnosisReportMapper,
                                      DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService) {
        this.diagnosisReportMapper = diagnosisReportMapper;
        this.diagnosisKnowledgeGraphService = diagnosisKnowledgeGraphService;
    }

    @Override
    public DiagnosisReport generateDiagnosisReport(AnomalyRecord anomalyRecord, Alarm alarm, Device device) {
        if (anomalyRecord == null || alarm == null) {
            log.warn("Skip diagnosis report generation because anomalyRecord or alarm is null");
            return null;
        }

        String deviceType = device == null ? null : device.getDeviceType();
        String anomalyType = anomalyRecord.getAnomalyType();
        List<String> symptoms = diagnosisKnowledgeGraphService.extractSymptoms(anomalyType);
        List<Map<String, Object>> faults = diagnosisKnowledgeGraphService.queryPossibleFaultsBySymptoms(symptoms, deviceType);
        if (faults.isEmpty()) {
            faults = diagnosisKnowledgeGraphService.queryCommonFaultsByDeviceType(deviceType);
        }

        List<Map<String, Object>> recommendedSolutions = buildRecommendedSolutions(faults);
        double confidence = calculateConfidence(faults, symptoms);

        DiagnosisReport report = new DiagnosisReport();
        report.setAnomalyRecordId(anomalyRecord.getId());
        report.setAlarmId(alarm.getId());
        report.setDiagnosisTime(new Date());
        report.setPossibleFaults(toJson(buildReportPayload(anomalyRecord, alarm, device, symptoms, faults)));
        report.setRecommendedSolutions(toJson(recommendedSolutions));
        report.setDiagnosisConfidence(confidence);

        diagnosisReportMapper.insert(report);
        log.info("Created diagnosis report for anomalyRecordId={}, alarmId={}, deviceId={}, confidence={}",
                anomalyRecord.getId(), alarm.getId(),
                anomalyRecord.getDeviceId(), confidence);
        return report;
    }

    @Override
    public DiagnosisReport getByAnomalyRecordId(Long anomalyRecordId) {
        return diagnosisReportMapper.selectByAnomalyRecordId(anomalyRecordId);
    }

    @Override
    public DiagnosisReport getByAlarmId(Long alarmId) {
        return diagnosisReportMapper.selectByAlarmId(alarmId);
    }

    @Override
    public List<DiagnosisReport> getByDeviceId(Long deviceId) {
        return diagnosisReportMapper.selectByDeviceId(deviceId);
    }

    private Map<String, Object> buildReportPayload(AnomalyRecord anomalyRecord,
                                                   Alarm alarm,
                                                   Device device,
                                                   List<String> symptoms,
                                                   List<Map<String, Object>> faults) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("anomalyRecordId", anomalyRecord.getId());
        payload.put("alarmId", alarm.getId());
        payload.put("deviceId", anomalyRecord.getDeviceId());
        payload.put("deviceCode", device == null ? null : device.getDeviceCode());
        payload.put("deviceType", device == null ? null : device.getDeviceType());
        payload.put("anomalyType", anomalyRecord.getAnomalyType());
        payload.put("anomalyValue", anomalyRecord.getAnomalyValue());
        payload.put("symptoms", symptoms);
        payload.put("faults", faults);
        return payload;
    }

    private List<Map<String, Object>> buildRecommendedSolutions(List<Map<String, Object>> faults) {
        Map<String, Map<String, Object>> uniqueSolutions = new LinkedHashMap<>();
        for (Map<String, Object> fault : faults) {
            Object solutionsObject = fault.get("solutions");
            if (!(solutionsObject instanceof List)) {
                continue;
            }
            for (Object solutionObject : (List<?>) solutionsObject) {
                if (!(solutionObject instanceof Map)) {
                    continue;
                }
                Map<String, Object> solution = new LinkedHashMap<>((Map<String, Object>) solutionObject);
                String key = String.valueOf(solution.get("solutionId"));
                uniqueSolutions.putIfAbsent(key, solution);
            }
        }
        return new ArrayList<>(uniqueSolutions.values());
    }

    private double calculateConfidence(List<Map<String, Object>> faults, List<String> symptoms) {
        if (faults.isEmpty()) {
            return 0.2;
        }
        double topScore = ((Number) faults.get(0).get("score")).doubleValue();
        double confidence = topScore / 100.0;
        confidence += Math.min(0.15, symptoms.size() * 0.03);
        return Math.max(0.25, Math.min(0.99, confidence));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize diagnosis report payload, fallback to string", e);
            return String.valueOf(value);
        }
    }
}
