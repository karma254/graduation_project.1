package cn.tycoding.service;

import cn.tycoding.entity.MaintenanceTask;

import java.util.List;

public interface MaintenanceTaskService {
    int generateDueTasks();

    int createTask(MaintenanceTask task);

    MaintenanceTask getTaskById(Long id);

    List<MaintenanceTask> getAllTasks(Long deviceId, String status, String startTime, String endTime);

    int executeTask(Long id, String executor, String executionResult, String remark);

    int cancelTask(Long id);
}
