package cn.tycoding.service;

import cn.tycoding.entity.MaintenanceRecord;
import java.util.List;

public interface MaintenanceRecordService {
    /**
     * 添加维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    int addMaintenanceRecord(MaintenanceRecord record);

    /**
     * 根据ID查询维修记录
     * @param id 记录ID
     * @return 维修记录
     */
    MaintenanceRecord getMaintenanceRecordById(Long id);

    /**
     * 根据设备ID查询维修记录
     * @param deviceId 设备ID
     * @return 维修记录列表
     */
    List<MaintenanceRecord> getMaintenanceRecordsByDeviceId(Long deviceId);

    /**
     * 根据设备编码查询维修记录
     * @param deviceCode 设备编码
     * @return 维修记录列表
     */
    List<MaintenanceRecord> getMaintenanceRecordsByDeviceCode(String deviceCode);

    /**
     * 更新维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    int updateMaintenanceRecord(MaintenanceRecord record);

    /**
     * 更新维修记录状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateMaintenanceRecordStatus(Long id, Integer status);

    /**
     * 查询所有维修记录
     * @return 维修记录列表
     */
    List<MaintenanceRecord> getAllMaintenanceRecords();

    /**
     * 根据状态查询维修记录
     * @param status 状态
     * @return 维修记录列表
     */
    List<MaintenanceRecord> getMaintenanceRecordsByStatus(Integer status);

    /**
     * 根据时间范围查询维修记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 维修记录列表
     */
    List<MaintenanceRecord> getMaintenanceRecordsByTimeRange(String startTime, String endTime);
}