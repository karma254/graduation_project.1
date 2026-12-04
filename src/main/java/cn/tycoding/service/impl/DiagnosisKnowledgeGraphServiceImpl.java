package cn.tycoding.service.impl;

import cn.tycoding.service.DiagnosisKnowledgeGraphService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DiagnosisKnowledgeGraphServiceImpl implements DiagnosisKnowledgeGraphService {

    private static final Logger log = LoggerFactory.getLogger(DiagnosisKnowledgeGraphServiceImpl.class);

    private final Neo4jClient neo4jClient;

    public DiagnosisKnowledgeGraphServiceImpl(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public List<String> extractSymptoms(String anomalyType) {
        String normalized = normalize(anomalyType);
        if (containsAny(normalized, "crack", "裂纹", "开裂", "断裂")) {
            return Arrays.asList("表面裂纹", "裂纹延伸", "应力集中痕迹");
        }
        if (containsAny(normalized, "bearing", "轴承", "磨损", "偏磨", "外圈", "保持架")) {
            return Arrays.asList("轴承异响", "异常振动", "局部过热", "偏磨痕迹");
        }
        if (containsAny(normalized, "surface", "defect", "表面缺陷", "划伤", "剥落", "渗漏")) {
            return Arrays.asList("轴承异响", "异常振动", "局部过热", "偏磨痕迹");
        }
        if (containsAny(normalized, "deformation", "structural", "结构变形", "偏移", "倾斜", "松动")) {
            return Arrays.asList("结构偏移", "周期性振动", "异常振动");
        }
        if (containsAny(normalized, "bright", "over_bright", "过亮区域", "热点", "过热")) {
            return Arrays.asList("局部过热", "温度过高", "轴承座变色");
        }
        if (containsAny(normalized, "color", "颜色异常", "color_shift", "变色", "锈蚀", "污染")) {
            return Arrays.asList("轴承座变色", "润滑脂发黑", "油液泄漏");
        }
        if (containsAny(normalized, "temperature", "temp", "温度")) {
            return Arrays.asList("温度过高", "局部过热", "温度持续升高");
        }
        if (containsAny(normalized, "pressure", "press", "压力")) {
            return Arrays.asList("压力过高", "压力过低", "压力波动");
        }
        if (containsAny(normalized, "vibration", "vib", "振动")) {
            return Arrays.asList("异常振动", "高频振动", "周期性振动");
        }
        if (containsAny(normalized, "current", "amp", "电流")) {
            return Arrays.asList("电流过大", "电流波动", "电机跳闸");
        }
        return Arrays.asList("设备参数异常");
    }

    @Override
    public List<Map<String, Object>> queryPossibleFaultsBySymptoms(List<String> symptoms, String deviceType) {
        List<String> safeSymptoms = symptoms == null ? Collections.emptyList() : symptoms;
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("symptoms", safeSymptoms);
        params.put("deviceType", normalize(deviceType));

        String cypher = "MATCH (f:Fault) "
                + "OPTIONAL MATCH (f)-[:MANIFESTS_AS]->(s:Symptom) "
                + "OPTIONAL MATCH (f)-[:CAUSED_BY]->(c:Cause) "
                + "OPTIONAL MATCH (f)-[:HAS_SOLUTION]->(sol:Solution) "
                + "OPTIONAL MATCH (d:Device)-[:HAS_FAULT]->(f) "
                + "WITH f, "
                + "collect(DISTINCT coalesce(s.symptomName, '')) AS symptomNames, "
                + "collect(DISTINCT CASE WHEN c IS NULL THEN null ELSE {causeId: c.causeId, causeName: c.causeName, probability: c.probability, description: c.description} END) AS causeRows, "
                + "collect(DISTINCT CASE WHEN sol IS NULL THEN null ELSE {solutionId: sol.solutionId, solutionName: sol.solutionName, steps: sol.steps, tools: sol.tools, effectiveness: sol.effectiveness, description: sol.description} END) AS solutionRows, "
                + "collect(DISTINCT coalesce(d.deviceType, '')) AS deviceTypes, "
                + "collect(DISTINCT CASE WHEN d IS NULL THEN null ELSE {deviceId: d.deviceId, deviceName: d.deviceName, deviceType: d.deviceType, model: d.model, workshop: d.workshop, status: d.status, description: d.description} END) AS deviceRows "
                + "WITH f, symptomNames, causeRows, solutionRows, deviceTypes, deviceRows, "
                + "size([symptom IN $symptoms WHERE any(name IN symptomNames WHERE toLower(name) CONTAINS toLower(symptom))]) AS symptomScore, "
                + "CASE WHEN $deviceType IS NULL OR trim($deviceType) = '' THEN 0 ELSE size([type IN deviceTypes WHERE toLower(type) CONTAINS toLower($deviceType)]) END AS deviceScore "
                + "WHERE symptomScore > 0 OR deviceScore > 0 "
                + "RETURN f.faultId AS faultId, f.faultName AS faultName, f.severity AS severity, f.description AS description, "
                + "symptomNames, causeRows, solutionRows, deviceRows, "
                + "(symptomScore * 10 + deviceScore * 7 + CASE f.severity WHEN '严重' THEN 9 WHEN '中度' THEN 6 WHEN '轻微' THEN 3 ELSE 0 END) AS score "
                + "ORDER BY score DESC, faultId ASC";

        boolean crackQuery = safeSymptoms.stream().anyMatch(this::isCrackText);
        List<Map<String, Object>> results = fetchRows(cypher, params).stream()
                .map(row -> toFaultResult(row, safeSymptoms, deviceType))
                .filter(row -> !crackQuery || isCrackFault(row))
                .sorted((left, right) -> Double.compare(scoreOf(right), scoreOf(left)))
                .collect(Collectors.toCollection(ArrayList::new));
        log.debug("Diagnosis KG query by symptoms finished, symptoms={}, deviceType={}, results={}",
                safeSymptoms, deviceType, results.size());
        return results;
    }

    @Override
    public Map<String, Object> queryFaultDetails(String faultId) {
        Map<String, Object> params = Collections.singletonMap("faultId", faultId);
        String cypher = "MATCH (f:Fault {faultId: $faultId}) "
                + "OPTIONAL MATCH (f)-[:MANIFESTS_AS]->(s:Symptom) "
                + "OPTIONAL MATCH (f)-[:CAUSED_BY]->(c:Cause) "
                + "OPTIONAL MATCH (f)-[:HAS_SOLUTION]->(sol:Solution) "
                + "OPTIONAL MATCH (d:Device)-[:HAS_FAULT]->(f) "
                + "RETURN f.faultId AS faultId, f.faultName AS faultName, f.severity AS severity, f.description AS description, "
                + "collect(DISTINCT coalesce(s.symptomName, '')) AS symptomNames, "
                + "collect(DISTINCT CASE WHEN c IS NULL THEN null ELSE {causeId: c.causeId, causeName: c.causeName, probability: c.probability, description: c.description} END) AS causeRows, "
                + "collect(DISTINCT CASE WHEN sol IS NULL THEN null ELSE {solutionId: sol.solutionId, solutionName: sol.solutionName, steps: sol.steps, tools: sol.tools, effectiveness: sol.effectiveness, description: sol.description} END) AS solutionRows, "
                + "collect(DISTINCT CASE WHEN d IS NULL THEN null ELSE {deviceId: d.deviceId, deviceName: d.deviceName, deviceType: d.deviceType, model: d.model, workshop: d.workshop, status: d.status, description: d.description} END) AS deviceRows";

        List<Map<String, Object>> rows = fetchRows(cypher, params);
        if (rows.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, Object> row = rows.get(0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("faultId", row.get("faultId"));
        result.put("faultName", row.get("faultName"));
        result.put("severity", row.get("severity"));
        result.put("description", row.get("description"));
        result.put("symptoms", cleanStrings(row.get("symptomNames")));
        result.put("causes", cleanList(row.get("causeRows")));
        result.put("solutions", cleanList(row.get("solutionRows")));
        result.put("relatedDevices", cleanList(row.get("deviceRows")));
        result.put("subgraph", buildSubgraph(row));
        return result;
    }

    @Override
    public List<Map<String, Object>> queryCommonFaultsByDeviceType(String deviceType) {
        return queryPossibleFaultsBySymptoms(Collections.emptyList(), deviceType);
    }

    private List<Map<String, Object>> fetchRows(String cypher, Map<String, Object> params) {
        try {
            return new ArrayList<>(neo4jClient.query(cypher).bindAll(params).fetch().all());
        } catch (Exception e) {
            log.warn("Neo4j diagnosis query failed, params={}", params, e);
            return Collections.emptyList();
        }
    }

    private Map<String, Object> toFaultResult(Map<String, Object> row, List<String> querySymptoms, String deviceType) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("faultId", row.get("faultId"));
        result.put("faultName", row.get("faultName"));
        result.put("severity", row.get("severity"));
        result.put("description", row.get("description"));

        List<String> matchedSymptoms = matchSymptoms(row.get("symptomNames"), querySymptoms);
        List<Map<String, Object>> causes = cleanList(row.get("causeRows"));
        List<Map<String, Object>> solutions = cleanList(row.get("solutionRows"));
        List<Map<String, Object>> relatedDevices = cleanList(row.get("deviceRows"));

        double score = scoreOf(row) + faultSpecificBoost(text(row.get("faultName")), querySymptoms, matchedSymptoms);
        result.put("score", score);
        result.put("matchedSymptoms", matchedSymptoms);
        result.put("matchedSymptomCount", matchedSymptoms.size());
        result.put("causes", causes);
        result.put("solutions", solutions);
        result.put("relatedDevices", relatedDevices);
        result.put("knowledgeEvidence", buildKnowledgeEvidence(querySymptoms, matchedSymptoms, causes, relatedDevices, deviceType));
        result.put("reasoningPath", buildReasoningPath(row, matchedSymptoms, causes, solutions, deviceType));
        result.put("inspectionItems", buildInspectionItems(text(row.get("faultName")), matchedSymptoms, causes));
        result.put("subgraph", buildSubgraph(row));
        result.put("graphView", buildGraphView(row, matchedSymptoms, causes, solutions, relatedDevices));
        return result;
    }

    private double faultSpecificBoost(String faultName, List<String> querySymptoms, List<String> matchedSymptoms) {
        boolean crackHint = querySymptoms.stream().anyMatch(this::isCrackText)
                || matchedSymptoms.stream().anyMatch(this::isCrackText);
        if (crackHint) {
            if (isCrackText(faultName)) {
                return 20d;
            }
            return -20d;
        }
        return 0d;
    }

    private boolean isCrackFault(Map<String, Object> row) {
        return isCrackText(text(row.get("faultName"))) || isCrackText(text(row.get("description")));
    }

    private boolean isCrackText(String text) {
        return containsAny(text, "裂纹", "开裂", "断裂");
    }

    private Map<String, Object> buildKnowledgeEvidence(List<String> querySymptoms,
                                                       List<String> matchedSymptoms,
                                                       List<Map<String, Object>> causes,
                                                       List<Map<String, Object>> relatedDevices,
                                                       String deviceType) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("inputSymptoms", querySymptoms == null ? Collections.emptyList() : querySymptoms);
        evidence.put("matchedSymptoms", matchedSymptoms);
        evidence.put("topCauses", pickNames(causes, "causeName", 3));
        evidence.put("relatedDeviceTypes", pickNames(relatedDevices, "deviceType", 3));
        evidence.put("targetDeviceType", deviceType);
        return evidence;
    }

    private List<Map<String, Object>> buildReasoningPath(Map<String, Object> row,
                                                         List<String> matchedSymptoms,
                                                         List<Map<String, Object>> causes,
                                                         List<Map<String, Object>> solutions,
                                                         String deviceType) {
        List<Map<String, Object>> path = new ArrayList<>();
        path.add(pathNode("设备类型", text(deviceType, "通用设备"),
                "当前诊断优先在该设备类型及其关联故障范围内进行匹配"));
        path.add(pathNode("症状证据",
                matchedSymptoms.isEmpty() ? "未直接命中症状节点" : String.join("、", matchedSymptoms),
                matchedSymptoms.isEmpty() ? "当前结果主要依赖设备类型与通用故障知识" : "这些症状与知识图谱中的故障症状节点发生了命中"));
        path.add(pathNode("候选故障", text(row.get("faultName")), text(row.get("description"))));
        path.add(pathNode("可能根因", joinNames(causes, "causeName", 3),
                "根据故障与根因节点的因果关系筛选优先检查项"));
        path.add(pathNode("推荐处置", joinNames(solutions, "solutionName", 3),
                "根据故障关联的维修方案生成优先处理建议"));
        return path;
    }

    private List<String> buildInspectionItems(String faultName, List<String> matchedSymptoms, List<Map<String, Object>> causes) {
        List<String> items = new ArrayList<>();
        if (isCrackText(faultName)) {
            items.add("重点复核裂纹走向、长度和是否继续扩展");
            items.add("检查裂纹起始端是否存在应力集中、尖角或焊接缺陷");
            items.add("结合渗透探伤或磁粉探伤确认裂纹深度");
        }
        if (containsText(matchedSymptoms, "局部过热") || containsText(matchedSymptoms, "温度过高")) {
            items.add("检查裂纹附近是否伴随局部温升或摩擦热点");
        }
        if (containsText(matchedSymptoms, "偏磨痕迹") || containsText(matchedSymptoms, "结构偏移")) {
            items.add("复核联轴器、轴承座和底座对中状态");
        }
        if (containsText(matchedSymptoms, "轴承异响") || containsText(matchedSymptoms, "金属摩擦声")) {
            items.add("检查滚动体、保持架和滚道表面是否损伤");
        }
        if (containsCause(causes, "污染颗粒进入")) {
            items.add("清理腔体并检查密封是否失效");
        }
        if (items.isEmpty()) {
            items.add("检查关键连接、异常区域边界和受力集中部位");
        }
        return items;
    }

    private Map<String, Object> buildSubgraph(Map<String, Object> row) {
        Map<String, Object> subgraph = new LinkedHashMap<>();
        subgraph.put("fault", buildFaultNode(row));
        subgraph.put("causes", cleanList(row.get("causeRows")));
        subgraph.put("solutions", cleanList(row.get("solutionRows")));
        subgraph.put("relatedDevices", cleanList(row.get("deviceRows")));
        subgraph.put("symptoms", cleanStrings(row.get("symptomNames")));
        return subgraph;
    }

    private Map<String, Object> buildGraphView(Map<String, Object> row,
                                               List<String> matchedSymptoms,
                                               List<Map<String, Object>> causes,
                                               List<Map<String, Object>> solutions,
                                               List<Map<String, Object>> relatedDevices) {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> links = new ArrayList<>();

        String faultId = text(row.get("faultId"));
        String faultName = text(row.get("faultName"));
        String faultNodeId = "fault:" + faultId;
        if (!faultName.isEmpty()) {
            nodes.add(graphNode(faultNodeId, faultName, 0, text(row.get("description"))));
        }

        for (Map<String, Object> device : relatedDevices) {
            String deviceId = text(device.get("deviceId"));
            String deviceName = text(device.get("deviceName"));
            if (deviceName.isEmpty()) {
                continue;
            }
            String nodeId = "device:" + deviceId;
            nodes.add(graphNode(nodeId, deviceName, 1, text(device.get("description"))));
            links.add(graphLink(nodeId, faultNodeId, "存在故障"));
        }

        List<String> symptomNames = cleanStrings(row.get("symptomNames"));
        for (int i = 0; i < symptomNames.size(); i++) {
            String symptomName = symptomNames.get(i);
            String nodeId = "symptom:" + i + ":" + symptomName;
            String description = matchedSymptoms.contains(symptomName) ? "图像诊断已命中该症状节点" : "该症状与当前故障在知识图谱中相关联";
            nodes.add(graphNode(nodeId, symptomName, 4, description));
            links.add(graphLink(nodeId, faultNodeId, "表现症状"));
        }

        for (Map<String, Object> cause : causes) {
            String causeId = text(cause.get("causeId"));
            String causeName = text(cause.get("causeName"));
            if (causeName.isEmpty()) {
                continue;
            }
            String nodeId = "cause:" + causeId;
            nodes.add(graphNode(nodeId, causeName, 2, text(cause.get("description"))));
            links.add(graphLink(nodeId, faultNodeId, "可能原因"));
        }

        for (Map<String, Object> solution : solutions) {
            String solutionId = text(solution.get("solutionId"));
            String solutionName = text(solution.get("solutionName"));
            if (solutionName.isEmpty()) {
                continue;
            }
            String nodeId = "solution:" + solutionId;
            nodes.add(graphNode(nodeId, solutionName, 3, text(solution.get("description"))));
            links.add(graphLink(faultNodeId, nodeId, "处理方案"));
        }

        Map<String, Object> graphView = new LinkedHashMap<>();
        graphView.put("nodes", deduplicateGraphNodes(nodes));
        graphView.put("links", deduplicateGraphLinks(links));
        return graphView;
    }

    private Map<String, Object> buildFaultNode(Map<String, Object> row) {
        Map<String, Object> fault = new LinkedHashMap<>();
        fault.put("faultId", row.get("faultId"));
        fault.put("faultName", row.get("faultName"));
        fault.put("severity", row.get("severity"));
        fault.put("description", row.get("description"));
        return fault;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> cleanList(Object value) {
        List<Map<String, Object>> results = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item instanceof Map) {
                    results.add(new LinkedHashMap<>((Map<String, Object>) item));
                }
            }
        }
        return results;
    }

    private List<String> cleanStrings(Object value) {
        List<String> results = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    results.add(String.valueOf(item).trim());
                }
            }
        }
        return results;
    }

    private List<String> matchSymptoms(Object symptomNames, List<String> querySymptoms) {
        List<String> storedSymptoms = cleanStrings(symptomNames);
        if (querySymptoms == null || querySymptoms.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> matched = new ArrayList<>();
        for (String querySymptom : querySymptoms) {
            String normalizedQuery = normalize(querySymptom);
            for (String storedSymptom : storedSymptoms) {
                String normalizedStored = normalize(storedSymptom);
                if (normalizedStored.contains(normalizedQuery) || normalizedQuery.contains(normalizedStored)) {
                    matched.add(querySymptom);
                    break;
                }
            }
        }
        return matched;
    }

    private Map<String, Object> graphNode(String id, String name, int category, String description) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", id);
        node.put("name", name);
        node.put("category", category);
        node.put("description", description);
        return node;
    }

    private Map<String, Object> graphLink(String source, String target, String name) {
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("source", source);
        link.put("target", target);
        link.put("name", name);
        return link;
    }

    private List<Map<String, Object>> deduplicateGraphNodes(List<Map<String, Object>> nodes) {
        Map<String, Map<String, Object>> dedup = new LinkedHashMap<>();
        for (Map<String, Object> node : nodes) {
            String id = text(node.get("id"));
            if (!id.isEmpty()) {
                dedup.put(id, node);
            }
        }
        return new ArrayList<>(dedup.values());
    }

    private List<Map<String, Object>> deduplicateGraphLinks(List<Map<String, Object>> links) {
        Map<String, Map<String, Object>> dedup = new LinkedHashMap<>();
        for (Map<String, Object> link : links) {
            String source = text(link.get("source"));
            String target = text(link.get("target"));
            String name = text(link.get("name"));
            if (!source.isEmpty() && !target.isEmpty()) {
                dedup.put(source + "->" + target + ":" + name, link);
            }
        }
        return new ArrayList<>(dedup.values());
    }

    private Map<String, Object> pathNode(String stage, String node, String explanation) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("stage", stage);
        map.put("node", node);
        map.put("explanation", explanation);
        return map;
    }

    private String joinNames(List<Map<String, Object>> rows, String key, int limit) {
        List<String> names = pickNames(rows, key, limit);
        return names.isEmpty() ? "暂无" : String.join("、", names);
    }

    private List<String> pickNames(List<Map<String, Object>> rows, String key, int limit) {
        List<String> names = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String value = row == null ? "" : text(row.get(key));
            if (value.isEmpty() || names.contains(value)) {
                continue;
            }
            names.add(value);
            if (names.size() >= limit) {
                break;
            }
        }
        return names;
    }

    private boolean containsText(List<String> values, String expected) {
        for (String value : values) {
            if (value != null && value.contains(expected)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsCause(List<Map<String, Object>> causes, String expected) {
        for (Map<String, Object> cause : causes) {
            Object value = cause == null ? null : cause.get("causeName");
            if (value != null && String.valueOf(value).contains(expected)) {
                return true;
            }
        }
        return false;
    }

    private double scoreOf(Map<String, Object> row) {
        Object value = row.get("score");
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return 0d;
            }
        }
        return 0d;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String text(Object value, String fallback) {
        String text = text(value);
        return text.isEmpty() ? fallback : text;
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private boolean containsAny(String text, String... candidates) {
        String normalized = normalize(text);
        for (String candidate : candidates) {
            if (normalized.contains(normalize(candidate))) {
                return true;
            }
        }
        return false;
    }
}
