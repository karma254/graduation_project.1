package cn.tycoding.service.impl;

import cn.tycoding.entity.Alarm;
import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.service.AlarmService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class AlarmServiceImpl implements AlarmService {

    private static final Logger log = LoggerFactory.getLogger(AlarmServiceImpl.class);

    private final AlarmMapper alarmMapper;
    private final JdbcTemplate jdbcTemplate;

    @Value("${alert.retention.max-records:10}")
    private int maxAlarmRows = 10;

    @Value("${alert.retention.minimum-duration-minutes:30}")
    private int minimumRetentionMinutes = 30;

    public AlarmServiceImpl(AlarmMapper alarmMapper, JdbcTemplate jdbcTemplate) {
        this.alarmMapper = alarmMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Alarm createAlarm(Long deviceId, Long anomalyRecordId, String alarmLevel) {
        Alarm alarm = new Alarm();
        alarm.setDeviceId(deviceId);
        alarm.setAnomalyRecordId(anomalyRecordId);
        alarm.setAlarmLevel(alarmLevel);
        alarm.setAlarmTime(new Date());
        alarm.setAlarmStatus("未处理");
        alarmMapper.insert(alarm);
        trimAlarmTable();
        log.info("Created alarm for deviceId={}, anomalyRecordId={}, level={}", deviceId, anomalyRecordId, alarmLevel);
        return alarm;
    }

    @Override
    public List<Alarm> getAllAlarms(Long deviceId, String alarmLevel, String alarmStatus, String startTime, String endTime) {
        return alarmMapper.selectByFilters(deviceId, alarmLevel, alarmStatus, startTime, endTime);
    }

    @Override
    public List<Alarm> getUnprocessedAlarms() {
        return alarmMapper.selectUnprocessed();
    }

    @Override
    @Transactional
    public int availableSimulationAlarmSlots() {
        int capacity = Math.max(1, maxAlarmRows);
        long rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM alarm", Long.class);
        if (rowCount >= capacity) {
            // Release a slot only after an old alarm is handled and eligible for retention cleanup.
            List<Long> eligible = jdbcTemplate.queryForList(
                    "SELECT id FROM alarm WHERE alarm_status IN ('已处理', '已归档') AND alarm_time < ? "
                            + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                            + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.alarm_id = alarm.id) "
                            + "ORDER BY id LIMIT 1", Long.class, retentionCutoff());
            if (eligible.isEmpty()) {
                return 0;
            }
            trimHandledAlarmsThrough(eligible.get(0));
            rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM alarm", Long.class);
        }
        return (int) Math.max(0L, capacity - rowCount);
    }

    @Override
    public Alarm getAlarmById(Long id) {
        return alarmMapper.selectById(id);
    }

    @Override
    public int processAlarm(Long id, String handler, String handleRemark) {
        int result = alarmMapper.updateHandler(id, handler, new Date(), handleRemark, "已处理");
        if (result > 0) {
            log.info("Processed alarm id={}, handler={}", id, handler);
        }
        return result;
    }

    @Override
    public int archiveAlarm(Long id) {
        int result = alarmMapper.updateStatus(id, "已归档");
        log.info("Archived alarm id={}", id);
        return result;
    }

    @Override
    public Long countTodayAlarms() {
        return alarmMapper.countToday();
    }

    @Override
    public Long countUnprocessedAlarms() {
        return alarmMapper.countUnprocessed();
    }

    @Override
    public List<Map<String, Object>> countAlarmsByLevel() {
        return alarmMapper.countByLevel();
    }

    @Override
    public List<Map<String, Object>> countAlarmsByDevice() {
        return alarmMapper.countByDevice();
    }

    private void trimAlarmTable() {
        Long cutoffId = findNthNewestAlarmId(Math.max(1, maxAlarmRows));
        if (cutoffId == null) {
            return;
        }
        trimHandledAlarmsThrough(cutoffId);
    }

    private Date retentionCutoff() {
        return new Date(System.currentTimeMillis() - Math.max(0, minimumRetentionMinutes) * 60_000L);
    }

    private void trimHandledAlarmsThrough(Long cutoffId) {
        Date retentionCutoff = retentionCutoff();
        // The alert table mirrors alarm; remove paired rows while their handled status is still available.
        jdbcTemplate.update("DELETE FROM alert WHERE anomaly_id IN ("
                        + "SELECT anomaly_record_id FROM alarm WHERE id <= ? "
                        + "AND alarm_status IN ('已处理', '已归档') AND alarm_time < ? "
                        + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                        + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.alarm_id = alarm.id)) "
                        + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.anomaly_id = alert.anomaly_id)",
                cutoffId, retentionCutoff);
        jdbcTemplate.update("DELETE FROM diagnosis_report WHERE alarm_id IN ("
                        + "SELECT id FROM alarm WHERE id <= ? "
                        + "AND alarm_status IN ('已处理', '已归档') AND alarm_time < ? "
                        + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                        + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.alarm_id = alarm.id))",
                cutoffId, retentionCutoff);
        jdbcTemplate.update("DELETE FROM alarm WHERE id <= ? "
                        + "AND alarm_status IN ('已处理', '已归档') AND alarm_time < ? "
                        + "AND NOT EXISTS (SELECT 1 FROM task WHERE task.alarm_id = alarm.id) "
                        + "AND NOT EXISTS (SELECT 1 FROM hardware_temperature_episode h WHERE h.alarm_id = alarm.id)",
                cutoffId, retentionCutoff);
        jdbcTemplate.update(
                "DELETE FROM anomaly_record WHERE id <= ? " +
                        "AND id NOT IN (SELECT anomaly_record_id FROM diagnosis_report WHERE anomaly_record_id IS NOT NULL) " +
                        "AND id NOT IN (SELECT anomaly_record_id FROM alarm WHERE anomaly_record_id IS NOT NULL) " +
                        "AND id NOT IN (SELECT anomaly_id FROM alert WHERE anomaly_id IS NOT NULL) " +
                        "AND id NOT IN (SELECT anomaly_id FROM hardware_temperature_episode)",
                cutoffId
        );
    }

    private Long findNthNewestAlarmId(int keepRows) {
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM alarm ORDER BY id DESC LIMIT ?, 1",
                Long.class,
                keepRows
        );
        return ids.isEmpty() ? null : ids.get(0);
    }
}
