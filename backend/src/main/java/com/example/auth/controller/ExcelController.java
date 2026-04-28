package com.example.auth.controller;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

/**
 * Excel处理控制器
 * Sheet1格式（第2行表头）：A=序号, B=姓名, C=身份证号码, D=账号, E=金额, F=项目编号, H=项目名称
 * 输出：每人生成一张征地款领取通知书，按姓名+账号分组
 */
@RestController
@RequestMapping("/api/excel")
public class ExcelController {

    // 备注内容最少占5行
    private static final int MIN_DETAIL_ROWS = 5;

    @PostMapping("/upload")
    public ResponseEntity<Resource> uploadAndProcessExcel(@RequestParam("file") MultipartFile file) throws IOException {
        Workbook inputWorkbook = WorkbookFactory.create(file.getInputStream());
        Sheet sheet1 = inputWorkbook.getSheetAt(0);

        // 项目名称取自Sheet1第3行H列（H3，索引2行7列）
        String projectName = "桂中治旱一期项目";
        Row projectRow = sheet1.getRow(2);
        if (projectRow != null) {
            Cell projectCell = projectRow.getCell(7);
            if (projectCell != null) {
                String h3Value = getCellStringValue(projectCell).trim();
                if (!h3Value.isEmpty()) {
                    projectName = h3Value;
                }
            }
        }

        // 第2行是表头（索引1）
        Row headerRow = sheet1.getRow(1);
        if (headerRow == null) {
            inputWorkbook.close();
            throw new RuntimeException("Excel格式错误：未找到表头行（第2行）");
        }

        // 读取数据行（从第3行开始，索引2），跳过合计行
        List<Map<String, Object>> dataList = new ArrayList<>();
        for (int i = 2; i <= sheet1.getLastRowNum(); i++) {
            Row row = sheet1.getRow(i);
            if (row == null) continue;

            // 判断是否是合计行（A列为"合计"）
            Cell firstCell = row.getCell(0);
            String firstVal = getCellStringValue(firstCell);
            if ("合计".equals(firstVal.trim())) continue;

            // 读取A~F列
            Object name    = getCellValue(row.getCell(1)); // B: 姓名
            Object account = getCellValue(row.getCell(3)); // D: 账号
            Object amount  = getCellValue(row.getCell(4)); // E: 金额
            Object projNo  = getCellValue(row.getCell(5)); // F: 项目编号

            // 跳过姓名为空的行
            if (name == null || name.toString().trim().isEmpty()) continue;

            Map<String, Object> rowData = new LinkedHashMap<>();
            rowData.put("name",    name);
            rowData.put("account", account);
            rowData.put("amount",  amount);
            rowData.put("projNo",  projNo);
            dataList.add(rowData);
        }

        inputWorkbook.close();

        // 按姓名+账号分组
        Map<String, List<Map<String, Object>>> groupMap = new LinkedHashMap<>();
        for (Map<String, Object> row : dataList) {
            String key = row.get("name") + "_" + row.get("account");
            groupMap.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        // 生成输出Excel
        XSSFWorkbook outputWorkbook = new XSSFWorkbook();
        XSSFSheet sheet3 = outputWorkbook.createSheet("Sheet3");

        int currentRow = 0;

        // 遍历每个分组（每人），每人一张通知书
        for (Map.Entry<String, List<Map<String, Object>>> entry : groupMap.entrySet()) {
            List<Map<String, Object>> records = entry.getValue();
            String personName = records.get(0).get("name").toString();
            String bankAccount = records.get(0).get("account") != null ? records.get(0).get("account").toString() : "";

            // 计算该人总金额
            double total = 0;
            for (Map<String, Object> r : records) {
                if (r.get("amount") instanceof Number) {
                    total += ((Number) r.get("amount")).doubleValue();
                }
            }

            // 写入一张通知书
            int rowsWritten = writeNoticeSheet(outputWorkbook, sheet3, currentRow, projectName,
                    personName, bankAccount, records, total);

            currentRow += rowsWritten + 3; // +3行空行间隔
        }

        // 按截图比例设置固定列宽
        sheet3.setColumnWidth(0, 8 * 256);   // A: 序号
        sheet3.setColumnWidth(1, 5 * 256);   // B
        sheet3.setColumnWidth(2, 5 * 256);   // C
        sheet3.setColumnWidth(3, 5 * 256);   // D
        sheet3.setColumnWidth(4, 5 * 256);   // E
        sheet3.setColumnWidth(5, 5 * 256);   // F
        sheet3.setColumnWidth(6, 8 * 256);   // G: 金额
        sheet3.setColumnWidth(7, 8 * 256);   // H
        sheet3.setColumnWidth(8, 38 * 256);  // I: 备注

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputWorkbook.write(outputStream);
        outputWorkbook.close();

        ByteArrayResource resource = new ByteArrayResource(outputStream.toByteArray());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=merged.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    /**
     * 写入一张通知书，返回实际占用的行数
     * 行布局（动态行数）：
     *   行0: 标题"征地款领取通知书" (A~I合并)
     *   行1: 项目名称 (A~B合并="项目名称：", C~I合并=项目名)
     *   行2: 姓名 (A="姓名：", B~I合并=姓名)
     *   行3: 表头 (A=序号, B~F合并=编号, G~H合并=金额, I=备注)
     *   行4~行(4+detailRows-1): 数据行（最少5行，超出自动拓展）
     *   行(4+detailRows): 合计 (B~F合并="合计：", G~H合并=合计金额)
     *   行(4+detailRows+1): 汇总说明 (A~I合并="以上征地款 共X笔,金额X.XX 元已存入您账户 账号")
     */
    private int writeNoticeSheet(XSSFWorkbook wb, XSSFSheet sheet, int startRow,
                                  String projectName, String name, String bankAccount,
                                  List<Map<String, Object>> records, double total) {

        // 数据行数 = max(实际记录数, 最少5行)
        int detailRows = Math.max(records.size(), MIN_DETAIL_ROWS);
        int totalRows = 4 + detailRows + 2; // 标题1 + 项目名1 + 姓名1 + 表头1 + 数据行 + 合计1 + 汇总1

        // ===== 样式（仅标题加粗）=====
        CellStyle titleStyle = createStyle(wb, true, 14, HorizontalAlignment.CENTER, true);
        CellStyle labelStyle = createStyle(wb, false, 11, HorizontalAlignment.LEFT, true);
        CellStyle headerStyle = createStyle(wb, false, 11, HorizontalAlignment.CENTER, true);
        CellStyle dataStyle = createStyle(wb, false, 11, HorizontalAlignment.CENTER, true);
        CellStyle amountStyle = createStyle(wb, false, 11, HorizontalAlignment.RIGHT, true);
        CellStyle summaryStyle = createStyle(wb, false, 11, HorizontalAlignment.LEFT, true);

        // ===== 第1行：标题 =====
        Row row0 = getOrCreateRow(sheet, startRow);
        row0.setHeightInPoints(28);
        fillRowBorder(row0, dataStyle, 9);
        Cell titleCell = row0.getCell(0);
        titleCell.setCellValue("征地款领取通知书");
        titleCell.setCellStyle(titleStyle);
        mergeRegion(sheet, startRow, startRow, 0, 8);

        // ===== 第2行：项目名称 =====
        Row row1 = getOrCreateRow(sheet, startRow + 1);
        row1.setHeightInPoints(22);
        fillRowBorder(row1, dataStyle, 9);
        Cell r1a = row1.getCell(0);
        r1a.setCellValue("项目名称：");
        r1a.setCellStyle(labelStyle);
        mergeRegion(sheet, startRow + 1, startRow + 1, 0, 1);
        Cell r1b = row1.getCell(2);
        r1b.setCellValue(projectName);
        r1b.setCellStyle(labelStyle);
        mergeRegion(sheet, startRow + 1, startRow + 1, 2, 8);

        // ===== 第3行：姓名（A列="姓名："，B~I合并=姓名值）=====
        Row row2 = getOrCreateRow(sheet, startRow + 2);
        row2.setHeightInPoints(22);
        fillRowBorder(row2, dataStyle, 9);
        Cell r2a = row2.getCell(0);
        r2a.setCellValue("姓名：");
        r2a.setCellStyle(labelStyle);
        Cell r2b = row2.getCell(1);
        r2b.setCellValue(name);
        r2b.setCellStyle(labelStyle);
        mergeRegion(sheet, startRow + 2, startRow + 2, 1, 8);

        // ===== 第4行：表头 =====
        Row row3 = getOrCreateRow(sheet, startRow + 3);
        row3.setHeightInPoints(22);
        fillRowBorder(row3, dataStyle, 9);
        Cell h0 = row3.getCell(0);
        h0.setCellValue("序号");
        h0.setCellStyle(headerStyle);
        Cell h1 = row3.getCell(1);
        h1.setCellValue("编号");
        h1.setCellStyle(headerStyle);
        mergeRegion(sheet, startRow + 3, startRow + 3, 1, 5);
        Cell h6 = row3.getCell(6);
        h6.setCellValue("金额");
        h6.setCellStyle(headerStyle);
        mergeRegion(sheet, startRow + 3, startRow + 3, 6, 7);
        Cell h8 = row3.getCell(8);
        h8.setCellValue("备注");
        h8.setCellStyle(headerStyle);

        // ===== 数据行（第5行起，序号重新从1开始）=====
        for (int i = 0; i < detailRows; i++) {
            Row dataRow = getOrCreateRow(sheet, startRow + 4 + i);
            dataRow.setHeightInPoints(20);
            fillRowBorder(dataRow, dataStyle, 9);

            if (i < records.size()) {
                Map<String, Object> rec = records.get(i);

                // A: 序号（重新从1开始排列）
                Cell dA = dataRow.getCell(0);
                dA.setCellValue(i + 1);
                dA.setCellStyle(dataStyle);

                // B~F 合并：编号
                Cell dB = dataRow.getCell(1);
                dB.setCellValue(rec.get("projNo") != null ? rec.get("projNo").toString() : "");
                dB.setCellStyle(dataStyle);
                mergeRegion(sheet, startRow + 4 + i, startRow + 4 + i, 1, 5);

                // G~H 合并：金额
                Cell dG = dataRow.getCell(6);
                Object amount = rec.get("amount");
                if (amount instanceof Number) {
                    dG.setCellValue(((Number) amount).doubleValue());
                    dG.setCellStyle(amountStyle);
                } else {
                    dG.setCellValue(amount != null ? amount.toString() : "");
                    dG.setCellStyle(amountStyle);
                }
                mergeRegion(sheet, startRow + 4 + i, startRow + 4 + i, 6, 7);
            } else {
                mergeRegion(sheet, startRow + 4 + i, startRow + 4 + i, 1, 5);
                mergeRegion(sheet, startRow + 4 + i, startRow + 4 + i, 6, 7);
            }
        }

        // ===== 备注列（I列）跨所有数据行合并 =====
        int dataStartRow = startRow + 4;
        int dataEndRow = startRow + 4 + detailRows - 1;
        Cell remarkCell = sheet.getRow(dataStartRow).getCell(8);
        remarkCell.setCellValue("请您本人持入账通知书、银行卡（折）和身份证到来宾农商行凤凰支行办理支取手续。");
        remarkCell.setCellStyle(summaryStyle);
        if (detailRows > 1) {
            mergeRegion(sheet, dataStartRow, dataEndRow, 8, 8);
        }

        // ===== 合计行 =====
        int sumRowIndex = startRow + 4 + detailRows;
        Row rowSum = getOrCreateRow(sheet, sumRowIndex);
        rowSum.setHeightInPoints(22);
        fillRowBorder(rowSum, dataStyle, 9);
        Cell sumLabel = rowSum.getCell(1);
        sumLabel.setCellValue("合计：");
        sumLabel.setCellStyle(headerStyle);
        mergeRegion(sheet, sumRowIndex, sumRowIndex, 1, 5);
        Cell sumVal = rowSum.getCell(6);
        sumVal.setCellValue(total);
        sumVal.setCellStyle(amountStyle);
        mergeRegion(sheet, sumRowIndex, sumRowIndex, 6, 7);

        // ===== 汇总说明行 =====
        int summaryRowIndex = sumRowIndex + 1;
        Row rowSummary = getOrCreateRow(sheet, summaryRowIndex);
        rowSummary.setHeightInPoints(22);
        fillRowBorder(rowSummary, dataStyle, 9);
        String summary = String.format("以上征地款  共 %d 笔,金额 %.2f 元已存入您账户  %s",
                records.size(), total, bankAccount);
        Cell sumRow = rowSummary.getCell(0);
        sumRow.setCellValue(summary);
        sumRow.setCellStyle(summaryStyle);
        mergeRegion(sheet, summaryRowIndex, summaryRowIndex, 0, 8);

        return totalRows;
    }

    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> previewExcel(@RequestParam("file") MultipartFile file) throws IOException {
        Workbook inputWorkbook = WorkbookFactory.create(file.getInputStream());
        Sheet sheet1 = inputWorkbook.getSheetAt(0);

        List<String> headers = Arrays.asList("序号", "姓名", "身份证号码", "账号", "金额", "项目编号");

        List<Map<String, Object>> dataList = new ArrayList<>();
        for (int i = 2; i <= sheet1.getLastRowNum(); i++) {
            Row row = sheet1.getRow(i);
            if (row == null) continue;

            Cell firstCell = row.getCell(0);
            String firstVal = getCellStringValue(firstCell);
            if ("合计".equals(firstVal.trim())) continue;

            Object name = getCellValue(row.getCell(1));
            if (name == null || name.toString().trim().isEmpty()) continue;

            Map<String, Object> rowData = new LinkedHashMap<>();
            rowData.put("序号",      getCellValue(row.getCell(0)));
            rowData.put("姓名",      name);
            rowData.put("身份证号码", getCellValue(row.getCell(2)));
            rowData.put("账号",      getCellValue(row.getCell(3)));
            rowData.put("金额",      getCellValue(row.getCell(4)));
            rowData.put("项目编号",  getCellValue(row.getCell(5)));
            dataList.add(rowData);
        }

        inputWorkbook.close();

        Map<String, Object> result = new HashMap<>();
        result.put("headers", headers);
        result.put("data", dataList);
        result.put("total", dataList.size());
        return ResponseEntity.ok(result);
    }

    // ===== 工具方法 =====

    private Row getOrCreateRow(Sheet sheet, int rowNum) {
        Row row = sheet.getRow(rowNum);
        if (row == null) row = sheet.createRow(rowNum);
        return row;
    }

    private void fillRowBorder(Row row, CellStyle style, int colCount) {
        for (int i = 0; i < colCount; i++) {
            Cell cell = row.getCell(i);
            if (cell == null) {
                cell = row.createCell(i);
                cell.setCellStyle(style);
            }
        }
    }

    private void mergeRegion(Sheet sheet, int firstRow, int lastRow, int firstCol, int lastCol) {
        if (firstRow == lastRow && firstCol == lastCol) return;
        try {
            sheet.addMergedRegion(new CellRangeAddress(firstRow, lastRow, firstCol, lastCol));
        } catch (Exception ignored) {}
    }

    private CellStyle createStyle(XSSFWorkbook wb, boolean bold, int fontSize,
                                   HorizontalAlignment align, boolean border) {
        XSSFCellStyle style = wb.createCellStyle();
        XSSFFont font = wb.createFont();
        font.setBold(bold);
        font.setFontHeightInPoints((short) fontSize);
        style.setFont(font);
        style.setAlignment(align);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        if (border) {
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
        }
        return style;
    }

    private Object getCellValue(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING:  return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) return cell.getDateCellValue().toString();
                double v = cell.getNumericCellValue();
                return (v == Math.floor(v)) ? (long) v : v;
            case BOOLEAN: return cell.getBooleanCellValue();
            case FORMULA: return cell.getCellFormula();
            case BLANK:   return null;
            default:      return null;
        }
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:  return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) return cell.getDateCellValue().toString();
                double v = cell.getNumericCellValue();
                return (v == Math.floor(v)) ? String.valueOf((long) v) : String.valueOf(v);
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA: return cell.getCellFormula();
            default:      return "";
        }
    }
}
