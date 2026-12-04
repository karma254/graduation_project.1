package cn.tycoding.service.impl;

import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.ss.usermodel.charts.LegendPosition;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ReportExcelBuilder {

    private static final Logger log = LoggerFactory.getLogger(ReportExcelBuilder.class);

    public byte[] build(String reportType, Map<String, Object> report) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            buildWorkbook(workbook, reportType, report);
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private void buildWorkbook(Workbook workbook, String reportType, Map<String, Object> report) {
        writeReportSheet(workbook, sanitizeSheetName(reportType), report);
    }

    private void writeReportSheet(Workbook workbook, String sheetName, Map<String, Object> report) {
        Sheet sheet = workbook.createSheet(uniqueSheetName(workbook, sheetName));
        Styles styles = new Styles(workbook);

        int rowIndex = 0;
        rowIndex = writeTitle(sheet, styles, rowIndex, String.valueOf(report.getOrDefault("reportType", sheetName)));
        rowIndex = writeMetadata(sheet, styles, rowIndex, report);
        rowIndex = writeStatistics(sheet, styles, rowIndex, report);
        rowIndex = writeChartDataAndChart(sheet, styles, rowIndex, report);

        for (Map.Entry<String, Object> entry : report.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (skipKey(key) || value == null) {
                continue;
            }
            if (value instanceof Map) {
                writeReportSheet(workbook, sheetName + "_" + key, castMap(value));
            } else if (value instanceof List) {
                writeTableSheet(workbook, sheetName + "_" + key, (List<?>) value);
            }
        }
    }

    private int writeTitle(Sheet sheet, Styles styles, int rowIndex, String title) {
        Row row = sheet.createRow(rowIndex++);
        Cell cell = row.createCell(0);
        cell.setCellValue(title);
        cell.setCellStyle(styles.titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), 0, 3));
        return rowIndex + 1;
    }

    private int writeMetadata(Sheet sheet, Styles styles, int rowIndex, Map<String, Object> report) {
        String[] fields = {"startTime", "endTime", "rangeStart", "rangeEnd", "workshop", "scope", "generatedAt"};
        Row headerRow = sheet.createRow(rowIndex++);
        headerRow.createCell(0).setCellValue("字段");
        headerRow.createCell(1).setCellValue("值");
        headerRow.getCell(0).setCellStyle(styles.headerStyle);
        headerRow.getCell(1).setCellStyle(styles.headerStyle);

        for (String field : fields) {
            if (!report.containsKey(field) || report.get(field) == null) {
                continue;
            }
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(field);
            row.createCell(1).setCellValue(String.valueOf(report.get(field)));
        }
        return rowIndex + 1;
    }

    private int writeStatistics(Sheet sheet, Styles styles, int rowIndex, Map<String, Object> report) {
        Map<String, Object> statistics = castMap(report.get("statistics"));
        if (statistics.isEmpty()) {
            return rowIndex;
        }

        Row titleRow = sheet.createRow(rowIndex++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("统计指标");
        titleCell.setCellStyle(styles.sectionStyle);
        sheet.addMergedRegion(new CellRangeAddress(titleRow.getRowNum(), titleRow.getRowNum(), 0, 1));

        Row headerRow = sheet.createRow(rowIndex++);
        headerRow.createCell(0).setCellValue("指标");
        headerRow.createCell(1).setCellValue("数值");
        headerRow.getCell(0).setCellStyle(styles.headerStyle);
        headerRow.getCell(1).setCellStyle(styles.headerStyle);

        for (Map.Entry<String, Object> entry : statistics.entrySet()) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(entry.getKey());
            row.createCell(1).setCellValue(String.valueOf(entry.getValue()));
        }
        return rowIndex + 1;
    }

    private int writeChartDataAndChart(Sheet sheet, Styles styles, int rowIndex, Map<String, Object> report) {
        Map<String, Object> chartData = castMap(report.get("chartData"));
        if (chartData.isEmpty()) {
            return rowIndex;
        }

        @SuppressWarnings("unchecked")
        List<String> labels = (List<String>) chartData.getOrDefault("labels", new ArrayList<String>());
        @SuppressWarnings("unchecked")
        List<Double> values = (List<Double>) chartData.getOrDefault("values", new ArrayList<Double>());
        String title = String.valueOf(chartData.getOrDefault("title", "报表图表"));
        String categoryLabel = String.valueOf(chartData.getOrDefault("categoryLabel", "类别"));
        String valueLabel = String.valueOf(chartData.getOrDefault("valueLabel", "数值"));

        if (labels.isEmpty() || values.isEmpty()) {
            return rowIndex;
        }

        Row dataTitle = sheet.createRow(rowIndex++);
        Cell dataTitleCell = dataTitle.createCell(0);
        dataTitleCell.setCellValue("图表数据");
        dataTitleCell.setCellStyle(styles.sectionStyle);
        sheet.addMergedRegion(new CellRangeAddress(dataTitle.getRowNum(), dataTitle.getRowNum(), 0, 1));

        Row headerRow = sheet.createRow(rowIndex++);
        headerRow.createCell(0).setCellValue(categoryLabel);
        headerRow.createCell(1).setCellValue(valueLabel);
        headerRow.getCell(0).setCellStyle(styles.headerStyle);
        headerRow.getCell(1).setCellStyle(styles.headerStyle);

        int dataStartRow = rowIndex;
        for (int i = 0; i < labels.size(); i++) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(labels.get(i));
            row.createCell(1).setCellValue(values.get(i));
        }

        createBarChart(sheet, title, categoryLabel, valueLabel, dataStartRow, rowIndex - 1);
        return rowIndex + 2;
    }

    private void createBarChart(Sheet sheet,
                                String title,
                                String categoryLabel,
                                String valueLabel,
                                int firstDataRow,
                                int lastDataRow) {
        if (lastDataRow < firstDataRow) {
            return;
        }
        XSSFDrawing drawing = (XSSFDrawing) sheet.createDrawingPatriarch();
        XSSFClientAnchor anchor = (XSSFClientAnchor) sheet.getWorkbook().getCreationHelper().createClientAnchor();
        anchor.setCol1(3);
        anchor.setRow1(firstDataRow);
        anchor.setCol2(10);
        anchor.setRow2(firstDataRow + 15);

        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText(title);
        chart.setTitleOverlay(false);
        chart.getOrCreateLegend().setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis bottomAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        bottomAxis.setTitle(categoryLabel);
        XDDFValueAxis leftAxis = chart.createValueAxis(AxisPosition.LEFT);
        leftAxis.setTitle(valueLabel);
        leftAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        XSSFSheet xssfSheet = (XSSFSheet) sheet;
        XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(xssfSheet, new CellRangeAddress(firstDataRow, lastDataRow, 1, 1));
        XDDFChartData data = chart.createData(ChartTypes.BAR, bottomAxis, leftAxis);
        XDDFBarChartData barData = (XDDFBarChartData) data;
        barData.setBarDirection(BarDirection.COL);
        barData.setVaryColors(true);
        barData.addSeries(XDDFDataSourcesFactory.fromStringCellRange(xssfSheet, new CellRangeAddress(firstDataRow, lastDataRow, 0, 0)), values)
                .setTitle(valueLabel, null);
        chart.plot(barData);
    }

    private void writeTableSheet(Workbook workbook, String sheetName, List<?> rows) {
        Sheet sheet = workbook.createSheet(uniqueSheetName(workbook, sanitizeSheetName(sheetName)));
        Styles styles = new Styles(workbook);

        int rowIndex = 0;
        Row titleRow = sheet.createRow(rowIndex++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(sheetName);
        titleCell.setCellStyle(styles.titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(titleRow.getRowNum(), titleRow.getRowNum(), 0, 4));

        if (rows == null || rows.isEmpty() || !(rows.get(0) instanceof Map)) {
            Row row = sheet.createRow(rowIndex);
            row.createCell(0).setCellValue("暂无数据");
            return;
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> first = (Map<String, Object>) rows.get(0);
        List<String> columns = new ArrayList<>(first.keySet());

        Row headerRow = sheet.createRow(rowIndex++);
        for (int i = 0; i < columns.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns.get(i));
            cell.setCellStyle(styles.headerStyle);
        }

        for (Object rowObj : rows) {
            @SuppressWarnings("unchecked")
            Map<String, Object> rowMap = (Map<String, Object>) rowObj;
            Row row = sheet.createRow(rowIndex++);
            for (int i = 0; i < columns.size(); i++) {
                Object value = rowMap.get(columns.get(i));
                row.createCell(i).setCellValue(value == null ? "" : String.valueOf(value));
            }
        }
    }

    private boolean skipKey(String key) {
        return "statistics".equals(key)
                || "chartData".equals(key)
                || "reportType".equals(key)
                || "startTime".equals(key)
                || "endTime".equals(key)
                || "rangeStart".equals(key)
                || "rangeEnd".equals(key)
                || "workshop".equals(key)
                || "scope".equals(key)
                || "generatedAt".equals(key)
                || "deviceId".equals(key)
                || "deviceIds".equals(key)
                || "devices".equals(key);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new LinkedHashMap<>();
    }

    private String sanitizeSheetName(String name) {
        String value = name == null ? "Sheet" : name.replaceAll("[\\\\/?*\\[\\]:]", "_");
        if (value.length() > 31) {
            return value.substring(0, 31);
        }
        return value;
    }

    private String uniqueSheetName(Workbook workbook, String baseName) {
        String name = baseName;
        int counter = 1;
        while (workbook.getSheet(name) != null) {
            String suffix = "_" + counter++;
            int maxLength = 31 - suffix.length();
            String prefix = baseName.length() > maxLength ? baseName.substring(0, maxLength) : baseName;
            name = prefix + suffix;
        }
        return name;
    }

    private static class Styles {
        private final CellStyle titleStyle;
        private final CellStyle headerStyle;
        private final CellStyle sectionStyle;

        private Styles(Workbook workbook) {
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);

            titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.LEFT);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor((short) 22);
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            sectionStyle = workbook.createCellStyle();
            sectionStyle.setFont(headerFont);
            sectionStyle.setFillForegroundColor((short) 42);
            sectionStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
    }
}
