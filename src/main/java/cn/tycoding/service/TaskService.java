package cn.tycoding.service;

import cn.tycoding.entity.Task;
import java.util.List;

public interface TaskService {
    /**
     * 添加任务
     * @param task 任务信息
     * @return 影响行数
     */
    int addTask(Task task);

    /**
     * 根据ID查询任务
     * @param id 任务ID
     * @return 任务信息
     */
    Task getTaskById(Long id);

    /**
     * 根据用户ID查询任务
     * @param userId 用户ID
     * @return 任务列表
     */
    List<Task> getTasksByUserId(Long userId);

    /**
     * 根据设备ID查询任务
     * @param deviceId 设备ID
     * @return 任务列表
     */
    List<Task> getTasksByDeviceId(Long deviceId);

    List<Task> getTasksByAlarmId(Long alarmId);

    /**
     * 更新任务状态
     * @param id 任务ID
     * @param status 状态
     * @return 影响行数
     */
    int updateTaskStatus(Long id, Integer status);

    int updateTaskStatusIfCurrent(Long id, Integer expectedStatus, Integer status);

    /** Atomically reserves a pending task for its assigned maintenance worker. */
    int claimTaskForExecution(Long id, Long userId);

    /**
     * 更新任务信息
     * @param task 任务信息
     * @return 影响行数
     */
    int updateTask(Task task);

    int updateTaskIfCurrent(Task task, Integer expectedStatus);

    /**
     * 删除任务
     * @param id 任务ID
     * @return 影响行数
     */
    int deleteTask(Long id);

    /**
     * 查询所有任务
     * @return 任务列表
     */
    List<Task> getAllTasks();

    /**
     * 根据状态查询任务
     * @param status 状态
     * @return 任务列表
     */
    List<Task> getTasksByStatus(Integer status);
}
