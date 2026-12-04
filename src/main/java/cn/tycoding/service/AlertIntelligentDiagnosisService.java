package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.entity.DiagnosisReport;
import cn.tycoding.mapper.AnomalyRecordMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AlertIntelligentDiagnosisService {

    private final AlarmService alarmService;
    private final DeviceService deviceService;
    private final DeviceDataService deviceDataService;
    private final DiagnosisReportService diagnosisReportService;
    private final DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService;
    private final DiagnosisLlmAdvisorService diagnosisLlmAdvisorService;
    private final AnomalyRecordMapper anomalyRecordMapper;
    private final ObjectMapper objectMapper;

    public AlertIntelligentDiagnosisService(AlarmService alarmService,
                                            DeviceService deviceService,
                                            DeviceDataService deviceDataService,
                                            DiagnosisReportService diagnosisReportService,
                                            DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService,
                                            DiagnosisLlmAdvisorService diagnosisLlmAdvisorService,
                                            AnomalyRecordMapper anomalyRecordMapper,
                                            ObjectMapper objectMapper) {
        this.alarmService = alarmService;
        this.deviceService = deviceService;
        this.deviceDataService = deviceDataService;
        this.diagnosisReportService = diagnosisReportService;
        this.diagnosisKnowledgeGraphService = diagnosisKnowledgeGraphService;
        this.diagnosisLlmAdvisorService = diagnosisLlmAdvisorService;
        this.anomalyRecordMapper = anomalyRecordMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> diagnoseAndHandle(Long alarmId, String handler, String handleRemark) {
        Alarm alarm = alarmService.getAlarmById(alarmId);
        if (alarm == null) {
            throw new IllegalArgumentException("告警不存在");
        }

        Device device = alarm.getDeviceId() == null ? null : deviceService.getDeviceById(alarm.getDeviceId());
        AnomalyRecord anomalyRecord = alarm.getAnomalyRecordId() == null ? null : anomalyRecordMapper.selectById(alarm.getAnomalyRecordId());
        DeviceData latestData = alarm.getDeviceId() == null ? null : deviceDataService.getLatestDeviceDataByDeviceId(alarm.getDeviceId());

        DiagnosisReport report = diagnosisReportService.getByAlarmId(alarmId);
        if (report == null && anomalyRecord != null) {
            report = diagnosisReportService.generateDiagnosisReport(anomalyRecord, alarm, device);
        }

        Map<String, Object> reportPayload = parseObject(report == null ? null : report.getPossibleFaults());
        List<Map<String, Object>> reportFaults = parseFaults(reportPayload.get("faults"));
        List<String> symptoms = parseSymptoms(reportPayload.get("symptoms"));

        if (symptoms.isEmpty()) {
            symptoms = buildSymptomsFromAlert(anomalyRecord, latestData);
        }

        List<Map<String, Object>> faults = diagnosisKnowledgeGraphService.queryPossibleFaultsBySymptoms(
                symptoms,
                device == null ? null : device.getDeviceType()
        );
        if (faults.isEmpty() && device != null) {
            faults = diagnosisKnowledgeGraphService.queryCommonFaultsByDeviceType(device.getDeviceType());
        }
        if (faults.isEmpty()) {
            faults = reportFaults;
        }

        Map<String, Object> knowledgeDiagnosis = buildKnowledgeDiagnosis(device, anomalyRecord, symptoms, faults, report);
        Map<String, Object> aiEnhancedDiagnosis = diagnosisLlmAdvisorService.enhance(
                device,
                anomalyRecord == null ? "" : anomalyRecord.getAnomalyType(),
                symptoms,
                knowledgeDiagnosis,
                faults
        );

        String safeHandler = isBlank(handler) ? "system" : handler.trim();
        String safeRemark = isBlank(handleRemark)
                ? "告警中心一键诊断处理"
                : handleRemark.trim();

        if (alarmService.processAlarm(alarmId, safeHandler, safeRemark) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "告警状态已变化或记录不可用");
        }
        if (anomalyRecord != null) {
            anomalyRecordMapper.updateStatus(anomalyRecord.getId(), 1);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("alertId", alarm.getId());
        result.put("device", buildDeviceSummary(device));
        result.put("anomaly", buildAnomalySummary(anomalyRecord));
        result.put("latestMetrics", buildMetricsSummary(latestData));
        result.put("timeSeriesInsight", buildTimeSeriesInsight(anomalyRecord, latestData));
        result.put("knowledgeDiagnosis", knowledgeDiagnosis);
        result.put("aiEnhancedDiagnosis", aiEnhancedDiagnosis);
        result.put("handling", buildHandlingSummary(safeHandler, safeRemark));
        return result;
    }

    private Map<String, Object> buildKnowledgeDiagnosis(Device device,
                                                        AnomalyRecord anomalyRecord,
                                                        List<String> symptoms,
                                                        List<Map<String, Object>> faults,
                                                        DiagnosisReport report) {
        Map<String, Object> topFault = faults == null || faults.isEmpty()
                ? Collections.<String, Object>emptyMap()
                : faults.get(0);

        List<Map<String, Object>> causes = parseFaults(topFault.get("causes"));
        List<Map<String, Object>> solutions = parseFaults(topFault.get("solutions"));
        List<Map<String, Object>> relatedDevices = parseFaults(topFault.get("relatedDevices"));

        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("reportId", report == null ? null : report.getId());
        map.put("symptoms", symptoms);
        map.put("faultType", text(topFault.get("faultName"), "设备参数异常"));
        map.put("severity", text(topFault.get("severity"), normalizeSeverityByAlarm(anomalyRecord)));
        map.put("possibleCauses", joinNames(causes, "causeName", "需要结合现场工况、传感器数据和维护记录进一步确认"));
        map.put("suggestedActions", joinNames(solutions, "solutionName", "建议先检查设备运行参数、核对近期告警与维护记录"));
        map.put("estimatedFixTime", solutions.isEmpty() ? "30分钟" : "30-60分钟");
        map.put("difficultyLevel", solutions.size() >= 2 ? "中" : "低");
        map.put("referenceCases", joinNames(relatedDevices, "deviceName", "暂无历史参考案例"));
        map.put("maintenancePlan", buildMaintenancePlan(solutions));
        map.put("matchedFaults", faults == null ? Collections.emptyList() : faults);
        map.put("confidence", report == null || report.getDiagnosisConfidence() == null ? 0.35d : report.getDiagnosisConfidence());
        map.put("deviceType", device == null ? "" : text(device.getDeviceType()));
        return map;
    }

    private Map<String, Object> buildDeviceSummary(Device device) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("deviceId", device == null ? null : device.getId());
        map.put("deviceCode", device == null ? "" : text(device.getDeviceCode()));
        map.put("deviceName", device == null ? "未找到设备" : text(device.getDeviceName(), "未命名设备"));
        map.put("deviceType", device == null ? "" : text(device.getDeviceType()));
        map.put("workshop", device == null ? "" : text(device.getWorkshop()));
        map.put("status", device == null ? null : device.getStatus());
        return map;
    }

    private Map<String, Object> buildAnomalySummary(AnomalyRecord anomalyRecord) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("anomalyRecordId", anomalyRecord == null ? null : anomalyRecord.getId());
        map.put("anomalyType", anomalyRecord == null ? "未知异常" : text(anomalyRecord.getAnomalyType(), "未知异常"));
        map.put("anomalyValue", anomalyRecord == null ? null : anomalyRecord.getAnomalyValue());
        map.put("normalRange", anomalyRecord == null ? "" : text(anomalyRecord.getNormalRange()));
        map.put("description", anomalyRecord == null ? "" : text(anomalyRecord.getDescription()));
        map.put("anomalyTime", anomalyRecord == null ? "" : formatTime(anomalyRecord.getAnomalyTime()));
        return map;
    }

    private Map<String, Object> buildMetricsSummary(DeviceData data) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("collectTime", data == null ? "" : formatTime(data.getCollectTime()));
        map.put("temperature", data == null ? null : data.getTemperature());
        map.put("vibration", data == null ? null : data.getVibration());
        map.put("pressure", data == null ? null : data.getPressure());
        map.put("humidity", data == null ? null : data.getHumidity());
        map.put("current", data == null ? null : data.getCurrent());
        map.put("voltage", data == null ? null : data.getVoltage());
        return map;
    }

    private Map<String, Object> buildTimeSeriesInsight(AnomalyRecord anomalyRecord, DeviceData latestData) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        List<String> abnormalMetrics = new ArrayList<String>();

        inspectMetric(abnormalMetrics, "temperature", latestData == null ? null : latestData.getTemperature(), 20D, 80D);
        inspectMetric(abnormalMetrics, "vibration", latestData == null ? null : latestData.getVibration(), 0D, 5D);
        inspectMetric(abnormalMetrics, "pressure", latestData == null ? null : latestData.getPressure(), 1D, 10D);
        inspectMetric(abnormalMetrics, "humidity", latestData == null ? null : latestData.getHumidity(), 20D, 80D);

        if (anomalyRecord != null && !isBlank(anomalyRecord.getAnomalyType())) {
            abnormalMetrics.add(normalizeMetricKey(anomalyRecord.getAnomalyType()));
        }

        List<String> uniqueMetrics = abnormalMetrics.stream()
                .filter(item -> !isBlank(item))
                .distinct()
                .collect(Collectors.toList());

        map.put("abnormalMetrics", uniqueMetrics);
        map.put("summary", uniqueMetrics.isEmpty()
                ? "未能从最近设备数据中识别出明确的越界指标，建议结合异常记录与知识图谱继续确认"
                : "检测到的重点异常指标包括：" + String.join("、", uniqueMetrics) + "，建议优先围绕这些指标排查");
        return map;
    }

    private Map<String, Object> buildHandlingSummary(String handler, String handleRemark) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("handler", handler);
        map.put("handleRemark", handleRemark);
        map.put("handleTime", formatTime(new Date()));
        map.put("status", "已处理");
        return map;
    }

    private List<String> buildSymptomsFromAlert(AnomalyRecord anomalyRecord, DeviceData latestData) {
        List<String> symptoms = new ArrayList<String>();
        if (anomalyRecord != null && !isBlank(anomalyRecord.getAnomalyType())) {
            symptoms.addAll(diagnosisKnowledgeGraphService.extractSymptoms(anomalyRecord.getAnomalyType()));
            mergeMetricSymptom(symptoms, anomalyRecord.getAnomalyType(), anomalyRecord.getAnomalyValue(), anomalyRecord.getNormalRange());
        }
        if (latestData != null) {
            if (latestData.getTemperature() != null && latestData.getTemperature() > 80D) {
                symptoms.add("温度过高");
                symptoms.add("局部过热");
            }
            if (latestData.getVibration() != null && latestData.getVibration() > 5D) {
                symptoms.add("异常振动");
            }
            if (latestData.getPressure() != null && latestData.getPressure() < 1D) {
                symptoms.add("压力过低");
            }
            if (latestData.getPressure() != null && latestData.getPressure() > 10D) {
                symptoms.add("压力过高");
            }
        }
        return symptoms.stream().filter(item -> !isBlank(item)).distinct().collect(Collectors.toList());
    }

    private void mergeMetricSymptom(List<String> symptoms, String anomalyType, Double anomalyValue, String normalRange) {
        String metricKey = normalizeMetricKey(anomalyType);
        if ("temperature".equals(metricKey)) {
            symptoms.add(isBelowRange(anomalyValue, normalRange) ? "温度过低" : "温度过高");
        } else if ("vibration".equals(metricKey)) {
            symptoms.add("异常振动");
        } else if ("pressure".equals(metricKey)) {
            symptoms.add(isBelowRange(anomalyValue, normalRange) ? "压力过低" : "压力过高");
        } else if ("humidity".equals(metricKey)) {
            symptoms.add(anomalyValue != null && anomalyValue < 20D ? "湿度过低" : "湿度过高");
        }
    }

    private boolean isBelowRange(Double value, String normalRange) {
        if (value == null || isBlank(normalRange)) {
            return false;
        }
        String cleaned = normalRange.replace("~", "-").replace("～", "-");
        String[] parts = cleaned.split("-");
        if (parts.length < 2) {
            return false;
        }
        try {
            double lower = Double.parseDouble(parts[0].replaceAll("[^0-9.\\-]", "").trim());
            return value < lower;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void inspectMetric(List<String> abnormalMetrics, String metricKey, Double value, double min, double max) {
        if (value == null) {
            return;
        }
        if (value < min || value > max) {
            abnormalMetrics.add(metricKey);
        }
    }

    private String normalizeMetricKey(String anomalyType) {
        String normalized = text(anomalyType).toLowerCase(Locale.ROOT);
        if (normalized.contains("temperature") || normalized.contains("温")) {
            return "temperature";
        }
        if (normalized.contains("vibration") || normalized.contains("振")) {
            return "vibration";
        }
        if (normalized.contains("pressure") || normalized.contains("压")) {
            return "pressure";
        }
        if (normalized.contains("humidity") || normalized.contains("湿")) {
            return "humidity";
        }
        return normalized;
    }

    private String normalizeSeverityByAlarm(AnomalyRecord anomalyRecord) {
        if (anomalyRecord == null) {
            return "一般";
        }
        String metricKey = normalizeMetricKey(anomalyRecord.getAnomalyType());
        if ("temperature".equals(metricKey) || "vibration".equals(metricKey)) {
            return "严重";
        }
        if ("pressure".equals(metricKey)) {
            return "中等";
        }
        return "一般";
    }

    private List<Map<String, Object>> buildMaintenancePlan(List<Map<String, Object>> solutions) {
        if (solutions == null || solutions.isEmpty()) {
            return Collections.singletonList(row(1, "停机检查设备运行参数、告警记录和关键传感器数据", "点检工具、万用表、测温仪", "30分钟"));
        }
        List<Map<String, Object>> plans = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < solutions.size(); i++) {
            Map<String, Object> solution = solutions.get(i);
            plans.add(row(
                    i + 1,
                    text(solution.get("steps"), text(solution.get("solutionName"), "执行标准维修流程")),
                    text(solution.get("tools"), "常规维修工具"),
                    "30-60分钟"
            ));
        }
        return plans;
    }

    private Map<String, Object> row(int step, String description, String tools, String time) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("step", step);
        row.put("description", description);
        row.put("tools", tools);
        row.put("time", time);
        return row;
    }

    private String joinNames(List<Map<String, Object>> rows, String key, String fallback) {
        if (rows == null || rows.isEmpty()) {
            return fallback;
        }
        String joined = rows.stream()
                .map(item -> text(item.get(key)))
                .filter(item -> !isBlank(item))
                .distinct()
                .collect(Collectors.joining("；"));
        return isBlank(joined) ? fallback : joined;
    }

    private List<Map<String, Object>> parseFaults(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (Object item : (List<?>) value) {
            if (item instanceof Map) {
                rows.add(new LinkedHashMap<String, Object>((Map<String, Object>) item));
            }
        }
        return rows;
    }

    private List<String> parseSymptoms(Object value) {
        if (!(value instanceof List)) {
            return new ArrayList<String>();
        }
        List<String> symptoms = new ArrayList<String>();
        for (Object item : (List<?>) value) {
            String text = text(item);
            if (!isBlank(text)) {
                symptoms.add(text);
            }
        }
        return symptoms;
    }

    private Map<String, Object> parseObject(String json) {
        if (isBlank(json)) {
            return new LinkedHashMap<String, Object>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ignored) {
            return new LinkedHashMap<String, Object>();
        }
    }

    private String formatTime(Date time) {
        return time == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(time);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String text(Object value, String fallback) {
        String text = text(value);
        return isBlank(text) ? fallback : text;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
