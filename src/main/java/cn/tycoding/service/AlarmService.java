package cn.tycoding.service;

import cn.tycoding.entity.Alarm;

import java.util.List;
import java.util.Map;

public interface AlarmService {

    Alarm createAlarm(Long deviceId, Long anomalyRecordId, String alarmLevel);

    List<Alarm> getAllAlarms(Long deviceId, String alarmLevel, String alarmStatus, String startTime, String endTime);

    List<Alarm> getUnprocessedAlarms();

    int availableSimulationAlarmSlots();

    Alarm getAlarmById(Long id);

    int processAlarm(Long id, String handler, String handleRemark);

    int archiveAlarm(Long id);

    Long countTodayAlarms();

    Long countUnprocessedAlarms();

    List<Map<String, Object>> countAlarmsByLevel();

    List<Map<String, Object>> countAlarmsByDevice();
}
