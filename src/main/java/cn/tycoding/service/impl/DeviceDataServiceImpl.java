package cn.tycoding.service.impl;

import cn.tycoding.entity.DeviceData;
import cn.tycoding.repository.DeviceDataRepository;
import cn.tycoding.service.DeviceDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service
public class DeviceDataServiceImpl implements DeviceDataService {

    private static final Logger log = LoggerFactory.getLogger(DeviceDataServiceImpl.class);

    private final DeviceDataRepository deviceDataRepository;

    public DeviceDataServiceImpl(DeviceDataRepository deviceDataRepository) {
        this.deviceDataRepository = deviceDataRepository;
    }

    @Override
    public int saveDeviceData(DeviceData deviceData) {
        int rows = deviceDataRepository.save(deviceData);
        log.debug("Saved device data for deviceId={}, rows={}", deviceData.getDeviceId(), rows);
        return rows;
    }

    @Override
    public DeviceData getDeviceDataById(Long id) {
        return deviceDataRepository.findById(id);
    }

    @Override
    public List<DeviceData> getDeviceDataByDeviceId(Long deviceId) {
        return deviceDataRepository.findByDeviceId(deviceId);
    }

    @Override
    public DeviceData getLatestDeviceDataByDeviceId(Long deviceId) {
        return deviceDataRepository.findLatestByDeviceId(deviceId);
    }

    @Override
    public List<DeviceData> getAllDeviceData() {
        return deviceDataRepository.findAll();
    }

    @Override
    public List<DeviceData> getDeviceDataByTimeRange(Long deviceId, String startTime, String endTime) {
        return deviceDataRepository.findByDeviceIdAndTimeRange(deviceId, startTime, endTime);
    }

    @Override
    public int cleanupExpiredData(int retentionDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -retentionDays);
        Date cutoffTime = calendar.getTime();
        int deleted = deviceDataRepository.deleteBefore(cutoffTime);
        log.info("Cleaned expired device_data rows older than {} days, deleted={}", retentionDays, deleted);
        return deleted;
    }
}
