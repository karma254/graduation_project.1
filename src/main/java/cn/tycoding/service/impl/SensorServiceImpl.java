package cn.tycoding.service.impl;

import cn.tycoding.entity.Sensor;
import cn.tycoding.mapper.SensorMapper;
import cn.tycoding.service.SensorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SensorServiceImpl implements SensorService {

    @Autowired
    private SensorMapper sensorMapper;

    @Override
    public List<Sensor> getAllSensors() {
        return sensorMapper.selectAll();
    }

    @Override
    public Sensor getSensorById(Long id) {
        return sensorMapper.selectById(id);
    }

    @Override
    public List<Sensor> getSensorsByDeviceId(Long deviceId) {
        return sensorMapper.selectByDeviceId(deviceId);
    }

    @Override
    public int addSensor(Sensor sensor) {
        return sensorMapper.insert(sensor);
    }

    @Override
    public int updateSensor(Sensor sensor) {
        return sensorMapper.update(sensor);
    }

    @Override
    public int deleteSensor(Long id) {
        return sensorMapper.delete(id);
    }
}