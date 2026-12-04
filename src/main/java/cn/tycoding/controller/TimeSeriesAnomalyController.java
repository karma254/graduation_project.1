package cn.tycoding.controller;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;
import cn.tycoding.entity.Result;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/time-series-anomaly")
public class TimeSeriesAnomalyController {

    private static final int DYNAMIC_HISTORY_SIZE = 10;

    private final DeviceService deviceService;
    private final DeviceDataService deviceDataService;
    private final AnomalyDetectionService anomalyDetectionService;

    public TimeSeriesAnomalyController(DeviceService deviceService,
                                       DeviceDataService deviceDataService,
                                       AnomalyDetectionService anomalyDetectionService) {
        this.deviceService = deviceService;
        this.deviceDataService = deviceDataService;
        this.anomalyDetectionService = anomalyDetectionService;
    }

    @PostMapping("/detect")
    public Result detect(@RequestBody DeviceData request) {
        Device device = validateAndGetDevice(request);
        DeviceData sample = buildSample(request);

        List<Map<String, Object>> metricResults = new ArrayList<>();
        List<String> abnormalMetrics = new ArrayList<>();

        inspectStaticMetric(metricResults, abnormalMetrics, "temperature", "温度", sample.getTemperature(), 20D, 80D);
        inspectStaticMetric(metricResults, abnormalMetrics, "vibration", "振动", sample.getVibration(), 0D, 5D);
        inspectStaticMetric(metricResults, abnormalMetrics, "pressure", "压力", sample.getPressure(), 1D, 10D);
        inspectStaticMetric(metricResults, abnormalMetrics, "humidity", "湿度", sample.getHumidity(), 20D, 80D);

        deviceService.addDeviceData(sample);
        boolean hasAnomaly = anomalyDetectionService.detectAnomaly(sample, device.getDeviceType());

        return buildResult(device, sample, "static", hasAnomaly, metricResults, abnormalMetrics, 0, false);
    }

    @PostMapping("/dynamic-threshold")
    public Result dynamicThreshold(@RequestBody DeviceData request) {
        Device device = validateAndGetDevice(request);
        DeviceData sample = buildSample(request);
        List<DeviceData> history = deviceDataService.getDeviceDataByDeviceId(device.getId());

        List<Map<String, Object>> metricResults = new ArrayList<>();
        List<String> abnormalMetrics = new ArrayList<>();
        int historyCount = history == null ? 0 : Math.min(history.size(), DYNAMIC_HISTORY_SIZE);
        boolean fallbackUsed = false;

        fallbackUsed |= inspectDynamicMetric(metricResults, abnormalMetrics, "temperature", "温度",
                sample.getTemperature(), history, 20D, 80D, 2D, TemperatureAccessor.INSTANCE);
        fallbackUsed |= inspectDynamicMetric(metricResults, abnormalMetrics, "vibration", "振动",
                sample.getVibration(), history, 0D, 5D, 0.3D, VibrationAccessor.INSTANCE);
        fallbackUsed |= inspectDynamicMetric(metricResults, abnormalMetrics, "pressure", "压力",
                sample.getPressure(), history, 1D, 10D, 0.5D, PressureAccessor.INSTANCE);
        fallbackUsed |= inspectDynamicMetric(metricResults, abnormalMetrics, "humidity", "湿度",
                sample.getHumidity(), history, 20D, 80D, 3D, HumidityAccessor.INSTANCE);

        addStaticAbnormalMetric(abnormalMetrics, "温度", sample.getTemperature(), 20D, 80D);
        addStaticAbnormalMetric(abnormalMetrics, "振动", sample.getVibration(), 0D, 5D);
        addStaticAbnormalMetric(abnormalMetrics, "压力", sample.getPressure(), 1D, 10D);
        addStaticAbnormalMetric(abnormalMetrics, "湿度", sample.getHumidity(), 20D, 80D);

        deviceService.addDeviceData(sample);
        // Static violations are recorded by the existing alarm pipeline.
        boolean staticAnomaly = anomalyDetectionService.detectAnomaly(sample, device.getDeviceType());
        // Record only dynamic-only violations to avoid duplicate alarms for the same metric.
        for (Map<String, Object> metric : metricResults) {
            if (Boolean.TRUE.equals(metric.get("abnormal"))
                    && !Boolean.TRUE.equals(metric.get("staticAbnormal"))) {
                anomalyDetectionService.recordDynamicAnomaly(sample, device.getDeviceType(),
                        (String) metric.get("key"), (Double) metric.get("value"),
                        (String) metric.get("thresholdText"));
            }
        }
        boolean hasAnomaly = staticAnomaly || !abnormalMetrics.isEmpty();
        return buildResult(device, sample, "dynamic", hasAnomaly, metricResults, abnormalMetrics, historyCount, fallbackUsed);
    }

    private Result buildResult(Device device,
                               DeviceData sample,
                               String mode,
                               boolean hasAnomaly,
                               List<Map<String, Object>> metricResults,
                               List<String> abnormalMetrics,
                               int historyCount,
                               boolean fallbackUsed) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("deviceId", device.getId());
        data.put("deviceCode", device.getDeviceCode());
        data.put("deviceName", device.getDeviceName());
        data.put("deviceType", device.getDeviceType());
        data.put("mode", mode);
        data.put("collectTime", formatTime(sample.getCollectTime()));
        data.put("historyCount", historyCount);
        data.put("fallbackUsed", fallbackUsed);
        data.put("metricResults", metricResults);
        data.put("abnormalMetrics", abnormalMetrics);
        data.put("suggestion", buildSuggestion(mode, hasAnomaly, abnormalMetrics, historyCount, fallbackUsed));

        Result result = new Result();
        result.setSuccess(true);
        result.setCode(hasAnomaly ? 1 : 0);
        result.setMsg(hasAnomaly ? "检测到异常" : "未发现异常");
        result.setData(data);
        return result;
    }

    private String buildSuggestion(String mode,
                                   boolean hasAnomaly,
                                   List<String> abnormalMetrics,
                                   int historyCount,
                                   boolean fallbackUsed) {
        if (hasAnomaly) {
            String abnormalText = abnormalMetrics.isEmpty() ? "当前样本已超出安全范围" : "异常指标: " + joinLabels(abnormalMetrics);
            return abnormalText + "。建议立即检查该设备，并结合告警中心与知识诊断查看原因。";
        }
        if ("dynamic".equals(mode) && historyCount < 5) {
            return "该设备历史数据不足 5 条，动态阈值参考性有限，建议先使用“带入最近数据”持续积累样本。";
        }
        if (fallbackUsed) {
            return "本次部分指标使用了静态阈值兜底，建议继续积累历史数据后再做动态阈值判断。";
        }
        return "当前样本处于合理范围，可继续观察设备趋势。";
    }

    private void inspectStaticMetric(List<Map<String, Object>> metricResults,
                                     List<String> abnormalMetrics,
                                     String key,
                                     String label,
                                     Double value,
                                     double min,
                                     double max) {
        boolean abnormal = value == null || value < min || value > max;
        Map<String, Object> metric = new LinkedHashMap<>();
        metric.put("key", key);
        metric.put("label", label);
        metric.put("value", value);
        metric.put("thresholdText", formatRange(min, max));
        metric.put("abnormal", abnormal);
        metric.put("reason", abnormal
                ? label + "超出静态阈值范围"
                : label + "位于静态阈值范围内");
        metricResults.add(metric);
        if (abnormal) {
            abnormalMetrics.add(label);
        }
    }

    private void addStaticAbnormalMetric(List<String> abnormalMetrics,
                                         String label,
                                         Double value,
                                         double min,
                                         double max) {
        if (value == null || value < min || value > max) {
            if (!abnormalMetrics.contains(label)) {
                abnormalMetrics.add(label);
            }
        }
    }

    private boolean inspectDynamicMetric(List<Map<String, Object>> metricResults,
                                         List<String> abnormalMetrics,
                                         String key,
                                         String label,
                                         Double currentValue,
                                         List<DeviceData> history,
                                         double staticMin,
                                         double staticMax,
                                         double minPadding,
                                         MetricAccessor accessor) {
        List<Double> values = new ArrayList<>();
        if (history != null) {
            for (int i = 0; i < history.size() && values.size() < DYNAMIC_HISTORY_SIZE; i++) {
                Double value = accessor.get(history.get(i));
                if (value != null) {
                    values.add(value);
                }
            }
        }

        boolean fallbackUsed = values.size() < 5;
        double lower = staticMin;
        double upper = staticMax;
        String thresholdText;
        String reason;

        if (fallbackUsed) {
            thresholdText = formatRange(staticMin, staticMax) + "（静态兜底）";
            reason = "历史数据不足，使用静态阈值判断";
        } else {
            double mean = calculateMean(values);
            double std = calculateStd(values, mean);
            double padding = Math.max(std * 3D, minPadding);
            lower = mean - padding;
            upper = mean + padding;
            thresholdText = formatRange(lower, upper);
            reason = "根据最近 " + values.size() + " 条数据计算动态阈值";
        }

        boolean abnormal = currentValue == null || currentValue < lower || currentValue > upper;
        Map<String, Object> metric = new LinkedHashMap<>();
        metric.put("key", key);
        metric.put("label", label);
        metric.put("value", currentValue);
        metric.put("thresholdText", thresholdText);
        metric.put("abnormal", abnormal);
        metric.put("staticAbnormal", currentValue == null || currentValue < staticMin || currentValue > staticMax);
        metric.put("reason", abnormal ? reason + "，当前值超出范围" : reason + "，当前值正常");
        metricResults.add(metric);

        if (abnormal) {
            abnormalMetrics.add(label);
        }
        return fallbackUsed;
    }

    private Device validateAndGetDevice(DeviceData request) {
        if (request == null || request.getDeviceId() == null) {
            throw new IllegalArgumentException("请选择有效设备");
        }
        Device device = deviceService.getDeviceById(request.getDeviceId());
        if (device == null) {
            throw new IllegalArgumentException("设备不存在，请从下拉列表重新选择");
        }
        requireMetric("温度", request.getTemperature());
        requireMetric("振动", request.getVibration());
        requireMetric("压力", request.getPressure());
        requireMetric("湿度", request.getHumidity());
        return device;
    }

    private DeviceData buildSample(DeviceData request) {
        DeviceData sample = new DeviceData();
        sample.setDeviceId(request.getDeviceId());
        sample.setTemperature(request.getTemperature());
        sample.setVibration(request.getVibration());
        sample.setPressure(request.getPressure());
        sample.setHumidity(request.getHumidity());
        sample.setCollectTime(new Date());
        return sample;
    }

    private void requireMetric(String label, Double value) {
        if (value == null) {
            throw new IllegalArgumentException(label + "不能为空");
        }
    }

    private double calculateMean(List<Double> values) {
        double sum = 0D;
        for (Double value : values) {
            sum += value;
        }
        return sum / values.size();
    }

    private double calculateStd(List<Double> values, double mean) {
        if (values.size() <= 1) {
            return 0D;
        }
        double sum = 0D;
        for (Double value : values) {
            double diff = value - mean;
            sum += diff * diff;
        }
        return Math.sqrt(sum / values.size());
    }

    private String joinLabels(List<String> labels) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                builder.append("、");
            }
            builder.append(labels.get(i));
        }
        return builder.toString();
    }

    private String formatRange(double min, double max) {
        return String.format(Locale.US, "%.2f ~ %.2f", min, max);
    }

    private String formatTime(Date time) {
        if (time == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(time);
    }

    private interface MetricAccessor {
        Double get(DeviceData data);
    }

    private static class TemperatureAccessor implements MetricAccessor {
        private static final TemperatureAccessor INSTANCE = new TemperatureAccessor();

        @Override
        public Double get(DeviceData data) {
            return data.getTemperature();
        }
    }

    private static class VibrationAccessor implements MetricAccessor {
        private static final VibrationAccessor INSTANCE = new VibrationAccessor();

        @Override
        public Double get(DeviceData data) {
            return data.getVibration();
        }
    }

    private static class PressureAccessor implements MetricAccessor {
        private static final PressureAccessor INSTANCE = new PressureAccessor();

        @Override
        public Double get(DeviceData data) {
            return data.getPressure();
        }
    }

    private static class HumidityAccessor implements MetricAccessor {
        private static final HumidityAccessor INSTANCE = new HumidityAccessor();

        @Override
        public Double get(DeviceData data) {
            return data.getHumidity();
        }
    }
}
