package cn.tycoding.service;

import cn.tycoding.entity.*;
import java.util.List;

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
}