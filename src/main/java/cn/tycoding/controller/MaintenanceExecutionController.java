package cn.tycoding.controller;

import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.Task;
import cn.tycoding.entity.User;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.TaskService;
import cn.tycoding.service.WorkflowHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping({"/api/maintenance/execution", "/api/maintenance-execution"})
public class MaintenanceExecutionController {

    private static final int ROLE_ADMIN = 1;
    private static final int ROLE_LEADER = 2;
    private static final int ROLE_MAINTENANCE = 3;

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_EXECUTING = 1;
    private static final int STATUS_PENDING_REVIEW = 2;
    private static final int STATUS_CLOSED = 4;
    private static final int STATUS_REWORK = 5;

    @Autowired
    private MaintenanceExecutionService maintenanceExecutionService;

    @Autowired
    private TaskService taskService;

    @Autowired(required = false)
    private WorkflowHistoryService workflowHistoryService;

    /**
     * A new execution must be bound to a maintenance task owned by the current
     * maintenance user. The server, rather than the browser, chooses userId.
     */
    @PostMapping({"/start", "/create"})
    @Transactional
    public int startExecution(@RequestBody MaintenanceExecution execution,
                              HttpServletRequest request) {
        User currentUser = requireMaintenance(currentUser(request));
        Task task = requireAssignedMaintenanceTask(execution.getTaskId(), currentUser);
        if (!Integer.valueOf(STATUS_PENDING).equals(task.getStatus())) {
            throw badRequest("该任务已经开始，请继续处理现有维修执行记录");
        }
        alignExecutionWithTask(execution, task);
        execution.setUserId(currentUser.getId());
        execution.setReviewerId(null);
        execution.setReviewResult(null);
        execution.setReviewRemark(null);
        execution.setReviewTime(null);
        List<MaintenanceExecution> earlier = maintenanceExecutionService.getExecutionsByTaskId(task.getId());
        if (earlier != null && !earlier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该任务已有维修执行记录");
        }
        if (taskService.claimTaskForExecution(task.getId(), currentUser.getId()) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该任务已被其他请求开始执行");
        }
        int rows = maintenanceExecutionService.startExecution(execution);
        if (rows > 0 && workflowHistoryService != null) {
            workflowHistoryService.event(task.getAlarmId(), task.getId(), execution.getId(),
                    "EXECUTION_STARTED", currentUser.getId(), task.getStatus(), STATUS_EXECUTING, null);
        }
        return rows;
    }

    /** Completing work submits it for review; it does not close the task. */
    @PutMapping("/complete")
    @Transactional
    public int completeExecution(@RequestParam("id") Long id,
                                 @RequestParam("executionResult") String executionResult,
                                 @RequestParam(value = "remark", defaultValue = "") String remark,
                                 HttpServletRequest request) {
        User currentUser = requireMaintenance(currentUser(request));
        MaintenanceExecution execution = getExecutionOrThrow(id);
        requireOwner(currentUser, execution);
        if (!Integer.valueOf(STATUS_EXECUTING).equals(execution.getStatus())
                && !Integer.valueOf(STATUS_REWORK).equals(execution.getStatus())) {
            throw badRequest("只有执行中或退回整改的维修记录可以提交复核");
        }
        if (executionResult == null || executionResult.trim().isEmpty()) {
            throw badRequest("维修结果不能为空");
        }
        int rows = maintenanceExecutionService.completeExecution(id, executionResult.trim(), remark);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "维修状态已变化，请刷新后重试");
        }
        if (rows > 0 && workflowHistoryService != null) {
            workflowHistoryService.event(null, execution.getTaskId(), id, "EXECUTION_SUBMITTED",
                    currentUser.getId(), execution.getStatus(), STATUS_PENDING_REVIEW, remark);
        }
        return rows;
    }

    /** Managers review the submitted result and are the only roles that close it. */
    @PutMapping("/review/{id}")
    @Transactional
    public int reviewExecution(@PathVariable("id") Long id,
                               @RequestParam("approved") boolean approved,
                               @RequestParam(value = "remark", defaultValue = "") String remark,
                               HttpServletRequest request) {
        User reviewer = currentUser(request);
        requireManager(reviewer);
        MaintenanceExecution execution = getExecutionOrThrow(id);
        if (!Integer.valueOf(STATUS_PENDING_REVIEW).equals(execution.getStatus())) {
            throw badRequest("只有待复核的维修记录可以审核");
        }
        if (!approved && (remark == null || remark.trim().isEmpty())) {
            throw badRequest("退回整改时必须填写原因");
        }
        Task linkedTask = execution.getTaskId() == null ? null : taskService.getTaskById(execution.getTaskId());
        int rows = maintenanceExecutionService.reviewExecution(id, reviewer.getId(), approved, remark);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "维修已被其他请求复核，请刷新后重试");
        }
        if (rows > 0 && execution.getTaskId() != null) {
            taskService.updateTaskStatus(execution.getTaskId(), approved ? 2 : STATUS_EXECUTING);
        }
        if (rows > 0 && workflowHistoryService != null) {
            workflowHistoryService.review(execution, reviewer.getId(), approved, remark);
            if (linkedTask != null && approved) {
                workflowHistoryService.event(linkedTask.getAlarmId(), linkedTask.getId(), id,
                        "TASK_STATUS_CHANGED", reviewer.getId(), linkedTask.getStatus(), 2,
                        "维修复核通过后自动完成");
            }
        }
        return rows;
    }

    @GetMapping("/{id}/reviews")
    public List<Map<String, Object>> reviewHistory(@PathVariable("id") Long id,
                                                   HttpServletRequest request) {
        MaintenanceExecution execution = getExecutionOrThrow(id);
        requireExecutionAccess(currentUser(request), execution);
        return workflowHistoryService.reviews(id);
    }

    @GetMapping("/get/{id}")
    public MaintenanceExecution getExecutionById(@PathVariable("id") Long id,
                                                  HttpServletRequest request) {
        User currentUser = currentUser(request);
        MaintenanceExecution execution = getExecutionOrThrow(id);
        requireExecutionAccess(currentUser, execution);
        return execution;
    }

    @GetMapping("/device/{deviceId}")
    public List<MaintenanceExecution> getExecutionsByDeviceId(@PathVariable("deviceId") Long deviceId,
                                                               HttpServletRequest request) {
        return visibleExecutions(currentUser(request),
                maintenanceExecutionService.getExecutionsByDeviceId(deviceId));
    }

    @GetMapping("/fault/{faultId}")
    public List<MaintenanceExecution> getExecutionsByFaultId(@PathVariable("faultId") Long faultId,
                                                              HttpServletRequest request) {
        return visibleExecutions(currentUser(request),
                maintenanceExecutionService.getExecutionsByFaultId(faultId));
    }

    @GetMapping("/user/{userId}")
    public List<MaintenanceExecution> getExecutionsByUserId(@PathVariable("userId") Long userId,
                                                             HttpServletRequest request) {
        User currentUser = currentUser(request);
        if (!isManager(currentUser) && !sameUser(currentUser, userId)) {
            throw forbidden("只能查看自己的维修执行记录");
        }
        return maintenanceExecutionService.getExecutionsByUserId(userId);
    }

    @PutMapping("/update")
    public int updateExecution(@RequestBody MaintenanceExecution submitted,
                               HttpServletRequest request) {
        return updateOwnedExecution(submitted, request);
    }

    @PostMapping("/update")
    public int updateExecutionByPost(@RequestBody MaintenanceExecution submitted,
                                     HttpServletRequest request) {
        return updateOwnedExecution(submitted, request);
    }

    /** Kept for legacy pending rows; arbitrary browser-selected statuses are rejected. */
    @PutMapping("/status/{id}/{status}")
    @Transactional
    public int updateExecutionStatus(@PathVariable("id") Long id,
                                     @PathVariable("status") Integer status,
                                     HttpServletRequest request) {
        User currentUser = requireMaintenance(currentUser(request));
        MaintenanceExecution execution = getExecutionOrThrow(id);
        requireOwner(currentUser, execution);
        if (!Integer.valueOf(STATUS_EXECUTING).equals(status)
                || !Integer.valueOf(STATUS_PENDING).equals(execution.getStatus())) {
            throw badRequest("该状态只能通过完成或复核操作变更");
        }
        if (execution.getTaskId() != null) {
            Task task = requireAssignedMaintenanceTask(execution.getTaskId(), currentUser);
            alignExecutionWithTask(execution, task);
            taskService.updateTaskStatus(task.getId(), STATUS_EXECUTING);
        }
        int rows = maintenanceExecutionService.updateExecutionStatus(id, STATUS_EXECUTING);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "维修状态已变化，请刷新后重试");
        }
        return rows;
    }

    /** List endpoint compatible with the legacy frontend: returns {list,total,pageNum,pageSize}. */
    @GetMapping("/list")
    public Map<String, Object> getAllExecutions(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "deviceCode", required = false) String deviceCode,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        User currentUser = currentUser(request);
        Long ownerId = isManager(currentUser) ? null : requireMaintenance(currentUser).getId();
        int safePageNum = Math.max(pageNum == null ? 1 : pageNum, 1);
        int safePageSize = Math.max(pageSize == null ? 10 : pageSize, 1);
        String codeFilter = deviceCode == null ? null : deviceCode.trim();
        int total = maintenanceExecutionService.countListRows(status, codeFilter, ownerId);
        long offset = (long) (safePageNum - 1) * safePageSize;
        List<Map<String, Object>> rows = offset >= total ? Collections.emptyList()
                : maintenanceExecutionService.getListRows(status, codeFilter, ownerId, offset, safePageSize);

        Map<String, Object> result = new HashMap<>();
        result.put("list", rows);
        result.put("total", total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return result;
    }

    @GetMapping("/status/{status}")
    public List<MaintenanceExecution> getExecutionsByStatus(@PathVariable("status") Integer status,
                                                             HttpServletRequest request) {
        User currentUser = currentUser(request);
        if (isManager(currentUser)) {
            return maintenanceExecutionService.getExecutionsByStatus(status);
        }
        requireMaintenance(currentUser);
        return maintenanceExecutionService.getExecutionsByUserId(currentUser.getId()).stream()
                .filter(item -> status.equals(item.getStatus()))
                .collect(Collectors.toList());
    }

    private int updateOwnedExecution(MaintenanceExecution submitted, HttpServletRequest request) {
        User currentUser = requireMaintenance(currentUser(request));
        if (submitted.getId() == null) {
            throw badRequest("维修执行ID不能为空");
        }
        MaintenanceExecution existing = getExecutionOrThrow(submitted.getId());
        requireOwner(currentUser, existing);
        if (Integer.valueOf(STATUS_PENDING_REVIEW).equals(existing.getStatus())
                || Integer.valueOf(STATUS_CLOSED).equals(existing.getStatus())) {
            throw badRequest("待复核或已关闭的记录不能编辑");
        }

        if (existing.getTaskId() == null && submitted.getTaskId() != null) {
            throw badRequest("历史维修记录不能补绑新的任务，请从任务发起维修");
        }
        if (submitted.getSolutionId() != null) existing.setSolutionId(submitted.getSolutionId());
        if (submitted.getFaultId() != null) existing.setFaultId(submitted.getFaultId());
        if (submitted.getExecutionSteps() != null) existing.setExecutionSteps(submitted.getExecutionSteps());
        if (submitted.getUsedTools() != null) existing.setUsedTools(submitted.getUsedTools());
        if (submitted.getRemark() != null) existing.setRemark(submitted.getRemark());
        existing.setUserId(currentUser.getId());
        int rows = maintenanceExecutionService.updateExecution(existing);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "维修状态已变化，请刷新后重试");
        }
        return rows;
    }

    private List<MaintenanceExecution> visibleExecutions(User currentUser, List<MaintenanceExecution> source) {
        if (isManager(currentUser)) {
            return source;
        }
        requireMaintenance(currentUser);
        return source.stream()
                .filter(item -> sameUser(currentUser, item.getUserId()))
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

    private MaintenanceExecution getExecutionOrThrow(Long id) {
        MaintenanceExecution execution = id == null ? null : maintenanceExecutionService.getExecutionById(id);
        if (execution == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "维修执行记录不存在");
        }
        return execution;
    }

    private Task requireAssignedMaintenanceTask(Long taskId, User user) {
        if (taskId == null) {
            throw badRequest("请选择对应的维修任务");
        }
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "维修任务不存在");
        }
        if (!"1".equals(task.getTaskType()) && !"3".equals(task.getTaskType())) {
            throw badRequest("只能为维修或维护任务创建执行记录");
        }
        if (!sameUser(user, task.getUserId())) {
            throw forbidden("只能执行分配给自己的维修任务");
        }
        if (Integer.valueOf(2).equals(task.getStatus()) || Integer.valueOf(3).equals(task.getStatus())) {
            throw badRequest("已完成或已取消的任务不能再次执行");
        }
        return task;
    }

    private void alignExecutionWithTask(MaintenanceExecution execution, Task task) {
        if (task.getDeviceId() != null && execution.getDeviceId() != null
                && !task.getDeviceId().equals(execution.getDeviceId())) {
            throw badRequest("维修执行设备必须与任务设备一致");
        }
        if (execution.getDeviceId() == null) {
            execution.setDeviceId(task.getDeviceId());
        }
    }

    private void requireExecutionAccess(User user, MaintenanceExecution execution) {
        if (!isManager(user) && !sameUser(user, execution.getUserId())) {
            throw forbidden("只能查看自己的维修执行记录");
        }
    }

    private void requireOwner(User user, MaintenanceExecution execution) {
        if (!sameUser(user, execution.getUserId())) {
            throw forbidden("只有该任务负责人可以操作维修执行记录");
        }
    }

    private User requireMaintenance(User user) {
        if (user == null || !Integer.valueOf(ROLE_MAINTENANCE).equals(user.getRole()) || user.getId() == null) {
            throw forbidden("只有任务负责人本人可以执行维修");
        }
        return user;
    }

    private void requireManager(User user) {
        if (!isManager(user)) {
            throw forbidden("只有管理员或生产班组长可以复核维修结果");
        }
    }

    private boolean isManager(User user) {
        return user != null && (Integer.valueOf(ROLE_ADMIN).equals(user.getRole())
                || Integer.valueOf(ROLE_LEADER).equals(user.getRole()));
    }

    private boolean sameUser(User user, Long userId) {
        return user != null && user.getId() != null && user.getId().equals(userId);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
