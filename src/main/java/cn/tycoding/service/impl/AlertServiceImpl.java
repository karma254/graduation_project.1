package cn.tycoding.service.impl;

import cn.tycoding.entity.Alert;
import cn.tycoding.mapper.AlertMapper;
import cn.tycoding.service.AlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class AlertServiceImpl implements AlertService {

    @Autowired
    private AlertMapper alertMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${alert.retention.max-records:10}")
    private int maxAlertRows = 10;

    @Value("${alert.retention.minimum-duration-minutes:30}")
    private int minimumRetentionMinutes = 30;

    @Override
    public List<Alert> getAllAlerts() {
        return filterInvalidAlerts(alertMapper.selectAll());
    }

    @Override
    public List<Alert> getAlertsByStatus(Integer status) {
        return filterInvalidAlerts(alertMapper.selectByStatus(status));
    }

    @Override
    public List<Alert> getAlertsByDeviceId(Long deviceId) {
        return filterInvalidAlerts(alertMapper.selectByDeviceId(deviceId));
    }

    @Override
    public List<Alert> getAlertsByAlertType(String alertType) {
        return filterInvalidAlerts(alertMapper.selectByAlertType(alertType));
    }

    @Override
    public Alert getAlertById(Long id) {
        return alertMapper.selectById(id);
    }

    @Override
    public int updateAlertStatus(Long id, Integer status) {
        return alertMapper.updateStatus(id, status);
    }

    @Override
    @Transactional
    public int handleAlert(Long id, String handler, String handleRemark) {
        String handleTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        return alertMapper.updateHandleInfo(id, handler, handleTime, handleRemark);
    }

    @Override
    @Transactional
    public int handleAllUnhandledAlerts(String handler, String handleRemark) {
        String safeHandler = handler == null || handler.trim().isEmpty() ? "system" : handler.trim();
        String safeRemark = handleRemark == null || handleRemark.trim().isEmpty()
                ? "Batch handled from alert center"
                : handleRemark.trim();
        String handleTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        return alertMapper.updateStatusByCurrentStatus(0, 2, safeHandler, handleTime, safeRemark);
    }

    @Override
    public long countByStatus(Integer status) {
        return alertMapper.countByStatus(status);
    }

    @Override
    public Alert createAlertForAnomaly(Long anomalyId, Integer alertLevel, Date alertTime, String alertMessage) {
        Alert alert = new Alert();
        alert.setAnomalyId(anomalyId);
        alert.setAlertLevel(alertLevel);
        alert.setAlertTime(alertTime == null ? new Date() : alertTime);
        alert.setAlertMessage(alertMessage);
        alert.setAlertContent(alertMessage);
        alert.setStatus(0);
        alertMapper.insert(alert);
        trimAlertTable();
        pushAlertToWebSocket(alert);
        return alert;
    }

    private List<Alert> filterInvalidAlerts(List<Alert> alerts) {
        if (alerts == null) {
            return java.util.Collections.emptyList();
        }
        List<Alert> filtered = new java.util.ArrayList<>();
        for (Alert alert : alerts) {
            if (alert == null) {
                continue;
            }
            boolean hasTime = alert.getAlertTime() != null;
            boolean hasMessage = alert.getAlertMessage() != null && !alert.getAlertMessage().trim().isEmpty();
            boolean hasLevel = alert.getAlertLevel() != null;
            if (hasTime || hasMessage || hasLevel) {
                filtered.add(alert);
            }
        }
        return filtered;
    }

    public void pushAlertToWebSocket(Alert alert) {
        try {
            cn.tycoding.config.DeviceWebSocketHandler.broadcastAlert(alert);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void trimAlertTable() {
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM alert ORDER BY id DESC LIMIT ?, 1",
                Long.class,
                Math.max(1, maxAlertRows)
        );
        if (ids.isEmpty()) {
            return;
        }
        Date retentionCutoff = new Date(System.currentTimeMillis()
                - Math.max(0, minimumRetentionMinutes) * 60_000L);
        jdbcTemplate.update("DELETE FROM alert WHERE id <= ? AND alert_time < ? "
                        + "AND (status = 2 OR EXISTS (SELECT 1 FROM alarm a "
                        + "WHERE a.anomaly_record_id = alert.anomaly_id "
                        + "AND a.alarm_status IN ('已处理', '已归档'))) "
                        + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.anomaly_id = alert.anomaly_id)",
                ids.get(0), retentionCutoff);
    }
}
