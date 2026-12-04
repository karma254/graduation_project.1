package cn.tycoding.controller;

import cn.tycoding.entity.Device;
import cn.tycoding.service.DiagnosisLlmAdvisorService;
import cn.tycoding.service.DeviceService;
import cn.tycoding.service.DiagnosisKnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/fault-diagnosis")
public class BoundFaultDiagnosisController {

    private final AtomicLong diagnosisId = new AtomicLong(1);
    private final List<Map<String, Object>> diagnosisHistory = Collections.synchronizedList(new ArrayList<Map<String, Object>>());

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService;

    @Autowired
    private DiagnosisLlmAdvisorService diagnosisLlmAdvisorService;

    @PostMapping("/diagnose")
    public Map<String, Object> diagnose(@RequestBody Map<String, Object> request) {
        Device device = resolveExistingDevice(request);
        String anomalyType = firstText(request, "anomalyType");
        String symptomText = firstText(request, "symptoms", "symptom");

        List<String> symptoms = splitSymptoms(symptomText);
        if (symptoms.isEmpty() && !isBlank(anomalyType)) {
            symptoms = diagnosisKnowledgeGraphService.extractSymptoms(anomalyType);
            symptomText = String.join("、", symptoms);
        }
        if (symptoms.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写故障症状或异常类型");
        }

        List<Map<String, Object>> faults = diagnosisKnowledgeGraphService.queryPossibleFaultsBySymptoms(symptoms, device.getDeviceType());
        if (faults.isEmpty()) {
            faults = diagnosisKnowledgeGraphService.queryCommonFaultsByDeviceType(device.getDeviceType());
        }

        Map<String, Object> result = buildDiagnosisResult(request, device, symptomText, anomalyType, faults);
        result.put("aiEnhancedDiagnosis",
                diagnosisLlmAdvisorService.enhance(device, anomalyType, symptoms, result, faults));
        remember(result);
        return result;
    }

    @GetMapping("/history")
    public Map<String, Object> history(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.max(1, pageSize);
        int from = Math.min((safePage - 1) * safeSize, diagnosisHistory.size());
        int to = Math.min(from + safeSize, diagnosisHistory.size());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        synchronized (diagnosisHistory) {
            result.put("list", new ArrayList<Map<String, Object>>(diagnosisHistory.subList(from, to)));
            result.put("total", diagnosisHistory.size());
        }
        return result;
    }

    @GetMapping("/detail/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        synchronized (diagnosisHistory) {
            for (Map<String, Object> item : diagnosisHistory) {
                if (String.valueOf(id).equals(String.valueOf(item.get("id")))) {
                    return new LinkedHashMap<String, Object>(item);
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "诊断记录不存在");
    }

    @GetMapping("/export")
    public void export(@RequestParam("diagnosisId") Long id, HttpServletResponse response) throws IOException {
        Map<String, Object> record = detail(id);
        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=diagnosis-" + id + ".txt");
        response.getWriter().write("诊断ID: " + record.get("id") + "\n");
        response.getWriter().write("设备编号: " + record.get("deviceCode") + "\n");
        response.getWriter().write("设备名称: " + record.get("deviceName") + "\n");
        response.getWriter().write("异常类型: " + record.get("anomalyType") + "\n");
        response.getWriter().write("故障症状: " + record.get("symptoms") + "\n");
        response.getWriter().write("故障类型: " + record.get("faultType") + "\n");
        response.getWriter().write("可能原因: " + record.get("possibleCauses") + "\n");
        response.getWriter().write("建议操作: " + record.get("suggestedActions") + "\n");
        response.getWriter().write("图谱命中强度: " + record.get("graphHitStrength") + "\n");
        response.getWriter().write("诊断时间: " + record.get("diagnosisTime") + "\n");
    }

    private Device resolveExistingDevice(Map<String, Object> request) {
        String deviceCode = firstText(request, "deviceCode", "deviceId");
        Device device = isBlank(deviceCode) ? null : deviceService.getDeviceByCode(deviceCode);
        if (device == null) {
            Long mysqlDeviceId = parseLong(firstText(request, "mysqlDeviceId", "deviceDbId"));
            device = mysqlDeviceId == null ? null : deviceService.getDeviceById(mysqlDeviceId);
        }
        if (device == null || isBlank(device.getDeviceCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择系统中已存在的设备");
        }
        return device;
    }

    private Map<String, Object> buildDiagnosisResult(Map<String, Object> request,
                                                     Device device,
                                                     String symptomText,
                                                     String anomalyType,
                                                     List<Map<String, Object>> faults) {
        Map<String, Object> bestFault = faults == null || faults.isEmpty()
                ? new LinkedHashMap<String, Object>()
                : faults.get(0);
        List<Map<String, Object>> causes = listOfMaps(bestFault.get("causes"));
        List<Map<String, Object>> solutions = listOfMaps(bestFault.get("solutions"));
        List<Map<String, Object>> relatedDevices = listOfMaps(bestFault.get("relatedDevices"));

        String faultType = text(bestFault.get("faultName"));
        if (isBlank(faultType)) {
            faultType = "设备参数异常";
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", diagnosisId.getAndIncrement());
        result.put("deviceDbId", device.getId());
        result.put("deviceCode", device.getDeviceCode());
        result.put("deviceName", device.getDeviceName());
        result.put("deviceType", device.getDeviceType());
        result.put("anomalyType", defaultText(anomalyType, "人工症状诊断"));
        result.put("symptoms", symptomText);
        result.put("faultType", faultType);
        result.put("possibleCauses", joinNames(causes, "causeName", "需要结合现场工况、传感器数据和维护记录进一步确认"));
        result.put("suggestedActions", joinSolutions(solutions));
        result.put("severity", normalizeSeverity(text(bestFault.get("severity")), firstText(request, "severity")));
        result.put("estimatedFixTime", estimateFixTime(solutions));
        result.put("difficultyLevel", estimateDifficulty(text(bestFault.get("severity")), solutions.size()));
        result.put("referenceCases", joinNames(relatedDevices, "deviceName", "暂无历史参考案例"));
        result.put("maintenancePlan", buildMaintenancePlan(solutions));
        result.put("matchedSymptoms", bestFault.get("matchedSymptoms"));
        result.put("matchedSymptomCount", bestFault.get("matchedSymptomCount"));
        result.put("knowledgeEvidence", bestFault.get("knowledgeEvidence"));
        result.put("reasoningPath", bestFault.get("reasoningPath"));
        result.put("inspectionItems", bestFault.get("inspectionItems"));
        result.put("knowledgeSource", faults == null || faults.isEmpty() ? "device_fallback" : "knowledge_graph");
        result.put("graphHitStrength", estimateGraphHitStrength(bestFault));
        result.put("matchedFaults", faults == null ? Collections.emptyList() : faults);
        result.put("diagnosisTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        return result;
    }

    private void remember(Map<String, Object> result) {
        synchronized (diagnosisHistory) {
            diagnosisHistory.add(0, new LinkedHashMap<String, Object>(result));
            if (diagnosisHistory.size() > 100) {
                diagnosisHistory.remove(diagnosisHistory.size() - 1);
            }
        }
    }

    private List<String> splitSymptoms(String text) {
        List<String> symptoms = new ArrayList<String>();
        if (isBlank(text)) {
            return symptoms;
        }
        for (String item : text.split("[,，;；、\\s]+")) {
            if (!isBlank(item)) {
                symptoms.add(item.trim());
            }
        }
        if (symptoms.isEmpty() && !isBlank(text)) {
            symptoms.add(text.trim());
        }
        return symptoms;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listOfMaps(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> results = new ArrayList<Map<String, Object>>();
        for (Object item : (List<?>) value) {
            if (item instanceof Map) {
                results.add(new LinkedHashMap<String, Object>((Map<String, Object>) item));
            }
        }
        return results;
    }

    private List<Map<String, Object>> buildMaintenancePlan(List<Map<String, Object>> solutions) {
        if (solutions.isEmpty()) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("step", 1);
            row.put("description", "停机检查设备运行参数、传感器数据、润滑和冷却状态");
            row.put("tools", "点检工具、万用表、测温仪");
            row.put("time", "30分钟");
            return Collections.singletonList(row);
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < solutions.size(); i++) {
            Map<String, Object> solution = solutions.get(i);
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("step", i + 1);
            row.put("description", defaultText(text(solution.get("steps")), text(solution.get("solutionName"))));
            row.put("tools", defaultText(text(solution.get("tools")), "常规维修工具"));
            row.put("time", "30-60分钟");
            rows.add(row);
        }
        return rows;
    }

    private String joinSolutions(List<Map<String, Object>> solutions) {
        if (solutions.isEmpty()) {
            return "检查设备运行参数，核对近期告警与维护记录，并安排现场点检";
        }
        return solutions.stream()
                .map(new java.util.function.Function<Map<String, Object>, String>() {
                    @Override
                    public String apply(Map<String, Object> item) {
                        return defaultText(text(item.get("solutionName")), text(item.get("description")));
                    }
                })
                .filter(new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String value) {
                        return !isBlank(value);
                    }
                })
                .collect(Collectors.joining("；"));
    }

    private String joinNames(List<Map<String, Object>> rows, final String key, String fallback) {
        String joined = rows.stream()
                .map(new java.util.function.Function<Map<String, Object>, String>() {
                    @Override
                    public String apply(Map<String, Object> item) {
                        return text(item.get(key));
                    }
                })
                .filter(new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String value) {
                        return !isBlank(value);
                    }
                })
                .distinct()
                .collect(Collectors.joining("；"));
        return isBlank(joined) ? fallback : joined;
    }

    private String normalizeSeverity(String graphSeverity, String requestedSeverity) {
        if (containsAny(graphSeverity, "紧急", "严重", "高")) {
            return "3";
        }
        if (containsAny(graphSeverity, "中", "一般")) {
            return "2";
        }
        if (containsAny(graphSeverity, "轻", "低")) {
            return "1";
        }
        return isBlank(requestedSeverity) ? "2" : requestedSeverity;
    }

    private String estimateFixTime(List<Map<String, Object>> solutions) {
        return solutions.isEmpty() ? "30分钟" : "30-60分钟";
    }

    private String estimateDifficulty(String severity, int solutionCount) {
        if (containsAny(severity, "严重", "高")) {
            return "高";
        }
        if (solutionCount >= 2) {
            return "中";
        }
        return "低";
    }

    private String estimateGraphHitStrength(Map<String, Object> bestFault) {
        if (bestFault == null || bestFault.isEmpty()) {
            return "弱";
        }
        int matchedCount = 0;
        Object matchedCountValue = bestFault.get("matchedSymptomCount");
        if (matchedCountValue instanceof Number) {
            matchedCount = ((Number) matchedCountValue).intValue();
        }
        double score = 0.0d;
        Object scoreValue = bestFault.get("score");
        if (scoreValue instanceof Number) {
            score = ((Number) scoreValue).doubleValue();
        }
        if (matchedCount >= 3 || score >= 30.0d) {
            return "强";
        }
        if (matchedCount >= 1 || score >= 12.0d) {
            return "中";
        }
        return "弱";
    }

    private String firstText(Map<String, Object> request, String... keys) {
        for (String key : keys) {
            String value = text(request.get(key));
            if (!isBlank(value)) {
                return value;
            }
        }
        return "";
    }

    private Long parseLong(String value) {
        try {
            return isBlank(value) ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private boolean containsAny(String value, String... candidates) {
        String text = value == null ? "" : value;
        for (String candidate : candidates) {
            if (text.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().length() == 0;
    }
}
