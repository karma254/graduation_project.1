package cn.tycoding.service;

import cn.tycoding.config.DiagnosisLlmProperties;
import cn.tycoding.entity.Device;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DiagnosisLlmAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(DiagnosisLlmAdvisorService.class);

    private final DiagnosisLlmProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public DiagnosisLlmAdvisorService(DiagnosisLlmProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restTemplate = new RestTemplate();
    }

    public Map<String, Object> enhance(Device device,
                                       String anomalyType,
                                       List<String> symptoms,
                                       Map<String, Object> diagnosisResult,
                                       List<Map<String, Object>> candidateFaults) {
        if (!properties.isEnabled()) {
            return buildDisabledResult("诊断增强模型未启用");
        }
        if (isBlank(properties.getModel())) {
            return buildDisabledResult("未配置诊断增强模型");
        }
        if (requiresApiKey() && isBlank(properties.getApiKey())) {
            return buildDisabledResult("未配置诊断增强模型 API Key");
        }

        try {
            if ("ollama".equalsIgnoreCase(properties.getProvider())) {
                return callOllama(device, anomalyType, symptoms, diagnosisResult, candidateFaults);
            }
            return callOpenAiCompatible(device, anomalyType, symptoms, diagnosisResult, candidateFaults);
        } catch (Exception e) {
            log.warn("诊断增强模型调用失败", e);
            return buildFallbackResult("大模型诊断暂不可用，已回退到知识图谱诊断结果");
        }
    }

    private Map<String, Object> callOpenAiCompatible(Device device,
                                                     String anomalyType,
                                                     List<String> symptoms,
                                                     Map<String, Object> diagnosisResult,
                                                     List<Map<String, Object>> candidateFaults) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("model", properties.getModel());
        payload.put("temperature", properties.getTemperature());
        payload.put("max_tokens", properties.getMaxTokens());

        List<Map<String, Object>> messages = new ArrayList<Map<String, Object>>();
        messages.add(message("system", buildSystemPrompt()));
        messages.add(message("user", buildUserPrompt(device, anomalyType, symptoms, diagnosisResult, candidateFaults)));
        payload.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + properties.getApiKey());

        HttpEntity<String> requestEntity = new HttpEntity<String>(objectMapper.writeValueAsString(payload), headers);
        ResponseEntity<String> response = restTemplate.postForEntity(resolveChatCompletionsUrl(), requestEntity, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalStateException("大模型接口返回异常");
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        String content = root.path("choices").path(0).path("message").path("content").asText("");
        if (isBlank(content)) {
            throw new IllegalStateException("大模型返回内容为空");
        }
        return parseModelResult(content);
    }

    private Map<String, Object> callOllama(Device device,
                                           String anomalyType,
                                           List<String> symptoms,
                                           Map<String, Object> diagnosisResult,
                                           List<Map<String, Object>> candidateFaults) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("model", properties.getModel());
        payload.put("stream", false);
        payload.put("format", "json");
        payload.put("prompt", buildSystemPrompt() + "\n\n" + buildUserPrompt(device, anomalyType, symptoms, diagnosisResult, candidateFaults));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> requestEntity = new HttpEntity<String>(objectMapper.writeValueAsString(payload), headers);
        ResponseEntity<String> response = restTemplate.postForEntity(resolveOllamaUrl(), requestEntity, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalStateException("Ollama 接口返回异常");
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        String content = root.path("response").asText("");
        if (isBlank(content)) {
            throw new IllegalStateException("Ollama 返回内容为空");
        }
        return parseModelResult(content);
    }

    private Map<String, Object> parseModelResult(String rawContent) throws Exception {
        String cleaned = rawContent.trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }

        JsonNode node = objectMapper.readTree(cleaned);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", true);
        result.put("status", "success");
        result.put("provider", properties.getProvider());
        result.put("model", properties.getModel());
        result.put("generatedAt", formatNow());
        result.put("summary", textValue(node, "summary", "模型已参与诊断，但未返回摘要"));
        result.put("probableFault", textValue(node, "probableFault", ""));
        result.put("confidence", numberText(node.path("confidence"), "0.00"));
        result.put("riskLevel", textValue(node, "riskLevel", "中"));
        result.put("graphConsistency", textValue(node, "graphConsistency", "已参考知识图谱候选结果"));
        result.put("maintenanceWindow", textValue(node, "maintenanceWindow", "建议尽快安排停机复核"));
        result.put("reasoning", textValue(node, "reasoning", "模型未返回详细解释"));
        result.put("recommendedActions", listValue(node.path("recommendedActions")));
        result.put("additionalChecks", listValue(node.path("additionalChecks")));
        result.put("safetyNotes", listValue(node.path("safetyNotes")));
        return result;
    }

    private String buildSystemPrompt() {
        return "你是一名工业设备故障诊断专家。"
                + "你需要基于设备信息、故障症状、知识图谱候选故障和维修建议，输出辅助增强诊断。"
                + "你不能脱离知识图谱证据任意猜测，必须说明与图谱候选结果的一致性或冲突点。"
                + "请严格输出 JSON，不要输出 Markdown。"
                + "JSON 字段固定为："
                + "{\"summary\":\"string\","
                + "\"probableFault\":\"string\","
                + "\"confidence\":0.0,"
                + "\"riskLevel\":\"低|中|高|紧急\","
                + "\"graphConsistency\":\"string\","
                + "\"maintenanceWindow\":\"string\","
                + "\"reasoning\":\"string\","
                + "\"recommendedActions\":[\"string\"],"
                + "\"additionalChecks\":[\"string\"],"
                + "\"safetyNotes\":[\"string\"]}";
    }

    private String buildUserPrompt(Device device,
                                   String anomalyType,
                                   List<String> symptoms,
                                   Map<String, Object> diagnosisResult,
                                   List<Map<String, Object>> candidateFaults) throws Exception {
        Map<String, Object> context = new LinkedHashMap<String, Object>();
        context.put("deviceCode", device == null ? "" : device.getDeviceCode());
        context.put("deviceName", device == null ? "" : device.getDeviceName());
        context.put("deviceType", device == null ? "" : device.getDeviceType());
        context.put("workshop", device == null ? "" : device.getWorkshop());
        context.put("anomalyType", anomalyType);
        context.put("symptoms", symptoms);
        context.put("knowledgeGraphDiagnosis", diagnosisResult);
        context.put("candidateFaultsTop3", trimFaults(candidateFaults, 3));
        return "请在不替代知识图谱的前提下，对以下诊断上下文做综合增强分析：\n"
                + objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context);
    }

    private List<Map<String, Object>> trimFaults(List<Map<String, Object>> candidateFaults, int limit) {
        if (candidateFaults == null || candidateFaults.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < candidateFaults.size() && i < limit; i++) {
            Map<String, Object> fault = candidateFaults.get(i);
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("faultId", fault.get("faultId"));
            row.put("faultName", fault.get("faultName"));
            row.put("severity", fault.get("severity"));
            row.put("score", fault.get("score"));
            row.put("matchedSymptoms", fault.get("matchedSymptoms"));
            row.put("causes", fault.get("causes"));
            row.put("solutions", fault.get("solutions"));
            rows.add(row);
        }
        return rows;
    }

    private Map<String, Object> buildDisabledResult(String message) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", false);
        result.put("status", "disabled");
        result.put("provider", properties.getProvider());
        result.put("model", properties.getModel());
        result.put("generatedAt", formatNow());
        result.put("summary", message);
        result.put("probableFault", "");
        result.put("confidence", "0.00");
        result.put("riskLevel", "中");
        result.put("graphConsistency", "未启用");
        result.put("maintenanceWindow", "请以知识图谱结果为准");
        result.put("reasoning", message);
        result.put("recommendedActions", Collections.emptyList());
        result.put("additionalChecks", Collections.emptyList());
        result.put("safetyNotes", Collections.emptyList());
        return result;
    }

    private Map<String, Object> buildFallbackResult(String message) {
        Map<String, Object> result = buildDisabledResult(message);
        result.put("enabled", true);
        result.put("status", "fallback");
        result.put("graphConsistency", "已回退为知识图谱结果");
        return result;
    }

    private Map<String, Object> message(String role, String content) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("role", role);
        row.put("content", content);
        return row;
    }

    private boolean requiresApiKey() {
        return !"ollama".equalsIgnoreCase(properties.getProvider());
    }

    private String resolveChatCompletionsUrl() {
        String baseUrl = defaultText(properties.getBaseUrl(), "https://api.deepseek.com");
        if (baseUrl.endsWith("/chat/completions")) {
            return baseUrl;
        }
        if (baseUrl.endsWith("/")) {
            return baseUrl + "chat/completions";
        }
        return baseUrl + "/chat/completions";
    }

    private String resolveOllamaUrl() {
        String baseUrl = defaultText(properties.getBaseUrl(), "http://localhost:11434");
        if (baseUrl.endsWith("/api/generate")) {
            return baseUrl;
        }
        if (baseUrl.endsWith("/")) {
            return baseUrl + "api/generate";
        }
        return baseUrl + "/api/generate";
    }

    private List<String> listValue(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return Collections.emptyList();
        }
        if (node.isArray()) {
            List<String> values = new ArrayList<String>();
            for (JsonNode item : node) {
                String value = item == null ? "" : item.asText("");
                if (!isBlank(value)) {
                    values.add(value.trim());
                }
            }
            return values;
        }
        String text = node.asText("");
        if (isBlank(text)) {
            return Collections.emptyList();
        }
        return Arrays.asList(text.split("[;；\\n]+"));
    }

    private String textValue(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return fallback;
        }
        String text = value.asText("");
        return isBlank(text) ? fallback : text.trim();
    }

    private String numberText(JsonNode node, String fallback) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return fallback;
        }
        if (node.isNumber()) {
            return String.format(Locale.ROOT, "%.2f", node.asDouble());
        }
        String text = node.asText("");
        return isBlank(text) ? fallback : text.trim();
    }

    private String formatNow() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().length() == 0;
    }
}
