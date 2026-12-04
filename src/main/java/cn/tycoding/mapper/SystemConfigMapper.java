package cn.tycoding.mapper;

import cn.tycoding.entity.SystemConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SystemConfigMapper {
    /**
     * 插入系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    int insert(SystemConfig config);

    /**
     * 根据ID查询系统配置
     * @param id 配置ID
     * @return 系统配置
     */
    SystemConfig selectById(Long id);

    /**
     * 根据配置键查询系统配置
     * @param configKey 配置键
     * @return 系统配置
     */
    SystemConfig selectByConfigKey(String configKey);

    /**
     * 更新系统配置
     * @param config 系统配置
     * @return 影响行数
     */
    int update(SystemConfig config);

    /**
     * 更新系统配置状态
     * @param id 配置ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 删除系统配置
     * @param id 配置ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 查询所有系统配置
     * @return 系统配置列表
     */
    List<SystemConfig> selectAll();

    /**
     * 根据配置类型查询系统配置
     * @param configType 配置类型
     * @return 系统配置列表
     */
    List<SystemConfig> selectByConfigType(String configType);

    /**
     * 根据状态查询系统配置
     * @param status 状态
     * @return 系统配置列表
     */
    List<SystemConfig> selectByStatus(Integer status);
}