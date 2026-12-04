package cn.tycoding.service.impl;

import cn.tycoding.entity.MaintenanceRecord;
import cn.tycoding.mapper.MaintenanceRecordMapper;
import cn.tycoding.service.MaintenanceRecordService;

import java.util.List;

public class MaintenanceRecordServiceImpl implements MaintenanceRecordService {

    private final MaintenanceRecordMapper maintenanceRecordMapper;

    public MaintenanceRecordServiceImpl(MaintenanceRecordMapper maintenanceRecordMapper) {
        this.maintenanceRecordMapper = maintenanceRecordMapper;
    }

    @Override
    public int addMaintenanceRecord(MaintenanceRecord record) {
        record.setStatus(1); // 1-已完成
        return maintenanceRecordMapper.insert(record);
    }

    @Override
    public MaintenanceRecord getMaintenanceRecordById(Long id) {
        return maintenanceRecordMapper.selectById(id);
    }

    @Override
    public List<MaintenanceRecord> getMaintenanceRecordsByDeviceId(Long deviceId) {
        return maintenanceRecordMapper.selectByDeviceId(deviceId);
    }

    @Override
    public List<MaintenanceRecord> getMaintenanceRecordsByDeviceCode(String deviceCode) {
        return maintenanceRecordMapper.selectByDeviceCode(deviceCode);
    }

    @Override
    public int updateMaintenanceRecord(MaintenanceRecord record) {
        return maintenanceRecordMapper.update(record);
    }

    @Override
    public int updateMaintenanceRecordStatus(Long id, Integer status) {
        return maintenanceRecordMapper.updateStatus(id, status);
    }

    @Override
    public List<MaintenanceRecord> getAllMaintenanceRecords() {
        return maintenanceRecordMapper.selectAll();
    }

    @Override
    public List<MaintenanceRecord> getMaintenanceRecordsByStatus(Integer status) {
        return maintenanceRecordMapper.selectByStatus(status);
    }

    @Override
    public List<MaintenanceRecord> getMaintenanceRecordsByTimeRange(String startTime, String endTime) {
        return maintenanceRecordMapper.selectByTimeRange(startTime, endTime);
    }
}
