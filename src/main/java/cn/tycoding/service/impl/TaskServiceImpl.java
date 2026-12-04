package cn.tycoding.service.impl;

import cn.tycoding.entity.Task;
import cn.tycoding.mapper.TaskMapper;
import cn.tycoding.service.TaskService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Override
    public int addTask(Task task) {
        if (task.getStatus() == null) {
            task.setStatus(0);
        }
        return taskMapper.insert(task);
    }

    @Override
    public Task getTaskById(Long id) {
        return taskMapper.selectById(id);
    }

    @Override
    public List<Task> getTasksByUserId(Long userId) {
        return taskMapper.selectByUserId(userId);
    }

    @Override
    public List<Task> getTasksByDeviceId(Long deviceId) {
        return taskMapper.selectByDeviceId(deviceId);
    }

    @Override
    public List<Task> getTasksByAlarmId(Long alarmId) {
        return taskMapper.selectByAlarmId(alarmId);
    }

    @Override
    public int updateTaskStatus(Long id, Integer status) {
        return taskMapper.updateStatus(id, status);
    }

    @Override
    public int updateTaskStatusIfCurrent(Long id, Integer expectedStatus, Integer status) {
        return taskMapper.updateStatusIfCurrent(id, expectedStatus, status);
    }

    @Override
    public int claimTaskForExecution(Long id, Long userId) {
        return taskMapper.claimForExecution(id, userId);
    }

    @Override
    public int updateTask(Task task) {
        return taskMapper.update(task);
    }

    @Override
    public int updateTaskIfCurrent(Task task, Integer expectedStatus) {
        return taskMapper.updateIfCurrent(task, expectedStatus);
    }

    @Override
    public int deleteTask(Long id) {
        return taskMapper.delete(id);
    }

    @Override
    public List<Task> getAllTasks() {
        return taskMapper.selectAll();
    }

    @Override
    public List<Task> getTasksByStatus(Integer status) {
        return taskMapper.selectByStatus(status);
    }
}
