package cn.tycoding.service.impl;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.DashboardService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final long LIVE_WINDOW_MILLIS = 15L * 60L * 1000L;

    private final DeviceService deviceService;
    private final DeviceDataService deviceDataService;
    private final AlarmService alarmService;

    public DashboardServiceImpl(DeviceService deviceService,
                                DeviceDataService deviceDataService,
                                AlarmService alarmService) {
        this.deviceService = deviceService;
        this.deviceDataService = deviceDataService;
        this.alarmService = alarmService;
    }

    @Override
    public Map<String, Object> getOverview() {
        List<Device> devices = safeList(deviceService.getAllDevices());
        List<Alarm> alarms = safeList(alarmService.getAllAlarms(null, null, null, null, null));
        List<Map<String, Object>> liveDevices = new ArrayList<>();
        Map<String, Object> summary = new LinkedHashMap<>();
        Map<String, WorkshopBucket> workshopBuckets = new LinkedHashMap<>();
        Map<String, Integer> deviceTypeDistribution = new LinkedHashMap<>();
        Map<String, Integer> alarmLevelDistribution = new LinkedHashMap<>();
        Map<Long, Integer> alarmCountByDevice = countAlarmsByDevice(alarms);

        int onlineDevices = 0;
        int offlineDevices = 0;
        int faultDevices = 0;
        int activeCollectionDevices = 0;
        double totalTemperature = 0D;
        double totalVibration = 0D;
        double totalPressure = 0D;
        int temperatureCount = 0;
        int vibrationCount = 0;
        int pressureCount = 0;

        for (Alarm alarm : alarms) {
            String level = normalizeAlarmLevel(alarm.getAlarmLevel());
            alarmLevelDistribution.put(level, alarmLevelDistribution.getOrDefault(level, 0) + 1);
        }

        for (Device device : devices) {
            int status = device.getStatus() == null ? 0 : device.getStatus();
            if (status == 1) {
                onlineDevices++;
            } else if (status == 2) {
                faultDevices++;
            } else {
                offlineDevices++;
            }

            String workshopName = safeText(device.getWorkshop(), "未分配车间");
            String deviceType = safeText(device.getDeviceType(), "未分类设备");
            deviceTypeDistribution.put(deviceType, deviceTypeDistribution.getOrDefault(deviceType, 0) + 1);

            DeviceData latest = deviceDataService.getLatestDeviceDataByDeviceId(device.getId());
            if (latest != null) {
                if (isLive(latest.getCollectTime())) {
                    activeCollectionDevices++;
                }
                if (latest.getTemperature() != null) {
                    totalTemperature += latest.getTemperature();
                    temperatureCount++;
                }
                if (latest.getVibration() != null) {
                    totalVibration += latest.getVibration();
                    vibrationCount++;
                }
                if (latest.getPressure() != null) {
                    totalPressure += latest.getPressure();
                    pressureCount++;
                }
            }

            Map<String, Object> deviceCard = buildDeviceCard(device, latest, alarmCountByDevice.getOrDefault(device.getId(), 0));
            liveDevices.add(deviceCard);

            WorkshopBucket bucket = workshopBuckets.computeIfAbsent(workshopName, WorkshopBucket::new);
            bucket.count++;
            if (status == 1) {
                bucket.online++;
            } else if (status == 2) {
                bucket.fault++;
            } else {
                bucket.offline++;
            }
            bucket.devices.add(deviceCard);
        }

        long unhandledAlerts = alarms.stream().filter(this::isUnhandledAlarm).count();
        long handledAlerts = alarms.size() - unhandledAlerts;
        long todayAlerts = alarms.stream().filter(alarm -> isToday(alarm.getAlarmTime())).count();
        double uptimeRate = devices.isEmpty() ? 0D : round(onlineDevices * 100D / devices.size(), 1);
        double faultRate = devices.isEmpty() ? 0D : faultDevices * 100D / devices.size();
        double collectionCoverage = devices.isEmpty() ? 0D : round(activeCollectionDevices * 100D / devices.size(), 1);
        double oee = round((uptimeRate * 0.45D) + (collectionCoverage * 0.35D) + (Math.max(0D, 100D - faultRate) * 0.20D), 1);
        double passRate = round(Math.max(0D, 100D - faultRate * 0.45D - (todayAlerts * 1.5D)), 1);

        summary.put("totalDevices", devices.size());
        summary.put("onlineDevices", onlineDevices);
        summary.put("offlineDevices", offlineDevices);
        summary.put("faultDevices", faultDevices);
        summary.put("todayAlerts", todayAlerts);
        summary.put("unhandledAlerts", unhandledAlerts);
        summary.put("processingAlerts", 0);
        summary.put("handledAlerts", handledAlerts);
        summary.put("activeCollectionDevices", activeCollectionDevices);
        summary.put("collectionCoverage", collectionCoverage);
        summary.put("uptimeRate", uptimeRate);
        summary.put("oee", oee);
        summary.put("passRate", passRate);
        summary.put("avgFaultHandlingTime", 0D);
        summary.put("avgTemperature", temperatureCount == 0 ? 0D : round(totalTemperature / temperatureCount, 1));
        summary.put("avgVibration", vibrationCount == 0 ? 0D : round(totalVibration / vibrationCount, 2));
        summary.put("avgPressure", pressureCount == 0 ? 0D : round(totalPressure / pressureCount, 2));

        sortLiveDevices(liveDevices);

        List<Map<String, Object>> workshopBoards = new ArrayList<>();
        for (WorkshopBucket bucket : workshopBuckets.values()) {
            bucket.devices.sort(Comparator.comparing(item -> String.valueOf(item.get("deviceCode"))));
            Map<String, Object> workshopMap = new LinkedHashMap<>();
            workshopMap.put("name", bucket.name);
            workshopMap.put("count", bucket.count);
            workshopMap.put("online", bucket.online);
            workshopMap.put("offline", bucket.offline);
            workshopMap.put("fault", bucket.fault);
            workshopMap.put("devices", bucket.devices);
            workshopBoards.add(workshopMap);
        }
        workshopBoards.sort((left, right) -> Integer.compare(
                ((Number) right.get("count")).intValue(),
                ((Number) left.get("count")).intValue()
        ));

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("generatedAt", new Date());
        overview.put("summary", summary);
        overview.put("statusDistribution", buildStatusDistribution(onlineDevices, offlineDevices, faultDevices));
        overview.put("deviceTypeDistribution", toNamedValues(deviceTypeDistribution));
        overview.put("alertLevelDistribution", buildAlarmLevelDistribution(alarmLevelDistribution));
        overview.put("alertTrend", buildHourlyTrend(alarms));
        overview.put("minuteTrend", buildMinuteTrend(alarms, 60));
        overview.put("latestAlerts", buildLatestAlarms(alarms, devices));
        overview.put("riskDevices", liveDevices.subList(0, Math.min(6, liveDevices.size())));
        overview.put("liveDevices", liveDevices);
        overview.put("workshops", workshopBoards);
        overview.put("system", buildSystemSummary());
        return overview;
    }

    private Map<Long, Integer> countAlarmsByDevice(List<Alarm> alarms) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        for (Alarm alarm : alarms) {
            if (alarm.getDeviceId() == null) {
                continue;
            }
            result.put(alarm.getDeviceId(), result.getOrDefault(alarm.getDeviceId(), 0) + 1);
        }
        return result;
    }

    private Map<String, Object> buildDeviceCard(Device device, DeviceData latest, int alertCount) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", device.getId());
        result.put("deviceCode", device.getDeviceCode());
        result.put("deviceName", device.getDeviceName());
        result.put("deviceType", device.getDeviceType());
        result.put("workshop", safeText(device.getWorkshop(), "未分配车间"));
        result.put("location", safeText(device.getLocation(), "位置未配置"));
        result.put("status", device.getStatus() == null ? 0 : device.getStatus());
        result.put("lastCollectTime", latest == null ? null : latest.getCollectTime());
        result.put("temperature", latest == null ? null : latest.getTemperature());
        result.put("pressure", latest == null ? null : latest.getPressure());
        result.put("vibration", latest == null ? null : latest.getVibration());
        result.put("current", latest == null ? null : latest.getCurrent());
        result.put("voltage", latest == null ? null : latest.getVoltage());
        result.put("live", latest != null && isLive(latest.getCollectTime()));
        result.put("alertCount", alertCount);
        result.put("healthScore", calculateHealthScore(device, latest, alertCount));
        return result;
    }

    private double calculateHealthScore(Device device, DeviceData latest, int alertCount) {
        double score = 100D;
        int status = device.getStatus() == null ? 0 : device.getStatus();
        if (status == 2) {
            score -= 40D;
        } else if (status == 0) {
            score -= 20D;
        }
        if (latest == null || !isLive(latest.getCollectTime())) {
            score -= 20D;
        }
        if (latest != null) {
            score -= penalty(latest.getTemperature(), 80D, 12D);
            score -= penalty(latest.getVibration(), 5D, 14D);
            score -= penalty(latest.getPressure(), 10D, 10D);
        }
        score -= Math.min(12D, alertCount * 1.5D);
        return Math.max(0D, round(score, 1));
    }

    private double penalty(Double value, double threshold, double maxPenalty) {
        if (value == null || value <= threshold) {
            return 0D;
        }
        double overflow = value - threshold;
        return Math.min(maxPenalty, overflow * maxPenalty / Math.max(threshold, 1D));
    }

    private List<Map<String, Object>> buildStatusDistribution(int online, int offline, int fault) {
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(namedValue("在线", online));
        result.add(namedValue("离线", offline));
        result.add(namedValue("故障", fault));
        return result;
    }

    private List<Map<String, Object>> buildAlarmLevelDistribution(Map<String, Integer> distribution) {
        List<Map<String, Object>> result = new ArrayList<>();
        result.add(namedValue("轻微", distribution.getOrDefault("轻微", 0)));
        result.add(namedValue("中度", distribution.getOrDefault("中度", 0)));
        result.add(namedValue("严重", distribution.getOrDefault("严重", 0)));
        return result;
    }

    private Map<String, Object> buildHourlyTrend(List<Alarm> alarms) {
        List<String> times = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        int[] hourly = new int[24];

        for (Alarm alarm : alarms) {
            if (!isToday(alarm.getAlarmTime())) {
                continue;
            }
            int hour = alarm.getAlarmTime().toInstant().atZone(ZoneId.systemDefault()).getHour();
            hourly[hour]++;
        }

        for (int hour = 0; hour < 24; hour++) {
            times.add(String.format("%02d:00", hour));
            values.add(hourly[hour]);
        }

        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("times", times);
        trend.put("values", values);
        trend.put("mode", "hour");
        return trend;
    }

    private Map<String, Object> buildMinuteTrend(List<Alarm> alarms, int windowMinutes) {
        LocalDateTime end = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime start = end.minusMinutes(windowMinutes - 1L);
        List<String> times = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        Map<String, Integer> counter = new LinkedHashMap<>();

        for (int i = 0; i < windowMinutes; i++) {
            LocalDateTime current = start.plusMinutes(i);
            String key = current.truncatedTo(ChronoUnit.MINUTES).toString();
            counter.put(key, 0);
            times.add(current.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
        }

        for (Alarm alarm : alarms) {
            if (alarm.getAlarmTime() == null) {
                continue;
            }
            LocalDateTime alarmTime = LocalDateTime.ofInstant(alarm.getAlarmTime().toInstant(), ZoneId.systemDefault())
                    .truncatedTo(ChronoUnit.MINUTES);
            String key = alarmTime.toString();
            if (counter.containsKey(key)) {
                counter.put(key, counter.get(key) + 1);
            }
        }

        for (Integer value : counter.values()) {
            values.add(value);
        }

        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("times", times);
        trend.put("values", values);
        trend.put("mode", "minute");
        return trend;
    }

    private List<Map<String, Object>> buildLatestAlarms(List<Alarm> alarms, List<Device> devices) {
        Map<Long, Device> deviceMap = new LinkedHashMap<>();
        for (Device device : devices) {
            deviceMap.put(device.getId(), device);
        }

        List<Alarm> sorted = new ArrayList<>(alarms);
        sorted.sort((left, right) -> {
            Date leftTime = left.getAlarmTime();
            Date rightTime = right.getAlarmTime();
            if (leftTime == null && rightTime == null) {
                return 0;
            }
            if (leftTime == null) {
                return 1;
            }
            if (rightTime == null) {
                return -1;
            }
            return rightTime.compareTo(leftTime);
        });

        List<Map<String, Object>> result = new ArrayList<>();
        for (Alarm alarm : sorted.subList(0, Math.min(8, sorted.size()))) {
            Device device = alarm.getDeviceId() == null ? null : deviceMap.get(alarm.getDeviceId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", alarm.getId());
            item.put("deviceId", alarm.getDeviceId());
            item.put("deviceCode", device == null ? "--" : device.getDeviceCode());
            item.put("deviceName", device == null ? "未知设备" : device.getDeviceName());
            item.put("alertLevel", mapAlarmLevelToNumeric(alarm.getAlarmLevel()));
            item.put("status", isUnhandledAlarm(alarm) ? 0 : 2);
            item.put("alertMessage", buildAlarmMessage(device, alarm));
            item.put("alertTime", alarm.getAlarmTime());
            result.add(item);
        }
        return result;
    }

    private String buildAlarmMessage(Device device, Alarm alarm) {
        String deviceName = device == null ? "未知设备" : safeText(device.getDeviceName(), "未命名设备");
        String level = normalizeAlarmLevel(alarm.getAlarmLevel());
        return deviceName + " 触发" + level + "告警";
    }

    private boolean isUnhandledAlarm(Alarm alarm) {
        String status = alarm.getAlarmStatus();
        return status == null || status.trim().isEmpty() || status.contains("未");
    }

    private String normalizeAlarmLevel(String level) {
        if (level == null || level.trim().isEmpty()) {
            return "轻微";
        }
        if (level.contains("严")) {
            return "严重";
        }
        if (level.contains("中")) {
            return "中度";
        }
        return "轻微";
    }

    private int mapAlarmLevelToNumeric(String level) {
        String normalized = normalizeAlarmLevel(level);
        if ("严重".equals(normalized)) {
            return 3;
        }
        if ("中度".equals(normalized)) {
            return 2;
        }
        return 1;
    }

    private Map<String, Object> namedValue(String name, Number value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private List<Map<String, Object>> toNamedValues(Map<String, Integer> source) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            result.add(namedValue(entry.getKey(), entry.getValue()));
        }
        result.sort((left, right) -> Integer.compare(
                ((Number) right.get("value")).intValue(),
                ((Number) left.get("value")).intValue()
        ));
        return result;
    }

    private Map<String, Object> buildSystemSummary() {
        Map<String, Object> system = new LinkedHashMap<>();
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long maxMemory = runtime.maxMemory();
        long usedMemory = totalMemory - freeMemory;

        system.put("availableProcessors", osBean.getAvailableProcessors());
        system.put("systemLoadAverage", round(osBean.getSystemLoadAverage(), 2));
        system.put("memoryUsage", maxMemory <= 0 ? 0D : round(usedMemory * 100D / maxMemory, 1));
        system.put("memoryUsedMb", usedMemory / 1024 / 1024);
        system.put("memoryMaxMb", maxMemory / 1024 / 1024);
        return system;
    }

    private boolean isLive(Date collectTime) {
        return collectTime != null && System.currentTimeMillis() - collectTime.getTime() <= LIVE_WINDOW_MILLIS;
    }

    private boolean isToday(Date date) {
        if (date == null) {
            return false;
        }
        LocalDate localDate = Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        return LocalDate.now().equals(localDate);
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private <T> List<T> safeList(List<T> source) {
        return source == null ? Collections.emptyList() : source;
    }

    private void sortLiveDevices(List<Map<String, Object>> liveDevices) {
        liveDevices.sort((left, right) -> {
            int leftStatus = ((Number) left.get("status")).intValue();
            int rightStatus = ((Number) right.get("status")).intValue();
            if (leftStatus != rightStatus) {
                return Integer.compare(weightByStatus(rightStatus), weightByStatus(leftStatus));
            }
            double leftScore = ((Number) left.get("healthScore")).doubleValue();
            double rightScore = ((Number) right.get("healthScore")).doubleValue();
            return Double.compare(leftScore, rightScore);
        });
    }

    private int weightByStatus(int status) {
        if (status == 2) {
            return 3;
        }
        if (status == 0) {
            return 2;
        }
        return 1;
    }

    private double round(double value, int scale) {
        double base = Math.pow(10D, scale);
        return Math.round(value * base) / base;
    }

    private static final class WorkshopBucket {
        private final String name;
        private int count;
        private int online;
        private int offline;
        private int fault;
        private final List<Map<String, Object>> devices = new ArrayList<>();

        private WorkshopBucket(String name) {
            this.name = name;
        }
    }
}
