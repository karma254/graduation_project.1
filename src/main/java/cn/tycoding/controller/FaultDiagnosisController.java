package cn.tycoding.controller;

import cn.tycoding.entity.FaultNode;
import cn.tycoding.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fault/diagnosis")
public class FaultDiagnosisController {

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    /**
     * 鏍规嵁鐥囩姸鏌ヨ鍙兘鐨勬晠闅?
     * @param symptom 鐥囩姸鎻忚堪
     * @return 鏁呴殰鍒楄〃锛屾寜鍖归厤搴︽帓搴?
     */
    @GetMapping("/symptom")
    public List<FaultNode> findFaultsBySymptom(@RequestParam("symptom") String symptom) {
        return knowledgeGraphService.findFaultsBySymptom(symptom);
    }

    /**
     * 鏁呴殰璇婃柇
     * @param diagnosisRequest 璇婃柇璇锋眰锛屽寘鍚澶嘔D鍜岀棁鐘跺垪琛?
     * @return 璇婃柇缁撴灉锛屽寘鍚晠闅溿€佸師鍥犲拰瑙ｅ喅鏂规
     */
    @PostMapping("/diagnose")
    public Map<String, Object> diagnoseFault(@RequestBody Map<String, Object> diagnosisRequest) {
        String deviceId = (String) diagnosisRequest.get("deviceId");
        List<String> symptoms = (List<String>) diagnosisRequest.get("symptoms");
        return knowledgeGraphService.diagnoseFault(deviceId, symptoms);
    }

    /**
     * 鏍规嵁鏁呴殰ID鏌ヨ鏁呴殰璇︽儏
     * @param faultId 鏁呴殰ID
     * @return 鏁呴殰璇︽儏锛屽寘鍚晠闅滀俊鎭€佸師鍥犲拰瑙ｅ喅鏂规
     */
    @GetMapping("/fault/detail")
    public Map<String, Object> getFaultDetail(@RequestParam("faultId") String faultId) {
        Map<String, Object> faultDetail = new java.util.HashMap<>();
        faultDetail.put("fault", knowledgeGraphService.findFaultByFaultId(faultId));
        faultDetail.put("causes", knowledgeGraphService.findCausesByFaultId(faultId));
        faultDetail.put("solutions", knowledgeGraphService.findSolutionsByFaultId(faultId));
        faultDetail.put("symptoms", knowledgeGraphService.findSymptomsByFaultId(faultId));
        return faultDetail;
    }

    /**
     * 鏍规嵁璁惧ID鏌ヨ璁惧鐨勬晠闅滃垪琛?
     * @param deviceId 璁惧ID
     * @return 鏁呴殰鍒楄〃
     */
    @GetMapping("/device/faults")
    public List<FaultNode> getDeviceFaults(@RequestParam("deviceId") String deviceId) {
        return knowledgeGraphService.findFaultsByDeviceId(deviceId);
    }

    /**
     * 鍒濆鍖栫煡璇嗗浘璋辨暟鎹?
     * @return 鍒濆鍖栫粨鏋?
     */
    @PostMapping("/init")
    public Map<String, String> initKnowledgeGraph() {
        knowledgeGraphService.initKnowledgeGraph();
        Map<String, String> result = new java.util.HashMap<>();
        result.put("message", "错误?");
        return result;
    }
}