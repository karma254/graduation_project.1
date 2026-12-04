package cn.tycoding.service;

import cn.tycoding.entity.MaintenanceExecution;
import java.util.List;
import java.util.Map;

public interface MaintenanceExecutionService {
    /**
     * 开始执行维修方案
     * @param execution 维修方案执行信息
     * @return 影响行数
     */
    int startExecution(MaintenanceExecution execution);

    /**
     * 完成维修方案执行
     * @param id 执行记录ID
     * @param executionResult 执行结果
     * @param remark 备注
     * @return 影响行数
     */
    int completeExecution(Long id, String executionResult, String remark);

    /**
     * 班组长或管理员复核维修结果。
     */
    int reviewExecution(Long id, Long reviewerId, boolean approved, String reviewRemark);

    /**
     * 根据ID查询维修方案执行记录
     * @param id 记录ID
     * @return 维修方案执行记录
     */
    MaintenanceExecution getExecutionById(Long id);

    /**
     * 根据设备ID查询维修方案执行记录
     * @param deviceId 设备ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> getExecutionsByDeviceId(Long deviceId);

    /**
     * 根据故障ID查询维修方案执行记录
     * @param faultId 故障ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> getExecutionsByFaultId(Long faultId);

    /**
     * 根据用户ID查询维修方案执行记录
     * @param userId 用户ID
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> getExecutionsByUserId(Long userId);

    List<MaintenanceExecution> getExecutionsByTaskId(Long taskId);

    /**
     * 更新维修方案执行记录
     * @param execution 维修方案执行信息
     * @return 影响行数
     */
    int updateExecution(MaintenanceExecution execution);

    /**
     * 更新维修方案执行状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateExecutionStatus(Long id, Integer status);

    /**
     * 查询所有维修方案执行记录
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> getAllExecutions();

    /**
     * 根据状态查询维修方案执行记录
     * @param status 状态
     * @return 维修方案执行记录列表
     */
    List<MaintenanceExecution> getExecutionsByStatus(Integer status);

    int countListRows(Integer status, String deviceCode, Long userId);

    List<Map<String, Object>> getListRows(Integer status, String deviceCode, Long userId,
                                           long offset, int pageSize);
}
