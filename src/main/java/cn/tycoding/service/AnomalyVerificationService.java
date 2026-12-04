package cn.tycoding.service;

import cn.tycoding.entity.AnomalyVerification;
import java.util.List;

public interface AnomalyVerificationService {
    /**
     * 提交异常核实结果
     * @param verification 异常核实信息
     * @return 影响行数
     */
    int submitVerification(AnomalyVerification verification);

    /**
     * 根据ID查询异常核实记录
     * @param id 记录ID
     * @return 异常核实记录
     */
    AnomalyVerification getVerificationById(Long id);

    /**
     * 根据告警ID查询异常核实记录
     * @param alertId 告警ID
     * @return 异常核实记录
     */
    AnomalyVerification getVerificationByAlertId(Long alertId);

    /**
     * 根据异常ID查询异常核实记录
     * @param anomalyId 异常ID
     * @return 异常核实记录
     */
    AnomalyVerification getVerificationByAnomalyId(Long anomalyId);

    /**
     * 根据用户ID查询异常核实记录
     * @param userId 用户ID
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> getVerificationsByUserId(Long userId);

    /**
     * 更新异常核实记录
     * @param verification 异常核实信息
     * @return 影响行数
     */
    int updateVerification(AnomalyVerification verification);

    /**
     * 更新异常核实状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateVerificationStatus(Long id, Integer status);

    /**
     * 查询所有异常核实记录
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> getAllVerifications();

    /**
     * 根据状态查询异常核实记录
     * @param status 状态
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> getVerificationsByStatus(Integer status);
}