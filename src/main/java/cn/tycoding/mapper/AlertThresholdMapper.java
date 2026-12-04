package cn.tycoding.mapper;

import cn.tycoding.entity.AlertThreshold;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AlertThresholdMapper {
    /**
     * 插入预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    int insert(AlertThreshold threshold);

    /**
     * 根据ID查询预警阈值
     * @param id 阈值ID
     * @return 预警阈值
     */
    AlertThreshold selectById(Long id);

    /**
     * 根据设备编码和参数名查询预警阈值
     * @param deviceCode 设备编码
     * @param parameterName 参数名
     * @return 预警阈值
     */
    AlertThreshold selectByDeviceCodeAndParameter(@Param("deviceCode") String deviceCode, @Param("parameterName") String parameterName);

    /**
     * 根据设备类型和参数名查询预警阈值
     * @param deviceType 设备类型
     * @param parameterName 参数名
     * @return 预警阈值
     */
    AlertThreshold selectByDeviceTypeAndParameter(@Param("deviceType") String deviceType, @Param("parameterName") String parameterName);

    /**
     * 更新预警阈值
     * @param threshold 预警阈值
     * @return 影响行数
     */
    int update(AlertThreshold threshold);

    /**
     * 更新预警阈值状态
     * @param id 阈值ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 删除预警阈值
     * @param id 阈值ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 查询所有预警阈值
     * @return 预警阈值列表
     */
    List<AlertThreshold> selectAll();

    /**
     * 根据设备编码查询预警阈值
     * @param deviceCode 设备编码
     * @return 预警阈值列表
     */
    List<AlertThreshold> selectByDeviceCode(String deviceCode);

    /**
     * 根据设备类型查询预警阈值
     * @param deviceType 设备类型
     * @return 预警阈值列表
     */
    List<AlertThreshold> selectByDeviceType(String deviceType);

    /**
     * 根据状态查询预警阈值
     * @param status 状态
     * @return 预警阈值列表
     */
    List<AlertThreshold> selectByStatus(Integer status);
}