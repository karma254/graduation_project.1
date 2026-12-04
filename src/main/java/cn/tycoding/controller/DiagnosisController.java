package cn.tycoding.controller;

import cn.tycoding.entity.*;
import cn.tycoding.service.DiagnosisKnowledgeGraphService;
import cn.tycoding.service.DiagnosisReportService;
import cn.tycoding.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/diagnosis")
public class DiagnosisController {

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    @Autowired
    private DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService;

    @Autowired
    private DiagnosisReportService diagnosisReportService;

    @GetMapping("/device/{deviceId}")
    public DeviceNode getDeviceById(@PathVariable String deviceId) {
        return knowledgeGraphService.findDeviceByDeviceId(deviceId);
    }

    @GetMapping("/fault/{faultId}")
    public FaultNode getFaultById(@PathVariable String faultId) {
        return knowledgeGraphService.findFaultByFaultId(faultId);
    }

    @GetMapping("/faults/{deviceId}")
    public List<FaultNode> getFaultsByDeviceId(@PathVariable String deviceId) {
        return knowledgeGraphService.findFaultsByDeviceId(deviceId);
    }

    @GetMapping("/causes/{faultId}")
    public List<CauseNode> getCausesByFaultId(@PathVariable String faultId) {
        return knowledgeGraphService.findCausesByFaultId(faultId);
    }

    @GetMapping("/solutions/{faultId}")
    public List<SolutionNode> getSolutionsByFaultId(@PathVariable String faultId) {
        return knowledgeGraphService.findSolutionsByFaultId(faultId);
    }

    @GetMapping("/symptoms/{faultId}")
    public List<SymptomNode> getSymptomsByFaultId(@PathVariable String faultId) {
        return knowledgeGraphService.findSymptomsByFaultId(faultId);
    }

    @GetMapping("/maintenances/{deviceId}")
    public List<MaintenanceNode> getMaintenancesByDeviceId(@PathVariable String deviceId) {
        return knowledgeGraphService.findMaintenancesByDeviceId(deviceId);
    }

    @GetMapping("/symptom/faults")
    public List<Map<String, Object>> queryFaultsBySymptom(@RequestParam String symptom,
                                                         @RequestParam(required = false) String deviceType) {
        return diagnosisKnowledgeGraphService.queryPossibleFaultsBySymptoms(Collections.singletonList(symptom), deviceType);
    }

    @GetMapping("/fault/{faultId}/details")
    public Map<String, Object> queryFaultDetails(@PathVariable String faultId) {
        return diagnosisKnowledgeGraphService.queryFaultDetails(faultId);
    }

    @GetMapping("/device-type/{deviceType}/faults")
    public List<Map<String, Object>> queryCommonFaultsByDeviceType(@PathVariable String deviceType) {
        return diagnosisKnowledgeGraphService.queryCommonFaultsByDeviceType(deviceType);
    }

    @GetMapping("/report/anomaly/{anomalyRecordId}")
    public DiagnosisReport getReportByAnomalyRecordId(@PathVariable Long anomalyRecordId) {
        return diagnosisReportService.getByAnomalyRecordId(anomalyRecordId);
    }

    @GetMapping("/report/alarm/{alarmId}")
    public DiagnosisReport getReportByAlarmId(@PathVariable Long alarmId) {
        return diagnosisReportService.getByAlarmId(alarmId);
    }

    @GetMapping("/report/device/{deviceId}")
    public List<DiagnosisReport> getReportsByDeviceId(@PathVariable Long deviceId) {
        return diagnosisReportService.getByDeviceId(deviceId);
    }
}
