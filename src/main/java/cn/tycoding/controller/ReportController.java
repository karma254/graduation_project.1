package cn.tycoding.controller;

import cn.tycoding.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @GetMapping({"/deviceOperation", "/device-operation"})
    public Map<String, Object> deviceOperationReport(@RequestParam("startTime") String startTime,
                                                     @RequestParam("endTime") String endTime,
                                                     @RequestParam(value = "deviceId", required = false) Long deviceId,
                                                     @RequestParam(value = "workshop", required = false) String workshop) {
        return reportService.generateDeviceOperationReport(startTime, endTime, deviceId, workshop);
    }

    @GetMapping({"/alertStatistics", "/anomalyStatistics", "/anomaly-statistics"})
    public Map<String, Object> anomalyStatisticsReport(@RequestParam("startTime") String startTime,
                                                      @RequestParam("endTime") String endTime,
                                                      @RequestParam(value = "deviceId", required = false) Long deviceId,
                                                      @RequestParam(value = "workshop", required = false) String workshop) {
        return reportService.generateAlertStatisticsReport(startTime, endTime, deviceId, workshop);
    }

    @GetMapping({"/faultHandling", "/maintenance"})
    public Map<String, Object> maintenanceReport(@RequestParam("startTime") String startTime,
                                                 @RequestParam("endTime") String endTime,
                                                 @RequestParam(value = "deviceId", required = false) Long deviceId,
                                                 @RequestParam(value = "workshop", required = false) String workshop) {
        return reportService.generateFaultHandlingReport(startTime, endTime, deviceId, workshop);
    }

    @GetMapping({"/productionSummary", "/summary"})
    public Map<String, Object> productionSummaryReport(@RequestParam("startTime") String startTime,
                                                       @RequestParam("endTime") String endTime,
                                                       @RequestParam(value = "workshop", required = false) String workshop) {
        return reportService.generateProductionSummaryReport(startTime, endTime, workshop);
    }

    @GetMapping("/productPassRate")
    public Map<String, Object> productPassRateReport(@RequestParam("startTime") String startTime,
                                                     @RequestParam("endTime") String endTime,
                                                     @RequestParam(value = "deviceId", required = false) Long deviceId,
                                                     @RequestParam(value = "workshop", required = false) String workshop) {
        return reportService.generateProductPassRateReport(startTime, endTime, deviceId, workshop);
    }

    @GetMapping("/export/excel")
    public void exportReportToExcel(@RequestParam("reportType") String reportType,
                                    @RequestParam("startTime") String startTime,
                                    @RequestParam("endTime") String endTime,
                                    @RequestParam(value = "deviceId", required = false) Long deviceId,
                                    @RequestParam(value = "workshop", required = false) String workshop,
                                    HttpServletResponse response) throws IOException {
        byte[] excelData = reportService.exportReportToExcel(reportType, startTime, endTime, deviceId, workshop);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=" + reportType + ".xlsx");
        response.getOutputStream().write(excelData);
        response.getOutputStream().flush();
    }

    @GetMapping("/export/pdf")
    public void exportReportToPdf(@RequestParam("reportType") String reportType,
                                  @RequestParam("startTime") String startTime,
                                  @RequestParam("endTime") String endTime,
                                  @RequestParam(value = "deviceId", required = false) Long deviceId,
                                  @RequestParam(value = "workshop", required = false) String workshop,
                                  HttpServletResponse response) throws IOException {
        byte[] pdfData = reportService.exportReportToPdf(reportType, startTime, endTime, deviceId, workshop);
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=" + reportType + ".pdf");
        response.getOutputStream().write(pdfData);
        response.getOutputStream().flush();
    }
}
