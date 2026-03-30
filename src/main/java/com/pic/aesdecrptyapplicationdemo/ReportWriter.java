package com.pic.aesdecrptyapplicationdemo;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.*;

/**
 * 解密驗證報告 Excel 寫入器
 *
 * 每張表一個 Sheet（頁籤名稱 = 表名）
 * 每個加密欄位獨立一列，固定標頭：
 * | # | no | eff_date_from | 欄位名 | 密文 | 明文 | 狀態 | 備註 |
 *
 * 資料按 no, eff_date_from 排序
 * 遇到 NULL/空值的加密欄位直接跳過不寫入
 */
@Component
public class ReportWriter {

    private Workbook workbook;
    private final Map<String, Sheet> sheets = new LinkedHashMap<>();
    private final Map<String, Integer> rowCounters = new HashMap<>();
    private final Map<String, List<String>> sheetColumns = new HashMap<>();
    private final Map<String, List<String>> sheetKeyColumns = new HashMap<>();
    private final Map<String, Integer> sheetColumnCounts = new HashMap<>();

    // 統計
    private int totalRecords = 0;
    private int totalOk = 0;
    private int totalError = 0;
    private int totalSkip = 0;

    // 樣式
    private CellStyle headerStyle;
    private CellStyle okStyle;
    private CellStyle errorStyle;
    private CellStyle skipStyle;

    public void init() {
        this.workbook = new XSSFWorkbook();
        this.sheets.clear();
        this.rowCounters.clear();
        this.sheetColumns.clear();
        this.sheetKeyColumns.clear();
        this.sheetColumnCounts.clear();
        this.totalRecords = 0;
        this.totalOk = 0;
        this.totalError = 0;
        this.totalSkip = 0;
        createStyles();
    }

    private void createStyles() {
        // 標題
        headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 11);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);

        // OK (綠)
        okStyle = workbook.createCellStyle();
        okStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        okStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // ERROR (紅)
        errorStyle = workbook.createCellStyle();
        errorStyle.setFillForegroundColor(IndexedColors.ROSE.getIndex());
        errorStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // SKIP (灰 - NULL/空值)
        skipStyle = workbook.createCellStyle();
        skipStyle.setFillForegroundColor(IndexedColors.LEMON_CHIFFON.getIndex());
        skipStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    }

    /**
     * 建立一張表的 Sheet，標頭：# | key1..keyN | 欄位名 | 密文 | 明文 | 狀態 | 備註
     *
     * @param tableName        表名（作為頁籤名稱）
     * @param keyColumns       key 欄位名清單（可為空）
     * @param encryptedColumns 加密欄位名清單（用於 Summary）
     */
    public void createTableSheet(String tableName, List<String> keyColumns, List<String> encryptedColumns) {
        // Sheet 名稱最長 31 字
        String sheetName = tableName.length() > 31 ? tableName.substring(0, 31) : tableName;
        int suffix = 1;
        String finalName = sheetName;
        while (workbook.getSheet(finalName) != null) {
            String sfx = "_" + suffix++;
            finalName = sheetName.substring(0, Math.min(sheetName.length(), 31 - sfx.length())) + sfx;
        }

        Sheet sheet = workbook.createSheet(finalName);
        Row header = sheet.createRow(0);

        int col = 0;
        createHeaderCell(header, col++, "#");
        List<String> headerKeys = new ArrayList<>();
        if (keyColumns != null) {
            for (String key : keyColumns) {
                if (key != null && !key.trim().isEmpty()) {
                    headerKeys.add(key);
                }
            }
        }
        if (headerKeys.isEmpty()) {
            createHeaderCell(header, col++, "no");
        } else {
            for (String key : headerKeys) {
                createHeaderCell(header, col++, key);
            }
        }
        createHeaderCell(header, col++, "欄位名");
        createHeaderCell(header, col++, "密文");
        createHeaderCell(header, col++, "明文");
        createHeaderCell(header, col++, "狀態");
        createHeaderCell(header, col++, "備註");

        sheets.put(tableName, sheet);
        rowCounters.put(tableName, 1);
        sheetColumns.put(tableName, encryptedColumns);
        sheetKeyColumns.put(tableName, headerKeys);
        sheetColumnCounts.put(tableName, col);
    }

    /**
     * 寫入一筆解密結果（一個加密欄位一列）
     *
     * @param tableName    表名
     * @param keyValues    key 值清單（對應 header key1..keyN）
     * @param columnName   加密欄位名
     * @param cipherText   密文
     * @param plainText    明文（解密成功時）或錯誤訊息
     * @param status       "OK" 或 "ERROR"
     * @param remark       備註
     */
    public void addRow(String tableName, List<String> keyValues,
                       String columnName, String cipherText, String plainText,
                       String status, String remark) {
        Sheet sheet = sheets.get(tableName);
        if (sheet == null) return;

        int rowNum = rowCounters.get(tableName);
        Row row = sheet.createRow(rowNum);
        rowCounters.put(tableName, rowNum + 1);

        totalRecords++;

        int col = 0;
        row.createCell(col++).setCellValue(rowNum);                              // #

        List<String> headerKeys = sheetKeyColumns.get(tableName);
        if (headerKeys == null || headerKeys.isEmpty()) {
            // 無 key 定義時維持一個保底欄位，避免破壞既有報告格式
            String fallbackValue = (keyValues != null && !keyValues.isEmpty()) ? keyValues.get(0) : "";
            row.createCell(col++).setCellValue(fallbackValue != null ? fallbackValue : "");
        } else {
            for (int i = 0; i < headerKeys.size(); i++) {
                String value = (keyValues != null && i < keyValues.size() && keyValues.get(i) != null)
                        ? keyValues.get(i)
                        : "";
                row.createCell(col++).setCellValue(value);
            }
        }

        row.createCell(col++).setCellValue(columnName);                          // 欄位名
        // 密文可能很長，截斷顯示
        String cipherDisplay = (cipherText != null && cipherText.length() > 100)
                ? cipherText.substring(0, 100) + "..." : (cipherText != null ? cipherText : "");
        row.createCell(col++).setCellValue(cipherDisplay);                       // 密文
        row.createCell(col++).setCellValue(plainText != null ? plainText : "");  // 明文

        // 狀態（帶顏色）
        Cell statusCell = row.createCell(col++);
        statusCell.setCellValue(status);
        if ("OK".equals(status)) {
            statusCell.setCellStyle(okStyle);
            totalOk++;
        } else if ("ERROR".equals(status)) {
            statusCell.setCellStyle(errorStyle);
            totalError++;
        } else if ("SKIP".equals(status)) {
            statusCell.setCellStyle(skipStyle);
            totalSkip++;
        }

        row.createCell(col).setCellValue(remark != null ? remark : "");          // 備註
    }

    // 相容舊介面（pk + effDate）
    public void addRow(String tableName, String pkValue, String effDateValue,
                       String columnName, String cipherText, String plainText,
                       String status, String remark) {
        List<String> keys = new ArrayList<>();
        if (pkValue != null && !pkValue.isEmpty()) {
            keys.add(pkValue);
        }
        if (effDateValue != null && !effDateValue.isEmpty()) {
            keys.add(effDateValue);
        }
        addRow(tableName, keys, columnName, cipherText, plainText, status, remark);
    }

    /**
     * 寫入 Summary Sheet
     */
    public void writeSummary() {
        Sheet summary = workbook.createSheet("Summary");
        int rowNum = 0;

        Row titleRow = summary.createRow(rowNum++);
        createHeaderCell(titleRow, 0, "解密驗證報告總結");
        rowNum++;

        Row h = summary.createRow(rowNum++);
        createHeaderCell(h, 0, "項目");
        createHeaderCell(h, 1, "筆數");

        addSummaryRow(summary, rowNum++, "解密欄位總筆數", totalRecords);
        addSummaryRow(summary, rowNum++, "解密成功 (OK)", totalOk);
        addSummaryRow(summary, rowNum++, "解密錯誤 (ERROR)", totalError);
        addSummaryRow(summary, rowNum++, "空值跳過 (SKIP)", totalSkip);

        rowNum += 2;
        Row sheetHeader = summary.createRow(rowNum++);
        createHeaderCell(sheetHeader, 0, "表名");
        createHeaderCell(sheetHeader, 1, "寫入筆數");
        createHeaderCell(sheetHeader, 2, "加密欄位");
        for (Map.Entry<String, Integer> entry : rowCounters.entrySet()) {
            Row r = summary.createRow(rowNum++);
            r.createCell(0).setCellValue(entry.getKey());
            r.createCell(1).setCellValue(entry.getValue() - 1);
            List<String> cols = sheetColumns.get(entry.getKey());
            r.createCell(2).setCellValue(cols != null ? String.join(", ", cols) : "");
        }

        summary.autoSizeColumn(0);
        summary.autoSizeColumn(1);
        summary.autoSizeColumn(2);
    }

    /**
     * 儲存報告
     */
    public void save(String filePath) throws IOException {
        for (Map.Entry<String, Sheet> entry : sheets.entrySet()) {
            int columnCount = sheetColumnCounts.getOrDefault(entry.getKey(), 8);
            for (int i = 0; i < columnCount; i++) {
                try {
                    entry.getValue().autoSizeColumn(i);
                } catch (Exception ignored) {
                }
            }
        }

        writeSummary();

        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            workbook.write(fos);
        }
        System.out.println("📊 報告已儲存: " + filePath);
    }

    public void close() {
        if (workbook != null) {
            try {
                workbook.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void createHeaderCell(Row row, int col, String value) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(headerStyle);
    }

    private void addSummaryRow(Sheet sheet, int rowNum, String label, int count) {
        Row row = sheet.createRow(rowNum);
        row.createCell(0).setCellValue(label);
        row.createCell(1).setCellValue(count);
    }
}

