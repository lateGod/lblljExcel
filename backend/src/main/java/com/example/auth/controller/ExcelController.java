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
 * Sheet1格式（第2行表头）：A=序号, B=姓名, C=身份证号码, D=账号, E=金额, F=项目编号, G=项目, H=支行
 * 输出：每人生成一张征地款领取通知书，按姓名+账号分组
 */
@RestController
@RequestMapping("/api/excel")
public class ExcelController {

    // 备注内容最少占5行
    private static final int MIN_DETAIL_ROWS = 5;

    @PostMapping("/upload")
    public ResponseEntity<Resource> uploadAndProcessExcel(@RequestParam("file") MultipartFile file) throws IOException {
        List<Map<String, Object>> dataList;

        try (Workbook inputWorkbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet1 = inputWorkbook.getSheetAt(0);

            // 第2行是表头（索引1）
            Row headerRow = sheet1.getRow(1);
            if (headerRow == null) {
                throw new RuntimeException("Excel格式错误：未找到表头行（第2行）");
            }

            // 读取数据行（从第3行开始，索引2），跳过合计行
            dataList = new ArrayList<>();
            for (int i = 2; i <= sheet1.getLastRowNum(); i++) {
                Row row = sheet1.getRow(i);
                if (row == null) continue;

                // 判断是否是合计行（A列为"合计"）
                Cell firstCell = row.getCell(0);
                String firstVal = getCellStringValue(firstCell);
                if ("合计".equals(firstVal.trim())) continue;

                // 读取A~H列
                Object name    = getCellValue(row.getCell(1)); // B: 姓名
                Object account = getCellValue(row.getCell(3)); // D: 账号
                Object amount  = getCellValue(row.getCell(4)); // E: 金额
                Object projNo  = getCellValue(row.getCell(5)); // F: 项目编号
                Object project = getCellValueWithMerge(sheet1, i, 6); // G: 项目（支持合并单元格）
                Object branch  = getCellValueWithMerge(sheet1, i, 7); // H: 支行（支持合并单元格）

                // 跳过姓名为空的行
                if (name == null || name.toString().trim().isEmpty()) continue;

                Map<String, Object> rowData = new LinkedHashMap<>();
                rowData.put("name",    name);
                rowData.put("account", account);
                rowData.put("amount",  amount);
                rowData.put("projNo",  projNo);
                rowData.put("project", project);
                rowData.put("branch",  branch);
                dataList.add(rowData);
            }
        }

        // 校验：相同姓名的支行至少填写一个，且同名所有记录支行必须一致
        Map<String, String> nameBranchMap = new LinkedHashMap<>();
        Set<String> allNames = new LinkedHashSet<>();

        for (Map<String, Object> row : dataList) {
            String rowName = row.get("name").toString();
            allNames.add(rowName);

            String rowBranch = row.get("branch") != null ? row.get("branch").toString().trim() : "";
            if (!rowBranch.isEmpty()) {
                String existing = nameBranchMap.get(rowName);
                if (existing == null) {
                    nameBranchMap.put(rowName, rowBranch);
                } else if (!existing.equals(rowBranch)) {
                    throw new RuntimeException("[" + rowName + "] 对应了多个不同的支行（\"" + rowBranch + "\" ≠ \"" + existing + "\"），请检查后重试");
                }
            }
        }

        // 检查每个姓名是否至少填写了一个支行
        for (String name : allNames) {
            if (!nameBranchMap.containsKey(name)) {
                throw new RuntimeException("[" + name + "] 的支行至少需要填写一个，请填写后再试");
            }
        }

        // 对没有填写支行的行，自动填入该姓名的支行
        for (Map<String, Object> row : dataList) {
            String rowBranch = row.get("branch") != null ? row.get("branch").toString().trim() : "";
            if (rowBranch.isEmpty()) {
                row.put("branch", nameBranchMap.get(row.get("name").toString()));
            }
        }

        // 校验：至少填写一个项目名称，个人优先（个人填了以个人为准，个人没填按全局默认）
        Map<String, String> nameProjectMap = new LinkedHashMap<>();
        Set<String> allProjectValues = new LinkedHashSet<>();

        for (Map<String, Object> row : dataList) {
            String rowName = row.get("name").toString();
            String rowProject = row.get("project") != null ? row.get("project").toString().trim() : "";
            if (!rowProject.isEmpty()) {
                allProjectValues.add(rowProject);
                String existing = nameProjectMap.get(rowName);
                if (existing == null) {
                    nameProjectMap.put(rowName, rowProject);
                } else if (!existing.equals(rowProject)) {
                    throw new RuntimeException("[" + rowName + "] 的多条记录项目名称不一致（\"" + rowProject + "\" ≠ \"" + existing + "\"），请检查后重试");
                }
            }
        }

        // 至少填写一个项目名称
        if (allProjectValues.isEmpty()) {
            throw new RuntimeException("所有记录的项目名称都未填写，至少需要填写一个");
        }

        // 只有一种项目名称 → 作为全局默认；多种则不设默认（必须各自填写）
        String defaultProject = (allProjectValues.size() == 1) ? allProjectValues.iterator().next() : null;

        // 对没填写项目的行自动补填：个人优先 > 全局默认
        for (Map<String, Object> row : dataList) {
            String rowProject = row.get("project") != null ? row.get("project").toString().trim() : "";
            if (rowProject.isEmpty()) {
                String name = row.get("name").toString();
                String personalProject = nameProjectMap.get(name);
                if (personalProject != null) {
                    row.put("project", personalProject);
                } else if (defaultProject != null) {
                    row.put("project", defaultProject);
                } else {
                    throw new RuntimeException("[" + name + "] 的项目名称未填写，且存在多个不同的项目名称，请明确填写后再试");
                }
            }
        }

        // 按姓名+账号分组
        Map<String, List<Map<String, Object>>> groupMap = new LinkedHashMap<>();
        for (Map<String, Object> row : dataList) {
            String key = row.get("name") + "_" + row.get("account");
            groupMap.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        // 生成输出Excel，每人独立一个sheet页
        XSSFWorkbook outputWorkbook = new XSSFWorkbook();

        // 无有效数据时创建空sheet防止写入报错
        if (groupMap.isEmpty()) {
            outputWorkbook.createSheet("无数据");
        }

        // 遍历每个分组（每人），每人一张通知书
        for (Map.Entry<String, List<Map<String, Object>>> entry : groupMap.entrySet()) {
            List<Map<String, Object>> records = entry.getValue();
            String personName = records.get(0).get("name").toString();
            String bankAccount = records.get(0).get("account") != null ? records.get(0).get("account").toString() : "";
            String personProject = records.get(0).get("project") != null ? records.get(0).get("project").toString() : "";
            String personBranch = records.get(0).get("branch") != null ? records.get(0).get("branch").toString() : "";

            // 同一人所有记录的项目名称必须一致
            for (Map<String, Object> r : records) {
                String rp = r.get("project") != null ? r.get("project").toString() : "";
                if (!personProject.equals(rp)) {
                    throw new RuntimeException("[" + personName + "] 的多条记录项目名称不一致（\"" + rp + "\" ≠ \"" + personProject + "\"），请检查后重试");
                }
            }

            // 计算该人总金额
            double total = 0;
            for (Map<String, Object> r : records) {
                if (r.get("amount") instanceof Number) {
                    total += ((Number) r.get("amount")).doubleValue();
                }
            }

            // 每人独立一个sheet，sheet名用姓名（处理重名和非法字符）
            String sheetName = sanitizeSheetName(personName);
            if (outputWorkbook.getSheet(sheetName) != null) {
                int counter = 1;
                String baseName = sheetName.length() > 28 ? sheetName.substring(0, 28) : sheetName;
                sheetName = baseName + "_" + counter;
                while (outputWorkbook.getSheet(sheetName) != null) {
                    counter++;
                    sheetName = baseName + "_" + counter;
                }
            }

            XSSFSheet personSheet = outputWorkbook.createSheet(sheetName);
            setColumnWidth(personSheet);

            // 写入一张通知书
            writeNoticeSheet(outputWorkbook, personSheet, 0, personProject,
                    personName, bankAccount, personBranch, records, total);
        }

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
    private void writeNoticeSheet(XSSFWorkbook wb, XSSFSheet sheet, int startRow,
                                  String projectName, String name, String bankAccount,
                                  String branch, List<Map<String, Object>> records, double total) {

        // 数据行数 = max(实际记录数, 最少5行)
        int detailRows = Math.max(records.size(), MIN_DETAIL_ROWS);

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
        remarkCell.setCellValue("请您本人持入账通知书、银行卡（折）和身份证到来宾农商行"
                + (branch != null && !branch.trim().isEmpty() ? branch : "（未知支行）")
                + "办理支取手续。");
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
    }

    @ExceptionHandler({RuntimeException.class, IOException.class})
    public ResponseEntity<Map<String, Object>> handleException(Exception ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("error", ex.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> previewExcel(@RequestParam("file") MultipartFile file) throws IOException {
        Workbook inputWorkbook = WorkbookFactory.create(file.getInputStream());
        Sheet sheet1 = inputWorkbook.getSheetAt(0);

        List<String> headers = Arrays.asList("序号", "姓名", "身份证号码", "账号", "金额", "项目编号", "项目", "支行");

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
            rowData.put("项目",      getCellValueWithMerge(sheet1, i, 6));
            rowData.put("支行",      getCellValueWithMerge(sheet1, i, 7));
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

    /**
     * 设置sheet列宽
     */
    private void setColumnWidth(XSSFSheet sheet) {
        sheet.setColumnWidth(0, 8 * 256);   // A: 序号
        sheet.setColumnWidth(1, 5 * 256);   // B
        sheet.setColumnWidth(2, 5 * 256);   // C
        sheet.setColumnWidth(3, 5 * 256);   // D
        sheet.setColumnWidth(4, 5 * 256);   // E
        sheet.setColumnWidth(5, 5 * 256);   // F
        sheet.setColumnWidth(6, 8 * 256);   // G: 金额
        sheet.setColumnWidth(7, 8 * 256);   // H
        sheet.setColumnWidth(8, 38 * 256);  // I: 备注
    }

    /**
     * 清理sheet名称（Excel限制：最多31字符，不能包含\ / ? * [ ] :）
     */
    private String sanitizeSheetName(String name) {
        String sanitized = name.replaceAll("[\\\\/*?:\\[\\]]", "_");
        if (sanitized.length() > 31) {
            sanitized = sanitized.substring(0, 31);
        }
        return sanitized;
    }

    /**
     * 读取单元格值（支持合并单元格）。
     * 若当前单元格在合并区域内但不是首单元格，则返回合并区域首单元格的值。
     */
    private Object getCellValueWithMerge(Sheet sheet, int rowNum, int colNum) {
        Row row = sheet.getRow(rowNum);
        Cell cell = row != null ? row.getCell(colNum) : null;

        // 直接有值则返回
        if (cell != null) {
            Object val = getCellValue(cell);
            if (val != null && !val.toString().trim().isEmpty()) {
                return val;
            }
        }

        // 检查是否在合并区域内，若是则取首单元格的值
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.isInRange(rowNum, colNum)) {
                Row firstRow = sheet.getRow(region.getFirstRow());
                if (firstRow != null) {
                    Cell firstCell = firstRow.getCell(region.getFirstColumn());
                    return getCellValue(firstCell);
                }
            }
        }

        return getCellValue(cell);
    }
}
