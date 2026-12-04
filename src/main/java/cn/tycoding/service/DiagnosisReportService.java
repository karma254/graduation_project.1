package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DiagnosisReport;

import java.util.List;

public interface DiagnosisReportService {

    DiagnosisReport generateDiagnosisReport(AnomalyRecord anomalyRecord, Alarm alarm, Device device);

    DiagnosisReport getByAnomalyRecordId(Long anomalyRecordId);

    DiagnosisReport getByAlarmId(Long alarmId);

    List<DiagnosisReport> getByDeviceId(Long deviceId);
}
