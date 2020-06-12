package cn.tycoding.service.impl;

import cn.tycoding.entity.*;
import cn.tycoding.mapper.DeviceNodeRepository;
import cn.tycoding.mapper.FaultNodeRepository;
import cn.tycoding.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeGraphServiceImpl implements KnowledgeGraphService {

    @Autowired
    private DeviceNodeRepository deviceNodeRepository;
    
    @Autowired
    private FaultNodeRepository faultNodeRepository;

    @Override
    public void initKnowledgeGraph() {
        // 创建设备节点
        DeviceNode device1 = new DeviceNode();
        device1.setDeviceId("D001");
        device1.setDeviceName("离心泵");
        device1.setDeviceType("流体设备");
        device1.setModel("CR100-20");
        device1.setWorkshop("一号车间");
        device1.setStatus(1); // 在线
        device1.setDescription("用于输送液体的离心泵");

        // 创建故障节点
        FaultNode fault1 = new FaultNode();
        fault1.setFaultId("F001");
        fault1.setFaultName("轴承损坏");
        fault1.setSeverity("高");
        fault1.setDescription("设备轴承磨损或损坏");

        FaultNode fault2 = new FaultNode();
        fault2.setFaultId("F002");
        fault2.setFaultName("密封泄漏");
        fault2.setSeverity("中");
        fault2.setDescription("设备密封处出现泄漏");

        // 创建原因节点
        CauseNode cause1 = new CauseNode();
        cause1.setCauseId("C001");
        cause1.setCauseName("润滑不足");
        cause1.setProbability(0.8);
        cause1.setDescription("轴承润滑油脂不足或失效");

        CauseNode cause2 = new CauseNode();
        cause2.setCauseId("C002");
        cause2.setCauseName("过载运行");
        cause2.setProbability(0.6);
        cause2.setDescription("设备长时间过载运行");

        CauseNode cause3 = new CauseNode();
        cause3.setCauseId("C003");
        cause3.setCauseName("密封老化");
        cause3.setProbability(0.9);
        cause3.setDescription("密封件老化或损坏");

        // 创建解决方案节点
        SolutionNode solution1 = new SolutionNode();
        solution1.setSolutionId("S001");
        solution1.setSolutionName("更换轴承");
        solution1.setSteps("1. 停机 2. 拆卸泵体 3. 更换轴承 4. 重新组装 5. 测试运行");
        solution1.setTools("扳手、拉马、新轴承");
        solution1.setEffectiveness(0.95);
        solution1.setDescription("更换损坏的轴承，恢复设备正常运行");

        SolutionNode solution2 = new SolutionNode();
        solution2.setSolutionId("S002");
        solution2.setSolutionName("更换密封件");
        solution2.setSteps("1. 停机 2. 拆卸密封组件 3. 更换密封件 4. 重新组装 5. 测试运行");
        solution2.setTools("扳手、新密封件");
        solution2.setEffectiveness(0.9);
        solution2.setDescription("更换老化的密封件，解决泄漏问题");

        // 创建症状节点
        SymptomNode symptom1 = new SymptomNode();
        symptom1.setSymptomId("SY001");
        symptom1.setSymptomName("异常振动");
        symptom1.setDescription("设备运行时出现异常振动");

        SymptomNode symptom2 = new SymptomNode();
        symptom2.setSymptomId("SY002");
        symptom2.setSymptomName("异常噪音");
        symptom2.setDescription("设备运行时产生异常噪音");

        SymptomNode symptom3 = new SymptomNode();
        symptom3.setSymptomId("SY003");
        symptom3.setSymptomName("液体泄漏");
        symptom3.setDescription("设备密封处出现液体泄漏");

        // 创建维护建议节点
        MaintenanceNode maintenance1 = new MaintenanceNode();
        maintenance1.setMaintenanceId("M001");
        maintenance1.setMaintenanceName("定期润滑");
        maintenance1.setFrequency("每月一次");
        maintenance1.setContent("对轴承进行润滑，确保设备正常运行");
        maintenance1.setPriority(1); // 高优先级

        MaintenanceNode maintenance2 = new MaintenanceNode();
        maintenance2.setMaintenanceId("M002");
        maintenance2.setMaintenanceName("定期检查密封");
        maintenance2.setFrequency("每季度一次");
        maintenance2.setContent("检查密封件的状态，及时更换老化的密封件");
        maintenance2.setPriority(2); // 中优先级

        // 建立关系
        // 设备与故障的关系
        device1.addFault(fault1);
        device1.addFault(fault2);

        // 故障与原因的关系
        fault1.addCause(cause1);
        fault1.addCause(cause2);
        fault2.addCause(cause3);

        // 故障与解决方案的关系
        fault1.addSolution(solution1);
        fault2.addSolution(solution2);

        // 故障与症状的关系
        fault1.addSymptom(symptom1);
        fault1.addSymptom(symptom2);
        fault2.addSymptom(symptom3);

        // 设备与维护建议的关系
        device1.addMaintenance(maintenance1);
        device1.addMaintenance(maintenance2);

        // 保存到Neo4j
        deviceNodeRepository.save(device1);
    }

    @Override
    public DeviceNode findDeviceByDeviceId(String deviceId) {
        return deviceNodeRepository.findByDeviceId(deviceId);
    }

    @Override
    public FaultNode findFaultByFaultId(String faultId) {
        return faultNodeRepository.findByFaultId(faultId);
    }

    @Override
    public List<FaultNode> findFaultsByDeviceId(String deviceId) {
        DeviceNode device = deviceNodeRepository.findByDeviceId(deviceId);
        return device != null ? new ArrayList<>(device.getFaults()) : new ArrayList<>();
    }

    @Override
    public List<CauseNode> findCausesByFaultId(String faultId) {
        FaultNode fault = faultNodeRepository.findByFaultId(faultId);
        return fault != null ? new ArrayList<>(fault.getCauses()) : new ArrayList<>();
    }

    @Override
    public List<SolutionNode> findSolutionsByFaultId(String faultId) {
        FaultNode fault = faultNodeRepository.findByFaultId(faultId);
        return fault != null ? new ArrayList<>(fault.getSolutions()) : new ArrayList<>();
    }

    @Override
    public List<SymptomNode> findSymptomsByFaultId(String faultId) {
        FaultNode fault = faultNodeRepository.findByFaultId(faultId);
        return fault != null ? new ArrayList<>(fault.getSymptoms()) : new ArrayList<>();
    }

    @Override
    public List<MaintenanceNode> findMaintenancesByDeviceId(String deviceId) {
        DeviceNode device = deviceNodeRepository.findByDeviceId(deviceId);
        return device != null ? new ArrayList<>(device.getMaintenances()) : new ArrayList<>();
    }
}