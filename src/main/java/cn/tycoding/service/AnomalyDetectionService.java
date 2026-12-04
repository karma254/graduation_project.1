package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.Alert;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.mapper.AnomalyRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AnomalyDetectionService {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionService.class);

    private final AnomalyRecordMapper anomalyRecordMapper;
    private final AlarmService alarmService;
    private final AlertService alertService;
    private final DiagnosisReportService diagnosisReportService;
    private final DeviceService deviceService;
    private final Map<String, Range> normalRanges = new LinkedHashMap<>();

    public AnomalyDetectionService(AnomalyRecordMapper anomalyRecordMapper,
                                   AlarmService alarmService,
                                   AlertService alertService,
                                   DiagnosisReportService diagnosisReportService,
                                   DeviceService deviceService) {
        this.anomalyRecordMapper = anomalyRecordMapper;
        this.alarmService = alarmService;
        this.alertService = alertService;
        this.diagnosisReportService = diagnosisReportService;
        this.deviceService = deviceService;
        initNormalRanges();
    }

    private void initNormalRanges() {
        normalRanges.put("temperature", new Range(20.0, 80.0));
        normalRanges.put("pressure", new Range(1.0, 10.0));
        normalRanges.put("vibration", new Range(0.0, 5.0));
        normalRanges.put("current", new Range(5.0, 20.0));
        normalRanges.put("humidity", new Range(20.0, 80.0));
        normalRanges.put("voltage", new Range(210.0, 245.0));
    }

    public boolean detectAnomaly(DeviceData deviceData, String deviceType) {
        return detectAndRecord(deviceData, deviceType);
    }

    public void recordDynamicAnomaly(DeviceData deviceData, String deviceType, String anomalyType,
                                     Double value, String normalRange) {
        if (value == null) {
            throw new IllegalArgumentException("动态阈值异常值不能为空");
        }
        createAnomalyRecordAndAlarm(deviceData, anomalyType, value, "动态阈值 " + normalRange, deviceType);
    }
    public boolean detectAndRecord(DeviceData deviceData) {
        return detectAndRecord(deviceData, null);
    }

    public boolean detectAndRecord(DeviceData deviceData, String deviceType) {
        boolean hasAnomaly = false;
        hasAnomaly |= checkField(deviceData, "temperature", deviceData.getTemperature(), "temperature", deviceType);
        hasAnomaly |= checkField(deviceData, "pressure", deviceData.getPressure(), "pressure", deviceType);
        hasAnomaly |= checkField(deviceData, "vibration", deviceData.getVibration(), "vibration", deviceType);
        hasAnomaly |= checkField(deviceData, "current", deviceData.getCurrent(), "current", deviceType);
        hasAnomaly |= checkField(deviceData, "humidity", deviceData.getHumidity(), "humidity", deviceType);
        hasAnomaly |= checkField(deviceData, "voltage", deviceData.getVoltage(), "voltage", deviceType);

        if (hasAnomaly) {
            log.info("Anomaly detected for deviceId={} at {}", deviceData.getDeviceId(), deviceData.getCollectTime());
        } else {
            log.debug("No anomaly detected for deviceId={} at {}", deviceData.getDeviceId(), deviceData.getCollectTime());
        }
        return hasAnomaly;
    }

    private boolean checkField(DeviceData deviceData, String fieldName, Double value, String anomalyType, String deviceType) {
        if (value == null) {
            return false;
        }

        Range range = normalRanges.get(fieldName);
        if (range == null || range.contains(value)) {
            return false;
        }

        createAnomalyRecordAndAlarm(deviceData, anomalyType, value, range.asText(), deviceType);
        return true;
    }

    public Long recordHardwareTemperatureAnomaly(DeviceData sample, String deviceType, double limit) {
        return createAnomalyRecordAndAlarm(sample, "temperature", sample.getTemperature(),
                String.format(java.util.Locale.ROOT, "真实采集温度上限 < %.2f °C", limit), deviceType).getId();
    }

    private AnomalyRecord createAnomalyRecordAndAlarm(DeviceData deviceData, String anomalyType, Double anomalyValue, String normalRange, String deviceType) {
        AnomalyRecord anomalyRecord = new AnomalyRecord();
        anomalyRecord.setDeviceId(deviceData.getDeviceId());
        anomalyRecord.setAnomalyTime(deviceData.getCollectTime() != null ? deviceData.getCollectTime() : new Date());
        anomalyRecord.setAnomalyType(anomalyType);
        anomalyRecord.setAnomalyValue(anomalyValue);
        anomalyRecord.setNormalRange(normalRange);
        anomalyRecord.setDescription(anomalyType + ": " + anomalyValue + ", normal range " + normalRange);
        anomalyRecord.setStatus(0);

        anomalyRecordMapper.insert(anomalyRecord);
        log.info("Inserted anomaly_record for deviceId={}, type={}, value={}",
                anomalyRecord.getDeviceId(), anomalyType, anomalyValue);

        Alarm alarm = alarmService.createAlarm(deviceData.getDeviceId(), anomalyRecord.getId(), determineAlarmLevel(anomalyType));
        log.info("Inserted alarm for anomalyRecordId={}, alarmId={}, level={}",
                anomalyRecord.getId(), alarm.getId(), alarm.getAlarmLevel());

        Alert alert = alertService.createAlertForAnomaly(
                anomalyRecord.getId(),
                determineAlertLevel(anomalyType),
                anomalyRecord.getAnomalyTime(),
                buildAlertMessage(deviceData.getDeviceId(), anomalyType, anomalyValue, normalRange)
        );
        log.info("Inserted alert for anomalyRecordId={}, alertId={}, level={}",
                anomalyRecord.getId(), alert.getId(), alert.getAlertLevel());

        try {
            Device device = resolveDevice(deviceData.getDeviceId(), deviceType);
            diagnosisReportService.generateDiagnosisReport(anomalyRecord, alarm, device);
        } catch (Exception e) {
            log.error("Failed to generate diagnosis report for anomalyRecordId={}, alarmId={}",
                    anomalyRecord.getId(), alarm.getId(), e);
        }
        return anomalyRecord;
    }

    private String determineAlarmLevel(String anomalyType) {
        if ("temperature".equals(anomalyType) || "vibration".equals(anomalyType)) {
            return "严重";
        }
        if ("pressure".equals(anomalyType)) {
            return "中度";
        }
        return "轻微";
    }

    private Integer determineAlertLevel(String anomalyType) {
        if ("temperature".equals(anomalyType) || "vibration".equals(anomalyType)) {
            return 3;
        }
        if ("pressure".equals(anomalyType)) {
            return 2;
        }
        return 1;
    }

    private String buildAlertMessage(Long deviceId, String anomalyType, Double anomalyValue, String normalRange) {
        return String.format("设备%s出现%s异常，当前值%.2f，正常范围%s",
                deviceId == null ? "未知" : String.valueOf(deviceId),
                readableAnomalyType(anomalyType),
                anomalyValue,
                normalRange);
    }

    private String readableAnomalyType(String anomalyType) {
        if ("temperature".equals(anomalyType)) {
            return "温度";
        }
        if ("pressure".equals(anomalyType)) {
            return "压力";
        }
        if ("vibration".equals(anomalyType)) {
            return "振动";
        }
        if ("current".equals(anomalyType)) {
            return "电流";
        }
        if ("humidity".equals(anomalyType)) {
            return "湿度";
        }
        if ("voltage".equals(anomalyType)) {
            return "电压";
        }
        return anomalyType;
    }

    private Device resolveDevice(Long deviceId, String deviceType) {
        if (deviceType != null && !deviceType.trim().isEmpty()) {
            Device device = new Device();
            device.setId(deviceId);
            device.setDeviceType(deviceType);
            return device;
        }
        if (deviceId == null) {
            return null;
        }
        return deviceService.getDeviceById(deviceId);
    }

    private static class Range {
        private final double min;
        private final double max;

        private Range(double min, double max) {
            this.min = min;
            this.max = max;
        }

        private boolean contains(double value) {
            return value >= min && value <= max;
        }

        private String asText() {
            return min + "-" + max;
        }
    }
}
