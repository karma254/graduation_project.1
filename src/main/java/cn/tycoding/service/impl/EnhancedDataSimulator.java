package cn.tycoding.service.impl;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "simulation.enabled", havingValue = "true")
public class EnhancedDataSimulator {

    private static final Logger log = LoggerFactory.getLogger(EnhancedDataSimulator.class);
    private static final int RETENTION_DAYS = 7;

    private final DeviceService deviceService;
    private final DeviceDataService deviceDataService;
    private final AnomalyDetectionService anomalyDetectionService;
    private final HardwareAcquisitionStore hardwareStore;
    private final AlarmService alarmService;
    private final Random random = new Random();

    @Value("${simulation.alarm-rate-percent:3}")
    private int configuredAlarmRatePercent = 3;

    public EnhancedDataSimulator(DeviceService deviceService,
                                 DeviceDataService deviceDataService,
                                 AnomalyDetectionService anomalyDetectionService,
                                 HardwareAcquisitionStore hardwareStore,
                                 AlarmService alarmService) {
        this.deviceService = deviceService;
        this.deviceDataService = deviceDataService;
        this.anomalyDetectionService = anomalyDetectionService;
        this.hardwareStore = hardwareStore;
        this.alarmService = alarmService;
    }

    @Scheduled(fixedRate = 30000)
    public void generateDeviceData() {
        log.info("Starting unified device data simulation cycle");
        List<Device> devices = deviceService.getAllDevices();
        if (devices.isEmpty()) {
            log.warn("No devices found, bootstrapping demo devices");
            bootstrapDemoDevices();
            devices = deviceService.getAllDevices();
        }

        List<Long> sampledDeviceIds = new ArrayList<>();
        int anomalyCount = 0;
        int availableAlarmSlots = alarmService.availableSimulationAlarmSlots();
        Long realDeviceId = hardwareStore.managedDeviceId();
        try {
            for (Device device : devices) {
                if (device.getId().equals(realDeviceId)) continue;
                DeviceData deviceData = buildDeviceData(device, availableAlarmSlots > 0);
                deviceDataService.saveDeviceData(deviceData);
                sampledDeviceIds.add(device.getId());

                boolean anomalyDetected = anomalyDetectionService.detectAnomaly(deviceData, device.getDeviceType());
                if (anomalyDetected) {
                    anomalyCount++;
                    availableAlarmSlots = Math.max(0, availableAlarmSlots - 1);
                }

                log.debug("Persisted simulation record for deviceId={}, deviceCode={}, anomalyDetected={}",
                        device.getId(), device.getDeviceCode(), anomalyDetected);
            }
        } finally {
            deviceService.refreshStatusesFromAlarms(sampledDeviceIds);
        }

        int cleanedCount = deviceDataService.cleanupExpiredData(RETENTION_DAYS);
        log.info("Completed simulation cycle, devices={}, saved={}, anomalies={}, expiredDeleted={}",
                devices.size(), sampledDeviceIds.size(), anomalyCount, cleanedCount);
    }

    private void bootstrapDemoDevices() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Device device1 = new Device();
        device1.setDeviceCode("SIM-PUMP-" + suffix + "-01");
        device1.setDeviceName("Centrifugal Pump");
        device1.setDeviceType("Centrifugal Pump");
        device1.setModel("CR100-20");
        device1.setWorkshop("Workshop-1");
        device1.setStatus(1);
        device1.setDescription("Demo device for simulated pump data");
        deviceService.addDevice(device1);

        Device device2 = new Device();
        device2.setDeviceCode("SIM-COMP-" + suffix + "-02");
        device2.setDeviceName("Air Compressor");
        device2.setDeviceType("Air Compressor");
        device2.setModel("GA75");
        device2.setWorkshop("Workshop-2");
        device2.setStatus(1);
        device2.setDescription("Demo device for simulated compressor data");
        deviceService.addDevice(device2);

        log.info("Bootstrapped demo devices with suffix {}", suffix);
    }

    private DeviceData buildDeviceData(Device device, boolean allowAnomaly) {
        DeviceData deviceData = new DeviceData();
        deviceData.setDeviceId(device.getId());
        deviceData.setCollectTime(new Date());
        deviceData.setCreateTime(new Date());

        DeviceRange range = resolveRange(device.getDeviceType());
        int alarmRatePercent = Math.max(2, Math.min(configuredAlarmRatePercent, 5));
        boolean isAnomaly = allowAnomaly && random.nextInt(100) < alarmRatePercent;
        String anomalyField = null;

        deviceData.setTemperature(randomValue(range.temperatureMin, range.temperatureMax, 0.1));
        deviceData.setPressure(randomValue(range.pressureMin, range.pressureMax, 0.1));
        deviceData.setVibration(randomValue(range.vibrationMin, range.vibrationMax, 0.1));
        deviceData.setCurrent(randomValue(range.currentMin, range.currentMax, 0.1));
        deviceData.setVoltage(randomValue(range.voltageMin, range.voltageMax, 0.1));
        deviceData.setHumidity(randomValue(range.humidityMin, range.humidityMax, 0.1));

        if (isAnomaly) {
            anomalyField = injectAnomaly(deviceData);
        }

        deviceData.setOtherData(String.format("{\"isAnomaly\":%s,\"anomalyField\":%s}",
                isAnomaly,
                anomalyField == null ? "null" : "\"" + anomalyField + "\""));

        return deviceData;
    }

    private String injectAnomaly(DeviceData deviceData) {
        int anomalyType = random.nextInt(4);
        switch (anomalyType) {
            case 0:
                deviceData.setTemperature(outsideRange(20, 80));
                return "temperature";
            case 1:
                deviceData.setPressure(outsideRange(1, 10));
                return "pressure";
            case 2:
                deviceData.setVibration(outsideRange(0, 5));
                return "vibration";
            default:
                deviceData.setCurrent(outsideRange(5, 20));
                return "current";
        }
    }

    private double outsideRange(double min, double max) {
        boolean highSide = random.nextBoolean();
        double gap = Math.max(3.0, (max - min) * 0.35);
        double value = highSide ? max + gap + random.nextDouble() * gap : min - gap - random.nextDouble() * gap;
        return round(value, 0.1);
    }

    private double randomValue(double min, double max, double precision) {
        double value = min + random.nextDouble() * (max - min);
        return round(value, precision);
    }

    private double round(double value, double precision) {
        int scale = (int) Math.round(1 / precision);
        return Math.round(value * scale) / (double) scale;
    }

    private DeviceRange resolveRange(String deviceType) {
        if ("Centrifugal Pump".equals(deviceType)) {
            return new DeviceRange(20, 80, 1, 5, 0, 5, 5, 15, 210, 240, 35, 70);
        }
        if ("Air Compressor".equals(deviceType)) {
            // Keep normal samples inside AnomalyDetectionService's shared thresholds.
            return new DeviceRange(30, 80, 7, 10, 0, 5, 10, 20, 215, 245, 30, 65);
        }
        return new DeviceRange(20, 80, 1, 10, 0, 5, 5, 20, 210, 245, 30, 70);
    }

    private static class DeviceRange {
        private final double temperatureMin;
        private final double temperatureMax;
        private final double pressureMin;
        private final double pressureMax;
        private final double vibrationMin;
        private final double vibrationMax;
        private final double currentMin;
        private final double currentMax;
        private final double voltageMin;
        private final double voltageMax;
        private final double humidityMin;
        private final double humidityMax;

        private DeviceRange(double temperatureMin, double temperatureMax,
                            double pressureMin, double pressureMax,
                            double vibrationMin, double vibrationMax,
                            double currentMin, double currentMax,
                            double voltageMin, double voltageMax,
                            double humidityMin, double humidityMax) {
            this.temperatureMin = temperatureMin;
            this.temperatureMax = temperatureMax;
            this.pressureMin = pressureMin;
            this.pressureMax = pressureMax;
            this.vibrationMin = vibrationMin;
            this.vibrationMax = vibrationMax;
            this.currentMin = currentMin;
            this.currentMax = currentMax;
            this.voltageMin = voltageMin;
            this.voltageMax = voltageMax;
            this.humidityMin = humidityMin;
            this.humidityMax = humidityMax;
        }
    }
}
