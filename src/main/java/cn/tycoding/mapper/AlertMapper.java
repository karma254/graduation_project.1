package cn.tycoding.mapper;

import cn.tycoding.entity.Alert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AlertMapper {
    /**
     * 插入告警记录
     * @param alert 告警记录
     * @return 影响行数
     */
    int insert(Alert alert);

    /**
     * 根据ID查询告警记录
     * @param id 告警记录ID
     * @return 告警记录
     */
    Alert selectById(Long id);

    /**
     * 根据异常ID查询告警记录
     * @param anomalyId 异常ID
     * @return 告警记录
     */
    Alert selectByAnomalyId(Long anomalyId);

    /**
     * 根据设备ID查询告警记录
     * @param deviceId 设备ID
     * @return 告警记录列表
     */
    List<Alert> selectByDeviceId(Long deviceId);

    /**
     * 根据告警类型查询告警记录
     * @param alertType 告警类型
     * @return 告警记录列表
     */
    List<Alert> selectByAlertType(String alertType);

    /**
     * 更新告警记录状态
     * @param id 告警记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * Batch update alert records by status.
     */
    int updateStatusByCurrentStatus(@Param("fromStatus") Integer fromStatus, @Param("toStatus") Integer toStatus,
                                    @Param("handler") String handler, @Param("handleTime") String handleTime,
                                    @Param("handleRemark") String handleRemark);

    /**
     * Count alert records by status.
     */
    long countByStatus(@Param("status") Integer status);

    /**
     * 更新告警处理信息
     * @param id 告警记录ID
     * @param handler 处理人
     * @param handleTime 处理时间
     * @param handleRemark 处理备注
     * @return 影响行数
     */
    int updateHandleInfo(@Param("id") Long id, @Param("handler") String handler, 
                         @Param("handleTime") String handleTime, @Param("handleRemark") String handleRemark);

    /**
     * 查询所有告警记录
     * @return 告警记录列表
     */
    List<Alert> selectAll();

    /**
     * 根据状态查询告警记录
     * @param status 状态
     * @return 告警记录列表
     */
    List<Alert> selectByStatus(Integer status);
}
