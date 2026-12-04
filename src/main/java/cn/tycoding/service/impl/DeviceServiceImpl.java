package cn.tycoding.service.impl;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.mapper.DeviceMapper;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeviceServiceImpl implements DeviceService {

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private DeviceDataService deviceDataService;

    @Override
    public int addDevice(Device device) {
        return deviceMapper.insert(device);
    }

    @Override
    public Device getDeviceById(Long id) {
        return deviceMapper.selectById(id);
    }

    @Override
    public Device getDeviceByCode(String deviceCode) {
        return deviceMapper.selectByDeviceCode(deviceCode);
    }

    @Override
    public int updateDevice(Device device) {
        return deviceMapper.update(device);
    }

    @Override
    public int updateDeviceStatus(Long id, Integer status) {
        return deviceMapper.updateStatus(id, status);
    }

    @Override
    public int refreshStatusesFromAlarms(List<Long> deviceIds) {
        if (deviceIds.isEmpty()) {
            return 0;
        }
        return deviceMapper.refreshStatusesFromAlarms(deviceIds);
    }

    @Override
    public int deleteDevice(Long id) {
        return deviceMapper.delete(id);
    }

    @Override
    public List<Device> getAllDevices() {
        return deviceMapper.selectAll();
    }

    @Override
    public List<Device> getDevicesByType(String deviceType) {
        return deviceMapper.selectByDeviceType(deviceType);
    }

    @Override
    public List<Device> getDevicesByWorkshop(String workshop) {
        return deviceMapper.selectByWorkshop(workshop);
    }

    @Override
    public Map<String, Object> queryDevices(String deviceCode, String deviceType, String workshop, Integer status, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, size);
        int offset = (safePage - 1) * safeSize;
        List<Device> devices = deviceMapper.selectDevicePage(deviceCode, deviceType, workshop, status, offset, safeSize);
        long total = deviceMapper.countDevices(deviceCode, deviceType, workshop, status);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", devices);
        result.put("total", total);
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    public int addDeviceData(DeviceData deviceData) {
        int result = deviceDataService.saveDeviceData(deviceData);
        cn.tycoding.config.DeviceWebSocketHandler.broadcastDeviceData(deviceData);
        return result;
    }

    @Override
    public List<DeviceData> getDeviceDataByDeviceId(Long deviceId) {
        return deviceDataService.getDeviceDataByDeviceId(deviceId);
    }

    @Override
    public List<DeviceData> getDeviceDataByTimeRange(Long deviceId, String startTime, String endTime) {
        return deviceDataService.getDeviceDataByTimeRange(deviceId, startTime, endTime);
    }
}
