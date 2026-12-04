package cn.tycoding.controller;

import cn.tycoding.entity.MaintenanceRecord;
import cn.tycoding.service.MaintenanceRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/maintenance/record")
public class MaintenanceRecordController {

    @Autowired
    private MaintenanceRecordService maintenanceRecordService;

    /**
     * 添加维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    @PostMapping("/add")
    public int addMaintenanceRecord(@RequestBody MaintenanceRecord record) {
        return maintenanceRecordService.addMaintenanceRecord(record);
    }

    /**
     * 根据ID查询维修记录
     * @param id 记录ID
     * @return 维修记录
     */
    @GetMapping("/get/{id}")
    public MaintenanceRecord getMaintenanceRecordById(@RequestParam("id") Long id) {
        return maintenanceRecordService.getMaintenanceRecordById(id);
    }

    /**
     * 根据设备ID查询维修记录
     * @param deviceId 设备ID
     * @return 维修记录列表
     */
    @GetMapping("/device/{deviceId}")
    public List<MaintenanceRecord> getMaintenanceRecordsByDeviceId(@RequestParam("deviceId") Long deviceId) {
        return maintenanceRecordService.getMaintenanceRecordsByDeviceId(deviceId);
    }

    /**
     * 根据设备编码查询维修记录
     * @param deviceCode 设备编码
     * @return 维修记录列表
     */
    @GetMapping("/device/code/{deviceCode}")
    public List<MaintenanceRecord> getMaintenanceRecordsByDeviceCode(@RequestParam("deviceCode") String deviceCode) {
        return maintenanceRecordService.getMaintenanceRecordsByDeviceCode(deviceCode);
    }

    /**
     * 更新维修记录
     * @param record 维修记录
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateMaintenanceRecord(@RequestBody MaintenanceRecord record) {
        return maintenanceRecordService.updateMaintenanceRecord(record);
    }

    /**
     * 更新维修记录状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    public int updateMaintenanceRecordStatus(@RequestParam("id") Long id, @RequestParam("status") Integer status) {
        return maintenanceRecordService.updateMaintenanceRecordStatus(id, status);
    }

    /**
     * 查询所有维修记录
     * @return 维修记录列表
     */
    @GetMapping("/list")
    public List<MaintenanceRecord> getAllMaintenanceRecords() {
        return maintenanceRecordService.getAllMaintenanceRecords();
    }

    /**
     * 根据状态查询维修记录
     * @param status 状态
     * @return 维修记录列表
     */
    @GetMapping("/status/{status}")
    public List<MaintenanceRecord> getMaintenanceRecordsByStatus(@RequestParam("status") Integer status) {
        return maintenanceRecordService.getMaintenanceRecordsByStatus(status);
    }

    /**
     * 根据时间范围查询维修记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 维修记录列表
     */
    @GetMapping("/timeRange")
    public List<MaintenanceRecord> getMaintenanceRecordsByTimeRange(
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        return maintenanceRecordService.getMaintenanceRecordsByTimeRange(startTime, endTime);
    }
}