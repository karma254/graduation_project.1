package cn.tycoding.controller;

import cn.tycoding.entity.*;
import cn.tycoding.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge/learning")
public class KnowledgeLearningController {

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    /**
     * 获取所有设备信息，用于学习设备基础知识
     * @return 设备列表
     */
    @GetMapping("/devices")
    public List<DeviceNode> getAllDevices() {
        // 这里需要实现获取所有设备的逻辑
        // 暂时返回离心泵设备
        return knowledgeGraphService.findFaultsByDeviceId("D001").stream()
                .map(fault -> {
                    DeviceNode device = new DeviceNode();
                    device.setDeviceId("D001");
                    device.setDeviceName("离心泵");
                    device.setDeviceType("流体设备");
                    device.setModel("CR100-20");
                    device.setWorkshop("一号车间");
                    device.setStatus(1);
                    device.setDescription("用于输送液体的离心泵");
                    return device;
                })
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 根据设备ID获取设备的故障列表，用于学习设备常见故障
     * @param deviceId 设备ID
     * @return 故障列表
     */
    @GetMapping("/device/faults")
    public List<FaultNode> getDeviceFaults(@RequestParam("deviceId") String deviceId) {
        return knowledgeGraphService.findFaultsByDeviceId(deviceId);
    }

    /**
     * 根据故障ID获取故障的原因和解决方案，用于学习故障诊断和维修
     * @param faultId 故障ID
     * @return 故障详情，包含原因和解决方案
     */
    @GetMapping("/fault/detail")
    public java.util.Map<String, Object> getFaultDetail(@RequestParam("faultId") String faultId) {
        java.util.Map<String, Object> faultDetail = new java.util.HashMap<>();
        faultDetail.put("fault", knowledgeGraphService.findFaultByFaultId(faultId));
        faultDetail.put("causes", knowledgeGraphService.findCausesByFaultId(faultId));
        faultDetail.put("solutions", knowledgeGraphService.findSolutionsByFaultId(faultId));
        faultDetail.put("symptoms", knowledgeGraphService.findSymptomsByFaultId(faultId));
        return faultDetail;
    }

    /**
     * 获取设备的维护建议，用于学习设备维护知识
     * @param deviceId 设备ID
     * @return 维护建议列表
     */
    @GetMapping("/device/maintenances")
    public List<MaintenanceNode> getDeviceMaintenances(@RequestParam("deviceId") String deviceId) {
        return knowledgeGraphService.findMaintenancesByDeviceId(deviceId);
    }

    /**
     * 搜索故障知识，根据关键词查找相关故障、原因和解决方案
     * @param keyword 关键词
     * @return 搜索结果，包含相关故障、原因和解决方案
     */
    @GetMapping("/search")
    public java.util.Map<String, Object> searchKnowledge(@RequestParam("keyword") String keyword) {
        java.util.Map<String, Object> searchResult = new java.util.HashMap<>();
        // 根据关键词搜索故障
        List<FaultNode> faults = knowledgeGraphService.findFaultsBySymptom(keyword);
        searchResult.put("faults", faults);
        
        // 为每个故障添加原因和解决方案
        java.util.List<java.util.Map<String, Object>> faultDetails = new java.util.ArrayList<>();
        for (FaultNode fault : faults) {
            java.util.Map<String, Object> faultDetail = new java.util.HashMap<>();
            faultDetail.put("fault", fault);
            faultDetail.put("causes", knowledgeGraphService.findCausesByFaultId(fault.getFaultId()));
            faultDetail.put("solutions", knowledgeGraphService.findSolutionsByFaultId(fault.getFaultId()));
            faultDetails.add(faultDetail);
        }
        searchResult.put("faultDetails", faultDetails);
        
        return searchResult;
    }

    /**
     * 获取所有故障类型，用于学习故障分类
     * @return 故障类型列表
     */
    @GetMapping("/fault/types")
    public List<FaultNode> getAllFaultTypes() {
        // 这里需要实现获取所有故障类型的逻辑
        // 暂时返回离心泵的故障类型
        return knowledgeGraphService.findFaultsByDeviceId("D001");
    }
}