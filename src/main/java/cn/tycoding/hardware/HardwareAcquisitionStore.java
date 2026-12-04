package cn.tycoding.hardware;

import cn.tycoding.config.DeviceWebSocketHandler;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class HardwareAcquisitionStore {
    private final JdbcTemplate jdbc;
    private final DeviceService devices;
    private final DeviceDataService data;
    private final AnomalyDetectionService detection;
    private final TransactionTemplate transactions;

    public HardwareAcquisitionStore(JdbcTemplate jdbc, DeviceService devices, DeviceDataService data,
                                    AnomalyDetectionService detection) {
        this.jdbc = jdbc; this.devices = devices; this.data = data; this.detection = detection;
        this.transactions = new TransactionTemplate(new DataSourceTransactionManager(jdbc.getDataSource()));
    }

    public HardwareSettings loadSettings() {
        return jdbc.queryForObject("SELECT * FROM hardware_acquisition_config WHERE id=1", (rs, row) -> {
            HardwareSettings s = new HardwareSettings();
            long deviceId = rs.getLong("device_id");
            s.deviceId = rs.wasNull() ? null : deviceId;
            s.deviceName = rs.getString("device_name"); s.portName = rs.getString("port_name");
            s.baudRate = rs.getInt("baud_rate"); s.temperatureLimit = rs.getDouble("temperature_limit");
            s.triggerCount = rs.getInt("trigger_count"); s.recoveryCount = rs.getInt("recovery_count");
            s.hysteresis = rs.getDouble("hysteresis"); s.staleSeconds = rs.getInt("stale_seconds");
            s.autoConnect = rs.getBoolean("auto_connect"); s.enabled = rs.getBoolean("enabled");
            return s;
        });
    }

    public HardwareSettings initializeDevice() {
        return transactions.execute(ignored -> initializeDeviceInTransaction());
    }

    private HardwareSettings initializeDeviceInTransaction() {
        jdbc.queryForList("SELECT id FROM hardware_acquisition_config WHERE id=1 FOR UPDATE");
        HardwareSettings settings = loadSettings();
        if (settings.deviceId == null) {
            Device device = new Device();
            device.setDeviceCode("REAL-ESP32-TEMP-" + UUID.randomUUID().toString().substring(0, 8));
            device.setDeviceName(settings.deviceName);
            device.setDeviceType("真实温度采集终端");
            device.setModel("ESP32-C3 + DS18B20"); device.setWorkshop("本地实验");
            device.setLocation("USB温度探头"); device.setStatus(0);
            device.setDescription("真实串口采集设备；温度之外的指标未安装，不生成模拟数据。");
            devices.addDevice(device);
            // Legacy DeviceMapper does not request generated keys.
            if (device.getId() == null) device = devices.getDeviceByCode(device.getDeviceCode());
            if (device == null || device.getId() == null) throw new IllegalStateException("无法创建真实采集设备");
            settings.deviceId = device.getId();
            jdbc.update("UPDATE hardware_acquisition_config SET device_id=? WHERE id=1", settings.deviceId);
        }
        return settings;
    }

    public void saveSettings(HardwareSettings s) {
        transactions.executeWithoutResult(ignored -> saveSettingsInTransaction(s));
    }

    private void saveSettingsInTransaction(HardwareSettings s) {
        jdbc.update("UPDATE hardware_acquisition_config SET device_name=?,port_name=?,baud_rate=?,"
                + "temperature_limit=?,trigger_count=?,recovery_count=?,hysteresis=?,stale_seconds=?,"
                + "auto_connect=?,updated_at=NOW(3) WHERE id=1", s.deviceName, s.portName, s.baudRate,
                s.temperatureLimit, s.triggerCount, s.recoveryCount, s.hysteresis, s.staleSeconds, s.autoConnect);
        jdbc.update("UPDATE device SET device_name=?,update_time=NOW() WHERE id=?", s.deviceName, s.deviceId);
    }

    public void setEnabled(boolean enabled) {
        jdbc.update("UPDATE hardware_acquisition_config SET enabled=?,updated_at=NOW(3) WHERE id=1", enabled);
    }

    public Long managedDeviceId() {
        return jdbc.queryForObject("SELECT device_id FROM hardware_acquisition_config WHERE id=1", Long.class);
    }

    public void markOffline(Long deviceId) {
        if (deviceId != null) devices.updateDeviceStatus(deviceId, 0);
    }

    public Map<String, Object> activeEpisode() {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,anomaly_id AS anomalyId,alarm_id AS alarmId "
                + "FROM hardware_temperature_episode WHERE active_slot=1");
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void saveSample(HardwareSettings s, double temperature, Date receivedAt,
                            TemperatureAlarmState.Decision decision) {
        transactions.executeWithoutResult(ignored -> saveSampleInTransaction(s, temperature, receivedAt, decision));
    }

    private void saveSampleInTransaction(HardwareSettings s, double temperature, Date receivedAt,
                                          TemperatureAlarmState.Decision decision) {
        DeviceData sample = new DeviceData();
        sample.setDeviceId(s.deviceId); sample.setTemperature(temperature); sample.setCollectTime(receivedAt);
        sample.setOtherData("{\"source\":\"hardware\",\"transport\":\"usb_serial\",\"metric\":\"temperature_c\"}");
        data.saveDeviceData(sample);
        Map<String, Object> active = activeEpisode();
        if (decision == TemperatureAlarmState.Decision.TRIGGER && active == null) {
            Long anomalyId = detection.recordHardwareTemperatureAnomaly(sample, "真实温度采集终端", s.temperatureLimit);
            List<Long> alarmIds = jdbc.queryForList("SELECT id FROM alarm WHERE anomaly_record_id=? ORDER BY id DESC LIMIT 1",
                    Long.class, anomalyId);
            jdbc.update("INSERT INTO hardware_temperature_episode "
                    + "(device_id,anomaly_id,alarm_id,temperature_limit,peak_temperature,started_at,active_slot) "
                    + "VALUES (?,?,?,?,?,?,1)", s.deviceId, anomalyId, alarmIds.isEmpty() ? null : alarmIds.get(0),
                    s.temperatureLimit, temperature, receivedAt);
            active = activeEpisode();
        }
        if (active != null) {
            jdbc.update("UPDATE hardware_temperature_episode SET peak_temperature=GREATEST(peak_temperature,?) WHERE id=?",
                    temperature, active.get("id"));
            if (decision == TemperatureAlarmState.Decision.RECOVER) {
                jdbc.update("UPDATE hardware_temperature_episode SET recovered_at=?,active_slot=NULL WHERE id=?",
                        receivedAt, active.get("id"));
                active = null;
            }
        }
        devices.updateDeviceStatus(s.deviceId, active == null ? 1 : 2);
        // The UI must never observe data that is later rolled back.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { DeviceWebSocketHandler.broadcastDeviceData(sample); }
            });
        }
    }

    public Map<String, Object> history(int minutes) {
        if (minutes != 10 && minutes != 60 && minutes != 1440 && minutes != 10080) {
            throw new IllegalArgumentException("请选择10分钟、1小时、24小时或7天");
        }
        Long deviceId = managedDeviceId();
        if (deviceId == null) return Collections.singletonMap("points", Collections.emptyList());
        int bucket = Math.max(1, minutes * 60 / 600);
        List<Map<String, Object>> points = jdbc.query("SELECT MAX(collect_time) AS collected_at,"
                + "AVG(temperature) AS temperature,MIN(temperature) AS minimum,MAX(temperature) AS maximum,COUNT(*) AS samples "
                + "FROM device_data WHERE device_id=? AND collect_time>=DATE_SUB(NOW(), INTERVAL ? MINUTE) "
                + "AND other_data LIKE '%\"source\":\"hardware\"%' "
                + "GROUP BY FLOOR(UNIX_TIMESTAMP(collect_time)/?) ORDER BY collected_at LIMIT 601", (rs, row) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("time", rs.getTimestamp("collected_at").getTime());
            point.put("temperature", rs.getDouble("temperature")); point.put("minimum", rs.getDouble("minimum"));
            point.put("maximum", rs.getDouble("maximum")); point.put("samples", rs.getLong("samples"));
            return point;
        }, deviceId, minutes, bucket);
        double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
        long count = 0;
        for (Map<String, Object> point : points) {
            min = Math.min(min, ((Number) point.get("minimum")).doubleValue());
            max = Math.max(max, ((Number) point.get("maximum")).doubleValue());
            count += ((Number) point.get("samples")).longValue();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("points", points); result.put("count", count); result.put("bucketSeconds", bucket);
        result.put("minimum", count == 0 ? null : min); result.put("maximum", count == 0 ? null : max);
        return result;
    }

    public List<Map<String, Object>> episodes() {
        return jdbc.query("SELECT e.*,a.alarm_status FROM hardware_temperature_episode e "
                + "LEFT JOIN alarm a ON a.id=e.alarm_id ORDER BY e.id DESC LIMIT 50", (rs, row) -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", rs.getLong("id")); result.put("anomalyId", rs.getLong("anomaly_id"));
            result.put("alarmId", rs.getObject("alarm_id")); result.put("threshold", rs.getDouble("temperature_limit"));
            result.put("peakTemperature", rs.getDouble("peak_temperature"));
            result.put("startedAt", rs.getTimestamp("started_at").getTime());
            result.put("recoveredAt", rs.getTimestamp("recovered_at") == null ? null : rs.getTimestamp("recovered_at").getTime());
            result.put("alarmStatus", rs.getString("alarm_status"));
            return result;
        });
    }
}
