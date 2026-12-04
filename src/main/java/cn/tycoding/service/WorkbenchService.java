package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.Task;
import cn.tycoding.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds an operational summary on the server, with personal queries for staff.
 * The response deliberately contains only compact cards, not entire user records.
 */
@Service
public class WorkbenchService {
    private static final long DUE_SOON_MILLIS = 72L * 60L * 60L * 1000L;

    private final TaskService taskService;
    private final MaintenanceExecutionService executionService;
    private final AlarmService alarmService;
    private final DeviceService deviceService;
    private final UserService userService;
    private final SensorService sensorService;
    private final JdbcTemplate jdbcTemplate;

    public WorkbenchService(TaskService taskService, MaintenanceExecutionService executionService,
                            AlarmService alarmService, DeviceService deviceService,
                            UserService userService, SensorService sensorService,
                            JdbcTemplate jdbcTemplate) {
        this.taskService = taskService;
        this.executionService = executionService;
        this.alarmService = alarmService;
        this.deviceService = deviceService;
        this.userService = userService;
        this.sensorService = sensorService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> forUser(User user) {
        if (user == null || user.getRole() == null || user.getRole() < 1 || user.getRole() > 4) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前账号没有工作台权限");
        }
        int role = user.getRole();
        if ((role == 3 || role == 4) && user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前账号缺少用户标识");
        }
        long now = System.currentTimeMillis();
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> metrics = new LinkedHashMap<>();
        result.put("role", role);
        result.put("generatedAt", new Date(now));
        result.put("metrics", metrics);
        result.put("tasks", Collections.emptyList());
        result.put("executions", Collections.emptyList());
        result.put("alerts", Collections.emptyList());
        result.put("devices", Collections.emptyList());
        result.put("workloads", Collections.emptyList());
        result.put("system", Collections.emptyMap());

        if (role == 4) {
            List<Task> tasks = safe(taskService.getTasksByUserId(user.getId())).stream()
                    .filter(task -> !maintenance(task))
                    .filter(this::open)
                    .collect(Collectors.toList());
            List<Device> devices = safe(deviceService.getAllDevices());
            List<Alarm> alerts = safe(alarmService.getUnprocessedAlarms());
            metrics.put("ownOpenTasks", tasks.size());
            metrics.put("abnormalDevices", devices.stream().filter(this::abnormal).count());
            metrics.put("unhandledAlerts", alerts.size());
            result.put("tasks", taskCards(tasks, 12));
            result.put("devices", deviceCards(devices.stream().filter(this::abnormal)
                    .collect(Collectors.toList()), 12));
            result.put("alerts", alarmCards(alerts, 8));
            return result;
        }

        if (role == 3) {
            List<Task> tasks = safe(taskService.getTasksByUserId(user.getId())).stream()
                    .filter(this::maintenance).filter(this::open).collect(Collectors.toList());
            List<MaintenanceExecution> executions = safe(executionService.getExecutionsByUserId(user.getId()));
            metrics.put("pending", tasks.stream().filter(task -> Integer.valueOf(0).equals(task.getStatus())).count());
            metrics.put("inProgress", executions.stream().filter(item -> Integer.valueOf(1).equals(item.getStatus())).count());
            metrics.put("returned", executions.stream().filter(item -> Integer.valueOf(5).equals(item.getStatus())).count());
            metrics.put("dueSoon", tasks.stream().filter(task -> dueSoon(task, now)).count());
            result.put("tasks", taskCards(tasks, 20));
            result.put("executions", executionCards(executions.stream()
                    .filter(item -> item.getStatus() != null &&
                            (item.getStatus() == 1 || item.getStatus() == 5))
                    .collect(Collectors.toList()), 12));
            return result;
        }

        List<Task> tasks = safe(taskService.getAllTasks());
        List<Alarm> alerts = safe(alarmService.getUnprocessedAlarms());
        if (role == 2) {
            List<MaintenanceExecution> executions = safe(executionService.getExecutionsByStatus(2));
            metrics.put("unhandledAlerts", alerts.size());
            metrics.put("pendingReviews", executions.size());
            metrics.put("overdueTasks", tasks.stream().filter(task -> overdue(task, now)).count());
            metrics.put("activeAssignees", tasks.stream().filter(this::open)
                    .map(Task::getUserId).filter(id -> id != null).distinct().count());
            result.put("alerts", alarmCards(alerts, 12));
            result.put("executions", executionCards(executions, 12));
            result.put("tasks", taskCards(tasks.stream().filter(task -> overdue(task, now))
                    .collect(Collectors.toList()), 12));
            result.put("workloads", workloadCards(tasks));
            return result;
        }

        List<Device> devices = safe(deviceService.getAllDevices());
        List<User> users = safe(userService.findAll());
        metrics.put("totalUsers", users.size());
        metrics.put("disabledUsers", users.stream().filter(account -> Integer.valueOf(0).equals(account.getStatus())).count());
        metrics.put("totalDevices", devices.size());
        metrics.put("abnormalDevices", devices.stream().filter(this::abnormal).count());
        metrics.put("totalTasks", tasks.size());
        metrics.put("unhandledAlerts", alerts.size());
        result.put("alerts", alarmCards(alerts, 8));
        result.put("devices", deviceCards(devices.stream().filter(this::abnormal)
                .collect(Collectors.toList()), 8));
        result.put("system", systemSummary());
        return result;
    }

    private Map<String, Object> systemSummary() {
        Runtime runtime = Runtime.getRuntime();
        long max = runtime.maxMemory();
        long used = runtime.totalMemory() - runtime.freeMemory();
        List<cn.tycoding.entity.Sensor> sensors = safe(sensorService.getAllSensors());
        Map<String, Object> system = new LinkedHashMap<>();
        system.put("uptimeSeconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000L);
        system.put("memoryUsedMb", used / 1024L / 1024L);
        system.put("memoryMaxMb", max / 1024L / 1024L);
        system.put("totalSensors", sensors.size());
        system.put("enabledSensors", sensors.stream().filter(sensor -> Integer.valueOf(1).equals(sensor.getStatus())).count());
        system.put("latestCollectTime", jdbcTemplate.queryForObject(
                "SELECT MAX(collect_time) FROM device_data", java.sql.Timestamp.class));
        return system;
    }

    private List<Map<String, Object>> taskCards(List<Task> tasks, int limit) {
        List<Task> ordered = new ArrayList<>(tasks);
        ordered.sort(Comparator.comparing(Task::getEndTime,
                Comparator.nullsLast(Comparator.naturalOrder())));
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Task task : ordered.subList(0, Math.min(limit, ordered.size()))) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", task.getId());
            card.put("taskName", task.getTaskName());
            card.put("taskType", task.getTaskType());
            card.put("deviceId", task.getDeviceId());
            card.put("userId", task.getUserId());
            card.put("status", task.getStatus());
            card.put("endTime", task.getEndTime());
            cards.add(card);
        }
        return cards;
    }

    private List<Map<String, Object>> executionCards(List<MaintenanceExecution> source, int limit) {
        List<Map<String, Object>> cards = new ArrayList<>();
        for (MaintenanceExecution item : source.subList(0, Math.min(limit, source.size()))) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", item.getId());
            card.put("taskId", item.getTaskId());
            card.put("deviceId", item.getDeviceId());
            card.put("status", item.getStatus());
            card.put("startTime", item.getStartTime());
            card.put("endTime", item.getEndTime());
            cards.add(card);
        }
        return cards;
    }

    private List<Map<String, Object>> alarmCards(List<Alarm> source, int limit) {
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Alarm item : source.subList(0, Math.min(limit, source.size()))) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", item.getId());
            card.put("deviceId", item.getDeviceId());
            card.put("alarmLevel", item.getAlarmLevel());
            card.put("alarmTime", item.getAlarmTime());
            cards.add(card);
        }
        return cards;
    }

    private List<Map<String, Object>> deviceCards(List<Device> source, int limit) {
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Device item : source.subList(0, Math.min(limit, source.size()))) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", item.getId());
            card.put("deviceCode", item.getDeviceCode());
            card.put("deviceName", item.getDeviceName());
            card.put("status", item.getStatus());
            cards.add(card);
        }
        return cards;
    }

    private List<Map<String, Object>> workloadCards(List<Task> tasks) {
        Map<Long, Long> counts = new HashMap<>();
        for (Task task : tasks) {
            if (open(task) && task.getUserId() != null) {
                counts.put(task.getUserId(), counts.getOrDefault(task.getUserId(), 0L) + 1L);
            }
        }
        Map<Long, String> names = new HashMap<>();
        for (User user : safe(userService.findAll())) {
            if (user.getId() != null) {
                names.put(user.getId(), user.getRealName() == null || user.getRealName().trim().isEmpty()
                        ? user.getUsername() : user.getRealName());
            }
        }
        List<Map.Entry<Long, Long>> ordered = new ArrayList<>(counts.entrySet());
        ordered.sort((left, right) -> Long.compare(right.getValue(), left.getValue()));
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : ordered.subList(0, Math.min(12, ordered.size()))) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("userId", entry.getKey());
            card.put("name", names.getOrDefault(entry.getKey(), "用户 #" + entry.getKey()));
            card.put("openTasks", entry.getValue());
            cards.add(card);
        }
        return cards;
    }

    private boolean maintenance(Task task) {
        return task != null && ("1".equals(task.getTaskType()) || "3".equals(task.getTaskType()));
    }

    private boolean open(Task task) {
        return task != null && (Integer.valueOf(0).equals(task.getStatus())
                || Integer.valueOf(1).equals(task.getStatus()));
    }

    private boolean abnormal(Device device) {
        return device != null && !Integer.valueOf(1).equals(device.getStatus());
    }

    private boolean overdue(Task task, long now) {
        return open(task) && task.getEndTime() != null && task.getEndTime().getTime() < now;
    }

    private boolean dueSoon(Task task, long now) {
        return open(task) && task.getEndTime() != null && task.getEndTime().getTime() >= now
                && task.getEndTime().getTime() <= now + DUE_SOON_MILLIS;
    }

    private <T> List<T> safe(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
