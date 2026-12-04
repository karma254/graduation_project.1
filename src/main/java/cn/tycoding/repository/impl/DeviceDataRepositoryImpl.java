package cn.tycoding.repository.impl;

import cn.tycoding.entity.DeviceData;
import cn.tycoding.mapper.DeviceDataMapper;
import cn.tycoding.repository.DeviceDataRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public class DeviceDataRepositoryImpl implements DeviceDataRepository {

    private final DeviceDataMapper deviceDataMapper;
    private final JdbcTemplate jdbcTemplate;

    public DeviceDataRepositoryImpl(DeviceDataMapper deviceDataMapper, JdbcTemplate jdbcTemplate) {
        this.deviceDataMapper = deviceDataMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int save(DeviceData deviceData) {
        return deviceDataMapper.insert(deviceData);
    }

    @Override
    public DeviceData findById(Long id) {
        return deviceDataMapper.selectById(id);
    }

    @Override
    public List<DeviceData> findByDeviceId(Long deviceId) {
        return deviceDataMapper.selectByDeviceId(deviceId);
    }

    @Override
    public DeviceData findLatestByDeviceId(Long deviceId) {
        return deviceDataMapper.selectLatestByDeviceId(deviceId);
    }

    @Override
    public List<DeviceData> findAll() {
        return deviceDataMapper.selectAll();
    }

    @Override
    public List<DeviceData> findByDeviceIdAndTimeRange(Long deviceId, String startTime, String endTime) {
        return deviceDataMapper.selectByDeviceIdAndTimeRange(deviceId, startTime, endTime);
    }

    @Override
    public int deleteBefore(Date cutoffTime) {
        return jdbcTemplate.update("DELETE FROM device_data WHERE collect_time < ?", cutoffTime);
    }
}
