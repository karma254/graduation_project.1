package cn.tycoding.service;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.mapper.AnomalyRecordMapper;
import cn.tycoding.service.impl.EnhancedDataSimulator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EnhancedDataSimulatorBehaviorTest {

    @Test
    void fullAlarmCapacityStillCollectsNormalTelemetryWithoutCreatingMoreAlarms() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AlarmService alarms = mock(AlarmService.class);
        AlertService alerts = mock(AlertService.class);
        AnomalyRecordMapper records = mock(AnomalyRecordMapper.class);
        AnomalyDetectionService detector = new AnomalyDetectionService(records, alarms, alerts,
                mock(DiagnosisReportService.class), devices);
        HardwareAcquisitionStore hardware = mock(HardwareAcquisitionStore.class);
        List<Device> simulated = new ArrayList<>();
        for (long id = 1; id <= 25; id++) {
            simulated.add(device(id, id % 2 == 0 ? "Air Compressor" : "Centrifugal Pump"));
        }
        when(devices.getAllDevices()).thenReturn(simulated);
        when(alarms.availableSimulationAlarmSlots()).thenReturn(0);
        EnhancedDataSimulator simulator = new EnhancedDataSimulator(devices, data, detector, hardware, alarms);

        simulator.generateDeviceData();

        ArgumentCaptor<DeviceData> samples = ArgumentCaptor.forClass(DeviceData.class);
        verify(data, org.mockito.Mockito.times(25)).saveDeviceData(samples.capture());
        for (DeviceData sample : samples.getAllValues()) {
            assertFalse(outsideSharedThresholds(sample));
            assertTrue(sample.getOtherData().contains("\"isAnomaly\":false"));
        }
        verify(records, never()).insert(any());
        verify(alarms, never()).createAlarm(any(), any(), anyString());
        verify(devices).refreshStatusesFromAlarms(argThat(ids -> ids.size() == 25 && ids.contains(25L)));
        verify(alarms, never()).getAllAlarms(any(), any(), any(), any(), any());
    }

    @Test
    void injectedAnomaliesActuallyExceedDetectorThresholdsAtApproximatelyThreePercent() throws Exception {
        EnhancedDataSimulator simulator = new EnhancedDataSimulator(mock(DeviceService.class),
                mock(DeviceDataService.class), mock(AnomalyDetectionService.class),
                mock(HardwareAcquisitionStore.class), mock(AlarmService.class));
        Random random = (Random) ReflectionTestUtils.getField(simulator, "random");
        random.setSeed(123456L);
        Method buildSample = EnhancedDataSimulator.class.getDeclaredMethod("buildDeviceData", Device.class, boolean.class);
        buildSample.setAccessible(true);

        for (String type : new String[]{"Centrifugal Pump", "Air Compressor", "Other Device"}) {
            int actualAnomalies = 0;
            Device simulated = device(1L, type);
            for (int index = 0; index < 10_000; index++) {
                DeviceData sample = (DeviceData) buildSample.invoke(simulator, simulated, true);
                boolean markedAsAnomaly = sample.getOtherData().contains("\"isAnomaly\":true");
                boolean actuallyAbnormal = outsideSharedThresholds(sample);
                assertEquals(markedAsAnomaly, actuallyAbnormal,
                        "Injected anomaly must agree with shared thresholds for " + type);
                if (actuallyAbnormal) actualAnomalies++;
            }
            assertTrue(actualAnomalies >= 200 && actualAnomalies <= 500,
                    "Actual anomaly rate must remain within 2% to 5% for " + type + ": " + actualAnomalies);
        }
    }

    @Test
    void aFailedSampleStillRefreshesTheDevicesAlreadySampled() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AnomalyDetectionService detector = mock(AnomalyDetectionService.class);
        HardwareAcquisitionStore hardware = mock(HardwareAcquisitionStore.class);
        AlarmService alarms = mock(AlarmService.class);
        when(devices.getAllDevices()).thenReturn(Arrays.asList(
                device(3L, "Centrifugal Pump"), device(4L, "Air Compressor")));
        when(data.saveDeviceData(any())).thenReturn(1).thenThrow(new IllegalStateException("sample write failed"));

        EnhancedDataSimulator simulator = new EnhancedDataSimulator(devices, data, detector, hardware, alarms);
        assertThrows(IllegalStateException.class, simulator::generateDeviceData);

        verify(devices).refreshStatusesFromAlarms(Collections.singletonList(3L));
    }

    private Device device(long id, String type) {
        Device device = new Device();
        device.setId(id);
        device.setDeviceType(type);
        return device;
    }

    private boolean outsideSharedThresholds(DeviceData sample) {
        return sample.getTemperature() < 20 || sample.getTemperature() > 80
                || sample.getPressure() < 1 || sample.getPressure() > 10
                || sample.getVibration() < 0 || sample.getVibration() > 5
                || sample.getCurrent() < 5 || sample.getCurrent() > 20
                || sample.getVoltage() < 210 || sample.getVoltage() > 245
                || sample.getHumidity() < 20 || sample.getHumidity() > 80;
    }
}
