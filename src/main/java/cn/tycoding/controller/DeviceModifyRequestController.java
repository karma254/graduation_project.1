package cn.tycoding.controller;

import cn.tycoding.entity.DeviceModifyRequest;
import cn.tycoding.service.DeviceModifyRequestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/device/modify")
public class DeviceModifyRequestController {

    @Autowired
    private DeviceModifyRequestService deviceModifyRequestService;

    /**
     * 提交设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    @PostMapping("/submit")
    public int submitRequest(@RequestBody DeviceModifyRequest request) {
        return deviceModifyRequestService.submitRequest(request);
    }

    /**
     * 根据ID查询设备修改申请
     * @param id 申请ID
     * @return 设备修改申请
     */
    @GetMapping("/get/{id}")
    public DeviceModifyRequest getRequestById(@PathVariable Long id) {
        return deviceModifyRequestService.getRequestById(id);
    }

    /**
     * 根据设备ID查询设备修改申请
     * @param deviceId 设备ID
     * @return 设备修改申请列表
     */
    @GetMapping("/device/{deviceId}")
    public List<DeviceModifyRequest> getRequestsByDeviceId(@PathVariable Long deviceId) {
        return deviceModifyRequestService.getRequestsByDeviceId(deviceId);
    }

    /**
     * 根据用户ID查询设备修改申请
     * @param userId 用户ID
     * @return 设备修改申请列表
     */
    @GetMapping("/user/{userId}")
    public List<DeviceModifyRequest> getRequestsByUserId(@PathVariable Long userId) {
        return deviceModifyRequestService.getRequestsByUserId(userId);
    }

    /**
     * 处理设备修改申请
     * @param request 设备修改申请
     * @return 影响行数
     */
    @PutMapping("/handle")
    public int handleRequest(@RequestBody DeviceModifyRequest request) {
        return deviceModifyRequestService.handleRequest(request);
    }

    /**
     * 查询所有设备修改申请
     * @return 设备修改申请列表
     */
    @GetMapping("/list")
    public List<DeviceModifyRequest> getAllRequests() {
        return deviceModifyRequestService.getAllRequests();
    }

    /**
     * 根据状态查询设备修改申请
     * @param status 状态
     * @return 设备修改申请列表
     */
    @GetMapping("/status/{status}")
    public List<DeviceModifyRequest> getRequestsByStatus(@PathVariable Integer status) {
        return deviceModifyRequestService.getRequestsByStatus(status);
    }
}