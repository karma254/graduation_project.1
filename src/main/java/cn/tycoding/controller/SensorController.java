package cn.tycoding.controller;

import cn.tycoding.entity.Sensor;
import cn.tycoding.service.SensorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sensor")
public class SensorController {

    @Autowired
    private SensorService sensorService;

    /**
     * 获取所有传感器
     * @return 传感器列表
     */
    @GetMapping("/list")
    public List<Sensor> getAllSensors() {
        return sensorService.getAllSensors();
    }

    /**
     * 根据ID获取传感器
     * @param id 传感器ID
     * @return 传感器信息
     */
    @GetMapping("/get/{id}")
    public Sensor getSensorById(@PathVariable Long id) {
        return sensorService.getSensorById(id);
    }

    /**
     * 根据设备ID获取传感器
     * @param deviceId 设备ID
     * @return 传感器列表
     */
    @GetMapping("/byDevice/{deviceId}")
    public List<Sensor> getSensorsByDeviceId(@PathVariable Long deviceId) {
        return sensorService.getSensorsByDeviceId(deviceId);
    }

    /**
     * 添加传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    @PostMapping("/add")
    public int addSensor(@RequestBody Sensor sensor) {
        return sensorService.addSensor(sensor);
    }

    /**
     * 更新传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateSensor(@RequestBody Sensor sensor) {
        return sensorService.updateSensor(sensor);
    }

    /**
     * 删除传感器
     * @param id 传感器ID
     * @return 影响行数
     */
    @DeleteMapping("/delete/{id}")
    public int deleteSensor(@PathVariable Long id) {
        return sensorService.deleteSensor(id);
    }
}