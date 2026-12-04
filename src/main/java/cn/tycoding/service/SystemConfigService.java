package cn.tycoding.service;

import cn.tycoding.entity.SystemConfig;
import java.util.List;
import java.util.Map;

public interface SystemConfigService {
    /**
     * 添加系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    int addSystemConfig(SystemConfig config);

    /**
     * 根据ID查询系统配置
     * @param id 配置ID
     * @return 系统配置
     */
    SystemConfig getSystemConfigById(Long id);

    /**
     * 根据配置键查询系统配置
     * @param configKey 配置键
     * @return 系统配置
     */
    SystemConfig getSystemConfigByKey(String configKey);

    /**
     * 根据配置键获取配置值
     * @param configKey 配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    String getConfigValue(String configKey, String defaultValue);

    /**
     * 根据配置键获取配置值（整数）
     * @param configKey 配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    Integer getConfigValueAsInt(String configKey, Integer defaultValue);

    /**
     * 根据配置键获取配置值（布尔）
     * @param configKey 配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    Boolean getConfigValueAsBoolean(String configKey, Boolean defaultValue);

    /**
     * 根据配置键获取配置值（双精度）
     * @param configKey 配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    Double getConfigValueAsDouble(String configKey, Double defaultValue);

    /**
     * 更新系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    int updateSystemConfig(SystemConfig config);

    /**
     * 更新系统配置值
     * @param configKey 配置键
     * @param configValue 配置值
     * @return 影响行数
     */
    int updateConfigValue(String configKey, String configValue);

    /**
     * 批量更新系统配置
     * @param configMap 配置键值对
     * @return 更新结果
     */
    Map<String, Object> batchUpdateConfigs(Map<String, String> configMap);

    /**
     * 更新系统配置状态
     * @param id 配置ID
     * @param status 状态
     * @return 影响行数
     */
    int updateSystemConfigStatus(Long id, Integer status);

    /**
     * 删除系统配置
     * @param id 配置ID
     * @return 影响行数
     */
    int deleteSystemConfig(Long id);

    /**
     * 查询所有系统配置
     * @return 系统配置列表
     */
    List<SystemConfig> getAllSystemConfigs();

    /**
     * 根据配置类型查询系统配置
     * @param configType 配置类型
     * @return 系统配置列表
     */
    List<SystemConfig> getSystemConfigsByType(String configType);

    /**
     * 根据状态查询系统配置
     * @param status 状态
     * @return 系统配置列表
     */
    List<SystemConfig> getSystemConfigsByStatus(Integer status);

    /**
     * 初始化默认配置
     * @return 初始化结果
     */
    Map<String, Object> initDefaultConfigs();
}