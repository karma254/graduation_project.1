package cn.tycoding.service;

import cn.tycoding.entity.DeviceData;

import java.util.List;

public interface DeviceDataService {

    int saveDeviceData(DeviceData deviceData);

    DeviceData getDeviceDataById(Long id);

    List<DeviceData> getDeviceDataByDeviceId(Long deviceId);

    DeviceData getLatestDeviceDataByDeviceId(Long deviceId);

    List<DeviceData> getAllDeviceData();

    List<DeviceData> getDeviceDataByTimeRange(Long deviceId, String startTime, String endTime);

    int cleanupExpiredData(int retentionDays);
}
