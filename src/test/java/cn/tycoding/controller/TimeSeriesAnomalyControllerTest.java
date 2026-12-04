package cn.tycoding.controller;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.entity.Result;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TimeSeriesAnomalyControllerTest {

    @Test
    void dynamicOnlyViolationIsSentToAlarmPipeline() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AnomalyDetectionService detection = mock(AnomalyDetectionService.class);
        TimeSeriesAnomalyController controller = new TimeSeriesAnomalyController(devices, data, detection);
        Device device = new Device();
        device.setId(7L);
        device.setDeviceType("pump");
        when(devices.getDeviceById(7L)).thenReturn(device);
        DeviceData normal = sample(7L, 40D);
        when(data.getDeviceDataByDeviceId(7L)).thenReturn(Arrays.asList(normal, normal, normal, normal, normal));
        when(detection.detectAnomaly(any(DeviceData.class), eq("pump"))).thenReturn(false);

        Result result = controller.dynamicThreshold(sample(7L, 50D));

        assertTrue(result.isSuccess());
        assertEquals(1, result.getCode());
        verify(detection).recordDynamicAnomaly(any(DeviceData.class), eq("pump"),
                eq("temperature"), eq(50D), anyString());
    }

    @Test
    void staticViolationDoesNotCreateDuplicateDynamicRecord() {
        DeviceService devices = mock(DeviceService.class);
        DeviceDataService data = mock(DeviceDataService.class);
        AnomalyDetectionService detection = mock(AnomalyDetectionService.class);
        TimeSeriesAnomalyController controller = new TimeSeriesAnomalyController(devices, data, detection);
        Device device = new Device();
        device.setId(7L);
        device.setDeviceType("pump");
        when(devices.getDeviceById(7L)).thenReturn(device);
        DeviceData normal = sample(7L, 40D);
        when(data.getDeviceDataByDeviceId(7L)).thenReturn(Arrays.asList(normal, normal, normal, normal, normal));
        when(detection.detectAnomaly(any(DeviceData.class), eq("pump"))).thenReturn(true);

        Result result = controller.dynamicThreshold(sample(7L, 90D));

        assertEquals(1, result.getCode());
        verify(detection, never()).recordDynamicAnomaly(any(DeviceData.class), anyString(),
                anyString(), anyDouble(), anyString());
    }

    private DeviceData sample(Long deviceId, Double temperature) {
        DeviceData sample = new DeviceData();
        sample.setDeviceId(deviceId);
        sample.setTemperature(temperature);
        sample.setVibration(1D);
        sample.setPressure(5D);
        sample.setHumidity(50D);
        return sample;
    }
}
