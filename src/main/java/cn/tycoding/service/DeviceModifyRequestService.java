package cn.tycoding.service;

import cn.tycoding.entity.DeviceModifyRequest;
import java.util.List;

public interface DeviceModifyRequestService {
    /**
     * 提交设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    int submitRequest(DeviceModifyRequest request);

    /**
     * 根据ID查询设备修改申请
     * @param id 申请ID
     * @return 设备修改申请
     */
    DeviceModifyRequest getRequestById(Long id);

    /**
     * 根据设备ID查询设备修改申请
     * @param deviceId 设备ID
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> getRequestsByDeviceId(Long deviceId);

    /**
     * 根据用户ID查询设备修改申请
     * @param userId 用户ID
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> getRequestsByUserId(Long userId);

    /**
     * 处理设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    int handleRequest(DeviceModifyRequest request);

    /**
     * 查询所有设备修改申请
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> getAllRequests();

    /**
     * 根据状态查询设备修改申请
     * @param status 状态
     * @return 设备修改申请列表
     */
    List<DeviceModifyRequest> getRequestsByStatus(Integer status);
}