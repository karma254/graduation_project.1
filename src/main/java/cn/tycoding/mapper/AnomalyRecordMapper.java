package cn.tycoding.mapper;

import cn.tycoding.entity.AnomalyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnomalyRecordMapper {
    /**
     * 插入异常记录
     * @param anomalyRecord 异常记录
     * @return 影响行数
     */
    int insert(AnomalyRecord anomalyRecord);

    /**
     * 根据ID查询异常记录
     * @param id 异常记录ID
     * @return 异常记录
     */
    AnomalyRecord selectById(Long id);

    /**
     * 根据设备ID查询异常记录
     * @param deviceId 设备ID
     * @return 异常记录列表
     */
    List<AnomalyRecord> selectByDeviceId(Long deviceId);

    /**
     * 更新异常记录状态
     * @param id 异常记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 查询所有异常记录
     * @return 异常记录列表
     */
    List<AnomalyRecord> selectAll();

    /**
     * 根据时间范围查询异常记录
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    List<AnomalyRecord> selectByTimeRange(@Param("startTime") String startTime, @Param("endTime") String endTime);

    /**
     * 根据设备ID和时间范围查询异常记录
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 异常记录列表
     */
    List<AnomalyRecord> selectByDeviceIdAndTimeRange(@Param("deviceId") Long deviceId, @Param("startTime") String startTime, @Param("endTime") String endTime);

    /**
     * 根据异常类型查询异常记录
     * @param anomalyType 异常类型
     * @return 异常记录列表
     */
    List<AnomalyRecord> selectByAnomalyType(String anomalyType);

    /**
     * 统计设备异常数量
     * @return 设备异常统计列表
     */
    List<java.util.Map<String, Object>> countByDevice();

    /**
     * 统计异常类型数量
     * @return 异常类型统计列表
     */
    List<java.util.Map<String, Object>> countByAnomalyType();

    /**
     * 统计时间范围内的异常数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 时间范围内的异常统计列表
     */
    List<java.util.Map<String, Object>> countByTimeRange(@Param("startTime") String startTime, @Param("endTime") String endTime);
}
