package cn.tycoding.service;

import cn.tycoding.entity.DeviceData;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.List;

@Service
public class DataExportService {

    /**
     * 导出设备数据为Excel格式
     * @param deviceDataList 设备数据列表
     * @param response HTTP响应
     * @param fileName 文件名
     * @throws IOException IO异常
     */
    public void exportDeviceDataToExcel(List<DeviceData> deviceDataList, HttpServletResponse response, String fileName) throws IOException {
        // 创建工作簿
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("设备数据");

        // 创建表头
        Row headerRow = sheet.createRow(0);
        String[] headers = {"ID", "设备ID", "采集时间", "温度", "压力", "振动", "湿度", "电流", "电压", "其他数据", "创建时间"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            // 设置表头样式
            CellStyle style = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            style.setFont(font);
            cell.setCellStyle(style);
        }

        // 填充数据
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < deviceDataList.size(); i++) {
            DeviceData data = deviceDataList.get(i);
            Row dataRow = sheet.createRow(i + 1);
            dataRow.createCell(0).setCellValue(data.getId());
            dataRow.createCell(1).setCellValue(data.getDeviceId());
            dataRow.createCell(2).setCellValue(data.getCollectTime() != null ? sdf.format(data.getCollectTime()) : "");
            dataRow.createCell(3).setCellValue(data.getTemperature() != null ? data.getTemperature() : 0);
            dataRow.createCell(4).setCellValue(data.getPressure() != null ? data.getPressure() : 0);
            dataRow.createCell(5).setCellValue(data.getVibration() != null ? data.getVibration() : 0);
            dataRow.createCell(6).setCellValue(data.getHumidity() != null ? data.getHumidity() : 0);
            dataRow.createCell(7).setCellValue(data.getCurrent() != null ? data.getCurrent() : 0);
            dataRow.createCell(8).setCellValue(data.getVoltage() != null ? data.getVoltage() : 0);
            dataRow.createCell(9).setCellValue(data.getOtherData() != null ? data.getOtherData() : "");
            dataRow.createCell(10).setCellValue(data.getCreateTime() != null ? sdf.format(data.getCreateTime()) : "");
        }

        // 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=" + fileName + ".xlsx");

        // 输出Excel文件
        OutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        outputStream.close();
        workbook.close();
    }

    /**
     * 导出设备数据为CSV格式
     * @param deviceDataList 设备数据列表
     * @param response HTTP响应
     * @param fileName 文件名
     * @throws IOException IO异常
     */
    public void exportDeviceDataToCsv(List<DeviceData> deviceDataList, HttpServletResponse response, String fileName) throws IOException {
        // 设置响应头
        response.setContentType("text/csv; charset=utf-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + fileName + ".csv");

        // 输出CSV文件
        OutputStream outputStream = response.getOutputStream();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // 写入表头
        String header = "ID,设备ID,采集时间,温度,压力,振动,湿度,电流,电压,其他数据,创建时间\n";
        outputStream.write(header.getBytes("UTF-8"));

        // 写入数据
        for (DeviceData data : deviceDataList) {
            String line = data.getId() + "," +
                    data.getDeviceId() + "," +
                    (data.getCollectTime() != null ? sdf.format(data.getCollectTime()) : "") + "," +
                    (data.getTemperature() != null ? data.getTemperature() : 0) + "," +
                    (data.getPressure() != null ? data.getPressure() : 0) + "," +
                    (data.getVibration() != null ? data.getVibration() : 0) + "," +
                    (data.getHumidity() != null ? data.getHumidity() : 0) + "," +
                    (data.getCurrent() != null ? data.getCurrent() : 0) + "," +
                    (data.getVoltage() != null ? data.getVoltage() : 0) + "," +
                    (data.getOtherData() != null ? data.getOtherData() : "") + "," +
                    (data.getCreateTime() != null ? sdf.format(data.getCreateTime()) : "") + "\n";
            outputStream.write(line.getBytes("UTF-8"));
        }

        outputStream.close();
    }
}