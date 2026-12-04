package cn.tycoding.controller;

import cn.tycoding.entity.Task;
import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.User;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.TaskService;
import cn.tycoding.service.UserService;
import cn.tycoding.service.WorkflowHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/task")
public class TaskController {

    private static final int ROLE_ADMIN = 1;
    private static final int ROLE_LEADER = 2;
    private static final int ROLE_MAINTENANCE = 3;
    private static final int ROLE_OPERATOR = 4;

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserService userService;

    @Autowired
    private AlarmService alarmService;

    @Autowired
    private MaintenanceExecutionService maintenanceExecutionService;

    @Autowired(required = false)
    private WorkflowHistoryService workflowHistoryService;

    /**
     * 添加任务
     * @param task 任务信息
     * @return 影响行数
     */
    @PostMapping("/add")
    @Transactional
    public int addTask(@RequestBody Task task, HttpServletRequest request) {
        User actor = currentUser(request);
        requireManager(actor);
        if (isMaintenanceTask(task)) {
            if (task.getStatus() != null && task.getStatus() != 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "维修任务须从待处理状态创建");
            }
            task.setStatus(0);
        }
        validateAssignee(task);
        validateAlarmLink(task);
        int rows = taskService.addTask(task);
        if (rows > 0 && task.getId() != null && workflowHistoryService != null) {
            workflowHistoryService.event(task.getAlarmId(), task.getId(), null, "TASK_CREATED",
                    actor.getId(), null, task.getStatus(), task.getTaskName());
        }
        return rows;
    }

    /**
     * 兼容前端旧调用路径
     */
    @PostMapping("/create")
    @Transactional
    public int createTask(@RequestBody Task task, HttpServletRequest request) {
        return addTask(task, request);
    }

    /**
     * 根据ID查询任务
     * @param id 任务ID
     * @return 任务信息
     */
    @GetMapping("/get/{id}")
    public Task getTaskById(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = currentUser(request);
        Task task = getTaskOrThrow(id);
        requireTaskAccess(currentUser, task);
        return task;
    }

    /**
     * 根据用户ID查询任务
     * @param userId 用户ID
     * @return 任务列表
     */
    @GetMapping("/user/{userId}")
    public List<Task> getTasksByUserId(@PathVariable Long userId, HttpServletRequest request) {
        User currentUser = currentUser(request);
        if (!isManager(currentUser) && !sameUser(currentUser, userId)) {
            throw forbidden("只能查看分配给自己的任务");
        }
        return taskService.getTasksByUserId(userId);
    }

    /**
     * 根据设备ID查询任务
     * @param deviceId 设备ID
     * @return 任务列表
     */
    @GetMapping("/device/{deviceId}")
    public List<Task> getTasksByDeviceId(@PathVariable Long deviceId, HttpServletRequest request) {
        User currentUser = currentUser(request);
        if (isManager(currentUser)) {
            return taskService.getTasksByDeviceId(deviceId);
        }
        return ownTasks(currentUser).stream()
                .filter(task -> deviceId.equals(task.getDeviceId()))
                .collect(Collectors.toList());
    }

    /**
     * 更新任务状态
     * @param id 任务ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    @Transactional
    public int updateTaskStatus(@PathVariable Long id, @PathVariable Integer status,
                                HttpServletRequest request) {
        if (status == null || status < 0 || status > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务状态无效");
        }
        User currentUser = currentUser(request);
        Task existing = getTaskOrThrow(id);
        requireTaskAccess(currentUser, existing);
        if (!isManager(currentUser) && isMaintenanceTask(existing) && (status == 2 || status == 3)) {
            throw forbidden("维修任务关闭或取消需由管理员或生产班组长处理");
        }
        preventReviewBypass(existing, status);
        int rows = taskService.updateTaskStatusIfCurrent(id, existing.getStatus(), status);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "任务状态已变化，请刷新后重试");
        }
        if (rows > 0 && workflowHistoryService != null) {
            workflowHistoryService.event(existing.getAlarmId(), id, null, "TASK_STATUS_CHANGED",
                    currentUser.getId(), existing.getStatus(), status, null);
        }
        return rows;
    }

    /**
     * 更新任务信息
     * @param task 任务信息
     * @return 影响行数
     */
    @PutMapping("/update")
    @Transactional
    public int updateTask(@RequestBody Task task, HttpServletRequest request) {
        if (task.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务ID不能为空");
        }
        User currentUser = currentUser(request);
        Task existing = getTaskOrThrow(task.getId());
        requireTaskAccess(currentUser, existing);
        if (task.getStatus() == null) task.setStatus(existing.getStatus());
        if (task.getStatus() == null || task.getStatus() < 0 || task.getStatus() > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务状态无效");
        }
        if (task.getAlarmId() != null && !task.getAlarmId().equals(existing.getAlarmId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务来源告警不能更改");
        }
        task.setAlarmId(existing.getAlarmId());
        if (isManager(currentUser)) {
            validateAssignee(task);
            if (isMaintenanceTask(task) && !isMaintenanceTask(existing)
                    && !Integer.valueOf(0).equals(task.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "转为维修任务时须保持待处理状态");
            }
            if (isMaintenanceTask(existing) && hasExecution(existing)
                    && (!sameId(task.getUserId(), existing.getUserId())
                    || !sameId(task.getDeviceId(), existing.getDeviceId())
                    || !existing.getTaskType().equals(task.getTaskType()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "维修已经开始，不能更换负责人、设备或任务类型");
            }
        } else {
            if (isMaintenanceTask(existing)
                    && (Integer.valueOf(2).equals(task.getStatus()) || Integer.valueOf(3).equals(task.getStatus()))) {
                throw forbidden("维修任务关闭或取消需由管理员或生产班组长处理");
            }
            task.setUserId(existing.getUserId());
            task.setTaskType(existing.getTaskType());
            task.setDeviceId(existing.getDeviceId());
        }
        preventReviewBypass(existing, task.getStatus());
        int rows = taskService.updateTaskIfCurrent(task, existing.getStatus());
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "任务状态已变化，请刷新后重试");
        }
        if (rows > 0 && workflowHistoryService != null) {
            workflowHistoryService.event(existing.getAlarmId(), task.getId(), null, "TASK_UPDATED",
                    currentUser.getId(), existing.getStatus(), task.getStatus(), task.getRemark());
        }
        return rows;
    }

    /**
     * 兼容前端旧调用方式
     */
    @PostMapping("/update")
    @Transactional
    public int updateTaskByPost(@RequestBody Task task, HttpServletRequest request) {
        return updateTask(task, request);
    }

    /**
     * 删除任务
     * @param id 任务ID
     * @return 影响行数
     */
    @DeleteMapping("/delete/{id}")
    @Transactional
    public int deleteTask(@PathVariable Long id, HttpServletRequest request) {
        requireManager(currentUser(request));
        Task existing = getTaskOrThrow(id);
        if (hasExecution(existing)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "已有维修执行记录的任务不能删除");
        }
        return taskService.deleteTask(id);
    }

    @GetMapping("/timeline/{id}")
    public List<Map<String, Object>> timeline(@PathVariable Long id, HttpServletRequest request) {
        Task task = getTaskOrThrow(id);
        requireTaskAccess(currentUser(request), task);
        Alarm alarm = task.getAlarmId() == null ? null : alarmService.getAlarmById(task.getAlarmId());
        List<MaintenanceExecution> executions = maintenanceExecutionService.getExecutionsByTaskId(id);
        return workflowHistoryService.taskTimeline(task, alarm,
                executions == null ? new ArrayList<>() : executions);
    }

    @GetMapping("/alarm/{alarmId}")
    public List<Task> tasksForAlarm(@PathVariable Long alarmId, HttpServletRequest request) {
        User actor = currentUser(request);
        List<Task> source = isManager(actor) ? taskService.getTasksByAlarmId(alarmId) : ownTasks(actor);
        if (source == null) return new ArrayList<>();
        return source.stream().filter(task -> alarmId.equals(task.getAlarmId()))
                .collect(Collectors.toList());
    }

    /**
     * 查询所有任务
     * @return 任务列表
     */
    @GetMapping("/list")
    public List<Task> getAllTasks(HttpServletRequest request) {
        User currentUser = currentUser(request);
        return isManager(currentUser) ? taskService.getAllTasks() : ownTasks(currentUser);
    }

    /**
     * 根据状态查询任务
     * @param status 状态
     * @return 任务列表
     */
    @GetMapping("/status/{status}")
    public List<Task> getTasksByStatus(@PathVariable Integer status, HttpServletRequest request) {
        User currentUser = currentUser(request);
        if (isManager(currentUser)) {
            return taskService.getTasksByStatus(status);
        }
        return ownTasks(currentUser).stream()
                .filter(task -> status.equals(task.getStatus()))
                .collect(Collectors.toList());
    }

    @GetMapping("/assignees")
    public List<Map<String, Object>> getAssignableUsers(HttpServletRequest request) {
        requireManager(currentUser(request));
        List<User> users = new ArrayList<>();
        addUsers(users, userService.findByRole(ROLE_MAINTENANCE));
        addUsers(users, userService.findByRole(ROLE_OPERATOR));
        return users.stream()
                .filter(user -> user.getStatus() == null || user.getStatus() == 1)
                .map(this::toAssignee)
                .collect(Collectors.toList());
    }

    private User currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return user;
    }

    private Task getTaskOrThrow(Long id) {
        Task task = id == null ? null : taskService.getTaskById(id);
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在");
        }
        return task;
    }

    private List<Task> ownTasks(User user) {
        if (user.getId() == null) {
            throw forbidden("当前账号缺少用户标识，无法查询个人任务");
        }
        return taskService.getTasksByUserId(user.getId());
    }

    private void requireTaskAccess(User user, Task task) {
        if (!isManager(user) && !sameUser(user, task.getUserId())) {
            throw forbidden("只能查看或更新分配给自己的任务");
        }
    }

    private void requireManager(User user) {
        if (!isManager(user)) {
            throw forbidden("只有管理员或生产班组长可以管理任务分派");
        }
    }

    private boolean isManager(User user) {
        return user != null && (Integer.valueOf(ROLE_ADMIN).equals(user.getRole())
                || Integer.valueOf(ROLE_LEADER).equals(user.getRole()));
    }

    private boolean sameUser(User user, Long userId) {
        return user != null && user.getId() != null && user.getId().equals(userId);
    }

    private void validateAssignee(Task task) {
        Long userId = task == null ? null : task.getUserId();
        if (userId == null) {
            return;
        }
        User assignee = userService.findById(userId);
        boolean assignableRole = assignee != null
                && (Integer.valueOf(ROLE_MAINTENANCE).equals(assignee.getRole())
                || Integer.valueOf(ROLE_OPERATOR).equals(assignee.getRole()));
        boolean active = assignee != null && (assignee.getStatus() == null || assignee.getStatus() == 1);
        if (!assignableRole || !active) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务负责人必须是启用的运维人员或一线操作工");
        }
        if (isMaintenanceTask(task) && !Integer.valueOf(ROLE_MAINTENANCE).equals(assignee.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "维修或维护任务必须分配给启用的运维人员");
        }
    }

    private boolean isMaintenanceTask(Task task) {
        return task != null && ("1".equals(task.getTaskType()) || "3".equals(task.getTaskType()));
    }

    private void validateAlarmLink(Task task) {
        if (task.getAlarmId() == null) {
            return;
        }
        Alarm alarm = alarmService.getAlarmById(task.getAlarmId());
        if (alarm == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "来源告警不存在");
        }
        if (task.getDeviceId() == null) {
            task.setDeviceId(alarm.getDeviceId());
        }
        if (alarm.getDeviceId() != null && !alarm.getDeviceId().equals(task.getDeviceId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务设备与来源告警设备不一致");
        }
    }

    private boolean hasExecution(Task task) {
        List<MaintenanceExecution> executions = maintenanceExecutionService.getExecutionsByTaskId(task.getId());
        return executions != null && !executions.isEmpty();
    }

    private void preventReviewBypass(Task task, Integer nextStatus) {
        if (!isMaintenanceTask(task) || nextStatus.equals(task.getStatus())) {
            return;
        }
        if (hasExecution(task)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "已有维修执行记录，请通过维修复核流程变更状态");
        }
        if (!Integer.valueOf(3).equals(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "维修任务状态由维修执行和复核流程更新");
        }
    }

    private boolean sameId(Long left, Long right) {
        return left == null ? right == null : left.equals(right);
    }

    private void addUsers(List<User> target, List<User> source) {
        if (source != null) {
            target.addAll(source);
        }
    }

    private Map<String, Object> toAssignee(User user) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        result.put("department", user.getDepartment());
        return result;
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
