package cn.tycoding.service.impl;

import cn.tycoding.entity.AlertThreshold;
import cn.tycoding.mapper.AlertThresholdMapper;
import cn.tycoding.service.AlertThresholdService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertThresholdServiceImpl implements AlertThresholdService {

    @Autowired
    private AlertThresholdMapper alertThresholdMapper;

    @Override
    public int addAlertThreshold(AlertThreshold threshold) {
        threshold.setStatus(1); // 1-启用
        return alertThresholdMapper.insert(threshold);
    }

    @Override
    public AlertThreshold getAlertThresholdById(Long id) {
        return alertThresholdMapper.selectById(id);
    }

    @Override
    public AlertThreshold getAlertThresholdByDeviceCodeAndParameter(String deviceCode, String parameterName) {
        return alertThresholdMapper.selectByDeviceCodeAndParameter(deviceCode, parameterName);
    }

    @Override
    public AlertThreshold getAlertThresholdByDeviceTypeAndParameter(String deviceType, String parameterName) {
        return alertThresholdMapper.selectByDeviceTypeAndParameter(deviceType, parameterName);
    }

    @Override
    public int updateAlertThreshold(AlertThreshold threshold) {
        return alertThresholdMapper.update(threshold);
    }

    @Override
    public int updateAlertThresholdStatus(Long id, Integer status) {
        return alertThresholdMapper.updateStatus(id, status);
    }

    @Override
    public int deleteAlertThreshold(Long id) {
        return alertThresholdMapper.delete(id);
    }

    @Override
    public List<AlertThreshold> getAllAlertThresholds() {
        return alertThresholdMapper.selectAll();
    }

    @Override
    public List<AlertThreshold> getAlertThresholdsByDeviceCode(String deviceCode) {
        return alertThresholdMapper.selectByDeviceCode(deviceCode);
    }

    @Override
    public List<AlertThreshold> getAlertThresholdsByDeviceType(String deviceType) {
        return alertThresholdMapper.selectByDeviceType(deviceType);
    }

    @Override
    public List<AlertThreshold> getAlertThresholdsByStatus(Integer status) {
        return alertThresholdMapper.selectByStatus(status);
    }
}