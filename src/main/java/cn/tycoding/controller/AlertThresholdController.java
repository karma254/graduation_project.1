package cn.tycoding.controller;

import cn.tycoding.entity.AlertThreshold;
import cn.tycoding.service.AlertThresholdService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alert/threshold")
public class AlertThresholdController {

    @Autowired
    private AlertThresholdService alertThresholdService;

    /**
     * 添加预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    @PostMapping("/add")
    public int addAlertThreshold(@RequestBody AlertThreshold threshold) {
        return alertThresholdService.addAlertThreshold(threshold);
    }

    /**
     * 根据ID查询预警阈值
     * @param id 阈值ID
     * @return 预警阈值
     */
    @GetMapping("/get/{id}")
    public AlertThreshold getAlertThresholdById(@PathVariable Long id) {
        return alertThresholdService.getAlertThresholdById(id);
    }

    /**
     * 根据设备编码和参数名查询预警阈值
     * @param deviceCode 设备编码
     * @param parameterName 参数名
     * @return 预警阈值
     */
    @GetMapping("/device")
    public AlertThreshold getAlertThresholdByDeviceCodeAndParameter(
            @RequestParam("deviceCode") String deviceCode,
            @RequestParam("parameterName") String parameterName) {
        return alertThresholdService.getAlertThresholdByDeviceCodeAndParameter(deviceCode, parameterName);
    }

    /**
     * 根据设备类型和参数名查询预警阈值
     * @param deviceType 设备类型
     * @param parameterName 参数名
     * @return 预警阈值
     */
    @GetMapping("/type")
    public AlertThreshold getAlertThresholdByDeviceTypeAndParameter(
            @RequestParam("deviceType") String deviceType,
            @RequestParam("parameterName") String parameterName) {
        return alertThresholdService.getAlertThresholdByDeviceTypeAndParameter(deviceType, parameterName);
    }

    /**
     * 更新预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateAlertThreshold(@RequestBody AlertThreshold threshold) {
        return alertThresholdService.updateAlertThreshold(threshold);
    }

    /**
     * 更新预警阈值状态
     * @param id 阈值ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    public int updateAlertThresholdStatus(@PathVariable Long id, @PathVariable Integer status) {
        return alertThresholdService.updateAlertThresholdStatus(id, status);
    }

    /**
     * 删除预警阈值
     * @param id 阈值ID
     * @return 影响行数
     */
    @DeleteMapping("/delete/{id}")
    public int deleteAlertThreshold(@PathVariable Long id) {
        return alertThresholdService.deleteAlertThreshold(id);
    }

    /**
     * 查询所有预警阈值
     * @return 预警阈值列表
     */
    @GetMapping("/list")
    public List<AlertThreshold> getAllAlertThresholds() {
        return alertThresholdService.getAllAlertThresholds();
    }

    /**
     * 根据设备编码查询预警阈值
     * @param deviceCode 设备编码
     * @return 预警阈值列表
     */
    @GetMapping("/device/list/{deviceCode}")
    public List<AlertThreshold> getAlertThresholdsByDeviceCode(@PathVariable String deviceCode) {
        return alertThresholdService.getAlertThresholdsByDeviceCode(deviceCode);
    }

    /**
     * 根据设备类型查询预警阈值
     * @param deviceType 设备类型
     * @return 预警阈值列表
     */
    @GetMapping("/type/list/{deviceType}")
    public List<AlertThreshold> getAlertThresholdsByDeviceType(@PathVariable String deviceType) {
        return alertThresholdService.getAlertThresholdsByDeviceType(deviceType);
    }

    /**
     * 根据状态查询预警阈值
     * @param status 状态
     * @return 预警阈值列表
     */
    @GetMapping("/status/list/{status}")
    public List<AlertThreshold> getAlertThresholdsByStatus(@PathVariable Integer status) {
        return alertThresholdService.getAlertThresholdsByStatus(status);
    }
}