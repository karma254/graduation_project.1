package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.Alert;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.mapper.AnomalyRecordMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AnomalyDetectionServiceTest {

    @Test
    void dynamicAnomalyCreatesRecordAlarmAndAlert() {
        AnomalyRecordMapper records = mock(AnomalyRecordMapper.class);
        AlarmService alarms = mock(AlarmService.class);
        AlertService alerts = mock(AlertService.class);
        DiagnosisReportService diagnoses = mock(DiagnosisReportService.class);
        DeviceService devices = mock(DeviceService.class);
        when(alarms.createAlarm(eq(7L), isNull(), anyString())).thenReturn(mock(Alarm.class));
        when(alerts.createAlertForAnomaly(isNull(), anyInt(), any(), anyString()))
                .thenReturn(mock(Alert.class));
        AnomalyDetectionService service = new AnomalyDetectionService(records, alarms, alerts,
                diagnoses, devices);
        DeviceData sample = new DeviceData();
        sample.setDeviceId(7L);

        service.recordDynamicAnomaly(sample, "pump", "temperature", 50D, "38.00 ~ 42.00");

        ArgumentCaptor<AnomalyRecord> captor = ArgumentCaptor.forClass(AnomalyRecord.class);
        verify(records).insert(captor.capture());
        assertTrue(captor.getValue().getNormalRange().contains("动态阈值"));
        verify(alarms).createAlarm(eq(7L), isNull(), anyString());
        verify(alerts).createAlertForAnomaly(isNull(), anyInt(), any(), anyString());
    }
}
