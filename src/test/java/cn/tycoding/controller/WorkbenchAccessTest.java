package cn.tycoding.controller;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.Task;
import cn.tycoding.entity.User;
import cn.tycoding.interceptor.MyInterceptor;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.DeviceService;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.SensorService;
import cn.tycoding.service.TaskService;
import cn.tycoding.service.UserService;
import cn.tycoding.service.WorkbenchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkbenchAccessTest {
    private TaskService tasks;
    private MaintenanceExecutionService executions;
    private AlarmService alarms;
    private DeviceService devices;
    private UserService users;
    private SensorService sensors;
    private JdbcTemplate jdbc;
    private WorkbenchService service;

    @BeforeEach
    void setUp() {
        tasks = mock(TaskService.class);
        executions = mock(MaintenanceExecutionService.class);
        alarms = mock(AlarmService.class);
        devices = mock(DeviceService.class);
        users = mock(UserService.class);
        sensors = mock(SensorService.class);
        jdbc = mock(JdbcTemplate.class);
        service = new WorkbenchService(tasks, executions, alarms, devices, users, sensors, jdbc);
    }

    @Test
    void operatorSeesOwnNonMaintenanceTasksAndAbnormalDevices() {
        when(tasks.getTasksByUserId(7L)).thenReturn(Arrays.asList(task(1L, "2", 7L, 0), task(2L, "1", 7L, 0)));
        Device normal = new Device(); normal.setId(1L); normal.setStatus(1);
        Device abnormal = new Device(); abnormal.setId(2L); abnormal.setStatus(2);
        when(devices.getAllDevices()).thenReturn(Arrays.asList(normal, abnormal));
        when(alarms.getUnprocessedAlarms()).thenReturn(Collections.singletonList(new Alarm()));

        Map<String, Object> result = service.forUser(user(7L, 4));

        assertEquals(4, result.get("role"));
        assertEquals(1L, ((Map<?, ?>) result.get("metrics")).get("abnormalDevices"));
        assertEquals(1, ((List<?>) result.get("tasks")).size());
        assertEquals(1L, ((Map<?, ?>) ((List<?>) result.get("tasks")).get(0)).get("id"));
        verify(tasks, never()).getAllTasks();
        verify(executions, never()).getAllExecutions();
        verify(users, never()).findAll();
    }

    @Test
    void maintenanceUsesOnlyOwnTasksAndExecutions() {
        when(tasks.getTasksByUserId(8L)).thenReturn(Arrays.asList(task(1L, "1", 8L, 0), task(2L, "2", 8L, 0)));
        MaintenanceExecution execution = new MaintenanceExecution();
        execution.setId(3L); execution.setStatus(5); execution.setUserId(8L);
        when(executions.getExecutionsByUserId(8L)).thenReturn(Collections.singletonList(execution));

        Map<String, Object> result = service.forUser(user(8L, 3));

        assertEquals(1L, ((Map<?, ?>) result.get("metrics")).get("pending"));
        assertEquals(1L, ((Map<?, ?>) result.get("metrics")).get("returned"));
        assertEquals(1, ((List<?>) result.get("tasks")).size());
        verify(tasks, never()).getAllTasks();
        verify(executions, never()).getAllExecutions();
        verify(alarms, never()).getUnprocessedAlarms();
    }

    @Test
    void leaderSeesReviewsOverdueTasksAndWorkload() {
        Task overdue = task(3L, "1", 8L, 1);
        overdue.setEndTime(new Date(System.currentTimeMillis() - 60000));
        when(tasks.getAllTasks()).thenReturn(Collections.singletonList(overdue));
        MaintenanceExecution review = new MaintenanceExecution(); review.setId(10L); review.setStatus(2);
        when(executions.getExecutionsByStatus(2)).thenReturn(Collections.singletonList(review));
        User assignee = user(8L, 3); assignee.setRealName("甲");
        when(users.findAll()).thenReturn(Collections.singletonList(assignee));

        Map<String, Object> result = service.forUser(user(1L, 2));

        assertEquals(1L, ((Map<?, ?>) result.get("metrics")).get("overdueTasks"));
        assertEquals(1, ((List<?>) result.get("workloads")).size());
        assertEquals("甲", ((Map<?, ?>) ((List<?>) result.get("workloads")).get(0)).get("name"));
    }

    @Test
    void missingIdentityOrSessionIsRejected() {
        User worker = user(null, 3);
        assertThrows(ResponseStatusException.class, () -> service.forUser(worker));
        WorkbenchController controller = new WorkbenchController(service);
        assertThrows(ResponseStatusException.class,
                () -> controller.getWorkbench(new MockHttpServletRequest("GET", "/api/workbench")));
    }

    @Test
    void legacyAlarmMutationsAreManagerOnly() throws Exception {
        MyInterceptor interceptor = new MyInterceptor(new ObjectMapper());
        for (String path : Arrays.asList("/api/alarm/process/5", "/api/alarm/archive/5")) {
            MockHttpServletRequest request = new MockHttpServletRequest("PUT", path);
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("user", user(7L, 4));
            request.setSession(session);
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertFalse(interceptor.preHandle(request, response, new Object()));
            assertEquals(403, response.getStatus());
            session.setAttribute("user", user(1L, 2));
            assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        }
    }

    private User user(Long id, int role) {
        User user = new User("user" + id, null);
        user.setId(id); user.setRole(role); user.setStatus(1);
        return user;
    }

    private Task task(Long id, String type, Long owner, int status) {
        Task task = new Task();
        task.setId(id); task.setTaskType(type); task.setUserId(owner); task.setStatus(status);
        return task;
    }
}
