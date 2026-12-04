package cn.tycoding.service.impl;

import cn.tycoding.entity.Device;
import cn.tycoding.mapper.DeviceMapper;
import cn.tycoding.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportServiceImpl.class);
    private static final double MAINTENANCE_HOURLY_RATE = 120.0D;
    private static final int DATA_SAMPLE_INTERVAL_SECONDS = 5;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SLASH_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
    private static final DateTimeFormatter SLASH_DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final JdbcTemplate jdbcTemplate;
    private final DeviceMapper deviceMapper;
    private final ReportExcelBuilder reportExcelBuilder;

    public ReportServiceImpl(JdbcTemplate jdbcTemplate,
                             DeviceMapper deviceMapper,
                             ReportExcelBuilder reportExcelBuilder) {
        this.jdbcTemplate = jdbcTemplate;
        this.deviceMapper = deviceMapper;
        this.reportExcelBuilder = reportExcelBuilder;
    }

    @Override
    public Map<String, Object> generateDeviceOperationReport(String startTime, String endTime, Long deviceId, String workshop) {
        TimeRange range = parseRange(startTime, endTime);
        ReportScope scope = resolveScope(deviceId, workshop);
        Map<String, Object> report = createBaseReport("设备运行报表", range, scope);
        Map<String, Object> statistics = new LinkedHashMap<>();
        report.put("statistics", statistics);

        if (scope.deviceIds.isEmpty()) {
            fillEmptyDeviceOperationReport(report, statistics);
            log.info("Generated empty device operation report, workshop={}", workshop);
            return report;
        }

        Map<String, Object> aggregate = queryDeviceOperationAggregate(range, scope.deviceIds);
        long sampleCount = longValue(aggregate.get("sampleCount"));
        double avgTemperature = doubleValue(aggregate.get("averageTemperature"));
        double avgPressure = doubleValue(aggregate.get("averagePressure"));
        double avgVibration = doubleValue(aggregate.get("averageVibration"));
        double avgCurrent = doubleValue(aggregate.get("averageCurrent"));

        long anomalyCount = queryCount(
                formatInSql("SELECT COUNT(*) FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));

        double runtimeHours = round(sampleCount * DATA_SAMPLE_INTERVAL_SECONDS / 3600.0D, 2);
        double anomalyRate = sampleCount == 0 ? 0D : round(anomalyCount * 100.0D / sampleCount, 2);
        double passRate = sampleCount == 0 ? 100D : round(100D - anomalyRate, 2);

        statistics.put("sampleCount", sampleCount);
        statistics.put("averageTemperature", round(avgTemperature, 2));
        statistics.put("averagePressure", round(avgPressure, 2));
        statistics.put("averageVibration", round(avgVibration, 2));
        statistics.put("averageCurrent", round(avgCurrent, 2));
        statistics.put("runtimeHours", runtimeHours);
        statistics.put("anomalyCount", anomalyCount);
        statistics.put("anomalyRate", anomalyRate);
        statistics.put("passRate", passRate);
        statistics.put("evaluation", evaluateDeviceStatus(avgTemperature, avgPressure, avgVibration, avgCurrent, anomalyCount, sampleCount));

        report.put("devices", scope.devices);
        report.put("trend", queryDailyCount(
                "SELECT DATE(collect_time) AS label, COUNT(*) AS count FROM device_data WHERE collect_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY DATE(collect_time) ORDER BY label ASC",
                range, scope.deviceIds));
        report.put("anomalyTrend", queryDailyCount(
                "SELECT DATE(anomaly_time) AS label, COUNT(*) AS count FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY DATE(anomaly_time) ORDER BY label ASC",
                range, scope.deviceIds));
        report.put("chartData", createChartData(
                "设备健康概览",
                "指标",
                "数值",
                chartPointList(
                        "平均温度", round(avgTemperature, 2),
                        "平均压力", round(avgPressure, 2),
                        "平均振动", round(avgVibration, 2),
                        "平均电流", round(avgCurrent, 2),
                        "异常次数", (double) anomalyCount,
                        "运行小时", runtimeHours,
                        "合格率", passRate)));

        log.info("Generated device operation report, deviceCount={}, sampleCount={}, anomalyCount={}",
                scope.deviceIds.size(), sampleCount, anomalyCount);
        return report;
    }

    @Override
    public Map<String, Object> generateAlertStatisticsReport(String startTime, String endTime, Long deviceId, String workshop) {
        TimeRange range = parseRange(startTime, endTime);
        ReportScope scope = resolveScope(deviceId, workshop);
        Map<String, Object> report = createBaseReport("异常统计报表", range, scope);
        Map<String, Object> statistics = new LinkedHashMap<>();
        report.put("statistics", statistics);

        if (scope.deviceIds.isEmpty()) {
            fillEmptyAnomalyReport(report, statistics);
            log.info("Generated empty anomaly report, workshop={}", workshop);
            return report;
        }

        long totalAnomalies = queryCount(
                formatInSql("SELECT COUNT(*) FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));
        long totalAlarms = queryCount(
                formatInSql("SELECT COUNT(*) FROM alarm WHERE alarm_time BETWEEN ? AND ? AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));
        long unprocessedAlarms = queryCount(
                formatInSql("SELECT COUNT(*) FROM alarm WHERE alarm_time BETWEEN ? AND ? AND alarm_status = '未处理' AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));

        List<Map<String, Object>> trend = queryDailyCount(
                "SELECT DATE(anomaly_time) AS label, COUNT(*) AS count FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY DATE(anomaly_time) ORDER BY label ASC",
                range, scope.deviceIds);
        List<Map<String, Object>> typeDistribution = queryList(
                formatInSql("SELECT anomaly_type AS label, COUNT(*) AS count FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY anomaly_type ORDER BY count DESC", scope.deviceIds.size()),
                params(range, scope.deviceIds));
        List<Map<String, Object>> alarmLevelDistribution = queryList(
                formatInSql("SELECT alarm_level AS label, COUNT(*) AS count FROM alarm WHERE alarm_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY alarm_level ORDER BY count DESC", scope.deviceIds.size()),
                params(range, scope.deviceIds));
        List<Map<String, Object>> deviceRanking = enrichDeviceRanking(queryList(
                formatInSql("SELECT device_id AS deviceId, COUNT(*) AS count FROM anomaly_record WHERE anomaly_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY device_id ORDER BY count DESC", scope.deviceIds.size()),
                params(range, scope.deviceIds)));

        statistics.put("totalAnomalies", totalAnomalies);
        statistics.put("totalAlarms", totalAlarms);
        statistics.put("unprocessedAlarms", unprocessedAlarms);
        statistics.put("handledAlarms", Math.max(0L, totalAlarms - unprocessedAlarms));
        statistics.put("deviceCount", scope.deviceIds.size());

        report.put("trend", trend);
        report.put("typeDistribution", typeDistribution);
        report.put("deviceRanking", deviceRanking);
        report.put("alarmLevelDistribution", alarmLevelDistribution);
        report.put("chartData", createChartData(
                "异常数量趋势",
                "日期",
                "数量",
                rowsToChartPoints(trend, "label", "count")));

        log.info("Generated anomaly report, deviceCount={}, anomalyCount={}, alarmCount={}",
                scope.deviceIds.size(), totalAnomalies, totalAlarms);
        return report;
    }

    @Override
    public Map<String, Object> generateFaultHandlingReport(String startTime, String endTime, Long deviceId, String workshop) {
        TimeRange range = parseRange(startTime, endTime);
        ReportScope scope = resolveScope(deviceId, workshop);
        Map<String, Object> report = createBaseReport("维护报表", range, scope);
        Map<String, Object> statistics = new LinkedHashMap<>();
        report.put("statistics", statistics);

        if (scope.deviceIds.isEmpty()) {
            fillEmptyMaintenanceReport(report, statistics);
            log.info("Generated empty maintenance report, workshop={}", workshop);
            return report;
        }

        long taskCount = queryCount(
                formatInSql("SELECT COUNT(*) FROM maintenance_record WHERE maintenance_time BETWEEN ? AND ? AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));
        long executionCount = queryCount(
                formatInSql("SELECT COUNT(*) FROM maintenance_execution WHERE start_time BETWEEN ? AND ? AND device_id IN (%s)", scope.deviceIds.size()),
                params(range, scope.deviceIds));

        List<Map<String, Object>> trend = queryDailyCount(
                "SELECT DATE(maintenance_time) AS label, COUNT(*) AS count FROM maintenance_record WHERE maintenance_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY DATE(maintenance_time) ORDER BY label ASC",
                range, scope.deviceIds);
        List<Map<String, Object>> deviceRanking = enrichDeviceRanking(queryList(
                formatInSql("SELECT device_id AS deviceId, COUNT(*) AS count FROM maintenance_record WHERE maintenance_time BETWEEN ? AND ? AND device_id IN (%s) GROUP BY device_id ORDER BY count DESC", scope.deviceIds.size()),
                params(range, scope.deviceIds)));
        Map<String, Object> durationStats = queryMaintenanceDurationStatistics(range, scope.deviceIds);

        double averageDurationMinutes = doubleValue(durationStats.get("averageDurationMinutes"));
        double totalDurationMinutes = doubleValue(durationStats.get("totalDurationMinutes"));
        double maintenanceCost = round(totalDurationMinutes / 60.0D * MAINTENANCE_HOURLY_RATE, 2);

        statistics.put("taskCount", taskCount);
        statistics.put("executionCount", executionCount);
        statistics.put("averageDurationMinutes", round(averageDurationMinutes, 2));
        statistics.put("totalDurationHours", round(totalDurationMinutes / 60.0D, 2));
        statistics.put("maintenanceCost", maintenanceCost);
        statistics.put("maintenanceCostRate", MAINTENANCE_HOURLY_RATE);

        report.put("trend", trend);
        report.put("deviceRanking", deviceRanking);
        report.put("chartData", createChartData(
                "维护任务分布",
                "设备",
                "次数",
                rowsToChartPoints(deviceRanking, "label", "count")));

        log.info("Generated maintenance report, deviceCount={}, taskCount={}, executionCount={}, cost={}",
                scope.deviceIds.size(), taskCount, executionCount, maintenanceCost);
        return report;
    }

    @Override
    public Map<String, Object> generateProductPassRateReport(String startTime, String endTime, Long deviceId, String workshop) {
        Map<String, Object> deviceReport = generateDeviceOperationReport(startTime, endTime, deviceId, workshop);
        Map<String, Object> deviceStats = asMap(deviceReport.get("statistics"));

        Map<String, Object> report = createBaseReport("产品合格率报表", parseRange(startTime, endTime), resolveScope(deviceId, workshop));
        Map<String, Object> statistics = new LinkedHashMap<>();
        statistics.put("sampleCount", deviceStats.get("sampleCount"));
        statistics.put("passRate", deviceStats.get("passRate"));
        statistics.put("anomalyCount", deviceStats.get("anomalyCount"));
        statistics.put("evaluation", deviceStats.get("evaluation"));
        report.put("statistics", statistics);
        report.put("chartData", createChartData(
                "产品合格率",
                "指标",
                "数值",
                chartPointList(
                        "合格率", doubleValue(deviceStats.get("passRate")),
                        "异常率", doubleValue(deviceStats.get("anomalyRate")))));
        return report;
    }

    @Override
    public Map<String, Object> generateProductionSummaryReport(String startTime, String endTime, String workshop) {
        Map<String, Object> deviceReport = generateDeviceOperationReport(startTime, endTime, null, workshop);
        Map<String, Object> anomalyReport = generateAlertStatisticsReport(startTime, endTime, null, workshop);
        Map<String, Object> maintenanceReport = generateFaultHandlingReport(startTime, endTime, null, workshop);

        TimeRange range = parseRange(startTime, endTime);
        ReportScope scope = resolveScope(null, workshop);
        Map<String, Object> report = createBaseReport("生产综合报表", range, scope);
        Map<String, Object> statistics = new LinkedHashMap<>();
        statistics.put("deviceSamples", statisticValue(deviceReport, "sampleCount"));
        statistics.put("devicePassRate", statisticValue(deviceReport, "passRate"));
        statistics.put("anomalyCount", statisticValue(anomalyReport, "totalAnomalies"));
        statistics.put("alarmCount", statisticValue(anomalyReport, "totalAlarms"));
        statistics.put("maintenanceTasks", statisticValue(maintenanceReport, "taskCount"));
        statistics.put("maintenanceCost", statisticValue(maintenanceReport, "maintenanceCost"));
        report.put("statistics", statistics);
        report.put("deviceOperation", deviceReport);
        report.put("anomalyStatistics", anomalyReport);
        report.put("maintenance", maintenanceReport);
        report.put("chartData", createChartData(
                "综合关键指标",
                "指标",
                "数值",
                chartPointList(
                        "设备采样", doubleValue(statisticValue(deviceReport, "sampleCount")),
                        "异常数量", doubleValue(statisticValue(anomalyReport, "totalAnomalies")),
                        "告警数量", doubleValue(statisticValue(anomalyReport, "totalAlarms")),
                        "维护任务", doubleValue(statisticValue(maintenanceReport, "taskCount")),
                        "维护成本", doubleValue(statisticValue(maintenanceReport, "maintenanceCost")))));
        return report;
    }

    @Override
    public byte[] exportReportToExcel(String reportType, String startTime, String endTime, Long deviceId, String workshop) {
        Map<String, Object> report = generateReport(reportType, startTime, endTime, deviceId, workshop);
        try {
            return reportExcelBuilder.build(reportType, report);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to export report to Excel", ex);
        }
    }

    @Override
    public byte[] exportReportToPdf(String reportType, String startTime, String endTime, Long deviceId, String workshop) {
        log.warn("PDF export is not implemented for reportType={}", reportType);
        return new byte[0];
    }

    private Map<String, Object> generateReport(String reportType, String startTime, String endTime, Long deviceId, String workshop) {
        if ("deviceOperation".equals(reportType) || "device-operation".equalsIgnoreCase(reportType)) {
            return generateDeviceOperationReport(startTime, endTime, deviceId, workshop);
        }
        if ("alertStatistics".equals(reportType) || "anomaly-statistics".equalsIgnoreCase(reportType)) {
            return generateAlertStatisticsReport(startTime, endTime, deviceId, workshop);
        }
        if ("faultHandling".equals(reportType) || "maintenance".equalsIgnoreCase(reportType)) {
            return generateFaultHandlingReport(startTime, endTime, deviceId, workshop);
        }
        if ("productPassRate".equals(reportType)) {
            return generateProductPassRateReport(startTime, endTime, deviceId, workshop);
        }
        if ("productionSummary".equals(reportType) || "summary".equalsIgnoreCase(reportType)) {
            return generateProductionSummaryReport(startTime, endTime, workshop);
        }
        log.warn("Unknown reportType={}, fallback to productionSummary", reportType);
        return generateProductionSummaryReport(startTime, endTime, workshop);
    }

    private Map<String, Object> createBaseReport(String reportType, TimeRange range, ReportScope scope) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reportType", reportType);
        report.put("startTime", range.originalStart);
        report.put("endTime", range.originalEnd);
        report.put("rangeStart", DATE_TIME_FORMATTER.format(range.start));
        report.put("rangeEnd", DATE_TIME_FORMATTER.format(range.end));
        report.put("deviceId", scope.singleDeviceId);
        report.put("deviceIds", scope.deviceIds);
        report.put("workshop", scope.workshop);
        report.put("scope", scope.scopeLabel);
        report.put("generatedAt", new Date());
        return report;
    }

    private void fillEmptyDeviceOperationReport(Map<String, Object> report, Map<String, Object> statistics) {
        statistics.put("sampleCount", 0L);
        statistics.put("averageTemperature", 0D);
        statistics.put("averagePressure", 0D);
        statistics.put("averageVibration", 0D);
        statistics.put("averageCurrent", 0D);
        statistics.put("runtimeHours", 0D);
        statistics.put("anomalyCount", 0L);
        statistics.put("anomalyRate", 0D);
        statistics.put("passRate", 100D);
        statistics.put("evaluation", "暂无可用数据");
        report.put("devices", Collections.emptyList());
        report.put("trend", Collections.emptyList());
        report.put("anomalyTrend", Collections.emptyList());
        report.put("chartData", createChartData("设备健康概览", "指标", "数值", new ArrayList<List<Object>>()));
    }

    private void fillEmptyAnomalyReport(Map<String, Object> report, Map<String, Object> statistics) {
        statistics.put("totalAnomalies", 0L);
        statistics.put("totalAlarms", 0L);
        statistics.put("unprocessedAlarms", 0L);
        statistics.put("handledAlarms", 0L);
        statistics.put("deviceCount", 0L);
        report.put("trend", Collections.emptyList());
        report.put("typeDistribution", Collections.emptyList());
        report.put("deviceRanking", Collections.emptyList());
        report.put("alarmLevelDistribution", Collections.emptyList());
        report.put("chartData", createChartData("异常数量趋势", "日期", "数量", new ArrayList<List<Object>>()));
    }

    private void fillEmptyMaintenanceReport(Map<String, Object> report, Map<String, Object> statistics) {
        statistics.put("taskCount", 0L);
        statistics.put("executionCount", 0L);
        statistics.put("averageDurationMinutes", 0D);
        statistics.put("totalDurationHours", 0D);
        statistics.put("maintenanceCost", 0D);
        statistics.put("maintenanceCostRate", MAINTENANCE_HOURLY_RATE);
        report.put("trend", Collections.emptyList());
        report.put("deviceRanking", Collections.emptyList());
        report.put("chartData", createChartData("维护任务分布", "设备", "次数", new ArrayList<List<Object>>()));
    }

    private ReportScope resolveScope(Long deviceId, String workshop) {
        if (deviceId != null) {
            Device device = deviceMapper.selectById(deviceId);
            List<Long> ids = new ArrayList<>();
            ids.add(deviceId);
            List<Device> devices = new ArrayList<>();
            if (device != null) {
                devices.add(device);
            }
            return new ReportScope(deviceId, workshop, ids, devices, device == null ? "设备ID=" + deviceId : buildDeviceLabel(device));
        }

        if (workshop != null && !workshop.trim().isEmpty()) {
            List<Device> devices = deviceMapper.selectByWorkshop(workshop);
            List<Long> ids = devices.stream().map(Device::getId).filter(Objects::nonNull).collect(Collectors.toList());
            return new ReportScope(null, workshop, ids, devices, "车间=" + workshop);
        }

        List<Device> devices = deviceMapper.selectAll();
        List<Long> ids = devices.stream().map(Device::getId).filter(Objects::nonNull).collect(Collectors.toList());
        return new ReportScope(null, null, ids, devices, "全部设备");
    }

    private String buildDeviceLabel(Device device) {
        StringBuilder label = new StringBuilder();
        if (device.getDeviceCode() != null && !device.getDeviceCode().trim().isEmpty()) {
            label.append(device.getDeviceCode());
        } else {
            label.append("设备").append(device.getId());
        }
        if (device.getDeviceName() != null && !device.getDeviceName().trim().isEmpty()) {
            label.append(" / ").append(device.getDeviceName());
        }
        return label.toString();
    }

    private Map<String, Object> queryDeviceOperationAggregate(TimeRange range, List<Long> deviceIds) {
        String sql = "SELECT COUNT(*) AS sampleCount, "
                + "AVG(temperature) AS averageTemperature, "
                + "AVG(pressure) AS averagePressure, "
                + "AVG(vibration) AS averageVibration, "
                + "AVG(current) AS averageCurrent "
                + "FROM device_data WHERE collect_time BETWEEN ? AND ? AND device_id IN (" + placeholders(deviceIds.size()) + ")";
        return jdbcTemplate.queryForMap(sql, params(range, deviceIds));
    }

    private Map<String, Object> queryMaintenanceDurationStatistics(TimeRange range, List<Long> deviceIds) {
        String sql = "SELECT COUNT(*) AS executionCount, "
                + "AVG(TIMESTAMPDIFF(MINUTE, start_time, end_time)) AS averageDurationMinutes, "
                + "SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time)) AS totalDurationMinutes "
                + "FROM maintenance_execution WHERE start_time BETWEEN ? AND ? AND end_time IS NOT NULL AND device_id IN (" + placeholders(deviceIds.size()) + ")";
        return jdbcTemplate.queryForMap(sql, params(range, deviceIds));
    }

    private long queryCount(String sql, Object[] params) {
        Long value = jdbcTemplate.queryForObject(sql, params, Long.class);
        return value == null ? 0L : value;
    }

    private List<Map<String, Object>> queryList(String sql, Object[] params) {
        return jdbcTemplate.queryForList(sql, params);
    }

    private List<Map<String, Object>> queryDailyCount(String sqlTemplate, TimeRange range, List<Long> deviceIds) {
        String sql = String.format(Locale.ENGLISH, sqlTemplate, placeholders(deviceIds.size()));
        List<Map<String, Object>> rows = queryList(sql, params(range, deviceIds));
        for (Map<String, Object> row : rows) {
            row.put("label", normalizeLabel(row.get("label")));
        }
        return rows;
    }

    private List<Map<String, Object>> enrichDeviceRanking(List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long deviceId = longValue(row.get("deviceId"));
            Device device = deviceId == null ? null : deviceMapper.selectById(deviceId);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("deviceId", deviceId);
            item.put("label", device == null ? "设备" + deviceId : buildDeviceLabel(device));
            item.put("count", longValue(row.get("count")));
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> createChartData(String title, String categoryLabel, String valueLabel, List<List<Object>> points) {
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (List<Object> point : points) {
            if (point.size() < 2) {
                continue;
            }
            labels.add(String.valueOf(point.get(0)));
            values.add(doubleValue(point.get(1)));
        }
        Map<String, Object> chartData = new LinkedHashMap<>();
        chartData.put("title", title);
        chartData.put("categoryLabel", categoryLabel);
        chartData.put("valueLabel", valueLabel);
        chartData.put("labels", labels);
        chartData.put("values", values);
        return chartData;
    }

    private List<List<Object>> chartPointList(Object... labelValuePairs) {
        List<List<Object>> points = new ArrayList<>();
        for (int i = 0; i + 1 < labelValuePairs.length; i += 2) {
            List<Object> point = new ArrayList<>(2);
            point.add(labelValuePairs[i]);
            point.add(labelValuePairs[i + 1]);
            points.add(point);
        }
        return points;
    }

    private List<List<Object>> rowsToChartPoints(List<Map<String, Object>> rows, String labelKey, String valueKey) {
        List<List<Object>> points = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            List<Object> point = new ArrayList<>(2);
            point.add(row.get(labelKey));
            point.add(row.get(valueKey));
            points.add(point);
        }
        return points;
    }

    private String evaluateDeviceStatus(double avgTemperature,
                                        double avgPressure,
                                        double avgVibration,
                                        double avgCurrent,
                                        long anomalyCount,
                                        long sampleCount) {
        if (sampleCount == 0) {
            return "暂无可用数据";
        }
        if (anomalyCount == 0
                && avgTemperature >= 20 && avgTemperature <= 80
                && avgPressure >= 1 && avgPressure <= 10
                && avgVibration >= 0 && avgVibration <= 5
                && avgCurrent >= 5 && avgCurrent <= 20) {
            return "运行稳定";
        }
        if (anomalyCount <= 3 && avgTemperature <= 90 && avgVibration <= 8) {
            return "基本正常";
        }
        if (anomalyCount <= 10) {
            return "需要关注";
        }
        return "存在明显异常";
    }

    private Object[] params(TimeRange range, List<Long> deviceIds) {
        List<Object> params = new ArrayList<>();
        params.add(range.startParam);
        params.add(range.endParam);
        params.addAll(deviceIds);
        return params.toArray();
    }

    private String formatInSql(String sql, int size) {
        return String.format(Locale.ENGLISH, sql, placeholders(size));
    }

    private String placeholders(int size) {
        if (size <= 0) {
            return "NULL";
        }
        return String.join(",", Collections.nCopies(size, "?"));
    }

    private TimeRange parseRange(String startTime, String endTime) {
        LocalDateTime start = parseStart(startTime);
        LocalDateTime end = parseEnd(endTime);
        if (end.isBefore(start)) {
            LocalDateTime temp = start;
            start = end;
            end = temp;
        }
        return new TimeRange(startTime, endTime, start, end);
    }

    private LocalDateTime parseStart(String value) {
        if (value == null || value.trim().isEmpty()) {
            return LocalDateTime.now().minusDays(7);
        }
        return parseDateTime(value.trim(), false);
    }

    private LocalDateTime parseEnd(String value) {
        if (value == null || value.trim().isEmpty()) {
            return LocalDateTime.now();
        }
        return parseDateTime(value.trim(), true);
    }

    private LocalDateTime parseDateTime(String value, boolean endOfDay) {
        List<DateTimeFormatter> formatters = new ArrayList<>();
        formatters.add(DATE_TIME_FORMATTER);
        formatters.add(SLASH_DATE_TIME_FORMATTER);
        formatters.add(DATE_ONLY_FORMATTER);
        formatters.add(SLASH_DATE_ONLY_FORMATTER);
        for (DateTimeFormatter formatter : formatters) {
            try {
                if (formatter.equals(DATE_ONLY_FORMATTER) || formatter.equals(SLASH_DATE_ONLY_FORMATTER)) {
                    LocalDate date = LocalDate.parse(value, formatter);
                    return endOfDay ? date.atTime(LocalTime.MAX.withNano(0)) : date.atStartOfDay();
                }
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
                // try next
            }
        }
        throw new IllegalArgumentException("Unsupported date time format: " + value);
    }

    private Object normalizeLabel(Object label) {
        if (label instanceof java.sql.Date) {
            return label.toString();
        }
        return label;
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }

    private double doubleValue(Object value) {
        if (value == null) {
            return 0D;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0D;
        }
    }

    private long longValue(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new LinkedHashMap<>();
    }

    private Object statisticValue(Map<String, Object> report, String key) {
        Map<String, Object> statistics = asMap(report.get("statistics"));
        return statistics.get(key);
    }

    private static class TimeRange {
        private final String originalStart;
        private final String originalEnd;
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final Timestamp startParam;
        private final Timestamp endParam;

        private TimeRange(String originalStart, String originalEnd, LocalDateTime start, LocalDateTime end) {
            this.originalStart = originalStart;
            this.originalEnd = originalEnd;
            this.start = start;
            this.end = end;
            this.startParam = Timestamp.valueOf(start);
            this.endParam = Timestamp.valueOf(end);
        }
    }

    private static class ReportScope {
        private final Long singleDeviceId;
        private final String workshop;
        private final List<Long> deviceIds;
        private final List<Device> devices;
        private final String scopeLabel;

        private ReportScope(Long singleDeviceId, String workshop, List<Long> deviceIds, List<Device> devices, String scopeLabel) {
            this.singleDeviceId = singleDeviceId;
            this.workshop = workshop;
            this.deviceIds = deviceIds;
            this.devices = devices;
            this.scopeLabel = scopeLabel;
        }
    }
}
