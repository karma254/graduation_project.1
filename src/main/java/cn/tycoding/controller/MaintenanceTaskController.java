package cn.tycoding.controller;

import cn.tycoding.entity.MaintenanceTask;
import cn.tycoding.service.MaintenanceTaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/maintenance/task")
public class MaintenanceTaskController {

    private final MaintenanceTaskService maintenanceTaskService;

    public MaintenanceTaskController(MaintenanceTaskService maintenanceTaskService) {
        this.maintenanceTaskService = maintenanceTaskService;
    }

    @GetMapping("/list")
    public List<MaintenanceTask> getAllTasks(@RequestParam(value = "deviceId", required = false) Long deviceId,
                                             @RequestParam(value = "status", required = false) String status,
                                             @RequestParam(value = "startTime", required = false) String startTime,
                                             @RequestParam(value = "endTime", required = false) String endTime) {
        return maintenanceTaskService.getAllTasks(deviceId, status, startTime, endTime);
    }

    @GetMapping("/get/{id}")
    public MaintenanceTask getTaskById(@PathVariable("id") Long id) {
        return maintenanceTaskService.getTaskById(id);
    }

    @PostMapping("/generate-due")
    public Map<String, Object> generateDueTasks() {
        int generated = maintenanceTaskService.generateDueTasks();
        return java.util.Collections.singletonMap("generated", generated);
    }

    @PutMapping("/execute")
    public int executeTask(@RequestBody Map<String, Object> payload) {
        Long id = payload.get("id") == null ? null : Long.valueOf(String.valueOf(payload.get("id")));
        String executor = payload.get("executor") == null ? null : String.valueOf(payload.get("executor"));
        String executionResult = payload.get("executionResult") == null ? null : String.valueOf(payload.get("executionResult"));
        String remark = payload.get("remark") == null ? null : String.valueOf(payload.get("remark"));
        return maintenanceTaskService.executeTask(id, executor, executionResult, remark);
    }

    @PutMapping("/cancel/{id}")
    public int cancelTask(@PathVariable("id") Long id) {
        return maintenanceTaskService.cancelTask(id);
    }
}
