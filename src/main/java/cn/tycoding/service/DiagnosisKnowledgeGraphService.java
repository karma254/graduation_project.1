package cn.tycoding.service;

import java.util.List;
import java.util.Map;

public interface DiagnosisKnowledgeGraphService {

    List<String> extractSymptoms(String anomalyType);

    List<Map<String, Object>> queryPossibleFaultsBySymptoms(List<String> symptoms, String deviceType);

    Map<String, Object> queryFaultDetails(String faultId);

    List<Map<String, Object>> queryCommonFaultsByDeviceType(String deviceType);
}
