package cn.tycoding.service;

import java.util.List;
import java.util.Map;

public interface ReportService {
    /**
     * 生成设备运行数据报表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return 设备运行数据报表
     */
    Map<String, Object> generateDeviceOperationReport(String startTime, String endTime, Long deviceId, String workshop);

    /**
     * 生成异常告警统计报表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return 异常告警统计报表
     */
    Map<String, Object> generateAlertStatisticsReport(String startTime, String endTime, Long deviceId, String workshop);

    /**
     * 生成故障处理统计报表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return 故障处理统计报表
     */
    Map<String, Object> generateFaultHandlingReport(String startTime, String endTime, Long deviceId, String workshop);

    /**
     * 生成产品合格率统计报表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return 产品合格率统计报表
     */
    Map<String, Object> generateProductPassRateReport(String startTime, String endTime, Long deviceId, String workshop);

    /**
     * 生成生产综合报表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param workshop 车间（可选）
     * @return 生产综合报表
     */
    Map<String, Object> generateProductionSummaryReport(String startTime, String endTime, String workshop);

    /**
     * 导出报表为Excel
     * @param reportType 报表类型
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return Excel文件字节数组
     */
    byte[] exportReportToExcel(String reportType, String startTime, String endTime, Long deviceId, String workshop);

    /**
     * 导出报表为PDF
     * @param reportType 报表类型
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param deviceId 设备ID（可选）
     * @param workshop 车间（可选）
     * @return PDF文件字节数组
     */
    byte[] exportReportToPdf(String reportType, String startTime, String endTime, Long deviceId, String workshop);
}