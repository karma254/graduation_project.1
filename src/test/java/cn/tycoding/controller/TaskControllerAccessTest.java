package cn.tycoding.controller;

import cn.tycoding.entity.Task;
import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.User;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.TaskService;
import cn.tycoding.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskControllerAccessTest {

    private TaskController controller;
    private TaskService taskService;
    private UserService userService;
    private AlarmService alarmService;
    private MaintenanceExecutionService executionService;

    @BeforeEach
    void setUp() {
        controller = new TaskController();
        taskService = mock(TaskService.class);
        userService = mock(UserService.class);
        alarmService = mock(AlarmService.class);
        executionService = mock(MaintenanceExecutionService.class);
        ReflectionTestUtils.setField(controller, "taskService", taskService);
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "alarmService", alarmService);
        ReflectionTestUtils.setField(controller, "maintenanceExecutionService", executionService);
    }

    @Test
    void workerTaskListIsScopedToCurrentUser() {
        Task ownTask = task(1L, 9L);
        when(taskService.getTasksByUserId(9L)).thenReturn(Collections.singletonList(ownTask));

        List<Task> result = controller.getAllTasks(request(9L, 3));

        assertEquals(Collections.singletonList(ownTask), result);
        verify(taskService).getTasksByUserId(9L);
        verify(taskService, never()).getAllTasks();
    }

    @Test
    void workerCannotReadAnotherUsersTask() {
        when(taskService.getTaskById(22L)).thenReturn(task(22L, 10L));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getTaskById(22L, request(9L, 3)));

        assertEquals(403, error.getStatus().value());
    }

    @Test
    void workerUpdateCannotReassignTask() {
        when(taskService.getTaskById(22L)).thenReturn(task(22L, 9L));
        when(taskService.updateTaskIfCurrent(org.mockito.ArgumentMatchers.any(Task.class),
                org.mockito.ArgumentMatchers.eq(0))).thenReturn(1);
        Task update = task(22L, 77L);

        int rows = controller.updateTask(update, request(9L, 3));

        assertEquals(1, rows);
        assertEquals(9L, update.getUserId());
        verify(taskService).updateTaskIfCurrent(update, 0);
    }

    @Test
    void leaderCanCreateAssignedTask() {
        User assignee = user(9L, 3);
        when(userService.findById(9L)).thenReturn(assignee);
        Task newTask = task(null, 9L);
        when(taskService.addTask(newTask)).thenReturn(1);

        int rows = controller.addTask(newTask, request(2L, 2));

        assertEquals(1, rows);
        verify(taskService).addTask(newTask);
    }

    @Test
    void leaderCanAssignUnassignedRepairAndWorkerCanReadIt() {
        Task existing = task(2L, null);
        existing.setTaskType("1");
        existing.setDeviceId(16L);
        Task assigned = task(2L, 4L);
        assigned.setTaskType("1");
        assigned.setDeviceId(16L);
        when(taskService.getTaskById(2L)).thenReturn(existing);
        when(userService.findById(4L)).thenReturn(user(4L, 3));
        when(executionService.getExecutionsByTaskId(2L)).thenReturn(Collections.emptyList());
        when(taskService.updateTaskIfCurrent(assigned, 0)).thenReturn(1);
        when(taskService.getTasksByUserId(4L)).thenReturn(Collections.singletonList(assigned));

        assertEquals(1, controller.updateTask(assigned, request(5L, 2)));
        assertEquals(Collections.singletonList(assigned), controller.getAllTasks(request(4L, 3)));
        assertEquals(4L, assigned.getUserId());
        verify(taskService).updateTaskIfCurrent(assigned, 0);
        verify(taskService, never()).getAllTasks();
    }

    @Test
    void operatorCannotCreateTaskEvenWhenCallingControllerDirectly() {
        Task newTask = task(null, 9L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.addTask(newTask, request(4L, 4)));

        assertEquals(403, error.getStatus().value());
        verify(taskService, never()).addTask(newTask);
    }

    @Test
    void maintenanceCannotCloseRepairTaskWithoutReview() {
        Task existing = task(22L, 9L);
        existing.setTaskType("1");
        existing.setStatus(1);
        when(taskService.getTaskById(22L)).thenReturn(existing);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateTaskStatus(22L, 2, request(9L, 3)));

        assertEquals(403, error.getStatus().value());
        verify(taskService, never()).updateTaskStatusIfCurrent(22L, 1, 2);
    }

    @Test
    void leaderCannotMarkUnstartedRepairCompleted() {
        Task repair = task(22L, 9L);
        repair.setTaskType("1");
        when(taskService.getTaskById(22L)).thenReturn(repair);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateTaskStatus(22L, 2, request(2L, 2)));

        assertEquals(409, error.getStatus().value());
        verify(taskService, never()).updateTaskStatusIfCurrent(22L, 0, 2);
    }

    @Test
    void workerCannotMarkRepairProcessingWithoutStartingExecution() {
        Task repair = task(22L, 9L);
        repair.setTaskType("1");
        when(taskService.getTaskById(22L)).thenReturn(repair);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateTaskStatus(22L, 1, request(9L, 3)));

        assertEquals(409, error.getStatus().value());
        verify(taskService, never()).updateTaskStatusIfCurrent(22L, 0, 1);
    }

    @Test
    void newRepairTaskMustStartPending() {
        Task repair = task(null, 9L);
        repair.setTaskType("1");
        repair.setStatus(2);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.addTask(repair, request(2L, 2)));

        assertEquals(400, error.getStatus().value());
        verify(taskService, never()).addTask(repair);
    }

    @Test
    void repairTaskCannotBeAssignedToOperator() {
        Task repairTask = task(null, 9L);
        repairTask.setTaskType("1");
        when(userService.findById(9L)).thenReturn(user(9L, 4));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.addTask(repairTask, request(2L, 2)));

        assertEquals(400, error.getStatus().value());
        verify(taskService, never()).addTask(repairTask);
    }

    @Test
    void leaderCanCreateAlarmTaskWhenClientOmitsDeviceId() {
        Task repairTask = task(null, null);
        repairTask.setTaskType("1");
        repairTask.setAlarmId(33L);
        Alarm alarm = new Alarm();
        alarm.setId(33L);
        alarm.setDeviceId(13L);
        when(alarmService.getAlarmById(33L)).thenReturn(alarm);
        when(taskService.addTask(repairTask)).thenReturn(1);

        int rows = controller.addTask(repairTask, request(2L, 2));

        assertEquals(1, rows);
        assertEquals(13L, repairTask.getDeviceId());
        assertEquals(33L, repairTask.getAlarmId());
        verify(taskService).addTask(repairTask);
    }

    @Test
    void sourceAlarmMustExistAndMatchTaskDevice() {
        Task repairTask = task(null, 9L);
        repairTask.setTaskType("1");
        repairTask.setDeviceId(12L);
        repairTask.setAlarmId(33L);
        when(userService.findById(9L)).thenReturn(user(9L, 3));
        Alarm alarm = new Alarm(); alarm.setId(33L); alarm.setDeviceId(13L);
        when(alarmService.getAlarmById(33L)).thenReturn(alarm);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.addTask(repairTask, request(2L, 2)));

        assertEquals(400, error.getStatus().value());
        verify(taskService, never()).addTask(repairTask);
    }

    @Test
    void genericTaskEndpointCannotCloseStartedRepair() {
        Task repair = task(22L, 9L);
        repair.setTaskType("1");
        repair.setStatus(1);
        when(taskService.getTaskById(22L)).thenReturn(repair);
        when(executionService.getExecutionsByTaskId(22L))
                .thenReturn(Collections.singletonList(new MaintenanceExecution()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateTaskStatus(22L, 2, request(2L, 2)));

        assertEquals(409, error.getStatus().value());
        verify(taskService, never()).updateTaskStatus(22L, 2);
    }

    private MockHttpServletRequest request(long userId, int role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user(userId, role));
        request.setSession(session);
        return request;
    }

    private User user(long id, int role) {
        User user = new User();
        user.setId(id);
        user.setUsername("user-" + id);
        user.setRole(role);
        user.setStatus(1);
        return user;
    }

    private Task task(Long id, Long userId) {
        Task task = new Task();
        task.setId(id);
        task.setTaskName("任务");
        task.setUserId(userId);
        task.setStatus(0);
        return task;
    }
}
