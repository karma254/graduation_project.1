package cn.tycoding.service.impl;

import cn.tycoding.entity.DeviceModifyRequest;
import cn.tycoding.mapper.DeviceModifyRequestMapper;
import cn.tycoding.service.DeviceModifyRequestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeviceModifyRequestServiceImpl implements DeviceModifyRequestService {

    @Autowired
    private DeviceModifyRequestMapper deviceModifyRequestMapper;

    @Override
    public int submitRequest(DeviceModifyRequest request) {
        request.setStatus(1); // 1-待处理
        return deviceModifyRequestMapper.insert(request);
    }

    @Override
    public DeviceModifyRequest getRequestById(Long id) {
        return deviceModifyRequestMapper.selectById(id);
    }

    @Override
    public List<DeviceModifyRequest> getRequestsByDeviceId(Long deviceId) {
        return deviceModifyRequestMapper.selectByDeviceId(deviceId);
    }

    @Override
    public List<DeviceModifyRequest> getRequestsByUserId(Long userId) {
        return deviceModifyRequestMapper.selectByUserId(userId);
    }

    @Override
    public int handleRequest(DeviceModifyRequest request) {
        return deviceModifyRequestMapper.update(request);
    }

    @Override
    public List<DeviceModifyRequest> getAllRequests() {
        return deviceModifyRequestMapper.selectAll();
    }

    @Override
    public List<DeviceModifyRequest> getRequestsByStatus(Integer status) {
        return deviceModifyRequestMapper.selectByStatus(status);
    }
}