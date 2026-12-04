package cn.tycoding.hardware;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HardwareAcquisitionTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void decoderRejectsBootTextAndInvalidTemperatures() {
        HardwareSampleDecoder decoder = new HardwareSampleDecoder(mapper);
        assertNull(decoder.decode("MicroPython v1.29.0"));
        assertNull(decoder.decode("[]"));
        assertNull(decoder.decode("{\"status\":\"ok\",\"temperature_c\":NaN}"));
        for (String invalid : new String[]{"true", "null", "\"24\"", "-127", "126"}) {
            HardwareSampleDecoder.Sample sample = decoder.decode("{\"status\":\"ok\",\"temperature_c\":" + invalid + "}");
            assertNotNull(sample); assertEquals("invalid_reading", sample.status); assertNull(sample.temperature);
        }
        assertEquals(23.88D, decoder.decode("{\"status\":\"ok\",\"temperature_c\":23.88}").temperature);
    }

    @Test
    void sustainedHighTemperatureCreatesOneEpisodeAndHysteresisPreventsFlapping() {
        Fixture f = new Fixture(false);
        f.line(31); f.line(31); f.line(31); f.line(32); f.line(33);
        assertEquals(true, f.service.status().get("episodeActive"));
        verify(f.store, times(1)).saveSample(any(), anyDouble(), any(), eq(TemperatureAlarmState.Decision.TRIGGER));
        f.line(29.8); f.line(29.7); f.line(29.6);
        assertEquals(true, f.service.status().get("episodeActive"));
        f.line(29.4); f.line(29.3); f.line(29.2);
        assertEquals(false, f.service.status().get("episodeActive"));
        verify(f.store, times(1)).saveSample(any(), anyDouble(), any(), eq(TemperatureAlarmState.Decision.RECOVER));
    }

    @Test
    void failuresAndCommunicationGapsBreakConsecutiveSamplesWithoutRecoveringAnActiveEpisode() {
        Fixture f = new Fixture(false);
        f.line(31); f.line(31);
        f.service.acceptLine("{\"status\":\"sensor_not_found\"}");
        f.line(31);
        assertEquals(false, f.service.status().get("episodeActive"));
        f.now.addAndGet(9000); f.service.pollOnce();
        assertEquals("stale", f.service.status().get("state"));
        assertNull(f.service.status().get("currentTemperature"));
        f.line(31); f.line(31);
        assertEquals(false, f.service.status().get("episodeActive"));
        f.line(31);
        assertEquals(true, f.service.status().get("episodeActive"));
        f.service.stop();
        assertEquals(true, f.service.status().get("episodeActive"));
        verify(f.store, never()).saveSample(any(), anyDouble(), any(), eq(TemperatureAlarmState.Decision.RECOVER));
    }

    @Test
    void zeroHysteresisDoesNotTreatTheTriggerBoundaryAsRecovered() {
        HardwareSettings settings = new HardwareSettings(); settings.hysteresis = 0;
        TemperatureAlarmState state = new TemperatureAlarmState(true);
        for (int i = 0; i < 10; i++) assertEquals(TemperatureAlarmState.Decision.NONE, state.evaluate(30, settings));
        assertEquals(TemperatureAlarmState.Decision.NONE, state.evaluate(29, settings));
        assertEquals(TemperatureAlarmState.Decision.NONE, state.evaluate(29, settings));
        assertEquals(TemperatureAlarmState.Decision.RECOVER, state.evaluate(29, settings));
    }

    @Test
    void activeEpisodeIsRestoredAcrossServiceRestartAndDoesNotGenerateAnotherAlarm() {
        Fixture f = new Fixture(true);
        for (int i = 0; i < 8; i++) f.line(35);
        verify(f.store, never()).saveSample(any(), anyDouble(), any(), eq(TemperatureAlarmState.Decision.TRIGGER));
        assertEquals(true, f.service.status().get("episodeActive"));
    }

    @Test
    void invalidSamplesAndFailedStorageNeverAppearAsCurrentSavedMeasurements() {
        Fixture f = new Fixture(false);
        f.service.acceptLine("{\"status\":\"ok\",\"temperature_c\":true}");
        verify(f.store, never()).saveSample(any(), anyDouble(), any(), any());
        doThrow(new IllegalStateException("database offline")).when(f.store).saveSample(any(), anyDouble(), any(), any());
        f.line(24);
        Map<String, Object> status = f.service.status();
        assertEquals("storage_error", status.get("state"));
        assertEquals(0L, status.get("sampleCount"));
        assertNull(status.get("currentTemperature"));
        assertEquals(false, status.get("episodeActive"));
    }

    @Test
    void deviceIdentityAndCollectionEnabledCannotBeChangedThroughSettingsBody() {
        Fixture f = new Fixture(false);
        HardwareSettings incoming = new HardwareSettings(); incoming.deviceId = 999L; incoming.enabled = false;
        HardwareSettings saved = f.service.saveSettings(incoming);
        assertEquals(9L, saved.deviceId); assertTrue(saved.enabled);
        assertEquals(true, f.service.status().get("running"));
        incoming.portName = "C:/Windows/file";
        assertThrows(IllegalArgumentException.class, () -> f.service.saveSettings(incoming));
    }

    private class Fixture {
        final HardwareAcquisitionStore store = mock(HardwareAcquisitionStore.class);
        final HardwareSerialPort serial = mock(HardwareSerialPort.class);
        final AtomicLong now = new AtomicLong(100000);
        final HardwareAcquisitionService service;
        Fixture(boolean active) {
            HardwareSettings settings = new HardwareSettings(); settings.deviceId = 9L;
            when(store.initializeDevice()).thenReturn(settings);
            when(store.activeEpisode()).thenReturn(active ? Collections.singletonMap("id", 5L) : null);
            when(serial.isOpen()).thenReturn(false, true);
            when(serial.open("COM3", 115200)).thenReturn(true);
            when(serial.readAvailable()).thenReturn("");
            service = new HardwareAcquisitionService(store, serial, new HardwareSampleDecoder(mapper), mapper, now::get);
            service.initializeState(); service.start(); service.pollOnce();
        }
        void line(double temperature) {
            now.addAndGet(1800);
            service.acceptLine("{\"status\":\"ok\",\"temperature_c\":" + temperature + "}");
        }
    }
}
