package cn.tycoding.service;

import cn.tycoding.entity.AlertThreshold;
import java.util.List;

public interface AlertThresholdService {
    /**
     * 添加预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    int addAlertThreshold(AlertThreshold threshold);

    /**
     * 根据ID查询预警阈值
     * @param id 阈值ID
     * @return 预警阈值
     */
    AlertThreshold getAlertThresholdById(Long id);

    /**
     * 根据设备编码和参数名查询预警阈值
     * @param deviceCode 设备编码
     * @param parameterName 参数名
     * @return 预警阈值
     */
    AlertThreshold getAlertThresholdByDeviceCodeAndParameter(String deviceCode, String parameterName);

    /**
     * 根据设备类型和参数名查询预警阈值
     * @param deviceType 设备类型
     * @param parameterName 参数名
     * @return 预警阈值
     */
    AlertThreshold getAlertThresholdByDeviceTypeAndParameter(String deviceType, String parameterName);

    /**
     * 更新预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    int updateAlertThreshold(AlertThreshold threshold);

    /**
     * 更新预警阈值状态
     * @param id 阈值ID
     * @param status 状态
     * @return 影响行数
     */
    int updateAlertThresholdStatus(Long id, Integer status);

    /**
     * 删除预警阈值
     * @param id 阈值ID
     * @return 影响行数
     */
    int deleteAlertThreshold(Long id);

    /**
     * 查询所有预警阈值
     * @return 预警阈值列表
     */
    List<AlertThreshold> getAllAlertThresholds();

    /**
     * 根据设备编码查询预警阈值
     * @param deviceCode 设备编码
     * @return 预警阈值列表
     */
    List<AlertThreshold> getAlertThresholdsByDeviceCode(String deviceCode);

    /**
     * 根据设备类型查询预警阈值
     * @param deviceType 设备类型
     * @return 预警阈值列表
     */
    List<AlertThreshold> getAlertThresholdsByDeviceType(String deviceType);

    /**
     * 根据状态查询预警阈值
     * @param status 状态
     * @return 预警阈值列表
     */
    List<AlertThreshold> getAlertThresholdsByStatus(Integer status);
}