package cn.tycoding.controller;

import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.Task;
import cn.tycoding.entity.User;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaintenanceExecutionControllerTest {

    private MaintenanceExecutionController controller;
    private MaintenanceExecutionService maintenanceExecutionService;
    private TaskService taskService;

    @BeforeEach
    void setUp() {
        controller = new MaintenanceExecutionController();
        maintenanceExecutionService = mock(MaintenanceExecutionService.class);
        taskService = mock(TaskService.class);
        ReflectionTestUtils.setField(controller, "maintenanceExecutionService", maintenanceExecutionService);
        ReflectionTestUtils.setField(controller, "taskService", taskService);
    }

    @Test
    void managerListReturnsPagedFrontendShape() {
        when(maintenanceExecutionService.countListRows(null, "D1001", null)).thenReturn(1);
        when(maintenanceExecutionService.getListRows(null, "D1001", null, 0L, 10))
                .thenReturn(Collections.singletonList(Collections.<String, Object>singletonMap("deviceCode", "D1001")));

        Map<String, Object> result = controller.getAllExecutions(
                null, "D1001", 1, 10, request(2L, 2));

        assertEquals(1, result.get("total"));
        assertEquals(1, result.get("pageNum"));
        assertEquals(10, result.get("pageSize"));
        assertTrue(result.get("list") instanceof java.util.List);
        verify(maintenanceExecutionService).getListRows(null, "D1001", null, 0L, 10);
    }

    @Test
    void maintenanceListIsScopedToCurrentUser() {
        when(maintenanceExecutionService.countListRows(null, null, 9L)).thenReturn(1);
        when(maintenanceExecutionService.getListRows(null, null, 9L, 0L, 10))
                .thenReturn(Collections.singletonList(Collections.<String, Object>singletonMap("id", 1L)));

        Map<String, Object> result = controller.getAllExecutions(
                null, null, 1, 10, request(9L, 3));

        assertEquals(1, result.get("total"));
        verify(maintenanceExecutionService).countListRows(null, null, 9L);
        verify(maintenanceExecutionService).getListRows(null, null, 9L, 0L, 10);
        verify(maintenanceExecutionService, never()).getAllExecutions();
    }

    @Test
    void startingExecutionBindsCurrentUserAndAssignedTask() {
        Task task = maintenanceTask(30L, 9L, 0);
        task.setDeviceId(12L);
        when(taskService.getTaskById(30L)).thenReturn(task);
        when(taskService.claimTaskForExecution(30L, 9L)).thenReturn(1);
        when(maintenanceExecutionService.startExecution(org.mockito.ArgumentMatchers.any()))
                .thenReturn(1);
        MaintenanceExecution execution = new MaintenanceExecution();
        execution.setTaskId(30L);

        int rows = controller.startExecution(execution, request(9L, 3));

        assertEquals(1, rows);
        assertEquals(9L, execution.getUserId());
        assertEquals(12L, execution.getDeviceId());
        verify(taskService).claimTaskForExecution(30L, 9L);
    }

    @Test
    void simultaneousStartLosesAtomicClaimAndCannotInsert() {
        Task task = maintenanceTask(30L, 9L, 0);
        when(taskService.getTaskById(30L)).thenReturn(task);
        when(taskService.claimTaskForExecution(30L, 9L)).thenReturn(0);
        MaintenanceExecution execution = new MaintenanceExecution();
        execution.setTaskId(30L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.startExecution(execution, request(9L, 3)));

        assertEquals(409, error.getStatus().value());
        verify(maintenanceExecutionService, never()).startExecution(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void maintenanceCannotCompleteAnotherUsersExecution() {
        when(maintenanceExecutionService.getExecutionById(8L))
                .thenReturn(execution(8L, 10L, 1));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.completeExecution(8L, "完成", "", request(9L, 3)));

        assertEquals(403, error.getStatus().value());
        verify(maintenanceExecutionService, never())
                .completeExecution(org.mockito.ArgumentMatchers.anyLong(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void leaderApprovalClosesLinkedTask() {
        MaintenanceExecution execution = execution(8L, 9L, 2);
        execution.setTaskId(30L);
        when(maintenanceExecutionService.getExecutionById(8L)).thenReturn(execution);
        when(maintenanceExecutionService.reviewExecution(8L, 2L, true, "通过"))
                .thenReturn(1);

        int rows = controller.reviewExecution(8L, true, "通过", request(2L, 2));

        assertEquals(1, rows);
        verify(taskService).updateTaskStatus(30L, 2);
    }

    private MaintenanceExecution execution(Long id, Long userId, Integer status) {
        MaintenanceExecution execution = new MaintenanceExecution();
        execution.setId(id);
        execution.setUserId(userId);
        execution.setStatus(status);
        return execution;
    }

    private Task maintenanceTask(Long id, Long userId, Integer status) {
        Task task = new Task();
        task.setId(id);
        task.setUserId(userId);
        task.setTaskType("1");
        task.setStatus(status);
        return task;
    }

    private MockHttpServletRequest request(long userId, int role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        User user = new User();
        user.setId(userId);
        user.setUsername("user-" + userId);
        user.setRole(role);
        user.setStatus(1);
        session.setAttribute("user", user);
        request.setSession(session);
        return request;
    }
}
