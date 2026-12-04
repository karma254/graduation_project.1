package cn.tycoding.mapper;

import cn.tycoding.entity.Sensor;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SensorMapper {
    /**
     * 查询所有传感器
     * @return 传感器列表
     */
    List<Sensor> selectAll();

    /**
     * 根据ID查询传感器
     * @param id 传感器ID
     * @return 传感器信息
     */
    Sensor selectById(Long id);

    /**
     * 根据设备ID查询传感器
     * @param deviceId 设备ID
     * @return 传感器列表
     */
    List<Sensor> selectByDeviceId(Long deviceId);

    /**
     * 插入传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    int insert(Sensor sensor);

    /**
     * 更新传感器
     * @param sensor 传感器信息
     * @return 影响行数
     */
    int update(Sensor sensor);

    /**
     * 删除传感器
     * @param id 传感器ID
     * @return 影响行数
     */
    int delete(Long id);
}