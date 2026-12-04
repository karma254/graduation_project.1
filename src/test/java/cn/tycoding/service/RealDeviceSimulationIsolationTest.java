package cn.tycoding.service;

import cn.tycoding.entity.Device;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.service.impl.EnhancedDataSimulator;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.mockito.Mockito.*;

class RealDeviceSimulationIsolationTest {
    @Test
    void simulatorNeverWritesDataOrStatusForTheManagedRealDevice() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AnomalyDetectionService detection = mock(AnomalyDetectionService.class);
        HardwareAcquisitionStore hardware = mock(HardwareAcquisitionStore.class);
        AlarmService alarms = mock(AlarmService.class);
        Device real = new Device(); real.setId(9L);
        when(devices.getAllDevices()).thenReturn(Collections.singletonList(real));
        when(hardware.managedDeviceId()).thenReturn(9L);
        new EnhancedDataSimulator(devices, data, detection, hardware, alarms).generateDeviceData();
        verify(data, never()).saveDeviceData(any());
        verify(devices, never()).updateDeviceStatus(any(), any());
        verify(devices).refreshStatusesFromAlarms(Collections.emptyList());
        verifyNoInteractions(detection);
    }

    @Test
    void simulatorOnlyRefreshesTheSampledDeviceWhenRealAndSimulatedDevicesCoexist() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AnomalyDetectionService detection = mock(AnomalyDetectionService.class);
        HardwareAcquisitionStore hardware = mock(HardwareAcquisitionStore.class);
        AlarmService alarms = mock(AlarmService.class);
        Device simulated = new Device();
        simulated.setId(3L);
        simulated.setDeviceType("Centrifugal Pump");
        Device real = new Device();
        real.setId(9L);
        when(devices.getAllDevices()).thenReturn(Arrays.asList(real, simulated));
        when(hardware.managedDeviceId()).thenReturn(9L);

        new EnhancedDataSimulator(devices, data, detection, hardware, alarms).generateDeviceData();

        verify(devices).refreshStatusesFromAlarms(Collections.singletonList(3L));
    }
}
