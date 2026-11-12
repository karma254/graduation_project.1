package cn.tycoding.service.impl;

import cn.tycoding.entity.CauseNode;
import cn.tycoding.entity.DeviceNode;
import cn.tycoding.entity.FaultNode;
import cn.tycoding.entity.MaintenanceNode;
import cn.tycoding.entity.SolutionNode;
import cn.tycoding.entity.SymptomNode;
import cn.tycoding.service.KnowledgeGraphService;
import org.neo4j.driver.Value;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class KnowledgeGraphServiceImpl implements KnowledgeGraphService {

    private final Neo4jClient neo4jClient;
    private final List<Map<String, Object>> maintenanceHistory = new ArrayList<Map<String, Object>>();

    public KnowledgeGraphServiceImpl(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public void initKnowledgeGraph() {
        createConstraint("CREATE CONSTRAINT device_node_id IF NOT EXISTS FOR (n:Device) REQUIRE n.deviceId IS UNIQUE");
        createConstraint("CREATE CONSTRAINT fault_node_id IF NOT EXISTS FOR (n:Fault) REQUIRE n.faultId IS UNIQUE");
        createConstraint("CREATE CONSTRAINT cause_node_id IF NOT EXISTS FOR (n:Cause) REQUIRE n.causeId IS UNIQUE");
        createConstraint("CREATE CONSTRAINT solution_node_id IF NOT EXISTS FOR (n:Solution) REQUIRE n.solutionId IS UNIQUE");
        createConstraint("CREATE CONSTRAINT symptom_node_id IF NOT EXISTS FOR (n:Symptom) REQUIRE n.symptomId IS UNIQUE");
        createConstraint("CREATE CONSTRAINT maintenance_node_id IF NOT EXISTS FOR (n:Maintenance) REQUIRE n.maintenanceId IS UNIQUE");

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Device {deviceId: row.id}) "
                        + "SET n.deviceName = row.name, n.deviceType = row.type, n.model = row.model, "
                        + "n.workshop = row.workshop, n.status = row.status, n.description = row.description",
                Arrays.asList(
                        row("id", "D001", "name", "离心泵A", "type", "离心泵", "model", "CR100-20",
                                "workshop", "动力车间", "status", 1, "description", "用于输送循环冷却液的关键动力设备"),
                        row("id", "D002", "name", "空压机A", "type", "空压机", "model", "GA75",
                                "workshop", "动力车间", "status", 1, "description", "为生产线提供压缩空气"),
                        row("id", "D003", "name", "输送滚筒站", "type", "流水线设备", "model", "PL-ROLLER-01",
                                "workshop", "装配车间", "status", 1, "description", "用于成品输送的滚筒机构")));

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Fault {faultId: row.id}) "
                        + "SET n.faultName = row.name, n.severity = row.severity, n.description = row.description",
                Arrays.asList(
                        row("id", "F001", "name", "轴承磨损", "severity", "高", "description", "轴承滚道或滚动体磨损，导致振动、噪声和温升增加"),
                        row("id", "F002", "name", "机械密封泄漏", "severity", "中", "description", "机械密封老化或损坏导致介质泄漏"),
                        row("id", "F003", "name", "电机过热", "severity", "高", "description", "电机温度持续升高，存在保护停机风险"),
                        row("id", "F004", "name", "轴承润滑失效", "severity", "高", "description", "润滑脂不足、变质或润滑通道异常导致轴承温升和磨损加剧"),
                        row("id", "F005", "name", "轴承安装偏心", "severity", "高", "description", "轴承或联轴器对中不良，导致偏磨、周期性振动和局部受力异常"),
                        row("id", "F006", "name", "轴承外圈剥落", "severity", "高", "description", "轴承外圈疲劳剥落，可能伴随高频振动和金属碎屑"),
                        row("id", "F007", "name", "轴承保持架损伤", "severity", "中", "description", "保持架磨损或断裂，导致异响、振动和运转不稳")));

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Cause {causeId: row.id}) "
                        + "SET n.causeName = row.name, n.probability = row.probability, n.description = row.description",
                Arrays.asList(
                        row("id", "C001", "name", "润滑不足", "probability", 0.88, "description", "润滑脂不足、供脂不及时或润滑回路异常"),
                        row("id", "C002", "name", "密封件老化", "probability", 0.75, "description", "密封圈或机械密封端面老化、磨损"),
                        row("id", "C003", "name", "冷却失效", "probability", 0.70, "description", "冷却风扇、冷却液循环或散热器工作异常"),
                        row("id", "C004", "name", "对中不良", "probability", 0.82, "description", "联轴器或轴系同轴度偏差较大"),
                        row("id", "C005", "name", "污染颗粒进入", "probability", 0.74, "description", "杂质、水分或金属颗粒进入轴承内部"),
                        row("id", "C006", "name", "长期过载运行", "probability", 0.77, "description", "设备长期高负荷或启停频繁，导致轴承疲劳"),
                        row("id", "C007", "name", "安装偏心", "probability", 0.71, "description", "安装位置不正，导致滚道受力不均"),
                        row("id", "C008", "name", "润滑脂老化变质", "probability", 0.79, "description", "润滑脂氧化、硬化或混入污染物"),
                        row("id", "C009", "name", "轴承外圈疲劳剥落", "probability", 0.73, "description", "长周期疲劳引起外圈表面剥落"),
                        row("id", "C010", "name", "底座或紧固件松动", "probability", 0.68, "description", "底座、轴承座或紧固件松动导致结构晃动")));

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Solution {solutionId: row.id}) "
                        + "SET n.solutionName = row.name, n.steps = row.steps, n.tools = row.tools, "
                        + "n.effectiveness = row.effectiveness, n.description = row.description",
                Arrays.asList(
                        row("id", "S001", "name", "更换轴承", "steps", "停机断电，拆卸旧轴承，清洁安装位，压装新轴承并试运行",
                                "tools", "拉马、扳手、铜棒、新轴承", "effectiveness", 0.95, "description", "更换磨损轴承，恢复设备平稳运行"),
                        row("id", "S002", "name", "更换密封件", "steps", "停机泄压，排空介质，拆卸密封组件，更换密封件并做压力测试",
                                "tools", "扳手、密封件套装、清洁布", "effectiveness", 0.90, "description", "更换损坏密封件，消除泄漏点"),
                        row("id", "S003", "name", "检修冷却系统", "steps", "检查风扇、冷却液流量、散热器和温度传感器，清理堵塞部位",
                                "tools", "温度计、万用表、清洗工具", "effectiveness", 0.88, "description", "恢复冷却能力，降低电机温升"),
                        row("id", "S004", "name", "补充或更换润滑脂", "steps", "检查润滑状态，补充合适牌号润滑脂；如油脂已发黑或变质则彻底更换",
                                "tools", "润滑枪、润滑脂、清洁布", "effectiveness", 0.89, "description", "恢复轴承润滑状态，降低磨损速度"),
                        row("id", "S005", "name", "校正对中并复测振动", "steps", "检查联轴器、轴承座和底座位置，重新对中后复测振动与温升",
                                "tools", "百分表、塞尺、扳手", "effectiveness", 0.91, "description", "修正偏心和偏磨，恢复受力均匀"),
                        row("id", "S006", "name", "清洗轴承腔并检查密封", "steps", "拆开轴承腔体，清除金属屑和污染颗粒，检查密封件并恢复清洁润滑",
                                "tools", "清洗剂、毛刷、密封件、润滑脂", "effectiveness", 0.87, "description", "排除污染源，避免二次磨损"),
                        row("id", "S007", "name", "检查轴承座和紧固件", "steps", "复核轴承座、底座和紧固件是否松动，必要时重新紧固和加垫调整",
                                "tools", "扭矩扳手、塞尺、垫片", "effectiveness", 0.84, "description", "降低结构晃动和附加振动")));

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Symptom {symptomId: row.id}) "
                        + "SET n.symptomName = row.name, n.description = row.description",
                Arrays.asList(
                        row("id", "SY001", "name", "异常振动", "description", "设备振动值超出正常范围"),
                        row("id", "SY002", "name", "油液泄漏", "description", "设备外部出现油液或介质泄漏"),
                        row("id", "SY003", "name", "温度过高", "description", "设备温度持续升高或超过阈值"),
                        row("id", "SY004", "name", "金属摩擦声", "description", "轴承或传动部位出现尖锐摩擦异响"),
                        row("id", "SY005", "name", "局部过热", "description", "某一局部区域温升明显高于周边"),
                        row("id", "SY006", "name", "轴承座变色", "description", "轴承座表面发黄、发蓝或明显变色"),
                        row("id", "SY007", "name", "金属碎屑", "description", "轴承区域发现细小金属屑或粉末"),
                        row("id", "SY008", "name", "偏磨痕迹", "description", "表面存在单侧磨损或不均匀磨痕"),
                        row("id", "SY009", "name", "高频振动", "description", "伴随高频成分的异常振动"),
                        row("id", "SY010", "name", "周期性振动", "description", "设备振动呈现固定周期波动"),
                        row("id", "SY011", "name", "润滑脂发黑", "description", "润滑脂颜色发黑、发硬或伴随杂质"),
                        row("id", "SY012", "name", "轴承异响", "description", "轴承运转时有连续异响"),
                        row("id", "SY013", "name", "外圈剥落痕迹", "description", "轴承外圈或邻近区域有剥落痕迹"),
                        row("id", "SY014", "name", "结构偏移", "description", "轴承座、联轴器或设备主体出现偏移倾斜")));

        mergeRows("UNWIND $rows AS row "
                        + "MERGE (n:Maintenance {maintenanceId: row.id}) "
                        + "SET n.maintenanceName = row.name, n.frequency = row.frequency, n.content = row.content, n.priority = row.priority",
                Arrays.asList(
                        row("id", "M001", "name", "每日点检", "frequency", "每日", "content", "检查温度、压力、振动、油位和运行声音", "priority", 1),
                        row("id", "M002", "name", "润滑检查", "frequency", "每周", "content", "检查润滑油位、油质和各润滑点供油情况", "priority", 2),
                        row("id", "M003", "name", "轴承状态巡检", "frequency", "每周", "content", "巡检轴承温升、异响、振动和润滑脂状态", "priority", 1),
                        row("id", "M004", "name", "对中复核", "frequency", "每月", "content", "复核联轴器、底座和轴承座对中状态", "priority", 2)));

        mergeRows("UNWIND $rows AS row MATCH (a:Device {deviceId: row.from}) MATCH (b:Fault {faultId: row.to}) MERGE (a)-[:HAS_FAULT]->(b)",
                Arrays.asList(
                        row("from", "D001", "to", "F001"), row("from", "D001", "to", "F002"),
                        row("from", "D001", "to", "F004"), row("from", "D001", "to", "F005"),
                        row("from", "D001", "to", "F006"), row("from", "D001", "to", "F007"),
                        row("from", "D002", "to", "F003"), row("from", "D002", "to", "F001"),
                        row("from", "D002", "to", "F004"), row("from", "D002", "to", "F005"),
                        row("from", "D003", "to", "F001"), row("from", "D003", "to", "F005"),
                        row("from", "D003", "to", "F006")));

        mergeRows("UNWIND $rows AS row MATCH (a:Fault {faultId: row.from}) MATCH (b:Cause {causeId: row.to}) MERGE (a)-[:CAUSED_BY]->(b)",
                Arrays.asList(
                        row("from", "F001", "to", "C001"), row("from", "F001", "to", "C004"),
                        row("from", "F001", "to", "C005"), row("from", "F001", "to", "C006"),
                        row("from", "F002", "to", "C002"),
                        row("from", "F003", "to", "C003"),
                        row("from", "F004", "to", "C001"), row("from", "F004", "to", "C008"), row("from", "F004", "to", "C009"),
                        row("from", "F005", "to", "C004"), row("from", "F005", "to", "C007"), row("from", "F005", "to", "C010"),
                        row("from", "F006", "to", "C005"), row("from", "F006", "to", "C006"), row("from", "F006", "to", "C009"),
                        row("from", "F007", "to", "C005"), row("from", "F007", "to", "C010")));

        mergeRows("UNWIND $rows AS row MATCH (a:Fault {faultId: row.from}) MATCH (b:Solution {solutionId: row.to}) MERGE (a)-[:HAS_SOLUTION]->(b)",
                Arrays.asList(
                        row("from", "F001", "to", "S001"), row("from", "F001", "to", "S004"), row("from", "F001", "to", "S005"),
                        row("from", "F002", "to", "S002"),
                        row("from", "F003", "to", "S003"),
                        row("from", "F004", "to", "S004"), row("from", "F004", "to", "S006"),
                        row("from", "F005", "to", "S005"), row("from", "F005", "to", "S007"),
                        row("from", "F006", "to", "S001"), row("from", "F006", "to", "S006"),
                        row("from", "F007", "to", "S001"), row("from", "F007", "to", "S007")));

        mergeRows("UNWIND $rows AS row MATCH (a:Fault {faultId: row.from}) MATCH (b:Symptom {symptomId: row.to}) MERGE (a)-[:MANIFESTS_AS]->(b)",
                Arrays.asList(
                        row("from", "F001", "to", "SY001"), row("from", "F001", "to", "SY003"),
                        row("from", "F001", "to", "SY004"), row("from", "F001", "to", "SY008"),
                        row("from", "F001", "to", "SY012"),
                        row("from", "F002", "to", "SY002"),
                        row("from", "F003", "to", "SY003"), row("from", "F003", "to", "SY005"),
                        row("from", "F004", "to", "SY003"), row("from", "F004", "to", "SY005"),
                        row("from", "F004", "to", "SY011"), row("from", "F004", "to", "SY012"),
                        row("from", "F005", "to", "SY010"), row("from", "F005", "to", "SY008"),
                        row("from", "F005", "to", "SY014"), row("from", "F005", "to", "SY001"),
                        row("from", "F006", "to", "SY009"), row("from", "F006", "to", "SY007"),
                        row("from", "F006", "to", "SY013"), row("from", "F006", "to", "SY012"),
                        row("from", "F007", "to", "SY012"), row("from", "F007", "to", "SY001"),
                        row("from", "F007", "to", "SY007")));

        mergeRows("UNWIND $rows AS row MATCH (a:Device {deviceId: row.from}) MATCH (b:Maintenance {maintenanceId: row.to}) MERGE (a)-[:REQUIRES_MAINTENANCE]->(b)",
                Arrays.asList(
                        row("from", "D001", "to", "M001"), row("from", "D001", "to", "M002"),
                        row("from", "D001", "to", "M003"), row("from", "D001", "to", "M004"),
                        row("from", "D002", "to", "M001"), row("from", "D002", "to", "M002"),
                        row("from", "D002", "to", "M003"),
                        row("from", "D003", "to", "M001"), row("from", "D003", "to", "M003")));
    }

    @Override
    public DeviceNode findDeviceByDeviceId(String deviceId) {
        List<DeviceNode> devices = queryDevices("MATCH (d:Device {deviceId: $deviceId}) RETURN properties(d) AS props LIMIT 1",
                Collections.singletonMap("deviceId", deviceId));
        return devices.isEmpty() ? null : devices.get(0);
    }

    @Override
    public FaultNode findFaultByFaultId(String faultId) {
        List<FaultNode> faults = queryFaults("MATCH (f:Fault {faultId: $faultId}) RETURN properties(f) AS props LIMIT 1",
                Collections.singletonMap("faultId", faultId));
        return faults.isEmpty() ? null : faults.get(0);
    }

    @Override
    public List<FaultNode> findFaultsByDeviceId(String deviceId) {
        return queryFaults("MATCH (:Device {deviceId: $deviceId})-[:HAS_FAULT]->(f:Fault) RETURN DISTINCT properties(f) AS props",
                Collections.singletonMap("deviceId", deviceId));
    }

    @Override
    public List<CauseNode> findCausesByFaultId(String faultId) {
        return queryCauses("MATCH (:Fault {faultId: $faultId})-[:CAUSED_BY]->(c:Cause) RETURN DISTINCT properties(c) AS props",
                Collections.singletonMap("faultId", faultId));
    }

    @Override
    public List<SolutionNode> findSolutionsByFaultId(String faultId) {
        return querySolutions("MATCH (:Fault {faultId: $faultId})-[:HAS_SOLUTION]->(s:Solution) RETURN DISTINCT properties(s) AS props",
                Collections.singletonMap("faultId", faultId));
    }

    @Override
    public List<SymptomNode> findSymptomsByFaultId(String faultId) {
        return querySymptoms("MATCH (:Fault {faultId: $faultId})-[:MANIFESTS_AS]->(s:Symptom) RETURN DISTINCT properties(s) AS props",
                Collections.singletonMap("faultId", faultId));
    }

    @Override
    public List<MaintenanceNode> findMaintenancesByDeviceId(String deviceId) {
        return queryMaintenances("MATCH (:Device {deviceId: $deviceId})-[:REQUIRES_MAINTENANCE]->(m:Maintenance) RETURN DISTINCT properties(m) AS props",
                Collections.singletonMap("deviceId", deviceId));
    }

    @Override
    public List<FaultNode> findFaultsBySymptom(String symptom) {
        Map<String, Object> params = Collections.singletonMap("symptom", normalize(symptom));
        List<FaultNode> faults = queryFaults("MATCH (f:Fault) "
                        + "OPTIONAL MATCH (f)-[:MANIFESTS_AS]->(s:Symptom) "
                        + "WITH f, collect(coalesce(s.symptomName, '')) AS symptoms "
                        + "WHERE toLower(coalesce(f.faultName, '')) CONTAINS $symptom "
                        + "OR any(name IN symptoms WHERE toLower(name) CONTAINS $symptom) "
                        + "RETURN DISTINCT properties(f) AS props LIMIT 20",
                params);
        if (!faults.isEmpty()) {
            return faults;
        }
        return queryFaults("MATCH (f:Fault) RETURN properties(f) AS props LIMIT 10", Collections.emptyMap());
    }

    @Override
    public Map<String, Object> diagnoseFault(String deviceId, List<String> symptoms) {
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("device", findDeviceByDeviceId(deviceId));
        result.put("symptoms", symptoms == null ? Collections.emptyList() : symptoms);

        List<FaultNode> faults = new ArrayList<FaultNode>();
        if (symptoms != null) {
            for (String symptom : symptoms) {
                for (FaultNode fault : findFaultsBySymptom(symptom)) {
                    if (fault.getFaultId() != null && faults.stream().noneMatch(item -> fault.getFaultId().equals(item.getFaultId()))) {
                        faults.add(fault);
                    }
                }
            }
        }
        if (faults.isEmpty() && deviceId != null) {
            faults.addAll(findFaultsByDeviceId(deviceId));
        }

        List<Map<String, Object>> faultDetails = new ArrayList<Map<String, Object>>();
        for (FaultNode fault : faults) {
            Map<String, Object> detail = new HashMap<String, Object>();
            detail.put("fault", fault);
            detail.put("causes", findCausesByFaultId(fault.getFaultId()));
            detail.put("solutions", findSolutionsByFaultId(fault.getFaultId()));
            detail.put("symptoms", findSymptomsByFaultId(fault.getFaultId()));
            faultDetails.add(detail);
        }
        result.put("faults", faultDetails);
        return result;
    }

    @Override
    public void addMaintenanceRecord(String deviceId, String faultId, String causeId, String solutionId, String maintenanceRecord) {
        Map<String, Object> record = new HashMap<String, Object>();
        record.put("deviceId", deviceId);
        record.put("faultId", faultId);
        record.put("causeId", causeId);
        record.put("solutionId", solutionId);
        record.put("maintenanceRecord", maintenanceRecord);
        record.put("maintenanceTime", new Date());
        maintenanceHistory.add(record);
    }

    @Override
    public List<Map<String, Object>> getMaintenanceHistory(String deviceId) {
        List<Map<String, Object>> results = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> record : maintenanceHistory) {
            if (deviceId != null && deviceId.equals(record.get("deviceId"))) {
                results.add(record);
            }
        }
        return results;
    }

    private void createConstraint(String cypher) {
        try {
            neo4jClient.query(cypher).run();
        } catch (Exception e) {
            System.err.println("skip Neo4j constraint: " + e.getMessage());
        }
    }

    private void mergeRows(String cypher, List<Map<String, Object>> rows) {
        neo4jClient.query(cypher).bind(rows).to("rows").run();
    }

    private List<DeviceNode> queryDevices(String cypher, Map<String, Object> params) {
        List<DeviceNode> results = new ArrayList<DeviceNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toDevice(props(row)));
        }
        return results;
    }

    private List<FaultNode> queryFaults(String cypher, Map<String, Object> params) {
        List<FaultNode> results = new ArrayList<FaultNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toFault(props(row)));
        }
        return results;
    }

    private List<CauseNode> queryCauses(String cypher, Map<String, Object> params) {
        List<CauseNode> results = new ArrayList<CauseNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toCause(props(row)));
        }
        return results;
    }

    private List<SolutionNode> querySolutions(String cypher, Map<String, Object> params) {
        List<SolutionNode> results = new ArrayList<SolutionNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toSolution(props(row)));
        }
        return results;
    }

    private List<SymptomNode> querySymptoms(String cypher, Map<String, Object> params) {
        List<SymptomNode> results = new ArrayList<SymptomNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toSymptom(props(row)));
        }
        return results;
    }

    private List<MaintenanceNode> queryMaintenances(String cypher, Map<String, Object> params) {
        List<MaintenanceNode> results = new ArrayList<MaintenanceNode>();
        for (Map<String, Object> row : rows(cypher, params)) {
            results.add(toMaintenance(props(row)));
        }
        return results;
    }

    private List<Map<String, Object>> rows(String cypher, Map<String, Object> params) {
        return new ArrayList<Map<String, Object>>(neo4jClient.query(cypher).bindAll(params).fetch().all());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> props(Map<String, Object> row) {
        Object props = simplify(row.get("props"));
        return props instanceof Map ? new HashMap<String, Object>((Map<String, Object>) props) : new HashMap<String, Object>();
    }

    private DeviceNode toDevice(Map<String, Object> props) {
        DeviceNode node = new DeviceNode();
        node.setDeviceId(string(props.get("deviceId")));
        node.setDeviceName(string(props.get("deviceName")));
        node.setDeviceType(string(props.get("deviceType")));
        node.setModel(string(props.get("model")));
        node.setWorkshop(string(props.get("workshop")));
        node.setStatus(integer(props.get("status")));
        node.setDescription(string(props.get("description")));
        return node;
    }

    private FaultNode toFault(Map<String, Object> props) {
        FaultNode node = new FaultNode();
        node.setFaultId(string(props.get("faultId")));
        node.setFaultName(string(props.get("faultName")));
        node.setSeverity(string(props.get("severity")));
        node.setDescription(string(props.get("description")));
        return node;
    }

    private CauseNode toCause(Map<String, Object> props) {
        CauseNode node = new CauseNode();
        node.setCauseId(string(props.get("causeId")));
        node.setCauseName(string(props.get("causeName")));
        node.setProbability(number(props.get("probability")));
        node.setDescription(string(props.get("description")));
        return node;
    }

    private SolutionNode toSolution(Map<String, Object> props) {
        SolutionNode node = new SolutionNode();
        node.setSolutionId(string(props.get("solutionId")));
        node.setSolutionName(string(props.get("solutionName")));
        node.setSteps(string(props.get("steps")));
        node.setTools(string(props.get("tools")));
        node.setEffectiveness(number(props.get("effectiveness")));
        node.setDescription(string(props.get("description")));
        return node;
    }

    private SymptomNode toSymptom(Map<String, Object> props) {
        SymptomNode node = new SymptomNode();
        node.setSymptomId(string(props.get("symptomId")));
        node.setSymptomName(string(props.get("symptomName")));
        node.setDescription(string(props.get("description")));
        return node;
    }

    private MaintenanceNode toMaintenance(Map<String, Object> props) {
        MaintenanceNode node = new MaintenanceNode();
        node.setMaintenanceId(string(props.get("maintenanceId")));
        node.setMaintenanceName(string(props.get("maintenanceName")));
        node.setFrequency(string(props.get("frequency")));
        node.setContent(string(props.get("content")));
        node.setPriority(integer(props.get("priority")));
        return node;
    }

    private Map<String, Object> row(Object... values) {
        Map<String, Object> row = new HashMap<String, Object>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            row.put(String.valueOf(values[i]), values[i + 1]);
        }
        return row;
    }

    private Object simplify(Object value) {
        if (value instanceof Value) {
            Value neo4jValue = (Value) value;
            return neo4jValue.isNull() ? null : neo4jValue.asObject();
        }
        return value;
    }

    private String string(Object value) {
        Object simplified = simplify(value);
        return simplified == null ? null : String.valueOf(simplified);
    }

    private Integer integer(Object value) {
        Object simplified = simplify(value);
        if (simplified instanceof Number) {
            return ((Number) simplified).intValue();
        }
        if (simplified == null) {
            return null;
        }
        try {
            return Integer.parseInt(String.valueOf(simplified));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double number(Object value) {
        Object simplified = simplify(value);
        if (simplified instanceof Number) {
            return ((Number) simplified).doubleValue();
        }
        if (simplified == null) {
            return null;
        }
        try {
            return Double.parseDouble(String.valueOf(simplified));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
