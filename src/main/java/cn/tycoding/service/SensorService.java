package cn.tycoding.service;

import cn.tycoding.entity.Sensor;

import java.util.List;

public interface SensorService {
    /**
     * 查询所有传感器
     * @return 传感器列表
     */
    List<Sensor> getAllSensors();

    /**
     * 根据ID查询传感器
     * @param id 传感器ID
     * @return 传感器信息
     */
    Sensor getSensorById(Long id);

    /**
     * 根据设备ID查询传感器
     * @param deviceId 设备ID
     * @return 传感器列表
     */
    List<Sensor> getSensorsByDeviceId(Long deviceId);

    /**
     * 添加传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    int addSensor(Sensor sensor);

    /**
     * 更新传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    int updateSensor(Sensor sensor);

    /**
     * 删除传感器
     * @param id 传感器ID
     * @return 影响行数
     */
    int deleteSensor(Long id);
}