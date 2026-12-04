package cn.tycoding.hardware;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

@Service
public class HardwareAcquisitionService {
    private static final Logger log = LoggerFactory.getLogger(HardwareAcquisitionService.class);
    private final HardwareAcquisitionStore store;
    private final HardwareSerialPort serial;
    private final HardwareSampleDecoder decoder;
    private final ObjectMapper mapper;
    private final LongSupplier clock;
    private HardwareSettings settings;
    private TemperatureAlarmState alarmState;
    private ScheduledExecutorService executor;
    private final StringBuilder buffer = new StringBuilder();
    private boolean running;
    private boolean connected;
    private boolean closed;
    private String state = "stopped";
    private String message = "采集尚未启动";
    private long connectedAt;
    private long nextConnectAt;
    private long lastMessageAt;
    private Long lastSavedAt;
    private Double lastTemperature;
    private long sampleCount;
    private long invalidCount;

    @Autowired
    public HardwareAcquisitionService(HardwareAcquisitionStore store, HardwareSerialPort serial,
                                       HardwareSampleDecoder decoder, ObjectMapper mapper) {
        this(store, serial, decoder, mapper, System::currentTimeMillis);
    }

    HardwareAcquisitionService(HardwareAcquisitionStore store, HardwareSerialPort serial,
                               HardwareSampleDecoder decoder, ObjectMapper mapper, LongSupplier clock) {
        this.store = store; this.serial = serial; this.decoder = decoder; this.mapper = mapper; this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void initialize() {
        initializeState();
        running = settings.enabled && settings.autoConnect;
        state = running ? "connecting" : "stopped";
        message = running ? "正在连接温度采集器" : "点击开始采集，读取真实温度";
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "real-temperature-collector"); thread.setDaemon(true); return thread;
        });
        executor.scheduleWithFixedDelay(this::safePoll, 0, 150, TimeUnit.MILLISECONDS);
    }

    synchronized void initializeState() {
        settings = store.initializeDevice();
        alarmState = new TemperatureAlarmState(store.activeEpisode() != null);
        store.markOffline(settings.deviceId);
    }

    public synchronized HardwareSettings getSettings() {
        return mapper.convertValue(settings, HardwareSettings.class);
    }

    public synchronized HardwareSettings saveSettings(HardwareSettings incoming) {
        if (incoming == null) throw new IllegalArgumentException("设置不能为空");
        incoming.validate();
        incoming.deviceId = settings.deviceId;
        incoming.enabled = settings.enabled;
        boolean changePort = !incoming.portName.equals(settings.portName) || incoming.baudRate != settings.baudRate;
        store.saveSettings(incoming);
        settings = mapper.convertValue(incoming, HardwareSettings.class);
        alarmState.resetConsecutive();
        if (changePort) {
            closePort();
            nextConnectAt = 0;
            state = running ? "connecting" : "stopped";
            message = running ? "设置已保存，正在连接新串口" : "设置已保存";
        }
        return getSettings();
    }

    public synchronized Map<String, Object> start() {
        store.setEnabled(true);
        settings.enabled = true;
        if (!running) {
            running = true; nextConnectAt = 0; alarmState.resetConsecutive();
            state = "connecting"; message = "正在连接温度采集器";
        }
        return status();
    }

    public synchronized Map<String, Object> stop() {
        running = false; closePort();
        store.setEnabled(false); settings.enabled = false;
        state = "stopped"; message = "采集已停止，历史数据已保留";
        return status();
    }

    public synchronized Map<String, Object> status() {
        long now = clock.getAsLong();
        boolean fresh = running && connected && "online".equals(state) && lastSavedAt != null
                && now - lastSavedAt < settings.staleSeconds * 1000L;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("running", running); result.put("connected", connected); result.put("state", state);
        result.put("message", message); result.put("currentTemperature", fresh ? lastTemperature : null);
        result.put("lastTemperature", lastTemperature); result.put("lastSavedAt", lastSavedAt);
        result.put("sampleCount", sampleCount); result.put("invalidCount", invalidCount);
        result.put("episodeActive", alarmState.isActive()); result.put("highCount", alarmState.getHighCount());
        result.put("recoveryCount", alarmState.getNormalCount()); result.put("deviceId", settings.deviceId);
        result.put("deviceName", settings.deviceName); result.put("portName", settings.portName);
        result.put("temperatureLimit", settings.temperatureLimit); result.put("serverTime", now);
        return result;
    }

    public List<Map<String, Object>> ports() { return serial.listPorts(); }

    private void safePoll() {
        try { pollOnce(); }
        catch (Exception | LinkageError error) {
            synchronized (this) {
                state = "port_error"; message = "采集连接失败，请检查串口及占用情况";
                try { closePort(); } catch (Exception ignored) { }
                nextConnectAt = clock.getAsLong() + 3000;
            }
            log.warn("Real temperature collection failed: {}", error.getMessage());
        }
    }

    synchronized void pollOnce() {
        if (closed || !running) return;
        long now = clock.getAsLong();
        if (!serial.isOpen()) {
            if (connected) {
                closePort(); state = "port_error"; message = "USB连接已断开，正在自动重连";
            }
            if (now < nextConnectAt) return;
            nextConnectAt = now + 3000;
            if (!serial.open(settings.portName, settings.baudRate)) {
                state = "port_error";
                message = "无法打开" + settings.portName + "，请连接USB并关闭桌面温度窗口或其他串口程序";
                return;
            }
            connected = true; connectedAt = now; lastMessageAt = 0; buffer.setLength(0);
            state = "waiting"; message = "串口已连接，等待温度探头数据";
        }
        String chunk = serial.readAvailable();
        if (!chunk.isEmpty()) {
            buffer.append(chunk);
            int end;
            while ((end = buffer.indexOf("\n")) >= 0) {
                String line = buffer.substring(0, end).trim(); buffer.delete(0, end + 1);
                acceptLine(line);
            }
            if (buffer.length() > 4096) { buffer.setLength(0); invalidCount++; alarmState.resetConsecutive(); }
        }
        long reference = lastMessageAt == 0 ? connectedAt : lastMessageAt;
        if (now - reference >= settings.staleSeconds * 1000L && !"stale".equals(state)) {
            state = "stale"; message = "温度数据已中断，请检查探头或按一下开发板RESET";
            alarmState.resetConsecutive(); store.markOffline(settings.deviceId);
        }
    }

    synchronized void acceptLine(String line) {
        HardwareSampleDecoder.Sample sample = decoder.decode(line);
        if (sample == null) return;
        long now = clock.getAsLong();
        lastMessageAt = now;
        if (!"ok".equals(sample.status)) {
            invalidCount++; alarmState.resetConsecutive();
            state = "sensor_error";
            message = "sensor_not_found".equals(sample.status) ? "未找到温度探头，请断电检查接线" : "探头读数无效，请检查连接";
            store.markOffline(settings.deviceId);
            return;
        }
        if (lastSavedAt != null && now - lastSavedAt >= settings.staleSeconds * 1000L) {
            alarmState.resetConsecutive();
        }
        TemperatureAlarmState.Decision decision = alarmState.evaluate(sample.temperature, settings);
        try {
            store.saveSample(settings, sample.temperature, new Date(now), decision);
        } catch (Exception error) {
            state = "storage_error"; message = "读数已收到，但保存失败，请检查数据库";
            alarmState.resetConsecutive();
            log.error("Failed to persist real temperature for device {}", settings.deviceId, error);
            return;
        }
        alarmState.commit(decision);
        lastTemperature = sample.temperature; lastSavedAt = now; sampleCount++;
        state = "online";
        message = alarmState.isActive() ? "温度持续超限，已联动网站告警中心" : "正在采集真实温度";
    }

    private void closePort() {
        serial.close(); connected = false; buffer.setLength(0);
        if (alarmState != null) alarmState.resetConsecutive();
        if (settings != null) store.markOffline(settings.deviceId);
    }

    @PreDestroy
    public synchronized void shutdown() {
        closed = true; running = false;
        if (executor != null) executor.shutdownNow();
        closePort();
        // Do not clear persisted enabled: an intentional website restart can resume collection.
    }
}
