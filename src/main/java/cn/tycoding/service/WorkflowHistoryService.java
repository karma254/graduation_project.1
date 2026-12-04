package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.entity.Task;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Append-only records for the alarm -> task -> execution -> review chain. */
@Service
public class WorkflowHistoryService {
    private final JdbcTemplate jdbc;

    public WorkflowHistoryService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void event(Long alarmId, Long taskId, Long executionId, String action,
                      Long actorId, Object oldStatus, Object newStatus, String remark) {
        jdbc.update("INSERT INTO workflow_event "
                        + "(alarm_id, task_id, execution_id, action, actor_id, old_status, new_status, remark, occurred_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                alarmId, taskId, executionId, action, actorId,
                oldStatus == null ? null : String.valueOf(oldStatus),
                newStatus == null ? null : String.valueOf(newStatus),
                remark, new Timestamp(System.currentTimeMillis()));
    }

    public void review(MaintenanceExecution execution, Long actorId, boolean approved, String remark) {
        int oldStatus = execution.getStatus() == null ? -1 : execution.getStatus();
        int nextStatus = approved ? 4 : 5;
        jdbc.update("INSERT INTO maintenance_execution_review "
                        + "(execution_id, task_id, reviewer_id, approved, old_status, new_status, remark, reviewed_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                execution.getId(), execution.getTaskId(), actorId, approved,
                oldStatus, nextStatus, remark, new Timestamp(System.currentTimeMillis()));
        event(null, execution.getTaskId(), execution.getId(), approved ? "REVIEW_APPROVED" : "REVIEW_RETURNED",
                actorId, oldStatus, nextStatus, remark);
    }

    public List<Map<String, Object>> reviews(Long executionId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList(
                "SELECT id, execution_id, task_id, reviewer_id, approved, old_status, new_status, "
                        + "remark, reviewed_at FROM maintenance_execution_review "
                        + "WHERE execution_id = ? ORDER BY reviewed_at, id", executionId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("id"));
            item.put("executionId", row.get("execution_id"));
            item.put("taskId", row.get("task_id"));
            item.put("reviewerId", row.get("reviewer_id"));
            item.put("approved", row.get("approved"));
            item.put("oldStatus", row.get("old_status"));
            item.put("newStatus", row.get("new_status"));
            item.put("remark", row.get("remark"));
            item.put("reviewedAt", row.get("reviewed_at"));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> taskTimeline(Task task, Alarm alarm,
                                                   List<MaintenanceExecution> executions) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<Map<String, Object>> stored = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList(
                "SELECT id, alarm_id, task_id, execution_id, action, actor_id, old_status, new_status, "
                        + "remark, occurred_at FROM workflow_event "
                        + "WHERE task_id = ? OR (alarm_id = ? AND ? IS NOT NULL) "
                        + "ORDER BY occurred_at, id", task.getId(), task.getAlarmId(), task.getAlarmId())) {
            stored.add(eventMap(row));
        }
        Set<String> recorded = new HashSet<>();
        for (Map<String, Object> event : stored) {
            recorded.add(event.get("action") + ":" + event.get("executionId"));
        }
        if (alarm != null && alarm.getAlarmTime() != null) {
            result.add(snapshot("ALARM_CREATED", alarm.getAlarmTime(), alarm.getId(), task.getId(), null,
                    null, null, alarm.getAlarmLevel()));
        }
        if (task.getCreateTime() != null && !recorded.contains("TASK_CREATED:null")) {
            result.add(snapshot("TASK_CREATED", task.getCreateTime(), task.getAlarmId(), task.getId(), null,
                    null, task.getStatus(), task.getTaskName()));
        }
        for (MaintenanceExecution execution : executions) {
            if (execution.getStartTime() != null
                    && !recorded.contains("EXECUTION_STARTED:" + execution.getId())) {
                result.add(snapshot("EXECUTION_STARTED", execution.getStartTime(), task.getAlarmId(), task.getId(),
                        execution.getId(), null, 1, null));
            }
        }
        result.addAll(stored);
        result.sort(Comparator.comparing(item -> ((Date) item.get("occurredAt")),
                Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    private Map<String, Object> eventMap(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", row.get("id"));
        item.put("alarmId", row.get("alarm_id"));
        item.put("taskId", row.get("task_id"));
        item.put("executionId", row.get("execution_id"));
        item.put("action", row.get("action"));
        item.put("actorId", row.get("actor_id"));
        item.put("oldStatus", row.get("old_status"));
        item.put("newStatus", row.get("new_status"));
        item.put("remark", row.get("remark"));
        Object occurredAt = row.get("occurred_at");
        item.put("occurredAt", occurredAt instanceof LocalDateTime
                ? Timestamp.valueOf((LocalDateTime) occurredAt) : occurredAt);
        return item;
    }

    private Map<String, Object> snapshot(String action, Date time, Long alarmId, Long taskId,
                                         Long executionId, Object oldStatus, Object newStatus, String remark) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("action", action);
        item.put("occurredAt", time);
        item.put("alarmId", alarmId);
        item.put("taskId", taskId);
        item.put("executionId", executionId);
        item.put("actorId", null);
        item.put("oldStatus", oldStatus);
        item.put("newStatus", newStatus);
        item.put("remark", remark);
        return item;
    }
}
