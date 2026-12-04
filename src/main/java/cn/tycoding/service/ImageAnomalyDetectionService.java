package cn.tycoding.service;

import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Device;
import cn.tycoding.mapper.AnomalyRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ImageAnomalyDetectionService {

    private static final Logger log = LoggerFactory.getLogger(ImageAnomalyDetectionService.class);
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("0.0000");

    private final DeviceService deviceService;
    private final AnomalyRecordMapper anomalyRecordMapper;
    private final AlarmService alarmService;
    private final AlertService alertService;
    private final DiagnosisReportService diagnosisReportService;
    private final DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService;
    private final LlmEnhancedDiagnosisService llmEnhancedDiagnosisService;

    public ImageAnomalyDetectionService(DeviceService deviceService,
                                        AnomalyRecordMapper anomalyRecordMapper,
                                        AlarmService alarmService,
                                        AlertService alertService,
                                        DiagnosisReportService diagnosisReportService,
                                        DiagnosisKnowledgeGraphService diagnosisKnowledgeGraphService,
                                        LlmEnhancedDiagnosisService llmEnhancedDiagnosisService) {
        this.deviceService = deviceService;
        this.anomalyRecordMapper = anomalyRecordMapper;
        this.alarmService = alarmService;
        this.alertService = alertService;
        this.diagnosisReportService = diagnosisReportService;
        this.diagnosisKnowledgeGraphService = diagnosisKnowledgeGraphService;
        this.llmEnhancedDiagnosisService = llmEnhancedDiagnosisService;
    }

    public Map<String, Object> detect(MultipartFile file, Long deviceDbId, String deviceCode, String remark) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传待检测图片");
        }

        Device device = resolveDevice(deviceDbId, deviceCode);
        BufferedImage source = readImage(file);
        BufferedImage image = resizeIfNeeded(source, 320);
        Path storedFile = storeFile(file);

        SubjectValidation subjectValidation = validateIndustrialSubject(image, device);
        Metrics metrics = analyze(image);

        if (!subjectValidation.valid) {
            Map<String, Object> result = buildBaseResult(device, storedFile, remark, metrics, subjectValidation);
            result.put("isAnomaly", false);
            result.put("anomalyType", "无效图片");
            result.put("confidence", round(1.0d - subjectValidation.score));
            result.put("alertLevel", "低");
            result.put("issues", Collections.emptyList());
            result.put("imageValid", false);
            result.put("invalidImage", true);
            result.put("invalidReason", subjectValidation.reason);
            result.put("diagnosis", buildInvalidImageDiagnosis(device, subjectValidation));
            result.put("enhancedDiagnosis", buildInvalidImageEnhancedDiagnosis(subjectValidation));
            return result;
        }

        List<Map<String, Object>> issues = buildIssues(metrics, subjectValidation, device, remark);
        boolean isAnomaly = !issues.isEmpty();
        Map<String, Object> primaryIssue = isAnomaly ? issues.get(0) : Collections.<String, Object>emptyMap();
        String anomalyType = isAnomaly ? String.valueOf(primaryIssue.get("anomalyType")) : "正常";
        double confidence = isAnomaly ? ((Number) primaryIssue.get("confidence")).doubleValue() : 0.08d;
        String alertLevel = isAnomaly ? determineAlertLevel(anomalyType, confidence) : "低";

        Map<String, Object> result = buildBaseResult(device, storedFile, remark, metrics, subjectValidation);
        result.put("isAnomaly", isAnomaly);
        result.put("anomalyType", anomalyType);
        result.put("confidence", round(confidence));
        result.put("alertLevel", alertLevel);
        result.put("issues", issues);
        result.put("imageValid", true);
        result.put("invalidImage", false);
        result.put("invalidReason", "");
        result.put("knowledgeReviewTriggered", isKnowledgeReviewIssue(anomalyType));

        if (isAnomaly) {
            boolean persistAsAlarm = !isKnowledgeReviewIssue(anomalyType) || confidence >= 0.50d;
            if (persistAsAlarm) {
                PersistenceContext context = persistAnomaly(device, anomalyType, confidence, alertLevel, metrics,
                        file.getOriginalFilename(), remark);
                result.put("anomalyRecordId", context.anomalyRecord == null ? null : context.anomalyRecord.getId());
                result.put("alarmId", context.alarm == null ? null : context.alarm.getId());
            }
            result.put("diagnosis", buildDiagnosis(device, anomalyType, confidence, issues, metrics, remark));
        } else {
            result.put("diagnosis", buildNormalDiagnosis(device, metrics));
        }

        result.put("enhancedDiagnosis", llmEnhancedDiagnosisService.enhance(result, remark, file));
        return result;
    }

    private Map<String, Object> buildBaseResult(Device device,
                                                Path storedFile,
                                                String remark,
                                                Metrics metrics,
                                                SubjectValidation subjectValidation) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("deviceCode", device.getDeviceCode());
        result.put("deviceName", device.getDeviceName());
        result.put("deviceType", text(device.getDeviceType(), "未知设备类型"));
        result.put("imagePath", storedFile.toString().replace("\\", "/"));
        result.put("remark", remark);
        result.put("detectTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        result.put("metrics", metrics.asMap());
        result.put("deviceValidation", subjectValidation.asMap());
        return result;
    }

    private Device resolveDevice(Long deviceDbId, String deviceCode) {
        Device device = null;
        if (deviceDbId != null) {
            device = deviceService.getDeviceById(deviceDbId);
        }
        if (device == null && deviceCode != null && deviceCode.trim().length() > 0) {
            device = deviceService.getDeviceByCode(deviceCode.trim());
        }
        if (device == null) {
            throw new IllegalArgumentException("请选择需要关联的设备");
        }
        return device;
    }

    private BufferedImage readImage(MultipartFile file) throws IOException {
        InputStream inputStream = file.getInputStream();
        try {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new IllegalArgumentException("上传文件不是有效图片");
            }
            return image;
        } finally {
            inputStream.close();
        }
    }

    private BufferedImage resizeIfNeeded(BufferedImage source, int maxSide) {
        int width = source.getWidth();
        int height = source.getHeight();
        int longest = Math.max(width, height);
        if (longest <= maxSide) {
            return source;
        }

        double scale = (double) maxSide / (double) longest;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));

        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private Path storeFile(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String extension = "";
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex >= 0) {
            extension = originalName.substring(dotIndex).toLowerCase(Locale.ROOT);
        }

        Path directory = Paths.get("uploads", "image-anomaly");
        Files.createDirectories(directory);
        Path target = directory.resolve(System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8) + extension);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toAbsolutePath();
    }

    private Metrics analyze(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int total = width * height;

        double[][] gray = new double[height][width];
        double brightnessSum = 0.0d;
        double brightnessSquareSum = 0.0d;
        double redMean = 0.0d;
        double greenMean = 0.0d;
        double blueMean = 0.0d;
        int brightPixels = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                double brightness = (0.299d * r + 0.587d * g + 0.114d * b) / 255.0d;
                gray[y][x] = brightness;
                brightnessSum += brightness;
                brightnessSquareSum += brightness * brightness;
                redMean += r;
                greenMean += g;
                blueMean += b;
                if (brightness > 0.92d) {
                    brightPixels++;
                }
            }
        }

        double brightnessMean = brightnessSum / total;
        double brightnessStd = Math.sqrt(Math.max(0.0d, brightnessSquareSum / total - brightnessMean * brightnessMean));
        redMean = redMean / total;
        greenMean = greenMean / total;
        blueMean = blueMean / total;
        double channelDiff = (Math.abs(redMean - greenMean) + Math.abs(redMean - blueMean) + Math.abs(greenMean - blueMean))
                / (3.0d * 255.0d);

        double colorVariance = 0.0d;
        int edgeCount = 0;
        double symmetryDiff = 0.0d;
        int symmetrySamples = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                double channelMean = (r + g + b) / 3.0d;
                double localVariance = ((r - channelMean) * (r - channelMean)
                        + (g - channelMean) * (g - channelMean)
                        + (b - channelMean) * (b - channelMean)) / 3.0d;
                colorVariance += localVariance / 16256.0d;

                if (x > 0 && y > 0) {
                    double gradient = Math.abs(gray[y][x] - gray[y][x - 1]) + Math.abs(gray[y][x] - gray[y - 1][x]);
                    if (gradient > 0.24d) {
                        edgeCount++;
                    }
                }

                int mirrorX = width - 1 - x;
                if (mirrorX >= 0 && mirrorX < width && x < mirrorX) {
                    symmetryDiff += Math.abs(gray[y][x] - gray[y][mirrorX]);
                    symmetrySamples++;
                }
            }
        }

        double edgeDensity = edgeCount / (double) Math.max(1, (width - 1) * (height - 1));
        double normalizedColorVariance = colorVariance / total;
        double brightRatio = brightPixels / (double) total;
        double deformationScore = symmetrySamples == 0 ? 0.0d : symmetryDiff / symmetrySamples;

        return new Metrics(brightnessMean, brightnessStd, brightRatio, edgeDensity, channelDiff,
                normalizedColorVariance, deformationScore);
    }

    private SubjectValidation validateIndustrialSubject(BufferedImage image, Device device) {
        int width = image.getWidth();
        int height = image.getHeight();
        int total = Math.max(1, width * height);

        int metallicPixels = 0;
        int industrialAccentPixels = 0;
        int naturalScenePixels = 0;
        int centerPixels = 0;
        int centerQualifiedPixels = 0;
        int orthogonalEdges = 0;
        int totalEdges = 0;

        double[][] gray = new double[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                double brightness = (0.299d * r + 0.587d * g + 0.114d * b) / 255.0d;
                gray[y][x] = brightness;

                Hsv hsv = toHsv(r, g, b);
                boolean metallic = hsv.saturation < 0.20d && hsv.value > 0.15d && hsv.value < 0.90d;
                boolean industrialAccent = hsv.saturation >= 0.18d && hsv.value > 0.18d && hsv.value < 0.92d
                        && (hsv.hue < 35d || (hsv.hue > 190d && hsv.hue < 255d));
                boolean naturalScene = hsv.saturation > 0.20d
                        && ((hsv.hue >= 35d && hsv.hue <= 170d)
                        || (hsv.hue >= 15d && hsv.hue <= 35d && hsv.value < 0.65d));

                if (metallic) {
                    metallicPixels++;
                }
                if (industrialAccent) {
                    industrialAccentPixels++;
                }
                if (naturalScene) {
                    naturalScenePixels++;
                }

                if (x > width / 5 && x < width * 4 / 5 && y > height / 5 && y < height * 4 / 5) {
                    centerPixels++;
                    if (metallic || industrialAccent || hsv.saturation < 0.28d) {
                        centerQualifiedPixels++;
                    }
                }
            }
        }

        for (int y = 1; y < height; y++) {
            for (int x = 1; x < width; x++) {
                double dx = Math.abs(gray[y][x] - gray[y][x - 1]);
                double dy = Math.abs(gray[y][x] - gray[y - 1][x]);
                double gradient = dx + dy;
                if (gradient > 0.18d) {
                    totalEdges++;
                    if (dx > dy * 1.6d || dy > dx * 1.6d) {
                        orthogonalEdges++;
                    }
                }
            }
        }

        double metallicRatio = metallicPixels / (double) total;
        double industrialAccentRatio = industrialAccentPixels / (double) total;
        double naturalSceneRatio = naturalScenePixels / (double) total;
        double centerObjectRatio = centerPixels == 0 ? 0.0d : centerQualifiedPixels / (double) centerPixels;
        double orthogonalEdgeRatio = totalEdges == 0 ? 0.0d : orthogonalEdges / (double) totalEdges;

        boolean strongIndustrialColor = metallicRatio >= 0.16d || industrialAccentRatio >= 0.12d;
        boolean strongIndustrialStructure = centerObjectRatio >= 0.52d && orthogonalEdgeRatio >= 0.58d;
        boolean likelyNaturalScene = naturalSceneRatio >= 0.33d && metallicRatio < 0.14d && industrialAccentRatio < 0.11d;

        double score = 0.38d * metallicRatio
                + 0.22d * industrialAccentRatio
                + 0.20d * centerObjectRatio
                + 0.20d * orthogonalEdgeRatio
                - 0.28d * naturalSceneRatio;
        score = Math.max(0.0d, Math.min(0.99d, score));

        boolean valid = (strongIndustrialColor || strongIndustrialStructure) && !likelyNaturalScene && score >= 0.12d;
        String reason = valid
                ? "图像主体已识别为工业设备或设备表面"
                : "图像未通过工业设备主体校验，请上传泵体、阀门、电机、管道或设备外壳等工业部件的清晰照片";

        return new SubjectValidation(valid, score, metallicRatio, industrialAccentRatio, naturalSceneRatio,
                centerObjectRatio, orthogonalEdgeRatio, device == null ? "" : device.getDeviceType(), reason);
    }

    private List<Map<String, Object>> buildIssues(Metrics metrics,
                                                  SubjectValidation subjectValidation,
                                                  Device device,
                                                  String remark) {
        List<Map<String, Object>> issues = new ArrayList<Map<String, Object>>();

        double overBrightConfidence = Math.max(score(metrics.brightRatio, 0.10d, 0.35d),
                score(metrics.brightnessMean, 0.75d, 0.95d));
        if (overBrightConfidence >= 0.55d) {
            issues.add(issue("过亮区域", overBrightConfidence,
                    "图像存在大面积高亮或局部热点，可能对应过热、反光异常或局部烧蚀"));
        }

        double colorConfidence = Math.max(score(metrics.channelDiff, 0.06d, 0.24d),
                score(metrics.colorVariance, 0.012d, 0.070d));
        if (colorConfidence >= 0.50d) {
            issues.add(issue("颜色异常", colorConfidence,
                    "颜色分布偏离正常样本，可能存在变色、污染、锈蚀、油污或液体渗漏"));
        }

        double defectConfidence = Math.max(score(metrics.edgeDensity, 0.06d, 0.22d),
                score(metrics.brightnessStd, 0.09d, 0.24d));
        if (defectConfidence >= 0.52d) {
            issues.add(issue("表面缺陷", defectConfidence,
                    "边缘密度和纹理波动偏高，疑似存在裂纹、划伤、剥落、孔蚀或渗漏痕迹"));
        }

        double crackConfidence = calculateCrackConfidence(metrics, subjectValidation);
        if (crackConfidence >= 0.42d) {
            issues.add(issue("表面裂纹可疑", crackConfidence,
                    "图像存在连续线状开裂或裂纹延伸特征，建议优先按表面裂纹路径进行知识图谱诊断"));
        }

        double pittingConfidence = calculatePittingConfidence(metrics, subjectValidation);
        if (pittingConfidence >= 0.38d) {
            issues.add(issue("轴承表面剥落可疑", pittingConfidence,
                    "图像呈现金属表面局部剥落、点蚀或斑驳磨损特征，建议结合轴承磨损知识图谱复核"));
        }

        double deformationConfidence = score(metrics.deformationScore, 0.06d, 0.28d);
        if (deformationConfidence >= 0.58d) {
            issues.add(issue("结构变形", deformationConfidence,
                    "左右结构差异较大，可能出现偏移、倾斜、变形或装配松动"));
        }

        if (issues.isEmpty() && shouldRunKnowledgeReview(metrics, subjectValidation, device, remark)) {
            double reviewConfidence = round(Math.max(0.32d, Math.min(0.56d,
                    0.20d + metrics.brightnessStd * 0.60d + metrics.deformationScore * 0.55d)));
            issues.add(issue("轴承磨损复核", reviewConfidence,
                    "图像存在局部磨损或剥落可疑特征，虽然全局统计未达到强异常阈值，但建议进入知识图谱复核"));
        }

        issues.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> left, Map<String, Object> right) {
                double leftConfidence = ((Number) left.get("confidence")).doubleValue();
                double rightConfidence = ((Number) right.get("confidence")).doubleValue();
                return Double.compare(rightConfidence, leftConfidence);
            }
        });
        return issues;
    }

    private double calculatePittingConfidence(Metrics metrics, SubjectValidation subjectValidation) {
        double textureScore = score(metrics.brightnessStd, 0.14d, 0.24d);
        double shapeScore = score(metrics.deformationScore, 0.10d, 0.22d);
        double edgeScore = score(metrics.edgeDensity, 0.045d, 0.12d);
        double industrialScore = score(subjectValidation.metallicRatio + subjectValidation.centerObjectRatio, 0.65d, 1.25d);
        return round(Math.min(0.99d, textureScore * 0.34d + shapeScore * 0.28d + edgeScore * 0.18d + industrialScore * 0.20d));
    }

    private double calculateCrackConfidence(Metrics metrics, SubjectValidation subjectValidation) {
        double edgeScore = score(metrics.edgeDensity, 0.05d, 0.11d);
        double textureScore = score(metrics.brightnessStd, 0.11d, 0.22d);
        double deformationPenalty = 1.0d - score(metrics.deformationScore, 0.12d, 0.28d);
        double industrialScore = score(subjectValidation.metallicRatio + subjectValidation.centerObjectRatio, 0.62d, 1.20d);
        return round(Math.min(0.99d, edgeScore * 0.36d + textureScore * 0.28d + deformationPenalty * 0.16d + industrialScore * 0.20d));
    }

    private boolean shouldRunKnowledgeReview(Metrics metrics,
                                             SubjectValidation subjectValidation,
                                             Device device,
                                             String remark) {
        boolean suspiciousTexture = metrics.brightnessStd >= 0.17d && metrics.edgeDensity >= 0.045d;
        boolean suspiciousDeformation = metrics.deformationScore >= 0.14d;
        boolean industrialCloseUp = subjectValidation.valid
                && subjectValidation.centerObjectRatio >= 0.65d
                && subjectValidation.metallicRatio >= 0.18d;
        boolean bearingHint = containsAnyIgnoreCase(text(device.getDeviceType(), ""),
                "轴承", "泵", "电机", "空压机", "流水线", "滚筒")
                || containsAnyIgnoreCase(text(remark, ""), "轴承", "磨损", "剥落", "点蚀", "滚道");
        return industrialCloseUp && bearingHint && (suspiciousTexture || suspiciousDeformation);
    }

    private Map<String, Object> issue(String type, double confidence, String description) {
        Map<String, Object> issue = new LinkedHashMap<String, Object>();
        issue.put("anomalyType", type);
        issue.put("confidence", round(confidence));
        issue.put("description", description);
        return issue;
    }

    private double score(double value, double low, double high) {
        if (value <= low) {
            return 0.0d;
        }
        if (value >= high) {
            return 0.99d;
        }
        return (value - low) / (high - low);
    }

    private PersistenceContext persistAnomaly(Device device,
                                              String anomalyType,
                                              double confidence,
                                              String alertLevel,
                                              Metrics metrics,
                                              String originalFileName,
                                              String remark) {
        PersistenceContext context = new PersistenceContext();

        AnomalyRecord anomalyRecord = new AnomalyRecord();
        anomalyRecord.setDeviceId(device.getId());
        anomalyRecord.setAnomalyTime(new Date());
        anomalyRecord.setAnomalyType("image_" + normalizeType(anomalyType));
        anomalyRecord.setAnomalyValue(round(confidence * 100.0d));
        anomalyRecord.setNormalRange("brightness<=0.75, edgeDensity<=0.08, deformation<=0.06");
        anomalyRecord.setDescription(buildRecordDescription(anomalyType, metrics, originalFileName, remark));
        anomalyRecord.setStatus(0);
        anomalyRecordMapper.insert(anomalyRecord);
        context.anomalyRecord = anomalyRecord;

        Alarm alarm = alarmService.createAlarm(device.getId(), anomalyRecord.getId(), alertLevel);
        context.alarm = alarm;
        alertService.createAlertForAnomaly(
                anomalyRecord.getId(),
                toNumericAlertLevel(alertLevel),
                anomalyRecord.getAnomalyTime(),
                buildRecordDescription(anomalyType, metrics, originalFileName, remark)
        );

        try {
            diagnosisReportService.generateDiagnosisReport(anomalyRecord, alarm, device);
        } catch (Exception e) {
            log.warn("Failed to generate diagnosis report for image anomaly, anomalyRecordId={}, alarmId={}",
                    anomalyRecord.getId(), alarm.getId(), e);
        }
        return context;
    }

    private String buildRecordDescription(String anomalyType, Metrics metrics, String originalFileName, String remark) {
        StringBuilder builder = new StringBuilder();
        builder.append("图像检测异常: ").append(anomalyType);
        builder.append(", 文件=").append(originalFileName);
        builder.append(", brightness=").append(DECIMAL_FORMAT.format(metrics.brightnessMean));
        builder.append(", brightRatio=").append(DECIMAL_FORMAT.format(metrics.brightRatio));
        builder.append(", edgeDensity=").append(DECIMAL_FORMAT.format(metrics.edgeDensity));
        builder.append(", colorVariance=").append(DECIMAL_FORMAT.format(metrics.colorVariance));
        builder.append(", deformation=").append(DECIMAL_FORMAT.format(metrics.deformationScore));
        if (remark != null && remark.trim().length() > 0) {
            builder.append(", 备注=").append(remark.trim());
        }
        return builder.toString();
    }

    private Map<String, Object> buildDiagnosis(Device device,
                                               String anomalyType,
                                               double confidence,
                                               List<Map<String, Object>> issues,
                                               Metrics metrics,
                                               String remark) {
        List<String> symptoms = diagnosisKnowledgeGraphService.extractSymptoms(anomalyType);
        List<Map<String, Object>> faults = Collections.emptyList();
        String knowledgeSource = "fallback";

        try {
            faults = diagnosisKnowledgeGraphService.queryPossibleFaultsBySymptoms(symptoms, device.getDeviceType());
            if (faults.isEmpty()) {
                faults = diagnosisKnowledgeGraphService.queryCommonFaultsByDeviceType(device.getDeviceType());
            }
            faults = rerankFaultsByAnomalyType(faults, anomalyType);
            if (!faults.isEmpty()) {
                knowledgeSource = "graph";
            }
        } catch (Exception e) {
            log.warn("Knowledge graph diagnosis failed for image anomaly, deviceCode={}", device.getDeviceCode(), e);
        }

        if ("表面裂纹可疑".equals(anomalyType)) {
            List<Map<String, Object>> crackFallbacks = buildCrackFallbackFaults(confidence);
            if (faults.isEmpty()) {
                faults = crackFallbacks;
                knowledgeSource = "fallback";
            } else {
                List<Map<String, Object>> merged = new ArrayList<Map<String, Object>>(crackFallbacks);
                merged.addAll(faults);
                faults = merged;
                knowledgeSource = "hybrid";
            }
        }

        if (faults.isEmpty()) {
            faults = buildFallbackFaults(device, anomalyType, confidence, metrics);
        }

        Map<String, Object> diagnosis = new LinkedHashMap<String, Object>();
        diagnosis.put("symptoms", symptoms);
        diagnosis.put("confidence", round(Math.min(0.99d, confidence + 0.08d)));
        diagnosis.put("matchedFaults", faults);
        diagnosis.put("knowledgeSource", knowledgeSource);

        Map<String, Object> topFault = faults.get(0);
        diagnosis.put("faultType", text(topFault.get("faultName"), "待人工复核"));
        diagnosis.put("possibleCauses", joinNames(listOfMaps(topFault.get("causes")), "causeName", defaultPossibleCause(anomalyType)));
        diagnosis.put("suggestedActions", joinSolutions(listOfMaps(topFault.get("solutions")), defaultSuggestedAction(anomalyType, remark)));
        diagnosis.put("inspectionFocus", buildInspectionFocus(anomalyType, metrics, issues));
        diagnosis.put("reasoningPath", topFault.get("reasoningPath"));
        diagnosis.put("knowledgeEvidence", topFault.get("knowledgeEvidence"));
        diagnosis.put("inspectionItems", topFault.get("inspectionItems"));
        diagnosis.put("matchedSymptomCount", topFault.get("matchedSymptomCount"));
        diagnosis.put("subgraph", topFault.get("subgraph"));
        diagnosis.put("graphView", topFault.get("graphView"));
        return diagnosis;
    }

    private List<Map<String, Object>> rerankFaultsByAnomalyType(List<Map<String, Object>> faults, String anomalyType) {
        if (faults == null || faults.isEmpty()) {
            return faults;
        }
        List<Map<String, Object>> ranked = new ArrayList<Map<String, Object>>(faults);
        final boolean crackHint = "表面裂纹可疑".equals(anomalyType)
                || containsAnyIgnoreCase(text(anomalyType, ""), "裂纹", "开裂", "断裂");
        if (!crackHint) {
            return ranked;
        }
        ranked.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> left, Map<String, Object> right) {
                return Integer.compare(faultPriority(right), faultPriority(left));
            }

            private int faultPriority(Map<String, Object> fault) {
                String faultName = text(fault.get("faultName"), "");
                int priority = containsAnyIgnoreCase(faultName, "裂纹", "开裂", "断裂") ? 100 : 0;
                Object count = fault.get("matchedSymptomCount");
                if (count instanceof Number) {
                    priority += ((Number) count).intValue() * 10;
                }
                return priority;
            }
        });
        return ranked;
    }

    private List<Map<String, Object>> buildCrackFallbackFaults(double confidence) {
        List<Map<String, Object>> faults = new ArrayList<Map<String, Object>>();
        faults.add(fallbackFault(
                "FB-CRACK-01",
                "表面裂纹",
                "高",
                "图像呈现连续线状开裂和裂纹延伸特征，疑似金属表面疲劳裂纹或应力裂纹。",
                Arrays.asList("应力集中", "疲劳循环载荷", "局部制造缺陷", "长期交变振动"),
                Arrays.asList("立即停机并复核裂纹走向与长度", "对裂纹区域进行渗透探伤或磁粉探伤", "必要时更换受损部件并消除应力集中源"),
                confidence
        ));
        faults.add(fallbackFault(
                "FB-CRACK-02",
                "疲劳开裂风险",
                "高",
                "裂纹可能由长期交变载荷或局部应力集中诱发，存在继续扩展的风险。",
                Arrays.asList("疲劳循环载荷", "应力集中", "结构边缘锐角"),
                Arrays.asList("降低载荷并避免继续运行", "检查裂纹起始端和周边连接结构", "结合现场工况确认是否存在周期性冲击"),
                Math.max(0.36d, Math.min(0.89d, confidence - 0.05d))
        ));
        return faults;
    }

    private List<Map<String, Object>> buildFallbackFaults(Device device,
                                                          String anomalyType,
                                                          double confidence,
                                                          Metrics metrics) {
        List<Map<String, Object>> faults = new ArrayList<Map<String, Object>>();
        String deviceType = text(device.getDeviceType(), "通用工业设备");

        if ("表面缺陷".equals(anomalyType) || "轴承表面剥落可疑".equals(anomalyType) || "轴承磨损复核".equals(anomalyType)) {
            faults.add(fallbackFault(
                    "FB-BEARING-01",
                    "轴承磨损",
                    "高",
                    "图像显示金属表面存在剥落、点蚀、偏磨或不规则磨损痕迹，疑似轴承滚道或外圈损伤。",
                    Arrays.asList("润滑不足", "对中不良", "污染颗粒进入", "长期过载运行"),
                    Arrays.asList("检查轴承座、滚道和保持架表面", "复核润滑脂状态并补充或更换", "校正对中后复测振动与温升", "必要时拆检并更换轴承"),
                    confidence
            ));
            faults.add(fallbackFault(
                    "FB-BEARING-02",
                    "轴承润滑失效",
                    "高",
                    "图像中的局部磨损与色泽变化可能与润滑脂老化、供脂不足或污染有关。",
                    Arrays.asList("润滑脂老化变质", "润滑不足", "污染颗粒进入"),
                    Arrays.asList("清洗轴承腔并检查密封", "补充合适牌号润滑脂", "检查供脂通道是否堵塞"),
                    Math.max(0.36d, Math.min(0.89d, confidence - 0.04d))
            ));
        } else if ("结构变形".equals(anomalyType)) {
            faults.add(fallbackFault(
                    "FB-DEFORM-01",
                    deviceType + "结构偏移或装配松动",
                    "高",
                    "图像中设备轮廓左右不对称，疑似存在安装偏移、支撑松动或结构件变形。",
                    Arrays.asList("底座松动", "安装偏移", "受力不均", "长期冲击或碰撞"),
                    Arrays.asList("检查地脚螺栓和支架紧固状态", "校正设备水平和对中", "复核关键连接件与支撑件是否变形"),
                    confidence
            ));
        } else if ("颜色异常".equals(anomalyType)) {
            faults.add(fallbackFault(
                    "FB-COLOR-01",
                    deviceType + "腐蚀、渗漏或局部过热",
                    "中",
                    "颜色分布偏离正常状态，可能与锈蚀、油污、化学残留或热变色有关。",
                    Arrays.asList("油液渗漏", "氧化腐蚀", "局部温升", "表面污染"),
                    Arrays.asList("擦拭异常区域并复拍对比", "检查是否存在油液、冷却液、润滑脂外渗", "结合温度与压力传感器数据做交叉验证"),
                    confidence
            ));
        } else if ("过亮区域".equals(anomalyType)) {
            faults.add(fallbackFault(
                    "FB-HOT-01",
                    deviceType + "局部热点或反光异常",
                    "中",
                    "图像局部亮度过高，可能是设备表面过热、烧蚀初期或强反光导致。",
                    Arrays.asList("局部过热", "绝缘老化", "异常摩擦", "拍摄角度反光"),
                    Arrays.asList("复拍时调整拍摄角度排除反光干扰", "检查热点区域是否伴随异味、变色或温升", "优先复核润滑、散热和负载状态"),
                    confidence
            ));
        } else {
            faults.add(fallbackFault(
                    "FB-GENERAL-01",
                    deviceType + "状态异常待复核",
                    "中",
                    "图像存在异常特征，但知识图谱中暂无完全匹配的故障模式。",
                    Arrays.asList("设备状态波动", "历史故障知识不足", "需要结合现场数据进一步判定"),
                    Arrays.asList("安排现场复核并补充多角度图片", "结合传感器数据、告警记录和维修历史综合判断", "必要时补充知识图谱中的该类案例"),
                    confidence
            ));
        }

        if (metrics.deformationScore >= 0.10d && !"结构变形".equals(anomalyType)) {
            faults.add(fallbackFault(
                    "FB-AUX-DEFORM",
                    deviceType + "安装偏移风险",
                    "中",
                    "图像对称性存在一定偏差，建议顺带检查装配和支撑结构。",
                    Arrays.asList("支架受力不均", "底座松动"),
                    Arrays.asList("检查设备安装姿态", "复核关键支撑点和固定件"),
                    Math.min(0.89d, confidence)
            ));
        }

        return faults;
    }

    private Map<String, Object> fallbackFault(String faultId,
                                              String faultName,
                                              String severity,
                                              String description,
                                              List<String> causes,
                                              List<String> solutions,
                                              double confidence) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("faultId", faultId);
        row.put("faultName", faultName);
        row.put("severity", severity);
        row.put("description", description);
        row.put("score", round(confidence * 100.0d));
        row.put("matchedSymptoms", Collections.emptyList());
        row.put("matchedSymptomCount", 0);
        row.put("causes", toNamedRows(causes, "causeName"));
        row.put("solutions", toNamedRows(solutions, "solutionName"));
        row.put("relatedDevices", Collections.emptyList());
        row.put("reasoningPath", Collections.emptyList());
        row.put("knowledgeEvidence", Collections.emptyMap());
        row.put("inspectionItems", Collections.emptyList());
        return row;
    }

    private List<Map<String, Object>> toNamedRows(List<String> values, String key) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put(key, value.trim());
            rows.add(row);
        }
        return rows;
    }

    private String buildInspectionFocus(String anomalyType, Metrics metrics, List<Map<String, Object>> issues) {
        List<String> focuses = new ArrayList<String>();
        if ("表面裂纹可疑".equals(anomalyType)) {
            focuses.add("裂纹走向、裂纹起始端和裂纹尖端区域");
            focuses.add("受力集中边缘、倒角和局部亮线区域");
        }
        if ("表面缺陷".equals(anomalyType) || "轴承表面剥落可疑".equals(anomalyType) || "轴承磨损复核".equals(anomalyType)) {
            focuses.add("剥落、点蚀、偏磨和局部色泽异常区域");
        }
        if ("结构变形".equals(anomalyType)) {
            focuses.add("底座、法兰、支撑件和连接件");
        }
        if ("颜色异常".equals(anomalyType)) {
            focuses.add("油污、锈蚀、变色和液体残留区域");
        }
        if ("过亮区域".equals(anomalyType)) {
            focuses.add("热点、磨擦点和高反光区域");
        }
        if (metrics.edgeDensity >= 0.12d) {
            focuses.add("高纹理波动位置");
        }
        if (metrics.deformationScore >= 0.10d) {
            focuses.add("不对称位置");
        }
        if (focuses.isEmpty() && issues != null && !issues.isEmpty()) {
            focuses.add("图像中疑似异常最明显区域");
        }
        return focuses.isEmpty() ? "设备外观关键连接和受力部位" : joinStrings(focuses, "、");
    }

    private String defaultPossibleCause(String anomalyType) {
        if ("表面裂纹可疑".equals(anomalyType)) {
            return "可能由应力集中、疲劳循环载荷、局部制造缺陷或长期交变振动引起";
        }
        if ("表面缺陷".equals(anomalyType) || "轴承表面剥落可疑".equals(anomalyType) || "轴承磨损复核".equals(anomalyType)) {
            return "可能由轴承磨损、润滑失效、污染颗粒进入或对中不良引起";
        }
        if ("结构变形".equals(anomalyType)) {
            return "可能由安装偏移、结构松动或外力冲击引起";
        }
        if ("颜色异常".equals(anomalyType)) {
            return "可能由腐蚀、油污、渗漏或局部过热引起";
        }
        if ("过亮区域".equals(anomalyType)) {
            return "可能由局部过热、强反光或异常摩擦引起";
        }
        return "需要结合现场复核进一步判断";
    }

    private String defaultSuggestedAction(String anomalyType, String remark) {
        String base;
        if ("表面缺陷".equals(anomalyType) || "轴承表面剥落可疑".equals(anomalyType) || "轴承磨损复核".equals(anomalyType)) {
            base = "建议优先复核轴承滚道、外圈、润滑脂状态和对中情况，必要时拆检";
        } else if ("结构变形".equals(anomalyType)) {
            base = "建议检查安装姿态、固定件和支撑结构";
        } else if ("颜色异常".equals(anomalyType)) {
            base = "建议清洁异常区域并结合温度、压力和泄漏情况复核";
        } else if ("过亮区域".equals(anomalyType)) {
            base = "建议排除反光干扰后复拍，并复核热点区域的温升与润滑状态";
        } else {
            base = "建议现场复核并补充更多图像与传感器数据";
        }
        if (remark != null && remark.trim().length() > 0) {
            return base + "；同时参考现场备注：" + remark.trim();
        }
        return base;
    }

    private Map<String, Object> buildNormalDiagnosis(Device device, Metrics metrics) {
        Map<String, Object> diagnosis = new LinkedHashMap<String, Object>();
        diagnosis.put("faultType", "未发现明显异常");
        diagnosis.put("possibleCauses", "图像特征整体处于可接受范围");
        diagnosis.put("suggestedActions", "继续保持日常巡检，必要时结合实时传感器数据交叉验证");
        diagnosis.put("matchedFaults", Collections.emptyList());
        diagnosis.put("deviceCode", device.getDeviceCode());
        diagnosis.put("knowledgeSource", "normal");
        diagnosis.put("inspectionFocus", metrics.brightnessStd >= 0.18d ? "建议继续观察局部纹理波动区域" : "维持常规巡检");
        diagnosis.put("reasoningPath", Collections.emptyList());
        diagnosis.put("knowledgeEvidence", Collections.emptyMap());
        diagnosis.put("inspectionItems", Collections.emptyList());
        diagnosis.put("matchedSymptomCount", 0);
        return diagnosis;
    }

    private Map<String, Object> buildInvalidImageDiagnosis(Device device, SubjectValidation validation) {
        Map<String, Object> diagnosis = new LinkedHashMap<String, Object>();
        diagnosis.put("faultType", "图片有效性校验失败");
        diagnosis.put("possibleCauses", validation.reason);
        diagnosis.put("suggestedActions", "请重新上传工业设备本体或设备表面清晰照片后再执行图像检测");
        diagnosis.put("matchedFaults", Collections.emptyList());
        diagnosis.put("deviceCode", device.getDeviceCode());
        diagnosis.put("deviceType", device.getDeviceType());
        diagnosis.put("confidence", round(1.0d - validation.score));
        diagnosis.put("symptoms", Collections.emptyList());
        diagnosis.put("knowledgeSource", "validation");
        diagnosis.put("reasoningPath", Collections.emptyList());
        diagnosis.put("knowledgeEvidence", Collections.emptyMap());
        diagnosis.put("inspectionItems", Collections.emptyList());
        diagnosis.put("matchedSymptomCount", 0);
        return diagnosis;
    }

    private Map<String, Object> buildInvalidImageEnhancedDiagnosis(SubjectValidation validation) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("enabled", false);
        result.put("status", "invalid_image");
        result.put("generatedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        result.put("summary", "图片未通过工业设备有效性校验，请上传设备表面的清晰照片");
        result.put("verification", validation.reason);
        result.put("repairSteps", Collections.emptyList());
        result.put("safetyNotes", Collections.emptyList());
        result.put("extraChecks", Arrays.asList(
                "确认拍摄对象为工业设备本体或设备表面",
                "避免上传人物、风景、办公场景等无关图片",
                "尽量保证主体完整、清晰并减少背景干扰"
        ));
        result.put("partsTools", Collections.emptyList());
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listOfMaps(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Object item : (List<?>) value) {
            if (item instanceof Map) {
                list.add(new LinkedHashMap<String, Object>((Map<String, Object>) item));
            }
        }
        return list;
    }

    private String joinNames(List<Map<String, Object>> rows, String key, String fallback) {
        List<String> values = new ArrayList<String>();
        for (Map<String, Object> row : rows) {
            String value = text(row.get(key), "");
            if (value.length() == 0 || values.contains(value)) {
                continue;
            }
            values.add(value);
        }
        return values.isEmpty() ? fallback : joinStrings(values, "；");
    }

    private String joinSolutions(List<Map<String, Object>> solutions, String fallback) {
        List<String> values = new ArrayList<String>();
        for (Map<String, Object> solution : solutions) {
            String value = text(solution.get("solutionName"), text(solution.get("description"), ""));
            if (value.length() == 0 || values.contains(value)) {
                continue;
            }
            values.add(value);
        }
        return values.isEmpty() ? fallback : joinStrings(values, "；");
    }

    private String determineAlertLevel(String anomalyType, double confidence) {
        if ("结构变形".equals(anomalyType) || ("表面缺陷".equals(anomalyType) && confidence >= 0.78d)) {
            return "高";
        }
        if (confidence >= 0.62d || "颜色异常".equals(anomalyType) || "过亮区域".equals(anomalyType)
                || "轴承表面剥落可疑".equals(anomalyType)) {
            return "中";
        }
        return "低";
    }

    private Integer toNumericAlertLevel(String alertLevel) {
        if ("高".equals(alertLevel)) {
            return 3;
        }
        if ("中".equals(alertLevel)) {
            return 2;
        }
        return 1;
    }

    private boolean isKnowledgeReviewIssue(String anomalyType) {
        return "轴承磨损复核".equals(anomalyType) || "轴承表面剥落可疑".equals(anomalyType);
    }

    private double round(double value) {
        return Double.parseDouble(DECIMAL_FORMAT.format(value));
    }

    private String normalizeType(String anomalyType) {
        if ("表面缺陷".equals(anomalyType)) {
            return "surface_defect";
        }
        if ("结构变形".equals(anomalyType)) {
            return "structural_deformation";
        }
        if ("过亮区域".equals(anomalyType)) {
            return "over_bright";
        }
        if ("颜色异常".equals(anomalyType)) {
            return "color_shift";
        }
        if ("轴承表面剥落可疑".equals(anomalyType)) {
            return "bearing_surface_spalling";
        }
        if ("轴承磨损复核".equals(anomalyType)) {
            return "bearing_wear_review";
        }
        return anomalyType.toLowerCase(Locale.ROOT).replace(" ", "_");
    }

    private String joinStrings(List<String> values, String delimiter) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(delimiter);
            }
            builder.append(value.trim());
        }
        return builder.toString();
    }

    private boolean containsAnyIgnoreCase(String text, String... candidates) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (String candidate : candidates) {
            if (normalized.contains(candidate.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String text(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String result = String.valueOf(value).trim();
        return result.length() == 0 ? fallback : result;
    }

    private Hsv toHsv(int r, int g, int b) {
        double rd = r / 255.0d;
        double gd = g / 255.0d;
        double bd = b / 255.0d;
        double max = Math.max(rd, Math.max(gd, bd));
        double min = Math.min(rd, Math.min(gd, bd));
        double delta = max - min;

        double hue;
        if (delta == 0.0d) {
            hue = 0.0d;
        } else if (max == rd) {
            hue = 60.0d * (((gd - bd) / delta) % 6.0d);
        } else if (max == gd) {
            hue = 60.0d * (((bd - rd) / delta) + 2.0d);
        } else {
            hue = 60.0d * (((rd - gd) / delta) + 4.0d);
        }
        if (hue < 0.0d) {
            hue += 360.0d;
        }

        double saturation = max == 0.0d ? 0.0d : delta / max;
        return new Hsv(hue, saturation, max);
    }

    private static class PersistenceContext {
        private AnomalyRecord anomalyRecord;
        private Alarm alarm;
    }

    private static class Hsv {
        private final double hue;
        private final double saturation;
        private final double value;

        private Hsv(double hue, double saturation, double value) {
            this.hue = hue;
            this.saturation = saturation;
            this.value = value;
        }
    }

    private static class SubjectValidation {
        private final boolean valid;
        private final double score;
        private final double metallicRatio;
        private final double industrialAccentRatio;
        private final double naturalSceneRatio;
        private final double centerObjectRatio;
        private final double orthogonalEdgeRatio;
        private final String targetDeviceType;
        private final String reason;

        private SubjectValidation(boolean valid,
                                  double score,
                                  double metallicRatio,
                                  double industrialAccentRatio,
                                  double naturalSceneRatio,
                                  double centerObjectRatio,
                                  double orthogonalEdgeRatio,
                                  String targetDeviceType,
                                  String reason) {
            this.valid = valid;
            this.score = score;
            this.metallicRatio = metallicRatio;
            this.industrialAccentRatio = industrialAccentRatio;
            this.naturalSceneRatio = naturalSceneRatio;
            this.centerObjectRatio = centerObjectRatio;
            this.orthogonalEdgeRatio = orthogonalEdgeRatio;
            this.targetDeviceType = targetDeviceType;
            this.reason = reason;
        }

        private Map<String, Object> asMap() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("valid", valid);
            map.put("score", Double.parseDouble(DECIMAL_FORMAT.format(score)));
            map.put("targetDeviceType", targetDeviceType);
            map.put("metallicRatio", Double.parseDouble(DECIMAL_FORMAT.format(metallicRatio)));
            map.put("industrialAccentRatio", Double.parseDouble(DECIMAL_FORMAT.format(industrialAccentRatio)));
            map.put("naturalSceneRatio", Double.parseDouble(DECIMAL_FORMAT.format(naturalSceneRatio)));
            map.put("centerObjectRatio", Double.parseDouble(DECIMAL_FORMAT.format(centerObjectRatio)));
            map.put("orthogonalEdgeRatio", Double.parseDouble(DECIMAL_FORMAT.format(orthogonalEdgeRatio)));
            map.put("reason", reason);
            return map;
        }
    }

    private static class Metrics {
        private final double brightnessMean;
        private final double brightnessStd;
        private final double brightRatio;
        private final double edgeDensity;
        private final double channelDiff;
        private final double colorVariance;
        private final double deformationScore;

        private Metrics(double brightnessMean,
                        double brightnessStd,
                        double brightRatio,
                        double edgeDensity,
                        double channelDiff,
                        double colorVariance,
                        double deformationScore) {
            this.brightnessMean = brightnessMean;
            this.brightnessStd = brightnessStd;
            this.brightRatio = brightRatio;
            this.edgeDensity = edgeDensity;
            this.channelDiff = channelDiff;
            this.colorVariance = colorVariance;
            this.deformationScore = deformationScore;
        }

        private Map<String, Object> asMap() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("平均亮度", Double.parseDouble(DECIMAL_FORMAT.format(brightnessMean)));
            map.put("亮度波动", Double.parseDouble(DECIMAL_FORMAT.format(brightnessStd)));
            map.put("高亮占比", Double.parseDouble(DECIMAL_FORMAT.format(brightRatio)));
            map.put("边缘密度", Double.parseDouble(DECIMAL_FORMAT.format(edgeDensity)));
            map.put("通道差异", Double.parseDouble(DECIMAL_FORMAT.format(channelDiff)));
            map.put("颜色方差", Double.parseDouble(DECIMAL_FORMAT.format(colorVariance)));
            map.put("形变分数", Double.parseDouble(DECIMAL_FORMAT.format(deformationScore)));
            return map;
        }
    }
}
