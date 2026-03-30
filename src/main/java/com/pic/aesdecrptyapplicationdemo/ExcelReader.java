package com.pic.aesdecrptyapplicationdemo;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 讀取 encrypt_tables.xlsx 設定檔
 *
 * Excel 格式 (第一列為標題)：
 * | 表 | 欄位 | 表NoKey | 表EFF_DATE_FROM |
 * | fm | ofc_tel | fm_no | eff_date_from |
 * | fm | mobile  | fm_no | eff_date_from |
 *
 * 同一張表的多個欄位會自動合併成一個 TableColumnDef
 */
@Component
public class ExcelReader {

    private final DataFormatter dataFormatter = new DataFormatter();

    /**
     * 讀取 Excel 設定檔，同一張表的多個加密欄位合併為一筆
     *
     * @param excelPath Excel 檔案路徑
     * @return 表定義清單（已合併同表欄位）
     */
    public List<TableColumnDef> readTableDefinitions(String excelPath) throws IOException {
        // 用 LinkedHashMap 保持 Excel 中的順序，同時合併同表
        Map<String, TableColumnDef> tableMap = new LinkedHashMap<>();

        try (FileInputStream fis = new FileInputStream(excelPath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new IOException("Excel 檔案中沒有工作表");
            }

            int totalRows = 0;
            // 跳過標題列 (row 0)，從 row 1 開始
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String tableName = getCellValue(row, 0);
                String columnName = getCellValue(row, 1);
                String primaryKey = getCellValue(row, 2);   // 非必填
                String effDateFrom = getCellValue(row, 3);  // 非必填

                // 所有欄位都是非必填，遇到空資料或 null 就跳過該列
                if (tableName.isEmpty() && columnName.isEmpty()
                        && primaryKey.isEmpty() && effDateFrom.isEmpty()) {
                    continue;
                }
                // 至少要有表名和欄位名才有意義，否則跳過
                if (tableName.isEmpty() || columnName.isEmpty()) {
                    System.out.println("⚠ 第 " + (i + 1) + " 列：表名或欄位名為空，跳過");
                    continue;
                }

                totalRows++;

                // 合併 key：同一張表 + 同一個 PK + 同一個 effDateFrom
                String groupKey = tableName + "|" + primaryKey + "|" + effDateFrom;

                TableColumnDef def = tableMap.get(groupKey);
                if (def == null) {
                    def = new TableColumnDef(tableName, primaryKey, effDateFrom);
                    tableMap.put(groupKey, def);
                }
                def.addColumn(columnName);
            }

            System.out.println("📖 讀取 Excel 完成，共 " + totalRows + " 列設定，合併為 " + tableMap.size() + " 張表");
        }

        return new ArrayList<>(tableMap.values());
    }

    private String getCellValue(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return "";
        return dataFormatter.formatCellValue(cell).trim();
    }
}

