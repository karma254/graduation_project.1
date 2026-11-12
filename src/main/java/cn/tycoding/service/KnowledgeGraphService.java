package cn.tycoding.service;

import cn.tycoding.entity.*;
import java.util.List;
import java.util.Map;

public interface KnowledgeGraphService {
    /**
     * 初始化知识图谱数据
     */
    void initKnowledgeGraph();
    
    /**
     * 根据设备ID查询设备节点
     * @param deviceId 设备ID
     * @return 设备节点
     */
    DeviceNode findDeviceByDeviceId(String deviceId);
    
    /**
     * 根据故障ID查询故障节点
     * @param faultId 故障ID
     * @return 故障节点
     */
    FaultNode findFaultByFaultId(String faultId);
    
    /**
     * 根据设备ID查询设备的故障
     * @param deviceId 设备ID
     * @return 故障列表
     */
    List<FaultNode> findFaultsByDeviceId(String deviceId);
    
    /**
     * 根据故障ID查询故障的原因
     * @param faultId 故障ID
     * @return 原因列表
     */
    List<CauseNode> findCausesByFaultId(String faultId);
    
    /**
     * 根据故障ID查询故障的解决方案
     * @param faultId 故障ID
     * @return 解决方案列表
     */
    List<SolutionNode> findSolutionsByFaultId(String faultId);
    
    /**
     * 根据故障ID查询故障的症状
     * @param faultId 故障ID
     * @return 症状列表
     */
    List<SymptomNode> findSymptomsByFaultId(String faultId);
    
    /**
     * 根据设备ID查询设备的维护建议
     * @param deviceId 设备ID
     * @return 维护建议列表
     */
    List<MaintenanceNode> findMaintenancesByDeviceId(String deviceId);
    
    /**
     * 根据症状查询可能的故障
     * @param symptom 症状描述
     * @return 故障列表，按匹配度排序
     */
    List<FaultNode> findFaultsBySymptom(String symptom);
    
    /**
     * 故障诊断
     * @param deviceId 设备ID
     * @param symptoms 症状列表
     * @return 诊断结果，包含故障、原因和解决方案
     */
    Map<String, Object> diagnoseFault(String deviceId, List<String> symptoms);
    
    /**
     * 添加维修记录
     * @param deviceId 设备ID
     * @param faultId 故障ID
     * @param causeId 原因ID
     * @param solutionId 解决方案ID
     * @param maintenanceRecord 维修记录
     */
    void addMaintenanceRecord(String deviceId, String faultId, String causeId, String solutionId, String maintenanceRecord);
    
    /**
     * 查询设备的维修历史
     * @param deviceId 设备ID
     * @return 维修历史记录
     */
    List<Map<String, Object>> getMaintenanceHistory(String deviceId);
}