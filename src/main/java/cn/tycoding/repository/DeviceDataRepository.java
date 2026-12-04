package cn.tycoding.repository;

import cn.tycoding.entity.DeviceData;

import java.util.Date;
import java.util.List;

public interface DeviceDataRepository {

    int save(DeviceData deviceData);

    DeviceData findById(Long id);

    List<DeviceData> findByDeviceId(Long deviceId);

    DeviceData findLatestByDeviceId(Long deviceId);

    List<DeviceData> findAll();

    List<DeviceData> findByDeviceIdAndTimeRange(Long deviceId, String startTime, String endTime);

    int deleteBefore(Date cutoffTime);
}
