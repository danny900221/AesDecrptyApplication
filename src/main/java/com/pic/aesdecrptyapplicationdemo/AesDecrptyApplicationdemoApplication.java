package com.pic.aesdecrptyapplicationdemo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.crypto.SecretKey;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AES 解密驗證程式
 *
 * 功能：
 * 1. 讀取 encrypt_tables.xlsx 取得「表名、加密欄位、PK」
 * 2. 用單一金鑰將 DB 中密文解密為明文
 * 3. 產出 Excel 報告，方便人工比對 batch 舊解密的 log 紀錄
 *
 * 報告格式（每張表一個 Sheet 頁籤）：
 * | # | no | eff_date_from | 欄位名 | 密文 | 明文 | 狀態 | 備註 |
 *
 * 每個加密欄位獨立一列，ORDER BY no, eff_date_from
 * 遇到 NULL/空值 → 跳過不寫入
 */
@SpringBootApplication
public class AesDecrptyApplicationdemoApplication implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CryptoConfig cryptoConfig;

    @Autowired
    private SecretKey aesKey;

    @Autowired
    private ExcelReader excelReader;

    @Autowired
    private ReportWriter reportWriter;

    private PrintWriter logWriter;

    private static final DateTimeFormatter TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");
    private static final DateTimeFormatter LOG_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    public static void main(String[] args) {
        SpringApplication.run(AesDecrptyApplicationdemoApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);

        // 1. 解析 CSV 路徑
        String csvPath = parseCsvPath(args);

        // 2. 讀取 CSV（僅一表）
        List<TableColumnDef> definitions = readTableDefinitionsFromCsv(csvPath);
        if (definitions.isEmpty()) {
            System.out.println("❌ CSV 無表定義，請確認格式");
            return;
        }
        TableColumnDef def = definitions.get(0);
        String tableName = def.getTableName();

        // 3. 建立輸出目錄
        new File("logs").mkdirs();
        new File("report").mkdirs();
        String logFileName = String.format("logs/verify_%s_%s.log", tableName, timestamp);
        logWriter = new PrintWriter(new FileWriter(logFileName), true);

        log("============================================");
        log("  AES 解密驗證程式啟動");
        log("  時間: " + LocalDateTime.now().format(LOG_TIME_FMT));
        log("  CSV: " + csvPath);
        log("  表: " + tableName);
        log("============================================");

        // 4. 初始化報告 & 解密器
        reportWriter.init();
        String reportFileName = String.format("report/verify_%s_%s.xlsx", tableName, timestamp);
        AesGcmDecryptor decryptor = new AesGcmDecryptor(
                aesKey,
                cryptoConfig.getTransformation(),
                cryptoConfig.getIvLength(),
                cryptoConfig.getGcmTagLength()
        );

        try {
            log("  欄位: " + def.getEncryptedColumns()
                    + (def.hasPrimaryKey() ? "  PK: " + def.getPrimaryKey() : "")
                    + (def.hasEffDateFrom() ? "  EFF_DATE: " + def.getEffDateFrom() : ""));
            log("");
            log("▶ 處理表: " + tableName);
            processTable(def, decryptor);
            reportWriter.save(reportFileName);
            log("");
            log("============================================");
            log("  驗證完成！");
            log("  報告檔案: " + reportFileName);
            log("  Log 檔案: " + logFileName);
            log("============================================");
        } catch (Exception e) {
            log("❌ 嚴重錯誤: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            reportWriter.close();
            if (logWriter != null) logWriter.close();
        }
    }

    /**
     * 處理一張表，查詢 DB → 逐筆解密 → 寫入 Excel
     */
    private void processTable(TableColumnDef def, AesGcmDecryptor decryptor) {
        String tableName = def.getTableName();
        List<String> keyColumns = def.getKeyColumns();   // 支援多 key 欄位
        List<String> encryptedColumns = def.getEncryptedColumns();

        // 建立該表的 Excel Sheet（新版 3 參數 API）
        reportWriter.createTableSheet(tableName, keyColumns, encryptedColumns);

        // 組 SQL（表名、欄位名加雙引號，避免保留字衝突如 user）
        StringBuilder sql = new StringBuilder("SELECT ");
        boolean firstCol = true;
        for (String key : keyColumns) {
            if (!firstCol) sql.append(", ");
            sql.append(quote(key));
            firstCol = false;
        }
        for (String col : encryptedColumns) {
            if (!firstCol) sql.append(", ");
            sql.append(quote(col));
            firstCol = false;
        }
        sql.append(" FROM ").append(quote(tableName));

        // ORDER BY 所有 key 欄位
        if (!keyColumns.isEmpty()) {
            sql.append(" ORDER BY ");
            for (int k = 0; k < keyColumns.size(); k++) {
                if (k > 0) sql.append(", ");
                sql.append(quote(keyColumns.get(k)));
            }
        }

        String query = sql.toString();
        writeLog("SQL: " + query);

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(query);
            log("  查詢到 " + rows.size() + " 筆 DB 資料");
            writeLog("  共 " + rows.size() + " 筆");

            int okCount = 0, errorCount = 0, skipCount = 0;

            for (int i = 0; i < rows.size(); i++) {
                Map<String, Object> dbRow = rows.get(i);

                // 取出所有 key 值（List 順序對應 keyColumns）
                List<String> keyValues = new ArrayList<>();
                for (String key : keyColumns) {
                    Object obj = getValueIgnoreCase(dbRow, key);
                    keyValues.add(obj != null ? obj.toString() : "");
                }

                // 逐欄位解密，每個欄位獨立寫一列
                for (String encCol : encryptedColumns) {
                    Object cipherObj = getValueIgnoreCase(dbRow, encCol);
                    String cipherText = cipherObj != null ? cipherObj.toString() : null;

                    // NULL 或空值 → 不解密，但仍寫入 Excel（確保筆數與 DB 一致）
                    if (cipherText == null || cipherText.trim().isEmpty()) {
                        reportWriter.addRow(tableName, keyValues,
                                encCol, "", "", "SKIP", "欄位為NULL或空值");
                        skipCount++;
                        continue;
                    }

                    // 解密
                    try {
                        String plaintext = decryptor.decrypt(cipherText);
                        reportWriter.addRow(tableName, keyValues,
                                encCol, cipherText, plaintext, "OK", "");
                        okCount++;
                    } catch (AesGcmDecryptor.DecryptException e) {
                        reportWriter.addRow(tableName, keyValues,
                                encCol, cipherText, "", "ERROR", e.getMessage());
                        errorCount++;
                        writeLog(String.format("  ⚠ %s keys=%s 欄位=%s 解密失敗: %s",
                                tableName, keyValues, encCol, e.getMessage()));
                    }
                }

                // 進度
                if ((i + 1) % 5000 == 0) {
                    log(String.format("  進度: %d/%d ...", i + 1, rows.size()));
                }
            }

            log(String.format("  ✅ 完成: DB %d 筆, 寫入 [OK=%d, ERROR=%d, 跳過 NULL=%d ]",
                    rows.size(), okCount, errorCount, skipCount));

        } catch (Exception e) {
            log("  ❌ 處理表 " + tableName + " 失敗: " + e.getMessage());
            writeLog("ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 讀取 CSV 檔案，回傳 TableColumnDef 清單
     *
     * CSV 格式（第一列為標題，自動跳過）：
     *   table,column,key1,key2
     *   fm_if,ofc_tel,fm_no,eff_date_from
     *   fm_if,mobile_no,fm_no,eff_date_from
     *
     * 同一表多列會自動合併成一個 TableColumnDef（多個加密欄位）
     */
    private List<TableColumnDef> readTableDefinitionsFromCsv(String csvPath) throws Exception {
        // 用 LinkedHashMap 保持 CSV 中的順序，同時合併同表欄位
        Map<String, TableColumnDef> tableMap = new java.util.LinkedHashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line;
            boolean isFirstLine = true;
            while ((line = br.readLine()) != null) {
                // 跳過空白行、註解行
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                // 跳過標題列（第一行有效資料）
                if (isFirstLine) {
                    isFirstLine = false;
                    // 若第一行含 "table" 字樣視為標題，跳過
                    if (line.toLowerCase().contains("table")) continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 2) continue;

                String tableName = parts[0].trim();
                String columnName = parts[1].trim();

                // 從第 3 欄起全部視為 key 欄位（支援 1 個或多個 key）
                List<String> keyColumns = new ArrayList<>();
                for (int k = 2; k < parts.length; k++) {
                    String keyCol = parts[k].trim();
                    if (!keyCol.isEmpty()) {
                        keyColumns.add(keyCol);
                    }
                }

                if (tableName.isEmpty() || columnName.isEmpty()) continue;

                // 合併 key：同一張表 + 同一組 key 欄位
                String groupKey = tableName + "|" + String.join("|", keyColumns);
                TableColumnDef def = tableMap.get(groupKey);
                if (def == null) {
                    def = new TableColumnDef(tableName, keyColumns);
                    tableMap.put(groupKey, def);
                }
                def.addColumn(columnName);
            }
        }
        return new ArrayList<>(tableMap.values());
    }

    private String parseCsvPath(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if ("--csv".equals(args[i]) && i + 1 < args.length) {
                return args[i + 1];
            }
        }
        return "decrypt_tables.csv";
    }

    /**
     * 從 Map 中不區分大小寫取值（避免 DB 回傳欄位名大小寫不一致）
     */
    private Object getValueIgnoreCase(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val != null) return val;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 對表名/欄位名加雙引號，避免 SQL 保留字衝突（如 user, order 等）
     */
    private String quote(String name) {
        return "\"" + name + "\"";
    }

    private void log(String message) {
        System.out.println(message);
        writeLog(message);
    }

    private void writeLog(String message) {
        if (logWriter != null) {
            logWriter.println("[" + LocalDateTime.now().format(LOG_TIME_FMT) + "] " + message);
        }
    }
}
