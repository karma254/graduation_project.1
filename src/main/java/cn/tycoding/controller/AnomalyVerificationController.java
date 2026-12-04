package cn.tycoding.controller;

import cn.tycoding.entity.AnomalyVerification;
import cn.tycoding.service.AnomalyVerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/anomaly/verification")
public class AnomalyVerificationController {

    @Autowired
    private AnomalyVerificationService anomalyVerificationService;

    /**
     * 提交异常核实结果
     * @param verification 异常核实信息
     * @return 影响行数
     */
    @PostMapping("/submit")
    public int submitVerification(@RequestBody AnomalyVerification verification) {
        return anomalyVerificationService.submitVerification(verification);
    }

    /**
     * 根据ID查询异常核实记录
     * @param id 记录ID
     * @return 异常核实记录
     */
    @GetMapping("/get/{id}")
    public AnomalyVerification getVerificationById(@PathVariable Long id) {
        return anomalyVerificationService.getVerificationById(id);
    }

    /**
     * 根据告警ID查询异常核实记录
     * @param alertId 告警ID
     * @return 异常核实记录
     */
    @GetMapping("/alert/{alertId}")
    public AnomalyVerification getVerificationByAlertId(@PathVariable Long alertId) {
        return anomalyVerificationService.getVerificationByAlertId(alertId);
    }

    /**
     * 根据异常ID查询异常核实记录
     * @param anomalyId 异常ID
     * @return 异常核实记录
     */
    @GetMapping("/anomaly/{anomalyId}")
    public AnomalyVerification getVerificationByAnomalyId(@PathVariable Long anomalyId) {
        return anomalyVerificationService.getVerificationByAnomalyId(anomalyId);
    }

    /**
     * 根据用户ID查询异常核实记录
     * @param userId 用户ID
     * @return 异常核实记录列表
     */
    @GetMapping("/user/{userId}")
    public List<AnomalyVerification> getVerificationsByUserId(@PathVariable Long userId) {
        return anomalyVerificationService.getVerificationsByUserId(userId);
    }

    /**
     * 更新异常核实记录
     * @param verification 异常核实信息
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateVerification(@RequestBody AnomalyVerification verification) {
        return anomalyVerificationService.updateVerification(verification);
    }

    /**
     * 更新异常核实状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    public int updateVerificationStatus(@PathVariable Long id, @PathVariable Integer status) {
        return anomalyVerificationService.updateVerificationStatus(id, status);
    }

    /**
     * 查询所有异常核实记录
     * @return 异常核实记录列表
     */
    @GetMapping("/list")
    public List<AnomalyVerification> getAllVerifications() {
        return anomalyVerificationService.getAllVerifications();
    }

    /**
     * 根据状态查询异常核实记录
     * @param status 状态
     * @return 异常核实记录列表
     */
    @GetMapping("/status/{status}")
    public List<AnomalyVerification> getVerificationsByStatus(@PathVariable Integer status) {
        return anomalyVerificationService.getVerificationsByStatus(status);
    }
}