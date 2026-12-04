package cn.tycoding.mapper;

import cn.tycoding.entity.DeviceModifyRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DeviceModifyRequestMapper {
    /**
     * 插入设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    int insert(DeviceModifyRequest request);

    /**
     * 根据ID查询设备修改申请
     * @param id 申请ID
     * @return 设备修改申请
     */
    DeviceModifyRequest selectById(Long id);

    /**
     * 根据设备ID查询设备修改申请
     * @param deviceId 设备ID
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> selectByDeviceId(Long deviceId);

    /**
     * 根据用户ID查询设备修改申请
     * @param userId 用户ID
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> selectByUserId(Long userId);

    /**
     * 更新设备修改申请状态
     * @param id 申请ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 更新设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    int update(DeviceModifyRequest request);

    /**
     * 查询所有设备修改申请
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> selectAll();

    /**
     * 根据状态查询设备修改申请
     * @param status 状态
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> selectByStatus(Integer status);
}