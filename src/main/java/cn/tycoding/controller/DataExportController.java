package cn.tycoding.controller;

import cn.tycoding.entity.DeviceData;
import cn.tycoding.service.DataExportService;
import cn.tycoding.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/export")
public class DataExportController {

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private DataExportService dataExportService;

    /**
     * 导出设备数据为Excel格式
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param response HTTP响应
     * @throws IOException IO异常
     */
    @GetMapping("/excel")
    public void exportDeviceDataToExcel(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime,
            HttpServletResponse response) throws IOException {
        // 查询设备数据
        List<DeviceData> deviceDataList = deviceService.getDeviceDataByTimeRange(deviceId, startTime, endTime);
        // 导出为Excel
        dataExportService.exportDeviceDataToExcel(deviceDataList, response, "设备数据_" + deviceId);
    }

    /**
     * 导出设备数据为CSV格式
     * @param deviceId 设备ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param response HTTP响应
     * @throws IOException IO异常
     */
    @GetMapping("/csv")
    public void exportDeviceDataToCsv(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime,
            HttpServletResponse response) throws IOException {
        // 查询设备数据
        List<DeviceData> deviceDataList = deviceService.getDeviceDataByTimeRange(deviceId, startTime, endTime);
        // 导出为CSV
        dataExportService.exportDeviceDataToCsv(deviceDataList, response, "设备数据_" + deviceId);
    }
}