package cn.tycoding.controller;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.User;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.WorkflowHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alarm")
public class AlarmController {

    private final AlarmService alarmService;

    @Autowired(required = false)
    private WorkflowHistoryService workflowHistoryService;

    public AlarmController(AlarmService alarmService) {
        this.alarmService = alarmService;
    }

    @GetMapping("/list")
    public List<Alarm> list(@RequestParam(required = false) Long deviceId,
                            @RequestParam(required = false) String alarmLevel,
                            @RequestParam(required = false) String alarmStatus,
                            @RequestParam(required = false) String startTime,
                            @RequestParam(required = false) String endTime) {
        return alarmService.getAllAlarms(deviceId, alarmLevel, alarmStatus, startTime, endTime);
    }

    @GetMapping("/unprocessed")
    public List<Alarm> unprocessed() {
        return alarmService.getUnprocessedAlarms();
    }

    @PutMapping("/process/{id}")
    @Transactional
    public int process(@PathVariable Long id,
                       @RequestParam(required = false) String handler,
                       @RequestParam(defaultValue = "") String handleRemark,
                       HttpServletRequest request) {
        Alarm old = alarmService.getAlarmById(id);
        int rows = alarmService.processAlarm(id, currentManagerName(request), handleRemark);
        if (rows > 0) recordChange(id, request, "ALARM_HANDLED", old, "已处理", handleRemark);
        return rows;
    }

    @PutMapping("/archive/{id}")
    @Transactional
    public int archive(@PathVariable Long id, HttpServletRequest request) {
        currentManagerName(request);
        Alarm old = alarmService.getAlarmById(id);
        int rows = alarmService.archiveAlarm(id);
        if (rows > 0) recordChange(id, request, "ALARM_ARCHIVED", old, "已归档", null);
        return rows;
    }

    private void recordChange(Long id, HttpServletRequest request, String action,
                              Alarm old, String nextStatus, String remark) {
        if (workflowHistoryService == null) return;
        HttpSession session = request.getSession(false);
        User actor = session == null ? null : (User) session.getAttribute("user");
        workflowHistoryService.event(id, null, null, action, actor == null ? null : actor.getId(),
                old == null ? null : old.getAlarmStatus(), nextStatus, remark);
    }

    private String currentManagerName(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null || (!Integer.valueOf(1).equals(user.getRole())
                && !Integer.valueOf(2).equals(user.getRole()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有管理员或生产班组长可以处理告警");
        }
        return user.getUsername() == null || user.getUsername().trim().isEmpty()
                ? "user-" + user.getId() : user.getUsername().trim();
    }

    @GetMapping("/stats/today")
    public Long todayCount() {
        return alarmService.countTodayAlarms();
    }

    @GetMapping("/stats/unprocessed")
    public Long unprocessedCount() {
        return alarmService.countUnprocessedAlarms();
    }

    @GetMapping("/stats/by-level")
    public List<Map<String, Object>> byLevel() {
        return alarmService.countAlarmsByLevel();
    }

    @GetMapping("/stats/by-device")
    public List<Map<String, Object>> byDevice() {
        return alarmService.countAlarmsByDevice();
    }
}
