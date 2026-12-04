package cn.tycoding.controller;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/device/status")
public class DeviceStatusController {

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private DeviceDataService deviceDataService;

    @GetMapping("/all")
    public List<Map<String, Object>> getAllDeviceStatus() {
        return deviceService.getAllDevices().stream()
                .map(this::buildStatusMap)
                .collect(Collectors.toList());
    }

    @GetMapping("/workshop")
    public List<Map<String, Object>> getDeviceStatusByWorkshop(@RequestParam("workshop") String workshop) {
        return deviceService.getDevicesByWorkshop(workshop).stream()
                .map(this::buildStatusMap)
                .collect(Collectors.toList());
    }

    @GetMapping("/type")
    public List<Map<String, Object>> getDeviceStatusByType(@RequestParam("deviceType") String deviceType) {
        return deviceService.getDevicesByType(deviceType).stream()
                .map(this::buildStatusMap)
                .collect(Collectors.toList());
    }

    private Map<String, Object> buildStatusMap(Device device) {
        DeviceData latestData = findLatestData(device.getId());
        Integer runtimeStatus = resolveRuntimeStatus(device, latestData);

        Map<String, Object> statusMap = new LinkedHashMap<>();
        statusMap.put("id", device.getId());
        statusMap.put("deviceCode", device.getDeviceCode());
        statusMap.put("deviceName", device.getDeviceName());
        statusMap.put("deviceType", device.getDeviceType());
        statusMap.put("workshop", device.getWorkshop());
        statusMap.put("status", runtimeStatus);
        statusMap.put("statusText", getStatusText(runtimeStatus));
        statusMap.put("statusColor", getStatusColor(runtimeStatus));
        statusMap.put("lastUpdateTime", formatDate(latestData == null ? device.getUpdateTime() : latestData.getCollectTime()));

        if (latestData != null) {
            statusMap.put("temperature", latestData.getTemperature());
            statusMap.put("pressure", latestData.getPressure());
            statusMap.put("vibration", latestData.getVibration());
            statusMap.put("humidity", latestData.getHumidity());
            statusMap.put("current", latestData.getCurrent());
            statusMap.put("voltage", latestData.getVoltage());
        }
        return statusMap;
    }

    private DeviceData findLatestData(Long deviceId) {
        if (deviceId == null) {
            return null;
        }
        return deviceDataService.getLatestDeviceDataByDeviceId(deviceId);
    }

    private Integer resolveRuntimeStatus(Device device, DeviceData latestData) {
        Integer savedStatus = device == null ? null : device.getStatus();
        if (Integer.valueOf(2).equals(savedStatus)) {
            return 2;
        }
        if (latestData == null || latestData.getCollectTime() == null) {
            return savedStatus == null ? 0 : savedStatus;
        }
        if (isFaultTelemetry(latestData)) {
            return 2;
        }
        return 1;
    }

    private boolean isFaultTelemetry(DeviceData data) {
        return greaterThan(data.getTemperature(), 80)
                || lessThan(data.getTemperature(), 0)
                || greaterThan(data.getVibration(), 8)
                || greaterThan(data.getPressure(), 10)
                || lessThan(data.getPressure(), 0)
                || greaterThan(data.getCurrent(), 30)
                || greaterThan(data.getVoltage(), 260)
                || lessThan(data.getVoltage(), 180);
    }

    private boolean greaterThan(Double value, double threshold) {
        return value != null && value > threshold;
    }

    private boolean lessThan(Double value, double threshold) {
        return value != null && value < threshold;
    }

    private String getStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case 0:
                return "离线";
            case 1:
                return "在线";
            case 2:
                return "故障";
            default:
                return "未知";
        }
    }

    private String getStatusColor(Integer status) {
        if (status == null) {
            return "gray";
        }
        switch (status) {
            case 0:
                return "gray";
            case 1:
                return "green";
            case 2:
                return "red";
            default:
                return "gray";
        }
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }
}
