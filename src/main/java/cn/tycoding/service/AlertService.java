package cn.tycoding.service;

import cn.tycoding.entity.Alert;
import java.util.Date;
import java.util.List;

public interface AlertService {
    /**
     * 查询所有告警
     * @return 告警列表
     */
    List<Alert> getAllAlerts();

    /**
     * 根据状态查询告警
     * @param status 状态
     * @return 告警列表
     */
    List<Alert> getAlertsByStatus(Integer status);

    /**
     * 根据设备ID查询告警
     * @param deviceId 设备ID
     * @return 告警列表
     */
    List<Alert> getAlertsByDeviceId(Long deviceId);

    /**
     * 根据告警类型查询告警
     * @param alertType 告警类型
     * @return 告警列表
     */
    List<Alert> getAlertsByAlertType(String alertType);

    /**
     * 根据ID查询告警
     * @param id 告警ID
     * @return 告警信息
     */
    Alert getAlertById(Long id);

    /**
     * 更新告警状态
     * @param id 告警ID
     * @param status 状态
     * @return 影响行数
     */
    int updateAlertStatus(Long id, Integer status);

    /**
     * 处理告警
     * @param id 告警ID
     * @param handler 处理人
     * @param handleRemark 处理备注
     * @return 影响行数
     */
    int handleAlert(Long id, String handler, String handleRemark);

    /**
     * Handle every currently unhandled alert in one transaction boundary.
     */
    int handleAllUnhandledAlerts(String handler, String handleRemark);

    /**
     * Count alerts by processing status.
     */
    long countByStatus(Integer status);

    Alert createAlertForAnomaly(Long anomalyId, Integer alertLevel, Date alertTime, String alertMessage);
}
