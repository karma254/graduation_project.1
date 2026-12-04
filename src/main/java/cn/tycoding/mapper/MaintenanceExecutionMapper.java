package cn.tycoding.mapper;

import cn.tycoding.entity.MaintenanceExecution;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface MaintenanceExecutionMapper {
    /**
     * 插入维修方案执行记录
     * @param execution 维修方案执行记录
     * @return 影响行数
     */
    int insert(MaintenanceExecution execution);

    /**
     * 根据ID查询维修方案执行记录
     * @param id 记录ID
     * @return 维修方案执行记录
     */
    MaintenanceExecution selectById(Long id);

    /**
     * 根据设备ID查询维修方案执行记录
     * @param deviceId 设备ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> selectByDeviceId(Long deviceId);

    /**
     * 根据故障ID查询维修方案执行记录
     * @param faultId 故障ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> selectByFaultId(Long faultId);

    /**
     * 根据用户ID查询维修方案执行记录
     * @param userId 用户ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> selectByUserId(Long userId);

    List<MaintenanceExecution> selectByTaskId(Long taskId);

    /**
     * 更新维修方案执行记录
     * @param execution 维修方案执行记录
     * @return 影响行数
     */
    int update(MaintenanceExecution execution);

    int updateDetailsIfEditable(MaintenanceExecution execution);

    int submitIfEditable(@Param("id") Long id, @Param("executionResult") String executionResult,
                         @Param("remark") String remark);

    int reviewIfPending(@Param("id") Long id, @Param("reviewerId") Long reviewerId,
                        @Param("nextStatus") Integer nextStatus, @Param("reviewResult") Integer reviewResult,
                        @Param("reviewRemark") String reviewRemark);

    /**
     * 更新维修方案执行状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 查询所有维修方案执行记录
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> selectAll();

    /**
     * 根据状态查询维修方案执行记录
     * @param status 状态
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> selectByStatus(Integer status);

    int countListRows(@Param("status") Integer status, @Param("deviceCode") String deviceCode,
                      @Param("userId") Long userId);

    List<Map<String, Object>> selectListRows(@Param("status") Integer status,
                                             @Param("deviceCode") String deviceCode,
                                             @Param("userId") Long userId,
                                             @Param("offset") long offset,
                                             @Param("pageSize") int pageSize);
}
