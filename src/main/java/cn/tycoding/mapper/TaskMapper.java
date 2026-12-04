package cn.tycoding.mapper;

import cn.tycoding.entity.Task;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskMapper {
    /**
     * 插入任务记录
     * @param task 任务记录
     * @return 影响行数
     */
    int insert(Task task);

    /**
     * 根据ID查询任务记录
     * @param id 任务ID
     * @return 任务记录
     */
    Task selectById(Long id);

    /**
     * 根据用户ID查询任务记录
     * @param userId 用户ID
     * @return 任务记录列表
     */
    List<Task> selectByUserId(Long userId);

    /**
     * 根据设备ID查询任务记录
     * @param deviceId 设备ID
     * @return 任务记录列表
     */
    List<Task> selectByDeviceId(Long deviceId);

    List<Task> selectByAlarmId(Long alarmId);

    /**
     * 更新任务状态
     * @param id 任务ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int updateStatusIfCurrent(@Param("id") Long id, @Param("expectedStatus") Integer expectedStatus,
                              @Param("status") Integer status);

    int claimForExecution(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 更新任务记录
     * @param task 任务记录
     * @return 影响行数
     */
    int update(Task task);

    int updateIfCurrent(@Param("task") Task task, @Param("expectedStatus") Integer expectedStatus);

    /**
     * 删除任务记录
     * @param id 任务ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 查询所有任务记录
     * @return 任务记录列表
     */
    List<Task> selectAll();

    /**
     * 根据状态查询任务记录
     * @param status 状态
     * @return 任务记录列表
     */
    List<Task> selectByStatus(Integer status);
}
