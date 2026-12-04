package cn.tycoding.service.impl;

import cn.tycoding.entity.SystemConfig;
import cn.tycoding.mapper.SystemConfigMapper;
import cn.tycoding.service.SystemConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SystemConfigServiceImpl implements SystemConfigService {

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Override
    public int addSystemConfig(SystemConfig config) {
        config.setStatus(1);
        return systemConfigMapper.insert(config);
    }

    @Override
    public SystemConfig getSystemConfigById(Long id) {
        return systemConfigMapper.selectById(id);
    }

    @Override
    public SystemConfig getSystemConfigByKey(String configKey) {
        return systemConfigMapper.selectByConfigKey(configKey);
    }

    @Override
    public String getConfigValue(String configKey, String defaultValue) {
        SystemConfig config = systemConfigMapper.selectByConfigKey(configKey);
        if (config != null && config.getStatus() == 1) {
            return config.getConfigValue();
        }
        return defaultValue;
    }

    @Override
    public Integer getConfigValueAsInt(String configKey, Integer defaultValue) {
        String value = getConfigValue(configKey, null);
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    @Override
    public Boolean getConfigValueAsBoolean(String configKey, Boolean defaultValue) {
        String value = getConfigValue(configKey, null);
        if (value != null) {
            return Boolean.parseBoolean(value);
        }
        return defaultValue;
    }

    @Override
    public Double getConfigValueAsDouble(String configKey, Double defaultValue) {
        String value = getConfigValue(configKey, null);
        if (value != null) {
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    @Override
    public int updateSystemConfig(SystemConfig config) {
        return systemConfigMapper.update(config);
    }

    @Override
    public int updateConfigValue(String configKey, String configValue) {
        SystemConfig config = systemConfigMapper.selectByConfigKey(configKey);
        if (config != null) {
            config.setConfigValue(configValue);
            return systemConfigMapper.update(config);
        }
        return 0;
    }

    @Override
    @Transactional
    public Map<String, Object> batchUpdateConfigs(Map<String, String> configMap) {
        Map<String, Object> result = new HashMap<>();
        int successCount = 0;
        int failCount = 0;

        for (Map.Entry<String, String> entry : configMap.entrySet()) {
            int updated = updateConfigValue(entry.getKey(), entry.getValue());
            if (updated > 0) {
                successCount++;
            } else {
                failCount++;
            }
        }

        result.put("success", true);
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        return result;
    }

    @Override
    public int updateSystemConfigStatus(Long id, Integer status) {
        return systemConfigMapper.updateStatus(id, status);
    }

    @Override
    public int deleteSystemConfig(Long id) {
        return systemConfigMapper.delete(id);
    }

    @Override
    public List<SystemConfig> getAllSystemConfigs() {
        return systemConfigMapper.selectAll();
    }

    @Override
    public List<SystemConfig> getSystemConfigsByType(String configType) {
        return systemConfigMapper.selectByConfigType(configType);
    }

    @Override
    public List<SystemConfig> getSystemConfigsByStatus(Integer status) {
        return systemConfigMapper.selectByStatus(status);
    }

    @Override
    @Transactional
    public Map<String, Object> initDefaultConfigs() {
        Map<String, Object> result = new HashMap<>();
        int successCount = 0;

        Map<String, Map<String, String>> defaultConfigs = new HashMap<>();

        Map<String, String> alertConfig = new HashMap<>();
        alertConfig.put("name", "告警温度阈值");
        alertConfig.put("type", "ALERT");
        alertConfig.put("description", "设备温度告警阈值(摄氏度)");
        alertConfig.put("value", "80");
        defaultConfigs.put("alert.temperature.threshold", alertConfig);

        Map<String, String> vibrationConfig = new HashMap<>();
        vibrationConfig.put("name", "告警振动阈值");
        vibrationConfig.put("type", "ALERT");
        vibrationConfig.put("description", "设备振动告警阈值(g)");
        vibrationConfig.put("value", "10");
        defaultConfigs.put("alert.vibration.threshold", vibrationConfig);

        Map<String, String> alertSoundConfig = new HashMap<>();
        alertSoundConfig.put("name", "声音告警");
        alertSoundConfig.put("type", "ALERT");
        alertSoundConfig.put("description", "是否启用声音告警");
        alertSoundConfig.put("value", "true");
        defaultConfigs.put("alert.sound.enabled", alertSoundConfig);

        Map<String, String> dataCollectionConfig = new HashMap<>();
        dataCollectionConfig.put("name", "数据采集频率");
        dataCollectionConfig.put("type", "DATA_COLLECTION");
        dataCollectionConfig.put("description", "数据采集频率(秒)");
        dataCollectionConfig.put("value", "60");
        defaultConfigs.put("data.collection.interval", dataCollectionConfig);

        Map<String, String> dataRetentionConfig = new HashMap<>();
        dataRetentionConfig.put("name", "数据保留天数");
        dataRetentionConfig.put("type", "DATA_COLLECTION");
        dataRetentionConfig.put("description", "数据保留天数");
        dataRetentionConfig.put("value", "90");
        defaultConfigs.put("data.retention.days", dataRetentionConfig);

        Map<String, String> sessionTimeoutConfig = new HashMap<>();
        sessionTimeoutConfig.put("name", "会话超时时间");
        sessionTimeoutConfig.put("type", "SYSTEM");
        sessionTimeoutConfig.put("description", "会话超时时间(分钟)");
        sessionTimeoutConfig.put("value", "30");
        defaultConfigs.put("system.session.timeout", sessionTimeoutConfig);

        for (Map.Entry<String, Map<String, String>> entry : defaultConfigs.entrySet()) {
            String key = entry.getKey();
            Map<String, String> configInfo = entry.getValue();

            SystemConfig existingConfig = systemConfigMapper.selectByConfigKey(key);
            if (existingConfig == null) {
                SystemConfig newConfig = new SystemConfig();
                newConfig.setConfigKey(key);
                newConfig.setConfigValue(configInfo.get("value"));
                newConfig.setConfigName(configInfo.get("name"));
                newConfig.setConfigType(configInfo.get("type"));
                newConfig.setDescription(configInfo.get("description"));
                newConfig.setStatus(1);
                systemConfigMapper.insert(newConfig);
                successCount++;
            }
        }

        result.put("success", true);
        result.put("message", "默认配置初始化完成");
        result.put("initCount", successCount);
        return result;
    }
}
