package cn.tycoding.controller;

import cn.tycoding.service.KnowledgeGraphService;
import org.neo4j.driver.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/knowledge-graph")
public class KnowledgeGraphController {

    @Autowired
    private Neo4jClient neo4jClient;

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    /**
     * Read real Neo4j nodes and relationships and normalize them for ECharts graph.
     */
    @GetMapping("/nodes")
    public Map<String, Object> getKnowledgeGraphData(
            @RequestParam(value = "limit", defaultValue = "300") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 800));
        Map<String, Object> result = new HashMap<>();
        Map<String, Map<String, Object>> nodes = new LinkedHashMap<>();

        Collection<Map<String, Object>> nodeRows = neo4jClient.query(
                        "MATCH (n) RETURN id(n) AS id, labels(n) AS labels, properties(n) AS props LIMIT $limit")
                .bind(safeLimit).to("limit")
                .fetch()
                .all();

        Set<Long> nodeIds = new HashSet<>();
        for (Map<String, Object> row : nodeRows) {
            Long id = asLong(row.get("id"));
            if (id == null) {
                continue;
            }
            nodeIds.add(id);
            nodes.put(String.valueOf(id), createNode(id, row.get("labels"), row.get("props")));
        }

        List<Map<String, Object>> links = new ArrayList<>();
        if (!nodeIds.isEmpty()) {
            Collection<Map<String, Object>> relationshipRows = neo4jClient.query(
                            "MATCH (a)-[r]->(b) "
                                    + "WHERE id(a) IN $nodeIds AND id(b) IN $nodeIds "
                                    + "RETURN id(a) AS source, id(b) AS target, type(r) AS type, properties(r) AS props")
                    .bind(new ArrayList<>(nodeIds)).to("nodeIds")
                    .fetch()
                    .all();
            for (Map<String, Object> row : relationshipRows) {
                Map<String, Object> link = new HashMap<>();
                link.put("source", String.valueOf(row.get("source")));
                link.put("target", String.valueOf(row.get("target")));
                link.put("name", relationshipName(String.valueOf(row.get("type"))));
                link.put("properties", simplifyProperties(row.get("props")));
                links.add(link);
            }
        }

        long totalNodes = count("MATCH (n) RETURN count(n) AS total");
        long totalLinks = count("MATCH ()-[r]->() RETURN count(r) AS total");

        result.put("nodes", new ArrayList<>(nodes.values()));
        result.put("links", links);
        result.put("totalNodes", totalNodes);
        result.put("totalLinks", totalLinks);
        result.put("loadedNodes", nodes.size());
        result.put("loadedLinks", links.size());
        result.put("truncated", totalNodes > nodes.size());
        return result;
    }

    private Map<String, Object> createNode(Long id, Object labelsObject, Object propsObject) {
        List<String> labels = toStringList(labelsObject);
        Map<String, Object> properties = simplifyProperties(propsObject);
        String primaryLabel = labels.isEmpty() ? "Node" : labels.get(0);

        Map<String, Object> node = new HashMap<>();
        node.put("id", String.valueOf(id));
        node.put("name", firstNonBlank(properties, "name", "deviceName", "faultName", "causeName",
                "solutionName", "symptomName", "maintenanceName", "title", "label", "id",
                primaryLabel + "-" + id));
        node.put("category", categoryOf(primaryLabel));
        node.put("categoryName", categoryName(primaryLabel));
        node.put("label", categoryName(primaryLabel));
        node.put("description", firstNonBlank(properties, "description", "faultDescription", "remark", "message",
                "content", "detail", ""));
        node.put("properties", properties);
        return node;
    }

    private int categoryOf(String label) {
        String value = label == null ? "" : label.toLowerCase();
        if (value.contains("fault")) return 0;
        if (value.contains("device")) return 1;
        if (value.contains("cause")) return 2;
        if (value.contains("solution")) return 3;
        if (value.contains("symptom")) return 4;
        if (value.contains("maintenance")) return 5;
        return 6;
    }

    private String categoryName(String label) {
        String value = label == null ? "" : label.toLowerCase();
        if (value.contains("fault")) return "故障";
        if (value.contains("device")) return "设备";
        if (value.contains("cause")) return "原因";
        if (value.contains("solution")) return "解决方案";
        if (value.contains("symptom")) return "症状";
        if (value.contains("maintenance")) return "维护项";
        return "其他";
    }

    private String relationshipName(String type) {
        if ("HAS_FAULT".equals(type)) return "存在故障";
        if ("CAUSED_BY".equals(type)) return "可能原因";
        if ("HAS_SOLUTION".equals(type)) return "处理方案";
        if ("MANIFESTS_AS".equals(type)) return "表现症状";
        if ("REQUIRES_MAINTENANCE".equals(type)) return "维护要求";
        return type == null ? "" : type;
    }

    private long count(String cypher) {
        return neo4jClient.query(cypher)
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("total").asLong())
                .one()
                .orElse(0L);
    }

    private String firstNonBlank(Map<String, Object> properties, String... keysAndFallback) {
        String fallback = keysAndFallback[keysAndFallback.length - 1];
        String[] keys = java.util.Arrays.copyOf(keysAndFallback, keysAndFallback.length - 1);
        for (String key : keys) {
            Object value = properties.get(key);
            if (value != null && !String.valueOf(value).trim().isEmpty()) {
                return String.valueOf(value);
            }
        }
        return fallback;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new HashMap<>();
        result.put("totalNodes", count("MATCH (n) RETURN count(n) AS total"));
        result.put("totalLinks", count("MATCH ()-[r]->() RETURN count(r) AS total"));
        result.put("deviceNodes", count("MATCH (n:Device) RETURN count(n) AS total"));
        result.put("faultNodes", count("MATCH (n:Fault) RETURN count(n) AS total"));
        result.put("causeNodes", count("MATCH (n:Cause) RETURN count(n) AS total"));
        result.put("solutionNodes", count("MATCH (n:Solution) RETURN count(n) AS total"));
        result.put("symptomNodes", count("MATCH (n:Symptom) RETURN count(n) AS total"));
        result.put("maintenanceNodes", count("MATCH (n:Maintenance) RETURN count(n) AS total"));
        return result;
    }

    @PostMapping("/maintenance/deduplicate")
    public Map<String, Object> deduplicate() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("devicesDeleted", deleteDuplicates("Device", "deviceId"));
        result.put("faultsDeleted", deleteDuplicates("Fault", "faultId"));
        result.put("causesDeleted", deleteDuplicates("Cause", "causeId"));
        result.put("solutionsDeleted", deleteDuplicates("Solution", "solutionId"));
        result.put("symptomsDeleted", deleteDuplicates("Symptom", "symptomId"));
        result.put("maintenancesDeleted", deleteDuplicates("Maintenance", "maintenanceId"));
        knowledgeGraphService.initKnowledgeGraph();
        result.put("stats", stats());
        return result;
    }

    @PostMapping("/maintenance/reset-seed")
    public Map<String, Object> resetSeed() {
        long deleted = scalar(
                "MATCH (n) "
                        + "WITH collect(n) AS nodes, count(n) AS total "
                        + "FOREACH (node IN nodes | DETACH DELETE node) "
                        + "RETURN total",
                "total");
        knowledgeGraphService.initKnowledgeGraph();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", deleted);
        result.put("stats", stats());
        return result;
    }

    private long deleteDuplicates(String label, String idProperty) {
        String cypher = "MATCH (n:" + label + ") WHERE n." + idProperty + " IS NOT NULL "
                + "WITH n." + idProperty + " AS key, collect(n) AS nodes "
                + "WHERE size(nodes) > 1 "
                + "UNWIND tail(nodes) AS duplicate "
                + "DETACH DELETE duplicate "
                + "RETURN count(*) AS deleted";
        return scalar(cypher, "deleted");
    }

    private long scalar(String cypher, String column) {
        return neo4jClient.query(cypher)
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get(column).asLong())
                .one()
                .orElse(0L);
    }

    private Map<String, Object> simplifyProperties(Object propsObject) {
        Map<String, Object> result = new HashMap<>();
        if (propsObject instanceof Map) {
            Map<?, ?> source = (Map<?, ?>) propsObject;
            for (Map.Entry<?, ?> entry : source.entrySet()) {
                result.put(String.valueOf(entry.getKey()), simplifyValue(entry.getValue()));
            }
        }
        return result;
    }

    private Object simplifyValue(Object value) {
        if (value instanceof Value) {
            Value neo4jValue = (Value) value;
            if (neo4jValue.isNull()) {
                return null;
            }
            return neo4jValue.asObject();
        }
        return value;
    }

    private List<String> toStringList(Object labelsObject) {
        List<String> labels = new ArrayList<>();
        if (labelsObject instanceof Iterable) {
            for (Object label : (Iterable<?>) labelsObject) {
                labels.add(String.valueOf(simplifyValue(label)));
            }
        }
        return labels;
    }

    private Long asLong(Object value) {
        Object simplified = simplifyValue(value);
        if (simplified instanceof Number) {
            return ((Number) simplified).longValue();
        }
        if (simplified != null) {
            try {
                return Long.parseLong(String.valueOf(simplified));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
