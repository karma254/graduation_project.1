package cn.tycoding.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 大模型增强诊断服务。
 *
 * 本次重构的核心目标是：
 * 1. 让大模型真正看到用户上传的图片，解决“伪多模态”问题；
 * 2. 以视觉事实为最高优先级，允许模型纠正上游传统 CV 的漏检或误检；
 * 3. 保持现有前端 enhancedDiagnosis 的主要展示字段继续可用，避免大范围联动修改。
 */
@Service
public class LlmEnhancedDiagnosisService {

    private static final Logger log = LoggerFactory.getLogger(LlmEnhancedDiagnosisService.class);

    /**
     * 用于清洗模型可能返回的 ```json ... ``` 包裹内容。
     */
    private static final Pattern MARKDOWN_FENCE_PATTERN =
            Pattern.compile("(?is)^\\s*```(?:json)?\\s*|\\s*```\\s*$");

    /**
     * 用于从返回文本中提取第一个完整 JSON 对象，避免模型前后带解释性废话导致反序列化失败。
     */
    private static final Pattern JSON_OBJECT_PATTERN =
            Pattern.compile("(?s)\\{.*\\}");

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${qwen.enabled:false}")
    private boolean qwenEnabled;

    @Value("${qwen.endpoint:https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions}")
    private String qwenEndpoint;

    @Value("${qwen.model:qwen-vl-plus}")
    private String qwenModel;

    @Value("${qwen.api-key:}")
    private String qwenApiKey;

    public LlmEnhancedDiagnosisService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.restTemplate = new RestTemplate();
    }

    /**
     * 核心增强方法。
     *
     * @param originalResult 原始图像检测与知识图谱结果
     * @param userRemark 用户现场备注
     * @param imageFile 用户上传的原始图片
     * @return 兼容前端展示的增强诊断对象
     */
    public Map<String, Object> enhance(Map<String, Object> originalResult,
                                       String userRemark,
                                       MultipartFile imageFile) {
        if (!qwenEnabled) {
            return buildDisabledResult("未启用视觉大模型增强诊断");
        }

        if (qwenApiKey == null || qwenApiKey.trim().isEmpty()) {
            return buildFallbackResult("未配置通义千问视觉模型 API Key，请检查 qwen.api-key");
        }

        if (imageFile == null || imageFile.isEmpty()) {
            return buildFallbackResult("未收到可用于视觉诊断的图片文件");
        }

        try {
            String base64Image = encodeImageToBase64(imageFile);
            String mimeType = normalizeMimeType(imageFile.getContentType(), imageFile.getOriginalFilename());
            String requestBody = buildRequestBody(originalResult, userRemark, base64Image, mimeType);
            String responseBody = executeQwenRequest(requestBody);
            VisionDiagnosisResult visionResult = parseVisionResponse(responseBody);
            return buildEnhancedResponse(visionResult, originalResult);
        } catch (Exception e) {
            log.error("Qwen-VL 视觉增强诊断失败", e);
            return buildFallbackResult(buildFriendlyFailureMessage(e));
        }
    }

    /**
     * 将上传图片转为 Base64，供 OpenAI 兼容格式的 image_url(data URI) 使用。
     */
    private String encodeImageToBase64(MultipartFile imageFile) throws IOException {
        return Base64.getEncoder().encodeToString(imageFile.getBytes());
    }

    /**
     * 根据 Content-Type 和文件后缀推断 MIME，保证 data URI 可被多模态模型正确识别。
     */
    private String normalizeMimeType(String contentType, String fileName) {
        if (contentType != null && contentType.trim().length() > 0) {
            return contentType.trim();
        }
        if (fileName != null) {
            String lower = fileName.toLowerCase();
            if (lower.endsWith(".png")) {
                return "image/png";
            }
            if (lower.endsWith(".webp")) {
                return "image/webp";
            }
        }
        return "image/jpeg";
    }

    /**
     * 构建通义千问兼容 OpenAI 标准的多模态请求体。
     *
     * 这里最关键的是 user message 的 content 必须同时包含：
     * 1. text：系统上下文、CV 结果、知识图谱结果、用户备注
     * 2. image_url：真实上传图片的 Base64 data URI
     */
    private String buildRequestBody(Map<String, Object> originalResult,
                                    String userRemark,
                                    String base64Image,
                                    String mimeType) throws IOException {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("model", qwenModel);
        payload.put("temperature", 0.1d);
        payload.put("max_tokens", 1200);

        List<Map<String, Object>> messages = new ArrayList<Map<String, Object>>();
        messages.add(buildSystemMessage());
        messages.add(buildUserMessage(originalResult, userRemark, base64Image, mimeType));
        payload.put("messages", messages);

        return objectMapper.writeValueAsString(payload);
    }

    /**
     * System Prompt 是这次重构的“灵魂”。
     *
     * 强调三点：
     * 1. 角色：工业设备视觉与故障诊断专家
     * 2. 原则：视觉事实优先，高于上游 CV 文本结论
     * 3. 输出：严格纯 JSON，禁止 Markdown
     */
    private Map<String, Object> buildSystemMessage() {
        Map<String, Object> systemMessage = new LinkedHashMap<String, Object>();
        systemMessage.put("role", "system");
        systemMessage.put("content",
                "你是资深工业设备视觉与故障诊断专家。"
                        + "你必须以传入图片的实际视觉内容为最高准则。"
                        + "如果图片内容与上游 CV 检测结果 originalImageAnomalyResult 冲突，"
                        + "例如上游 CV 判定正常，但图片中明显可见磨损、裂纹、渗漏、剥落、烧蚀、腐蚀或结构损伤，"
                        + "你必须纠正 CV 结果，并在诊断中明确指出冲突原因。"
                        + "你需要结合设备类型、知识图谱背景结果和用户备注进行综合推理，"
                        + "但不能盲从它们，图片视觉事实优先。"
                        + "请严格输出纯 JSON，不要输出任何 Markdown 标记、解释性前言或后记。"
                        + "输出字段固定为："
                        + "{\"isVisualAnomaly\":boolean,"
                        + "\"visualDefectDescription\":\"string\","
                        + "\"cvCorrection\":\"string|null\","
                        + "\"comprehensiveDiagnosis\":\"string\","
                        + "\"maintenanceAdvice\":[\"string\"],"
                        + "\"safetyNotes\":[\"string\"],"
                        + "\"partsTools\":[\"string\"]}"
                        + "其中 safetyNotes 请输出与本次故障检修直接相关的安全注意事项，"
                        + "partsTools 请输出建议使用的备件、耗材或检修工具；如果图片与上下文不足以支持明确推荐，也要给出保守且通用的工业检修建议。");
        return systemMessage;
    }

    private Map<String, Object> buildUserMessage(Map<String, Object> originalResult,
                                                 String userRemark,
                                                 String base64Image,
                                                 String mimeType) throws IOException {
        Map<String, Object> userMessage = new LinkedHashMap<String, Object>();
        userMessage.put("role", "user");

        List<Map<String, Object>> content = new ArrayList<Map<String, Object>>();
        content.add(textContent(buildUserContext(originalResult, userRemark)));
        content.add(imageContent("data:" + mimeType + ";base64," + base64Image));
        userMessage.put("content", content);
        return userMessage;
    }

    /**
     * 将上游结果序列化成结构化文本上下文，供视觉模型做“看图 + 结合背景”的综合判断。
     */
    private String buildUserContext(Map<String, Object> originalResult, String userRemark) throws IOException {
        Map<String, Object> context = new LinkedHashMap<String, Object>();
        context.put("deviceCode", originalResult.get("deviceCode"));
        context.put("deviceName", originalResult.get("deviceName"));
        context.put("anomalyType", originalResult.get("anomalyType"));
        context.put("confidence", originalResult.get("confidence"));
        context.put("imageValid", originalResult.get("imageValid"));
        context.put("deviceValidation", originalResult.get("deviceValidation"));
        context.put("metrics", originalResult.get("metrics"));
        context.put("issues", originalResult.get("issues"));
        context.put("diagnosis", originalResult.get("diagnosis"));
        context.put("userRemark", userRemark);

        return "请你先观察图片，再结合以下上游诊断上下文进行综合判断。\n"
                + "若视觉上发现与传统 CV 结论冲突，请优先采信视觉事实并指出纠正原因。\n"
                + objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context);
    }

    private Map<String, Object> textContent(String text) {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("type", "text");
        item.put("text", text);
        return item;
    }

    private Map<String, Object> imageContent(String dataUrl) {
        Map<String, Object> imageUrl = new LinkedHashMap<String, Object>();
        imageUrl.put("url", dataUrl);

        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("type", "image_url");
        item.put("image_url", imageUrl);
        return item;
    }

    /**
     * 执行 HTTP 请求。
     *
     * 这里故意不用沉重的官方 SDK，只用轻量的 RestTemplate。
     * 如果 HTTP 非 200，直接抛出受控异常，交给上层降级处理。
     */
    private String executeQwenRequest(String requestBody) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + qwenApiKey);
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

            org.springframework.http.HttpEntity<String> requestEntity =
                    new org.springframework.http.HttpEntity<String>(requestBody, headers);

            org.springframework.http.ResponseEntity<String> response = restTemplate.postForEntity(
                    qwenEndpoint,
                    requestEntity,
                    String.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("Qwen-VL HTTP 状态异常: " + response.getStatusCodeValue());
            }

            String body = response.getBody();
            if (body == null || body.trim().isEmpty()) {
                throw new IllegalStateException("Qwen-VL 返回空响应");
            }
            return body;
        } catch (HttpStatusCodeException e) {
            String responseBody = emptyToNull(e.getResponseBodyAsString());
            String detail = responseBody == null ? e.getStatusText() : responseBody;
            throw new IllegalStateException("Qwen-VL HTTP " + e.getRawStatusCode() + ": " + truncate(detail, 300), e);
        } catch (Exception e) {
            throw new IllegalStateException("Qwen-VL 调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析通义千问响应。
     *
     * 模型返回内容经常出现以下问题：
     * 1. 外层是标准 OpenAI 兼容 JSON
     * 2. message.content 里又包了一层 ```json ... ```
     * 3. 前后可能多出说明文字
     *
     * 所以这里必须先“取 content”，再“正则清洗”，最后再反序列化。
     */
    private VisionDiagnosisResult parseVisionResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.asText().trim().length() == 0) {
            throw new IllegalStateException("Qwen-VL 返回内容为空");
        }

        String cleanedJson = cleanModelJson(contentNode.asText());
        JsonNode content = objectMapper.readTree(cleanedJson.getBytes(StandardCharsets.UTF_8));

        VisionDiagnosisResult result = new VisionDiagnosisResult();
        result.setIsVisualAnomaly(content.path("isVisualAnomaly").isMissingNode() ? null : content.path("isVisualAnomaly").asBoolean());
        result.setVisualDefectDescription(textValue(content, "visualDefectDescription"));
        result.setCvCorrection(textValue(content, "cvCorrection"));
        result.setComprehensiveDiagnosis(textValue(content, "comprehensiveDiagnosis"));
        result.setMaintenanceAdvice(flexibleStringList(content.path("maintenanceAdvice")));
        result.setSafetyNotes(flexibleStringList(content.path("safetyNotes")));
        result.setPartsTools(flexibleStringList(content.path("partsTools")));
        return result;
    }

    /**
     * 使用正则表达式清洗模型输出，去掉 Markdown 包裹和前后废话。
     */
    private String cleanModelJson(String rawContent) {
        String cleaned = rawContent == null ? "" : rawContent.trim();
        cleaned = MARKDOWN_FENCE_PATTERN.matcher(cleaned).replaceAll("").trim();

        Matcher matcher = JSON_OBJECT_PATTERN.matcher(cleaned);
        if (matcher.find()) {
            cleaned = matcher.group();
        }

        if (cleaned.length() == 0) {
            throw new IllegalStateException("模型输出无法清洗为有效 JSON");
        }
        return cleaned;
    }

    /**
     * 兼容模型把数组字段错误返回成单个字符串的情况。
     *
     * 例如模型可能返回：
     * "partsTools": "建议备件：同型号轴承；工具：扳手、拉拔器、润滑脂枪"
     *
     * 这里会自动按常见分隔符拆分，避免直接反序列化失败导致整次增强降级。
     */
    private List<String> flexibleStringList(JsonNode node) {
        List<String> values = new ArrayList<String>();
        if (node == null || node.isMissingNode() || node.isNull()) {
            return values;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                String value = item == null ? "" : item.asText();
                addSplitValues(values, value);
            }
            return values;
        }
        addSplitValues(values, node.asText());
        return values;
    }

    private void addSplitValues(List<String> values, String raw) {
        if (raw == null) {
            return;
        }
        String text = raw.trim();
        if (text.length() == 0 || "null".equalsIgnoreCase(text) || "暂无".equals(text)) {
            return;
        }
        String normalized = text
                .replace("；", "\n")
                .replace("。", "\n")
                .replace("|", "\n");
        String[] parts = normalized.split("\\r?\\n");
        for (String part : parts) {
            String value = part == null ? "" : part.trim();
            if (value.length() > 0) {
                values.add(value);
            }
        }
    }

    private String textValue(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return text == null ? null : text.trim();
    }

    /**
     * 将视觉模型结果映射为现有前端兼容结构。
     *
     * 这里保留原页面已在使用的字段：
     * summary / verification / repairSteps / safetyNotes / extraChecks / partsTools
     * 同时附加新的视觉专属字段，便于后续扩展和论文展示。
     */
    private Map<String, Object> buildEnhancedResponse(VisionDiagnosisResult visionResult, Map<String, Object> originalResult) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", true);
        result.put("status", "success");
        result.put("model", qwenModel);
        result.put("generatedAt", formatNow());
        result.put("sourceConfidences", buildSourceConfidences(originalResult));

        result.put("isVisualAnomaly", visionResult.getIsVisualAnomaly());
        result.put("visualDefectDescription", defaultText(visionResult.getVisualDefectDescription(), "未见明显视觉缺陷"));
        result.put("cvCorrection", emptyToNull(visionResult.getCvCorrection()));
        result.put("comprehensiveDiagnosis", defaultText(visionResult.getComprehensiveDiagnosis(), "视觉诊断结果未返回"));
        result.put("maintenanceAdvice", safeList(visionResult.getMaintenanceAdvice()));

        result.put("summary", defaultText(visionResult.getComprehensiveDiagnosis(), "视觉诊断结果未返回"));
        result.put("verification", buildVerificationText(visionResult));
        result.put("repairSteps", safeList(visionResult.getMaintenanceAdvice()));
        result.put("safetyNotes", safeList(visionResult.getSafetyNotes()));
        result.put("extraChecks", buildExtraChecks(visionResult));
        result.put("partsTools", safeList(visionResult.getPartsTools()));
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildSourceConfidences(Map<String, Object> originalResult) {
        Map<String, Object> sourceConfidences = new LinkedHashMap<String, Object>();
        double cvConfidence = numberValue(originalResult == null ? null : originalResult.get("confidence"));

        double kgConfidence = 0.0d;
        if (originalResult != null && originalResult.get("diagnosis") instanceof Map) {
            Map<String, Object> diagnosis = (Map<String, Object>) originalResult.get("diagnosis");
            kgConfidence = numberValue(diagnosis.get("confidence"));
        }

        sourceConfidences.put("cvConfidence", cvConfidence);
        sourceConfidences.put("knowledgeGraphConfidence", kgConfidence);
        return sourceConfidences;
    }

    private String buildVerificationText(VisionDiagnosisResult visionResult) {
        String visual = defaultText(visionResult.getVisualDefectDescription(), "未见明显视觉缺陷");
        String correction = emptyToNull(visionResult.getCvCorrection());
        if (correction == null) {
            return "视觉判读结果：" + visual;
        }
        return "视觉判读结果：" + visual + "；CV纠正说明：" + correction;
    }

    private List<String> buildExtraChecks(VisionDiagnosisResult visionResult) {
        List<String> checks = new ArrayList<String>();
        String correction = emptyToNull(visionResult.getCvCorrection());
        if (correction != null) {
            checks.add("已纠正上游CV结果：" + correction);
        }
        if (Boolean.TRUE.equals(visionResult.getIsVisualAnomaly())) {
            checks.add("建议结合振动、温升、电流或润滑数据进行交叉验证");
            checks.add("建议补拍多角度近景照片，确认缺陷范围与严重程度");
        } else {
            checks.add("视觉上未见明显异常，建议结合传感器数据和人工复核确认");
        }
        return checks;
    }

    private Map<String, Object> buildDisabledResult(String message) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", false);
        result.put("status", "disabled");
        result.put("model", qwenModel);
        result.put("generatedAt", formatNow());
        result.put("sourceConfidences", Collections.emptyMap());
        result.put("isVisualAnomaly", null);
        result.put("visualDefectDescription", "视觉诊断未执行");
        result.put("cvCorrection", null);
        result.put("comprehensiveDiagnosis", message);
        result.put("maintenanceAdvice", Collections.emptyList());
        result.put("summary", message);
        result.put("verification", "视觉增强模块未启用");
        result.put("repairSteps", Collections.emptyList());
        result.put("safetyNotes", Collections.emptyList());
        result.put("extraChecks", Collections.emptyList());
        result.put("partsTools", Collections.emptyList());
        return result;
    }

    /**
     * 降级兜底对象。
     *
     * 无论是超时、HTTP 错误、还是 JSON 解析失败，都不能把异常抛给上层导致接口 500。
     */
    private Map<String, Object> buildFallbackResult(String diagnosisText) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", true);
        result.put("status", "fallback");
        result.put("model", qwenModel);
        result.put("generatedAt", formatNow());
        result.put("sourceConfidences", Collections.emptyMap());
        result.put("isVisualAnomaly", null);
        result.put("visualDefectDescription", "视觉诊断服务暂不可用");
        result.put("cvCorrection", null);
        result.put("comprehensiveDiagnosis", diagnosisText);
        result.put("maintenanceAdvice", Collections.singletonList("请优先参考传统CV和知识图谱结果，并结合人工复核"));

        result.put("summary", diagnosisText);
        result.put("verification", "视觉诊断服务暂不可用，请参考传统CV检测结果");
        result.put("repairSteps", Collections.singletonList("请优先参考传统CV和知识图谱结果，并结合人工复核"));
        result.put("safetyNotes", Collections.emptyList());
        result.put("extraChecks", Collections.singletonList("建议稍后重试视觉增强诊断"));
        result.put("partsTools", Collections.emptyList());
        return result;
    }

    private String buildFriendlyFailureMessage(Exception exception) {
        String message = exception == null ? "" : defaultText(exception.getMessage(), "");
        if (message.contains("HTTP 401") || message.contains("HTTP 403")) {
            return "通义千问视觉模型调用被拒绝（401/403），请检查 API Key、模型权限或账户状态";
        }
        if (message.contains("HTTP 429")) {
            return "通义千问视觉模型调用过于频繁（429），请稍后重试";
        }
        if (message.contains("HTTP 400")) {
            return "通义千问视觉模型请求参数无效（400），请检查模型名或请求格式";
        }
        if (message.contains("timed out") || message.contains("Read timed out") || message.contains("connect timed out")) {
            return "通义千问视觉模型请求超时，请检查网络连通性后重试";
        }
        return "视觉诊断服务暂不可用，请参考传统CV检测结果";
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }
    private List<String> safeList(List<String> values) {
        if (values == null) {
            return Collections.emptyList();
        }
        List<String> safe = new ArrayList<String>();
        for (String value : values) {
            if (value != null && value.trim().length() > 0) {
                safe.add(value.trim());
            }
        }
        return safe;
    }

    private double numberValue(Object value) {
        if (value == null) {
            return 0.0d;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (Exception e) {
            return 0.0d;
        }
    }

    private String defaultText(String value, String fallback) {
        if (value == null || value.trim().length() == 0) {
            return fallback;
        }
        return value.trim();
    }

    private String emptyToNull(String value) {
        if (value == null || value.trim().length() == 0 || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }

    private String formatNow() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    /**
     * 模型输出 DTO。
     *
     * 字段名与 Prompt 中要求的 JSON 结构保持一致，便于直接反序列化。
     */
    public static class VisionDiagnosisResult {
        private Boolean isVisualAnomaly;
        private String visualDefectDescription;
        private String cvCorrection;
        private String comprehensiveDiagnosis;
        private List<String> maintenanceAdvice;
        private List<String> safetyNotes;
        private List<String> partsTools;

        public Boolean getIsVisualAnomaly() {
            return isVisualAnomaly;
        }

        public void setIsVisualAnomaly(Boolean isVisualAnomaly) {
            this.isVisualAnomaly = isVisualAnomaly;
        }

        public String getVisualDefectDescription() {
            return visualDefectDescription;
        }

        public void setVisualDefectDescription(String visualDefectDescription) {
            this.visualDefectDescription = visualDefectDescription;
        }

        public String getCvCorrection() {
            return cvCorrection;
        }

        public void setCvCorrection(String cvCorrection) {
            this.cvCorrection = cvCorrection;
        }

        public String getComprehensiveDiagnosis() {
            return comprehensiveDiagnosis;
        }

        public void setComprehensiveDiagnosis(String comprehensiveDiagnosis) {
            this.comprehensiveDiagnosis = comprehensiveDiagnosis;
        }

        public List<String> getMaintenanceAdvice() {
            return maintenanceAdvice;
        }

        public void setMaintenanceAdvice(List<String> maintenanceAdvice) {
            this.maintenanceAdvice = maintenanceAdvice;
        }

        public List<String> getSafetyNotes() {
            return safetyNotes;
        }

        public void setSafetyNotes(List<String> safetyNotes) {
            this.safetyNotes = safetyNotes;
        }

        public List<String> getPartsTools() {
            return partsTools;
        }

        public void setPartsTools(List<String> partsTools) {
            this.partsTools = partsTools;
        }
    }
}
