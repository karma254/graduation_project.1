package cn.tycoding.controller;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AlarmDetails;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.User;
import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.service.AlertIntelligentDiagnosisService;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.WorkflowHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alert")
public class AlertController {

    private final AlarmService alarmService;
    private final AlarmMapper alarmMapper;
    private final AlertIntelligentDiagnosisService alertIntelligentDiagnosisService;

    @Autowired(required = false)
    private WorkflowHistoryService workflowHistoryService;

    public AlertController(AlarmService alarmService,
                           AlarmMapper alarmMapper,
                           AlertIntelligentDiagnosisService alertIntelligentDiagnosisService) {
        this.alarmService = alarmService;
        this.alarmMapper = alarmMapper;
        this.alertIntelligentDiagnosisService = alertIntelligentDiagnosisService;
    }

    @GetMapping("/list")
    public List<Map<String, Object>> getAllAlerts(
            @RequestParam(value = "limit", defaultValue = "10") Integer limit) {
        int safeLimit = limit == null ? 10 : Math.max(1, Math.min(limit, 1000));
        return toAlertViews(alarmMapper.selectVisibleDetails(safeLimit));
    }

    @GetMapping("/stats")
    public Map<String, Object> getAlertStats() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        return alarmMapper.selectAlertStats(Date.from(today.atStartOfDay(zone).toInstant()),
                Date.from(today.plusDays(1).atStartOfDay(zone).toInstant()));
    }

    @GetMapping("/list/{status}")
    public List<Map<String, Object>> getAlertsByStatus(@PathVariable Integer status) {
        return toAlertViews(alarmMapper.selectDetailsByStatus(status));
    }

    @GetMapping("/get/{id}")
    public Map<String, Object> getAlertById(@PathVariable Long id) {
        AlarmDetails alarm = alarmMapper.selectDetailsById(id);
        if (alarm == null) {
            return null;
        }
        AnomalyRecord event = alarm.getAnomaly();
        Map<String, Object> detail = toAlertView(alarm);
        detail.put("anomalyValue", event == null ? null : event.getAnomalyValue());
        detail.put("normalRange", event == null ? null : safeText(event.getNormalRange(), null));
        detail.put("anomalyTime", event == null ? null : event.getAnomalyTime());
        return detail;
    }

    @PutMapping("/updateStatus/{id}")
    @Transactional
    public int updateAlertStatus(@PathVariable Long id, @RequestParam Integer status,
                                 HttpServletRequest request) {
        if (status != null && status == 2) {
            Alarm old = alarmService.getAlarmById(id);
            int rows = alarmService.processAlarm(id, currentManagerName(request), "Updated from alert center");
            recordAlarmClose(id, old, request, "Updated from alert center", rows);
            return rows;
        }
        return 0;
    }

    @PutMapping("/handle/{id}")
    @Transactional
    public int handleAlert(@PathVariable Long id,
                           @RequestParam(defaultValue = "Handled from alert center") String handleRemark,
                           HttpServletRequest request) {
        String handler = currentManagerName(request);
        Alarm old = alarmService.getAlarmById(id);
        int rows = alarmService.processAlarm(id, handler, handleRemark);
        recordAlarmClose(id, old, request, handleRemark, rows);
        return rows;
    }

    @PutMapping("/diagnose-handle/{id}")
    @Transactional
    public Map<String, Object> diagnoseAndHandleAlert(@PathVariable Long id,
                                                      @RequestParam(defaultValue = "Alert center intelligent diagnosis") String handleRemark,
                                                      HttpServletRequest request) {
        String handler = currentManagerName(request);
        Alarm old = alarmService.getAlarmById(id);
        Map<String, Object> result = alertIntelligentDiagnosisService.diagnoseAndHandle(
                id, handler, handleRemark);
        recordAlarmClose(id, old, request, handleRemark, 1);
        return result;
    }

    @PutMapping("/handleAll")
    @Transactional
    public Map<String, Object> handleAllAlerts(
            @RequestParam(defaultValue = "Batch handled from alert center") String handleRemark,
            HttpServletRequest request) {
        String handler = currentManagerName(request);
        int updated = 0;
        for (Alarm alarm : alarmService.getUnprocessedAlarms()) {
            int rows = alarmService.processAlarm(alarm.getId(), handler, handleRemark);
            updated += rows;
            recordAlarmClose(alarm.getId(), alarm, request, handleRemark, rows);
        }
        Map<String, Object> result = new LinkedHashMap<>(getAlertStats());
        result.put("updated", updated);
        return result;
    }

    private String currentManagerName(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        boolean manager = user != null && (Integer.valueOf(1).equals(user.getRole())
                || Integer.valueOf(2).equals(user.getRole()));
        if (!manager) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有管理员或生产班组长可以关闭告警");
        }
        if (user.getUsername() != null && !user.getUsername().trim().isEmpty()) {
            return user.getUsername().trim();
        }
        return user.getId() == null ? "manager" : "user-" + user.getId();
    }

    private void recordAlarmClose(Long id, Alarm old, HttpServletRequest request,
                                  String remark, int rows) {
        if (rows <= 0 || workflowHistoryService == null) {
            return;
        }
        HttpSession session = request.getSession(false);
        User actor = session == null ? null : (User) session.getAttribute("user");
        workflowHistoryService.event(id, null, null, "ALARM_HANDLED",
                actor == null ? null : actor.getId(),
                old == null ? null : old.getAlarmStatus(), "已处理", remark);
    }

    private List<Map<String, Object>> toAlertViews(List<AlarmDetails> alarms) {
        List<Map<String, Object>> result = new ArrayList<>(alarms.size());
        for (AlarmDetails alarm : alarms) {
            result.add(toAlertView(alarm));
        }
        return result;
    }

    private Map<String, Object> toAlertView(AlarmDetails alarm) {
        Map<String, Object> result = new LinkedHashMap<>();
        Device device = alarm.getDevice();
        AnomalyRecord anomalyRecord = alarm.getAnomaly();

        result.put("id", alarm.getId());
        result.put("deviceId", alarm.getDeviceId());
        result.put("deviceCode", device == null ? "" : safeText(device.getDeviceCode(), ""));
        result.put("deviceName", device == null ? "Unknown Device" : safeText(device.getDeviceName(), "Unknown Device"));
        result.put("anomalyId", alarm.getAnomalyRecordId());
        result.put("alertType", anomalyRecord == null ? "Anomaly Alert" : normalizeAnomalyType(anomalyRecord.getAnomalyType()));
        result.put("alertLevel", toAlertLevel(alarm.getAlarmLevel()));
        result.put("alertTime", alarm.getAlarmTime());
        result.put("alertMessage", buildAlertMessage(device, anomalyRecord, alarm));
        result.put("alertContent", anomalyRecord == null ? "" : safeText(anomalyRecord.getDescription(), ""));
        result.put("status", alarm.getStatusCode());
        result.put("handler", alarm.getHandler());
        result.put("handleTime", alarm.getHandleTime());
        result.put("handleRemark", alarm.getHandleRemark());
        result.put("createTime", alarm.getAlarmTime());
        result.put("updateTime", alarm.getHandleTime());
        return result;
    }

    private String buildAlertMessage(Device device, AnomalyRecord anomalyRecord, Alarm alarm) {
        String deviceName = device == null ? "Unknown Device" : safeText(device.getDeviceName(), "Unknown Device");
        String anomalyType = anomalyRecord == null ? "anomaly" : normalizeAnomalyType(anomalyRecord.getAnomalyType());
        return deviceName + " " + anomalyType + " alert (" + normalizeAlarmLevel(alarm.getAlarmLevel()) + ")";
    }

    private String normalizeAnomalyType(String anomalyType) {
        if (anomalyType == null || anomalyType.trim().isEmpty()) {
            return "Anomaly Alert";
        }
        return anomalyType.replace("image_", "").replace('_', ' ').trim();
    }

    private int toAlertLevel(String alarmLevel) {
        String normalized = normalizeAlarmLevel(alarmLevel);
        if ("High".equals(normalized)) {
            return 3;
        }
        if ("Medium".equals(normalized)) {
            return 2;
        }
        return 1;
    }

    private String normalizeAlarmLevel(String alarmLevel) {
        if (alarmLevel == null || alarmLevel.trim().isEmpty()) {
            return "Low";
        }
        if (alarmLevel.contains("严重") || alarmLevel.contains("高")) {
            return "High";
        }
        if (alarmLevel.contains("中")) {
            return "Medium";
        }
        return "Low";
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
