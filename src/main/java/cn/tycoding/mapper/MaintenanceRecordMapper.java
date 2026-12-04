package cn.tycoding.mapper;

import cn.tycoding.entity.MaintenanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MaintenanceRecordMapper {
    /**
     * 插入维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    int insert(MaintenanceRecord record);

    /**
     * 根据ID查询维修记录
     * @param id 记录ID
     * @return 维修记录
     */
    MaintenanceRecord selectById(Long id);

    /**
     * 根据设备ID查询维修记录
     * @param deviceId 设备ID
     * @return 维修记录列表
     */
    List<MaintenanceRecord> selectByDeviceId(Long deviceId);

    /**
     * 根据设备编码查询维修记录
     * @param deviceCode 设备编码
     * @return 维修记录列表
     */
    List<MaintenanceRecord> selectByDeviceCode(String deviceCode);

    /**
     * 更新维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    int update(MaintenanceRecord record);

    /**
     * 更新维修记录状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 查询所有维修记录
     * @return 维修记录列表
     */
    List<MaintenanceRecord> selectAll();

    /**
     * 根据状态查询维修记录
     * @param status 状态
     * @return 维修记录列表
     */
    List<MaintenanceRecord> selectByStatus(Integer status);

    /**
     * 根据时间范围查询维修记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 维修记录列表
     */
    List<MaintenanceRecord> selectByTimeRange(@Param("startTime") String startTime, @Param("endTime") String endTime);
}