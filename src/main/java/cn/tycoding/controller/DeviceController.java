package cn.tycoding.controller;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/device")
public class DeviceController {

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private AnomalyDetectionService anomalyDetectionService;

    /**
     * 统一设备分页查询入口
     */
    @GetMapping("/list")
    public Object getAllDevices(@RequestParam(value = "deviceCode", required = false) String deviceCode,
                                @RequestParam(value = "type", required = false) String type,
                                @RequestParam(value = "workshop", required = false) String workshop,
                                @RequestParam(value = "status", required = false) Integer status,
                                @RequestParam(value = "page", required = false) Integer page,
                                @RequestParam(value = "size", required = false) Integer size) {
        if (page == null && size == null && isBlank(deviceCode) && isBlank(type) && isBlank(workshop) && status == null) {
            return deviceService.getAllDevices();
        }
        int safePage = page == null ? 1 : page;
        int safeSize = size == null ? 10 : size;
        Map<String, Object> result = deviceService.queryDevices(deviceCode, type, workshop, status, safePage, safeSize);
        result.put("deviceCode", deviceCode);
        result.put("type", type);
        result.put("workshop", workshop);
        result.put("status", status);
        return result;
    }

    /**
     * 根据ID获取设备
     */
    @GetMapping("/get/{id}")
    public Device getDeviceById(@PathVariable Long id) {
        return deviceService.getDeviceById(id);
    }

    /**
     * 添加设备
     */
    @PostMapping("/add")
    public int addDevice(@RequestBody Device device) {
        return deviceService.addDevice(device);
    }

    /**
     * 更新设备
     */
    @PutMapping("/update")
    public int updateDevice(@RequestBody Device device) {
        return deviceService.updateDevice(device);
    }

    /**
     * 更新设备运行状态
     */
    @PutMapping("/updateStatus/{id}")
    public int updateDeviceStatus(@PathVariable Long id, @RequestParam Integer status) {
        return deviceService.updateDeviceStatus(id, status);
    }

    /**
     * 删除设备
     */
    @DeleteMapping("/delete/{id}")
    public int deleteDevice(@PathVariable Long id) {
        return deviceService.deleteDevice(id);
    }

    /**
     * 添加设备数据并检测异常
     */
    @PostMapping("/addData")
    public int addDeviceData(@RequestBody DeviceData deviceData) {
        int result = deviceService.addDeviceData(deviceData);

        Device device = deviceService.getDeviceById(deviceData.getDeviceId());
        if (device != null) {
            anomalyDetectionService.detectAnomaly(deviceData, device.getDeviceType());
        }

        return result;
    }

    /**
     * 获取设备数据
     */
    @GetMapping("/data/{deviceId}")
    public List<DeviceData> getDeviceData(@PathVariable Long deviceId) {
        return deviceService.getDeviceDataByDeviceId(deviceId);
    }

    /**
     * 根据时间范围获取设备数据
     */
    @GetMapping("/data/latest/{deviceId}")
    public DeviceData getLatestDeviceData(@PathVariable Long deviceId) {
        List<DeviceData> rows = deviceService.getDeviceDataByDeviceId(deviceId);
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        return rows.get(0);
    }

    @GetMapping("/data/range")
    public List<DeviceData> getDeviceDataByTimeRange(@RequestParam Long deviceId,
                                                     @RequestParam String startTime,
                                                     @RequestParam String endTime) {
        return deviceService.getDeviceDataByTimeRange(deviceId, startTime, endTime);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().length() == 0;
    }
}
