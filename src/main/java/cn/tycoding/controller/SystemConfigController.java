package cn.tycoding.controller;

import cn.tycoding.entity.SystemConfig;
import cn.tycoding.service.SystemConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/config")
public class SystemConfigController {

    @Autowired
    private SystemConfigService systemConfigService;

    /**
     * 添加系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    @PostMapping("/add")
    public int addSystemConfig(@RequestBody SystemConfig config) {
        return systemConfigService.addSystemConfig(config);
    }

    /**
     * 根据ID查询系统配置
     * @param id 配置ID
     * @return 系统配置
     */
    @GetMapping("/get/{id}")
    public SystemConfig getSystemConfigById(@PathVariable Long id) {
        return systemConfigService.getSystemConfigById(id);
    }

    /**
     * 根据配置键查询系统配置
     * @param configKey 配置键
     * @return 系统配置
     */
    @GetMapping("/key/{configKey}")
    public SystemConfig getSystemConfigByKey(@PathVariable String configKey) {
        return systemConfigService.getSystemConfigByKey(configKey);
    }

    /**
     * 根据配置键获取配置值
     * @param configKey 配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    @GetMapping("/value/{configKey}")
    public String getConfigValue(
            @PathVariable String configKey,
            @RequestParam(value = "defaultValue", required = false) String defaultValue) {
        return systemConfigService.getConfigValue(configKey, defaultValue);
    }

    /**
     * 更新系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateSystemConfig(@RequestBody SystemConfig config) {
        return systemConfigService.updateSystemConfig(config);
    }

    /**
     * 更新系统配置值
     * @param configKey 配置键
     * @param configValue 配置值
     * @return 影响行数
     */
    @PutMapping("/value")
    public int updateConfigValue(
            @RequestParam("configKey") String configKey,
            @RequestParam("configValue") String configValue) {
        return systemConfigService.updateConfigValue(configKey, configValue);
    }

    /**
     * 批量更新系统配置
     * @param configMap 配置键值对
     * @return 更新结果
     */
    @PutMapping("/batch")
    public Map<String, Object> batchUpdateConfigs(@RequestBody Map<String, String> configMap) {
        return systemConfigService.batchUpdateConfigs(configMap);
    }

    /**
     * 更新系统配置状态
     * @param id 配置ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    public int updateSystemConfigStatus(@PathVariable Long id, @PathVariable Integer status) {
        return systemConfigService.updateSystemConfigStatus(id, status);
    }

    /**
     * 删除系统配置
     * @param id 配置ID
     * @return 影响行数
     */
    @DeleteMapping("/delete/{id}")
    public int deleteSystemConfig(@PathVariable Long id) {
        return systemConfigService.deleteSystemConfig(id);
    }

    /**
     * 查询所有系统配置
     * @return 系统配置列表
     */
    @GetMapping("/list")
    public List<SystemConfig> getAllSystemConfigs() {
        return systemConfigService.getAllSystemConfigs();
    }

    /**
     * 根据配置类型查询系统配置
     * @param configType 配置类型
     * @return 系统配置列表
     */
    @GetMapping("/type/{configType}")
    public List<SystemConfig> getSystemConfigsByType(@PathVariable String configType) {
        return systemConfigService.getSystemConfigsByType(configType);
    }

    /**
     * 根据状态查询系统配置
     * @param status 状态
     * @return 系统配置列表
     */
    @GetMapping("/status/list/{status}")
    public List<SystemConfig> getSystemConfigsByStatus(@PathVariable Integer status) {
        return systemConfigService.getSystemConfigsByStatus(status);
    }

    /**
     * 初始化默认配置
     * @return 初始化结果
     */
    @PostMapping("/init")
    public Map<String, Object> initDefaultConfigs() {
        return systemConfigService.initDefaultConfigs();
    }
}